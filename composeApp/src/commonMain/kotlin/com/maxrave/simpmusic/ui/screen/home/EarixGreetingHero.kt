package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.theme.typo
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.greeting_find_feeling
import simpmusic.composeapp.generated.resources.greeting_find_feeling_support
import simpmusic.composeapp.generated.resources.greeting_keep_discovering
import simpmusic.composeapp.generated.resources.greeting_keep_discovering_support
import simpmusic.composeapp.generated.resources.greeting_let_sound_take_over
import simpmusic.composeapp.generated.resources.greeting_let_sound_take_over_support
import simpmusic.composeapp.generated.resources.greeting_music_never_ends
import simpmusic.composeapp.generated.resources.greeting_music_never_ends_support
import simpmusic.composeapp.generated.resources.greeting_stay_in_rhythm
import simpmusic.composeapp.generated.resources.greeting_stay_in_rhythm_support
import simpmusic.composeapp.generated.resources.greeting_your_sound
import simpmusic.composeapp.generated.resources.greeting_your_sound_support
import simpmusic.composeapp.generated.resources.greeting_your_universe
import simpmusic.composeapp.generated.resources.greeting_your_universe_support
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Earix greeting hero.
 *
 * Replaces the old time-of-day greeting ("Good Morning" …) with seven fixed brand lines that
 * rotate on their own. It is one card, not seven layouts: the glass material, type ramp and
 * padding stay identical for every greeting, and only the ambient effect behind the text — plus a
 * small accent shift — changes, so the card reads as a single recognisable feature.
 *
 * The backdrop is genuine: the aura box is recorded as a haze source and the card samples that
 * source through [hazeEffect], which is the same blur pipeline the top app bars in this app use.
 * They are siblings, never nested, so the source never records the glass it feeds.
 */
private enum class GreetingVisual {
    /** Find your next feeling. — soft purple glow. */
    Glow,

    /** The music never ends — gentle flowing sound-wave. */
    SoundWave,

    /** Your universe. — subtle cosmic particles. */
    Universe,

    /** Your sound. — minimal audio-inspired bars. */
    Sound,

    /** Let the sound take over — smooth flowing light. */
    FlowingLight,

    /** Stay in rhythm — gentle rhythmic pulse. */
    Rhythm,

    /** Keep discovering. — subtle discovery sparkle. */
    Discovery,
}

private data class EarixGreeting(
    val visual: GreetingVisual,
    val accent: Color,
    val title: StringResource,
    val support: StringResource,
)

// The exact seven lines, in order. Text lives in resources so the non-English files keep
// falling back to these rather than to a hardcoded string in the layout.
private val EarixGreetings =
    listOf(
        EarixGreeting(
            visual = GreetingVisual.Glow,
            accent = Color(0xFFB07CFF),
            title = Res.string.greeting_find_feeling,
            support = Res.string.greeting_find_feeling_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.SoundWave,
            accent = Color(0xFF8B5CF6),
            title = Res.string.greeting_music_never_ends,
            support = Res.string.greeting_music_never_ends_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.Universe,
            accent = Color(0xFF6D5BFF),
            title = Res.string.greeting_your_universe,
            support = Res.string.greeting_your_universe_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.Sound,
            accent = Color(0xFF9D6BFF),
            title = Res.string.greeting_your_sound,
            support = Res.string.greeting_your_sound_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.FlowingLight,
            accent = Color(0xFFC084FC),
            title = Res.string.greeting_let_sound_take_over,
            support = Res.string.greeting_let_sound_take_over_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.Rhythm,
            accent = Color(0xFF7C3AED),
            title = Res.string.greeting_stay_in_rhythm,
            support = Res.string.greeting_stay_in_rhythm_support,
        ),
        EarixGreeting(
            visual = GreetingVisual.Discovery,
            accent = Color(0xFFA78BFA),
            title = Res.string.greeting_keep_discovering,
            support = Res.string.greeting_keep_discovering_support,
        ),
    )

private val HeroShape = RoundedCornerShape(26.dp)
private val HeroHeight = 168.dp
private const val GreetingRotationMillis = 7_000L
private const val ReducedMotionRotationMillis = 10_000L

