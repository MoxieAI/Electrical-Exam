package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Little pieces of seasonal art shared by the skies, overlays, taps and trails: pumpkins,
 * ghosts, diyas, rangoli, lanterns, menorahs, kinaras, dreidels, gelt, gifts, ornaments,
 * kisses, candy hearts, firecrackers, kente and a dragon. All drawn from numbers alone.
 */

private const val TAU = (PI * 2).toFloat()

internal val PumpkinOrange = Color(0xFFFF7A1A)
internal val HoliColors = listOf(Color(0xFFFF2E9A), Color(0xFFFFD000), Color(0xFF00C2FF), Color(0xFF3DDC5A), Color(0xFFFF7A1A), Color(0xFF9B4DFF))
internal val KenteColors = listOf(Color(0xFFFFB830), Color(0xFF1E9E48), Color(0xFFE0262B), Color(0xFF111111))
internal val XmasLights = listOf(Color(0xFFFF3B3B), Color(0xFF3BFF7A), Color(0xFFFFD84F), Color(0xFF4FB8FF), Color(0xFFFF7AE0))
internal val CandyHeartColors = listOf(Color(0xFFFFB3C7), Color(0xFFFFF3A8), Color(0xFFB8F2C8), Color(0xFFC8D8FF), Color(0xFFE3C8FF), Color(0xFFFFD1A8))
internal val CandyHeartWords = listOf("BE MINE", "XOXO", "LOVE U", "CUTIE", "HUG ME", "MY BAE", "SO FINE", "TEXT ME", "BFF", "4 EVER")
private val DreidelLetters = listOf("נ", "ג", "ה", "ש") // nun, gimel, he, shin

private val artPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = android.graphics.Paint.Align.CENTER
    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
}

/** Text centered on [c], in the system font (it has Hebrew and Chinese too). */
internal fun DrawScope.artText(text: String, c: Offset, size: Float, color: Color, alpha: Float) {
    drawIntoCanvas { canvas ->
        artPaint.textSize = size
        artPaint.color = color.copy(alpha = (color.alpha * alpha).coerceIn(0f, 1f)).toArgb()
        canvas.nativeCanvas.drawText(text, c.x, c.y + size * 0.36f, artPaint)
    }
}

internal fun heartOf(c: Offset, r: Float, into: Path = Path()): Path = into.apply {
    reset()
    moveTo(c.x, c.y + r * 0.95f)
    cubicTo(c.x - r * 1.5f, c.y - r * 0.05f, c.x - r * 0.95f, c.y - r * 1.25f, c.x, c.y - r * 0.5f)
    cubicTo(c.x + r * 0.95f, c.y - r * 1.25f, c.x + r * 1.5f, c.y - r * 0.05f, c.x, c.y + r * 0.95f)
    close()
}

/** A soft round glow. */
internal fun DrawScope.glow(c: Offset, r: Float, color: Color, alpha: Float) {
    if (alpha <= 0.003f || r <= 0f) return
    drawCircle(radialBrush(listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), Color.Transparent), center = c, radius = r), radius = r, center = c)
}

/** A teardrop flame [h] tall standing on [base], flickering with [flicker] (any number). */
internal fun DrawScope.flame(base: Offset, h: Float, flicker: Float, alpha: Float, outer: Color = Color(0xFFFF9A2E), inner: Color = Color(0xFFFFF4C2)) {
    val sway = sin(flicker * 7f) * 0.18f + sin(flicker * 13f) * 0.08f
    val hh = h * (0.9f + 0.1f * sin(flicker * 11f))
    fun drop(scale: Float, color: Color, a: Float) {
        val w = hh * 0.36f * scale
        val top = Offset(base.x + sway * hh * scale, base.y - hh * scale)
        val p = Path().apply {
            moveTo(top.x, top.y)
            cubicTo(base.x + w * 1.1f, base.y - hh * scale * 0.45f, base.x + w, base.y, base.x, base.y)
            cubicTo(base.x - w, base.y, base.x - w * 1.1f, base.y - hh * scale * 0.45f, top.x, top.y)
            close()
        }
        drawPath(p, color, alpha = (a * alpha).coerceIn(0f, 1f))
    }
    glow(Offset(base.x, base.y - hh * 0.45f), hh * 1.6f, outer, 0.35f * alpha)
    drop(1f, outer, 0.95f)
    drop(0.6f, inner, 1f)
}

