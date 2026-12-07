package com.maxrave.simpmusic.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.viewModel.SharedViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.ic_headphones
import simpmusic.composeapp.generated.resources.ic_next
import simpmusic.composeapp.generated.resources.ic_pause
import simpmusic.composeapp.generated.resources.ic_play
import simpmusic.composeapp.generated.resources.ic_prev

@Composable
fun MiniPlayer(
    modifier: Modifier = Modifier,
    backdrop: PlatformBackdrop,
    onClick: () -> Unit,
    onClose: () -> Unit,
    sharedViewModel: SharedViewModel = koinInject()
) {
    // Standard SimpMusic State Management
    val nowPlayingData by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val isPlaying by sharedViewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPosition by sharedViewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by sharedViewModel.duration.collectAsStateWithLifecycle()

    val mediaItem = nowPlayingData?.mediaItem
    if (mediaItem == null || mediaItem.id == "EMPTY") return

    val hazeState = remember { HazeState() }

    // Entrance Animation (Slide up from bottom with spring)
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        ),
        exit = fadeOut(animationSpec = tween(300)) + slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(300)
        )
    ) {
        Column(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(24.dp))
                .hazeEffect(state = hazeState)
                .background(Color(0xFF141118).copy(alpha = 0.85f)) // Deep dark glass
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.2f), Color.Transparent)), RoundedCornerShape(24.dp))
                .clickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // --- TOP ROW: Art, Metadata, Icon ---
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Crossfade and scale animation for the Artwork
                AnimatedContent(
                    targetState = mediaItem.thumbnailUrl,
                    transitionSpec = {
                        (fadeIn(tween(300)) + scaleIn(initialScale = 0.96f, animationSpec = tween(300))) togetherWith
                                fadeOut(tween(300))
                    },
                    label = "artAnim"
                ) { targetUrl ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current).data(targetUrl).crossfade(true).build(),
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Text Fade & Slide Animation
                AnimatedContent(
                    targetState = mediaItem.title,
                    transitionSpec = {
                        (fadeIn(tween(250)) + slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(250))) togetherWith
                                (fadeOut(tween(250)) + slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = tween(250)))
                    },
                    label = "textAnim"
                ) { title ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title ?: "Unknown",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaItem.artists?.joinToString { it.name } ?: "Unknown Artist",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Small subtle purple icon on the right
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFA855F7).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_headphones),
                        contentDescription = "Audio Output",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- MIDDLE ROW: Progress ---
            val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatTime(currentPosition),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = progress,
                    onValueChange = { sharedViewModel.seekTo((it * duration).toLong()) },
                    modifier = Modifier.weight(1f).height(16.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color(0xFFA855F7),
                        inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTime(duration),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- BOTTOM ROW: Controls ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable { sharedViewModel.previousTrack() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_prev),
                        contentDescription = "Previous",
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Prominent circular play/pause
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .clickable { sharedViewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play),
                        contentDescription = "Play/Pause",
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable { sharedViewModel.nextTrack() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_next),
                        contentDescription = "Next",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// Helper for time formatting
private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}