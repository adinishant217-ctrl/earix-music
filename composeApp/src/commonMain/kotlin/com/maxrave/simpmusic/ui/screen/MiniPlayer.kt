
package com.maxrave.simpmusic.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val MiniPlayerPurple = Color(0xFFA855F7)
private val MiniPlayerShape = RoundedCornerShape(25.dp)
private val GlassSurface = Color.White.copy(alpha = 0.055f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayer(
    modifier: Modifier = Modifier,
    backdrop: PlatformBackdrop,
    hazeState: HazeState,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onDoubleClick: () -> Unit = onClick,
    sharedViewModel: SharedViewModel = koinInject()
) {
    val nowPlayingData by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timeline by sharedViewModel.timeline.collectAsStateWithLifecycle()
    val currentData = nowPlayingData
    if (currentData?.isNotEmpty() != true) return

    val mediaItem = currentData.mediaItem ?: return
    val songEntity = currentData.songEntity

    val thumbnail = mediaItem.metadata.artworkUri
    val title = songEntity?.title ?: mediaItem.metadata.title ?: "Unknown Title"
    val artist = songEntity?.artistName?.joinToString(", ")?.takeIf { it.isNotBlank() }
        ?: mediaItem.metadata.artist ?: "Unknown Artist"

    val isPlaying = controllerState.isPlaying
    val duration = timeline.total.coerceAtLeast(0L)
    val currentPosition = timeline.current.coerceIn(0L, duration)
    val progress = if (duration > 0L) {
        (currentPosition.toFloat() / duration).coerceIn(0f, 1f)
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
                    androidx.compose.ui.unit.IntOffset(
                        0,
                        offsetY.value.roundToInt()
                    )
                }
                .shadow(
                    12.dp,
                    MiniPlayerShape,
                    ambientColor = Color.Black.copy(alpha = .60f),
                    spotColor = Color.Black.copy(alpha = .60f)
                )
                .clip(MiniPlayerShape)
                .hazeEffect(state = hazeState)
                .background(GlassSurface)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(.40f),
                            MiniPlayerPurple.copy(.20f),
                            Color.Transparent
                        )
                    ),
                    MiniPlayerShape
                )
                .pointerInput(isClosing) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change: PointerInputChange, dragAmount: Float ->
                            if (!isClosing && offsetY.value + dragAmount > 0f) {
                                change.consume()
                                coroutineScope.launch {
                                    offsetY.snapTo(
                                        (offsetY.value + dragAmount * 1.15f)
                                            .coerceAtMost(size.height * 1.5f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                offsetY.animateTo(0f, tween(220))
                            }
                        },
                        onDragEnd = {
                            coroutineScope.launch {
                                if (offsetY.value > 70f) {
                                    isClosing = true
                                    onClose()
                                } else {
                                    offsetY.animateTo(0f, tween(220))
                                }
                            }
                        }
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClick
                )
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(.07f))
                        .combinedClickable(
                            onClick = onClick,
                            onDoubleClick = onDoubleClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(targetState = mediaItem.mediaId, animationSpec = tween(240), label = "mini-player-artwork") { _ ->
                        AsyncImage(
                            model = ImageRequest.Builder(LocalPlatformContext.current)
                                .data(thumbnail)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Album artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    Modifier
                        .weight(1f)
                        .combinedClickable(
                            onClick = onClick,
                            onDoubleClick = onDoubleClick
                        ),
                    verticalArrangement = Arrangement.Center
                ) {
                    Crossfade(targetState = title, animationSpec = tween(220), label = "mini-player-title") { animatedTitle ->
                    Text(
                        animatedTitle,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1200
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    }

                    Spacer(Modifier.height(2.dp))

                    Crossfade(targetState = artist, animationSpec = tween(220), label = "mini-player-artist") { animatedArtist ->
                    Text(
                        animatedArtist,
                        color = Color.White.copy(.58f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(.07f))
                        .border(1.dp, Color.White.copy(.13f), CircleShape)
                        .combinedClickable(
                            onClick = onClick,
                            onDoubleClick = onDoubleClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painterResource(Res.drawable.ic_headphones),
                        "Audio output",
                        Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatTime(currentPosition),
                    color = Color.White.copy(.55f),
                    fontSize = 10.sp
                )

                Spacer(Modifier.width(8.dp))

                WaveProgress(
                    progress = progress,
                    duration = duration,
                    modifier = Modifier.weight(1f).height(22.dp),
                    equalizerBars = true,
                    onSeek = { progressPercent ->
                        sharedViewModel.onUIEvent(
                            UIEvent.UpdateProgress(progressPercent)
                        )
                    }
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    formatTime(duration),
                    color = Color.White.copy(.55f),
                    fontSize = 10.sp
                )
            }

            Spacer(Modifier.height(5.dp))

            Row(
                Modifier.fillMaxWidth().height(43.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerIcon(Res.drawable.ic_prev, "Previous") {
                    sharedViewModel.onUIEvent(UIEvent.Previous)
                }

                Spacer(Modifier.width(30.dp))

                Box(
                    Modifier
                        .size(43.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(.12f))
                        .border(1.dp, Color.White.copy(.20f), CircleShape)
                        .combinedClickable(
                            onClick = {
                                sharedViewModel.onUIEvent(UIEvent.PlayPause)
                            },
                            onDoubleClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (timeline.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(23.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Image(
                            painterResource(
                                if (isPlaying) Res.drawable.ic_pause
                                else Res.drawable.ic_play
                            ),
                            if (isPlaying) "Pause" else "Play",
                            Modifier.size(25.dp)
                        )
                    }
                }

                Spacer(Modifier.width(30.dp))

                PlayerIcon(Res.drawable.ic_next, "Next") {
                    sharedViewModel.onUIEvent(UIEvent.Next)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpandedMiniPlayer(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    onClick: () -> Unit,
    onCollapse: () -> Unit,
    sharedViewModel: SharedViewModel = koinInject()
) {
    val nowPlayingData by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timeline by sharedViewModel.timeline.collectAsStateWithLifecycle()
    val screenData by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val lyricsOffsetMs by sharedViewModel.getLyricsOffsetMs().collectAsStateWithLifecycle(0)


    val currentData = nowPlayingData
    if (currentData?.isNotEmpty() != true) return

    val mediaItem = currentData.mediaItem ?: return
    val songEntity = currentData.songEntity

    val thumbnail = mediaItem.metadata.artworkUri
    val title = songEntity?.title ?: mediaItem.metadata.title ?: "Unknown Title"
    val artist = songEntity?.artistName?.joinToString(", ")?.takeIf { it.isNotBlank() }
        ?: mediaItem.metadata.artist ?: "Unknown Artist"
    val album = mediaItem.metadata.albumTitle?.takeIf { it.isNotBlank() }

    val duration = timeline.total.coerceAtLeast(0L)
    val position = timeline.current.coerceIn(0L, duration)
    val progress = if (duration > 0L) {
        (position.toFloat() / duration).coerceIn(0f, 1f)
    } else {
        0f
    }

    val isPlaying = controllerState.isPlaying
    val syncedLyrics = screenData.lyricsData?.lyrics?.takeIf {
        it.syncType != null && it.syncType != "UNSYNCED"
    }?.lines.orEmpty()
    val lyricPosition = (position - lyricsOffsetMs).coerceAtLeast(0L)
    val activeLyricIndex = syncedLyrics.indexOfLast {
        (it.startTimeMs.toLongOrNull() ?: Long.MAX_VALUE) <= lyricPosition
    }
    // Rich-synced lyric text embeds per-word timestamps (for example, <00:29.95>Mai).
    // The expanded mini-player is a plain-text preview, so strip only those display markers;
    // keep the original lyric data untouched for the full lyrics renderer and sync engine.
    val activeLyric = syncedLyrics.getOrNull(activeLyricIndex)?.words
        ?.replace(Regex("""<\d{2}:\d{2}(?:\.\d{1,3})?>"""), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .shadow(
                24.dp,
                RoundedCornerShape(32.dp),
                ambientColor = Color.Black.copy(.38f),
                spotColor = MiniPlayerPurple.copy(.16f)
            )
            .clip(RoundedCornerShape(32.dp))
            .hazeEffect(state = hazeState)
            .background(Color.White.copy(alpha = 0.065f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(.22f),
                        MiniPlayerPurple.copy(.22f),
                        Color.White.copy(.06f)
                    )
                ),
                RoundedCornerShape(32.dp)
            )
            .pointerInput(Unit) {
                var downwardDrag = 0f

                detectVerticalDragGestures(
                    onVerticalDrag = { change, amount ->
                        if (amount > 0f) {
                            downwardDrag += amount
                            change.consume()

                            if (downwardDrag > 80f) {
                                downwardDrag = 0f
                                onCollapse()
                            }
                        }
                    },
                    onDragEnd = {
                        downwardDrag = 0f
                    },
                    onDragCancel = {
                        downwardDrag = 0f
                    }
                )
            }
            .padding(horizontal = 22.dp, vertical = 19.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(126.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Crossfade(
                targetState = mediaItem.mediaId,
                animationSpec = tween(260),
                label = "expanded-mini-artwork"
            ) { _ ->
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MiniPlayerPurple.copy(.10f))
                        .border(1.dp, MiniPlayerPurple.copy(.24f), RoundedCornerShape(22.dp))
                        .padding(4.dp)
                        .clip(RoundedCornerShape(19.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .data(thumbnail)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Album artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(19.dp))
                    )
                }
            }

            Spacer(Modifier.width(15.dp))

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(.035f))
                    .border(1.dp, Color.White.copy(.075f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Crossfade(
                    targetState = activeLyric,
                    animationSpec = tween(220),
                    label = "expanded-mini-synced-lyrics"
                ) { lyric ->
                    Text(
                        text = lyric ?: "Lyrics not available",
                        color = if (lyric == null) Color.White.copy(.38f) else Color.White.copy(.92f),
                        fontSize = if (lyric == null) 12.sp else 14.sp,
                        fontWeight = if (lyric == null) FontWeight.Normal else FontWeight.Medium,
                        lineHeight = 20.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(15.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        onClick = onClick,
                        onDoubleClick = onClick
                    )
            ) {
                Crossfade(targetState = title, animationSpec = tween(240), label = "expanded-mini-title") { animatedTitle ->
                    Text(
                        animatedTitle,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))

                Crossfade(targetState = artist, animationSpec = tween(240), label = "expanded-mini-artist") { animatedArtist ->
                    Text(
                        animatedArtist,
                        color = Color.White.copy(.60f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (album != null) {
                    Spacer(Modifier.height(3.dp))

                    Text(
                        album,
                        color = Color.White.copy(.40f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isPlaying) PlayingEqualizer()
        }

        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatTime(position),
                color = Color.White.copy(.55f),
                fontSize = 10.sp
            )

            Spacer(Modifier.width(9.dp))

            WaveProgress(
                progress,
                duration,
                Modifier.weight(1f).height(26.dp)
            ) {
                sharedViewModel.onUIEvent(UIEvent.UpdateProgress(it))
            }

            Spacer(Modifier.width(9.dp))

            Text(
                formatTime(duration),
                color = Color.White.copy(.55f),
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerIcon(Res.drawable.ic_prev, "Previous") {
                sharedViewModel.onUIEvent(UIEvent.Previous)
            }

            Spacer(Modifier.width(30.dp))

            Box(
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(.13f))
                    .border(1.dp, Color.White.copy(.22f), CircleShape)
                    .combinedClickable(
                        onClick = {
                            sharedViewModel.onUIEvent(UIEvent.PlayPause)
                        },
                        onDoubleClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painterResource(
                        if (isPlaying) Res.drawable.ic_pause
                        else Res.drawable.ic_play
                    ),
                    if (isPlaying) "Pause" else "Play",
                    Modifier.size(29.dp)
                )
            }

            Spacer(Modifier.width(30.dp))

            PlayerIcon(Res.drawable.ic_next, "Next") {
                sharedViewModel.onUIEvent(UIEvent.Next)
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniPlayerModeButton(
                symbol = "⤨",
                description = "Shuffle",
                selected = controllerState.isShuffle
            ) {
                sharedViewModel.onUIEvent(UIEvent.Shuffle)
            }

            MiniPlayerModeButton(
                symbol = "↻",
                description = "Repeat",
                selected = false
            ) {
                sharedViewModel.onUIEvent(UIEvent.Repeat)
            }
        }
    }
}

@Composable
private fun MiniPlayerModeButton(
    symbol: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (selected) MiniPlayerPurple.copy(.18f) else Color.White.copy(.055f)
            )
            .border(
                1.dp,
                if (selected) MiniPlayerPurple.copy(.45f) else Color.White.copy(.14f),
                CircleShape
            )
            .combinedClickable(onClick = onClick, onDoubleClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = if (selected) MiniPlayerPurple else Color.White.copy(.78f),
            fontSize = 19.sp
        )
    }
}

@Composable
private fun PlayingEqualizer() {
    val transition = rememberInfiniteTransition(label = "miniPlayerEqualizer")

    val h1 by transition.animateFloat(
        5f,
        17f,
        infiniteRepeatable(
            tween(420, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "eq1"
    )

    val h2 by transition.animateFloat(
        8f,
        22f,
        infiniteRepeatable(
            tween(560, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "eq2"
    )

    val h3 by transition.animateFloat(
        4f,
        14f,
        infiniteRepeatable(
            tween(360, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "eq3"
    )

    Row(
        Modifier.padding(start = 10.dp).height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(h1, h2, h3).forEach { height ->
            Box(
                Modifier
                    .width(3.dp)
                    .height(height.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MiniPlayerPurple)
            )
        }
    }
}

@Composable
private fun WaveProgress(
    progress: Float,
    duration: Long,
    modifier: Modifier = Modifier,
    equalizerBars: Boolean = false,
    onSeek: (Float) -> Unit
) {
    var preview by remember { mutableFloatStateOf(progress) }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(progress) {
        if (!dragging) {
            preview = progress
        }
    }

    Canvas(
        modifier = modifier.pointerInput(duration) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()

                val pointerId = down.id
                var lastX = down.position.x
                var totalDx = 0f
                var hasDragged = false

                dragging = false

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull {
                        it.id == pointerId
                    } ?: break

                    if (!change.pressed) {
                        if (duration > 0L && size.width > 0) {
                            if (!hasDragged) {
                                preview = (
                                    change.position.x / size.width
                                ).coerceIn(0f, 1f)
                            }

                            // PlayerEvent.UpdateProgress expects a percentage (0..100),
                            // not a millisecond position. Sending milliseconds here can seek
                            // far beyond the current track and trigger an unintended track change.
                            onSeek(preview * 100f)
                        }

                        change.consume()
                        break
                    }

                    totalDx += change.position.x - lastX
                    lastX = change.position.x

                    if (!hasDragged && kotlin.math.abs(totalDx) > 6.dp.toPx()) {
                        hasDragged = true
                        dragging = true
                    }

                    if (hasDragged && size.width > 0) {
                        preview = (
                            change.position.x / size.width
                        ).coerceIn(0f, 1f)
                    }

                    change.consume()
                }

                dragging = false
            }
        }
    ) {
        if (equalizerBars) {
            val barCount = (size.width / 4.dp.toPx()).toInt().coerceAtLeast(1)
            val barWidth = (size.width / (barCount * 1.65f)).coerceAtLeast(1.dp.toPx())
            val gap = (size.width - barCount * barWidth) / (barCount - 1).coerceAtLeast(1)
            val centerY = size.height / 2f
            val activeCount = (barCount * preview).roundToInt().coerceIn(0, barCount)

            for (index in 0 until barCount) {
                // A repeatable frequency-like profile gives the timeline an equalizer
                // silhouette without pretending to be live audio analysis.
                val envelope = (
                    0.22f +
                        0.58f * kotlin.math.abs(sin(index * 0.47f)) +
                        0.20f * kotlin.math.abs(sin(index * 0.19f + 1.2f))
                    ).coerceIn(0.18f, 1f)
                val barHeight = (size.height * 0.86f * envelope).coerceAtLeast(2.dp.toPx())
                val x = index * (barWidth + gap)
                val top = centerY - barHeight / 2f
                val bottom = centerY + barHeight / 2f
                val isActive = index < activeCount
                drawRoundRect(
                    color = if (isActive) MiniPlayerPurple else Color.White.copy(alpha = 0.20f),
                    topLeft = androidx.compose.ui.geometry.Offset(x, top),
                    size = androidx.compose.ui.geometry.Size(barWidth, bottom - top),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                )
            }

            // A small luminous marker makes the exact seek position easy to identify.
            drawCircle(
                color = Color.White,
                radius = 2.5.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(
                    (size.width * preview).coerceIn(0f, size.width),
                    centerY
                )
            )
        } else {
            val centerY = size.height / 2f
            val amplitude = size.height * .22f
            val wave = Path()
            val activeWave = Path()
            val steps = size.width.toInt().coerceAtLeast(2)

            for (i in 0..steps) {
                val x = size.width * i / steps
                val y = sin(
                    (
                        (x / size.width.coerceAtLeast(1f)) *
                            5.2f * PI.toFloat()
                        ).toDouble()
                ).toFloat() * amplitude + centerY

                if (i == 0) {
                    wave.moveTo(x, y)
                    activeWave.moveTo(x, y)
                } else {
                    wave.lineTo(x, y)
                    if (x <= size.width * preview) activeWave.lineTo(x, y)
                }
            }

            drawPath(
                wave,
                Color.White.copy(alpha = .22f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            drawPath(
                activeWave,
                MiniPlayerPurple,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                Color.White,
                radius = 3.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(
                    size.width * preview,
                    centerY + sin((preview * 5.2f * PI.toFloat()).toDouble()).toFloat() * amplitude
                )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerIcon(
    resource: org.jetbrains.compose.resources.DrawableResource,
    description: String,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(resource),
            description,
            Modifier.size(24.dp)
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = ms.coerceAtLeast(0L) / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}