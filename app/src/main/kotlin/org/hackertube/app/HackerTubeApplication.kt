package org.hackertube.app

import android.app.ActivityManager
import android.app.Application
import android.os.Build
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import okhttp3.OkHttpClient
import org.hackertube.app.analytics.AppAnalytics
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.local.LocalLibraryStore
import org.hackertube.app.data.network.HackerTubeApi
import org.hackertube.app.player.PlayerController
import org.hackertube.app.update.AppUpdateManager
import java.util.concurrent.TimeUnit

class HackerTubeApplication : Application(), ImageLoaderFactory {
  lateinit var repository: HackerTubeRepository
    private set

  lateinit var playerController: PlayerController
    private set

  lateinit var updateManager: AppUpdateManager
    private set

  lateinit var analytics: AppAnalytics
    private set

  var isLowRamDevice: Boolean = false
    private set

  var isBudgetGpuDevice: Boolean = false
    private set

  private lateinit var sharedOkHttp: OkHttpClient

  override fun onCreate() {
    super.onCreate()
    val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val lowTotalRam = memInfo.totalMem in 1L..(4L * 1024L * 1024L * 1024L)
    isLowRamDevice = am?.isLowRamDevice == true || lowTotalRam || Runtime.getRuntime().availableProcessors() <= 4
    isBudgetGpuDevice = isLowRamDevice || detectBudgetGpu()

    sharedOkHttp = OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()

    val api = HackerTubeApi(client = sharedOkHttp)
    val localStore = LocalLibraryStore(this)
    repository = HackerTubeRepository(api = api, local = localStore)
    playerController = PlayerController(appContext = this, repository = repository)
    updateManager = AppUpdateManager(context = this, client = sharedOkHttp)
    analytics = AppAnalytics(
      context = this,
      client = sharedOkHttp,
      isEnabledProvider = { repository.libraryState.value.settings.anonymousAnalytics },
    )
    setupPostHog()
  }

  private fun setupPostHog() {
    // Never call PostHogAndroid.setup with a blank token: unconfigured builds skip SDK setup.
    val token = BuildConfig.POSTHOG_PROJECT_TOKEN?.trim()
    if (token.isNullOrBlank()) {
      if (BuildConfig.DEBUG) {
        Log.e(
          "PostHog",
          "POSTHOG_PROJECT_TOKEN variable required by PostHog is missing or un-configured, this causes events to be silently missed. This error stops appearing once POSTHOG_PROJECT_TOKEN is configured",
        )
      }
      return
    }
    val config = PostHogAndroidConfig(
      projectToken = token,
      host = BuildConfig.POSTHOG_HOST,
    ).apply {
      debug = BuildConfig.DEBUG
      errorTrackingConfig.autoCapture = true
      logs.serviceName = "hackertube-android"
      logs.environment = if (BuildConfig.DEBUG) "development" else "production"
    }
    PostHogAndroid.setup(this, config)
    PostHog.logger.info(
      "app started",
      mapOf("low_ram_device" to isLowRamDevice, "budget_gpu_device" to isBudgetGpuDevice),
    )
  }

  private fun detectBudgetGpu(): Boolean {
    val hw = Build.HARDWARE.lowercase()
    val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.lowercase() else ""
    val combined = "$hw $soc"
    val budgetPrefixes = listOf(
      "mt673", "mt675", "mt676", "mt6781", "mt6785", "mt6789", "mt876", "mt878",
      "sm42", "sm43", "sm611", "sm612", "sm622", "sm637", "qcm22", "sc986", "t606", "t612", "t616",
      "exynos850", "exynos1280",
    )
    return budgetPrefixes.any { combined.contains(it) }
  }

  override fun newImageLoader(): ImageLoader {
    return ImageLoader.Builder(this)
      .okHttpClient(sharedOkHttp)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(if (isLowRamDevice) 0.14 else 0.22)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("image_cache"))
          .maxSizeBytes(80L * 1024L * 1024L)
          .build()
      }
      .allowRgb565(isLowRamDevice)
      .respectCacheHeaders(false)
      .crossfade(if (isLowRamDevice) 0 else 100)
      .build()
  }
}
