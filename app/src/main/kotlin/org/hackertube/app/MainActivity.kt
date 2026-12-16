package org.hackertube.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation3.runtime.NavKey
import org.hackertube.app.data.model.CollectionType
import org.hackertube.app.data.model.PerformanceMode
import org.hackertube.app.data.model.ThemeMode
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.player.PlayerController
import org.hackertube.app.ui.theme.HackerTubeTheme
import org.hackertube.app.ui.theme.PerformanceConfig
import org.hackertube.app.update.AppUpdateManager

class MainActivity : ComponentActivity() {
  private var pendingDeepLink by mutableStateOf<NavKey?>(null)
  private var wentToBackground: Boolean = false
  private lateinit var playerController: PlayerController
  private lateinit var updateManager: AppUpdateManager

  private val notificationPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled gracefully */ }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    requestMaxRefreshRate()
    pendingDeepLink = parseDeepLink(intent)

    val app = application as HackerTubeApplication
    val repository = app.repository
    updateManager = app.updateManager
    playerController = app.playerController

    if (savedInstanceState == null) {
      wentToBackground = false
      updateManager.onAppLaunch()
      app.analytics.trackAppLaunch()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

    setContent {
      val library by repository.libraryState.collectAsState()
      val darkTheme = when (library.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      val performanceConfig = when (library.settings.performanceMode) {
        PerformanceMode.LOW_END_SMOOTH -> PerformanceConfig(
          isLowEnd = true,
          enableAmbientGlow = true,
          enableSpringBounce = true,
          enableShimmerTransitions = false,
          enableLiveBackdropBlur = false,
        )
        PerformanceMode.HIGH_QUALITY -> PerformanceConfig(
          isLowEnd = false,
          enableAmbientGlow = true,
          enableSpringBounce = true,
          enableShimmerTransitions = true,
          enableLiveBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
        PerformanceMode.AUTO -> PerformanceConfig(
          isLowEnd = app.isLowRamDevice,
          enableAmbientGlow = true,
          enableSpringBounce = true,
          enableShimmerTransitions = !app.isLowRamDevice,
          enableLiveBackdropBlur = !app.isBudgetGpuDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
      }

      LaunchedEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
        )
      }

      HackerTubeTheme(darkTheme = darkTheme, performanceConfig = performanceConfig) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          MainNavigation(
            repository = repository,
            playerController = playerController,
            updateManager = updateManager,
            onRequestPip = { enterVideoPipMode() },
            deepLinkKey = pendingDeepLink,
            onConsumeDeepLink = { pendingDeepLink = null },
          )
        }
      }
    }
  }

  private fun requestMaxRefreshRate() {
    runCatching {
      val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display
      } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay
      } ?: return
      val currentMode = activeDisplay.mode
      val bestMode = activeDisplay.supportedModes
        .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
        .maxByOrNull { it.refreshRate }
        ?: return
      if (bestMode.modeId != currentMode.modeId) {
        window.attributes = window.attributes.apply {
          preferredDisplayModeId = bestMode.modeId
        }
      }
    }
  }

  private fun enterVideoPipMode() {
    if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
    val builder = PictureInPictureParams.Builder()
      .setAspectRatio(Rational(16, 9))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      builder.setAutoEnterEnabled(true)
    }
    runCatching {
      enterPictureInPictureMode(builder.build())
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (::playerController.isInitialized && playerController.shouldEnterPipOnLeave()) {
      enterVideoPipMode()
    }
  }

  override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    if (::playerController.isInitialized) {
      playerController.setPipMode(isInPictureInPictureMode)
    }
  }

  override fun onStart() {
    super.onStart()
    (application as HackerTubeApplication).analytics.trackForegroundResume()
    if (wentToBackground) {
      wentToBackground = false
      if (::updateManager.isInitialized) {
        updateManager.onAppForegrounded()
      }
    }
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      wentToBackground = true
    }
    if (::playerController.isInitialized) {
      playerController.onAppBackgrounded()
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    pendingDeepLink = parseDeepLink(intent)
  }

  private fun parseDeepLink(intent: Intent?): NavKey? {
    val uri = intent?.data ?: return null
    if (uri.host != "hackertube.org") return null
    val segments = uri.pathSegments
    val first = segments.getOrNull(0) ?: return null
    val second = segments.getOrNull(1).orEmpty()
    return when (first) {
      "watch" -> second.takeIf { it.isNotEmpty() }?.let { WatchRoute(vid = it) }
      "search" -> SearchRoute(initialQuery = second)
      "c" -> second.takeIf { it.isNotEmpty() }?.let { BrowseRoute(title = it, catId = it) }
      "a" -> second.takeIf { it.isNotEmpty() }?.let { BrowseRoute(title = it, areaId = it) }
      "p" -> second.takeIf { it.isNotEmpty() }?.let { PlaylistDetailRoute(slug = it) }
      "browse" -> BrowseRoute(
        title = if (uri.getQueryParameter("dur") == "xlong") "Longs" else "All videos",
        initialFilters = VideoFilters(
          dur = uri.getQueryParameter("dur").orEmpty(),
          sort = uri.getQueryParameter("sort").orEmpty(),
          gems = uri.getQueryParameter("gems") == "1",
          evergreen = uri.getQueryParameter("evergreen") == "1",
        ),
      )
      "liked" -> LocalCollectionRoute(CollectionType.LIKED)
      "history" -> LocalCollectionRoute(CollectionType.HISTORY)
      "later" -> LocalCollectionRoute(CollectionType.WATCH_LATER)
      "settings", "about" -> SettingsRoute
      else -> null
    }
  }
}
