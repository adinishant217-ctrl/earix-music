package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.maxrave.simpmusic.expect.ui.rememberReducedMotionEnabled
import com.maxrave.simpmusic.ui.theme.typo
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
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

private enum class GreetingVisual {
    Glow, SoundWave, Universe, Sound, FlowingLight, Rhythm, Discovery,
}

private data class EarixGreeting(
    val visual: GreetingVisual,
    val accent: Color,
    val title: StringResource,
    val support: StringResource,
)

private val EarixGreetings =
    listOf(
        EarixGreeting(GreetingVisual.Glow, Color(0xFFB07CFF), Res.string.greeting_find_feeling, Res.string.greeting_find_feeling_support),
        EarixGreeting(GreetingVisual.SoundWave, Color(0xFF8B5CF6), Res.string.greeting_music_never_ends, Res.string.greeting_music_never_ends_support),
        EarixGreeting(GreetingVisual.Universe, Color(0xFF6D5BFF), Res.string.greeting_your_universe, Res.string.greeting_your_universe_support),
        EarixGreeting(GreetingVisual.Sound, Color(0xFF9D6BFF), Res.string.greeting_your_sound, Res.string.greeting_your_sound_support),
        EarixGreeting(GreetingVisual.FlowingLight, Color(0xFFC084FC), Res.string.greeting_let_sound_take_over, Res.string.greeting_let_sound_take_over_support),
        EarixGreeting(GreetingVisual.Rhythm, Color(0xFF7C3AED), Res.string.greeting_stay_in_rhythm, Res.string.greeting_stay_in_rhythm_support),
        EarixGreeting(GreetingVisual.Discovery, Color(0xFFA78BFA), Res.string.greeting_keep_discovering, Res.string.greeting_keep_discovering_support),
    )

private val HeroShape = RoundedCornerShape(22.dp)
private const val HeroCornerRadiusDp = 22
private val HeroHeight = 132.dp

private const val GreetingRotationMillis = 7_000L
private const val ReducedMotionRotationMillis = 10_000L

@Composable
fun EarixGreetingHero(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var index by rememberSaveable { mutableIntStateOf(0) }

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
                .height(HeroHeight)
                .shadow( // Added soft drop shadow for depth
                    elevation = 8.dp,
                    shape = HeroShape,
                    ambientColor = Color.Black.copy(alpha = 0.5f),
                    spotColor = Color.Black.copy(alpha = 0.5f)
                )
                .clip(HeroShape)
                .hazeChild(state = hazeState)
                // Added a subtle white glass tint (8%)
                .background(Color.White.copy(alpha = 0.08f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f),
                            Color.White.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = HeroShape
                )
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
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                } else {
                    (fadeIn(tween(620)) + slideInVertically(tween(620)) { height -> height / 14 }) togetherWith
                        (fadeOut(tween(320)) + slideOutVertically(tween(320)) { height -> -height / 18 })
                }
            },
            contentAlignment = Alignment.CenterStart,
            label = "earix-greeting",
        ) { target ->
            val item = EarixGreetings[target]
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = stringResource(item.title),
                    style = typo().titleLarge.copy(
                        fontSize = 22.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.1).sp,
                        // Added text shadow so it doesn't get lost in the background
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.4f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(item.support),
                    style = typo().bodyMedium.copy(
                        fontSize = 11.5f.sp, 
                        lineHeight = 15.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.3f),
                            offset = Offset(0f, 1f),
                            blurRadius = 4f
                        )
                    ),
                    color = Color(0xFFE2D9F3), // Slightly brighter text
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Canvas(Modifier.matchParentSize()) {
            val inset = 0.5.dp.toPx()
            drawRoundRect(
                brush =
                    Brush.linearGradient(
                        colorStops =
                            arrayOf(
                                0f to Color.White.copy(alpha = 0.9f),
                                0.35f to Color.White.copy(alpha = 0.2f),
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