package com.maxrave.simpmusic.ui.screen.player.content.expressive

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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Seekable vertical-bar waveform for the M3 Expressive Now Playing style.
 *
 * Behavior (same pattern as Metrolist / ArchiveTune / PixelPlayer):
 * - A compact waveform uses varied vertical bar heights, with played bars in the accent color
 *   and the remaining bars in a translucent track color.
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
            val barWidth = 2.4.dp.toPx()
            val barGap = 2.0.dp.toPx()
            val stride = barWidth + barGap
            val count = (size.width / stride).toInt().coerceAtLeast(1)
            val centerY = size.height / 2f
            val maxBarHeight = size.height * 0.88f
            for (index in 0 until count) {
                val x = index * stride + barWidth / 2f
                val wave = (
                    kotlin.math.abs(kotlin.math.sin(index * 0.43)) * 0.52 +
                    kotlin.math.abs(kotlin.math.sin(index * 0.17 + 1.2)) * 0.32 +
                    kotlin.math.abs(kotlin.math.sin(index * 0.071 + 2.4)) * 0.16
                ).toFloat()
                val barHeight = (0.16f + wave * 0.84f) * maxBarHeight
                val barProgress = x / size.width
                val barColor = if (barProgress <= displayedFraction) activeColor else trackColor
                drawLine(
                    color = barColor,
                    start = androidx.compose.ui.geometry.Offset(x, centerY - barHeight / 2f),
                    end = androidx.compose.ui.geometry.Offset(x, centerY + barHeight / 2f),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round,
                )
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
                        IntOffset(
                            x = ((widthPx - thumbWidthPx) * displayedFraction).roundToInt(),
                            y = 0,
                        )
                    }.size(width = thumbWidthDp, height = thumbHeightDp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(thumbColor),
        )
    }
}