/** A carved jack-o'-lantern; [light] 0..1 is the candle inside. */
internal fun DrawScope.pumpkin(c: Offset, r: Float, light: Float, alpha: Float, grin: Int = 0) {
    val body = Color(0xFFFF7A1A)
    val dark = Color(0xFFB84A06)
    glow(c, r * 2.4f, Color(0xFFFF9A2E), 0.35f * light * alpha)
    for (i in -2..2) {
        val lx = c.x + i * r * 0.36f
        val lw = r * (1.15f - abs(i) * 0.16f)
        drawOval(
            Brush.horizontalGradient(listOf(dark, body, dark), startX = lx - lw * 0.5f, endX = lx + lw * 0.5f),
            topLeft = Offset(lx - lw * 0.5f, c.y - r * 0.82f), size = Size(lw, r * 1.64f), alpha = alpha,
        )
    }
    drawRoundRect(Color(0xFF3F6B22), topLeft = Offset(c.x - r * 0.1f, c.y - r * 1.08f), size = Size(r * 0.2f, r * 0.36f), cornerRadius = CornerRadius(r * 0.06f), alpha = alpha)
    val lit = Color(0xFFFFE27A)
    val face = lerpC(Color(0xFF2A1000), lit, light)
    // Eyes.
    for (s in listOf(-1f, 1f)) {
        val e = Path().apply {
            moveTo(c.x + s * r * 0.36f, c.y - r * 0.36f)
            lineTo(c.x + s * r * 0.16f, c.y - r * 0.06f)
            lineTo(c.x + s * r * 0.56f, c.y - r * 0.06f)
            close()
        }
        drawPath(e, face, alpha = alpha)
    }
    drawPath(Path().apply { moveTo(c.x, c.y - r * 0.02f); lineTo(c.x - r * 0.1f, c.y + r * 0.14f); lineTo(c.x + r * 0.1f, c.y + r * 0.14f); close() }, face, alpha = alpha)
    // A toothy grin.
    val m = Path().apply {
        moveTo(c.x - r * 0.62f, c.y + r * 0.2f)
        quadraticTo(c.x, c.y + r * (0.78f + grin * 0.05f), c.x + r * 0.62f, c.y + r * 0.2f)
        lineTo(c.x + r * 0.34f, c.y + r * 0.34f)
        lineTo(c.x + r * 0.22f, c.y + r * 0.24f)
        lineTo(c.x + r * 0.06f, c.y + r * 0.38f)
        lineTo(c.x - r * 0.1f, c.y + r * 0.27f)
        lineTo(c.x - r * 0.24f, c.y + r * 0.38f)
        lineTo(c.x - r * 0.38f, c.y + r * 0.26f)
        close()
    }
    drawPath(m, face, alpha = alpha)
}

/** A bedsheet ghost, wobbling with [t]. */
internal fun DrawScope.ghost(c: Offset, r: Float, t: Float, alpha: Float, tint: Color = Color.White) {
    val p = Path().apply {
        moveTo(c.x - r, c.y + r * 0.9f)
        lineTo(c.x - r, c.y - r * 0.1f)
        cubicTo(c.x - r, c.y - r * 1.4f, c.x + r, c.y - r * 1.4f, c.x + r, c.y - r * 0.1f)
        lineTo(c.x + r, c.y + r * 0.9f)
        for (i in 0 until 4) {
            val x0 = c.x + r - i * r * 0.5f
            val wob = sin(t * 6f + i * 1.7f) * r * 0.12f
            quadraticTo(x0 - r * 0.25f, c.y + r * (if (i % 2 == 0) 1.25f else 0.7f) + wob, x0 - r * 0.5f, c.y + r * 0.9f)
        }
        close()
    }
    glow(c, r * 2.2f, Color(0xFFB8FFE8), 0.18f * alpha)
    drawPath(p, tint, alpha = 0.88f * alpha)
    drawOval(Color(0xFF1A1030), topLeft = Offset(c.x - r * 0.45f, c.y - r * 0.45f), size = Size(r * 0.28f, r * 0.42f), alpha = alpha)
    drawOval(Color(0xFF1A1030), topLeft = Offset(c.x + r * 0.17f, c.y - r * 0.45f), size = Size(r * 0.28f, r * 0.42f), alpha = alpha)
    drawOval(Color(0xFF1A1030), topLeft = Offset(c.x - r * 0.12f, c.y + r * 0.08f), size = Size(r * 0.24f, r * 0.3f + sin(t * 3f) * r * 0.06f), alpha = alpha * 0.85f)
}

