package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * Little drawings shared by the themed worlds: runes, sparkles, bows, bats, splats and
 * hearts. Everything is plain vector drawing, so it needs no fonts or images and looks the
 * same in the live wallpaper and the share cards.
 */

internal const val TAU_F = (PI * 2).toFloat()

/**
 * Old-style runes made of straight strokes in a unit box (x to the right, y down), four
 * numbers per stroke. Straight lines are what makes runes look carved.
 */
internal val Runes: Array<FloatArray> = arrayOf(
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0.15f, 0.75f, 0f, 0.3f, 0.45f, 0.75f, 0.3f),
    floatArrayOf(0.25f, 1f, 0.25f, 0f, 0.25f, 0f, 0.75f, 0.35f, 0.75f, 0.35f, 0.75f, 1f),
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0.25f, 0.7f, 0.5f, 0.7f, 0.5f, 0.3f, 0.75f),
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0f, 0.75f, 0.3f, 0.3f, 0.3f, 0.75f, 0.6f),
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0f, 0.7f, 0.25f, 0.7f, 0.25f, 0.3f, 0.5f, 0.3f, 0.5f, 0.75f, 1f),
    floatArrayOf(0.7f, 0.1f, 0.3f, 0.45f, 0.3f, 0.45f, 0.7f, 0.8f),
    floatArrayOf(0.2f, 0.1f, 0.8f, 0.9f, 0.8f, 0.1f, 0.2f, 0.9f),
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0f, 0.7f, 0.25f, 0.7f, 0.25f, 0.3f, 0.5f),
    floatArrayOf(0.25f, 0f, 0.25f, 1f, 0.75f, 0f, 0.75f, 1f, 0.25f, 0.35f, 0.75f, 0.6f),
    floatArrayOf(0.5f, 0f, 0.5f, 1f, 0.25f, 0.35f, 0.75f, 0.6f),
    floatArrayOf(0.45f, 0.05f, 0.2f, 0.3f, 0.2f, 0.3f, 0.45f, 0.55f, 0.55f, 0.45f, 0.8f, 0.7f, 0.8f, 0.7f, 0.55f, 0.95f),
    floatArrayOf(0.5f, 0f, 0.5f, 1f, 0.5f, 0f, 0.75f, 0.2f, 0.5f, 1f, 0.25f, 0.8f),
    floatArrayOf(0.5f, 0f, 0.5f, 1f, 0.5f, 0.45f, 0.2f, 0.1f, 0.5f, 0.45f, 0.8f, 0.1f),
    floatArrayOf(0.7f, 0f, 0.3f, 0.35f, 0.3f, 0.35f, 0.7f, 0.65f, 0.7f, 0.65f, 0.3f, 1f),
    floatArrayOf(0.5f, 0f, 0.5f, 1f, 0.5f, 0f, 0.2f, 0.3f, 0.5f, 0f, 0.8f, 0.3f),
    floatArrayOf(0.3f, 0f, 0.3f, 1f, 0.3f, 0f, 0.7f, 0.25f, 0.7f, 0.25f, 0.3f, 0.5f, 0.3f, 0.5f, 0.7f, 0.75f, 0.7f, 0.75f, 0.3f, 1f),
    floatArrayOf(0.2f, 0f, 0.2f, 1f, 0.8f, 0f, 0.8f, 1f, 0.2f, 0f, 0.8f, 0.4f, 0.8f, 0f, 0.2f, 0.4f),
    floatArrayOf(0.5f, 0f, 0.8f, 0.35f, 0.8f, 0.35f, 0.5f, 0.7f, 0.5f, 0.7f, 0.2f, 0.35f, 0.2f, 0.35f, 0.5f, 0f, 0.5f, 0.7f, 0.2f, 1f, 0.5f, 0.7f, 0.8f, 1f),
)

/** Rune [index] centered on [c], [height] tall. */
internal fun DrawScope.drawRune(index: Int, c: Offset, height: Float, color: Color, alpha: Float, stroke: Float) {
    val r = Runes[((index % Runes.size) + Runes.size) % Runes.size]
    val w = height * 0.7f
    var i = 0
    while (i < r.size) {
        drawLine(
            color,
            Offset(c.x + (r[i] - 0.5f) * w, c.y + (r[i + 1] - 0.5f) * height),
            Offset(c.x + (r[i + 2] - 0.5f) * w, c.y + (r[i + 3] - 0.5f) * height),
            strokeWidth = stroke, cap = StrokeCap.Round, alpha = alpha.coerceIn(0f, 1f),
        )
        i += 4
    }
}

