package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.domain.data.entities.ArtistEntity
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.repository.ArtistRepository
import com.maxrave.domain.utils.LocalResource
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.LibraryMusic
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.theme.fontFamily
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibraryViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.add_artist
import simpmusic.composeapp.generated.resources.add_playlist
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.create
import simpmusic.composeapp.generated.resources.home_your_favorite_artists
import simpmusic.composeapp.generated.resources.home_your_playlists
import simpmusic.composeapp.generated.resources.playlist_name

private val EarixPurple = Color(0xFFA855F7)
private val CardSize = 76.dp // Slightly larger to match reference
private val CardShape = RoundedCornerShape(22.dp) // Puffier corners
private val VinylIconSize = 32.dp

@Composable
private fun Modifier.homeGlassCard(hazeState: HazeState, onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // Spring physics for the "puffy" press effect
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "cardPress"
    )
    
    return this.size(CardSize)
        .scale(scale)
        // Deep drop shadow for the floating effect
        .shadow(
            elevation = if (isPressed) 4.dp else 12.dp, 
            shape = CardShape, 
            ambientColor = Color.Black.copy(alpha = 0.8f), 
            spotColor = Color.Black.copy(alpha = 0.8f)
        )
        .clip(CardShape)
        .hazeChild(state = hazeState)
        // Dark gradient tint inside the card
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.15f),
                    Color.Black.copy(alpha = 0.4f)
                )
            )
        )
        // Metallic Warm Rim Light (Matches the Hero Card)
        .border(
            width = 1.dp, 
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE5D0B2).copy(alpha = 0.6f), // Warm beige top-left
                    Color.White.copy(alpha = 0.1f),      // Faint middle
                    Color.Transparent
                )
            ), 
            shape = CardShape
        )
        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}

@Composable
fun AppBrandingTitle(onLongPress: () -> Unit = {}) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = 2.sp)) { append("\u018E\u039BRI") }
            withStyle(SpanStyle(Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.sp)) { append("x") }
        },
        fontFamily = fontFamily(),
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).pointerInput(Unit) { detectTapGestures(onLongPress = { onLongPress() }) },
    )
}

@Composable
private fun SectionHeader(title: String, accentColor: Color = EarixPurple, onChevronClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(24.dp).clip(RoundedCornerShape(2.dp)).background(accentColor))
        Spacer(Modifier.width(10.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, style = typo().titleMedium, modifier = Modifier.weight(1f))
        Icon(SimpIcons.ArrowForwardIos, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(24.dp).clickable(onClick = onChevronClick))
    }
}

@Composable
fun YourPlaylistsSection(navController: NavController, hazeState: HazeState, libraryViewModel: LibraryViewModel = koinViewModel()) {
    val playlistsResource by libraryViewModel.yourLocalPlaylist.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { libraryViewModel.getLocalPlaylist() }
    val playlists = (playlistsResource as? LocalResource.Success<List<LocalPlaylistEntity>>)?.data ?: emptyList()
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    SectionHeader(stringResource(Res.string.home_your_playlists), onChevronClick = { navController.navigate(LibraryDestination) })
    Spacer(Modifier.height(12.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
        item("add_playlist") {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.homeGlassCard(hazeState, onClick = { showCreateDialog = true }), contentAlignment = Alignment.Center) {
                    // A warm-tinted icon to match the metallic rim
                    Icon(SimpIcons.LibraryMusic, null, tint = Color(0xFFE5D0B2), modifier = Modifier.size(VinylIconSize))
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.add_playlist), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
        items(playlists, key = { it.id }) { playlist ->
            PlaylistCard(playlist, hazeState) { navController.navigate(LocalPlaylistDestination(playlist.id)) }
        }
    }
    if (showCreateDialog) {
        CreatePlaylistDialog({ showCreateDialog = false }) { title -> libraryViewModel.createPlaylist(title); showCreateDialog = false }
    }
}

@Composable
private fun PlaylistCard(playlist: LocalPlaylistEntity, hazeState: HazeState, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.homeGlassCard(hazeState, onClick = onClick), contentAlignment = Alignment.Center) {
            if (playlist.thumbnail != null) {
                val platformContext = LocalPlatformContext.current
                val artModel = remember(playlist.thumbnail) { ImageRequest.Builder(platformContext).data(playlist.thumbnail).diskCachePolicy(CachePolicy.ENABLED).diskCacheKey(playlist.thumbnail).crossfade(true).build() }
                AsyncImage(artModel, null, placeholder = rememberHolderPainter(), error = rememberHolderPainter(), contentScale = ContentScale.Crop, modifier = Modifier.size(CardSize - 6.dp).clip(RoundedCornerShape(16.dp)))
            } else {
                Icon(SimpIcons.LibraryMusic, null, tint = Color.White, modifier = Modifier.size(VinylIconSize))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(playlist.title, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.width(CardSize))
    }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.add_playlist)) },
        text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(Res.string.playlist_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = { onConfirm(title.trim()) }) { Text(stringResource(Res.string.create), color = MaterialTheme.colorScheme.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
fun YourFavoriteArtistsSection(navController: NavController, hazeState: HazeState, artistRepository: ArtistRepository = koinInject()) {
    val followedArtists by artistRepository.getFollowedArtists().collectAsStateWithLifecycle(initialValue = emptyList())
    // Using the gold color from the reference image for the Artists section
    SectionHeader(stringResource(Res.string.home_your_favorite_artists), accentColor = Color(0xFFE5D0B2), onChevronClick = { navController.navigate(LibraryDestination) })
    Spacer(Modifier.height(12.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
        item("add_artist") {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.homeGlassCard(hazeState, onClick = { navController.navigate(SearchDestination) }), contentAlignment = Alignment.Center) {
                    Icon(SimpIcons.LibraryMusic, null, tint = Color(0xFFE5D0B2), modifier = Modifier.size(VinylIconSize))
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.add_artist), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
        items(followedArtists, key = { it.channelId }) { artist ->
            ArtistCard(artist, hazeState) { navController.navigate(ArtistDestination(artist.channelId)) }
        }
    }
}

@Composable
private fun ArtistCard(artist: ArtistEntity, hazeState: HazeState, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.homeGlassCard(hazeState, onClick = onClick), contentAlignment = Alignment.Center) {
            if (artist.thumbnails != null) {
                val platformContext = LocalPlatformContext.current
                val artModel = remember(artist.thumbnails) { ImageRequest.Builder(platformContext).data(artist.thumbnails).diskCachePolicy(CachePolicy.ENABLED).diskCacheKey(artist.thumbnails).crossfade(true).build() }
                AsyncImage(artModel, null, placeholder = rememberHolderPainter(), error = rememberHolderPainter(), contentScale = ContentScale.Crop, modifier = Modifier.size(CardSize - 6.dp).clip(CircleShape))
            } else {
                Icon(SimpIcons.LibraryMusic, null, tint = Color.White, modifier = Modifier.size(VinylIconSize))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(artist.name, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.width(CardSize))
    }
}