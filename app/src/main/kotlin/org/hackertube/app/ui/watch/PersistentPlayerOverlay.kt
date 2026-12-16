package org.hackertube.app.ui.watch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Speed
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.HnComment
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.player.PlaybackUiState
import org.hackertube.app.player.PlayerController
import org.hackertube.app.ui.common.ChannelAvatar
import org.hackertube.app.ui.common.LiquidGlassChip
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
      val currentPlayback by playerController.state.collectAsState()
      YouTubePlayerView(
        vid = activeVid,
        useFrames = library.settings.useVideoFrames,
        autoplay = library.settings.autoplayEmbed,
        isMiniMode = isMini,
        playbackRate = currentPlayback.playbackSpeed,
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

    // YouTube-style Floating Corner Video Player (bottom-right square; swipe up or tap for full screen)
    if (!playback.isExpanded) {
      val bottomOffset = if (isOnRootTabs) 86.dp else 14.dp
      CornerFloatingVideoPlayer(
        playback = playback,
        backdropLayer = backdropLayer,
        playerThumb = {
          sharedPlayer(
            vid,
            true,
            Modifier
              .fillMaxWidth()
              .aspectRatio(16f / 9f),
          )
        },
        onExpand = { playerController.expand() },
        onTogglePlayPause = { playerController.togglePlayPause() },
        onClose = { playerController.closePlayer() },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = bottomOffset),
      )
    }
  }
}

