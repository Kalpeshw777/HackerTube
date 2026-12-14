package org.hackertube.app.ui.browse

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.derivedStateOf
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
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.FilterBottomSheet
import org.hackertube.app.ui.common.LiquidGlassChip
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoCard
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseListScreen(
  repository: HackerTubeRepository,
  title: String,
  areaId: String,
  catId: String,
  initialFilters: VideoFilters,
  onBack: () -> Unit,
  onOpenVideo: (VideoItem) -> Unit,
  onPlayQueue: (List<VideoItem>, String) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }
  val listState = rememberLazyListState()

  var filters by remember { mutableStateOf(initialFilters) }
  var showFilterSheet by remember { mutableStateOf(false) }
  var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var isLoadingMore by remember { mutableStateOf(false) }
  var endReached by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  fun loadInitial() {
    scope.launch {
      isLoading = true
      errorMsg = null
      endReached = false
      runCatching {
        repository.getList(
          cat = catId,
          area = if (catId.isEmpty()) areaId else "",
          filters = filters,
          offset = 0,
          n = 24,
        )
      }.onSuccess {
        videos = it
        endReached = it.isEmpty()
        repository.local.cacheVideos(it)
      }.onFailure {
        errorMsg = it.message ?: "Failed to load"
      }
      isLoading = false
    }
  }

  fun loadMore() {
    if (isLoading || isLoadingMore || endReached) return
    scope.launch {
      isLoadingMore = true
      runCatching {
        repository.getList(
          cat = catId,
          area = if (catId.isEmpty()) areaId else "",
          filters = filters,
          offset = videos.size,
          n = 24,
        )
      }.onSuccess { more ->
        if (more.isEmpty()) {
          endReached = true
        } else {
          val existing = videos.mapTo(HashSet(videos.size)) { it.vid }
          videos = videos + more.filter { it.vid !in existing }
          repository.local.cacheVideos(more)
        }
      }
      isLoadingMore = false
    }
  }

  LaunchedEffect(areaId, catId, filters) {
    loadInitial()
  }

  val shouldLoadMore by remember {
    derivedStateOf {
      val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      videos.isNotEmpty() && lastVisible >= videos.size - 4
    }
  }
  LaunchedEffect(shouldLoadMore) { if (shouldLoadMore) loadMore() }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet
  val likedSet = library.likedSet
  val savedSet = library.savedSet

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (videos.isNotEmpty()) {
            FilledTonalButton(
              onClick = { onPlayQueue(videos, title) },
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
      ActiveFilterRow(
        filters = filters,
        onOpenFilterSheet = { showFilterSheet = true },
        onUpdateFilters = { filters = it },
      )

      when {
        isLoading && videos.isEmpty() -> {
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        errorMsg != null && videos.isEmpty() -> {
          Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
              modifier = Modifier
                .liquidGlass(palette = palette, shape = RoundedCornerShape(24.dp), elevated = true)
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(errorMsg.orEmpty())
              Spacer(Modifier.height(10.dp))
              Button(onClick = ::loadInitial) { Text("Retry") }
            }
          }
        }
        videos.isEmpty() -> {
          Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
              text = if (filters.hasNarrowingFilters) "No videos match these filters." else "Nothing here yet.",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        else -> {
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1f),
          ) {
            items(videos, key = { it.vid }, contentType = { "video_card" }) { video ->
              VideoCard(
                video = video,
                useFrames = useFrames,
                isWatchLater = video.vid in watchLaterSet,
                isLiked = video.vid in likedSet,
                isSaved = video.vid in savedSet,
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
            if (isLoadingMore) {
              item(key = "loading-more", contentType = "footer") {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
              }
            }
          }
        }
      }
    }
  }

  if (showFilterSheet) {
    FilterBottomSheet(
      initial = filters,
      onApply = { filters = it },
      onDismiss = { showFilterSheet = false },
      isListing = true,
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

@Composable
fun ActiveFilterRow(
  filters: VideoFilters,
  onOpenFilterSheet: () -> Unit,
  onUpdateFilters: (VideoFilters) -> Unit,
) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item(key = "filters", contentType = "chip") {
      LiquidGlassChip(
        label = "Filters",
        selected = filters.hasActiveFilters,
        onClick = onOpenFilterSheet,
        leadingIcon = {
          Icon(
            Icons.Outlined.Tune,
            contentDescription = null,
            tint = HackerOrange,
            modifier = Modifier.size(16.dp),
          )
        },
      )
    }
    if (filters.dur.isNotEmpty()) {
      item(key = "dur", contentType = "chip") {
        LiquidGlassChip(
          label = "Duration: ${filters.dur}",
          selected = true,
          onClick = { onUpdateFilters(filters.copy(dur = "")) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
    if (filters.type.isNotEmpty()) {
      item(key = "type", contentType = "chip") {
        LiquidGlassChip(
          label = filters.type.replaceFirstChar { it.uppercase() },
          selected = true,
          onClick = { onUpdateFilters(filters.copy(type = "")) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
    if (filters.date.isNotEmpty()) {
      item(key = "date", contentType = "chip") {
        LiquidGlassChip(
          label = filters.date,
          selected = true,
          onClick = { onUpdateFilters(filters.copy(date = "")) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
    if (filters.gems) {
      item(key = "gems", contentType = "chip") {
        LiquidGlassChip(
          label = "Hidden gems",
          selected = true,
          onClick = { onUpdateFilters(filters.copy(gems = false)) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
    if (filters.evergreen) {
      item(key = "evergreen", contentType = "chip") {
        LiquidGlassChip(
          label = "Evergreen",
          selected = true,
          onClick = { onUpdateFilters(filters.copy(evergreen = false)) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
    if (filters.sort.isNotEmpty()) {
      item(key = "sort", contentType = "chip") {
        LiquidGlassChip(
          label = "Sort: ${filters.sort}",
          selected = true,
          onClick = { onUpdateFilters(filters.copy(sort = "")) },
          trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) },
        )
      }
    }
  }
}
