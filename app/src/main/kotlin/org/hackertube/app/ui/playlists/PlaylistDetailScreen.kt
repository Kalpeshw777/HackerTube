package org.hackertube.app.ui.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.PlaylistDetail
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.common.formatPlaylistDuration
import org.hackertube.app.ui.common.openPlayAllOnYouTube
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
  repository: HackerTubeRepository,
  slug: String,
  initialTitle: String,
  onBack: () -> Unit,
  onOpenVideoFromQueue: (vid: String, queue: List<String>, title: String) -> Unit,
) {
  val context = LocalContext.current
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var detail by remember { mutableStateOf<PlaylistDetail?>(null) }
  var isLoading by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  fun load() {
    scope.launch {
      isLoading = true
      errorMsg = null
      runCatching { repository.getPlaylist(slug) }
        .onSuccess {
          detail = it
          repository.local.cacheVideos(it.videos)
        }
        .onFailure { errorMsg = it.message ?: "Failed to load playlist" }
      isLoading = false
    }
  }

  LaunchedEffect(slug) { load() }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Text(
            text = detail?.title ?: initialTitle.ifEmpty { "Playlist" },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    when {
      isLoading && detail == null -> {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      errorMsg != null && detail == null -> {
        Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(errorMsg.orEmpty())
            Spacer(Modifier.height(10.dp))
            Button(onClick = ::load) { Text("Retry") }
          }
        }
      }
      detail != null -> {
        val pl = detail!!
        val allVids = remember(pl) { pl.videos.map { it.vid } }
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(padding),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          item(key = "header", contentType = "header") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp), elevated = true)
                .padding(14.dp),
            ) {
              PlaylistMosaicCover(
                vids = allVids.take(4),
                useFrames = useFrames,
                badgeText = "${pl.videos.size} videos · ${formatPlaylistDuration(pl.minutes)}",
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(14.dp))
              Text(pl.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Curated · ${pl.videos.size} videos · ${formatPlaylistDuration(pl.minutes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (pl.intro.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(pl.intro, style = MaterialTheme.typography.bodyMedium)
              }
              Spacer(Modifier.height(14.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = {
                    if (allVids.isNotEmpty()) {
                      onOpenVideoFromQueue(allVids.first(), allVids, pl.title)
                    }
                  },
                  enabled = allVids.isNotEmpty(),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Play all")
                }
                OutlinedButton(
                  onClick = { openPlayAllOnYouTube(context, allVids) },
                  enabled = allVids.isNotEmpty(),
                ) {
                  Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("YouTube")
                }
              }
            }
          }

          itemsIndexed(pl.videos, key = { _, v -> v.vid }, contentType = { _, _ -> "video_row" }) { index, video ->
            VideoRowCard(
              video = video,
              useFrames = useFrames,
              isWatchLater = video.vid in watchLaterSet,
              indexNumber = index + 1,
              extraLine = video.note,
              onClick = { onOpenVideoFromQueue(video.vid, allVids, pl.title) },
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
