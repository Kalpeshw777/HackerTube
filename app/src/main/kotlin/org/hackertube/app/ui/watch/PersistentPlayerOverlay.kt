package org.hackertube.app.ui.watch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.HnComment
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.player.PlaybackUiState
import org.hackertube.app.player.PlayerController
import org.hackertube.app.ui.common.ChannelAvatar
import org.hackertube.app.ui.common.SaveToPlaylistSheet
import org.hackertube.app.ui.common.VideoActionSheet
import org.hackertube.app.ui.common.VideoRowCard
import org.hackertube.app.ui.common.formatAgo
import org.hackertube.app.ui.common.formatViews
import org.hackertube.app.ui.common.openExternalUrl
import org.hackertube.app.ui.common.openOnYouTube
import org.hackertube.app.ui.common.shareVideo
import org.hackertube.app.ui.player.YouTubePlayerView
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LiquidBackdrop
import org.hackertube.app.ui.theme.LiquidBackdropState
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.LocalPerformanceConfig
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass
import org.hackertube.app.ui.theme.liquidGlassShadow

private val STANCE_LABELS = mapOf(
  "strong_rec" to "Strongly recommends",
  "rec" to "Recommends",
  "reference" to "Cites",
  "joke" to "Joke",
  "critical" to "Critical",
)

/**
 * Persistent YouTube-style player layer supporting:
 * 1) Full expanded Watch screen
 * 2) Floating Liquid Glass Mini-Player while browsing/swiping tabs
 * 3) System Picture-in-Picture (PiP) mode
 * Uses movableContentOf so the WebView never reloads or drops audio when switching modes.
 */
@Composable
fun PersistentPlayerOverlay(
  repository: HackerTubeRepository,
  playerController: PlayerController,
  backdropLayer: LiquidBackdropState?,
  isOnRootTabs: Boolean,
  onRequestPip: () -> Unit,
  onOpenCategory: (catId: String, catName: String) -> Unit,
  onOpenTagSearch: (tag: String) -> Unit,
  onOpenChannel: (channel: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val playback by playerController.state.collectAsState()
  val library by repository.libraryState.collectAsState()
  val perf = LocalPerformanceConfig.current
  val vid = playback.currentVid ?: return

  // Keep a single movable YouTubePlayerView instance across PiP / Expanded / Mini-Player
  val sharedPlayer = remember {
    movableContentOf { activeVid: String, isMini: Boolean, boxModifier: Modifier ->
      YouTubePlayerView(
        vid = activeVid,
        useFrames = library.settings.useVideoFrames,
        autoplay = library.settings.autoplayEmbed,
        isMiniMode = isMini,
        onWebViewReady = { wv -> playerController.attachWebView(wv) },
        onStateChanged = { state -> playerController.onYouTubeStateChanged(state) },
        modifier = boxModifier,
      )
    }
  }

  if (playback.isInPip) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      sharedPlayer(vid, true, Modifier.fillMaxSize())
    }
    return
  }

  BackHandler(enabled = playback.isExpanded) {
    playerController.minimize()
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Full Expanded Watch Sheet
    AnimatedVisibility(
      visible = playback.isExpanded,
      enter = slideInVertically(
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
        initialOffsetY = { it / 2 },
      ) + fadeIn(tween(150)),
      exit = slideOutVertically(
        animationSpec = spring(dampingRatio = 0.94f, stiffness = 520f),
        targetOffsetY = { it / 2 },
      ) + fadeOut(tween(130)),
      modifier = Modifier.fillMaxSize(),
    ) {
      ExpandedWatchSheet(
        repository = repository,
        playerController = playerController,
        playback = playback,
        playerContent = { sharedPlayer(vid, false, Modifier.fillMaxWidth().aspectRatio(16f / 9f)) },
        onMinimize = { playerController.minimize() },
        onRequestPip = onRequestPip,
        onOpenCategory = { id, name ->
          playerController.minimize()
          onOpenCategory(id, name)
        },
        onOpenTagSearch = { tag ->
          playerController.minimize()
          onOpenTagSearch(tag)
        },
        onOpenChannel = { ch ->
          playerController.minimize()
          onOpenChannel(ch)
        },
      )
    }

    // Floating Liquid Glass Mini-Player (docked cleanly above floating bottom nav bar)
    if (!playback.isExpanded) {
      val bottomOffset = if (isOnRootTabs) 86.dp else 12.dp
      FloatingLiquidMiniPlayer(
        playback = playback,
        backdropLayer = backdropLayer,
        playerThumb = {
          sharedPlayer(
            vid,
            true,
            Modifier
              .width(108.dp)
              .height(60.dp)
              .clip(RoundedCornerShape(14.dp)),
          )
        },
        onExpand = { playerController.expand() },
        onTogglePlayPause = { playerController.togglePlayPause() },
        onClose = { playerController.closePlayer() },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(start = 16.dp, end = 16.dp, bottom = bottomOffset),
      )
    }
  }
}

