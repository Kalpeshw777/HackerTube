package org.hackertube.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.posthog.PostHog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.player.PlayerController
import org.hackertube.app.ui.browse.BrowseListScreen
import org.hackertube.app.ui.explore.ExploreScreen
import org.hackertube.app.ui.home.HomeScreen
import org.hackertube.app.ui.library.ChannelVideosScreen
import org.hackertube.app.ui.library.CustomPlaylistDetailScreen
import org.hackertube.app.ui.library.LibraryScreen
import org.hackertube.app.ui.library.LocalCollectionScreen
import org.hackertube.app.ui.playlists.PlaylistDetailScreen
import org.hackertube.app.ui.playlists.PlaylistsScreen
import org.hackertube.app.ui.search.SearchScreen
import org.hackertube.app.ui.settings.SettingsScreen
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LiquidBackdrop
import org.hackertube.app.ui.theme.LiquidBackdropState
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.LocalPerformanceConfig
import org.hackertube.app.ui.theme.captureLiquidBackdrop
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass
import org.hackertube.app.ui.theme.liquidGlassShadow
import org.hackertube.app.ui.theme.liquidHighlightPill
import org.hackertube.app.ui.theme.rememberLiquidBackdropLayer
import org.hackertube.app.ui.update.AppUpdateDialogHost
import org.hackertube.app.ui.watch.PersistentPlayerOverlay
import org.hackertube.app.update.AppUpdateManager

private enum class BottomTab(val label: String) {
  HOME("Home"),
  EXPLORE("Explore"),
  PLAYLISTS("Playlists"),
  LIBRARY("You"),
}

