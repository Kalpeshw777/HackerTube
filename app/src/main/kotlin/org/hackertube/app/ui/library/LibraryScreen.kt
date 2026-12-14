package org.hackertube.app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.CollectionType
import org.hackertube.app.data.model.CustomPlaylist
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.ChannelAvatar
import org.hackertube.app.ui.common.CreatePlaylistDialog
import org.hackertube.app.ui.common.LiquidGlassChip
import org.hackertube.app.ui.common.VideoThumbnail
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
  repository: HackerTubeRepository,
  onOpenCollection: (CollectionType) -> Unit,
  onOpenCustomPlaylist: (CustomPlaylist) -> Unit,
  onOpenChannel: (String) -> Unit,
  onOpenVideo: (VideoItem) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  topContentPadding: Dp = 0.dp,
  bottomContentPadding: Dp = 0.dp,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  var showCreatePlaylist by remember { mutableStateOf(false) }

  LaunchedEffect(library.watchLaterIds, library.likedIds, library.savedIds) {
    val needed = (library.watchLaterIds + library.likedIds + library.savedIds)
      .distinct()
      .filter { repository.local.getCachedVideo(it) == null }
    if (needed.isNotEmpty()) {
      repository.resolveVideos(needed)
    }
  }

  val historyVideos = remember(library.history) { library.history.map { it.video } }
  val watchLaterVideos = remember(library.watchLaterIds, library.videoCache) {
    library.watchLaterIds.reversed().mapNotNull { repository.local.getCachedVideo(it) }
  }
  val likedVideos = remember(library.likedIds, library.videoCache) {
    library.likedIds.reversed().mapNotNull { repository.local.getCachedVideo(it) }
  }
  val savedVideos = remember(library.savedIds, library.videoCache) {
    library.savedIds.reversed().mapNotNull { repository.local.getCachedVideo(it) }
  }
  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding + 16.dp),
  ) {
    item(key = "no-signin-header", contentType = "library_header") {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp)
          .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp), elevated = true)
          .padding(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Outlined.LockOpen,
              contentDescription = null,
              tint = HackerOrange,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "On-Device Library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "No account or sign-in required. Everything stays on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(onClick = onOpenSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings")
          }
        }

        Spacer(Modifier.height(10.dp))
        LiquidGlassChip(
          selected = library.settings.pauseWatchHistory,
          onClick = {
            scope.launch {
              repository.local.updateSettings {
                it.copy(pauseWatchHistory = !it.pauseWatchHistory)
              }
            }
          },
          leadingIcon = {
            Icon(
              imageVector = if (library.settings.pauseWatchHistory) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
              contentDescription = null,
              tint = HackerOrange,
              modifier = Modifier.size(16.dp),
            )
          },
          label = if (library.settings.pauseWatchHistory) "History paused" else "Recording history",
        )
      }
    }

    item(key = "section-history", contentType = "carousel") {
      LibraryCarouselSection(
        title = "History",
        count = library.history.size,
        icon = Icons.Default.History,
        videos = historyVideos.take(12),
        useFrames = useFrames,
        watchLaterSet = watchLaterSet,
        emptyText = "Videos you open will show up here.",
        onViewAll = { onOpenCollection(CollectionType.HISTORY) },
        onOpenVideo = onOpenVideo,
      )
    }

    item(key = "section-later", contentType = "carousel") {
      LibraryCarouselSection(
        title = "Watch later",
        count = library.watchLaterIds.size,
        icon = Icons.Default.WatchLater,
        videos = watchLaterVideos.take(12),
        useFrames = useFrames,
        watchLaterSet = watchLaterSet,
        emptyText = "Tap the clock icon on any video to save it for later.",
        onViewAll = { onOpenCollection(CollectionType.WATCH_LATER) },
        onOpenVideo = onOpenVideo,
      )
    }

    item(key = "section-liked", contentType = "carousel") {
      LibraryCarouselSection(
        title = "Liked videos",
        count = library.likedIds.size,
        icon = Icons.Default.ThumbUp,
        videos = likedVideos.take(12),
        useFrames = useFrames,
        watchLaterSet = watchLaterSet,
        emptyText = "Videos you like appear here and tune your Home feed.",
        onViewAll = { onOpenCollection(CollectionType.LIKED) },
        onOpenVideo = onOpenVideo,
      )
    }

    item(key = "section-saved", contentType = "carousel") {
      LibraryCarouselSection(
        title = "Saved videos",
        count = library.savedIds.size,
        icon = Icons.Default.Bookmark,
        videos = savedVideos.take(12),
        useFrames = useFrames,
        watchLaterSet = watchLaterSet,
        emptyText = "Bookmark talks you want to keep handy.",
        onViewAll = { onOpenCollection(CollectionType.SAVED) },
        onOpenVideo = onOpenVideo,
      )
    }

    item(key = "section-custom-playlists", contentType = "custom_playlists") {
      Column(modifier = Modifier.padding(top = 8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Your playlists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedButton(
            onClick = { showCreatePlaylist = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("New")
          }
        }

        if (library.customPlaylists.isEmpty()) {
          Text(
            text = "Create local playlists to organize talks by topic — no account needed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
          )
        } else {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            library.customPlaylists.forEach { pl ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .liquidBounceClick { onOpenCustomPlaylist(pl) }
                  .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp))
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = HackerOrange)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(pl.name, fontWeight = FontWeight.SemiBold)
                  Text(
                    "${pl.videoIds.size} video${if (pl.videoIds.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
              }
            }
          }
        }
      }
    }

    item(key = "section-channels", contentType = "channels") {
      Column(modifier = Modifier.padding(top = 12.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
          text = "Followed channels (${library.subscribedChannels.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        if (library.subscribedChannels.isEmpty()) {
          Text(
            text = "Follow channels from any video page to jump back to their talks.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            library.subscribedChannels.forEach { channel ->
              AssistChip(
                onClick = { onOpenChannel(channel) },
                leadingIcon = { ChannelAvatar(channel = channel, size = 20.dp) },
                label = { Text(channel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }
        }
      }
    }
  }

  if (showCreatePlaylist) {
    CreatePlaylistDialog(
      onDismiss = { showCreatePlaylist = false },
      onCreate = { name ->
        scope.launch { repository.local.createPlaylist(name) }
        showCreatePlaylist = false
      },
    )
  }
}

@Composable
private fun LibraryCarouselSection(
  title: String,
  count: Int,
  icon: ImageVector,
  videos: List<VideoItem>,
  useFrames: Boolean,
  watchLaterSet: Set<String>,
  emptyText: String,
  onViewAll: () -> Unit,
  onOpenVideo: (VideoItem) -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  Column(modifier = Modifier.padding(vertical = 8.dp)) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onViewAll)
        .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = HackerOrange, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
          text = if (count > 0) "$title ($count)" else title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      TextButton(onClick = onViewAll) {
        Text("View all")
      }
    }

    if (videos.isEmpty()) {
      Text(
        text = emptyText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
      )
    } else {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(videos, key = { it.vid }, contentType = { "carousel_card" }) { video ->
          Column(
            modifier = Modifier
              .width(172.dp)
              .liquidBounceClick { onOpenVideo(video) }
              .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp))
              .padding(8.dp),
          ) {
            VideoThumbnail(
              vid = video.vid,
              durationS = video.durationS,
              useFrames = useFrames,
              isWatchLater = video.vid in watchLaterSet,
              showWatchLaterOverlay = false,
              cornerRadius = 11.dp,
              decodeWidthPx = 320,
              decodeHeightPx = 180,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = video.title,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = video.channel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
