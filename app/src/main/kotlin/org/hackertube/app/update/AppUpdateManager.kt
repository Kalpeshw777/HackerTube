package org.hackertube.app.update

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.hackertube.app.analytics.AppAnalytics
import org.hackertube.app.data.model.AppUpdateInfo
import org.hackertube.app.data.model.GitHubReleaseDto

sealed interface UpdateDownloadState {
  data object Idle : UpdateDownloadState

  data class Downloading(
    val bytesDownloaded: Long,
    val totalBytes: Long,
  ) : UpdateDownloadState {
    val progress: Float?
      get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
  }

  data class ReadyToInstall(val apkPath: String) : UpdateDownloadState

  data object NeedsInstallPermission : UpdateDownloadState

  data class Error(val message: String) : UpdateDownloadState
}

@Immutable
data class AppUpdateUiState(
  val currentVersion: String,
  val availableUpdate: AppUpdateInfo? = null,
  val showPrompt: Boolean = false,
  val isChecking: Boolean = false,
  val lastCheckError: String? = null,
  val lastCheckedUpToDate: Boolean = false,
  val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
)

sealed interface InstallLaunchResult {
  data object Launched : InstallLaunchResult
  data object NeedsPermission : InstallLaunchResult
  data class Failed(val message: String) : InstallLaunchResult
}

/**
 * Checks GitHub Releases for newer app versions, persists pending updates so "Remind me later"
 * re-prompts on the next app launch, downloads the release APK, and launches the package installer.
 */
