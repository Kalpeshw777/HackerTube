package org.hackertube.app.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.CollectionType
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalCollectionScreen(
  repository: HackerTubeRepository,
  type: CollectionType,
  onBack: () -> Unit,
  onOpenVideoFromQueue: (vid: String, queue: List<String>, title: String) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var filterQuery by remember { mutableStateOf("") }
  var showClearConfirm by remember { mutableStateOf(false) }
  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  val title = when (type) {
    CollectionType.HISTORY -> "Watch history"
    CollectionType.WATCH_LATER -> "Watch later"
    CollectionType.LIKED -> "Liked videos"
    CollectionType.SAVED -> "Saved videos"
  }

  val idsNewestFirst = remember(type, library) {
    when (type) {
      CollectionType.HISTORY -> library.history.map { it.video.vid }
      CollectionType.WATCH_LATER -> library.watchLaterIds.reversed()
      CollectionType.LIKED -> library.likedIds.reversed()
      CollectionType.SAVED -> library.savedIds.reversed()
    }
  }

  LaunchedEffect(idsNewestFirst) {
    val missing = idsNewestFirst.filter { repository.local.getCachedVideo(it) == null }
    if (missing.isNotEmpty()) {
      repository.resolveVideos(missing)
    }
  }

  val allVideos = remember(type, library, idsNewestFirst) {
    when (type) {
      CollectionType.HISTORY -> library.history.map { it.video }
      else -> idsNewestFirst.mapNotNull { repository.local.getCachedVideo(it) }
    }
  }

  val filteredVideos = remember(allVideos, filterQuery) {
    val q = filterQuery.trim().lowercase()
    if (q.isEmpty()) allVideos
    else allVideos.filter {
      it.title.lowercase().contains(q) || it.channel.lowercase().contains(q)
    }
  }

  val emptyMessage = when (type) {
    CollectionType.HISTORY -> "Videos you open will show up here."
    CollectionType.WATCH_LATER -> "Save videos to Watch later with the clock button on any video."
    CollectionType.LIKED -> "Videos you like will show up here and shape your Home feed."
    CollectionType.SAVED -> "Bookmark videos to keep them in Saved videos."
  }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("$title (${allVideos.size})", fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (type == CollectionType.HISTORY && allVideos.isNotEmpty()) {
            IconButton(onClick = { showClearConfirm = true }) {
              Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all history")
            }
          }
          if (filteredVideos.isNotEmpty()) {
            FilledTonalButton(
              onClick = {
                val queue = filteredVideos.map { it.vid }
                onOpenVideoFromQueue(queue.first(), queue, title)
              },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.padding(end = 8.dp),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Play all")
            }
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (allVideos.size > 4) {
        OutlinedTextField(
          value = filterQuery,
          onValueChange = { filterQuery = it },
          placeholder = { Text("Filter $title…") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp)),
        )
      }

      if (filteredVideos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = if (allVideos.isEmpty()) emptyMessage else "No matching videos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        val queue = remember(filteredVideos) { filteredVideos.map { it.vid } }
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          items(filteredVideos, key = { it.vid }, contentType = { "video_row" }) { video ->
            VideoRowCard(
              video = video,
              useFrames = useFrames,
              isWatchLater = video.vid in watchLaterSet,
              onClick = { onOpenVideoFromQueue(video.vid, queue, title) },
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

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear watch history?") },
      text = { Text("All watch history stored on this device will be cleared.") },
      confirmButton = {
        TextButton(onClick = {
          scope.launch { repository.local.clearHistory() }
          showClearConfirm = false
        }) {
          Text("Clear")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
      },
    )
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
      onRemoveFromHistory = if (type == CollectionType.HISTORY) {
        { scope.launch { repository.local.removeFromHistory(video.vid) } }
      } else {
        null
      },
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