/** A clay diya with its flame. */
internal fun DrawScope.diya(c: Offset, r: Float, flicker: Float, alpha: Float) {
    val bowl = Path().apply {
        moveTo(c.x - r, c.y - r * 0.12f)
        quadraticTo(c.x, c.y + r * 0.9f, c.x + r, c.y - r * 0.12f)
        quadraticTo(c.x + r * 1.25f, c.y - r * 0.35f, c.x + r * 1.15f, c.y - r * 0.05f)
        close()
    }
    drawPath(bowl, Brush.verticalGradient(listOf(Color(0xFFE0762A), Color(0xFF8A3A12)), startY = c.y - r * 0.3f, endY = c.y + r * 0.5f), alpha = alpha)
    drawOval(Color(0xFFFFC24A), topLeft = Offset(c.x - r, c.y - r * 0.24f), size = Size(r * 2f, r * 0.24f), alpha = alpha * 0.9f)
    for (i in -2..2) drawCircle(Color(0xFFFFE08A), radius = r * 0.06f, center = Offset(c.x + i * r * 0.32f, c.y + r * 0.2f), alpha = alpha * 0.8f)
    flame(Offset(c.x + r * 0.95f, c.y - r * 0.2f), r * 1.1f, flicker, alpha)
}

/** A rangoli mandala: rings of petals in [colors], blooming open with [open] 0..1. */
internal fun DrawScope.rangoli(c: Offset, r: Float, spin: Float, open: Float, colors: List<Color>, alpha: Float) {
    val rings = 4
    for (ring in rings - 1 downTo 0) {
        val rr = r * (0.3f + ring * 0.24f) * open
        val petals = 8 + ring * 4
        val col = colors[ring.mod(colors.size)]
        rotate(spin * (if (ring % 2 == 0) 1f else -1f) + ring * 11f, pivot = c) {
            for (i in 0 until petals) {
                val a = i * TAU / petals
                val tip = c + Offset(cos(a), sin(a)) * rr
                val side = TAU / petals * 0.42f
                val p = Path().apply {
                    moveTo(c.x + cos(a - side) * rr * 0.55f, c.y + sin(a - side) * rr * 0.55f)
                    quadraticTo(c.x + cos(a) * rr * 0.7f, c.y + sin(a) * rr * 0.7f, tip.x, tip.y)
                    quadraticTo(c.x + cos(a) * rr * 0.7f, c.y + sin(a) * rr * 0.7f, c.x + cos(a + side) * rr * 0.55f, c.y + sin(a + side) * rr * 0.55f)
                    close()
                }
                drawPath(p, col, alpha = alpha * 0.9f)
                drawCircle(Color.White, radius = r * 0.025f, center = tip, alpha = alpha * 0.8f)
            }
        }
    }
    drawCircle(colors.last(), radius = r * 0.16f * open, center = c, alpha = alpha)
    drawCircle(Color(0xFFFFE08A), radius = r * 0.08f * open, center = c, alpha = alpha)
}

/** A round red paper lantern with gold caps and a tassel; [glowK] lights it from inside. */
internal fun DrawScope.redLantern(top: Offset, r: Float, sway: Float, glowK: Float, alpha: Float, mark: String? = null) {
    rotate(sway, pivot = top) {
        val c = Offset(top.x, top.y + r * 1.25f)
        drawLine(Color(0xFFFFC23D), top, Offset(top.x, c.y - r), strokeWidth = r * 0.06f, alpha = alpha)
        glow(c, r * 2.2f, Color(0xFFFF5A2E), 0.35f * glowK * alpha)
        drawOval(
            radialBrush(listOf(Color(0xFFFF6B4A), Color(0xFFD0141E), Color(0xFF7A0A10)), center = c - Offset(r * 0.2f, r * 0.2f), radius = r * 1.3f),
            topLeft = c - Offset(r * 1.1f, r * 0.9f), size = Size(r * 2.2f, r * 1.8f), alpha = alpha,
        )
        for (i in -2..2) {
            drawArc(Color(0xFFFFC23D), -90f, 180f, false, topLeft = Offset(c.x - abs(i) * r * 0.0f - r * 0.22f * abs(i), c.y - r * 0.9f), size = Size(r * 0.44f * abs(i) + 0.1f, r * 1.8f), style = Stroke(r * 0.03f), alpha = alpha * 0.5f)
        }
        drawRoundRect(Color(0xFFFFC23D), topLeft = Offset(c.x - r * 0.5f, c.y - r * 1.02f), size = Size(r, r * 0.2f), cornerRadius = CornerRadius(r * 0.06f), alpha = alpha)
        drawRoundRect(Color(0xFFFFC23D), topLeft = Offset(c.x - r * 0.5f, c.y + r * 0.82f), size = Size(r, r * 0.2f), cornerRadius = CornerRadius(r * 0.06f), alpha = alpha)
        for (i in -2..2) drawLine(Color(0xFFFF3B2F), Offset(c.x + i * r * 0.07f, c.y + r * 1.02f), Offset(c.x + i * r * 0.09f, c.y + r * 1.7f), strokeWidth = r * 0.05f, alpha = alpha)
        drawCircle(Color(0xFFFFC23D), radius = r * 0.1f, center = Offset(c.x, c.y + r * 1.05f), alpha = alpha)
        mark?.let { artText(it, c, r * 0.95f, Color(0xFFFFD86B), alpha * 0.9f) }
    }
}