@Composable
private fun FloatingLiquidMiniPlayer(
  playback: PlaybackUiState,
  backdropLayer: LiquidBackdropState?,
  playerThumb: @Composable () -> Unit,
  onExpand: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val video = playback.currentVideo
  val shape = RoundedCornerShape(22.dp)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(72.dp)
      .liquidGlassShadow(cornerRadius = 22.dp, isDark = palette.isDark)
      .liquidGlass(palette = palette, shape = shape, isChrome = true, backdropLayer = backdropLayer)
      .clickable(onClick = onExpand)
      .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    playerThumb()
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = video?.title ?: "Loading video…",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = video?.channel ?: "HackerTube",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    IconButton(onClick = onTogglePlayPause) {
      Icon(
        imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
        contentDescription = if (playback.isPlaying) "Pause" else "Play",
      )
    }
    IconButton(onClick = onClose) {
      Icon(
        imageVector = Icons.Default.Close,
        contentDescription = "Close player",
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpandedWatchSheet(
  repository: HackerTubeRepository,
  playerController: PlayerController,
  playback: PlaybackUiState,
  playerContent: @Composable () -> Unit,
  onMinimize: () -> Unit,
  onRequestPip: () -> Unit,
  onOpenCategory: (catId: String, catName: String) -> Unit,
  onOpenTagSearch: (tag: String) -> Unit,
  onOpenChannel: (channel: String) -> Unit,
) {
  val context = LocalContext.current
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var descriptionExpanded by remember(playback.currentVid) { mutableStateOf(false) }
  var showCommentsSheet by remember { mutableStateOf(false) }
  var showPlaylistSheet by remember { mutableStateOf(false) }
  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet

  LiquidBackdrop {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Sticky top 16:9 player with Minimize & PiP controls
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding(),
        ) {
          playerContent()

          // Minimize button (top-left)
          Box(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp)
              .size(36.dp)
              .liquidBounceClick(pressedScale = 0.88f, onClick = onMinimize)
              .liquidGlass(
                palette = palette,
                shape = CircleShape,
                activeTint = Color.Black.copy(alpha = 0.56f),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Default.KeyboardArrowDown,
              contentDescription = "Minimize player",
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }

          // Picture-in-Picture button (top-right, clear of YouTube mute/cc buttons or compactly positioned)
          if (library.settings.pipEnabled) {
            Box(
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 52.dp, top = 8.dp)
                .size(36.dp)
                .liquidBounceClick(pressedScale = 0.88f, onClick = onRequestPip)
                .liquidGlass(
                  palette = palette,
                  shape = CircleShape,
                  activeTint = Color.Black.copy(alpha = 0.56f),
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Default.PictureInPictureAlt,
                contentDescription = "Picture-in-Picture",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (playback.queueVids.size > 1 && playback.queueIndex >= 0) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp), isChrome = true)
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = playback.queueTitle.ifEmpty { "Playing queue" },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Video ${playback.queueIndex + 1} of ${playback.queueVids.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row {
              IconButton(onClick = { playerController.playPrev() }, enabled = playback.canPlayPrev) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous video")
              }
              IconButton(onClick = { playerController.playNext() }, enabled = playback.canPlayNext) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next video")
              }
            }
          }
        }

        val detail = playback.detail
        when {
          playback.isLoading && detail == null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          playback.errorMsg != null && detail == null -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Column(
                modifier = Modifier
                  .liquidGlass(palette = palette, shape = RoundedCornerShape(24.dp), elevated = true)
                  .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(playback.errorMsg.orEmpty())
                Spacer(Modifier.height(10.dp))
                Button(onClick = { playerController.retryCurrent() }) { Text("Retry") }
              }
            }
          }
          detail != null -> {
            val video = detail.video
            val comments = detail.comments
            val isLiked = video.vid in library.likedSet
            val isDisliked = video.vid in library.dislikedSet
            val isLater = video.vid in library.watchLaterSet
            val isSaved = video.vid in library.savedSet
            val isSubscribed = video.channel in library.subscribedSet

            LazyColumn(
              modifier = Modifier
                .weight(1f)
                .navigationBarsPadding(),
              contentPadding = PaddingValues(bottom = 24.dp),
            ) {
              item(key = "watch-meta", contentType = "watch_meta") {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                  Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(Modifier.height(6.dp))

                  val topStats = remember(video.vid, video.views, video.published, video.contentType, video.shelfLife) {
                    listOf(
                      formatViews(video.views),
                      formatAgo(video.published),
                      video.contentType,
                      video.shelfLife,
                    ).filter { it.isNotEmpty() }.joinToString(" · ")
                  }

                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { descriptionExpanded = !descriptionExpanded },
                  ) {
                    Text(
                      text = topStats,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (descriptionExpanded) "less" else "...more",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = HackerOrange,
                    )
                  }

                  Spacer(Modifier.height(14.dp))

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .liquidGlass(palette = palette, shape = RoundedCornerShape(18.dp))
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenChannel(video.channel) },
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      ChannelAvatar(channel = video.channel, size = 38.dp)
                      Spacer(Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = video.channel,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        val hn = video.hn
                        val recLine = if (hn.recommenders > 0) {
                          "${hn.recommenders} HN recommender${if (hn.recommenders == 1) "" else "s"} · ${hn.first}–${hn.last}"
                        } else if (hn.mentions > 0) {
                          "Cited ${hn.mentions}× on HN, ${hn.first}–${hn.last}"
                        } else {
                          ""
                        }
                        if (recLine.isNotEmpty()) {
                          Text(
                            text = recLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isSubscribed) {
                      FilledTonalButton(
                        onClick = {
                          scope.launch {
                            repository.local.toggleSubscribeChannel(video.channel)
                            snackbar.showSnackbar("Unfollowed ${video.channel}")
                          }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                      ) {
                        Text("Following")
                      }
                    } else {
                      Button(
                        onClick = {
                          scope.launch {
                            repository.local.toggleSubscribeChannel(video.channel)
                            snackbar.showSnackbar("Following ${video.channel}")
                          }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                      ) {
                        Text("Follow")
                      }
                    }
                  }
                }

                LazyRow(
                  contentPadding = PaddingValues(horizontal = 14.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  item(key = "like-dislike", contentType = "pill") {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier
                        .height(38.dp)
                        .liquidGlass(palette = palette, shape = RoundedCornerShape(50)),
                    ) {
                      Row(
                        modifier = Modifier
                          .liquidBounceClick(pressedScale = 0.92f) {
                            scope.launch {
                              val liked = repository.local.toggleLike(video)
                              snackbar.showSnackbar(if (liked) "Added to Liked videos" else "Removed from Liked videos")
                            }
                          }
                          .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                          contentDescription = "Like",
                          tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                          text = if (isLiked) "Liked" else "Like",
                          style = MaterialTheme.typography.labelLarge,
                          color = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        )
                      }
                      VerticalDivider(
                        modifier = Modifier.height(20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                      )
                      Box(
                        modifier = Modifier
                          .liquidBounceClick(pressedScale = 0.90f) {
                            scope.launch {
                              val disliked = repository.local.toggleDislike(video)
                              snackbar.showSnackbar(if (disliked) "Disliked" else "Removed dislike")
                            }
                          }
                          .padding(horizontal = 12.dp, vertical = 8.dp),
                      ) {
                        Icon(
                          imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                          contentDescription = "Dislike",
                          tint = if (isDisliked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }

                  item(key = "watch-later", contentType = "pill") {
                    GlassActionPill(
                      icon = if (isLater) Icons.Filled.Check else Icons.Outlined.WatchLater,
                      label = if (isLater) "In Watch later" else "Watch later",
                      active = isLater,
                      onClick = {
                        scope.launch {
                          val added = repository.local.toggleWatchLater(video)
                          snackbar.showSnackbar(if (added) "Saved to Watch later" else "Removed from Watch later")
                        }
                      },
                    )
                  }

                  item(key = "save", contentType = "pill") {
                    GlassActionPill(
                      icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                      label = if (isSaved) "Saved" else "Save",
                      active = isSaved,
                      onClick = {
                        scope.launch {
                          val added = repository.local.toggleSaved(video)
                          snackbar.showSnackbar(if (added) "Saved to Saved videos" else "Removed from Saved videos")
                        }
                      },
                    )
                  }

                  item(key = "playlist", contentType = "pill") {
                    GlassActionPill(
                      icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                      label = "Playlist",
                      active = false,
                      onClick = { showPlaylistSheet = true },
                    )
                  }

                  item(key = "pip", contentType = "pill") {
                    GlassActionPill(
                      icon = Icons.Default.PictureInPictureAlt,
                      label = "PiP",
                      active = false,
                      onClick = onRequestPip,
                    )
                  }

                  item(key = "share", contentType = "pill") {
                    GlassActionPill(
                      icon = Icons.Default.Share,
                      label = "Share",
                      active = false,
                      onClick = { shareVideo(context, video) },
                    )
                  }

                  item(key = "youtube", contentType = "pill") {
                    GlassActionPill(
                      icon = Icons.AutoMirrored.Filled.OpenInNew,
                      label = "YouTube",
                      active = false,
                      onClick = { openOnYouTube(context, video.vid) },
                    )
                  }
                }

                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .liquidGlass(palette = palette, shape = RoundedCornerShape(20.dp))
                    .clickable { descriptionExpanded = !descriptionExpanded }
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    .padding(14.dp),
                ) {
                  if (video.summary.isNotBlank()) {
                    Text(
                      text = video.summary,
                      style = MaterialTheme.typography.bodyMedium,
                      maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (video.whyHn.isNotBlank() && (descriptionExpanded || video.summary.isBlank())) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                      text = "Why HN likes it: ${video.whyHn}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (descriptionExpanded && (video.categories.isNotEmpty() || video.tags.isNotEmpty())) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      video.categories.forEach { cat ->
                        AssistChip(
                          onClick = { onOpenCategory(cat.id, cat.name) },
                          label = { Text(cat.name) },
                        )
                      }
                      video.tags.forEach { tag ->
                        AssistChip(
                          onClick = { onOpenTagSearch(tag) },
                          label = { Text("#${tag.replace(" ", "")}") },
                        )
                      }
                    }
                  }
                  if (!descriptionExpanded) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = "Tap for Why HN likes it & topics",
                      style = MaterialTheme.typography.labelSmall,
                      color = HackerOrange,
                    )
                  }
                }

                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .liquidBounceClick(enabled = comments.isNotEmpty()) { showCommentsSheet = true }
                    .liquidGlass(palette = palette, shape = RoundedCornerShape(20.dp))
                    .padding(14.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        Icons.Outlined.Forum,
                        contentDescription = null,
                        tint = HackerOrange,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(8.dp))
                      Text(
                        text = "Hacker News comments (${comments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    if (comments.isNotEmpty()) {
                      Text(
                        text = "View all",
                        style = MaterialTheme.typography.labelMedium,
                        color = HackerOrange,
                      )
                    }
                  }
                  val topComment = comments.firstOrNull()
                  if (topComment != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                      text = "@${topComment.author} · ${topComment.ym.take(4)}: ${topComment.text.replace("[VIDEO]", "▶ video").replace("[LINK]", "link")}",
                      style = MaterialTheme.typography.bodySmall,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  } else if (!playback.isLoading) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = "No labeled HN comments loaded.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                  text = "Up next",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
              }

              items(playback.related, key = { it.vid }, contentType = { "video_row" }) { relVideo ->
                VideoRowCard(
                  video = relVideo,
                  useFrames = useFrames,
                  isWatchLater = relVideo.vid in watchLaterSet,
                  onClick = { playerController.openVideo(relVideo) },
                  onToggleWatchLater = {
                    scope.launch {
                      val added = repository.local.toggleWatchLater(relVideo)
                      snackbar.showSnackbar(if (added) "Saved to Watch later" else "Removed from Watch later")
                    }
                  },
                  onMoreClick = { actionSheetVideo = relVideo },
                )
              }
            }
          }
        }
      }

      SnackbarHost(
        hostState = snackbar,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      )
    }
  }

  if (showCommentsSheet && playback.detail != null) {
    val comments = playback.detail.comments
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showCommentsSheet = false },
      sheetState = sheetState,
      containerColor = palette.glassElevated,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${comments.size} HN comment${if (comments.size == 1) "" else "s"}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { showCommentsSheet = false }) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          items(comments, key = { it.id }, contentType = { "comment" }) { comment ->
            HnCommentCard(
              comment = comment,
              onOpenOnHn = {
                openExternalUrl(context, "https://news.ycombinator.com/item?id=${comment.id}")
              },
            )
          }
        }
      }
    }
  }

  if (showPlaylistSheet && playback.detail != null) {
    val video = playback.detail.video
    SaveToPlaylistSheet(
      video = video,
      library = library,
      onDismiss = { showPlaylistSheet = false },
      onToggleWatchLater = { scope.launch { repository.local.toggleWatchLater(video) } },
      onToggleSaved = { scope.launch { repository.local.toggleSaved(video) } },
      onTogglePlaylist = { pl -> scope.launch { repository.local.toggleVideoInPlaylist(pl.id, video) } },
      onCreatePlaylist = { name ->
        scope.launch {
          repository.local.createPlaylist(name, initialVideo = video)
          snackbar.showSnackbar("Added to \"$name\"")
        }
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
      onOpenSaveToPlaylist = {
        actionSheetVideo = null
        showPlaylistSheet = true
      },
      onToggleSubscribe = { scope.launch { repository.local.toggleSubscribeChannel(video.channel) } },
    )
  }
}

