package org.hackertube.app.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import org.hackertube.app.HackerTubeApplication
import org.hackertube.app.MainActivity
import org.hackertube.app.R

/**
 * Foreground service that keeps HackerTube audio active when the phone is locked or in background,
 * and exposes lock-screen / notification shade MediaSession controls (YouTube Premium style).
 */
class BackgroundPlaybackService : Service() {
  companion object {
    const val CHANNEL_ID = "hackertube_playback"
    const val NOTIFICATION_ID = 4201
    const val ACTION_UPDATE = "org.hackertube.app.ACTION_UPDATE_PLAYBACK"
    const val ACTION_PLAY_PAUSE = "org.hackertube.app.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "org.hackertube.app.ACTION_NEXT"
    const val ACTION_STOP = "org.hackertube.app.ACTION_STOP"

    const val EXTRA_TITLE = "title"
    const val EXTRA_CHANNEL = "channel"
    const val EXTRA_IS_PLAYING = "is_playing"
    const val EXTRA_CAN_NEXT = "can_next"
  }

  private var mediaSession: MediaSession? = null
  private var wakeLock: PowerManager.WakeLock? = null

  private var currentTitle: String = "HackerTube"
  private var currentChannel: String = ""
  private var currentPlaying: Boolean = false
  private var currentCanNext: Boolean = false

  override fun onCreate() {
    super.onCreate()
    ensureChannel()
    mediaSession = MediaSession(this, "HackerTubeSession").apply {
      setCallback(object : MediaSession.Callback() {
        override fun onPlay() {
          controller()?.play()
        }

        override fun onPause() {
          controller()?.pause(fromUser = true)
        }

        override fun onSkipToNext() {
          controller()?.playNext()
        }

        override fun onStop() {
          controller()?.closePlayer()
          stopSelf()
        }
      })
      isActive = true
    }
    val pm = getSystemService(POWER_SERVICE) as? PowerManager
    wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HackerTube::AudioWakeLock")?.apply {
      setReferenceCounted(false)
    }
  }

  private fun controller(): PlayerController? =
    (application as? HackerTubeApplication)?.playerController

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_PLAY_PAUSE -> controller()?.togglePlayPause()
      ACTION_NEXT -> controller()?.playNext()
      ACTION_STOP -> {
        controller()?.closePlayer()
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_UPDATE, null -> {
        currentTitle = intent?.getStringExtra(EXTRA_TITLE) ?: currentTitle
        currentChannel = intent?.getStringExtra(EXTRA_CHANNEL) ?: currentChannel
        currentPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, currentPlaying) ?: currentPlaying
        currentCanNext = intent?.getBooleanExtra(EXTRA_CAN_NEXT, currentCanNext) ?: currentCanNext
        updateMediaSession()
        updateWakeLock()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
          )
        } else {
          startForeground(NOTIFICATION_ID, notification)
        }
      }
    }
    return START_NOT_STICKY
  }

  private fun updateWakeLock() {
    val wl = wakeLock ?: return
    if (currentPlaying) {
      if (!wl.isHeld) wl.acquire(4 * 60 * 60 * 1000L) // up to 4 hours per video
    } else {
      if (wl.isHeld) wl.release()
    }
  }

  private fun updateMediaSession() {
    val session = mediaSession ?: return
    val actions = PlaybackState.ACTION_PLAY or
      PlaybackState.ACTION_PAUSE or
      PlaybackState.ACTION_PLAY_PAUSE or
      PlaybackState.ACTION_STOP or
      if (currentCanNext) PlaybackState.ACTION_SKIP_TO_NEXT else 0L

    session.setPlaybackState(
      PlaybackState.Builder()
        .setActions(actions)
        .setState(
          if (currentPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
          PlaybackState.PLAYBACK_POSITION_UNKNOWN,
          if (currentPlaying) 1f else 0f,
        )
        .build(),
    )
    session.setMetadata(
      MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, currentTitle)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, currentChannel)
        .build(),
    )
  }

  private fun buildNotification(): Notification {
    val openIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val playPauseIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, BackgroundPlaybackService::class.java).apply { action = ACTION_PLAY_PAUSE },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val nextIntent = PendingIntent.getService(
      this,
      2,
      Intent(this, BackgroundPlaybackService::class.java).apply { action = ACTION_NEXT },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopIntent = PendingIntent.getService(
      this,
      3,
      Intent(this, BackgroundPlaybackService::class.java).apply { action = ACTION_STOP },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = Notification.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(currentTitle)
      .setContentText(currentChannel.ifEmpty { "HackerTube" })
      .setContentIntent(openIntent)
      .setOngoing(currentPlaying)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setStyle(
        Notification.MediaStyle()
          .setMediaSession(mediaSession?.sessionToken)
          .setShowActionsInCompactView(0, 1),
      )
      .addAction(
        Notification.Action.Builder(
          if (currentPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
          if (currentPlaying) "Pause" else "Play",
          playPauseIntent,
        ).build(),
      )

    if (currentCanNext) {
      builder.addAction(
        Notification.Action.Builder(
          android.R.drawable.ic_media_next,
          "Next",
          nextIntent,
        ).build(),
      )
    }

    builder.addAction(
      Notification.Action.Builder(
        android.R.drawable.ic_menu_close_clear_cancel,
        "Close",
        stopIntent,
      ).build(),
    )

    return builder.build()
  }

  private fun ensureChannel() {
    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Background Playback",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "Keeps HackerTube video audio playing when minimized or screen is locked."
        setShowBadge(false)
      }
      nm.createNotificationChannel(channel)
    }
  }

  override fun onDestroy() {
    if (wakeLock?.isHeld == true) wakeLock?.release()
    mediaSession?.isActive = false
    mediaSession?.release()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}
