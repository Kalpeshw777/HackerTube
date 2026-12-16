package org.hackertube.app.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.posthog.PostHog
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import org.hackertube.app.data.model.VideoItem

fun formatDuration(seconds: Int): String {
  if (seconds <= 0) return ""
  val h = seconds / 3600
  val m = (seconds % 3600) / 60
  val s = seconds % 60
  return if (h > 0) {
    "%d:%02d:%02d".format(h, m, s)
  } else {
    "%d:%02d".format(m, s)
  }
}

fun formatViews(views: Long?): String {
  if (views == null) return ""
  return when {
    views >= 1_000_000_000L -> {
      val v = "%.1f".format(views / 1_000_000_000.0).removeSuffix(".0")
      "${v}B views"
    }
    views >= 1_000_000L -> {
      val v = "%.1f".format(views / 1_000_000.0).removeSuffix(".0")
      "${v}M views"
    }
    views >= 1_000L -> "${(views + 500) / 1000}K views"
    else -> "$views views"
  }
}

fun formatAgo(iso: String?): String {
  if (iso.isNullOrBlank()) return ""
  return runCatching {
    val then = Instant.parse(iso)
    val secs = ChronoUnit.SECONDS.between(then, Instant.now()).coerceAtLeast(0)
    val units = listOf(
      "year" to 31_536_000L,
      "month" to 2_592_000L,
      "week" to 604_800L,
      "day" to 86_400L,
    )
    for ((name, sec) in units) {
      val n = secs / sec
      if (n >= 1) return "$n $name${if (n > 1) "s" else ""} ago"
    }
    "today"
  }.getOrDefault("")
}

fun formatVideoSubtitle(video: VideoItem): String {
  return listOf(formatViews(video.views), formatAgo(video.published))
    .filter { it.isNotEmpty() }
    .joinToString(" • ")
}

fun formatPlaylistDuration(minutes: Int): String {
  return if (minutes >= 60) {
    val h = minutes / 60
    val m = minutes % 60
    if (m > 0) "$h hr $m min" else "$h hr"
  } else {
    "$minutes min"
  }
}

fun thumbnailUrls(vid: String, useFrames: Boolean): Pair<String, String> {
  val frame = "https://i.ytimg.com/vi/$vid/hq2.jpg"
  val regular = "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
  return if (useFrames) frame to regular else regular to regular
}

private val AVATAR_COLORS = listOf(
  Color(0xFFE65100),
  Color(0xFF1565C0),
  Color(0xFF2E7D32),
  Color(0xFF6A1B9A),
  Color(0xFFC62828),
  Color(0xFF00838F),
  Color(0xFF4527A0),
  Color(0xFFAD1457),
)

fun channelAvatarColor(channel: String): Color {
  val idx = abs(channel.hashCode()) % AVATAR_COLORS.size
  return AVATAR_COLORS[idx]
}

fun channelInitial(channel: String): String {
  return channel.trim().firstOrNull()?.uppercase() ?: "H"
}

fun shareVideo(context: Context, video: VideoItem) {
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, video.title)
    putExtra(
      Intent.EXTRA_TEXT,
      "${video.title} — ${video.channel}\nhttps://hackertube.org/watch/${video.vid}\nhttps://www.youtube.com/watch?v=${video.vid}\n\nWatch on HackerTube Android (no sign-in, PiP & lock-screen audio):\nhttps://github.com/Kalpeshw777/HackerTube/releases/latest",
    )
  }
  context.startActivity(Intent.createChooser(shareIntent, "Share video"))
  PostHog.capture(
    event = "video_shared",
    properties = mapOf("video_id" to video.vid, "channel" to video.channel),
  )
}

fun shareApp(context: Context) {
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, "HackerTube for Android")
    putExtra(
      Intent.EXTRA_TEXT,
      "Check out HackerTube — watch the YouTube talks founders, engineers & creators actually recommend (zero sign-in, Picture-in-Picture & lock-screen audio):\nhttps://github.com/Kalpeshw777/HackerTube/releases/latest",
    )
  }
  context.startActivity(Intent.createChooser(shareIntent, "Share HackerTube"))
  PostHog.capture(event = "app_shared")
}

fun openExternalUrl(context: Context, url: String) {
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
  }
}

fun openOnYouTube(context: Context, vid: String) {
  openExternalUrl(context, "https://www.youtube.com/watch?v=$vid")
}

fun openPlayAllOnYouTube(context: Context, vids: List<String>) {
  val ids = vids.distinct().take(50)
  if (ids.isEmpty()) return
  openExternalUrl(context, "https://www.youtube.com/watch_videos?video_ids=${ids.joinToString(",")}")
}