/** A four-pointed sparkle with curved sides, the classic magical twinkle. */
internal fun twinklePath(c: Offset, r: Float, fat: Float = 0.16f, into: Path = Path()): Path = into.apply {
    reset()
    val f = r * fat
    moveTo(c.x, c.y - r)
    quadraticTo(c.x + f, c.y - f, c.x + r, c.y)
    quadraticTo(c.x + f, c.y + f, c.x, c.y + r)
    quadraticTo(c.x - f, c.y + f, c.x - r, c.y)
    quadraticTo(c.x - f, c.y - f, c.x, c.y - r)
    close()
}

/** A five-pointed star. */
internal fun star5Path(c: Offset, r: Float, inner: Float = 0.45f, turn: Float = 0f): Path = Path().apply {
    for (i in 0 until 10) {
        val a = -PI.toFloat() / 2f + turn + i * PI.toFloat() / 5f
        val rr = if (i % 2 == 0) r else r * inner
        val x = c.x + cos(a) * rr
        val y = c.y + sin(a) * rr
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A plump heart. */
internal fun heartShape(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
    cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}

/** A ribbon bow: two loops, a knot and two tails. */
internal fun DrawScope.drawBow(c: Offset, r: Float, color: Color, alpha: Float) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.005f) return
    val dark = lerp(color, Color.Black, 0.35f)
    val tails = Path().apply {
        moveTo(c.x - r * 0.1f, c.y)
        lineTo(c.x - r * 0.75f, c.y + r * 1.15f)
        lineTo(c.x - r * 0.45f, c.y + r * 1.0f)
        lineTo(c.x - r * 0.35f, c.y + r * 1.25f)
        lineTo(c.x + r * 0.05f, c.y + r * 0.1f)
        moveTo(c.x + r * 0.1f, c.y)
        lineTo(c.x + r * 0.75f, c.y + r * 1.15f)
        lineTo(c.x + r * 0.45f, c.y + r * 1.0f)
        lineTo(c.x + r * 0.35f, c.y + r * 1.25f)
        lineTo(c.x - r * 0.05f, c.y + r * 0.1f)
    }
    drawPath(tails, dark, alpha = a)
    for (side in intArrayOf(-1, 1)) {
        val loop = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x + side * r * 0.4f, c.y - r * 0.95f, c.x + side * r * 1.35f, c.y - r * 0.75f, c.x + side * r * 1.15f, c.y)
            cubicTo(c.x + side * r * 1.35f, c.y + r * 0.75f, c.x + side * r * 0.4f, c.y + r * 0.95f, c.x, c.y)
            close()
        }
        drawPath(loop, color, alpha = a)
        drawPath(loop, dark, alpha = a * 0.8f, style = Stroke(r * 0.1f))
        // The fold inside the loop.
        drawLine(dark, c, Offset(c.x + side * r * 0.8f, c.y - r * 0.15f), strokeWidth = r * 0.08f, cap = StrokeCap.Round, alpha = a * 0.6f)
        drawCircle(Color.White, radius = r * 0.12f, center = Offset(c.x + side * r * 0.75f, c.y - r * 0.35f), alpha = a * 0.55f)
    }
    drawCircle(lerp(color, Color.White, 0.15f), radius = r * 0.26f, center = c, alpha = a)
    drawCircle(dark, radius = r * 0.26f, center = c, alpha = a * 0.7f, style = Stroke(r * 0.08f))
}

/** A bat with its wings at [flap] (-1 down .. 1 up). */
internal fun batShape(x: Float, y: Float, r: Float, flap: Float): Path = Path().apply {
    moveTo(x, y)
    quadraticTo(x - r * 0.9f, y - r * (0.2f + 0.8f * flap), x - r * 2f, y - r * 0.3f * flap)
    quadraticTo(x - r * 1.3f, y + r * 0.2f, x - r * 1.1f, y + r * 0.45f)
    quadraticTo(x - r * 0.5f, y + r * 0.1f, x, y + r * 0.35f)
    quadraticTo(x + r * 0.5f, y + r * 0.1f, x + r * 1.1f, y + r * 0.45f)
    quadraticTo(x + r * 1.3f, y + r * 0.2f, x + r * 2f, y - r * 0.3f * flap)
    quadraticTo(x + r * 0.9f, y - r * (0.2f + 0.8f * flap), x, y)
    close()
    // Ears and head.
    moveTo(x - r * 0.28f, y - r * 0.1f)
    lineTo(x - r * 0.2f, y - r * 0.5f)
    lineTo(x - r * 0.05f, y - r * 0.2f)
    lineTo(x + r * 0.05f, y - r * 0.2f)
    lineTo(x + r * 0.2f, y - r * 0.5f)
    lineTo(x + r * 0.28f, y - r * 0.1f)
    close()
}