@Composable
fun MainNavigation(
  repository: HackerTubeRepository,
  playerController: PlayerController,
  updateManager: AppUpdateManager,
  onRequestPip: () -> Unit,
  deepLinkKey: NavKey? = null,
  onConsumeDeepLink: () -> Unit = {},
) {
  val backStack = rememberNavBackStack(Main)

  LaunchedEffect(deepLinkKey) {
    if (deepLinkKey != null) {
      if (deepLinkKey is WatchRoute) {
        playerController.openVideoById(deepLinkKey.vid, deepLinkKey.queueVids, deepLinkKey.queueTitle)
      } else {
        backStack.add(deepLinkKey)
      }
      onConsumeDeepLink()
    }
  }

  val isOnRootTabs = backStack.lastOrNull() == Main

  // Single-activity Compose app: report non-root destinations as screen views manually.
  val currentRoute = backStack.lastOrNull()
  LaunchedEffect(currentRoute) {
    if (currentRoute != null && currentRoute != Main && currentRoute !is WatchRoute) {
      PostHog.screen(screenTitle = currentRoute::class.simpleName ?: "Unknown")
    }
  }

  LiquidBackdrop {
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier.fillMaxSize(),
      ) {
        NavDisplay(
          backStack = backStack,
          onBack = { backStack.removeLastOrNull() },
          transitionSpec = {
            val slideSpec = spring<IntOffset>(dampingRatio = 0.92f, stiffness = 460f)
            (slideInHorizontally(slideSpec) { it / 5 } +
              fadeIn(tween(150)) +
              scaleIn(spring(dampingRatio = 0.92f, stiffness = 460f), initialScale = 0.975f)) togetherWith
              (slideOutHorizontally(slideSpec) { -it / 6 } + fadeOut(tween(130)))
          },
          popTransitionSpec = {
            val slideSpec = spring<IntOffset>(dampingRatio = 0.92f, stiffness = 460f)
            (slideInHorizontally(slideSpec) { -it / 6 } + fadeIn(tween(150))) togetherWith
              (slideOutHorizontally(slideSpec) { it / 5 } + fadeOut(tween(130)))
          },
          entryProvider = entryProvider {
            entry<Main> {
              MainTabsContainer(
                repository = repository,
                playerController = playerController,
                onNavigate = { key -> backStack.add(key) },
              )
            }
            entry<SearchRoute> { key ->
              SearchScreen(
                repository = repository,
                initialQuery = key.initialQuery,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideo = { video -> playerController.openVideo(video) },
              )
            }
            entry<BrowseRoute> { key ->
              BrowseListScreen(
                repository = repository,
                title = key.title,
                areaId = key.areaId,
                catId = key.catId,
                initialFilters = key.initialFilters,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideo = { video -> playerController.openVideo(video) },
                onPlayQueue = { vids, title ->
                  if (vids.isNotEmpty()) {
                    playerController.openVideo(
                      video = vids.first(),
                      queueVids = vids.map { it.vid },
                      queueTitle = title,
                    )
                  }
                },
              )
            }
            entry<PlaylistDetailRoute> { key ->
              PlaylistDetailScreen(
                repository = repository,
                slug = key.slug,
                initialTitle = key.title,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideoFromQueue = { vid, queue, title ->
                  playerController.openVideoById(vid, queue, title)
                },
              )
            }
            entry<LocalCollectionRoute> { key ->
              LocalCollectionScreen(
                repository = repository,
                type = key.type,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideoFromQueue = { vid, queue, title ->
                  playerController.openVideoById(vid, queue, title)
                },
              )
            }
            entry<CustomPlaylistDetailRoute> { key ->
              CustomPlaylistDetailScreen(
                repository = repository,
                playlistId = key.playlistId,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideoFromQueue = { vid, queue, title ->
                  playerController.openVideoById(vid, queue, title)
                },
              )
            }
            entry<ChannelVideosRoute> { key ->
              ChannelVideosScreen(
                repository = repository,
                channelName = key.channelName,
                onBack = { backStack.removeLastOrNull() },
                onOpenVideo = { video -> playerController.openVideo(video) },
              )
            }
            entry<WatchRoute> { key ->
              LaunchedEffect(key.vid) {
                playerController.openVideoById(key.vid, key.queueVids, key.queueTitle)
                backStack.removeLastOrNull()
              }
            }
            entry<SettingsRoute> {
              SettingsScreen(
                repository = repository,
                updateManager = updateManager,
                onBack = { backStack.removeLastOrNull() },
              )
            }
          },
        )
      }

      PersistentPlayerOverlay(
        repository = repository,
        playerController = playerController,
        backdropLayer = null,
        isOnRootTabs = isOnRootTabs,
        onRequestPip = onRequestPip,
        onOpenCategory = { catId, catName ->
          backStack.add(BrowseRoute(title = catName, catId = catId))
        },
        onOpenTagSearch = { tag ->
          backStack.add(SearchRoute(initialQuery = tag))
        },
        onOpenChannel = { channel ->
          backStack.add(ChannelVideosRoute(channelName = channel))
        },
      )

      AppUpdateDialogHost(updateManager = updateManager)
    }
  }
}

