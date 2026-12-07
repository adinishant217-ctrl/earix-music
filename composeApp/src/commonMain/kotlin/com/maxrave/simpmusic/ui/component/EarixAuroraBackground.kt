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
    primaryColor: Color = Color(0xFFA855F7),   
    secondaryColor: Color = Color(0xFFEC4899), 
    tertiaryColor: Color = Color(0xFF3B82F6)   
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")

    val x1 by infiniteTransition.animateFloat(0f, 1f, infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse), label = "x1")
    val y1 by infiniteTransition.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "y1")
    val x2 by infiniteTransition.animateFloat(1f, 0f, infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse), label = "x2")
    val y2 by infiniteTransition.animateFloat(1f, 0f, infiniteRepeatable(tween(17000, easing = LinearEasing), RepeatMode.Reverse), label = "y2")
    val x3 by infiniteTransition.animateFloat(0.5f, 0.8f, infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse), label = "x3")
    val y3 by infiniteTransition.animateFloat(0.3f, 0.7f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "y3")

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(brush = Brush.radialGradient(colors = listOf(primaryColor.copy(alpha = 0.4f), Color.Transparent), center = Offset(size.width * x1, size.height * y1), radius = size.maxDimension * 0.8f))
        drawRect(brush = Brush.radialGradient(colors = listOf(secondaryColor.copy(alpha = 0.3f), Color.Transparent), center = Offset(size.width * x2, size.height * y2), radius = size.maxDimension * 0.9f))
        drawRect(brush = Brush.radialGradient(colors = listOf(tertiaryColor.copy(alpha = 0.3f), Color.Transparent), center = Offset(size.width * x3, size.height * y3), radius = size.maxDimension * 0.7f))
    }
}