@Composable
private fun GlassActionPill(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val activeTint = if (active) HackerOrange.copy(alpha = if (palette.isDark) 0.28f else 0.18f) else null

  Row(
    modifier = Modifier
      .height(38.dp)
      .liquidBounceClick(pressedScale = 0.93f, onClick = onClick)
      .liquidGlass(palette = palette, shape = RoundedCornerShape(50), activeTint = activeTint)
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      icon,
      contentDescription = null,
      tint = if (active) HackerOrange else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(6.dp))
    Text(
      label,
      style = MaterialTheme.typography.labelLarge,
      color = if (active) HackerOrange else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
private fun HnCommentCard(
  comment: HnComment,
  onOpenOnHn: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .liquidGlass(palette = palette, shape = RoundedCornerShape(16.dp))
      .padding(12.dp),
  ) {
    Text(
      text = "@${comment.author} · ${comment.ym.take(4)} · in \"${comment.story}\"",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))

    val styledBody = remember(comment.text) {
      buildAnnotatedString {
        val raw = comment.text
        var idx = 0
        val regex = Regex("\\[(VIDEO|LINK)]")
        for (match in regex.findAll(raw)) {
          if (match.range.first > idx) {
            append(raw.substring(idx, match.range.first))
          }
          val label = if (match.groupValues[1] == "VIDEO") " ▶ this video " else " link "
          withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = HackerOrange)) {
            append(label)
          }
          idx = match.range.last + 1
        }
        if (idx < raw.length) append(raw.substring(idx))
      }
    }

    Text(text = styledBody, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(8.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
      ) {
        Text(
          text = STANCE_LABELS[comment.stance] ?: comment.stance,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (comment.stance == "strong_rec") FontWeight.Bold else FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      TextButton(onClick = onOpenOnHn, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
        Text("View on HN", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
