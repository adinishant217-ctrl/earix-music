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
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.earix_background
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
 * ## Why the glass is visible now
 *
 * A lens only shows up when the pixels underneath have **structure and contrast**. The first cut of
 * this card fed the glass a smooth violet radial gradient with hairline strokes at 10–35% alpha,
 * then covered the result with a 55–76% opaque tint. Blurring, bending and spectrally splitting a
 * smooth gradient returns almost the same gradient — so the card rendered as a flat dark surface,
 * which is exactly what it looked like before the glass existed.
 *
 * The recorded layer therefore holds two things the lens can actually act on:
 *  - the **real cosmic background** the app paints behind this card (`earix_background` at the same
 *    alpha and the same dark overlay `App.kt` uses), so the glass samples what is truly behind it
 *    instead of artwork invented for the card;
 *  - a **bold, animated scene** — three large saturated blobs, a bright sweeping band and a
 *    high-contrast starfield. Chromatic dispersion only exists at sharp colour edges, and
 *    refraction is only visible when the thing being bent is moving or has an edge. Both are
 *    driven by [progress], so the rim of the glass is visibly re-bending every frame.
 *
 * Source and glass are siblings, never nested: a glass surface that is a descendant of its own
 * source records its previous frame and smears.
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

private val HeroShape = RoundedCornerShape(22.dp)
private const val HeroCornerRadiusDp = 22
private val HeroHeight = 132.dp

// The lens rim: how far in from the edge the glass bends (height) and how far it displaces the
// backdrop (amount). The stars in the source scene are what makes the bend readable.
private val HeroLensHeight = 20.dp
private val HeroLensAmount = 18.dp

// Frost, kept light so the stars stay points rather than blobs.
private val HeroBlur = 8.dp

