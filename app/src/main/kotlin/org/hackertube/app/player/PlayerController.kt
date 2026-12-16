package org.hackertube.app.player

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.webkit.WebView
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.hackertube.app.analytics.AppAnalytics
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.VideoDetailResponse
import org.hackertube.app.data.model.VideoItem

@Immutable
data class PlaybackUiState(
  val currentVid: String? = null,
  val detail: VideoDetailResponse? = null,
  val related: List<VideoItem> = emptyList(),
  val queueVids: List<String> = emptyList(),
  val queueTitle: String = "",
  val isLoading: Boolean = false,
  val errorMsg: String? = null,
  val isExpanded: Boolean = false,
  val isPlaying: Boolean = false,
  val isInPip: Boolean = false,
  val playbackSpeed: Float = 1.0f,
  val sleepTimerEndMs: Long? = null,
  val sleepAfterCurrentVideo: Boolean = false,
) {
  val hasActiveVideo: Boolean get() = currentVid != null
  val currentVideo: VideoItem? get() = detail?.video
  val queueIndex: Int get() = if (currentVid == null) -1 else queueVids.indexOf(currentVid)
  val canPlayNext: Boolean get() = queueIndex >= 0 && queueIndex + 1 < queueVids.size
  val canPlayPrev: Boolean get() = queueIndex > 0
}

