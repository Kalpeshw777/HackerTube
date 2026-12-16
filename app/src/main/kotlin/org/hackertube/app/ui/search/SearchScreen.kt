package org.hackertube.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.posthog.PostHog
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.data.network.ApiHttpException
import org.hackertube.app.ui.browse.ActiveFilterRow
import org.hackertube.app.ui.common.FilterBottomSheet
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
  repository: HackerTubeRepository,
  initialQuery: String,
  onBack: () -> Unit,
  onOpenVideo: (VideoItem) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }
  val keyboard = LocalSoftwareKeyboardController.current
  val focusRequester = remember { FocusRequester() }

  var queryText by remember { mutableStateOf(initialQuery) }
  var submittedQuery by remember { mutableStateOf(initialQuery) }
  var filters by remember { mutableStateOf(VideoFilters()) }
  var showFilterSheet by remember { mutableStateOf(false) }

  var results by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
  var weakMatch by remember { mutableStateOf(false) }
  var isSearching by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
  var playlistSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  fun executeSearch(q: String, activeFilters: VideoFilters = filters) {
    val clean = q.trim()
    if (clean.isEmpty()) return
    submittedQuery = clean
    queryText = clean
    keyboard?.hide()
    scope.launch {
      isSearching = true
      errorMsg = null
      repository.local.addSearchQuery(clean)
      runCatching { repository.search(clean, activeFilters) }
        .onSuccess { res ->
          results = res.results
          weakMatch = res.weak
          repository.local.cacheVideos(res.results)
          PostHog.capture(
            event = "search_performed",
            properties = mapOf(
              "query_length" to clean.length,
              "result_count" to res.results.size,
              "weak_match" to res.weak,
              "has_filters" to (activeFilters != VideoFilters()),
            ),
          )
        }
        .onFailure { err ->
          errorMsg = if (err is ApiHttpException && (err.statusCode == 429 || err.statusCode == 503)) {
            "Lots of searches right now. Give it a minute and try again."
          } else {
            err.message ?: "Search failed"
          }
        }
      isSearching = false
    }
  }

  LaunchedEffect(initialQuery) {
    if (initialQuery.isNotBlank()) {
      executeSearch(initialQuery)
    } else {
      runCatching { focusRequester.requestFocus() }
    }
  }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        title = {
          TextField(
            value = queryText,
            onValueChange = { queryText = it },
            placeholder = { Text("Search HackerTube") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { executeSearch(queryText) }),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
              focusedIndicatorColor = Color.Transparent,
              unfocusedIndicatorColor = Color.Transparent,
            ),
            trailingIcon = {
              Row {
                if (queryText.isNotEmpty()) {
                  IconButton(onClick = {
                    queryText = ""
                    submittedQuery = ""
                    results = emptyList()
                    errorMsg = null
                  }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear")
                  }
                }
                IconButton(onClick = { executeSearch(queryText) }) {
                  Icon(Icons.Default.Search, contentDescription = "Search")
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .liquidGlass(palette = palette, shape = RoundedCornerShape(50), isChrome = true)
              .focusRequester(focusRequester),
          )
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (submittedQuery.isEmpty()) {
        if (library.recentSearches.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
              text = "Search by concept, topic, channel, or keyword.\nFor example: \"distributed systems\" or \"compilers\".",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Recent searches", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { scope.launch { repository.local.clearSearchHistory() } }) {
              Text("Clear all")
            }
          }
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(library.recentSearches, key = { it }, contentType = { "recent_search" }) { item ->
              ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(item) },
                leadingContent = { Icon(Icons.Default.History, contentDescription = null) },
                trailingContent = {
                  Row {
                    IconButton(onClick = { queryText = item }) {
                      Icon(Icons.Outlined.NorthWest, contentDescription = "Fill search")
                    }
                    IconButton(onClick = { scope.launch { repository.local.removeSearchQuery(item) } }) {
                      Icon(Icons.Default.Close, contentDescription = "Remove")
                    }
                  }
                },
                modifier = Modifier
                  .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp))
                  .clickable { executeSearch(item) },
              )
            }
          }
        }
      } else {
        ActiveFilterRow(
          filters = filters,
          onOpenFilterSheet = { showFilterSheet = true },
          onUpdateFilters = { next ->
            filters = next
            executeSearch(submittedQuery, next)
          },
        )

        when {
          isSearching -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          errorMsg != null -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          results.isEmpty() -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Text(
                text = "No videos match \"$submittedQuery\" with these filters.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          else -> {
            LazyColumn(
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(bottom = 24.dp),
            ) {
              if (weakMatch) {
                item(key = "weak-note", contentType = "note") {
                  Text(
                    text = "No strong matches for \"$submittedQuery\". Here are the closest videos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 6.dp)
                      .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp))
                      .padding(12.dp),
                  )
                }
              }
              items(results, key = { it.vid }, contentType = { "video_row" }) { video ->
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
      }
    }
  }

  if (showFilterSheet) {
    FilterBottomSheet(
      initial = filters,
      onApply = { next ->
        filters = next
        if (submittedQuery.isNotEmpty()) executeSearch(submittedQuery, next)
      },
      onDismiss = { showFilterSheet = false },
      isListing = false,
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
