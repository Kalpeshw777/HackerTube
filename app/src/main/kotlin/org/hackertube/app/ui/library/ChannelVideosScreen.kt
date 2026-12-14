package org.hackertube.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.ChannelAvatar
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelVideosScreen(
  repository: HackerTubeRepository,
  channelName: String,
  onBack: () -> Unit,
  onOpenVideo: (VideoItem) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  val isSubscribed = channelName in library.subscribedSet
  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  LaunchedEffect(channelName) {
    isLoading = true
    val cachedMatches = library.videoCache.values.filter { it.channel.equals(channelName, ignoreCase = true) }
    val apiMatches = runCatching { repository.search(channelName).results }
      .getOrDefault(emptyList())
      .filter { it.channel.equals(channelName, ignoreCase = true) }
    val combined = (apiMatches + cachedMatches).distinctBy { it.vid }
    videos = combined
    repository.local.cacheVideos(combined)
    isLoading = false
  }

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text(channelName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item(key = "chan-header", contentType = "header") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp), elevated = true)
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ChannelAvatar(channel = channelName, size = 50.dp)
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(channelName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
              text = "${videos.size} HN-recommended video${if (videos.size == 1) "" else "s"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (isSubscribed) {
            FilledTonalButton(onClick = { scope.launch { repository.local.toggleSubscribeChannel(channelName) } }) {
              Text("Following")
            }
          } else {
            Button(onClick = { scope.launch { repository.local.toggleSubscribeChannel(channelName) } }) {
              Text("Follow")
            }
          }
        }
      }

      if (isLoading && videos.isEmpty()) {
        item(key = "loading", contentType = "loading") {
          Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
      } else if (videos.isEmpty()) {
        item(key = "empty", contentType = "empty") {
          Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No videos found for this channel.", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      } else {
        items(videos, key = { it.vid }, contentType = { "video_row" }) { video ->
          VideoRowCard(
            video = video,
            useFrames = useFrames,
            isWatchLater = video.vid in watchLaterSet,
            onClick = { onOpenVideo(video) },
            onToggleWatchLater = {
              scope.launch {
                val added = repository.local.toggleWatchLater(video)
                snackbar.showSnackbar(if (added) "Saved to Watch later" else "Removed from Watch later")
              }
            },
            onMoreClick = { actionSheetVideo = video },
          )
        }
      }
    }
  }

  actionSheetVideo?.let { video ->
    VideoActionSheet(
      video = video,
      library = library,
      onDismiss = { actionSheetVideo = null },
      onToggleLike = { scope.launch { repository.local.toggleLike(video) } },
      onToggleDislike = { scope.launch { repository.local.toggleDislike(video) } },
      onToggleWatchLater = { scope.launch { repository.local.toggleWatchLater(video) } },
      onToggleSaved = { scope.launch { repository.local.toggleSaved(video) } },
      onOpenSaveToPlaylist = { playlistSheetVideo = video },
      onToggleSubscribe = { scope.launch { repository.local.toggleSubscribeChannel(video.channel) } },
    )
  }

  playlistSheetVideo?.let { video ->
    SaveToPlaylistSheet(
      video = video,
      library = library,
      onDismiss = { playlistSheetVideo = null },
      onToggleWatchLater = { scope.launch { repository.local.toggleWatchLater(video) } },
      onToggleSaved = { scope.launch { repository.local.toggleSaved(video) } },
      onTogglePlaylist = { pl -> scope.launch { repository.local.toggleVideoInPlaylist(pl.id, video) } },
      onCreatePlaylist = { name -> scope.launch { repository.local.createPlaylist(name, initialVideo = video) } },
    )
  }
}