@Composable
private fun CornerFloatingVideoPlayer(
  playback: PlaybackUiState,
  backdropLayer: LiquidBackdropState?,
  playerThumb: @Composable () -> Unit,
  onExpand: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val density = LocalDensity.current
  val video = playback.currentVideo
  val cardWidth = 164.dp
  val cardHeight = 126.dp
  val shape = RoundedCornerShape(20.dp)

  var parkOnLeft by remember { mutableStateOf(false) }
  var isDragging by remember { mutableStateOf(false) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  val expandThresholdPx = with(density) { 44.dp.toPx() }
  val dismissThresholdPx = with(density) { 52.dp.toPx() }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp),
  ) {
    val maxTravelX = with(density) { (maxWidth - cardWidth).coerceAtLeast(0.dp).toPx() }
    val parkedX = if (parkOnLeft) 0f else maxTravelX

    val animatedX by animateFloatAsState(
      targetValue = if (isDragging) (parkedX + dragOffsetX).coerceIn(0f, maxTravelX) else parkedX,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
      label = "cornerX",
    )
    val animatedY by animateFloatAsState(
      targetValue = if (isDragging) dragOffsetY.coerceIn(-with(density) { 120.dp.toPx() }, with(density) { 80.dp.toPx() }) else 0f,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = 440f),
      label = "cornerY",
    )
    val upProgress = (-animatedY / with(density) { 100.dp.toPx() }).coerceIn(0f, 1f)
    val dragScale = 1f + upProgress * 0.12f

    Column(
      modifier = Modifier
        .offset { IntOffset(animatedX.roundToInt(), animatedY.roundToInt()) }
        .width(cardWidth)
        .height(cardHeight)
        .graphicsLayer {
          scaleX = dragScale
          scaleY = dragScale
        }
        .liquidGlassShadow(cornerRadius = 20.dp, isDark = palette.isDark)
        .liquidGlass(palette = palette, shape = shape, isChrome = true, backdropLayer = backdropLayer)
        .pointerInput(maxTravelX) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startX = down.position.x
            val startY = down.position.y
            var totalDx = 0f
            var totalDy = 0f
            var dragging = false
            val slop = viewConfiguration.touchSlop

            while (true) {
              val event = awaitPointerEvent(pass = PointerEventPass.Initial)
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                if (dragging) {
                  change.consume()
                  when {
                    dragOffsetY < -expandThresholdPx -> onExpand()
                    dragOffsetY > dismissThresholdPx -> onClose()
                    abs(dragOffsetX) > maxTravelX * 0.35f -> parkOnLeft = (parkedX + dragOffsetX) < maxTravelX * 0.5f
                  }
                }
                isDragging = false
                dragOffsetX = 0f
                dragOffsetY = 0f
                break
              }
              totalDx = change.position.x - startX
              totalDy = change.position.y - startY
              if (!dragging && (abs(totalDx) > slop || abs(totalDy) > slop)) {
                dragging = true
                isDragging = true
              }
              if (dragging) {
                change.consume()
                if (abs(totalDy) >= abs(totalDx)) {
                  dragOffsetY = totalDy
                  dragOffsetX = 0f
                } else {
                  dragOffsetX = totalDx
                  dragOffsetY = 0f
                }
              }
            }
          }
        },
    ) {
      // Top 16:9 live video area (tap or swipe up to expand full screen)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
          .background(Color.Black)
          .clickable(onClick = onExpand),
      ) {
        playerThumb()
      }

      // Sleek compact Liquid Glass bar at bottom of the corner square
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(34.dp)
          .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(onClick = onTogglePlayPause),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (playback.isPlaying) "Pause" else "Play",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(17.dp),
          )
        }
        Spacer(Modifier.width(4.dp))
        Text(
          text = video?.title ?: "Playing",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onExpand),
        )
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(onClick = onClose),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close player",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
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
  val density = LocalDensity.current
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var descriptionExpanded by remember(playback.currentVid) { mutableStateOf(false) }
  var showCommentsSheet by remember { mutableStateOf(false) }
  var showPlaylistSheet by remember { mutableStateOf(false) }
  var showSpeedSheet by remember { mutableStateOf(false) }
  var showSleepSheet by remember { mutableStateOf(false) }
  var actionSheetVideo by remember { mutableStateOf<VideoItem?>(null) }

  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(playback.sleepTimerEndMs) {
    while (playback.sleepTimerEndMs != null) {
      nowMs = System.currentTimeMillis()
      delay(15_000L)
    }
  }

  val dragAnim = remember { Animatable(0f) }
  val minimizeThresholdPx = with(density) { 110.dp.toPx() }
  LaunchedEffect(playback.isExpanded) {
    if (playback.isExpanded) dragAnim.snapTo(0f)
  }

  val sheetNestedScroll = remember(minimizeThresholdPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (dragAnim.value > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
          val consumedY = available.y.coerceAtLeast(-dragAnim.value)
          scope.launch { dragAnim.snapTo((dragAnim.value + consumedY).coerceAtLeast(0f)) }
          return Offset(0f, consumedY)
        }
        return Offset.Zero
      }

      override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (available.y > 0f && source == NestedScrollSource.UserInput) {
          scope.launch { dragAnim.snapTo(dragAnim.value + available.y * 0.72f) }
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (dragAnim.value > 0f) {
          if (dragAnim.value > minimizeThresholdPx || (dragAnim.value > 32f && available.y > 700f)) {
            onMinimize()
          } else {
            dragAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
          }
          return available
        }
        return Velocity.Zero
      }
    }
  }

  val useFrames = library.settings.useVideoFrames
  val watchLaterSet = library.watchLaterSet
  val sheetDragRatio = (dragAnim.value / with(density) { 420.dp.toPx() }).coerceIn(0f, 1f)

  LiquidBackdrop(
    modifier = Modifier
      .graphicsLayer {
        val scale = 1f - sheetDragRatio * 0.14f
        translationY = dragAnim.value
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape((sheetDragRatio * 28f).dp)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .nestedScroll(sheetNestedScroll),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Sticky top 16:9 player with swipe-down-to-minimize, Minimize & PiP controls
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
            .pointerInput(minimizeThresholdPx) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var totalDx = 0f
                var totalDy = 0f
                var tracking = false
                val slop = viewConfiguration.touchSlop

                while (true) {
                  val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                  val change = event.changes.firstOrNull { it.id == down.id } ?: break
                  if (!change.pressed) {
                    if (tracking) {
                      change.consume()
                      if (dragAnim.value > minimizeThresholdPx) {
                        onMinimize()
                      } else {
                        scope.launch {
                          dragAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
                        }
                      }
                    }
                    break
                  }
                  val dx = change.position.x - change.previousPosition.x
                  val dy = change.position.y - change.previousPosition.y
                  totalDx += dx
                  totalDy += dy
                  if (!tracking) {
                    if (totalDy > slop && abs(totalDy) > abs(totalDx) * 1.25f) {
                      tracking = true
                    } else if (abs(totalDx) > slop * 1.4f || totalDy < -slop) {
                      break
                    }
                  }
                  if (tracking) {
                    change.consume()
                    val next = (dragAnim.value + dy).coerceAtLeast(0f)
                    scope.launch { dragAnim.snapTo(next) }
                  }
                }
              }
            },
        ) {
          playerContent()

          // Subtle iOS grabber pill at top center to indicate swipe-down gesture
          Box(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 6.dp)
              .size(width = 36.dp, height = 4.dp)
              .clip(RoundedCornerShape(50))
              .background(Color.White.copy(alpha = 0.45f)),
          )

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

                  item(key = "speed", contentType = "pill") {
                    val speed = playback.playbackSpeed
                    val speedLabel = if (speed == 1.0f) "Speed" else "${formatPlaybackSpeed(speed)}"
                    GlassActionPill(
                      icon = Icons.Outlined.Speed,
                      label = speedLabel,
                      active = speed != 1.0f,
                      onClick = { showSpeedSheet = true },
                    )
                  }

                  item(key = "sleep", contentType = "pill") {
                    val remainingMin = playback.sleepTimerEndMs?.let { end ->
                      (((end - nowMs).coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()
                    }
                    val sleepLabel = when {
                      playback.sleepAfterCurrentVideo -> "End of video"
                      remainingMin != null && remainingMin > 0 -> "${remainingMin}m"
                      else -> "Sleep"
                    }
                    val sleepActive = playback.sleepAfterCurrentVideo || (remainingMin != null && remainingMin > 0)
                    GlassActionPill(
                      icon = Icons.Outlined.Bedtime,
                      label = sleepLabel,
                      active = sleepActive,
                      onClick = { showSleepSheet = true },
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

  if (showSpeedSheet) {
    ModalBottomSheet(
      onDismissRequest = { showSpeedSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        Text(
          text = "Playback speed",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(14.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { speed ->
            LiquidGlassChip(
              label = formatPlaybackSpeed(speed),
              selected = playback.playbackSpeed == speed,
              onClick = {
                playerController.setPlaybackSpeed(speed)
                showSpeedSheet = false
              },
            )
          }
        }
      }
    }
  }

  if (showSleepSheet) {
    ModalBottomSheet(
      onDismissRequest = { showSleepSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        Text(
          text = "Sleep timer",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Automatically pause playback when the timer ends.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val noTimer = playback.sleepTimerEndMs == null && !playback.sleepAfterCurrentVideo
          LiquidGlassChip(
            label = "Off",
            selected = noTimer,
            onClick = {
              playerController.setSleepTimerMinutes(null)
              showSleepSheet = false
            },
          )
          listOf(15, 30, 45, 60).forEach { mins ->
            LiquidGlassChip(
              label = "$mins min",
              selected = false,
              onClick = {
                playerController.setSleepTimerMinutes(mins)
                showSleepSheet = false
                scope.launch { snackbar.showSnackbar("Sleep timer set for $mins minutes") }
              },
            )
          }
          LiquidGlassChip(
            label = "End of video",
            selected = playback.sleepAfterCurrentVideo,
            onClick = {
              playerController.setSleepAfterCurrentVideo(true)
              showSleepSheet = false
              scope.launch { snackbar.showSnackbar("Playback will stop after this video") }
            },
          )
        }
      }
    }
  }
}

private fun formatPlaybackSpeed(speed: Float): String {
  return if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"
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
