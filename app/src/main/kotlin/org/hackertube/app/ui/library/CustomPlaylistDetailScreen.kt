package org.hackertube.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.CreatePlaylistDialog
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPlaylistDetailScreen(
  repository: HackerTubeRepository,
  playlistId: String,
  onBack: () -> Unit,
  onOpenVideoFromQueue: (vid: String, queue: List<String>, title: String) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  val playlist = library.customPlaylists.find { it.id == playlistId }
  var showRename by remember { mutableStateOf(false) }
  var showDelete by remember { mutableStateOf(false) }
  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  LaunchedEffect(playlist?.videoIds) {
    val ids = playlist?.videoIds ?: emptyList()
    val missing = ids.filter { repository.local.getCachedVideo(it) == null }
    if (missing.isNotEmpty()) repository.resolveVideos(missing)
  }

  val videos = remember(playlist, library.videoCache) {
    playlist?.videoIds?.mapNotNull { repository.local.getCachedVideo(it) } ?: emptyList()
  }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text(playlist?.name ?: "Playlist", fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (playlist != null) {
            IconButton(onClick = { showRename = true }) {
              Icon(Icons.Default.Edit, contentDescription = "Rename playlist")
            }
            IconButton(onClick = { showDelete = true }) {
              Icon(Icons.Default.DeleteOutline, contentDescription = "Delete playlist")
            }
          }
        },
      )
    },
  ) { padding ->
    if (playlist == null) {
      Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Text("Playlist not found.")
      }
      return@Scaffold
    }

    val queue = remember(videos) { videos.map { it.vid } }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item(key = "pl-head", contentType = "header") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp), elevated = true)
            .padding(16.dp),
        ) {
          Text(playlist.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Local playlist · ${videos.size} video${if (videos.size == 1) "" else "s"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (videos.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = { onOpenVideoFromQueue(queue.first(), queue, playlist.name) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Play all")
            }
          }
        }
      }

      if (videos.isEmpty()) {
        item(key = "empty", contentType = "empty") {
          Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
              text = "No videos yet. Use \"Save\" on any video to add it here.",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        itemsIndexed(videos, key = { _, v -> v.vid }, contentType = { _, _ -> "video_row" }) { index, video ->
          VideoRowCard(
            video = video,
            useFrames = useFrames,
            isWatchLater = video.vid in watchLaterSet,
            indexNumber = index + 1,
            onClick = { onOpenVideoFromQueue(video.vid, queue, playlist.name) },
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

  if (showRename && playlist != null) {
    CreatePlaylistDialog(
      title = "Rename playlist",
      initialName = playlist.name,
      onDismiss = { showRename = false },
      onCreate = { newName ->
        scope.launch { repository.local.renamePlaylist(playlist.id, newName) }
        showRename = false
      },
    )
  }

  if (showDelete && playlist != null) {
    AlertDialog(
      onDismissRequest = { showDelete = false },
      title = { Text("Delete \"${playlist.name}\"?") },
      text = { Text("This removes the playlist from your device. Videos stay in HackerTube.") },
      confirmButton = {
        TextButton(onClick = {
          scope.launch {
            repository.local.deletePlaylist(playlist.id)
            onBack()
          }
          showDelete = false
        }) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { showDelete = false }) { Text("Cancel") }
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
