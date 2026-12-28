package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.ShareSavedLyricsDialog
import com.maxrave.simpmusic.ui.component.liquidglass.LiquidGlassShowcase
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Notifications
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.NotificationDestination
import com.maxrave.simpmusic.viewModel.HomeViewModel
import com.maxrave.simpmusic.viewModel.NotificationViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.update.UpdateCheckResult
import com.maxrave.simpmusic.update.UpdateResultDialog
import com.maxrave.simpmusic.update.downloadUpdateApk
import com.maxrave.simpmusic.update.fetchLatestUpdate
import com.maxrave.simpmusic.utils.VersionManager
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.earix_background

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
    notificationViewModel: NotificationViewModel = koinViewModel(),
    navController: NavController,
) {
    val scrollState = rememberLazyListState()
    val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
    val hasUnreadNotifications by notificationViewModel.hasUnreadNotifications.collectAsStateWithLifecycle()

    val openAppTime by sharedViewModel.openAppTime.collectAsStateWithLifecycle()
    val shareLyricsPermissions by sharedViewModel.shareSavedLyrics.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var hasCheckedForUpdate by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasCheckedForUpdate) {
            hasCheckedForUpdate = true
            val result = fetchLatestUpdate()
            if (result is UpdateCheckResult.Available) updateResult = result
        }
    }

    var showRequestShareLyricsPermissions by rememberSaveable { mutableStateOf(false) }
    var showLiquidGlassShowcase by rememberSaveable { mutableStateOf(false) }

    val hazeState = rememberHazeState(blurEnabled = true)

    LaunchedEffect(scrollState) {
        // Read scroll direction in a flow instead of composing HomeScreen on every scroll frame.
        snapshotFlow { scrollState.firstVisibleItemIndex to scrollState.lastScrolledForward }
            .collect { (index, scrollingForward) ->
                if (index <= 1) onScrolling(true) else onScrolling(!scrollingForward)
            }
    }

    LaunchedEffect(key1 = reloadDestination) {
        if (reloadDestination == HomeDestination::class) {
            if (scrollState.firstVisibleItemIndex > 1) scrollState.animateScrollToItem(0)
            sharedViewModel.reloadDestinationDone()
        }
    }
    
    LaunchedEffect(openAppTime, shareLyricsPermissions) {
        if ((openAppTime == 1 || openAppTime % 15 == 0) && openAppTime <= 60 && !shareLyricsPermissions) {
            showRequestShareLyricsPermissions = true
        } else {
            showRequestShareLyricsPermissions = false
        }
    }

    if (showRequestShareLyricsPermissions) {
        ShareSavedLyricsDialog(
            onDismissRequest = { showRequestShareLyricsPermissions = false },
            onConfirm = { contributor -> sharedViewModel.onDoneRequestingShareLyrics(contributor) },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        
        // Background Image
        Image(
            painter = painterResource(Res.drawable.earix_background), 
            contentDescription = null,
            modifier = Modifier.matchParentSize().hazeSource(hazeState),
            contentScale = ContentScale.Crop
        )
        
        // Keep section insertions and reorders visually settled without changing scroll physics.
        // UI Layer
        LazyColumn(
            state = scrollState,
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                Spacer(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 16.dp),
                )
            }
            
            // Header (Logo + Tagline + Bell)
            item {
                Row(
                    modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        AppBrandingTitle(onLongPress = { showLiquidGlassShowcase = true })
                        Text(
                            text = "Welcome to your frequency.",
                            color = Color.White.copy(alpha = 0.7f),
                            style = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                            modifier = Modifier.padding(start = 20.dp, top = 2.dp)
                        )
                    }
                    
                    // Notification Bell Glass Button
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, end = 4.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .hazeEffect(state = hazeState)
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent)), CircleShape)
                            .clickable { navController.navigate(NotificationDestination) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = SimpIcons.Notifications, 
                            contentDescription = "Notifications",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        // Show the dot only while there are notifications the user has not opened.
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA855F7))
                            )
                        }
                    }
                }
            }
            
            item {
                Box(Modifier.fillMaxWidth().animateItem()) {
                    EarixGreetingHero(hazeState = hazeState)
                }
            }
            item {
                Box(Modifier.fillMaxWidth().animateItem()) {
                    YourPlaylistsSection(navController = navController, hazeState = hazeState)
                }
            }
            item {
                Box(Modifier.fillMaxWidth().animateItem()) {
                    YourFavoriteArtistsSection(navController = navController, hazeState = hazeState)
                }
            }
            item {
                Box(Modifier.fillMaxWidth().animateItem()) {
                    EndOfPage()
                }
            }
        }

        if (showLiquidGlassShowcase) {
            LiquidGlassShowcase(onClose = { showLiquidGlassShowcase = false })
        }
        updateResult?.let { result ->
            UpdateResultDialog(
                result = result,
                currentVersion = VersionManager.getVersionName(),
                onDownload = { info -> downloadUpdateApk(info.apkUrl, info.fileName) },
                onOpenReleases = { uriHandler.openUri(it) },
                onDismiss = { updateResult = null },
            )
        }
    }
}