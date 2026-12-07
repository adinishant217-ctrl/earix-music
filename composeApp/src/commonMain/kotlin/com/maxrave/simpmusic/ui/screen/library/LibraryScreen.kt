package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.common.LibraryChipType
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.utils.LocalResource
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.extension.copy
import com.maxrave.simpmusic.extension.isScrollingUp
import com.maxrave.simpmusic.ui.component.AddToPlaylistModalBottomSheet
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.GridLibraryPlaylist
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.selection.SelectedSongsBottomSheet
import com.maxrave.simpmusic.ui.component.selection.SongSelectionTopAppBar
import com.maxrave.simpmusic.ui.component.selection.rememberSongSelectionState
import com.maxrave.simpmusic.ui.icon.History
import com.maxrave.simpmusic.ui.icon.PeopleAlt
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.RecentlySongsDestination
import com.maxrave.simpmusic.ui.navigation.destination.listentogether.ListenTogetherDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibraryViewModel
import com.maxrave.simpmusic.viewModel.SongSelectionViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.create
import simpmusic.composeapp.generated.resources.library
import simpmusic.composeapp.generated.resources.no_YouTube_playlists
import simpmusic.composeapp.generated.resources.no_charts_found
import simpmusic.composeapp.generated.resources.no_favorite_playlists
import simpmusic.composeapp.generated.resources.no_favorite_podcasts
import simpmusic.composeapp.generated.resources.no_playlists_added
import simpmusic.composeapp.generated.resources.no_playlists_downloaded
import simpmusic.composeapp.generated.resources.playlist_name
import simpmusic.composeapp.generated.resources.playlist_name_cannot_be_empty

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
fun LibraryScreen(
    innerPadding: PaddingValues,
    viewModel: LibraryViewModel = koinViewModel(),
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val density = LocalDensity.current

    val loggedIn by viewModel.youtubeLoggedIn.collectAsStateWithLifecycle(initialValue = false)
    val localTrackingEnabled by viewModel.localTrackingEnabled.collectAsStateWithLifecycle(initialValue = false)
    val monthlyRecaps by viewModel.monthlyRecaps.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlayingVideoId.collectAsStateWithLifecycle()
    val youTubePlaylist by viewModel.youTubePlaylist.collectAsStateWithLifecycle()
    val listCanvasSong by viewModel.listCanvasSong.collectAsStateWithLifecycle()
    val yourLocalPlaylist by viewModel.yourLocalPlaylist.collectAsStateWithLifecycle()
    val favoritePlaylist by viewModel.favoritePlaylist.collectAsStateWithLifecycle()
    val downloadedPlaylist by viewModel.downloadedPlaylist.collectAsStateWithLifecycle()
    val favoritePodcasts by viewModel.favoritePodcasts.collectAsStateWithLifecycle()
    val chartPlaylists by viewModel.chartPlaylists.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    val accountThumbnail by viewModel.accountThumbnail.collectAsStateWithLifecycle()
    val hazeState = rememberHazeState(blurEnabled = true)

    var topAppBarHeight by remember { mutableStateOf(0.dp) }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(nowPlaying) {
        Logger.w("LibraryScreen", "Check nowPlaying: $nowPlaying")
        viewModel.getRecentlyAdded()
    }

    val currentFilter by viewModel.currentScreen.collectAsStateWithLifecycle()

    LaunchedEffect(currentFilter) {
        when (currentFilter) {
            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> if (youTubePlaylist.data.isNullOrEmpty()) viewModel.getYouTubePlaylist()
            LibraryChipType.YOUTUBE_MIX_FOR_YOU -> viewModel.setCurrentScreen(LibraryChipType.YOUR_LIBRARY)
            LibraryChipType.YOUR_LIBRARY -> {
                viewModel.getCanvasSong()
                viewModel.getRecentlyAdded()
            }
            LibraryChipType.LOCAL_PLAYLIST -> viewModel.getLocalPlaylist()
            LibraryChipType.FAVORITE_PLAYLIST -> viewModel.getPlaylistFavorite()
            LibraryChipType.DOWNLOADED_PLAYLIST -> viewModel.getDownloadedPlaylist()
            LibraryChipType.FAVORITE_PODCAST -> viewModel.getFavoritePodcasts()
            LibraryChipType.CHART -> if (chartPlaylists.data.isNullOrEmpty()) viewModel.getChartPlaylists()
            LibraryChipType.WRAPPED -> viewModel.getMonthlyRecaps()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            modifier = Modifier.hazeSource(hazeState),
            targetState = currentFilter,
        ) { filter ->
            when (filter) {
                LibraryChipType.YOUR_LIBRARY -> {
                    val state = rememberLazyListState()
                    val isScrollingUp by state.isScrollingUp()
                    LaunchedEffect(state) {
                        snapshotFlow { state.firstVisibleItemIndex }
                            .collect {
                                if (it <= 1) onScrolling.invoke(true) else onScrolling.invoke(isScrollingUp)
                            }
                    }
                    LazyColumn(
                        contentPadding = innerPadding.copy(top = topAppBarHeight),
                        state = state,
                    ) {
                        // --- NEW CATEGORY GRID ---
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LibraryCategoryButton("Favorite", SimpIcons.Favorite, hazeState, Modifier.weight(1f)) {
                                        viewModel.setCurrentScreen(LibraryChipType.FAVORITE_PLAYLIST)
                                    }
                                    LibraryCategoryButton("Followed", SimpIcons.PeopleAlt, hazeState, Modifier.weight(1f)) {
                                        viewModel.setCurrentScreen(LibraryChipType.YOUTUBE_MUSIC_PLAYLIST)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LibraryCategoryButton("Most Played", SimpIcons.History, hazeState, Modifier.weight(1f)) {
                                        // Navigate to Most Played
                                    }
                                    LibraryCategoryButton("Downloaded", SimpIcons.Download, hazeState, Modifier.weight(1f)) {
                                        viewModel.setCurrentScreen(LibraryChipType.DOWNLOADED_PLAYLIST)
                                    }
                                }
                            }
                        }

                        if (!listCanvasSong.data.isNullOrEmpty()) {
                            item { /* CanvasSong logic */ }
                        }

                        // --- NEW RECENTLY ADDED SECTION ---
                        item {
                            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                                Spacer(Modifier.height(16.dp))
                                // Section Header with purple bar
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .width(4.dp)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFA855F7))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Recently Added",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                
                                // Song Item
                                val songs = recentlyAdded.data ?: emptyList()
                                if (songs.isNotEmpty()) {
                                    val song = songs.first() // Just taking the first one as per reference
                                    RecentlyAddedSongRow(song, hazeState, onClick = {
                                        // Handle play song
                                    })
                                }
                            }
                        }
                        item { EndOfPage() }
                    }
                }

                LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), youTubePlaylist, emptyText = Res.string.no_YouTube_playlists, onScrolling = onScrolling) { viewModel.getYouTubePlaylist() }
                }
                LibraryChipType.YOUTUBE_MIX_FOR_YOU -> Unit
                LibraryChipType.LOCAL_PLAYLIST -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), yourLocalPlaylist, onScrolling = onScrolling, emptyText = Res.string.no_playlists_added, createNewPlaylist = { showAddSheet = true }) { viewModel.getLocalPlaylist() }
                }
                LibraryChipType.FAVORITE_PLAYLIST -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), favoritePlaylist, emptyText = Res.string.no_favorite_playlists, onScrolling = onScrolling) { viewModel.getPlaylistFavorite() }
                }
                LibraryChipType.DOWNLOADED_PLAYLIST -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), downloadedPlaylist, emptyText = Res.string.no_playlists_downloaded, onScrolling = onScrolling) { viewModel.getDownloadedPlaylist() }
                }
                LibraryChipType.FAVORITE_PODCAST -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), favoritePodcasts, emptyText = Res.string.no_favorite_podcasts, onScrolling = onScrolling) { viewModel.getFavoritePodcasts() }
                }
                LibraryChipType.CHART -> {
                    GridLibraryPlaylist(navController, innerPadding.copy(top = topAppBarHeight), chartPlaylists, emptyText = Res.string.no_charts_found, onScrolling = onScrolling) { viewModel.getChartPlaylists() }
                }
                LibraryChipType.WRAPPED -> {
                    LibraryWrappedTab(navController = navController, contentPadding = innerPadding.copy(top = topAppBarHeight), recaps = monthlyRecaps, onScrolling = onScrolling) { viewModel.getMonthlyRecaps() }
                }
            }
        }

        // TopAppBar area
        Column(
            Modifier
                .hazeEffect(hazeState, style = HazeMaterials.ultraThin()) { blurEnabled = true }
                .onGloballyPositioned { coordinates ->
                    topAppBarHeight = with(density) { coordinates.size.height.toDp() }
                },
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(Res.string.library),
                            style = typo().titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 28.sp
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(width = 30.dp, height = 3.dp)
                                .background(Color(0xFFA855F7), shape = RoundedCornerShape(1.5.dp)),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    // Circular Glass Buttons for History and People
                    GlassIconButton(hazeState, SimpIcons.History) { navController.navigate(RecentlySongsDestination) }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(hazeState, SimpIcons.PeopleAlt) { navController.navigate(ListenTogetherDestination) }
                    Spacer(modifier = Modifier.width(16.dp))
                },
            )
            // Selection bar logic remains here
            AnimatedVisibility(visible = selectionState.isActive) {
                SongSelectionTopAppBar(
                    state = selectionState,
                    windowInsets = WindowInsets(0),
                    onSelectAll = { /* ... */ },
                    onOpenActions = { showSelectionSheet = true },
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }

    // Bottom sheets logic
    if (showAddSheet) {
        // ... (Keep your existing ModalBottomSheet code for creating playlist)
    }
}

// --- NEW COMPONENTS ---

@Composable
fun GlassIconButton(hazeState: HazeState, icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .hazeEffect(state = hazeState)
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent)), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun LibraryCategoryButton(
    title: String,
    icon: ImageVector,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .hazeEffect(state = hazeState)
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1A24).copy(alpha = 0.5f), Color.Black.copy(alpha = 0.8f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.05f), Color.Transparent)), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFA855F7).copy(alpha = 0.6f), Color(0xFFA855F7).copy(alpha = 0.1f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color(0xFFE9D5FF), modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RecentlyAddedSongRow(song: SongEntity, hazeState: HazeState, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Album Art with purple border glow
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFA855F7), RoundedCornerShape(12.dp))
                .padding(2.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current).data(song.thumbnail).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(text = song.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = song.artists.joinToString { it.name }, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        
        // 3 Dot Glass Button
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState)
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Options", tint = Color.White)
        }
    }
}