@Composable
private fun MainTabsContainer(
  repository: HackerTubeRepository,
  playerController: PlayerController,
  onNavigate: (NavKey) -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val playback by playerController.state.collectAsState()
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }
  val tabs = BottomTab.entries
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
  val tabsBackdropLayer = rememberLiquidBackdropLayer()

  LaunchedEffect(pagerState.settledPage) {
    PostHog.screen(screenTitle = "${tabs[pagerState.settledPage].label}Tab")
  }

  var isHomeScrolledDown by rememberSaveable { mutableStateOf(false) }
  var homeScrollToTopTrigger by remember { mutableIntStateOf(0) }
  val isSearchCentered = pagerState.currentPage == 0 && isHomeScrolledDown

  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val topContentPadding = statusBarTop + 66.dp
  val bottomPad = if (playback.hasActiveVideo && !playback.isExpanded) 114.dp else 98.dp

  Box(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .captureLiquidBackdrop(tabsBackdropLayer),
    ) {
      HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        when (tabs[page]) {
          BottomTab.HOME -> HomeScreen(
            repository = repository,
            onOpenVideo = { video -> playerController.openVideo(video) },
            onOpenBrowse = { title, filters ->
              onNavigate(BrowseRoute(title = title, initialFilters = filters))
            },
            onShowMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
            topContentPadding = topContentPadding,
            contentBottomPadding = bottomPad,
            scrollToTopTrigger = homeScrollToTopTrigger,
            onScrollCollapsedChange = { collapsed -> isHomeScrolledDown = collapsed },
          )
          BottomTab.EXPLORE -> ExploreScreen(
            repository = repository,
            onOpenBrowse = { title, areaId, catId, filters ->
              onNavigate(BrowseRoute(title = title, areaId = areaId, catId = catId, initialFilters = filters))
            },
            topContentPadding = topContentPadding,
            bottomContentPadding = bottomPad,
          )
          BottomTab.PLAYLISTS -> PlaylistsScreen(
            repository = repository,
            onOpenPlaylist = { pl -> onNavigate(PlaylistDetailRoute(slug = pl.slug, title = pl.title)) },
            topContentPadding = topContentPadding,
            bottomContentPadding = bottomPad,
          )
          BottomTab.LIBRARY -> LibraryScreen(
            repository = repository,
            onOpenCollection = { type -> onNavigate(LocalCollectionRoute(type = type)) },
            onOpenCustomPlaylist = { pl -> onNavigate(CustomPlaylistDetailRoute(playlistId = pl.id)) },
            onOpenChannel = { channel -> onNavigate(ChannelVideosRoute(channelName = channel)) },
            onOpenVideo = { video -> playerController.openVideo(video) },
            onOpenSettings = { onNavigate(SettingsRoute) },
            topContentPadding = topContentPadding,
            bottomContentPadding = bottomPad,
          )
        }
      }
    }

    // Subtle status-bar feather scrim for crisp system icon contrast over scrolling content
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(statusBarTop + 30.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            0f to palette.baseBackground.copy(alpha = 0.94f),
            0.55f to palette.baseBackground.copy(alpha = 0.78f),
            1f to Color.Transparent,
          ),
        ),
    )

    LiquidGlassTopBar(
      isSearchCentered = isSearchCentered,
      backdropLayer = tabsBackdropLayer,
      onSearch = { onNavigate(SearchRoute()) },
      onSettings = { onNavigate(SettingsRoute) },
      modifier = Modifier.align(Alignment.TopCenter),
    )

    SnackbarHost(
      hostState = snackbar,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = if (playback.hasActiveVideo && !playback.isExpanded) 104.dp else 86.dp),
    )

    // Floating iPhone-style Liquid Glass Pill Bottom Navigation Bar synced directly with swipe pager + hold-and-swipe
    LiquidBottomNavBar(
      pagerState = pagerState,
      backdropLayer = tabsBackdropLayer,
      onSelectTab = { index ->
        if (index == 0 && pagerState.currentPage == 0 && isHomeScrolledDown) {
          homeScrollToTopTrigger++
        } else {
          scope.launch {
            pagerState.animateScrollToPage(
              page = index,
              animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
            )
          }
        }
      },
      onScrubTab = { index ->
        scope.launch {
          pagerState.animateScrollToPage(
            page = index,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
          )
        }
      },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    )
  }
}