/** A paper sky lantern, glowing and rising. */
internal fun DrawScope.skyLantern(c: Offset, r: Float, flicker: Float, alpha: Float, warm: Color = Color(0xFFFFB040)) {
    glow(c, r * 3.2f, warm, 0.28f * alpha * (0.85f + 0.15f * sin(flicker * 9f)))
    val p = Path().apply {
        moveTo(c.x - r * 0.75f, c.y - r)
        lineTo(c.x + r * 0.75f, c.y - r)
        lineTo(c.x + r * 0.55f, c.y + r)
        lineTo(c.x - r * 0.55f, c.y + r)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFE8B0), warm, Color(0xFFE0601A)), startY = c.y - r, endY = c.y + r), alpha = alpha)
    drawCircle(Color(0xFFFFF6D0), radius = r * 0.22f, center = Offset(c.x, c.y + r * 0.85f), alpha = alpha)
}

/** A candle with a flame, [lit] or not. */
internal fun DrawScope.candle(base: Offset, w: Float, h: Float, color: Color, lit: Boolean, flicker: Float, alpha: Float) {
    drawRoundRect(
        Brush.horizontalGradient(listOf(color.copy(alpha = 1f), lerpC(color, Color.White, 0.35f), color), startX = base.x - w / 2f, endX = base.x + w / 2f),
        topLeft = Offset(base.x - w / 2f, base.y - h), size = Size(w, h), cornerRadius = CornerRadius(w * 0.2f), alpha = alpha,
    )
    drawLine(Color(0xFF2A2018), Offset(base.x, base.y - h), Offset(base.x, base.y - h - w * 0.5f), strokeWidth = w * 0.12f, alpha = alpha)
    if (lit) flame(Offset(base.x, base.y - h - w * 0.3f), w * 2.2f, flicker, alpha)
}

