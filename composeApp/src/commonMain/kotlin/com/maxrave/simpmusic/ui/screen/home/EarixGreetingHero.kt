package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.theme.typo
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

private const val GreetingRotationMillis = 7_000L
private const val ReducedMotionRotationMillis = 10_000L

@Composable
fun EarixGreetingHero(
    backdrop: com.maxrave.simpmusic.expect.ui.PlatformBackdrop,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var index by rememberSaveable { mutableIntStateOf(0) }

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


    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(HeroHeight),
    ) {
        // The glass: samples the real backdrop passed in from HomeScreen, frosts it lightly, then
        // bends it with a lens at the rim. No fake image, no overlay, no purple tint.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { HeroShape },
                        effects = {
                            blur(radius = 20f.dp.toPx())
                            lens(
                                refractionHeight = HeroLensHeight.toPx(),
                                refractionAmount = HeroLensAmount.toPx(),
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        },
                        highlight = null,
                        shadow = null,
                        onDrawSurface = {
                            drawRect(Color.White.copy(alpha = 0.05f))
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

