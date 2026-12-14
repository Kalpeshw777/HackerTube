package org.hackertube.app.ui.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.common.LiquidGlassChip
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoCard
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

private enum class HomeMode(val label: String) {
  FOR_YOU("For you"),
  ALL("All videos"),
  LONGS("Longs (>1h)"),
  GEMS("Hidden gems"),
  RECENT("Recently rec'd"),
  EVERGREEN("Evergreen"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  repository: HackerTubeRepository,
  onOpenVideo: (VideoItem) -> Unit,
  onOpenBrowse: (title: String, filters: VideoFilters) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
  contentBottomPadding: Dp = 0.dp,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()

  var selectedMode by remember { mutableStateOf(HomeMode.FOR_YOU) }
  var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var isRefreshing by remember { mutableStateOf(false) }
  var isLoadingMore by remember { mutableStateOf(false) }
  var endReached by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  suspend fun fetchPage(offset: Int, mode: HomeMode): List<VideoItem> {
    return when (mode) {
      HomeMode.FOR_YOU -> repository.getHomeFeed(offset = offset, n = 24)
      HomeMode.ALL -> repository.getList(filters = VideoFilters(), offset = offset, n = 24)
      HomeMode.LONGS -> repository.getList(filters = VideoFilters(dur = "xlong"), offset = offset, n = 24)
      HomeMode.GEMS -> repository.getList(filters = VideoFilters(gems = true), offset = offset, n = 24)
      HomeMode.RECENT -> repository.getList(filters = VideoFilters(sort = "recent"), offset = offset, n = 24)
      HomeMode.EVERGREEN -> repository.getList(filters = VideoFilters(evergreen = true), offset = offset, n = 24)
    }
  }

  fun loadInitial(reroll: Boolean = false) {
    scope.launch {
      if (reroll) {
        isRefreshing = true
        if (selectedMode == HomeMode.FOR_YOU) repository.rerollSeed()
      } else {
        isLoading = true
      }
      errorMsg = null
      endReached = false
      runCatching { fetchPage(0, selectedMode) }
        .onSuccess { items ->
          videos = items.distinctBy { it.vid }
          endReached = items.isEmpty()
          repository.local.cacheVideos(items)
        }
        .onFailure { err ->
          errorMsg = err.message ?: "Failed to load videos"
        }
      isLoading = false
      isRefreshing = false
    }
  }

  fun loadMore() {
    if (isLoading || isLoadingMore || endReached) return
    scope.launch {
      isLoadingMore = true
      runCatching { fetchPage(videos.size, selectedMode) }
        .onSuccess { more ->
          if (more.isEmpty()) {
            endReached = true
          } else {
            val existing = videos.mapTo(HashSet(videos.size)) { it.vid }
            val fresh = more.filter { it.vid !in existing }
            videos = videos + fresh
            if (fresh.isEmpty() && more.size < 10) endReached = true
            repository.local.cacheVideos(more)
          }
        }
      isLoadingMore = false
    }
  }

  LaunchedEffect(selectedMode) {
    loadInitial(reroll = false)
  }

  val shouldLoadMore by remember {
    derivedStateOf {
      val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      videos.isNotEmpty() && lastVisible >= videos.size - 4
    }
  }

  LaunchedEffect(shouldLoadMore) {
    if (shouldLoadMore) loadMore()
  }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet
  val likedSet = library.likedSet
  val savedSet = library.savedSet

  Column(modifier = modifier.fillMaxSize()) {
    LazyRow(
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      item(key = "filter-btn", contentType = "chip") {
        LiquidGlassChip(
          label = "Filters",
          selected = false,
          onClick = { onOpenBrowse("All videos", VideoFilters()) },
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
      items(HomeMode.entries, key = { it.name }, contentType = { "chip" }) { mode ->
        LiquidGlassChip(
          label = mode.label,
          selected = selectedMode == mode,
          onClick = { selectedMode = mode },
        )
      }
    }

    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = { loadInitial(reroll = true) },
      modifier = Modifier.weight(1f),
    ) {
      when {
        isLoading && videos.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        errorMsg != null && videos.isEmpty() -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier
                .liquidGlass(palette = palette, shape = RoundedCornerShape(24.dp), elevated = true)
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Could not reach hackertube.org",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = errorMsg.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(14.dp))
              Button(onClick = { loadInitial(reroll = false) }) {
                Text("Retry")
              }
            }
          }
        }
        else -> {
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 2.dp, bottom = contentBottomPadding),
            modifier = Modifier.fillMaxSize(),
          ) {
            if (selectedMode == HomeMode.FOR_YOU && likedSet.isEmpty()) {
              item(key = "tip-banner", contentType = "banner") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .liquidGlass(palette = palette, shape = RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "No sign-in needed. Likes, watch history & saved lists stay on your device and shape this feed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            items(
              items = videos,
              key = { it.vid },
              contentType = { "video_card" },
            ) { video ->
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
                    onShowMessage(if (added) "Saved to Watch later" else "Removed from Watch later")
                  }
                },
                onMoreClick = { actionSheetVideo = video },
              )
            }

            if (isLoadingMore) {
              item(key = "loading-more", contentType = "footer") {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
              }
            } else if (endReached && videos.isNotEmpty()) {
              item(key = "end-footer", contentType = "footer") {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  TextButton(onClick = { loadInitial(reroll = true) }) {
                    Text("Refresh feed")
                  }
                }
              }
            }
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
      onToggleLike = {
        scope.launch {
          val liked = repository.local.toggleLike(video)
          onShowMessage(if (liked) "Added to Liked videos" else "Removed from Liked videos")
        }
      },
      onToggleDislike = {
        scope.launch {
          val disliked = repository.local.toggleDislike(video)
          onShowMessage(if (disliked) "Disliked video" else "Removed dislike")
        }
      },
      onToggleWatchLater = {
        scope.launch {
          val added = repository.local.toggleWatchLater(video)
          onShowMessage(if (added) "Saved to Watch later" else "Removed from Watch later")
        }
      },
      onToggleSaved = {
        scope.launch {
          val added = repository.local.toggleSaved(video)
          onShowMessage(if (added) "Saved to Saved videos" else "Removed from Saved videos")
        }
      },
      onOpenSaveToPlaylist = { playlistSheetVideo = video },
      onToggleSubscribe = {
        scope.launch {
          val sub = repository.local.toggleSubscribeChannel(video.channel)
          onShowMessage(if (sub) "Following ${video.channel}" else "Unfollowed ${video.channel}")
        }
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
      onCreatePlaylist = { name ->
        scope.launch {
          repository.local.createPlaylist(name = name, initialVideo = video)
          onShowMessage("Added to \"$name\"")
        }
      },
    )
  }
}
