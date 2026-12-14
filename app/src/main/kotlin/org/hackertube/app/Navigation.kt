package org.hackertube.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.ThemeMode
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
import org.hackertube.app.ui.watch.PersistentPlayerOverlay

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
  onRequestPip: () -> Unit,
  deepLinkKey: NavKey? = null,
  onConsumeDeepLink: () -> Unit = {},
) {
  val backStack = rememberNavBackStack(Main)
  val perf = LocalPerformanceConfig.current
  val playback by playerController.state.collectAsState()
  val captureOverlayBackdrop = playback.hasActiveVideo && !playback.isExpanded && !playback.isInPip
  val overlayBackdropLayer = rememberLiquidBackdropLayer()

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

  LiquidBackdrop {
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .captureLiquidBackdrop(overlayBackdropLayer, enabled = captureOverlayBackdrop),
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
                onBack = { backStack.removeLastOrNull() },
              )
            }
          },
        )
      }

      PersistentPlayerOverlay(
        repository = repository,
        playerController = playerController,
        backdropLayer = overlayBackdropLayer,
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
    }
  }
}

@Composable
private fun MainTabsContainer(
  repository: HackerTubeRepository,
  playerController: PlayerController,
  onNavigate: (NavKey) -> Unit,
) {
  val library by repository.libraryState.collectAsState()
  val playback by playerController.state.collectAsState()
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }
  val tabs = BottomTab.entries
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
  val tabsBackdropLayer = rememberLiquidBackdropLayer()

  val isDarkNow = when (library.settings.themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
  }

  val bottomPad = if (playback.hasActiveVideo && !playback.isExpanded) 174.dp else 98.dp

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbar,
        modifier = Modifier.padding(bottom = if (playback.hasActiveVideo && !playback.isExpanded) 166.dp else 86.dp),
      )
    },
    topBar = {
      LiquidGlassTopBar(
        isDarkNow = isDarkNow,
        backdropLayer = null,
        onSearch = { onNavigate(SearchRoute()) },
        onToggleTheme = {
          scope.launch {
            val nextMode = if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK
            repository.local.updateSettings { it.copy(themeMode = nextMode) }
          }
        },
        onSettings = { onNavigate(SettingsRoute) },
      )
    },
  ) { topPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(top = topPadding.calculateTopPadding())) {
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
              contentBottomPadding = bottomPad,
            )
            BottomTab.EXPLORE -> ExploreScreen(
              repository = repository,
              onOpenBrowse = { title, areaId, catId, filters ->
                onNavigate(BrowseRoute(title = title, areaId = areaId, catId = catId, initialFilters = filters))
              },
              bottomContentPadding = bottomPad,
            )
            BottomTab.PLAYLISTS -> PlaylistsScreen(
              repository = repository,
              onOpenPlaylist = { pl -> onNavigate(PlaylistDetailRoute(slug = pl.slug, title = pl.title)) },
              bottomContentPadding = bottomPad,
            )
            BottomTab.LIBRARY -> LibraryScreen(
              repository = repository,
              onOpenCollection = { type -> onNavigate(LocalCollectionRoute(type = type)) },
              onOpenCustomPlaylist = { pl -> onNavigate(CustomPlaylistDetailRoute(playlistId = pl.id)) },
              onOpenChannel = { channel -> onNavigate(ChannelVideosRoute(channelName = channel)) },
              onOpenVideo = { video -> playerController.openVideo(video) },
              onOpenSettings = { onNavigate(SettingsRoute) },
              bottomContentPadding = bottomPad,
            )
          }
        }
      }

      // Floating iPhone-style Liquid Glass Pill Bottom Navigation Bar synced directly with swipe pager
      LiquidBottomNavBar(
        pagerState = pagerState,
        backdropLayer = tabsBackdropLayer,
        onSelectTab = { index ->
          scope.launch {
            pagerState.animateScrollToPage(
              page = index,
              animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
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
}

@Composable
private fun LiquidGlassTopBar(
  isDarkNow: Boolean,
  backdropLayer: LiquidBackdropState?,
  onSearch: () -> Unit,
  onToggleTheme: () -> Unit,
  onSettings: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val pillShape = RoundedCornerShape(50)
    Row(
      modifier = Modifier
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

    Row(
      modifier = Modifier
        .liquidGlassShadow(cornerRadius = 24.dp, isDark = palette.isDark)
        .liquidGlass(palette = palette, shape = pillShape, isChrome = true, backdropLayer = backdropLayer)
        .padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      GlassIconAction(icon = Icons.Default.Search, contentDescription = "Search", onClick = onSearch)
      GlassIconAction(
        icon = if (isDarkNow) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
        contentDescription = "Toggle theme",
        onClick = onToggleTheme,
      )
      GlassIconAction(icon = Icons.Outlined.Settings, contentDescription = "Settings", onClick = onSettings)
    }
  }
}

@Composable
private fun GlassIconAction(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(38.dp)
      .clip(CircleShape)
      .liquidBounceClick(pressedScale = 0.88f, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(21.dp),
    )
  }
}

@Composable
private fun LiquidBottomNavBar(
  pagerState: PagerState,
  backdropLayer: LiquidBackdropState?,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val perf = LocalPerformanceConfig.current
  val tabs = BottomTab.entries
  val shape = RoundedCornerShape(32.dp)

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

    // Elastic iPhone Liquid Glass droplet pill synced live to swipe offset (GPU transform only for 120Hz)
    Box(
      modifier = Modifier
        .width(tabWidth)
        .fillMaxHeight()
        .graphicsLayer {
          val progress = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (tabs.size - 1).toFloat())
          val fraction = abs(pagerState.currentPageOffsetFraction)
          translationX = tabWidthPx * progress
          if (perf.enableSpringBounce && fraction > 0.001f) {
            val stretch = sin(fraction * PI.toFloat())
            scaleX = 1f + stretch * 0.18f
            scaleY = 1f - stretch * 0.05f
          }
        }
        .liquidHighlightPill(
          cornerRadius = 28.dp,
          fill = palette.glassPillActive,
          borderColor = palette.glassPillBorder,
          shadowColor = palette.glassPillShadow,
        ),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      tabs.forEachIndexed { index, tab ->
        val selected = pagerState.currentPage == index
        val iconScale by animateFloatAsState(
          targetValue = if (selected && perf.enableSpringBounce) 1.08f else 1f,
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
            .fillMaxHeight()
            .liquidBounceClick(pressedScale = 0.93f) { onSelectTab(index) },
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
