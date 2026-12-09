package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.EarixMotion
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.screen.home.HomeScreen
import com.maxrave.simpmusic.ui.screen.home.analytics.AnalyticsScreen
import com.maxrave.simpmusic.ui.screen.home.wrapped.WrappedScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryScreen
import com.maxrave.simpmusic.ui.screen.library.MixForYouScreen
import com.maxrave.simpmusic.ui.screen.other.SearchScreen
import com.maxrave.simpmusic.ui.screen.player.FullscreenPlayer

@Composable
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun AppNavigationGraph(
    innerPadding: PaddingValues,
    navController: NavHostController,
    startDestination: Any = HomeDestination,
    hideNavBar: () -> Unit = { },
    showNavBar: (shouldShowNowPlayingSheet: Boolean) -> Unit = { },
    showNowPlayingSheet: () -> Unit = {},
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val pageDuration = if (reducedMotion) EarixMotion.REDUCED_MOTION_MS else EarixMotion.PAGE_TRANSITION_MS

    NavHost(
        navController,
        startDestination = startDestination,
        // A short, restrained drift feels more deliberate than translating an entire screen.
        // Keep it to a small fraction of the viewport to avoid the heavy full-width slide.
        enterTransition = {
            fadeIn(animationSpec = tween(pageDuration, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = if (reducedMotion) 1f else 0.985f,
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                ) +
                slideInHorizontally(
                    initialOffsetX = { if (reducedMotion) 0 else it / 24 },
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(pageDuration, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = if (reducedMotion) 1f else 0.992f,
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                ) +
                slideOutHorizontally(
                    targetOffsetX = { if (reducedMotion) 0 else -it / 32 },
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                )
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(pageDuration, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = if (reducedMotion) 1f else 0.985f,
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                ) +
                slideInHorizontally(
                    initialOffsetX = { if (reducedMotion) 0 else -it / 24 },
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(pageDuration, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = if (reducedMotion) 1f else 0.992f,
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                ) +
                slideOutHorizontally(
                    targetOffsetX = { if (reducedMotion) 0 else it / 32 },
                    animationSpec = tween(pageDuration, easing = FastOutSlowInEasing),
                )
        },
    ) {
        // Bottom bar destinations
        composable<HomeDestination> {
            HomeScreen(
                onScrolling = onScrolling,
                navController = navController,
            )
        }
        composable<SearchDestination> {
            SearchScreen(
                navController = navController,
            )
        }
        composable<LibraryDestination> {
            LibraryScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while signed in to YouTube
        composable<MixForYouDestination> {
            MixForYouScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while local tracking is enabled.
        // ForceDarkContent for the same reason as album/playlist/artist: the page background comes
        // from the artwork via toImmersiveBackground(), which always lands dark, so the light
        // theme's dark-on-light text and icons would be unreadable on it.
        composable<AnalyticsDestination> {
            ForceDarkContent {
                AnalyticsScreen(
                    navController = navController,
                    innerPadding = innerPadding,
                )
            }
        }
        // Reached only from the Analytics screen's entry banner, so it inherits that screen's
        // gate on local tracking. ForceDarkContent for a different reason than Analytics: the reel
        // is drawn on its own near-black ground whatever the user's theme is, because it is an
        // event and because every card is also a share image that has to survive leaving the app.
        composable<WrappedDestination> {
            ForceDarkContent {
                WrappedScreen(
                    navController = navController,
                    hideNavBar = hideNavBar,
                    // Deliberately not the fullscreen player's `showNavBar(true)` + open sheet:
                    // leaving the reel goes back to Analytics, and raising the Now Playing sheet
                    // over it would be a screen the user never asked for.
                    showNavBar = { showNavBar(false) },
                )
            }
        }
        composable<FullscreenDestination> {
            ForceDarkContent {
                FullscreenPlayer(
                    navController,
                    hideNavBar = hideNavBar,
                    showNavBar = {
                        showNavBar.invoke(true)
                        showNowPlayingSheet.invoke()
                    },
                )
            }
        }
        // Home screen graph
        homeScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Library screen graph
        libraryScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // List screen graph
        listScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Login screen graph
        loginScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            hideBottomBar = hideNavBar,
            showBottomBar = {
                showNavBar(false)
            },
        )
    }
}