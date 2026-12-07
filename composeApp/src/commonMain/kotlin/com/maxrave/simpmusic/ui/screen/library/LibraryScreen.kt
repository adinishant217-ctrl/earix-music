package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.extension.isScrollingUp
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.GridLibraryPlaylist
import com.maxrave.simpmusic.ui.component.selection.SongSelectionTopAppBar
import com.maxrave.simpmusic.ui.component.selection.rememberSongSelectionState
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.ic_download
import simpmusic.composeapp.generated.resources.ic_heart
import simpmusic.composeapp.generated.resources.ic_more
import simpmusic.composeapp.generated.resources.library
import simpmusic.composeapp.generated.resources.no_YouTube_playlists
import simpmusic.composeapp.generated.resources.no_charts_found
import simpmusic.composeapp.generated.resources.no_favorite_playlists
import simpmusic.composeapp.generated.resources.no_favorite_podcasts
import simpmusic.composeapp.generated.resources.no_playlists_added
import simpmusic.composeapp.generated.resources.no_playlists_downloaded

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
fun LibraryScreen(
    innerPadding: PaddingValues,
    viewModel: LibraryViewModel = koinViewModel(),
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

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

    val dynamicPadding = PaddingValues(
        start = innerPadding.calculateStartPadding(layoutDirection),
        top = topAppBarHeight,
        end = innerPadding.calculateEndPadding(layoutDirection),
        bottom = innerPadding.calculateBottomPadding()
    )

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
                        contentPadding = dynamicPadding,
                        state = state,
                    ) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LibraryCategoryButton(
                                        title = "Favorite",
                                        iconContent = { Image(painterResource(Res.drawable.ic_heart), null, Modifier.size(22.dp)) },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f)
                                    ) { viewModel.setCurrentScreen(LibraryChipType.FAVORITE_PLAYLIST) }

                                    LibraryCategoryButton(
                                        title = "Followed",
                                        iconContent = { Icon(SimpIcons.PeopleAlt, null, tint = Color.White, modifier = Modifier.size(22.dp)) },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f)
                                    ) { viewModel.setCurrentScreen(LibraryChipType.YOUTUBE_MUSIC_PLAYLIST) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LibraryCategoryButton(
                                        title = "Most Played",
                                        iconContent = { Icon(SimpIcons.History, null, tint = Color.White, modifier = Modifier.size(22.dp)) },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f)
                                    ) { }

                                    LibraryCategoryButton(
                                        title = "Downloaded",
                                        iconContent = { Image(painterResource(Res.drawable.ic_download), null, Modifier.size(22.dp)) },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f)
                                    ) { viewModel.setCurrentScreen(LibraryChipType.DOWNLOADED_PLAYLIST) }
                                }
                            }
                        }

                        item {
                            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        Modifier
                                            .width(4.dp)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFA855F7))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Recently Added",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = SimpIcons.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp).clickable { navController.navigate(RecentlySongsDestination) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))

                                // FIXED: Just use SongEntity directly, no RecentlyType wrapper
                                val songs = recentlyAdded.data
                                if (!songs.isNullOrEmpty()) {
                                    val item = songs.first()
                                    // SongEntity is the type directly if there's no RecentlyType
                                    RecentlyAddedSongRow(item, hazeState) { }
                                }
                            }
                        }
                        item { EndOfPage() }
                    }
                }

                LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> {
                    GridLibraryPlaylist(navController, dynamicPadding, youTubePlaylist, emptyText = Res.string.no_YouTube_playlists, onScrolling = onScrolling) { viewModel.getYouTubePlaylist() }
                }
                LibraryChipType.YOUTUBE_MIX_FOR_YOU -> Unit
                LibraryChipType.LOCAL_PLAYLIST -> {
                    GridLibraryPlaylist(navController, dynamicPadding, yourLocalPlaylist, onScrolling = onScrolling, emptyText = Res.string.no_playlists_added, createNewPlaylist = { showAddSheet = true }) { viewModel.getLocalPlaylist() }
                }
                LibraryChipType.FAVORITE_PLAYLIST -> {
                    GridLibraryPlaylist(navController, dynamicPadding, favoritePlaylist, emptyText = Res.string.no_favorite_playlists, onScrolling = onScrolling) { viewModel.getPlaylistFavorite() }
                }
                LibraryChipType.DOWNLOADED_PLAYLIST -> {
                    GridLibraryPlaylist(navController, dynamicPadding, downloadedPlaylist, emptyText = Res.string.no_playlists_downloaded, onScrolling = onScrolling) { viewModel.getDownloadedPlaylist() }
                }
                LibraryChipType.FAVORITE_PODCAST -> {
                    GridLibraryPlaylist(navController, dynamicPadding, favoritePodcasts, emptyText = Res.string.no_favorite_podcasts, onScrolling = onScrolling) { viewModel.getFavoritePodcasts() }
                }
                LibraryChipType.CHART -> {
                    GridLibraryPlaylist(navController, dynamicPadding, chartPlaylists, emptyText = Res.string.no_charts_found, onScrolling = onScrolling) { viewModel.getChartPlaylists() }
                }
                LibraryChipType.WRAPPED -> {
                    LibraryWrappedTab(navController = navController, contentPadding = dynamicPadding, recaps = monthlyRecaps, onScrolling = onScrolling) { viewModel.getMonthlyRecaps() }
                }
            }
        }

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
                    GlassIconButton(hazeState, SimpIcons.History) { navController.navigate(RecentlySongsDestination) }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(hazeState, SimpIcons.PeopleAlt) { navController.navigate(ListenTogetherDestination) }
                    Spacer(modifier = Modifier.width(16.dp))
                },
            )
            AnimatedVisibility(visible = selectionState.isActive) {
                SongSelectionTopAppBar(
                    state = selectionState,
                    windowInsets = WindowInsets(0),
                    onSelectAll = { },
                    onOpenActions = { showSelectionSheet = true },
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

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
    iconContent: @Composable () -> Unit,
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
            iconContent()
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RecentlyAddedSongRow(song: SongEntity, hazeState: HazeState, onClick: () -> Unit) {
    // EXACT SongEntity properties confirmed from SharedViewModel
    // - title: String
    // - artistName: List<String>?
    // - videoId: String (used for thumbnail URL)
    // Note: 'thumbnail' is NOT on SongEntity, so we construct a YouTube thumbnail URL
    val thumbnailUrl = "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"

    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFA855F7), RoundedCornerShape(12.dp))
                .padding(2.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current).data(thumbnailUrl).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = song.artistName?.joinToString(", ") ?: "",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState)
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_more),
                contentDescription = "Options",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}