/** A nine-branched menorah; [lit] candles light from right to left, the raised shamash always lit. */
internal fun DrawScope.menorah(c: Offset, width: Float, lit: Int, t: Float, alpha: Float) {
    val gold = Brush.verticalGradient(listOf(Color(0xFFFFF0B8), Color(0xFFD8A63A), Color(0xFF8A6418)), startY = c.y - width * 0.4f, endY = c.y + width * 0.2f)
    val stroke = width * 0.022f
    val cupY = c.y - width * 0.32f
    for (i in 0 until 9) {
        val x = c.x + (i - 4) * width * 0.11f
        val shamash = i == 4
        val y = if (shamash) cupY - width * 0.07f else cupY
        if (!shamash) {
            val p = Path().apply {
                moveTo(x, y)
                quadraticTo(x, c.y, c.x, c.y)
            }
            drawPath(p, gold, alpha = alpha, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        drawRoundRect(gold, topLeft = Offset(x - width * 0.025f, y - width * 0.02f), size = Size(width * 0.05f, width * 0.03f), cornerRadius = CornerRadius(width * 0.01f), alpha = alpha)
        // Night candles light right to left, one more each night.
        val order = if (i < 4) 4 - i + 4 else 8 - i
        val on = shamash || order <= lit
        candle(Offset(x, y - width * 0.02f), width * 0.032f, width * 0.1f, Color(0xFFDCE8FF), on, t + i * 1.7f, alpha)
    }
    drawLine(Color(0xFFD8A63A), Offset(c.x, cupY - width * 0.07f), Offset(c.x, c.y + width * 0.12f), strokeWidth = stroke * 1.3f, alpha = alpha)
    drawPath(Path().apply { moveTo(c.x - width * 0.12f, c.y + width * 0.16f); lineTo(c.x + width * 0.12f, c.y + width * 0.16f); lineTo(c.x + width * 0.05f, c.y + width * 0.1f); lineTo(c.x - width * 0.05f, c.y + width * 0.1f); close() }, gold, alpha = alpha)
}

/** A kinara: seven candles, three red, a black one in the middle and three green; [lit] from the center out. */
internal fun DrawScope.kinara(c: Offset, width: Float, lit: Int, t: Float, alpha: Float) {
    val wood = Brush.verticalGradient(listOf(Color(0xFF8A5228), Color(0xFF4A2810)), startY = c.y - width * 0.06f, endY = c.y + width * 0.08f)
    val base = Path().apply {
        moveTo(c.x - width * 0.46f, c.y - width * 0.05f)
        lineTo(c.x + width * 0.46f, c.y - width * 0.05f)
        lineTo(c.x + width * 0.36f, c.y + width * 0.08f)
        lineTo(c.x - width * 0.36f, c.y + width * 0.08f)
        close()
    }
    drawPath(base, wood, alpha = alpha)
    for (i in 0 until 7) drawCircle(KenteColors[i % 4], radius = width * 0.012f, center = Offset(c.x + (i - 3) * width * 0.11f, c.y + width * 0.015f), alpha = alpha)
    for (i in 0 until 7) {
        val x = c.x + (i - 3) * width * 0.13f
        val color = when {
            i < 3 -> Color(0xFFD0202A)
            i == 3 -> Color(0xFF1A1A1A)
            else -> Color(0xFF1E9E48)
        }
        // The center candle first, then outward, alternating red and green.
        val order = when (i) {
            3 -> 1
            2 -> 2
            4 -> 3
            1 -> 4
            5 -> 5
            0 -> 6
            else -> 7
        }
        val h = width * (0.2f - abs(i - 3) * 0.008f)
        candle(Offset(x, c.y - width * 0.05f), width * 0.05f, h, color, order <= lit, t + i * 2.3f, alpha)
    }
}

/** A spinning dreidel; [spin] turns it, [letter] picks the face. */
internal fun DrawScope.dreidel(c: Offset, r: Float, spin: Float, tilt: Float, letter: Int, alpha: Float, color: Color = Color(0xFF4FA8FF)) {
    rotate(tilt, pivot = c) {
        val squash = 0.55f + 0.45f * abs(cos(spin))
        drawLine(Color(0xFFD8E6FF), Offset(c.x, c.y - r * 1.5f), Offset(c.x, c.y - r * 0.8f), strokeWidth = r * 0.22f, cap = StrokeCap.Round, alpha = alpha)
        val body = Path().apply {
            moveTo(c.x - r * 0.8f * squash, c.y - r * 0.85f)
            lineTo(c.x + r * 0.8f * squash, c.y - r * 0.85f)
            lineTo(c.x + r * 0.8f * squash, c.y + r * 0.25f)
            lineTo(c.x, c.y + r * 1.15f)
            lineTo(c.x - r * 0.8f * squash, c.y + r * 0.25f)
            close()
        }
        drawPath(body, Brush.horizontalGradient(listOf(lerpC(color, Color.Black, 0.35f), lerpC(color, Color.White, 0.35f), color), startX = c.x - r, endX = c.x + r), alpha = alpha)
        drawPath(body, Color(0xFFD8E6FF), alpha = alpha * 0.8f, style = Stroke(r * 0.06f, join = StrokeJoin.Round))
        scale(squash, 1f, pivot = c) { artText(DreidelLetters[((letter % 4) + 4) % 4], Offset(c.x, c.y - r * 0.28f), r * 0.85f, Color.White, alpha) }
    }
}

/** A gold chocolate coin, turning edge-on with [spin]. */
internal fun DrawScope.gelt(c: Offset, r: Float, spin: Float, alpha: Float) {
    val sx = 0.15f + 0.85f * abs(cos(spin))
    scale(sx, 1f, pivot = c) {
        drawCircle(radialBrush(listOf(Color(0xFFFFF2A8), Color(0xFFE8B030), Color(0xFF9A6A10)), center = c - Offset(r * 0.3f, r * 0.3f), radius = r * 1.5f), radius = r, center = c, alpha = alpha)
        drawCircle(Color(0xFFFFF2A8), radius = r * 0.72f, center = c, alpha = alpha * 0.6f, style = Stroke(r * 0.08f))
    }
}

/** A wrapped present; [open] 0..1 lifts the lid. */
internal fun DrawScope.gift(c: Offset, r: Float, open: Float, box: Color, ribbon: Color, alpha: Float) {
    drawRoundRect(box, topLeft = Offset(c.x - r, c.y - r * 0.6f), size = Size(r * 2f, r * 1.6f), cornerRadius = CornerRadius(r * 0.12f), alpha = alpha)
    drawRect(ribbon, topLeft = Offset(c.x - r * 0.16f, c.y - r * 0.6f), size = Size(r * 0.32f, r * 1.6f), alpha = alpha)
    val lidY = c.y - r * 0.85f - open * r * 1.2f
    rotate(open * -24f, pivot = Offset(c.x - r, lidY)) {
        drawRoundRect(lerpC(box, Color.White, 0.15f), topLeft = Offset(c.x - r * 1.12f, lidY), size = Size(r * 2.24f, r * 0.42f), cornerRadius = CornerRadius(r * 0.1f), alpha = alpha)
        drawRect(ribbon, topLeft = Offset(c.x - r * 0.16f, lidY), size = Size(r * 0.32f, r * 0.42f), alpha = alpha)
        drawOval(ribbon, topLeft = Offset(c.x - r * 0.62f, lidY - r * 0.36f), size = Size(r * 0.6f, r * 0.42f), alpha = alpha, style = Stroke(r * 0.14f))
        drawOval(ribbon, topLeft = Offset(c.x + r * 0.02f, lidY - r * 0.36f), size = Size(r * 0.6f, r * 0.42f), alpha = alpha, style = Stroke(r * 0.14f))
    }
}

/** A shiny bauble. */
internal fun DrawScope.ornament(c: Offset, r: Float, color: Color, alpha: Float) {
    drawRoundRect(Color(0xFFE8C46A), topLeft = Offset(c.x - r * 0.25f, c.y - r * 1.2f), size = Size(r * 0.5f, r * 0.3f), cornerRadius = CornerRadius(r * 0.06f), alpha = alpha)
    drawCircle(radialBrush(listOf(lerpC(color, Color.White, 0.6f), color, lerpC(color, Color.Black, 0.45f)), center = c - Offset(r * 0.35f, r * 0.35f), radius = r * 1.5f), radius = r, center = c, alpha = alpha)
    drawCircle(Color.White, radius = r * 0.18f, center = c - Offset(r * 0.4f, r * 0.4f), alpha = alpha * 0.8f)
}

/** A lipstick kiss mark. */
internal fun DrawScope.kiss(c: Offset, r: Float, color: Color, alpha: Float) {
    val upper = Path().apply {
        moveTo(c.x - r, c.y)
        cubicTo(c.x - r * 0.7f, c.y - r * 0.7f, c.x - r * 0.25f, c.y - r * 0.75f, c.x, c.y - r * 0.3f)
        cubicTo(c.x + r * 0.25f, c.y - r * 0.75f, c.x + r * 0.7f, c.y - r * 0.7f, c.x + r, c.y)
        quadraticTo(c.x, c.y - r * 0.12f, c.x - r, c.y)
        close()
    }
    val lower = Path().apply {
        moveTo(c.x - r, c.y + r * 0.06f)
        quadraticTo(c.x, c.y + r * 0.02f, c.x + r, c.y + r * 0.06f)
        cubicTo(c.x + r * 0.6f, c.y + r * 0.8f, c.x - r * 0.6f, c.y + r * 0.8f, c.x - r, c.y + r * 0.06f)
        close()
    }
    drawPath(upper, color, alpha = alpha * 0.9f)
    drawPath(lower, color, alpha = alpha * 0.9f)
    for (i in -3..3) {
        drawLine(lerpC(color, Color.Black, 0.3f), Offset(c.x + i * r * 0.22f, c.y + r * 0.12f), Offset(c.x + i * r * 0.2f, c.y + r * 0.42f), strokeWidth = r * 0.03f, alpha = alpha * 0.45f)
    }
}

/** A chalky conversation heart with a word on it. */
internal fun DrawScope.candyHeart(c: Offset, r: Float, color: Color, word: String, alpha: Float, into: Path = Path()) {
    drawPath(heartOf(c, r, into), color, alpha = alpha)
    drawPath(heartOf(c, r, into), lerpC(color, Color.White, 0.5f), alpha = alpha * 0.6f, style = Stroke(r * 0.08f))
    artText(word, Offset(c.x, c.y - r * 0.12f), r * 0.36f, Color(0xFFE0306A), alpha)
}

/** A red firecracker with a gold band and a fizzing fuse. */
internal fun DrawScope.firecracker(c: Offset, r: Float, fizz: Float, alpha: Float) {
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF8A0A10), Color(0xFFFF3B2F), Color(0xFF8A0A10)), startX = c.x - r * 0.4f, endX = c.x + r * 0.4f), topLeft = Offset(c.x - r * 0.4f, c.y - r), size = Size(r * 0.8f, r * 2f), cornerRadius = CornerRadius(r * 0.12f), alpha = alpha)
    drawRect(Color(0xFFFFC23D), topLeft = Offset(c.x - r * 0.4f, c.y - r * 0.15f), size = Size(r * 0.8f, r * 0.3f), alpha = alpha)
    drawLine(Color(0xFF5A3A18), Offset(c.x, c.y - r), Offset(c.x + r * 0.2f, c.y - r * 1.5f), strokeWidth = r * 0.1f, alpha = alpha)
    glow(Offset(c.x + r * 0.2f, c.y - r * 1.5f), r * 0.8f, Color(0xFFFFE27A), 0.8f * alpha * (0.6f + 0.4f * sin(fizz * 30f)))
}

