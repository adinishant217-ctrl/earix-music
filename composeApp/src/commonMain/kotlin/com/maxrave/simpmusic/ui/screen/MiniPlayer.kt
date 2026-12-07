package com.maxrave.simpmusic.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.rememberGraphicsLayer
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
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.utils.connectArtists
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.ui.component.PlayPauseButton
import com.maxrave.simpmusic.ui.component.liquidGlass
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MiniPlayer(
    modifier: Modifier,
    backdrop: PlatformBackdrop,
    sharedViewModel: SharedViewModel = koinInject(),
    onClose: () -> Unit,
    onClick: () -> Unit,
) {
    val isLiquidGlassEnabled by sharedViewModel.getEnableLiquidGlass().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timelineState by sharedViewModel.timeline.collectAsStateWithLifecycle()

    val layer = rememberGraphicsLayer()
    val textColor = Color.White // Force white for the premium dark glass look

    val (songEntity, setSongEntity) = remember { mutableStateOf<SongEntity?>(null) }
    val (isPlaying, setIsPlaying) = remember { mutableStateOf(false) }
    val (progress, setProgress) = remember { mutableFloatStateOf(0f) }
    var loading by rememberSaveable { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "progress"
    )

    val offsetX = remember { androidx.compose.animation.core.Animatable(0f) }
    val offsetY = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(key1 = true) {
        launch {
            sharedViewModel.nowPlayingState.collect { item ->
                if (item != null) {
                    setSongEntity(item.songEntity)
                }
            }
        }
        launch {
            sharedViewModel.controllerState.collectLatest { state ->
                setIsPlaying(state.isPlaying)
            }
        }
        launch {
            sharedViewModel.timeline.collect { timeline ->
                loading = timeline.loading
                val prog = if (timeline.total > 0L && timeline.current >= 0L) {
                    timeline.current.toFloat() / timeline.total
                } else 0f
                setProgress(prog)
            }
        }
    }

    val miniPlayerShape = RoundedCornerShape(24.dp)

    Card(
        shape = miniPlayerShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isLiquidGlassEnabled == DataStoreManager.TRUE) Color.Transparent else Color(0xFF141118).copy(alpha = 0.85f)
        ),
        modifier = modifier
            .then(
                if (isLiquidGlassEnabled == DataStoreManager.TRUE) {
                    Modifier.liquidGlass(backdrop, layer, 0.5f, miniPlayerShape)
                } else Modifier
            )
            .clip(miniPlayerShape)
            // The premium specular silver rim
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.3f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    )
                ),
                shape = miniPlayerShape
            )
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .clickable(onClick = onClick)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change: PointerInputChange, dragAmount: Float ->
                        if (offsetY.value + dragAmount > 0) {
                            coroutineScope.launch {
                                change.consume()
                                offsetY.animateTo(offsetY.value + 2 * dragAmount)
                            }
                        }
                    },
                    onDragCancel = { coroutineScope.launch { offsetY.animateTo(0f) } },
                    onDragEnd = {
                        coroutineScope.launch {
                            if (offsetY.value > 70) onClose()
                            offsetY.animateTo(0f)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change: PointerInputChange, dragAmount: Float ->
                        coroutineScope.launch {
                            change.consume()
                            offsetX.animateTo(offsetX.value + dragAmount * 2)
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            if (offsetX.value > 200) sharedViewModel.onUIEvent(UIEvent.Previous)
                            else if (offsetX.value < -120) sharedViewModel.onUIEvent(UIEvent.Next)
                            offsetX.animateTo(0f)
                        }
                    },
                    onDragEnd = {
                        coroutineScope.launch {
                            if (offsetX.value > 200) sharedViewModel.onUIEvent(UIEvent.Previous)
                            else if (offsetX.value < -120) sharedViewModel.onUIEvent(UIEvent.Next)
                            offsetX.animateTo(0f)
                        }
                    },
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        ) {
            // --- ROW 1: Art, Title/Artist, Top Right Icon ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = songEntity?.thumbnails,
                    transitionSpec = {
                        (fadeIn(tween(250)) + scaleIn(initialScale = 0.96f, animationSpec = tween(250))) togetherWith
                                (fadeOut(tween(250)) + scaleOut(targetScale = 0.96f, animationSpec = tween(250)))
                    },
                    label = "albumArt"
                ) { thumbnail ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .data(thumbnail)
                            .crossfade(550)
                            .build(),
                        placeholder = rememberHolderPainter(),
                        error = rememberHolderPainter(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))

                AnimatedContent(
                    targetState = songEntity,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(250)) + slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(250))) togetherWith
                                (fadeOut(tween(250)) + slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = tween(250)))
                    },
                    label = "songInfo"
                ) { target ->
                    if (target != null) {
                        Column {
                            Text(
                                text = target.title.toString(),
                                style = typo().labelSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately).focusable()
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = target.artistName?.connectArtists() ?: "",
                                style = typo().bodySmall.copy(fontSize = 12.sp),
                                color = textColor.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Small purple action icon
                IconButton(onClick = { /* Handle audio output */ }) {
                    Icon(
                        imageVector = SimpIcons.VolumeUp,
                        contentDescription = "Audio Output",
                        tint = Color(0xFFA855F7),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- ROW 2: Progress (Elapsed left, Bar center, Total right) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDuration((timelineState.total * progress).roundToLong()),
                    style = typo().bodySmall.copy(fontSize = 10.sp),
                    color = textColor.copy(alpha = 0.6f)
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFA855F7),
                    trackColor = Color.White.copy(alpha = 0.15f),
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {}
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                Text(
                    text = formatDuration(timelineState.total),
                    style = typo().bodySmall.copy(fontSize = 10.sp),
                    color = textColor.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- ROW 3: Controls (Prev, Play/Pause, Next, Headphone) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // FIXED: Replaced KeyboardArrowDown with proper SkipPrevious icon
                IconButton(onClick = { sharedViewModel.onUIEvent(UIEvent.SkipToPrevious) }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = textColor, modifier = Modifier.size(26.dp))
                }
                
                if (loading) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = textColor, strokeWidth = 2.dp)
                    }
                } else {
                    PlayPauseButton(
                        isPlaying = isPlaying, 
                        modifier = Modifier.size(42.dp), 
                        tint = Color.White
                    ) {
                        sharedViewModel.onUIEvent(UIEvent.PlayPause)
                    }
                }

                // FIXED: Replaced KeyboardArrowDown with proper SkipNext icon
                IconButton(onClick = { sharedViewModel.onUIEvent(UIEvent.Next) }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = textColor, modifier = Modifier.size(26.dp))
                }

                // ADDED: The required Headphone control on the right
                IconButton(onClick = { /* Handle headphone routing */ }) {
                    Icon(Icons.Default.Headphones, contentDescription = "Headphones", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}