class PlayerController(
  private val appContext: Context,
  private val repository: HackerTubeRepository,
  private val analytics: AppAnalytics? = null,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var loadJob: Job? = null
  private var sleepTimerJob: Job? = null

  private val _state = MutableStateFlow(
    PlaybackUiState(playbackSpeed = repository.libraryState.value.settings.preferredSpeed),
  )
  val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

  private var webViewRef: WebView? = null
  private var userPaused: Boolean = false

  fun attachWebView(webView: WebView?) {
    webViewRef = webView
  }

  fun openVideo(
    video: VideoItem,
    queueVids: List<String> = emptyList(),
    queueTitle: String = "",
  ) {
    repository.local.cacheVideos(listOf(video))
    openVideoById(video.vid, queueVids, queueTitle)
  }

  fun openVideoById(
    vid: String,
    queueVids: List<String> = emptyList(),
    queueTitle: String = "",
  ) {
    userPaused = false
    val cached = repository.local.getCachedVideo(vid)
    val prev = _state.value
    val effectiveQueue = if (queueVids.isNotEmpty()) queueVids else prev.queueVids.takeIf { vid in it } ?: emptyList()
    val effectiveTitle = if (queueVids.isNotEmpty()) queueTitle else if (effectiveQueue.isNotEmpty()) prev.queueTitle else ""

    analytics?.trackEvent("video_played", mapOf("has_queue" to (effectiveQueue.size > 1).toString()))

    _state.value = prev.copy(
      currentVid = vid,
      detail = cached?.let { VideoDetailResponse(video = it, comments = emptyList()) },
      related = if (prev.currentVid == vid) prev.related else emptyList(),
      queueVids = effectiveQueue,
      queueTitle = effectiveTitle,
      isLoading = true,
      errorMsg = null,
      isExpanded = true,
      isPlaying = repository.libraryState.value.settings.autoplayEmbed,
    )
    syncForegroundService()
    fetchVideoDetails(vid)
  }

  private fun fetchVideoDetails(vid: String) {
    loadJob?.cancel()
    loadJob = scope.launch {
      runCatching { repository.getVideo(vid) }
        .onSuccess { res ->
          if (_state.value.currentVid != vid) return@onSuccess
          _state.value = _state.value.copy(
            detail = res,
            isLoading = false,
            errorMsg = null,
          )
          repository.local.recordHistory(res.video)
          syncForegroundService()
        }
        .onFailure { err ->
          if (_state.value.currentVid != vid) return@onFailure
          _state.value = _state.value.copy(
            isLoading = false,
            errorMsg = if (_state.value.detail == null) (err.message ?: "Failed to load video") else null,
          )
        }

      runCatching { repository.getRelated(vid, n = 20) }
        .onSuccess { rel ->
          if (_state.value.currentVid != vid) return@onSuccess
          repository.local.cacheVideos(rel)
          _state.value = _state.value.copy(related = rel)
        }
    }
  }

  fun retryCurrent() {
    val vid = _state.value.currentVid ?: return
    _state.value = _state.value.copy(isLoading = true, errorMsg = null)
    fetchVideoDetails(vid)
  }

  fun minimize() {
    if (_state.value.hasActiveVideo) {
      _state.value = _state.value.copy(isExpanded = false)
    }
  }

  fun expand() {
    if (_state.value.hasActiveVideo) {
      _state.value = _state.value.copy(isExpanded = true)
    }
  }

  fun closePlayer() {
    loadJob?.cancel()
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    userPaused = true
    webViewRef?.evaluateJavascript("window.__htPause && window.__htPause();", null)
    _state.value = PlaybackUiState(playbackSpeed = repository.libraryState.value.settings.preferredSpeed)
    stopForegroundService()
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    _state.value = _state.value.copy(playbackSpeed = clamped)
    webViewRef?.evaluateJavascript("window.__htSetRate && window.__htSetRate($clamped);", null)
    scope.launch {
      repository.local.updateSettings { it.copy(preferredSpeed = clamped) }
    }
    analytics?.trackEvent("playback_speed_changed", mapOf("speed" to clamped.toString()))
  }

  fun setSleepTimerMinutes(minutes: Int?) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    if (minutes == null || minutes <= 0) {
      _state.value = _state.value.copy(sleepTimerEndMs = null, sleepAfterCurrentVideo = false)
      return
    }
    val durationMs = minutes * 60_000L
    val endAt = System.currentTimeMillis() + durationMs
    _state.value = _state.value.copy(sleepTimerEndMs = endAt, sleepAfterCurrentVideo = false)
    sleepTimerJob = scope.launch {
      delay(durationMs)
      _state.value = _state.value.copy(sleepTimerEndMs = null)
      pause(fromUser = true)
    }
    analytics?.trackEvent("sleep_timer_set", mapOf("minutes" to minutes.toString()))
  }

  fun setSleepAfterCurrentVideo(enabled: Boolean) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    _state.value = _state.value.copy(
      sleepTimerEndMs = null,
      sleepAfterCurrentVideo = enabled,
    )
    if (enabled) {
      analytics?.trackEvent("sleep_timer_set", mapOf("minutes" to "end_of_video"))
    }
  }

  fun togglePlayPause() {
    if (_state.value.isPlaying) pause(fromUser = true) else play()
  }

  fun play() {
    userPaused = false
    webViewRef?.evaluateJavascript("window.__htPlay && window.__htPlay();", null)
    _state.value = _state.value.copy(isPlaying = true)
    syncForegroundService()
  }

  fun pause(fromUser: Boolean = true) {
    if (fromUser) userPaused = true
    webViewRef?.evaluateJavascript("window.__htPause && window.__htPause();", null)
    _state.value = _state.value.copy(isPlaying = false)
    syncForegroundService()
  }

  fun playNext() {
    val cur = _state.value
    if (cur.canPlayNext) {
      openVideoById(cur.queueVids[cur.queueIndex + 1], cur.queueVids, cur.queueTitle)
    }
  }

  fun playPrev() {
    val cur = _state.value
    if (cur.canPlayPrev) {
      openVideoById(cur.queueVids[cur.queueIndex - 1], cur.queueVids, cur.queueTitle)
    }
  }

  fun onYouTubeStateChanged(ytState: Int) {
    // YT.PlayerState: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
    when (ytState) {
      1 -> {
        userPaused = false
        _state.value = _state.value.copy(isPlaying = true)
        syncForegroundService()
      }
      2 -> {
        val settings = repository.libraryState.value.settings
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val screenOff = pm?.isInteractive == false
        if (screenOff && settings.backgroundAudio && !userPaused && _state.value.hasActiveVideo) {
          // Keep audio playing when phone is locked
          webViewRef?.postDelayed({
            if (!userPaused && _state.value.hasActiveVideo) {
              webViewRef?.evaluateJavascript("window.__htPlay && window.__htPlay();", null)
            }
          }, 250L)
        } else {
          _state.value = _state.value.copy(isPlaying = false)
          syncForegroundService()
        }
      }
      0 -> {
        _state.value = _state.value.copy(isPlaying = false)
        if (_state.value.sleepAfterCurrentVideo) {
          _state.value = _state.value.copy(sleepAfterCurrentVideo = false)
          userPaused = true
          syncForegroundService()
        } else if (_state.value.canPlayNext) {
          playNext()
        } else {
          syncForegroundService()
        }
      }
    }
  }

  fun setPipMode(inPip: Boolean) {
    _state.value = _state.value.copy(
      isInPip = inPip,
      isExpanded = if (inPip) true else _state.value.isExpanded,
    )
  }

  fun shouldEnterPipOnLeave(): Boolean {
    val s = _state.value
    val settings = repository.libraryState.value.settings
    return settings.pipEnabled && s.hasActiveVideo && s.isPlaying && s.isExpanded
  }

  fun onAppBackgrounded() {
    val settings = repository.libraryState.value.settings
    if (!settings.backgroundAudio && _state.value.isPlaying && !_state.value.isInPip) {
      pause(fromUser = false)
    } else if (settings.backgroundAudio && _state.value.isPlaying && !userPaused) {
      syncForegroundService()
    }
  }

  private fun syncForegroundService() {
    val s = _state.value
    val settings = repository.libraryState.value.settings
    if (!s.hasActiveVideo || (!settings.backgroundAudio && !s.isPlaying)) {
      stopForegroundService()
      return
    }
    if (!s.isPlaying && !settings.backgroundAudio) {
      stopForegroundService()
      return
    }
    val video = s.currentVideo
    val intent = Intent(appContext, BackgroundPlaybackService::class.java).apply {
      action = BackgroundPlaybackService.ACTION_UPDATE
      putExtra(BackgroundPlaybackService.EXTRA_TITLE, video?.title ?: "HackerTube")
      putExtra(BackgroundPlaybackService.EXTRA_CHANNEL, video?.channel ?: "Playing")
      putExtra(BackgroundPlaybackService.EXTRA_IS_PLAYING, s.isPlaying)
      putExtra(BackgroundPlaybackService.EXTRA_CAN_NEXT, s.canPlayNext)
    }
    runCatching {
      ContextCompat.startForegroundService(appContext, intent)
    }
  }

  private fun stopForegroundService() {
    runCatching {
      appContext.stopService(Intent(appContext, BackgroundPlaybackService::class.java))
    }
  }
}
