package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun EarixAuroraBackground(
    modifier: Modifier = Modifier,
    primaryColor: Color = Color(0xFFA855F7),   // Earix Purple
    secondaryColor: Color = Color(0xFFEC4899), // Magenta/Pink
    tertiaryColor: Color = Color(0xFF3B82F6)   // Deep Blue
) {
    // We use an infinite transition to slowly move the glowing orbs
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")

    // Top-Left Glow Movement
    val x1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse),
        label = "x1"
    )
    val y1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "y1"
    )

    // Bottom-Right Glow Movement
    val x2 by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse),
        label = "x2"
    )
    val y2 by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(17000, easing = LinearEasing), RepeatMode.Reverse),
        label = "y2"
    )

    // Center Glow Movement
    val x3 by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "x3"
    )
    val y3 by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "y3"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        // 1. The Base Dark Background (Deep Cosmic Purple)
        drawRect(color = Color(0xFF0D0618))

        // 2. The Glowing Orbs (Radial Gradients)
        // Orb 1 (Primary - Purple)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.4f), Color.Transparent),
                center = Offset(size.width * x1, size.height * y1),
                radius = size.maxDimension * 0.8f
            )
        )

        // Orb 2 (Secondary - Magenta/Pink)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(secondaryColor.copy(alpha = 0.3f), Color.Transparent),
                center = Offset(size.width * x2, size.height * y2),
                radius = size.maxDimension * 0.9f
            )
        )

        // Orb 3 (Tertiary - Deep Blue)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryColor.copy(alpha = 0.3f), Color.Transparent),
                center = Offset(size.width * x3, size.height * y3),
                radius = size.maxDimension * 0.7f
            )
        )
    }
}