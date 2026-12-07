package com.maxrave.simpmusic.ui.component.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop

private val ShowcaseShape = RoundedCornerShape(28.dp)

/**
 * The same recipe as the Home hero, only stronger: this surface exists to be inspected, so the rim
 * is thick enough that the compression band is unmissable and dispersion runs at full strength.
 */
private val ShowcaseGlassStyle =
    LiquidGlassStyle.Earix.copy(
        shape = ShowcaseShape,
        blurRadius = 16.dp,
        refractionHeight = 34.dp,
        refractionAmount = 30.dp,
        magnification = 0.6f,
        dispersion = 1f,
        tint = Color(0x24140A2A),
        tintSecondary = Color(0x4A0C0518),
        saturation = 1.5f,
    )

/**
 * Isolated proof that the glass samples the content behind it, not its own pixels.
 *
 * The screen is exactly two layers:
 *  - a **source** box carrying `layerBackdrop`, holding a scrolling list of high-contrast colour
 *    bands. Because it is the registered source, its recorded layer is refreshed every frame the
 *    list moves;
 *  - two panels drawn as **siblings** of that source, side by side: one liquid glass, one plain
 *    10%-white tint. The plain one is the control — if the two look alike the effect is not
 *    running; if rows visibly bend and shift colour inside the left panel as the list scrolls, the
 *    backdrop sampling is genuine.
 *
 * Reachable by long-pressing the ƎΛRIx wordmark on Home, so normal navigation is untouched.
 */
@Composable
fun LiquidGlassShowcase(onClose: () -> Unit) {
    val backdrop = rememberBackdrop(Color(0xFF07030F))

    Box(Modifier.fillMaxSize()) {
        // SOURCE. Never a parent of the glass below — nesting records the glass into its own blur.
        // The opaque fill matters twice over: it isolates this screen from Home behind it (the
        // gaps between rows would otherwise show the app through), and it matches the base that
        // `rememberBackdrop` paints into the recorded layer, so what is on screen and what the
        // shader samples are the same pixels.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF07030F))
                    .layerBackdrop(backdrop),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(80) { index -> ShowcaseRow(index) }
            }
        }

        Row(
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .earixLiquidGlass(backdrop, ShowcaseGlassStyle),
                    contentAlignment = Alignment.Center,
                ) {
                    PanelLabel("Liquid glass")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "refraction · dispersion",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(ShowcaseShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), ShowcaseShape),
                    contentAlignment = Alignment.Center,
                ) {
                    PanelLabel("Plain")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "10% white tint only",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                )
            }
        }

        Row(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Liquid glass check — scroll the list",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Close",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33FFFFFF))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun PanelLabel(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
    )
}

// Fixed, maximally saturated pairs rather than generated HSV: every band must be a hard colour
// edge against its neighbours, because that is what dispersion splits and what refraction bends.
private val ShowcaseBands =
    listOf(
        Color(0xFFFF2D6F) to Color(0xFFFF8A00),
        Color(0xFF00E5FF) to Color(0xFF2C6BFF),
        Color(0xFF7CFF00) to Color(0xFF00C853),
        Color(0xFFB44BFF) to Color(0xFF6A00FF),
        Color(0xFFFFE600) to Color(0xFFFF6D00),
        Color(0xFF00FFB3) to Color(0xFF0091EA),
    )

/**
 * One scrolling band. Saturated horizontal gradients with hard edges between adjacent rows — the
 * two things a lens and a chromatic split need in order to be visible at all.
 */
@Composable
private fun ShowcaseRow(index: Int) {
    val (start, end) = ShowcaseBands[index % ShowcaseBands.size]
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(start, end)))
                .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${index + 1}",
            color = Color.Black,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = "high-contrast band",
            color = Color.Black.copy(alpha = 0.72f),
            fontSize = 13.sp,
        )
    }
}
