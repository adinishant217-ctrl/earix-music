package com.maxrave.simpmusic.ui.component.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.InnerShadow

/**
 * Earix Liquid Glass — a thin, opinionated layer on top of Kyant0's `io.github.kyant0:backdrop`
 * (github.com/Kyant0/AndroidLiquidGlass, Apache-2.0), which Earix already ships.
 *
 * The effect is genuine, not a painted imitation:
 *  - [Backdrop] is a *recorded layer* of the pixels behind the glass (see `Modifier.layerBackdrop`
 *    on the source side). `drawBackdrop` draws that recorded layer into an offscreen
 *    `GraphicsLayer`, and the `RenderEffect` chain below processes those pixels, so the blur,
 *    refraction and dispersion all read real backdrop content.
 *  - `blur()` is a Skia blur of that recorded layer — not `Modifier.blur()` on the composable.
 *  - [earixRefraction] is an AGSL runtime shader that displaces the sampled backdrop around the
 *    rounded-rect edge (thickness + depth falloff), which is what reads as lens curvature and
 *    magnification, and splits it into seven spectral samples for chromatic dispersion.
 *  - [Highlight] adds the specular rim; [InnerShadow] adds interior depth.
 *
 * Platform tiers, from the library's own capability checks:
 *  - API 33+ ([LiquidGlassTier.Full]): blur + refraction + chromatic dispersion + specular rim.
 *  - API 31–32 ([LiquidGlassTier.Blur]): real backdrop blur, tint, plain rim. No runtime shader,
 *    so no refraction/dispersion.
 *  - API ≤ 30 ([LiquidGlassTier.Fallback]): no backdrop sampling is available at all, so the
 *    surface degrades to a translucent gradient with a violet edge. Never crashes.
 */
enum class LiquidGlassTier {
    Full,
    Blur,
    Fallback,
}

/** The tier this device can actually render. Cheap: two constant checks. */
fun liquidGlassTier(): LiquidGlassTier =
    when {
        isRuntimeShaderSupported() -> LiquidGlassTier.Full
        isRenderEffectSupported() -> LiquidGlassTier.Blur
        else -> LiquidGlassTier.Fallback
    }

/**
 * Every knob of the glass. Defaults are the Earix look: dark violet tint, restrained refraction,
 * subtle dispersion — nothing neon.
 *
 * @param blurRadius frost strength of the backdrop.
 * @param refractionHeight how far in from the edge the lens bends the backdrop. This is the
 *   visible "thickness" of the glass rim.
 * @param refractionAmount how far backdrop pixels are displaced at the rim. This is the single
 *   strongest visual cue of glass: too small and the surface is indistinguishable from a tint.
 * @param magnification 0..1 weight of the second, radial pull term inside the rim band. This is
 *   what reads as the slab being slightly magnified rather than only bevelled; 0 keeps the bend
 *   purely perpendicular to the edge.
 * @param dispersion 0..1 chromatic split intensity at the rim. 0 disables the seven-sample path
 *   entirely (one sample, no extra texture fetches).
 */
@Immutable
data class LiquidGlassStyle(
    val shape: Shape = RoundedCornerShape(26.dp),
    val blurRadius: Dp = 18.dp,
    val refractionHeight: Dp = 14.dp,
    val refractionAmount: Dp = 16.dp,
    val magnification: Float = 0.35f,
    val dispersion: Float = 0.6f,
    val tint: Color = Color(0x8C160A2A),
    val tintSecondary: Color = Color(0xC20C0518),
    val saturation: Float = 1.4f,
    val brightness: Float = 0.02f,
    val contrast: Float = 1f,
    val highlight: Highlight =
        Highlight(
            width = 1.dp,
            blurRadius = 1.dp,
            alpha = 0.9f,
            style =
                HighlightStyle.Default(
                    color = Color.White.copy(alpha = 0.55f),
                    angle = 55f,
                    falloff = 1.3f,
                ),
        ),
    val innerShadow: InnerShadow? =
        InnerShadow(
            radius = 14.dp,
            color = Color(0xFF05010C).copy(alpha = 0.35f),
        ),
    /** Shown on [LiquidGlassTier.Fallback] only, where no specular rim can be rendered. */
    val fallbackBorder: Color = Color(0x66A855F7),
) {
    companion object {
        val Earix: LiquidGlassStyle = LiquidGlassStyle()
    }
}

/**
 * Applies the Earix liquid glass to this element.
 *
 * The element MUST be a sibling drawn *after* the backdrop source (`Modifier.layerBackdrop`), and
 * must not be a child of it — nesting makes the source record the glass it feeds.
 *
 * The modifier clips to [LiquidGlassStyle.shape] first, so the tinted surface and the blurred
 * backdrop never bleed past rounded corners. That also means no outer drop shadow: depth comes
 * from [LiquidGlassStyle.innerShadow] and the rim, which matches the flat-glass look.
 */