/** A band of kente weave from [a] to [b], [w] wide, in blocks of gold, green, red and black. */
internal fun DrawScope.kenteBand(a: Offset, b: Offset, w: Float, shift: Float, alpha: Float) {
    val len = (b - a).getDistance()
    if (len < 1f || !len.isFinite() || w < 1f) return
    val ang = kotlin.math.atan2(b.y - a.y, b.x - a.x) * 180f / PI.toFloat()
    withTransform({ rotate(ang, pivot = a) }) {
        val block = w * 0.9f
        var x = -((shift % 1f + 1f) % 1f) * block * 4f
        var i = 0
        while (x < len) {
            val x0 = maxOf(x, 0f)
            val x1 = minOf(x + block, len)
            if (x1 > x0) {
                val col = KenteColors[i % 4]
                drawRect(col, topLeft = Offset(a.x + x0, a.y - w / 2f), size = Size(x1 - x0, w), alpha = alpha)
                // Woven detail: thin stripes across each block.
                if (i % 2 == 0) {
                    drawRect(KenteColors[(i + 1) % 4], topLeft = Offset(a.x + x0, a.y - w * 0.12f), size = Size(x1 - x0, w * 0.24f), alpha = alpha * 0.9f)
                } else {
                    for (k in 0..2) drawRect(KenteColors[(i + 2) % 4], topLeft = Offset(a.x + x0 + (x1 - x0) * (0.2f + k * 0.3f), a.y - w / 2f), size = Size((x1 - x0) * 0.08f, w), alpha = alpha * 0.8f)
                }
            }
            x += block
            i++
        }
    }
}

