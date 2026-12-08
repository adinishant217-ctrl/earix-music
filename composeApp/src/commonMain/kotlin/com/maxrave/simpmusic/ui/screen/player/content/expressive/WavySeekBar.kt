package com.maxrave.simpmusic.ui.screen.player.content.expressive

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Seekable vertical-bar waveform for the M3 Expressive Now Playing style.
 *
 * Behavior (same pattern as Metrolist / ArchiveTune / PixelPlayer):
 * - A continuous, gently animated waveform uses a smooth flowing curve, with played progress
 *   in the accent color and the remaining curve in a translucent track color.
 * - A transparent pointer layer maps taps and horizontal drags to a 0..100 percent scale
 *   (the scale [onSliderChange] / UIEvent.UpdateProgress are built around). While the user
 *   is interacting the displayed fraction comes from the drag, not from the player, so the
 *   bar never fights the position updates that keep streaming in mid-scrub.
 * - The thumb morphs from a Ø14dp circle into a 6×22dp rounded bar while dragging.
 *
 * @param progressFraction current playback progress in 0..1 (shell's sliderValue / 100f).
 * @param onSliderChange scrub callback on the 0..100 scale, called during drag and on tap.
 * @param onSliderChangeFinished called once when the interaction ends (commits the seek).
 */
@Composable
fun WavySeekBar(
    progressFraction: Float,
    isPlaying: Boolean,
    activeColor: Color,
    trackColor: Color,
    thumbColor: Color,
    onSliderChange: (Float) -> Unit,
    onSliderChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isInteracting by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableIntStateOf(0) }

    val displayedFraction = (if (isInteracting) dragFraction else progressFraction).coerceIn(0f, 1f)
    val density = LocalDensity.current
    val canvasTopPx = with(density) { 6.dp.toPx() }
    val canvasHeightPx = with(density) { 28.dp.toPx() }

    val waveTransition = rememberInfiniteTransition(label = "seekWaveFlow")
    val animatedWavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
        ),
        label = "seekWavePhase",
    )
    val wavePhase = if (isPlaying && !isInteracting) animatedWavePhase else 0f

    // 0f = idle circle, 1f = dragging tall bar.
    val thumbMorph by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(250),
        label = "waveformSeekBarThumbMorph",
    )

    fun fractionAt(x: Float): Float = if (widthPx <= 0) 0f else (x / widthPx).coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            modifier
                .fillMaxWidth()
                // ~40dp hit area — comfortably taller than the wave itself.
                .height(40.dp)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val fraction = fractionAt(offset.x)
                        dragFraction = fraction
                        onSliderChange(fraction * 100f)
                        onSliderChangeFinished()
                    }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isInteracting = true
                            val fraction = fractionAt(offset.x)
                            dragFraction = fraction
                            onSliderChange(fraction * 100f)
                        },
                        onDragEnd = {
                            isInteracting = false
                            onSliderChangeFinished()
                        },
                        onDragCancel = {
                            isInteracting = false
                            onSliderChangeFinished()
                        },
                        onHorizontalDrag = { change, _ ->
                            // Consume so the artwork pager / vertical sheet underneath never
                            // steal a scrub in progress.
                            change.consume()
                            val fraction = fractionAt(change.position.x)
                            dragFraction = fraction
                            onSliderChange(fraction * 100f)
                        },
                    )
                },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.Center),
        ) {
            val centerY = size.height / 2f
            val amplitude = size.height * 0.40f
            val twoPi = (2.0 * kotlin.math.PI).toFloat()
            val path = Path()
            val sampleStep = 2f
            var x = 0f
            while (x <= size.width) {
                val t = (x / size.width).coerceIn(0f, 1f)
                val envelope = 0.30f + 0.70f * (
                    0.5f + 0.5f * kotlin.math.sin((t * twoPi * 2.15f) + wavePhase * 0.35f)
                )
                val carrier = kotlin.math.sin((t * twoPi * 8.0f) + wavePhase)
                val harmonic = 0.20f * kotlin.math.sin((t * twoPi * 15.0f) + wavePhase * 1.35f)
                val y = centerY + (carrier + harmonic) * envelope * amplitude
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += sampleStep
            }
            if (x - sampleStep < size.width) {
                val t = 1f
                val envelope = 0.30f + 0.70f * (
                    0.5f + 0.5f * kotlin.math.sin((t * twoPi * 2.15f) + wavePhase * 0.35f)
                )
                val carrier = kotlin.math.sin((t * twoPi * 8.0f) + wavePhase)
                val harmonic = 0.20f * kotlin.math.sin((t * twoPi * 15.0f) + wavePhase * 1.35f)
                path.lineTo(size.width, centerY + (carrier + harmonic) * envelope * amplitude)
            }

            val waveStroke = Stroke(
                width = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            drawPath(path = path, color = trackColor, style = waveStroke)
            clipRect(right = size.width * displayedFraction) {
                drawPath(path = path, color = activeColor, style = waveStroke)
            }
        }
        // Thumb: Ø14dp circle morphing to a 6×22dp rounded bar while dragging.
        val thumbWidthDp = (14f + (6f - 14f) * thumbMorph).dp
        val thumbHeightDp = (14f + (22f - 14f) * thumbMorph).dp
        Box(
            modifier =
                Modifier
                    .offset {
                        val thumbWidthPx = thumbWidthDp.toPx()
                        val thumbHeightPx = thumbHeightDp.toPx()
                        val t = displayedFraction
                        val centerY = canvasHeightPx / 2f
                        val amplitude = canvasHeightPx * 0.40f
                        val twoPi = (2.0 * kotlin.math.PI).toFloat()
                        val envelope = 0.30f + 0.70f * (
                            0.5f + 0.5f * kotlin.math.sin((t * twoPi * 2.15f) + wavePhase * 0.35f)
                        )
                        val carrier = kotlin.math.sin((t * twoPi * 8.0f) + wavePhase)
                        val harmonic = 0.20f * kotlin.math.sin((t * twoPi * 15.0f) + wavePhase * 1.35f)
                        val waveY = centerY + (carrier + harmonic) * envelope * amplitude
                        IntOffset(
                            x = ((widthPx - thumbWidthPx) * displayedFraction).roundToInt(),
                            y = (canvasTopPx + waveY - thumbHeightPx / 2f).roundToInt(),
                        )
                    }.size(width = thumbWidthDp, height = thumbHeightDp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(thumbColor),
        )
    }
}