@Composable
fun EarixGreetingHero(modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotionEnabled()
    var index by rememberSaveable { mutableIntStateOf(0) }
    val greeting = EarixGreetings[index]

    // Rotation only runs while the screen is started, and stops as soon as the card leaves
    // composition — a scrolled-away hero must not keep a timer (or a shader) alive.
    val scope = rememberCoroutineScope()
    LifecycleStartEffect(Unit) {
        val job =
            scope.launch {
                while (true) {
                    delay(if (reducedMotion) ReducedMotionRotationMillis else GreetingRotationMillis)
                    index = (index + 1) % EarixGreetings.size
                }
            }
        onStopOrDispose { job.cancel() }
    }

    val hazeState = rememberHazeState(blurEnabled = true)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(HeroHeight),
    ) {
        // Backdrop SOURCE. Painted as a deep-violet nebula so the glass has real colour and
        // texture to refract even where the wallpaper behind the list is flat.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(HeroShape)
                    .hazeSource(hazeState),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawHeroAura(greeting.accent)
            }
        }

        // The glass itself: a SIBLING of the source, never a child of it.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(HeroShape)
                    .hazeEffect(hazeState) {
                        blurEnabled = true
                        blurRadius = 28.dp
                        backgroundColor = Color(0xFF120722)
                        tints = listOf(HazeTint(Color(0xFF1B0B33).copy(alpha = 0.55f)))
                    }
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xB3160A2A),
                                Color(0x991E0B38),
                                Color(0xC20C0518),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush =
                            Brush.linearGradient(
                                listOf(
                                    Color(0x8CA855F7),
                                    Color(0x33FFFFFF),
                                    Color(0x4D7C3AED),
                                ),
                            ),
                        shape = HeroShape,
                    ),
        ) {
            // Soft top reflection: a single pale wash fading out, the way light sits on glass.
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x1FFFFFFF),
                                0.45f to Color(0x08FFFFFF),
                                1f to Color.Transparent,
                            ),
                        ),
            )

            // Per-greeting ambient visual, drawn under the text and kept low-contrast.
            val progress =
                if (reducedMotion) {
                    0.35f
                } else {
                    val ambient = rememberInfiniteTransition(label = "earix-greeting-ambient")
                    val animated by
                        ambient.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec =
                                infiniteRepeatable(
                                    animation = tween(durationMillis = 14_000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart,
                                ),
                            label = "earix-greeting-progress",
                        )
                    animated
                }
            Canvas(Modifier.matchParentSize()) {
                drawGreetingVisual(greeting.visual, progress, greeting.accent)
            }

            AnimatedContent(
                targetState = index,
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                transitionSpec = {
                    if (reducedMotion) {
                        // Reduced motion: swap by fading only. No travel, no overshoot.
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    } else {
                        (
                            fadeIn(tween(620)) +
                                slideInVertically(tween(620)) { height -> height / 14 }
                        ) togetherWith (
                            fadeOut(tween(320)) +
                                slideOutVertically(tween(320)) { height -> -height / 18 }
                        )
                    }
                },
                contentAlignment = Alignment.CenterStart,
                label = "earix-greeting",
            ) { target ->
                val item = EarixGreetings[target]
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = stringResource(item.title),
                        style =
                            typo().titleLarge.copy(
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                letterSpacing = (-0.1).sp,
                            ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(item.support),
                        style = typo().bodyMedium.copy(fontSize = 12.5f.sp, lineHeight = 18.sp),
                        color = Color(0xFFD3C6E8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The nebula the glass refracts: deep violet base, one accent bloom, a darker corner. */
private fun DrawScope.drawHeroAura(accent: Color) {
    drawRect(Color(0xFF140A27))
    drawRect(
        Brush.radialGradient(
            colors =
                listOf(
                    accent.copy(alpha = 0.55f),
                    Color(0xFF35125F).copy(alpha = 0.35f),
                    Color.Transparent,
                ),
            center = Offset(size.width * 0.18f, size.height * 0.08f),
            radius = size.maxDimension * 0.9f,
        ),
    )
    drawRect(
        Brush.linearGradient(
            colors = listOf(Color.Transparent, Color(0xFF08040F).copy(alpha = 0.75f)),
            start = Offset(size.width * 0.2f, 0f),
            end = Offset(size.width, size.height),
        ),
    )
}

/**
 * The one place the seven greetings differ. Everything here is stroke-thin and under 0.3 alpha:
 * the effect should be noticed only after the headline.
 *
 * [progress] runs 0→1 over 14s; reduced motion passes a fixed 0.35 so the frame is static but
 * still shows the visual rather than an empty card.
 */
private fun DrawScope.drawGreetingVisual(
    visual: GreetingVisual,
    progress: Float,
    accent: Color,
) {
    val t = progress * 2f * PI.toFloat()
    when (visual) {
        GreetingVisual.Glow -> {
            val pulse = 0.5f + 0.5f * sin(t)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.26f + 0.10f * pulse), Color.Transparent),
                        center = Offset(size.width * 0.24f, size.height * 0.32f),
                        radius = size.height * (0.75f + 0.12f * pulse),
                    ),
                radius = size.maxDimension,
                center = Offset(size.width * 0.24f, size.height * 0.32f),
            )
        }

        GreetingVisual.SoundWave -> {
            repeat(3) { line ->
                val path = Path()
                val amplitude = size.height * (0.09f - line * 0.018f)
                val phase = t + line * 1.1f
                var x = 0f
                while (x <= size.width) {
                    val y = size.height * 0.55f + sin(x / size.width * 6.5f + phase) * amplitude
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += 6f
                }
                drawPath(
                    path = path,
                    color = accent.copy(alpha = 0.16f - line * 0.04f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        GreetingVisual.Universe -> {
            repeat(26) { star ->
                val seed = star * 0.618f
                val x = (seed * 7.31f % 1f) * size.width
                val drift = (seed * 11.7f % 1f) * size.height
                val y = (drift + t * 6f) % size.height
                val twinkle = 0.5f + 0.5f * sin(t * 2f + star)
                drawCircle(
                    color = accent.copy(alpha = 0.10f + 0.35f * twinkle),
                    radius = (0.6f + (star % 3) * 0.45f).dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }

        GreetingVisual.Sound -> {
            val bars = 6
            val barWidth = 3.dp.toPx()
            val gap = 5.dp.toPx()
            val total = bars * barWidth + (bars - 1) * gap
            val startX = size.width - total - 22.dp.toPx()
            val bottom = size.height - 20.dp.toPx()
            repeat(bars) { bar ->
                val level = 0.5f + 0.5f * sin(t + bar * 0.9f)
                val height = size.height * (0.06f + 0.20f * level)
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f),
                    topLeft = Offset(startX + bar * (barWidth + gap), bottom - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }

        GreetingVisual.FlowingLight -> {
            val travel = (progress % 1f) * size.width * 2.2f - size.width * 0.6f
            drawRect(
                brush =
                    Brush.linearGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                        start = Offset(travel - size.width * 0.28f, 0f),
                        end = Offset(travel + size.width * 0.28f, size.height),
                    ),
            )
        }

        GreetingVisual.Rhythm -> {
            val center = Offset(size.width * 0.84f, size.height * 0.3f)
            repeat(3) { ring ->
                val phase = (progress + ring / 3f) % 1f
                drawCircle(
                    color = accent.copy(alpha = 0.20f * (1f - phase)),
                    radius = size.height * 0.14f + phase * size.height * 0.5f,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }

        GreetingVisual.Discovery -> {
            val spots =
                listOf(
                    0.72f to 0.26f,
                    0.86f to 0.52f,
                    0.63f to 0.68f,
                    0.93f to 0.20f,
                )
            spots.forEachIndexed { i, (fx, fy) ->
                val phase = (progress + i * 0.25f) % 1f
                val alpha = (1f - (2f * phase - 1f).let { kotlin.math.abs(it) }) * 0.55f
                val radius = (2.5f + 2.5f * alpha).dp.toPx()
                val center = Offset(size.width * fx, size.height * fy)
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(center.x, center.y - radius),
                    end = Offset(center.x, center.y + radius),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