/** A dragon's head facing along [angle] (radians), with whiskers and a mane. */
internal fun DrawScope.dragonHead(c: Offset, r: Float, angle: Float, t: Float, alpha: Float) {
    withTransform({ rotate(angle * 180f / PI.toFloat(), pivot = c) }) {
        // Mane.
        for (i in 0 until 7) {
            val a = PI.toFloat() * (0.55f + i * 0.15f)
            val tip = c + Offset(cos(a), sin(a)) * r * (1.5f + 0.2f * sin(t * 8f + i))
            drawLine(Color(0xFFFFC23D), c, tip, strokeWidth = r * 0.28f, cap = StrokeCap.Round, alpha = alpha)
        }
        val head = Path().apply {
            moveTo(c.x - r * 0.8f, c.y - r * 0.7f)
            quadraticTo(c.x + r * 0.6f, c.y - r * 0.9f, c.x + r * 1.5f, c.y - r * 0.25f)
            lineTo(c.x + r * 1.55f, c.y + r * 0.15f)
            quadraticTo(c.x + r * 0.6f, c.y + r * (0.45f + 0.15f * sin(t * 6f)), c.x + r * 1.3f, c.y + r * 0.55f)
            quadraticTo(c.x + r * 0.2f, c.y + r * 0.95f, c.x - r * 0.8f, c.y + r * 0.6f)
            close()
        }
        drawPath(head, Brush.verticalGradient(listOf(Color(0xFFFF5A3D), Color(0xFFC0101A)), startY = c.y - r, endY = c.y + r), alpha = alpha)
        drawPath(head, Color(0xFFFFC23D), alpha = alpha, style = Stroke(r * 0.08f, join = StrokeJoin.Round))
        // Horns, eye and whiskers.
        drawLine(Color(0xFFFFE08A), Offset(c.x - r * 0.2f, c.y - r * 0.75f), Offset(c.x - r * 0.9f, c.y - r * 1.5f), strokeWidth = r * 0.14f, cap = StrokeCap.Round, alpha = alpha)
        drawCircle(Color.White, radius = r * 0.2f, center = Offset(c.x + r * 0.45f, c.y - r * 0.35f), alpha = alpha)
        drawCircle(Color.Black, radius = r * 0.1f, center = Offset(c.x + r * 0.5f, c.y - r * 0.35f), alpha = alpha)
        for (s in listOf(-1f, 1f)) {
            val w = Path().apply {
                moveTo(c.x + r * 1.3f, c.y + s * r * 0.05f)
                quadraticTo(c.x + r * 1.9f, c.y + s * r * (0.6f + 0.3f * sin(t * 4f + s)), c.x + r * 2.4f, c.y + s * r * 0.2f)
            }
            drawPath(w, Color(0xFFFFC23D), alpha = alpha, style = Stroke(r * 0.06f, cap = StrokeCap.Round))
        }
    }
}