class AppUpdateManager(
  context: Context,
  private val client: OkHttpClient,
  private val analytics: AppAnalytics? = null,
  private val currentVersionName: String = readInstalledVersionName(context),
  private val latestReleaseApiUrl: String = DEFAULT_LATEST_RELEASE_URL,
  private val fallbackReleasePageUrl: String = DEFAULT_RELEASES_PAGE_URL,
) {
  companion object {
    const val DEFAULT_LATEST_RELEASE_URL =
      "https://api.github.com/repos/Kalpeshw777/HackerTube/releases/latest"
    const val DEFAULT_RELEASES_PAGE_URL =
      "https://github.com/Kalpeshw777/HackerTube/releases/latest"

    private const val PREFS_NAME = "hackertube_updates"
    private const val KEY_PENDING_UPDATE_JSON = "pending_update_json"
    private const val UPDATES_SUBDIR = "updates"

    fun readInstalledVersionName(context: Context): String {
      return runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
      }.getOrDefault("1.0.0")
    }
  }

  private val appContext = context.applicationContext
  private val prefs: SharedPreferences =
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val updatesDir: File = File(appContext.cacheDir, UPDATES_SUBDIR)
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
  }

  private var dismissedForCurrentSession = false
  private var dismissedAtMs: Long = 0L
  private var lastCheckAttemptMs: Long = 0L
  private var checkJob: Job? = null
  private var downloadJob: Job? = null
  private var activeDownloadCall: Call? = null

  private val _state: MutableStateFlow<AppUpdateUiState>
  val state: StateFlow<AppUpdateUiState>

  init {
    val cached = loadValidCachedUpdate()
    cleanupStaleApks(keepVersion = cached?.version)
    _state = MutableStateFlow(
      AppUpdateUiState(
        currentVersion = AppVersion.normalize(currentVersionName),
        availableUpdate = cached,
      ),
    )
    state = _state.asStateFlow()
  }

  /**
   * Called once per fresh app launch (`MainActivity.onCreate` when `savedInstanceState == null`).
   * Resets session dismissal so users who chose "Remind me later" are reminded again.
   */
  fun onAppLaunch() {
    dismissedForCurrentSession = false
    dismissedAtMs = 0L
    val cached = _state.value.availableUpdate
    if (cached != null && AppVersion.isNewerVersion(cached.version, currentVersionName)) {
      _state.update { it.copy(showPrompt = true) }
      analytics?.trackEvent("update_prompt_shown", mapOf("target_version" to cached.version))
    }
    checkForUpdates(isManual = false)
  }

  /**
   * Called when the user returns to the app from background (`MainActivity.onStart` after `onStop`).
   * Checks for newly published releases and re-prompts if the user left for >= 60 seconds.
   */
  fun onAppForegrounded() {
    val now = System.currentTimeMillis()
    if (dismissedForCurrentSession && dismissedAtMs > 0L && now - dismissedAtMs >= 60_000L) {
      dismissedForCurrentSession = false
      dismissedAtMs = 0L
    }
    val cached = _state.value.availableUpdate
    if (cached != null && !dismissedForCurrentSession && AppVersion.isNewerVersion(cached.version, currentVersionName)) {
      if (!_state.value.showPrompt) {
        _state.update { it.copy(showPrompt = true) }
        analytics?.trackEvent("update_prompt_shown", mapOf("target_version" to cached.version))
      }
    }
    val throttleMs = if (cached == null) 60_000L else 5 * 60_000L
    if (now - lastCheckAttemptMs >= throttleMs) {
      checkForUpdates(isManual = false)
    }
  }

  fun checkForUpdates(isManual: Boolean = false) {
    if (checkJob?.isActive == true) return
    lastCheckAttemptMs = System.currentTimeMillis()
    checkJob = scope.launch {
      _state.update {
        it.copy(
          isChecking = true,
          lastCheckError = null,
          lastCheckedUpToDate = if (isManual) false else it.lastCheckedUpToDate,
        )
      }

      val fetchResult = withContext(Dispatchers.IO) { fetchLatestRelease() }
      fetchResult.fold(
        onSuccess = { remoteUpdate ->
          if (remoteUpdate != null && AppVersion.isNewerVersion(remoteUpdate.version, currentVersionName)) {
            saveCachedUpdate(remoteUpdate)
            cleanupStaleApks(keepVersion = remoteUpdate.version)
            val shouldShow = isManual || !dismissedForCurrentSession
            if (shouldShow && !_state.value.showPrompt) {
              analytics?.trackEvent("update_prompt_shown", mapOf("target_version" to remoteUpdate.version))
            }
            _state.update {
              it.copy(
                availableUpdate = remoteUpdate,
                showPrompt = shouldShow,
                isChecking = false,
                lastCheckError = null,
                lastCheckedUpToDate = false,
              )
            }
          } else {
            clearCachedUpdate()
            cleanupStaleApks(keepVersion = null)
            _state.update {
              it.copy(
                availableUpdate = null,
                showPrompt = false,
                isChecking = false,
                lastCheckError = null,
                lastCheckedUpToDate = isManual,
                downloadState = UpdateDownloadState.Idle,
              )
            }
          }
        },
        onFailure = { error ->
          _state.update {
            it.copy(
              isChecking = false,
              lastCheckError = if (isManual) {
                error.message ?: "Unable to check for updates right now."
              } else {
                null
              },
            )
          }
        },
      )
    }
  }

  fun openPrompt() {
    if (_state.value.availableUpdate != null) {
      _state.update { it.copy(showPrompt = true) }
    }
  }

  /**
   * Dismisses the update dialog for the current launch session.
   * The cached update remains persisted so the next launch prompts again.
   */
  fun remindMeLater() {
    val targetVersion = _state.value.availableUpdate?.version
    cancelDownloadInternal()
    dismissedForCurrentSession = true
    dismissedAtMs = System.currentTimeMillis()
    _state.update {
      it.copy(
        showPrompt = false,
        downloadState = UpdateDownloadState.Idle,
      )
    }
    if (!targetVersion.isNullOrBlank()) {
      analytics?.trackEvent("update_remind_later", mapOf("target_version" to targetVersion))
    }
  }

  fun clearCheckFeedback() {
    _state.update { it.copy(lastCheckError = null, lastCheckedUpToDate = false) }
  }

  fun startDownloadAndInstall(onApkReady: (File) -> Unit) {
    val update = _state.value.availableUpdate ?: return
    val downloadUrl = update.apkDownloadUrl
    if (downloadUrl.isNullOrBlank()) {
      _state.update {
        it.copy(
          downloadState = UpdateDownloadState.Error("No direct APK attached to this release."),
        )
      }
      return
    }
    if (downloadJob?.isActive == true) return
    analytics?.trackEvent("update_install_started", mapOf("target_version" to update.version))

    val targetFile = apkFileForVersion(update.version)
    if (isExistingApkValid(targetFile, update.apkSizeBytes)) {
      _state.update { it.copy(downloadState = UpdateDownloadState.ReadyToInstall(targetFile.absolutePath)) }
      onApkReady(targetFile)
      return
    }

    downloadJob = scope.launch {
      _state.update {
        it.copy(downloadState = UpdateDownloadState.Downloading(0L, update.apkSizeBytes))
      }
      val result = withContext(Dispatchers.IO) {
        downloadApkToFile(
          url = downloadUrl,
          targetFile = targetFile,
          expectedSize = update.apkSizeBytes,
        )
      }
      result.fold(
        onSuccess = { downloadedFile ->
          _state.update {
            it.copy(downloadState = UpdateDownloadState.ReadyToInstall(downloadedFile.absolutePath))
          }
          onApkReady(downloadedFile)
        },
        onFailure = { error ->
          if (error is CancellationException) {
            _state.update { it.copy(downloadState = UpdateDownloadState.Idle) }
          } else {
            _state.update {
              it.copy(
                downloadState = UpdateDownloadState.Error(
                  error.message ?: "Download failed. Please try again.",
                ),
              )
            }
          }
        },
      )
    }
  }

  fun cancelDownload() {
    cancelDownloadInternal()
    _state.update { it.copy(downloadState = UpdateDownloadState.Idle) }
  }

  fun markNeedsInstallPermission() {
    _state.update { it.copy(downloadState = UpdateDownloadState.NeedsInstallPermission) }
  }

  fun markInstallError(message: String) {
    _state.update { it.copy(downloadState = UpdateDownloadState.Error(message)) }
  }

  fun canRequestPackageInstalls(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun buildUnknownSourcesSettingsIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${appContext.packageName}"),
      )
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
  }

  fun launchApkInstaller(apkFile: File): InstallLaunchResult {
    if (!apkFile.exists() || apkFile.length() <= 0L) {
      return InstallLaunchResult.Failed("Downloaded APK file is missing.")
    }
    if (!canRequestPackageInstalls()) {
      return InstallLaunchResult.NeedsPermission
    }
    return runCatching {
      val apkUri = FileProvider.getUriForFile(
        appContext,
        "${appContext.packageName}.fileprovider",
        apkFile,
      )
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      appContext.startActivity(intent)
      InstallLaunchResult.Launched
    }.getOrElse { err ->
      InstallLaunchResult.Failed(err.message ?: "Could not start package installer.")
    }
  }

  fun getReadyApkFile(): File? {
    val update = _state.value.availableUpdate ?: return null
    val file = apkFileForVersion(update.version)
    return if (isExistingApkValid(file, update.apkSizeBytes)) file else null
  }

  private fun cancelDownloadInternal() {
    activeDownloadCall?.cancel()
    activeDownloadCall = null
    downloadJob?.cancel()
    downloadJob = null
  }

  private fun fetchLatestRelease(): Result<AppUpdateInfo?> = runCatching {
    val apiResult = runCatching {
      val request = Request.Builder()
        .url(latestReleaseApiUrl)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "HackerTubeAndroid/$currentVersionName")
        .build()
      client.newCall(request).execute().use { response ->
        if (response.code == 404) {
          return@runCatching null
        }
        if (!response.isSuccessful) {
          throw IOException("GitHub returned HTTP ${response.code}")
        }
        val body = response.body?.string().orEmpty()
        if (body.isBlank()) return@runCatching null
        val dto = json.decodeFromString<GitHubReleaseDto>(body)
        AppVersion.toAppUpdateInfo(dto, fallbackReleasePageUrl)
      }
    }
    if (apiResult.isSuccess) {
      return@runCatching apiResult.getOrNull()
    }
    // Fallback to web redirect URL (avoids GitHub's 60 req/hr unauthenticated API limit on mobile CGNAT IPs)
    val webRequest = Request.Builder()
      .url(fallbackReleasePageUrl)
      .head()
      .header("User-Agent", "HackerTubeAndroid/$currentVersionName")
      .build()
    client.newCall(webRequest).execute().use { response ->
      if (!response.isSuccessful) {
        throw apiResult.exceptionOrNull() ?: IOException("GitHub returned HTTP ${response.code}")
      }
      AppVersion.fromReleaseRedirectUrl(response.request.url.toString())
    }
  }

  private suspend fun downloadApkToFile(
    url: String,
    targetFile: File,
    expectedSize: Long,
  ): Result<File> = runCatching {
    updatesDir.mkdirs()
    val tmpFile = File(updatesDir, "${targetFile.name}.tmp")
    if (tmpFile.exists()) tmpFile.delete()

    val request = Request.Builder()
      .url(url)
      .header("Accept", "application/octet-stream")
      .header("User-Agent", "HackerTubeAndroid/$currentVersionName")
      .build()
    val call = client.newCall(request)
    activeDownloadCall = call
    try {
      call.execute().use { response ->
        if (!response.isSuccessful) {
          throw IOException("Download failed (HTTP ${response.code})")
        }
        val body = response.body ?: throw IOException("Empty APK download response")
        val contentLength = body.contentLength().takeIf { it > 0L } ?: expectedSize

        var downloaded = 0L
        var lastEmitMs = 0L
        body.byteStream().use { input ->
          FileOutputStream(tmpFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
              kotlin.coroutines.coroutineContext.ensureActive()
              val read = input.read(buffer)
              if (read == -1) break
              output.write(buffer, 0, read)
              downloaded += read
              val now = System.currentTimeMillis()
              if (now - lastEmitMs >= 100L) {
                lastEmitMs = now
                _state.update {
                  it.copy(
                    downloadState = UpdateDownloadState.Downloading(
                      bytesDownloaded = downloaded,
                      totalBytes = contentLength,
                    ),
                  )
                }
              }
            }
            output.flush()
          }
        }

        if (downloaded <= 0L || (contentLength > 0L && downloaded != contentLength)) {
          tmpFile.delete()
          throw IOException("Downloaded APK is incomplete.")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
          tmpFile.copyTo(targetFile, overwrite = true)
          tmpFile.delete()
        }
        targetFile
      }
    } catch (t: Throwable) {
      tmpFile.delete()
      if (call.isCanceled()) {
        throw CancellationException("Download cancelled", t)
      }
      throw t
    } finally {
      activeDownloadCall = null
    }
  }

  private fun apkFileForVersion(version: String): File {
    val sanitized = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
    return File(updatesDir, "HackerTube-$sanitized.apk")
  }

  private fun isExistingApkValid(file: File, expectedSize: Long): Boolean {
    if (!file.exists() || !file.isFile) return false
    val len = file.length()
    if (len <= 0L) return false
    return expectedSize <= 0L || len == expectedSize
  }

  private fun cleanupStaleApks(keepVersion: String?) {
    if (!updatesDir.exists()) return
    val keepName = keepVersion?.let { apkFileForVersion(it).name }
    updatesDir.listFiles()?.forEach { file ->
      if (file.name != keepName) {
        runCatching { file.delete() }
      }
    }
  }

  private fun loadValidCachedUpdate(): AppUpdateInfo? {
    val raw = prefs.getString(KEY_PENDING_UPDATE_JSON, null) ?: return null
    val parsed = runCatching { json.decodeFromString<AppUpdateInfo>(raw) }.getOrNull()
    if (parsed == null || !AppVersion.isNewerVersion(parsed.version, currentVersionName)) {
      clearCachedUpdate()
      return null
    }
    return parsed
  }

  private fun saveCachedUpdate(info: AppUpdateInfo) {
    val encoded = json.encodeToString(AppUpdateInfo.serializer(), info)
    prefs.edit().putString(KEY_PENDING_UPDATE_JSON, encoded).apply()
  }

  private fun clearCachedUpdate() {
    prefs.edit().remove(KEY_PENDING_UPDATE_JSON).apply()
  }
}