@Composable
private fun LiquidGlassTopBar(
  isSearchCentered: Boolean,
  backdropLayer: LiquidBackdropState?,
  onSearch: () -> Unit,
  onSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val morphProgress by animateFloatAsState(
    targetValue = if (isSearchCentered) 1f else 0f,
    animationSpec = spring(dampingRatio = 0.88f, stiffness = 350f),
    label = "searchBarMorph",
  )
  val p = morphProgress.coerceIn(0f, 1f)
  val sideAlpha = (1f - p * 1.55f).coerceIn(0f, 1f)
  val pillShape = RoundedCornerShape(50)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 12.dp, vertical = 8.dp)
      .height(50.dp),
  ) {
    val totalWidth = maxWidth
    val compactSize = 40.dp
    val gap = 8.dp
    val expandedWidth = (totalWidth * 0.78f).coerceIn(250.dp, 330.dp)
    val expandedHeight = 50.dp
    val compactX = (totalWidth - compactSize - gap - compactSize).coerceAtLeast(0.dp)
    val expandedX = ((totalWidth - expandedWidth) / 2f).coerceAtLeast(0.dp)

    val currentWidth = lerp(compactSize, expandedWidth, p)
    val currentHeight = lerp(compactSize, expandedHeight, p)
    val currentX = lerp(compactX, expandedX, p)
    val currentY = (50.dp - currentHeight) / 2f

    // Brand pill (top-left when at top; glides & fades out as search centers)
    if (sideAlpha > 0.01f) {
      Row(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .graphicsLayer {
            alpha = sideAlpha
            val s = 1f - 0.12f * p
            scaleX = s
            scaleY = s
            translationX = -20.dp.toPx() * p
          }
          .liquidGlassShadow(cornerRadius = 24.dp, isDark = palette.isDark)
          .liquidGlass(palette = palette, shape = pillShape, isChrome = true, backdropLayer = backdropLayer)
          .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(width = 28.dp, height = 20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(HackerOrange),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Hacker") }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = HackerOrange)) { append("Tube") }
          },
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }

    // Settings icon pill (top-right when at top; fades out as search expands to center)
    if (sideAlpha > 0.01f) {
      Box(
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .size(compactSize)
          .graphicsLayer {
            alpha = sideAlpha
            val s = 1f - 0.14f * p
            scaleX = s
            scaleY = s
            translationX = 14.dp.toPx() * p
          }
          .liquidGlassShadow(cornerRadius = 20.dp, isDark = palette.isDark)
          .liquidGlass(palette = palette, shape = CircleShape, isChrome = true, backdropLayer = backdropLayer)
          .liquidBounceClick(enabled = !isSearchCentered, pressedScale = 0.88f, onClick = onSettings),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = "Settings",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Dynamic Search pill: compact symbol on right at top -> thicker centered iOS Liquid Glass Search pill on scroll
    Box(
      modifier = Modifier
        .offset { IntOffset(currentX.roundToPx(), currentY.roundToPx()) }
        .width(currentWidth)
        .height(currentHeight)
        .liquidGlassShadow(cornerRadius = 25.dp, isDark = palette.isDark)
        .liquidBounceClick(pressedScale = 0.95f, onClick = onSearch)
        .liquidGlass(palette = palette, shape = pillShape, isChrome = true, backdropLayer = backdropLayer),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = "Search",
          tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
          modifier = Modifier.size(lerp(20.dp, 22.dp, p)),
        )
        if (p > 0.06f) {
          val labelReveal = ((p - 0.06f) / 0.68f).coerceIn(0f, 1f)
          val labelAlpha = ((p - 0.18f) / 0.52f).coerceIn(0f, 1f)
          Spacer(Modifier.width(lerp(0.dp, 8.dp, labelReveal)))
          Box(
            modifier = Modifier
              .width(lerp(0.dp, 60.dp, labelReveal))
              .clipToBounds(),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = "Search",
              style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f * labelAlpha),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LiquidBottomNavBar(
  pagerState: PagerState,
  backdropLayer: LiquidBackdropState?,
  onSelectTab: (Int) -> Unit,
  onScrubTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val perf = LocalPerformanceConfig.current
  val tabs = BottomTab.entries
  val shape = RoundedCornerShape(32.dp)

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubProgress by remember { mutableFloatStateOf(pagerState.currentPage.toFloat()) }
  var pressedTab by remember { mutableIntStateOf(-1) }

  val pagerProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
    .coerceIn(0f, (tabs.size - 1).toFloat())
  val displayProgress by animateFloatAsState(
    targetValue = if (isScrubbing) scrubProgress else pagerProgress,
    animationSpec = if (isScrubbing) snap() else spring(dampingRatio = 0.82f, stiffness = 560f),
    label = "bottomDockProgress",
  )
  val scrubLensScale by animateFloatAsState(
    targetValue = if (isScrubbing) 1.09f else if (pressedTab >= 0) 0.97f else 1f,
    animationSpec = spring(dampingRatio = 0.66f, stiffness = 460f),
    label = "bottomDockLensScale",
  )

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(64.dp)
      .liquidGlassShadow(cornerRadius = 32.dp, isDark = palette.isDark)
      .liquidGlass(palette = palette, shape = shape, isChrome = true, backdropLayer = backdropLayer)
      .padding(4.dp),
  ) {
    val tabWidth = maxWidth / tabs.size
    val tabWidthPx = constraints.maxWidth.toFloat() / tabs.size

    // Elastic iPhone Liquid Glass droplet pill synced live to swipe offset & hold-and-drag scrubbing
    Box(
      modifier = Modifier
        .width(tabWidth)
        .fillMaxHeight()
        .graphicsLayer {
          translationX = tabWidthPx * displayProgress
          val fraction = abs(pagerState.currentPageOffsetFraction)
          val stretch = if (perf.enableSpringBounce && fraction > 0.001f && !isScrubbing) {
            sin(fraction * PI.toFloat())
          } else {
            0f
          }
          scaleX = scrubLensScale + stretch * 0.16f
          scaleY = scrubLensScale - stretch * 0.04f
        }
        .liquidHighlightPill(
          cornerRadius = 28.dp,
          fill = palette.glassPillActive,
          borderColor = palette.glassPillBorder,
          shadowColor = palette.glassPillShadow,
        ),
    )

    Row(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(tabs.size) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val totalW = size.width.toFloat().coerceAtLeast(1f)
            val tabW = totalW / tabs.size
            val startX = down.position.x
            val downTab = (startX / tabW).toInt().coerceIn(0, tabs.size - 1)
            pressedTab = downTab
            var dragging = false
            var lastX = startX
            var currentHover = downTab
            val slop = viewConfiguration.touchSlop * 0.65f
            val flickThresholdPx = 24.dp.toPx()

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                if (dragging) {
                  val dx = lastX - startX
                  val finalTab = if (currentHover == downTab && abs(dx) > flickThresholdPx) {
                    (downTab + if (dx > 0f) 1 else -1).coerceIn(0, tabs.size - 1)
                  } else {
                    currentHover
                  }
                  onScrubTab(finalTab)
                } else {
                  onSelectTab(downTab)
                }
                isScrubbing = false
                pressedTab = -1
                break
              }
              lastX = change.position.x
              if (!dragging && abs(lastX - startX) > slop) {
                dragging = true
                isScrubbing = true
              }
              if (dragging) {
                change.consume()
                scrubProgress = ((lastX / tabW) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                val hover = (lastX / tabW).toInt().coerceIn(0, tabs.size - 1)
                if (hover != currentHover) {
                  currentHover = hover
                  onScrubTab(hover)
                }
              }
            }
          }
        },
    ) {
      tabs.forEachIndexed { index, tab ->
        val selected = pagerState.currentPage == index
        val isTouched = pressedTab == index
        val iconScale by animateFloatAsState(
          targetValue = when {
            isTouched -> 0.92f
            selected && perf.enableSpringBounce -> 1.08f
            else -> 1f
          },
          animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
          label = "tabIconScale",
        )
        val icon = when (tab) {
          BottomTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
          BottomTab.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
          BottomTab.PLAYLISTS -> if (selected) Icons.AutoMirrored.Filled.PlaylistPlay else Icons.AutoMirrored.Outlined.PlaylistPlay
          BottomTab.LIBRARY -> if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = tab.label,
            tint = if (selected) HackerOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .size(22.dp)
              .graphicsLayer {
                if (iconScale != 1f) {
                  scaleX = iconScale
                  scaleY = iconScale
                }
              },
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) HackerOrange else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