/** One scaled segment of a dragon's body. */
internal fun DrawScope.dragonScale(c: Offset, r: Float, i: Int, alpha: Float) {
    drawCircle(if (i % 2 == 0) Color(0xFFE0262B) else Color(0xFFFF4A2E), radius = r, center = c, alpha = alpha)
    drawArc(Color(0xFFFFC23D), 200f, 140f, false, topLeft = c - Offset(r * 0.7f, r * 0.7f), size = Size(r * 1.4f, r * 1.4f), style = Stroke(r * 0.18f), alpha = alpha)
    if (i % 3 == 0) drawCircle(Color(0xFFFFE08A), radius = r * 0.22f, center = c + Offset(0f, -r * 0.8f), alpha = alpha)
}

/** A firework burst at [c], [k] 0..1 through its life. */
internal fun DrawScope.firework(c: Offset, r: Float, k: Float, color: Color, alpha: Float, rays: Int = 16) {
    if (k < 0f || k > 1f) return
    val ease = 1f - (1f - k) * (1f - k)
    val fade = (1f - k) * (1f - k)
    glow(c, r * 1.2f * ease, color, 0.3f * fade * alpha)
    for (i in 0 until rays) {
        val a = i * TAU / rays
        val dir = Offset(cos(a), sin(a))
        val tip = c + dir * r * ease + Offset(0f, r * 0.25f * k * k)
        val tail = c + dir * r * ease * 0.55f + Offset(0f, r * 0.15f * k * k)
        drawLine(color, tail, tip, strokeWidth = r * 0.04f, cap = StrokeCap.Round, alpha = fade * alpha)
        drawCircle(Color.White, radius = r * 0.03f, center = tip, alpha = fade * alpha)
    }
}

/** A snowy Christmas tree with lights twinkling over [t]. */
internal fun DrawScope.xmasTree(base: Offset, h: Float, t: Float, alpha: Float) {
    val w = h * 0.62f
    for (tier in 0 until 4) {
        val top = base.y - h * (0.28f + tier * 0.22f)
        val bot = base.y - h * (0.04f + tier * 0.2f)
        val half = w * (0.5f - tier * 0.1f)
        val p = Path().apply {
            moveTo(base.x, top - h * 0.12f)
            lineTo(base.x + half, bot)
            quadraticTo(base.x, bot + h * 0.05f, base.x - half, bot)
            close()
        }
        drawPath(p, Brush.verticalGradient(listOf(Color(0xFF1E8A4A), Color(0xFF0B4A2A)), startY = top, endY = bot), alpha = alpha)
        drawPath(Path().apply { moveTo(base.x - half * 0.9f, bot - h * 0.015f); quadraticTo(base.x, bot + h * 0.035f, base.x + half * 0.9f, bot - h * 0.015f) }, Color.White, alpha = alpha * 0.7f, style = Stroke(h * 0.012f, cap = StrokeCap.Round))
    }
    drawRect(Color(0xFF5A3418), topLeft = Offset(base.x - w * 0.06f, base.y - h * 0.05f), size = Size(w * 0.12f, h * 0.08f), alpha = alpha)
    // Lights on a spiral.
    for (i in 0 until 26) {
        val f = i / 26f
        val y = base.y - h * (0.08f + f * 0.82f)
        val half = w * 0.48f * (1f - f * 0.9f)
        val x = base.x + sin(f * 19f) * half
        val c = XmasLights[i.mod(XmasLights.size)]
        val on = 0.4f + 0.6f * (0.5f + 0.5f * sin(t * 3f + i * 2.1f))
        glow(Offset(x, y), h * 0.04f, c, 0.6f * on * alpha)
        drawCircle(c, radius = h * 0.011f, center = Offset(x, y), alpha = on * alpha)
    }
    // The star.
    val sc = Offset(base.x, base.y - h * 1.02f)
    glow(sc, h * 0.16f, Color(0xFFFFE27A), (0.5f + 0.2f * sin(t * 2f)) * alpha)
    val star = Path().apply {
        for (i in 0 until 10) {
            val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
            val rr = if (i % 2 == 0) h * 0.06f else h * 0.025f
            val pt = sc + Offset(cos(a), sin(a)) * rr
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }
    drawPath(star, Color(0xFFFFE27A), alpha = alpha)
}

internal fun lerpC(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