internal fun DrawScope.drawBat(x: Float, y: Float, r: Float, flap: Float, rim: Color, alpha: Float) {
    val a = alpha.coerceIn(0f, 1f)
    val bat = batShape(x, y, r, flap)
    drawPath(bat, Color(0xFF0B0612), alpha = a)
    drawPath(bat, rim, alpha = a * 0.7f, style = Stroke(r * 0.1f))
    drawCircle(rim, radius = r * 0.08f, center = Offset(x - r * 0.12f, y + r * 0.02f), alpha = a)
    drawCircle(rim, radius = r * 0.08f, center = Offset(x + r * 0.12f, y + r * 0.02f), alpha = a)
}

/** An irregular paint splat. The same [seed] always gives the same splat. */
internal fun splatShape(c: Offset, r: Float, seed: Int): Path {
    val rnd = Random(seed)
    val n = 16
    return Path().apply {
        for (i in 0..n) {
            val a = i % n * TAU_F / n
            val rr = r * (0.72f + rnd.nextFloat() * 0.45f) * (if (i % 4 == 1) 1.25f else 1f)
            val x = c.x + cos(a) * rr
            val y = c.y + sin(a) * rr
            if (i == 0) moveTo(x, y) else {
                val mid = a - TAU_F / n / 2f
                val mr = r * (0.6f + rnd.nextFloat() * 0.3f)
                quadraticTo(c.x + cos(mid) * mr, c.y + sin(mid) * mr, x, y)
            }
        }
        close()
        // Droplets thrown off the edge.
        repeat(7) {
            val a = rnd.nextFloat() * TAU_F
            val d = r * (1.35f + rnd.nextFloat() * 0.7f)
            val dr = r * (0.06f + rnd.nextFloat() * 0.12f)
            addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + cos(a) * d, c.y + sin(a) * d), dr))
        }
    }
}

/** Paint running down from a splat: [len] is how far the drips have run. */
internal fun DrawScope.drawDrips(c: Offset, r: Float, seed: Int, len: Float, color: Color, alpha: Float) {
    val rnd = Random(seed * 7 + 3)
    repeat(3) {
        val x = c.x + (rnd.nextFloat() - 0.5f) * r * 1.3f
        val w = r * (0.1f + rnd.nextFloat() * 0.1f)
        val l = len * (0.4f + rnd.nextFloat() * 0.6f)
        val top = c.y + r * 0.3f
        drawLine(color, Offset(x, top), Offset(x, top + l), strokeWidth = w, cap = StrokeCap.Round, alpha = alpha)
        drawCircle(color, radius = w * 0.85f, center = Offset(x, top + l), alpha = alpha)
    }
}

/** A crescent moon, open toward the lower left. */
internal fun crescentShape(c: Offset, r: Float): Path {
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(-r * 0.42f, -r * 0.28f), r * 0.86f)) }
    return Path().apply { op(disc, bite, PathOperation.Difference) }
}

/** Short equations and symbols for the math world. */
internal val MathGlyphs = listOf("π", "Σ", "√", "∞", "∫", "Δ", "θ", "φ", "λ", "÷", "±", "≠", "∂", "x²", "%", "=")
internal val Formulas = listOf(
    "e^iπ + 1 = 0", "a² + b² = c²", "E = mc²", "∫ f(x) dx", "φ = 1.618…", "sin²θ + cos²θ = 1",
    "Σ 1/n² = π²/6", "dy/dx", "x = −b ± √Δ", "F = ma", "√2 ≈ 1.414", "A = πr²", "f(x) = x³ − x",
    "lim x→0", "n! = n(n−1)!", "i² = −1", "y = mx + b", "∂f/∂x",
)

/** A serif italic paint for math, shared by the overlay and the tap effect (main thread only). */
internal val MathPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = android.graphics.Paint.Align.CENTER
    typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC)
}

/** A small mono paint for HUD readouts (main thread only). */
internal val HudPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    typeface = android.graphics.Typeface.MONOSPACE
}

internal fun DrawScope.drawLabel(text: String, x: Float, y: Float, sizePx: Float, color: Color, alpha: Float, paint: android.graphics.Paint) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    drawContext.canvas.nativeCanvas.let { canvas ->
        paint.textSize = sizePx
        paint.color = android.graphics.Color.argb((a * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
        canvas.drawText(text, x, y, paint)
    }
}
