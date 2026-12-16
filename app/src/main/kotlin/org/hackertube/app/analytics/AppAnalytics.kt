package org.hackertube.app.analytics

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.hackertube.app.BuildConfig

/**
 * Privacy-first, anonymous app install, active-user, and feature counter.
 * Sends only an anonymous random install UUID + app/device metadata (zero PII, zero watch/search history)
 * to a build-time configured endpoint whose dashboard is private to the app owner.
 */
class AppAnalytics(
  context: Context,
  private val client: OkHttpClient,
  private val isEnabledProvider: () -> Boolean,
  private val endpointUrl: String = BuildConfig.ANALYTICS_URL,
  private val apiKey: String = BuildConfig.ANALYTICS_KEY,
  private val appVersionName: String = BuildConfig.VERSION_NAME,
  private val appVersionCode: Int = BuildConfig.VERSION_CODE,
  private val sdkInt: Int = Build.VERSION.SDK_INT,
  private val osVersion: String = Build.VERSION.RELEASE ?: "",
  private val deviceManufacturer: String = Build.MANUFACTURER ?: "",
  private val deviceModel: String = Build.MODEL ?: "",
) {
  companion object {
    private const val PREFS_NAME = "hackertube_analytics"
    private const val KEY_INSTALL_ID = "anonymous_install_id"
    private const val KEY_INSTALL_SENT = "install_event_sent"
    private const val RESUME_THROTTLE_MS = 30L * 60L * 1000L
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    internal fun buildEventPayload(
      eventName: String,
      installId: String,
      apiKey: String,
      appVersionName: String,
      appVersionCode: Int,
      sdkInt: Int,
      osVersion: String = "",
      deviceManufacturer: String = "",
      deviceModel: String = "",
      extraProps: Map<String, String> = emptyMap(),
    ): String {
      return buildJsonObject {
        if (apiKey.isNotBlank()) put("api_key", JsonPrimitive(apiKey))
        put("event", JsonPrimitive(eventName))
        put("distinct_id", JsonPrimitive(installId))
        put(
          "properties",
          buildJsonObject {
            put("\$process_person_profile", JsonPrimitive(true))
            put("\$os", JsonPrimitive("Android"))
            if (osVersion.isNotBlank()) put("\$os_version", JsonPrimitive(osVersion))
            put("\$device_type", JsonPrimitive("Mobile"))
            if (deviceManufacturer.isNotBlank()) {
              put("\$device_manufacturer", JsonPrimitive(deviceManufacturer))
            }
            if (deviceModel.isNotBlank()) put("\$device_model", JsonPrimitive(deviceModel))
            put("\$app_version", JsonPrimitive(appVersionName))
            put("\$app_build", JsonPrimitive(appVersionCode))
            put("app_version", JsonPrimitive(appVersionName))
            put("version_code", JsonPrimitive(appVersionCode))
            put("android_sdk", JsonPrimitive(sdkInt))
            put("\$lib", JsonPrimitive("hackertube-android"))
            put(
              "\$set",
              buildJsonObject {
                put("app_version", JsonPrimitive(appVersionName))
                put("version_code", JsonPrimitive(appVersionCode))
                put("android_sdk", JsonPrimitive(sdkInt))
                if (deviceModel.isNotBlank()) put("device_model", JsonPrimitive(deviceModel))
              },
            )
            extraProps.forEach { (k, v) -> put(k, JsonPrimitive(v)) }
          },
        )
      }.toString()
    }
  }

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  @Volatile
  private var lastOpenPingMs: Long = 0L

  val isConfigured: Boolean
    get() = endpointUrl.isNotBlank()

  private fun getOrCreateInstallId(): String {
    val existing = prefs.getString(KEY_INSTALL_ID, null)
    if (!existing.isNullOrBlank()) return existing
    val created = UUID.randomUUID().toString()
    prefs.edit().putString(KEY_INSTALL_ID, created).apply()
    return created
  }

  fun trackAppLaunch() {
    if (!isConfigured || !isEnabledProvider()) return
    lastOpenPingMs = System.currentTimeMillis()
    val installId = getOrCreateInstallId()
    val installSent = prefs.getBoolean(KEY_INSTALL_SENT, false)
    ioScope.launch {
      if (!installSent) {
        val ok = postEvent(eventName = "app_install", installId = installId)
        if (ok) {
          prefs.edit().putBoolean(KEY_INSTALL_SENT, true).apply()
        }
      }
      postEvent(eventName = "app_open", installId = installId)
    }
  }

  fun trackForegroundResume() {
    if (!isConfigured || !isEnabledProvider()) return
    val now = System.currentTimeMillis()
    if (now - lastOpenPingMs < RESUME_THROTTLE_MS) return
    lastOpenPingMs = now
    val installId = getOrCreateInstallId()
    ioScope.launch {
      postEvent(eventName = "app_open", installId = installId)
    }
  }

  fun trackEvent(eventName: String, extraProps: Map<String, String> = emptyMap()) {
    if (!isConfigured || !isEnabledProvider()) return
    val installId = getOrCreateInstallId()
    ioScope.launch {
      postEvent(eventName = eventName, installId = installId, extraProps = extraProps)
    }
  }

  private fun postEvent(
    eventName: String,
    installId: String,
    extraProps: Map<String, String> = emptyMap(),
  ): Boolean {
    return runCatching {
      val jsonBody = buildEventPayload(
        eventName = eventName,
        installId = installId,
        apiKey = apiKey,
        appVersionName = appVersionName,
        appVersionCode = appVersionCode,
        sdkInt = sdkInt,
        osVersion = osVersion,
        deviceManufacturer = deviceManufacturer,
        deviceModel = deviceModel,
        extraProps = extraProps,
      )
      val request = Request.Builder()
        .url(endpointUrl)
        .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
        .header("Accept", "application/json")
        .header("User-Agent", "HackerTubeAndroid/$appVersionName")
        .build()
      client.newCall(request).execute().use { it.isSuccessful }
    }.getOrDefault(false)
  }
}
