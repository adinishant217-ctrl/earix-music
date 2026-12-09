
package com.maxrave.simpmusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import coil3.toUri
import com.maxrave.domain.data.player.GenericMediaItem
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.manager.DataStoreManager.Values.TRUE
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.expect.Orientation
import com.maxrave.simpmusic.expect.currentOrientation
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.extension.copy
import com.maxrave.simpmusic.ui.EarixMotion
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.component.AppBottomNavigationBar
import com.maxrave.simpmusic.ui.component.AppNavigationRail
import com.maxrave.simpmusic.ui.component.LiquidGlassAppBottomNavigationBar
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.NotificationDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.SyncLyricsDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.navigation.graph.AppNavigationGraph
import com.maxrave.simpmusic.ui.screen.MiniPlayer
import com.maxrave.simpmusic.ui.screen.ExpandedMiniPlayer
import com.maxrave.simpmusic.ui.screen.player.NowPlayingScreen
import com.maxrave.simpmusic.ui.screen.player.NowPlayingScreenContent
import com.maxrave.simpmusic.ui.theme.AppTheme
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.theme.desktopPanelDark
import com.maxrave.simpmusic.ui.theme.desktopWindowDark
import com.maxrave.simpmusic.ui.theme.desktopWindowLight
import com.maxrave.simpmusic.ui.theme.fontFamily
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.ui.theme.parseThemeColorHex
import com.maxrave.simpmusic.ui.screen.splash.EarixSplashOverlay
import com.maxrave.simpmusic.expect.openUrl
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.update.UpdateCheckResult
import com.maxrave.simpmusic.update.UpdateResultDialog
import com.maxrave.simpmusic.update.downloadUpdateApk
import com.maxrave.simpmusic.update.fetchLatestUpdate
import com.maxrave.simpmusic.viewModel.SharedViewModel
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.do_not_show_again
import simpmusic.composeapp.generated.resources.download_started
import simpmusic.composeapp.generated.resources.earix_background
import simpmusic.composeapp.generated.resources.good_night
import simpmusic.composeapp.generated.resources.notification
import simpmusic.composeapp.generated.resources.settings
import simpmusic.composeapp.generated.resources.sleep_timer_off
import simpmusic.composeapp.generated.resources.this_app_needs_to_access_your_notification
import simpmusic.composeapp.generated.resources.this_link_is_not_supported
import simpmusic.composeapp.generated.resources.yes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class, ExperimentalFoundationApi::class)
@Composable
fun App(
    viewModel: SharedViewModel = koinInject(),
    showDesktopNotificationPermissionDialog: Boolean = false,
    onDismissDesktopNotificationPermissionDialog: (doNotShowAgain: Boolean) -> Unit = {},
    onOpenDesktopNotificationSettings: (doNotShowAgain: Boolean) -> Unit = {},
) {
    val windowSize = currentWindowAdaptiveInfo().windowSizeClass
    val navController = rememberNavController()
    val isDesktopShell = getPlatform() == Platform.Desktop
    val reducedMotion = rememberReducedMotionEnabled()
    val miniPlayerMotionMs = if (reducedMotion) EarixMotion.REDUCED_MOTION_MS else EarixMotion.MINI_PLAYER_TRANSITION_MS
    val playerEnterMotionMs = if (reducedMotion) EarixMotion.REDUCED_MOTION_MS else EarixMotion.PLAYER_TRANSITION_MS
    val playerExitMotionMs = if (reducedMotion) EarixMotion.REDUCED_MOTION_MS else EarixMotion.PLAYER_EXIT_MS

    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val nowPlayingData by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val intent by viewModel.intent.collectAsStateWithLifecycle()
    val showNotificationPermissionDialog by viewModel.showNotificationPermissionDialog.collectAsStateWithLifecycle()

    val isTranslucentBottomBar by viewModel.getTranslucentBottomBar().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val isLiquidGlassEnabled by viewModel.getEnableLiquidGlass().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val isLocalTrackingEnabled by viewModel.getLocalTrackingEnabled().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showAnalyticsTab = isLocalTrackingEnabled == TRUE
    val isYouTubeLoggedIn by viewModel.getYouTubeLoggedIn().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showMixForYouTab = isYouTubeLoggedIn == TRUE

    val themeColorSource by viewModel.getThemeColorSource().collectAsStateWithLifecycle(DataStoreManager.THEME_COLOR_DEFAULT)
    val customThemeColorHex by viewModel.getCustomThemeColor().collectAsStateWithLifecycle(DataStoreManager.DEFAULT_THEME_COLOR_HEX)

    val isShowMiniPlayer by remember {
        derivedStateOf {
            val item = nowPlayingData?.mediaItem
            item != null && item != GenericMediaItem.EMPTY
        }
    }

    var isShowNowPlaylistScreen by rememberSaveable { mutableStateOf(false) }
    var isMiniPlayerExpanded by rememberSaveable { mutableStateOf(false) }
    var isInFullscreen by rememberSaveable { mutableStateOf(false) }
    var isNavBarVisible by rememberSaveable { mutableStateOf(true) }

    var autoUpdateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    val updateToastScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(4_000L)
        when (val result = fetchLatestUpdate()) {
            is UpdateCheckResult.Available -> autoUpdateResult = result
            else -> Unit
        }
    }

    val hazeState = rememberHazeState(blurEnabled = true)

    LaunchedEffect(intent) {
        val intent = intent ?: return@LaunchedEffect
        val data = intent.data
        Logger.d("MainActivity", "onCreate: $data")

        if (data != null) {
            if (data == "simpmusic://notification".toUri()) {
                viewModel.setIntent(null)
                navController.navigate(NotificationDestination)
            } else if (data.scheme == "wordbyword" && data.host == "lastfm-auth") {
                val token = data.getQueryParameter("token")
                Logger.d("MainActivity", "Last.fm callback, token present: ${!token.isNullOrEmpty()}")
                viewModel.setIntent(null)
                token?.let { viewModel.completeLastfmLogin(it) }
            } else if (data.host == "simpmusic.org" || data.scheme == "simpmusic") {
                val segments = data.pathSegments
                val appPath = if (data.scheme == "simpmusic") data.host else segments.getOrNull(1)
                Logger.d("MainActivity", "simpmusic.org deep link, appPath: $appPath")
                viewModel.setIntent(null)

                when (appPath) {
                    "watch" -> {
                        data.getQueryParameter("v")?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }
                    "playlist" -> {
                        data.getQueryParameter("list")?.let { playlistId ->
                            if (playlistId.startsWith("OLAK5uy_")) {
                                navController.navigate(AlbumDestination(browseId = playlistId))
                            } else if (playlistId.startsWith("VL")) {
                                navController.navigate(PlaylistDestination(playlistId = playlistId))
                            } else {
                                navController.navigate(PlaylistDestination(playlistId = "VL$playlistId"))
                            }
                        }
                    }
                    "channel", "c" -> {
                        val artistId = if (data.scheme == "simpmusic") segments.firstOrNull() else segments.getOrNull(2)
                        artistId?.let {
                            if (it.startsWith("UC")) {
                                navController.navigate(ArtistDestination(channelId = it))
                            } else {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            }
                        }
                    }
                    "album" -> {
                        data.getQueryParameter("id")?.let { albumId ->
                            navController.navigate(AlbumDestination(browseId = albumId))
                        }
                    }
                    "library" -> {
                        val type = data.getQueryParameter("type")
                        if (type.isNullOrBlank()) {
                            navController.navigate(LibraryDestination)
                        } else {
                            navController.navigate(LibraryDynamicPlaylistDestination(type = type))
                        }
                    }
                    else -> viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                }
            } else {
                Logger.d("MainActivity", "onCreate: $data")

                when (val path = data.pathSegments.firstOrNull()) {
                    "playlist" -> {
                        data.getQueryParameter("list")?.let { playlistId ->
                            viewModel.setIntent(null)
                            if (playlistId.startsWith("OLAK5uy_")) {
                                navController.navigate(AlbumDestination(browseId = playlistId))
                            } else if (playlistId.startsWith("VL")) {
                                navController.navigate(PlaylistDestination(playlistId = playlistId))
                            } else {
                                navController.navigate(PlaylistDestination(playlistId = "VL$playlistId"))
                            }
                        }
                    }
                    "channel", "c" -> {
                        data.lastPathSegment?.let { artistId ->
                            if (artistId.startsWith("UC")) {
                                viewModel.setIntent(null)
                                navController.navigate(ArtistDestination(channelId = artistId))
                            } else {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            }
                        }
                    }
                    else -> {
                        when {
                            path == "watch" -> data.getQueryParameter("v")
                            data.host == "youtu.be" -> path
                            else -> null
                        }?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()

    LaunchedEffect(navBackStackEntry) {
        Logger.d("MainActivity", "Current destination: ${navBackStackEntry?.destination?.route}")

        if (navBackStackEntry?.destination?.route?.contains("FullscreenDestination") == true) {
            isShowNowPlaylistScreen = false
        }

        isInFullscreen = navBackStackEntry?.destination?.hierarchy?.any {
            it.hasRoute(FullscreenDestination::class) || it.hasRoute(WrappedDestination::class)
        } == true
    }

    LaunchedEffect(showAnalyticsTab) {
        if (!showAnalyticsTab && navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(AnalyticsDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(showMixForYouTab) {
        if (!showMixForYouTab && navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(MixForYouDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    var isScrolledToTop by rememberSaveable { mutableStateOf(false) }
    val isTablet = windowSize.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isTabletLandscape = isTablet && currentOrientation() == Orientation.LANDSCAPE

    AppTheme(
        themeMode = DataStoreManager.THEME_MODE_DARK,
        themeColorSource = themeColorSource,
        customThemeColor = parseThemeColorHex(customThemeColorHex),
        liquidGlassEnabled = isLiquidGlassEnabled == TRUE || getPlatform() == Platform.Desktop,
    ) {
        val isLightScheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
        val backdrop = rememberBackdrop(if (isLightScheme) Color.White else Color.Black)

        val desktopWindow = if (isLightScheme) desktopWindowLight else desktopWindowDark
        val desktopPanel = if (isLightScheme) MaterialTheme.colorScheme.surfaceContainer else desktopPanelDark

        val isHomeRoute = navBackStackEntry?.destination?.hierarchy?.any {
            it.hasRoute(HomeDestination::class)
        } == true

        Box(Modifier.fillMaxSize()) {
            if (!isHomeRoute) {
                Image(
                    painter = painterResource(Res.drawable.earix_background),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                    contentScale = ContentScale.Crop,
                )
                // Keep the page background visually dimmed while giving Haze
                // the same full-opacity source used by the Home background.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                )
            }

            Scaffold(
                containerColor = if (isDesktopShell) desktopWindow else Color.Transparent,
                bottomBar = {
                    if (!isTablet) {
                        val onSyncLyricsScreen = navBackStackEntry?.destination?.hierarchy?.any {
                            it.hasRoute(SyncLyricsDestination::class)
                        } == true

                        AnimatedVisibility(
                            isNavBarVisible && !onSyncLyricsScreen,
                            enter = fadeIn() + slideInHorizontally(),
                            exit = fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .imePadding()
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                AnimatedVisibility(
                                    isShowMiniPlayer && !isMiniPlayerExpanded && isLiquidGlassEnabled == DataStoreManager.FALSE,
                                    // MiniPlayer owns its entrance animation; avoid stacking a
                                    // second parent slide on top of it. Keep only a light exit fade.
                                    enter = fadeIn(animationSpec = tween(1)),
                                    exit = fadeOut(animationSpec = tween(if (reducedMotion) 1 else 140)),
                                ) {
                                    MiniPlayer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        backdrop = backdrop,
                                        hazeState = hazeState,
                                        onClick = { isMiniPlayerExpanded = true },
                                        onDoubleClick = { isMiniPlayerExpanded = false; isShowNowPlaylistScreen = true },
                                        onClose = {
                                            viewModel.stopPlayer()
                                            viewModel.isServiceRunning = false
                                        },
                                    )
                                }

                                if (isLiquidGlassEnabled == TRUE) {
                                    LiquidGlassAppBottomNavigationBar(
                                        navController = navController,
                                        backdrop = backdrop,
                                        hazeState = hazeState,
                                        viewModel = viewModel,
                                        onOpenNowPlaying = { isShowNowPlaylistScreen = true },
                                        isScrolledToTop = isScrolledToTop,
                                        showAnalyticsTab = showAnalyticsTab,
                                        showMixForYouTab = showMixForYouTab,
                                    ) { klass ->
                                        viewModel.reloadDestination(klass)
                                    }
                                } else {
                                    AppBottomNavigationBar(
                                        navController = navController,
                                        isTranslucentBackground = true,
                                        showAnalyticsTab = showAnalyticsTab,
                                        showMixForYouTab = showMixForYouTab,
                                    ) { klass ->
                                        viewModel.reloadDestination(klass)
                                    }
                                }
                            }
                        }
                    }
                },
                content = { innerPadding ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (isLiquidGlassEnabled == TRUE && !isTablet) {
                                    Modifier.layerBackdrop(backdrop)
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            if (isTablet && !isInFullscreen) {
                                AppNavigationRail(
                                    navController = navController,
                                    showAnalyticsTab = showAnalyticsTab,
                                    showMixForYouTab = showMixForYouTab,
                                ) { klass ->
                                    viewModel.reloadDestination(klass)
                                }
                            }

                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .weight(1f)
                                    .then(
                                        if (isDesktopShell) {
                                            Modifier
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(desktopPanel)
                                        } else {
                                            Modifier
                                        }
                                    ),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .then(
                                            if ((isLiquidGlassEnabled == TRUE || getPlatform() == Platform.Desktop) &&
                                                isTablet && !isInFullscreen
                                            ) {
                                                Modifier.layerBackdrop(backdrop)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .hazeSource(hazeState),
                                ) {
                                    AppNavigationGraph(
                                        innerPadding = innerPadding,
                                        navController = navController,
                                        hideNavBar = { isNavBarVisible = false },
                                        showNavBar = { isNavBarVisible = true },
                                        showNowPlayingSheet = { isShowNowPlaylistScreen = true },
                                        onScrolling = { isScrolledToTop = it },
                                    )
                                }

                                this@Row.AnimatedVisibility(
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .align(Alignment.BottomCenter),
                                    visible = isShowMiniPlayer && isTablet && !isInFullscreen && !isMiniPlayerExpanded,
                                    // MiniPlayer owns its entrance animation; avoid stacking a
                                    // second parent slide on top of it. Keep only a light exit fade.
                                    enter = fadeIn(animationSpec = tween(1)),
                                    exit = fadeOut(animationSpec = tween(if (reducedMotion) 1 else 140)),
                                ) {
                                    MiniPlayer(
                                        modifier = if (getPlatform() == Platform.Android) {
                                            Modifier
                                                .fillMaxWidth(0.90f)
                                                .padding(bottom = 8.dp)
                                        } else {
                                            Modifier
                                                .wrapContentWidth()
                                                .padding(bottom = 20.dp)
                                        },
                                        backdrop = backdrop,
                                        hazeState = hazeState,
                                        onClick = { isMiniPlayerExpanded = true },
                                        onDoubleClick = { isMiniPlayerExpanded = false; isShowNowPlaylistScreen = true },
                                        onClose = {
                                            viewModel.stopPlayer()
                                            viewModel.isServiceRunning = false
                                        },
                                    )
                                }
                            }

                            if (isTablet && isTabletLandscape && !isInFullscreen) {
                                AnimatedVisibility(
                                    isShowNowPlaylistScreen,
                                    enter = fadeIn(animationSpec = tween(miniPlayerMotionMs)) +
                                        slideInHorizontally(
                                            initialOffsetX = { if (reducedMotion) 0 else it / 10 },
                                            animationSpec = tween(miniPlayerMotionMs, easing = FastOutSlowInEasing),
                                        ),
                                    exit = fadeOut(animationSpec = tween(if (reducedMotion) 1 else 180)),
                                ) {
                                    Row(Modifier.fillMaxHeight().fillMaxWidth(0.35f)) {
                                        Spacer(Modifier.width(8.dp))

                                        Box(
                                            Modifier
                                                .padding(innerPadding.copy(start = 0.dp, top = 0.dp, bottom = 0.dp))
                                                .then(
                                                    if (isDesktopShell) {
                                                        Modifier.padding(top = 8.dp, end = 8.dp, bottom = 8.dp)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clip(RoundedCornerShape(12.dp))
                                                .then(
                                                    if (isDesktopShell) Modifier.background(desktopPanel) else Modifier
                                                ),
                                        ) {
                                            ForceDarkContent {
                                                NowPlayingScreenContent(
                                                    navController = navController,
                                                    sharedViewModel = viewModel,
                                                    isExpanded = true,
                                                    dismissIcon = SimpIcons.ArrowForwardIos,
                                                ) {
                                                    isShowNowPlaylistScreen = false
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isShowNowPlaylistScreen && !isTabletLandscape,
                        modifier = Modifier.fillMaxSize(),
                        // A restrained vertical reveal avoids scaling the entire player surface,
                        // which is expensive while artwork, lyrics and progress are active.
                        enter = fadeIn(animationSpec = tween(playerEnterMotionMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                initialOffsetY = { if (reducedMotion) 0 else it / 28 },
                                animationSpec = tween(playerEnterMotionMs, easing = FastOutSlowInEasing),
                            ),
                        exit = fadeOut(animationSpec = tween(playerExitMotionMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                targetOffsetY = { if (reducedMotion) 0 else it / 24 },
                                animationSpec = tween(playerExitMotionMs, easing = FastOutSlowInEasing),
                            ),
                    ) {
                        ForceDarkContent {
                            NowPlayingScreen(navController = navController) {
                                isShowNowPlaylistScreen = false
                            }
                        }
                    }

                    autoUpdateResult?.let { result ->
                        UpdateResultDialog(
                            result = result,
                            currentVersion = VersionManager.getVersionName(),
                            onDownload = { info ->
                                downloadUpdateApk(info.apkUrl, info.fileName)
                                updateToastScope.launch {
                                    viewModel.makeToast(getString(Res.string.download_started))
                                }
                            },
                            onOpenReleases = { url ->
                                openUrl(url)
                            },
                            onDismiss = {
                                autoUpdateResult = null
                            },
                        )
                    }

                    if (sleepTimerState.isDone) {
                        Logger.w("MainActivity", "Sleep Timer Done: $sleepTimerState")

                        AlertDialog(
                            properties = DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            ),
                            onDismissRequest = { viewModel.stopSleepTimer() },
                            confirmButton = {
                                TextButton(onClick = { viewModel.stopSleepTimer() }) {
                                    Text(
                                        stringResource(Res.string.yes),
                                        style = typo().bodySmall
                                    )
                                }
                            },
                            text = {
                                Text(
                                    stringResource(Res.string.sleep_timer_off),
                                    style = typo().labelSmall
                                )
                            },
                            title = {
                                Text(
                                    stringResource(Res.string.good_night),
                                    style = typo().bodySmall
                                )
                            },
                        )
                    }

                    if (showNotificationPermissionDialog || showDesktopNotificationPermissionDialog) {
                        var doNotShowAgain by remember { mutableStateOf(false) }

                        val dismissPermissionDialog = {
                            if (showDesktopNotificationPermissionDialog) {
                                onDismissDesktopNotificationPermissionDialog(doNotShowAgain)
                            } else {
                                viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                            }
                        }

                        AlertDialog(
                            onDismissRequest = { dismissPermissionDialog() },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        if (showDesktopNotificationPermissionDialog) {
                                            onOpenDesktopNotificationSettings(doNotShowAgain)
                                        } else {
                                            viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                                        }
                                    }
                                ) {
                                    Text(
                                        stringResource(
                                            if (showDesktopNotificationPermissionDialog) {
                                                Res.string.settings
                                            } else {
                                                Res.string.yes
                                            }
                                        ),
                                        style = typo().bodySmall
                                    )
                                }
                            },
                            dismissButton = if (showDesktopNotificationPermissionDialog) {
                                {
                                    TextButton(onClick = dismissPermissionDialog) {
                                        Text(
                                            stringResource(Res.string.cancel),
                                            style = typo().bodySmall
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            title = {
                                Text(
                                    stringResource(Res.string.notification),
                                    style = typo().labelSmall
                                )
                            },
                            text = {
                                Column {
                                    Text(
                                        stringResource(Res.string.this_app_needs_to_access_your_notification),
                                        style = typo().bodySmall
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { doNotShowAgain = !doNotShowAgain }
                                            .fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = doNotShowAgain,
                                            onCheckedChange = { doNotShowAgain = it }
                                        )

                                        Spacer(modifier = Modifier.width(5.dp))

                                        Text(
                                            stringResource(Res.string.do_not_show_again),
                                            style = typo().bodySmall
                                        )
                                    }
                                }
                            },
                        )
                    }
                },
            )

            AnimatedVisibility(
                visible = isMiniPlayerExpanded && isShowMiniPlayer && !isShowNowPlaylistScreen,
                modifier = Modifier.fillMaxSize(),
                // Expanded mini-player is a light overlay reveal, not a full-screen scale.
                enter = fadeIn(animationSpec = tween(miniPlayerMotionMs, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        initialOffsetY = { if (reducedMotion) 0 else it / 9 },
                        animationSpec = tween(miniPlayerMotionMs, easing = FastOutSlowInEasing),
                    ),
                exit = fadeOut(animationSpec = tween(if (reducedMotion) 1 else 180, easing = FastOutSlowInEasing)) +
                    slideOutVertically(
                        targetOffsetY = { if (reducedMotion) 0 else it / 12 },
                        animationSpec = tween(if (reducedMotion) 1 else 180, easing = FastOutSlowInEasing),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.93f))
                        .clickable(interactionSource = null, indication = null) {
                            isMiniPlayerExpanded = false
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    ExpandedMiniPlayer(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .padding(bottom = if (isTablet) 30.dp else 24.dp)
                            .clickable(interactionSource = null, indication = null) {
                                isMiniPlayerExpanded = false
                                isShowNowPlaylistScreen = true
                            },
                        hazeState = hazeState,
                        onClick = {
                            isMiniPlayerExpanded = false
                            isShowNowPlaylistScreen = true
                        },
                        onCollapse = { isMiniPlayerExpanded = false },
                        sharedViewModel = viewModel,
                    )
                }
            }

            EarixSplashOverlay()
        }
    }
}