// The whole surface tint: 6% white. Under 10% by design, so the backdrop — stars included — shows
// through instead of being painted over by a purple wash.
private val HeroTint = Color(0x0FFFFFFF)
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

    // The recorded layer the glass samples. `rememberBackdrop` paints a base colour and then the
    // source box's content into it, so the shader sees real pixels rather than an empty layer.
    val backdrop = rememberBackdrop(Color(0xFF07030F))

    // Ambient motion is generated at the SOURCE, so what the lens bends and disperses is a moving
    // image — that is what makes the refraction read as glass rather than a static tint.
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

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(HeroHeight),
    ) {
        // Backdrop SOURCE: the real cosmic background the app paints behind this card, plus the
        // bold animated scene. Drawn first, as a sibling of the glass — never as its child, or the
        // layer would record the glass it feeds.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(HeroShape)
                    .layerBackdrop(backdrop),
        ) {
            // Same painter, same alpha and same overlay as App.kt's app-wide background, so the
            // glass samples the pixels the user actually sees behind the card.
            Image(
                painter = painterResource(Res.drawable.earix_background),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.6f,
            )
            Canvas(Modifier.matchParentSize()) {
                drawRect(Color(0x8C0D0618))
            }
            Canvas(Modifier.matchParentSize()) {
                drawCosmicScene(greeting.accent, progress)
            }
            Canvas(Modifier.matchParentSize()) {
                drawGreetingVisual(greeting.visual, progress, greeting.accent)
            }
        }

        // The glass: samples the recorded backdrop directly, frosts it lightly, then bends it with
        // a lens at the rim. No highlight/shadow from the library — the rim is drawn as a gradient
        // stroke below instead of a solid white border.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { HeroShape },
                        effects = {
                            blur(HeroBlur.toPx())
                            lens(
                                refractionHeight = HeroLensHeight.toPx(),
                                refractionAmount = HeroLensAmount.toPx(),
                                // Adds the radial pull term, so the rim magnifies as well as bends.
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        },
                        highlight = null,
                        shadow = null,
                        onDrawSurface = {
                            drawRect(HeroTint)
                        },
                    ),
        ) {
            AnimatedContent(
                targetState = index,
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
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
                                fontSize = 22.sp,
                                lineHeight = 27.sp,
                                letterSpacing = (-0.1).sp,
                            ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(item.support),
                        style = typo().bodyMedium.copy(fontSize = 11.5f.sp, lineHeight = 15.sp),
                        color = Color(0xFFD3C6E8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Specular rim: a 1 dp stroke that is bright at the top-left and gone by the
            // bottom-right, so the edge reads as a light reflection rather than a drawn border.
            Canvas(Modifier.matchParentSize()) {
                val inset = 0.5.dp.toPx()
                drawRoundRect(
                    brush =
                        Brush.linearGradient(
                            colorStops =
                                arrayOf(
                                    0f to Color.White.copy(alpha = 0.85f),
                                    0.35f to Color.White.copy(alpha = 0.18f),
                                    1f to Color.Transparent,
                                ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(HeroCornerRadiusDp.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

/**
 * What the lens actually bends: three large saturated blooms, a bright sweeping band and a hard
 * starfield.
 *
 * Every element here is chosen for how it survives the frost. Blur 14 dp destroys 1 dp hairlines,
 * so the structure is big (blooms of most of the card) and high-contrast (a band with real white in
 * it, stars at up to 90% alpha). Dispersion is a per-channel sample offset, so it needs colour
 * edges — a smooth mono-hue gradient splits into nothing.
 */
private fun DrawScope.drawCosmicScene(
    accent: Color,
    progress: Float,
) {
    val t = progress * 2f * PI.toFloat()

    bloom(accent, Offset(size.width * 0.20f, size.height * 0.16f), size.maxDimension * 0.85f, 0.90f)
    bloom(Color(0xFFFF4FD8), Offset(size.width * 0.88f, size.height * 0.92f), size.maxDimension * 0.70f, 0.62f)
    bloom(Color(0xFF3F8CFF), Offset(size.width * 0.74f, size.height * 0.05f), size.maxDimension * 0.55f, 0.52f)

    // A bright band sweeping left to right. Its leading and trailing edges are the sharpest thing
    // in the card, which is where the dispersion fringe shows.
    val travel = progress * (size.width + size.height) - size.height * 0.5f
    drawRect(
        Brush.linearGradient(
            colors =
                listOf(
                    Color.Transparent,
                    Color(0x7AFFFFFF),
                    Color(0x44B07CFF),
                    Color.Transparent,
                ),
            start = Offset(travel - size.width * 0.22f, 0f),
            end = Offset(travel + size.width * 0.22f, size.height),
        ),
    )

    // Starfield: small hard points that drift, so the rim is re-sampled every frame.
    repeat(44) { star ->
        val seed = star * 0.6180339f
        val x = (seed * 7.31f % 1f) * size.width
        val y = ((seed * 11.7f + progress * 0.16f) % 1f) * size.height
        val twinkle = 0.45f + 0.55f * sin(t + star * 0.7f)
        drawCircle(
            color = Color.White.copy(alpha = 0.28f + 0.62f * twinkle),
            radius = (0.8f + (star % 3) * 0.8f).dp.toPx(),
            center = Offset(x, y),
        )
    }

    // The thin light line along the top edge that glass catches.
    drawRect(Brush.verticalGradient(0f to Color(0x3DFFFFFF), 0.22f to Color.Transparent))
}

private fun DrawScope.bloom(
    color: Color,
    center: Offset,
    radius: Float,
    alpha: Float,
) {
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.42f),
                        Color.Transparent,
                    ),
                center = center,
                radius = radius,
            ),
        radius = radius,
        center = center,
    )
}

/**
 * The one place the seven greetings differ. Now that it sits behind a light-tinted lens the strokes
 * can carry real weight without competing with the headline.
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
                        colors = listOf(accent.copy(alpha = 0.36f + 0.14f * pulse), Color.Transparent),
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
                    color = accent.copy(alpha = 0.30f - line * 0.06f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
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
                    color = accent.copy(alpha = 0.22f + 0.55f * twinkle),
                    radius = (0.7f + (star % 3) * 0.5f).dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }

        GreetingVisual.Sound -> {
            val bars = 6
            val barWidth = 3.5.dp.toPx()
            val gap = 5.dp.toPx()
            val total = bars * barWidth + (bars - 1) * gap
            val startX = size.width - total - 22.dp.toPx()
            val bottom = size.height - 20.dp.toPx()
            repeat(bars) { bar ->
                val level = 0.5f + 0.5f * sin(t + bar * 0.9f)
                val height = size.height * (0.06f + 0.20f * level)
                drawRoundRect(
                    color = accent.copy(alpha = 0.48f),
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
                                accent.copy(alpha = 0.34f),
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
                    color = accent.copy(alpha = 0.34f * (1f - phase)),
                    radius = size.height * 0.14f + phase * size.height * 0.5f,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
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
                val alpha = (1f - (2f * phase - 1f).let { kotlin.math.abs(it) }) * 0.75f
                val radius = (2.5f + 2.5f * alpha).dp.toPx()
                val center = Offset(size.width * fx, size.height * fy)
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(center.x, center.y - radius),
                    end = Offset(center.x, center.y + radius),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