fun Modifier.earixLiquidGlass(
    backdrop: Backdrop,
    style: LiquidGlassStyle = LiquidGlassStyle.Earix,
): Modifier {
    val tier = liquidGlassTier()
    if (tier == LiquidGlassTier.Fallback) {
        return this
            .clip(style.shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        style.tint.copy(alpha = 0.86f),
                        style.tintSecondary.copy(alpha = 0.92f),
                    ),
                ),
            )
            .border(1.dp, style.fallbackBorder, style.shape)
    }

    // On API 31–32 the runtime-shader highlight cannot be created, so hand the node a plain rim
    // instead of a style that resolves to nothing.
    val highlight =
        if (tier == LiquidGlassTier.Full) {
            style.highlight
        } else {
            style.highlight.copy(style = HighlightStyle.Plain(color = Color.White.copy(alpha = 0.30f)))
        }

    return this
        .clip(style.shape)
        .drawBackdrop(
            backdrop = backdrop,
            shape = { style.shape },
            effects = {
                colorControls(
                    brightness = style.brightness,
                    contrast = style.contrast,
                    saturation = style.saturation,
                )
                blur(style.blurRadius.toPx())
                if (tier == LiquidGlassTier.Full) {
                    earixRefraction(
                        refractionHeight = style.refractionHeight.toPx(),
                        refractionAmount = style.refractionAmount.toPx(),
                        magnification = style.magnification.coerceIn(0f, 1f),
                        dispersion = style.dispersion,
                    )
                }
            },
            highlight = { highlight },
            innerShadow = { style.innerShadow },
            onDrawSurface = {
                drawRect(
                    Brush.linearGradient(
                        listOf(style.tint, style.tintSecondary),
                    ),
                )
            },
        )
}

/** Rounded-rect corner radii for the current shape, in px, clockwise from the top-left. */
private fun BackdropEffectScope.cornerRadii(): FloatArray {
    val bounds = size
    val maxRadius = bounds.minDimension / 2f
    val rounded = shape as? CornerBasedShape ?: return FloatArray(4) { maxRadius }
    val isLtr = layoutDirection == LayoutDirection.Ltr
    val topLeft = if (isLtr) rounded.topStart.toPx(bounds, this) else rounded.topEnd.toPx(bounds, this)
    val topRight = if (isLtr) rounded.topEnd.toPx(bounds, this) else rounded.topStart.toPx(bounds, this)
    val bottomRight = if (isLtr) rounded.bottomEnd.toPx(bounds, this) else rounded.bottomStart.toPx(bounds, this)
    val bottomLeft = if (isLtr) rounded.bottomStart.toPx(bounds, this) else rounded.bottomEnd.toPx(bounds, this)
    return floatArrayOf(
        topLeft.fastCoerceAtMost(maxRadius),
        topRight.fastCoerceAtMost(maxRadius),
        bottomRight.fastCoerceAtMost(maxRadius),
        bottomLeft.fastCoerceAtMost(maxRadius),
    )
}

/**
 * Lens refraction with configurable chromatic dispersion.
 *
 * Adapted from Kyant0/AndroidLiquidGlass `RoundedRectRefractionWithDispersionShaderString`
 * (Apache-2.0): the sampling maths is unchanged, but the hardcoded `chromaticAberration = 1`
 * multiplier becomes a `dispersion` uniform so strength is a real 0..1 knob, and dispersion 0
 * short-circuits to a single fetch so a non-dispersive surface costs one texture read.
 */
private fun BackdropEffectScope.earixRefraction(
    refractionHeight: Float,
    refractionAmount: Float,
    magnification: Float,
    dispersion: Float,
) {
    if (!isRuntimeShaderSupported()) return
    if (refractionHeight <= 0f || refractionAmount <= 0f) return

    val radii = cornerRadii()
    // lens() subtracts its refraction height from the blur padding it inherits; do the same so the
    // blurred layer is not padded more than the shader needs.
    if (padding > 0f) {
        padding = (padding - refractionHeight).coerceAtLeast(0f)
    }
    val offset = -padding

    runtimeShaderEffect(
        key = "EarixRefraction",
        shaderString = EarixRefractionShader,
        uniformShaderName = "content",
    ) {
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("offset", offset, offset)
        setFloatUniform("cornerRadii", radii)
        setFloatUniform("refractionHeight", refractionHeight)
        setFloatUniform("refractionAmount", -refractionAmount)
        setFloatUniform("magnification", magnification)
        setFloatUniform("dispersion", dispersion.coerceIn(0f, 1f))
    }
}

/**
 * AGSL. Derived from RoundedRectRefractionWithDispersionShaderString in
 * Kyant0/AndroidLiquidGlass (Apache-2.0, Copyright 2025 Kyant).
 */
private const val EarixRefractionShader: String = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float magnification;
uniform float dispersion;

float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(coord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + magnification * normalize(centeredCoord));

    float2 refractedCoord = coord + d * grad;
    if (dispersion <= 0.001) {
        return content.eval(refractedCoord);
    }

    float dispersionIntensity = dispersion * ((centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y));
    float2 dispersedCoord = d * grad * dispersionIntensity;

    half4 color = half4(0.0);

    half4 red = content.eval(refractedCoord + dispersedCoord);
    color.r += red.r / 3.5;
    color.a += red.a / 7.0;

    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));
    color.r += orange.r / 3.5;
    color.g += orange.g / 7.0;
    color.a += orange.a / 7.0;

    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));
    color.r += yellow.r / 3.5;
    color.g += yellow.g / 3.5;
    color.a += yellow.a / 7.0;

    half4 green = content.eval(refractedCoord);
    color.g += green.g / 3.5;
    color.a += green.a / 7.0;

    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));
    color.g += cyan.g / 3.5;
    color.b += cyan.b / 3.0;
    color.a += cyan.a / 7.0;

    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));
    color.b += blue.b / 3.0;
    color.a += blue.a / 7.0;

    half4 purple = content.eval(refractedCoord - dispersedCoord);
    color.r += purple.r / 7.0;
    color.b += purple.b / 3.0;
    color.a += purple.a / 7.0;

    return color;
}
"""
