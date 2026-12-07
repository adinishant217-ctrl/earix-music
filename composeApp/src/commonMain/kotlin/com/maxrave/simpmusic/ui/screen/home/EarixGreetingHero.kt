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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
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

// FIXED: Using StringResource instead of Int
private data class EarixGreeting(val title: StringResource, val support: StringResource)

private val EarixGreetings = listOf(
    EarixGreeting(Res.string.greeting_find_feeling, Res.string.greeting_find_feeling_support),
    EarixGreeting(Res.string.greeting_music_never_ends, Res.string.greeting_music_never_ends_support),
    EarixGreeting(Res.string.greeting_your_universe, Res.string.greeting_your_universe_support),
    EarixGreeting(Res.string.greeting_your_sound, Res.string.greeting_your_sound_support),
    EarixGreeting(Res.string.greeting_let_sound_take_over, Res.string.greeting_let_sound_take_over_support),
    EarixGreeting(Res.string.greeting_stay_in_rhythm, Res.string.greeting_stay_in_rhythm_support),
    EarixGreeting(Res.string.greeting_keep_discovering, Res.string.greeting_keep_discovering_support),
)

private val HeroShape = RoundedCornerShape(24.dp)
private const val HeroCornerRadiusDp = 24

@Composable
fun EarixGreetingHero(hazeState: HazeState, modifier: Modifier = Modifier) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LifecycleStartEffect(Unit) {
        val job = scope.launch {
            while (true) {
                delay(7000L)
                index = (index + 1) % EarixGreetings.size
            }
        }
        onStopOrDispose { job.cancel() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(140.dp)
            .shadow(12.dp, HeroShape, ambientColor = Color.Black.copy(alpha = 0.6f), spotColor = Color.Black.copy(alpha = 0.6f))
            .clip(HeroShape)
            .hazeChild(state = hazeState)
            .background(Color.Black.copy(alpha = 0.3f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.4f),
                        Color(0xFFA855F7).copy(alpha = 0.2f),
                        Color.Transparent
                    )
                ),
                shape = HeroShape
            )
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AudioVisualizerIcon()
            Spacer(modifier = Modifier.width(20.dp))
            
            AnimatedContent(
                targetState = index,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(620)) + slideInVertically(tween(620)) { it / 14 }) togetherWith
                            (fadeOut(tween(320)) + slideOutVertically(tween(320)) { -it / 18 })
                },
                label = "earix-greeting",
            ) { target ->
                val item = EarixGreetings[target]
                Column {
                    Text(
                        text = stringResource(item.title),
                        style = typo().titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(item.support),
                        style = typo().bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Canvas(Modifier.matchParentSize()) {
            val inset = 0.5.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.6f),
                    0.35f to Color(0xFFA855F7).copy(alpha = 0.2f),
                    1f to Color.Transparent,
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

@Composable
fun AudioVisualizerIcon() {
    Row(
        modifier = Modifier.height(32.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = listOf(12.dp, 24.dp, 16.dp, 32.dp, 20.dp)
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color(0xFFA855F7))
            )
        }
    }
}