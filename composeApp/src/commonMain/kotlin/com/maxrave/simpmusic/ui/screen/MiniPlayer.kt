
package com.maxrave.simpmusic.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.ic_headphones
import simpmusic.composeapp.generated.resources.ic_next
import simpmusic.composeapp.generated.resources.ic_pause
import simpmusic.composeapp.generated.resources.ic_play
import simpmusic.composeapp.generated.resources.ic_prev
import kotlin.math.roundToInt

private val MiniPlayerPurple = Color(0xFFA855F7)
private val MiniPlayerShape = RoundedCornerShape(20.dp)

@Composable
fun MiniPlayer(
    modifier: Modifier = Modifier,
    backdrop: PlatformBackdrop,
    hazeState: HazeState,
    onClick: () -> Unit,
    onClose: () -> Unit,
    sharedViewModel: SharedViewModel = koinInject()
) {
    val nowPlayingData by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timeline by sharedViewModel.timeline.collectAsStateWithLifecycle()

    // Stable local value avoids delegated-property smart-cast errors.
    val currentData = nowPlayingData
    if (currentData?.isNotEmpty() != true) return

    val mediaItem = currentData.mediaItem ?: return
    val songEntity = currentData.songEntity

    val thumbnail = mediaItem.metadata.artworkUri
    val title = songEntity?.title
        ?: mediaItem.metadata.title
        ?: "Unknown Title"

    val artist = songEntity?.artistName
        ?.joinToString(", ")
        ?.takeIf { it.isNotBlank() }
        ?: mediaItem.metadata.artist
        ?: "Unknown Artist"

    val isPlaying = controllerState.isPlaying
    val duration = timeline.total.coerceAtLeast(0L)
    val currentPosition = timeline.current.coerceIn(0L, duration)

    val progress = if (duration > 0L) {
        (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }

    var isVisible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    AnimatedVisibility(
        visible = isVisible && !isClosing,
        enter = fadeIn(tween(260)) +
            slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = tween(280)
            ),
        exit = fadeOut(tween(220)) +
            slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = tween(220)
            )
    ) {
        Column(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .offset {
                    IntOffset(
                        x = 0,
                        y = offsetY.value.roundToInt()
                    )
                }
                .shadow(
                    elevation = 12.dp,
                    shape = MiniPlayerShape,
                    ambientColor = Color.Black.copy(alpha = 0.24f),
                    spotColor = MiniPlayerPurple.copy(alpha = 0.10f)
                )
                .clip(MiniPlayerShape)
                // Uses the shared screen HazeState supplied by App.kt.
                .hazeEffect(state = hazeState)
                .background(Color(0xE817171B))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            MiniPlayerPurple.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.045f)
                        )
                    ),
                    shape = MiniPlayerShape
                )
                .pointerInput(isClosing) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change: PointerInputChange, dragAmount: Float ->
                            if (!isClosing && offsetY.value + dragAmount > 0f) {
                                change.consume()

                                coroutineScope.launch {
                                    offsetY.snapTo(
                                        (offsetY.value + dragAmount * 1.15f)
                                            .coerceAtMost(size.height.toFloat() * 1.5f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(220)
                                )
                            }
                        },
                        onDragEnd = {
                            coroutineScope.launch {
                                if (offsetY.value > 70f) {
                                    isClosing = true
                                    onClose()
                                } else {
                                    offsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(220)
                                    )
                                }
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Album artwork and track information.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                ) {
                    AnimatedContent(
                        targetState = thumbnail,
                        transitionSpec = {
                            (
                                fadeIn(tween(260)) +
                                    scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = tween(260)
                                    )
                            ) togetherWith fadeOut(tween(220))
                        },
                        label = "miniPlayerArtwork"
                    ) { targetUrl ->
                        AsyncImage(
                            model = ImageRequest.Builder(LocalPlatformContext.current)
                                .data(targetUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Cover Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.width(11.dp))

                AnimatedContent(
                    targetState = title to artist,
                    transitionSpec = {
                        (
                            fadeIn(tween(240)) +
                                slideInVertically(
                                    initialOffsetY = { it / 3 },
                                    animationSpec = tween(240)
                                )
                        ) togetherWith fadeOut(tween(180))
                    },
                    label = "miniPlayerTrackInfo",
                    modifier = Modifier.weight(1f)
                ) { trackInfo ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = trackInfo.first,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = trackInfo.second,
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MiniPlayerPurple.copy(alpha = 0.14f))
                        .clickable { onClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_headphones),
                        contentDescription = "Open Player",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Playback timeline.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(currentPosition),
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 10.sp
                )

                Spacer(Modifier.width(7.dp))

                Slider(
                    value = progress,
                    onValueChange = { value ->
                        if (duration > 0L) {
                            sharedViewModel.onUIEvent(
                                UIEvent.UpdateProgress(
                                    (value.coerceIn(0f, 1f) * duration).toFloat()
                                )
                            )
                        }
                    },
                    enabled = duration > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MiniPlayerPurple,
                        inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                        disabledThumbColor = Color.White.copy(alpha = 0.3f),
                        disabledActiveTrackColor = MiniPlayerPurple.copy(alpha = 0.35f),
                        disabledInactiveTrackColor = Color.White.copy(alpha = 0.07f)
                    )
                )

                Spacer(Modifier.width(7.dp))

                Text(
                    text = formatTime(duration),
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 10.sp
                )
            }

            Spacer(Modifier.height(5.dp))

            // Playback controls.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable {
                            sharedViewModel.onUIEvent(UIEvent.Previous)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_prev),
                        contentDescription = "Previous",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(30.dp))

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.20f),
                            shape = CircleShape
                        )
                        .clickable {
                            sharedViewModel.onUIEvent(UIEvent.PlayPause)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            if (isPlaying) {
                                Res.drawable.ic_pause
                            } else {
                                Res.drawable.ic_play
                            }
                        ),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(27.dp)
                    )
                }

                Spacer(Modifier.width(30.dp))

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable {
                            sharedViewModel.onUIEvent(UIEvent.Next)
                        },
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

private fun formatTime(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L

    return "%d:%02d".format(min, sec)
}