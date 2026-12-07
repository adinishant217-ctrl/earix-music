package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.simpmusic.extension.isScrollingUp
import com.maxrave.simpmusic.ui.component.EarixAuroraBackground
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.ShareSavedLyricsDialog
import com.maxrave.simpmusic.ui.component.liquidglass.LiquidGlassShowcase
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.viewModel.HomeViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.earix_background

@OptIn(ExperimentalHazeMaterialsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
) {
    val scrollState = rememberLazyListState()
    val isScrollingUp by scrollState.isScrollingUp()
    val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
    val openAppTime by sharedViewModel.openAppTime.collectAsStateWithLifecycle()
    val shareLyricsPermissions by sharedViewModel.shareSavedLyrics.collectAsStateWithLifecycle()

    var showRequestShareLyricsPermissions by rememberSaveable { mutableStateOf(false) }
    var showLiquidGlassShowcase by rememberSaveable { mutableStateOf(false) }
    val hazeState = rememberHazeState(blurEnabled = true)

    var isContentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isContentVisible = true }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.firstVisibleItemIndex }.collect {
            if (it <= 1) onScrolling.invoke(true) else onScrolling.invoke(isScrollingUp)
        }
    }
    LaunchedEffect(key1 = reloadDestination) {
        if (reloadDestination == HomeDestination::class) {
            if (scrollState.firstVisibleItemIndex > 1) scrollState.animateScrollToItem(0)
            sharedViewModel.reloadDestinationDone()
        }
    }
    LaunchedEffect(openAppTime, shareLyricsPermissions) {
        if ((openAppTime == 1 || openAppTime % 15 == 0) && openAppTime <= 60 && !shareLyricsPermissions) showRequestShareLyricsPermissions = true
        else showRequestShareLyricsPermissions = false
    }

    if (showRequestShareLyricsPermissions) {
        ShareSavedLyricsDialog(onDismissRequest = { showRequestShareLyricsPermissions = false }) { contributor -> sharedViewModel.onDoneRequestingShareLyrics(contributor) }
    }

    Box {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.matchParentSize().hazeSource(hazeState)) {
                Image(painterResource(Res.drawable.earix_background), null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop, alpha = 0.8f)
                EarixAuroraBackground(modifier = Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent, Color.Black.copy(alpha = 0.8f)))))
            }
            
            AnimatedVisibility(
                visible = isContentVisible,
                enter = fadeIn(tween(800)) + slideInVertically(tween(800), initialOffsetY = { 50 })
            ) {
                LazyColumn(state = scrollState, verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    item { Spacer(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(top = 16.dp)) }
                    item { AppBrandingTitle(onLongPress = { showLiquidGlassShowcase = true }) }
                    item { EarixGreetingHero(hazeState = hazeState) }
                    item { YourPlaylistsSection(navController = navController, hazeState = hazeState) }
                    item { YourFavoriteArtistsSection(navController = navController, hazeState = hazeState) }
                    item { EndOfPage() }
                }
            }
        }
        if (showLiquidGlassShowcase) LiquidGlassShowcase(onClose = { showLiquidGlassShowcase = false })
    }
}