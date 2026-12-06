package com.aether.launcher.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import kotlin.math.roundToInt

/*
 * Color.hsv and Color.hsl throw when a value leaves its range, and animated hues do: a
 * negative position, a hue past 360 or a rounding error is enough to crash the app. These
 * wrap the hue around the wheel and clamp everything else instead.
 */

private fun unit(v: Float) = if (v.isNaN()) 0f else v.coerceIn(0f, 1f)

private fun wheel(h: Float): Float {
    if (!h.isFinite()) return 0f
    val r = h % 360f
    return (if (r < 0f) r + 360f else r).coerceIn(0f, 360f)
}

/** [Color.hsv] that never throws. */
fun hsv(hue: Float, saturation: Float, value: Float, alpha: Float = 1f): Color =
    Color.hsv(wheel(hue), unit(saturation), unit(value), unit(alpha))

/** [Color.hsl] that never throws. */
fun hsl(hue: Float, saturation: Float, lightness: Float, alpha: Float = 1f): Color =
    Color.hsl(wheel(hue), unit(saturation), unit(lightness), unit(alpha))

/** [coerceIn] that never throws: when the range is empty (low above high), the middle of it. */
fun Float.clampTo(low: Float, high: Float): Float = when {
    isNaN() -> if (high >= low) low else (low + high) / 2f
    high >= low -> coerceIn(low, high)
    else -> (low + high) / 2f
}

/** [coerceIn] for indexes that never throws: an empty range gives [low]. */
fun Int.clampTo(low: Int, high: Int): Int = if (high >= low) coerceIn(low, high) else low

/** [roundToInt] that never throws: NaN, which comes from dividing zero by zero before a layout has a size, gives 0. */
fun Float.roundSafe(): Int = if (isNaN()) 0 else roundToInt()

/** [roundToInt] that never throws, for doubles. */
fun Double.roundSafe(): Int = if (isNaN()) 0 else roundToInt()

private fun radius(r: Float): Float = if (r.isNaN() || r < 0.01f) 0.01f else r

private fun atLeastTwo(colors: List<Color>): List<Color> = when (colors.size) {
    0 -> listOf(Color.Transparent, Color.Transparent)
    1 -> listOf(colors[0], colors[0])
    else -> colors
}

/**
 * [Brush.radialGradient] that never throws. Android refuses a radius of zero or less, and a
 * glow that grows, pulses or opens with a menu passes through zero on its first frame.
 */
fun radialBrush(
    colors: List<Color>,
    center: Offset = Offset.Unspecified,
    radius: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.radialGradient(atLeastTwo(colors), center, radius(radius), tileMode)

/** [Brush.radialGradient] with color stops that never throws. */
fun radialBrush(
    vararg colorStops: Pair<Float, Color>,
    center: Offset = Offset.Unspecified,
    radius: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = if (colorStops.size < 2) {
    radialBrush(colorStops.map { it.second }, center, radius, tileMode)
} else {
    Brush.radialGradient(*colorStops, center = center, radius = radius(radius), tileMode = tileMode)
}
