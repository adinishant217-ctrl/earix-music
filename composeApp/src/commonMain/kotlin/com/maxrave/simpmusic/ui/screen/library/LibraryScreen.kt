
package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.ImageBitmap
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
import com.maxrave.domain.data.type.RecentlyType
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
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.listentogether.ListenTogetherDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibraryViewModel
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
import simpmusic.composeapp.generated.resources.library
import simpmusic.composeapp.generated.resources.no_YouTube_playlists
import simpmusic.composeapp.generated.resources.no_charts_found
import simpmusic.composeapp.generated.resources.no_favorite_playlists
import simpmusic.composeapp.generated.resources.no_favorite_podcasts
import simpmusic.composeapp.generated.resources.no_playlists_added
import simpmusic.composeapp.generated.resources.no_playlists_downloaded

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class, ExperimentalFoundationApi::class)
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
    val yourLocalPlaylist by viewModel.yourLocalPlaylist.collectAsStateWithLifecycle()
    val favoritePlaylist by viewModel.favoritePlaylist.collectAsStateWithLifecycle()
    val downloadedPlaylist by viewModel.downloadedPlaylist.collectAsStateWithLifecycle()
    val favoritePodcasts by viewModel.favoritePodcasts.collectAsStateWithLifecycle()
    val chartPlaylists by viewModel.chartPlaylists.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()

    val selectionState = rememberSongSelectionState()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    val hazeState = rememberHazeState(blurEnabled = true)

    var topAppBarHeight by remember { mutableStateOf(0.dp) }
    var showAddSheet by remember { mutableStateOf(false) }

    val currentFilter by viewModel.currentScreen.collectAsStateWithLifecycle()

    LaunchedEffect(nowPlaying) {
        Logger.w("LibraryScreen", "Check nowPlaying: $nowPlaying")
        viewModel.getRecentlyAdded()
    }

    LaunchedEffect(currentFilter) {
        when (currentFilter) {
            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST ->
                if (youTubePlaylist.data.isNullOrEmpty()) viewModel.getYouTubePlaylist()

            LibraryChipType.YOUTUBE_MIX_FOR_YOU ->
                viewModel.setCurrentScreen(LibraryChipType.YOUR_LIBRARY)

            LibraryChipType.YOUR_LIBRARY -> {
                viewModel.getRecentlyAdded()
            }

            LibraryChipType.LOCAL_PLAYLIST -> viewModel.getLocalPlaylist()
            LibraryChipType.FAVORITE_PLAYLIST -> viewModel.getPlaylistFavorite()
            LibraryChipType.DOWNLOADED_PLAYLIST -> viewModel.getDownloadedPlaylist()
            LibraryChipType.FAVORITE_PODCAST -> viewModel.getFavoritePodcasts()

            LibraryChipType.CHART ->
                if (chartPlaylists.data.isNullOrEmpty()) viewModel.getChartPlaylists()

            LibraryChipType.WRAPPED -> viewModel.getMonthlyRecaps()
        }
    }

    val dynamicPadding = PaddingValues(
        start = innerPadding.calculateStartPadding(layoutDirection),
        top = topAppBarHeight,
        end = innerPadding.calculateEndPadding(layoutDirection),
        bottom = innerPadding.calculateBottomPadding(),
    )

    fun openDynamicPlaylist(type: LibraryDynamicPlaylistType) {
        navController.navigate(
            LibraryDynamicPlaylistDestination(
                type = type.toStringParams(),
            ),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            modifier = Modifier.hazeSource(hazeState),
            targetState = currentFilter,
            label = "LibraryContent",
        ) { filter ->
            when (filter) {
                LibraryChipType.YOUR_LIBRARY -> {
                    val state = rememberLazyListState()
                    val isScrollingUp by state.isScrollingUp()

                    LaunchedEffect(state) {
                        snapshotFlow { state.firstVisibleItemIndex }
                            .collect {
                                if (it <= 1) {
                                    onScrolling(true)
                                } else {
                                    onScrolling(isScrollingUp)
                                }
                            }
                    }

                    val recentSongs = recentlyAdded.data
                        .orEmpty()
                        .filterIsInstance<SongEntity>()
                        .take(5)

                    LazyColumn(
                        contentPadding = dynamicPadding,
                        state = state,
                    ) {
                        item {
                            Column(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LibraryCategoryButton(
                                        title = "Favorite",
                                        iconContent = {
                                            Image(
                                                painter = painterResource(Res.drawable.ic_heart),
                                                contentDescription = "Favorite",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(25.dp),
                                            )
                                        },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        openDynamicPlaylist(LibraryDynamicPlaylistType.Favorite)
                                    }

                                    LibraryCategoryButton(
                                        title = "Followed",
                                        iconContent = {
                                            Icon(
                                                imageVector = SimpIcons.PeopleAlt,
                                                contentDescription = "Followed",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        openDynamicPlaylist(LibraryDynamicPlaylistType.Followed)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LibraryCategoryButton(
                                        title = "Most Played",
                                        iconContent = {
                                            Icon(
                                                imageVector = SimpIcons.History,
                                                contentDescription = "Most Played",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        openDynamicPlaylist(LibraryDynamicPlaylistType.MostPlayed)
                                    }

                                    LibraryCategoryButton(
                                        title = "Downloaded",
                                        iconContent = {
                                            Image(
                                                painter = painterResource(Res.drawable.ic_download),
                                                contentDescription = "Downloaded",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(25.dp),
                                            )
                                        },
                                        hazeState = hazeState,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        openDynamicPlaylist(LibraryDynamicPlaylistType.Downloaded)
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                            ) {
                                Spacer(Modifier.height(20.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate(RecentlySongsDestination)
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(25.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFA855F7)),
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Text(
                                        text = "Recently Added",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        modifier = Modifier.weight(1f),
                                    )

                                    Text(
                                        text = "See all",
                                        color = Color(0xFFC5A0F5),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Icon(
                                        imageVector = SimpIcons.ArrowForwardIos,
                                        contentDescription = "See all recently added",
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                Spacer(Modifier.height(16.dp))

                                if (recentSongs.isNotEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        itemsPlaceholder(recentSongs, hazeState) {
                                            navController.navigate(RecentlySongsDestination)
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.045f))
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.08f),
                                                RoundedCornerShape(18.dp),
                                            )
                                            .clickable {
                                                navController.navigate(RecentlySongsDestination)
                                            }
                                            .padding(18.dp),
                                    ) {
                                        Text(
                                            text = "Your recently added music will appear here",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(Modifier.animateItem()) {
                                Spacer(Modifier.height(16.dp))
                                EndOfPage()
                            }
                        }
                    }
                }

                LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        youTubePlaylist,
                        emptyText = Res.string.no_YouTube_playlists,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getYouTubePlaylist()
                    }
                }

                LibraryChipType.YOUTUBE_MIX_FOR_YOU -> Unit

                LibraryChipType.LOCAL_PLAYLIST -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        yourLocalPlaylist,
                        onScrolling = onScrolling,
                        emptyText = Res.string.no_playlists_added,
                        createNewPlaylist = { showAddSheet = true },
                    ) {
                        viewModel.getLocalPlaylist()
                    }
                }

                LibraryChipType.FAVORITE_PLAYLIST -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        favoritePlaylist,
                        emptyText = Res.string.no_favorite_playlists,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getPlaylistFavorite()
                    }
                }

                LibraryChipType.DOWNLOADED_PLAYLIST -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        downloadedPlaylist,
                        emptyText = Res.string.no_playlists_downloaded,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getDownloadedPlaylist()
                    }
                }

                LibraryChipType.FAVORITE_PODCAST -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        favoritePodcasts,
                        emptyText = Res.string.no_favorite_podcasts,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getFavoritePodcasts()
                    }
                }

                LibraryChipType.CHART -> {
                    GridLibraryPlaylist(
                        navController,
                        dynamicPadding,
                        chartPlaylists,
                        emptyText = Res.string.no_charts_found,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getChartPlaylists()
                    }
                }

                LibraryChipType.WRAPPED -> {
                    LibraryWrappedTab(
                        navController = navController,
                        contentPadding = dynamicPadding,
                        recaps = monthlyRecaps,
                        onScrolling = onScrolling,
                    ) {
                        viewModel.getMonthlyRecaps()
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .hazeEffect(hazeState, style = HazeMaterials.ultraThin()) {
                    blurEnabled = true
                }
                .onGloballyPositioned { coordinates ->
                    topAppBarHeight = with(density) {
                        coordinates.size.height.toDp()
                    }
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
                            fontSize = 28.sp,
                        )

                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(width = 30.dp, height = 3.dp)
                                .background(
                                    Color(0xFFA855F7),
                                    shape = RoundedCornerShape(1.5.dp),
                                ),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                actions = {
                    GlassIconButton(hazeState, SimpIcons.History) {
                        navController.navigate(RecentlySongsDestination)
                    }

                    Spacer(Modifier.width(8.dp))

                    GlassIconButton(hazeState, SimpIcons.PeopleAlt) {
                        navController.navigate(ListenTogetherDestination)
                    }

                    Spacer(Modifier.width(16.dp))
                },
            )

            AnimatedVisibility(visible = selectionState.isActive) {
                SongSelectionTopAppBar(
                    state = selectionState,
                    windowInsets = WindowInsets(0),
                    onSelectAll = {},
                    onOpenActions = { showSelectionSheet = true },
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
fun GlassIconButton(
    hazeState: HazeState,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .hazeEffect(state = hazeState)
            .background(Color.White.copy(alpha = 0.1f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.4f),
                        Color.Transparent,
                    ),
                ),
                CircleShape,
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun LibraryCategoryButton(
    title: String,
    iconContent: @Composable () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(20.dp))
            .hazeEffect(state = hazeState)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF292333).copy(alpha = 0.72f),
                        Color(0xFF15131C).copy(alpha = 0.92f),
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.035f),
                        Color.Transparent,
                    ),
                ),
                RoundedCornerShape(20.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFA855F7).copy(alpha = 0.48f),
                            Color(0xFFA855F7).copy(alpha = 0.09f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            iconContent()
        }

        Spacer(Modifier.width(10.dp))

        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun itemsPlaceholder(
    songs: List<SongEntity>,
    hazeState: HazeState,
    onClick: (SongEntity) -> Unit,
) {
    songs.forEach { song ->
        RecentlyAddedSongRow(
            song = song,
            hazeState = hazeState,
            onClick = { onClick(song) },
        )
    }
}

@Composable
fun RecentlyAddedSongRow(
    song: SongEntity,
    hazeState: HazeState,
    onClick: () -> Unit,
) {
    val thumbnailUrl = "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.075f),
                RoundedCornerShape(16.dp),
            )
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .data(thumbnailUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(11.dp))
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.12f),
                    RoundedCornerShape(11.dp),
                ),
        )

        Spacer(Modifier.width(13.dp))

        Column(
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = song.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = song.artistName?.joinToString(", ").orEmpty(),
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = SimpIcons.ArrowForwardIos,
            contentDescription = "Open Recently Added",
            tint = Color.White.copy(alpha = 0.48f),
            modifier = Modifier
                .padding(start = 8.dp)
                .size(15.dp),
        )
    }
}
