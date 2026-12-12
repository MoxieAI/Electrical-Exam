package com.aether.launcher.ui.keyboard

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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The keyboard's own line icons, drawn to fill the space they're given.

private fun DrawScope.line(r: Float) = Stroke(r * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** A cog: a ring with eight teeth. */
internal fun DrawScope.drawGear(color: Color) {
    val c = center
    val r = size.minDimension / 2f
    // A cog in outline: eight square teeth around a ring, and the hole in the middle.
    val path = Path()
    val step = PI.toFloat() / 4f
    for (i in 0 until 8) {
        val a = i * step
        val points = listOf(a - 0.24f to 0.7f, a - 0.15f to 0.95f, a + 0.15f to 0.95f, a + 0.24f to 0.7f, a + step / 2f to 0.7f)
        points.forEachIndexed { k, (angle, reach) ->
            val p = c + Offset(cos(angle), sin(angle)) * (r * reach)
            if (i == 0 && k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
    }
    path.close()
    val s = Stroke(r * 0.15f, join = StrokeJoin.Round)
    drawPath(path, color, style = s)
    drawCircle(color, radius = r * 0.28f, center = c, style = s)
}

/** A globe: the usual "switch keyboard" sign. */
internal fun DrawScope.drawGlobe(color: Color) {
    val r = size.minDimension / 2f
    val s = Stroke(r * 0.16f)
    drawCircle(color, radius = r * 0.9f, style = s)
    drawOval(color, topLeft = Offset(center.x - r * 0.4f, center.y - r * 0.9f), size = Size(r * 0.8f, r * 1.8f), style = s)
    drawLine(color, Offset(center.x - r * 0.9f, center.y), Offset(center.x + r * 0.9f, center.y), strokeWidth = s.width)
}

/** Four rounded squares: every tool. */
internal fun DrawScope.drawTiles(color: Color) {
    val s = size.minDimension
    val k = s * 0.42f
    val gap = s - 2f * k
    for (i in 0 until 4) {
        val x = (i % 2) * (k + gap)
        val y = (i / 2) * (k + gap)
        drawRoundRect(color, Offset(x, y), Size(k, k), CornerRadius(k * 0.3f))
    }
}

/** A smiling face, [across] wide, from the top left. */
internal fun DrawScope.drawSmiley(color: Color, across: Float = size.minDimension) {
    val r = across / 2f
    val c = Offset(r, r)
    drawCircle(color, radius = r * 0.88f, center = c, style = line(r))
    drawCircle(color, radius = r * 0.11f, center = c + Offset(-r * 0.32f, -r * 0.2f))
    drawCircle(color, radius = r * 0.11f, center = c + Offset(r * 0.32f, -r * 0.2f))
    drawArc(color, 25f, 130f, false, topLeft = c - Offset(r * 0.48f, r * 0.42f), size = Size(r * 0.96f, r * 0.9f), style = line(r))
}

/** A sticker: a square with its corner peeling, and a smile. */
internal fun DrawScope.drawStickerIcon(color: Color) {
    val r = size.minDimension / 2f
    val w = size.minDimension
    val p = Path().apply {
        moveTo(w * 0.1f, w * 0.22f)
        quadraticTo(w * 0.1f, w * 0.1f, w * 0.22f, w * 0.1f)
        lineTo(w * 0.78f, w * 0.1f)
        quadraticTo(w * 0.9f, w * 0.1f, w * 0.9f, w * 0.22f)
        lineTo(w * 0.9f, w * 0.6f)
        lineTo(w * 0.6f, w * 0.9f)
        lineTo(w * 0.22f, w * 0.9f)
        quadraticTo(w * 0.1f, w * 0.9f, w * 0.1f, w * 0.78f)
        close()
    }
    drawPath(p, color, style = line(r))
    val fold = Path().apply {
        moveTo(w * 0.9f, w * 0.6f)
        lineTo(w * 0.66f, w * 0.6f)
        quadraticTo(w * 0.6f, w * 0.6f, w * 0.6f, w * 0.66f)
        lineTo(w * 0.6f, w * 0.9f)
    }
    drawPath(fold, color, style = line(r))
    drawCircle(color, radius = r * 0.08f, center = Offset(w * 0.37f, w * 0.38f))
    drawCircle(color, radius = r * 0.08f, center = Offset(w * 0.63f, w * 0.38f))
    drawArc(color, 20f, 140f, false, topLeft = Offset(w * 0.32f, w * 0.38f), size = Size(w * 0.36f, w * 0.24f), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
}

/** A clipboard with lines on it. */
internal fun DrawScope.drawClipboard(color: Color) {
    val w = size.minDimension
    val r = w / 2f
    drawRoundRect(color, Offset(w * 0.18f, w * 0.14f), Size(w * 0.64f, w * 0.8f), CornerRadius(w * 0.08f), style = line(r))
    drawRoundRect(color, Offset(w * 0.34f, w * 0.06f), Size(w * 0.32f, w * 0.16f), CornerRadius(w * 0.05f))
    for (i in 0 until 3) {
        val y = w * (0.42f + i * 0.15f)
        drawLine(color, Offset(w * 0.32f, y), Offset(w * (if (i == 2) 0.56f else 0.68f), y), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
    }
}

/** A microphone. */
internal fun DrawScope.drawMic(color: Color) {
    val w = size.minDimension
    val r = w / 2f
    drawRoundRect(color, Offset(w * 0.36f, w * 0.06f), Size(w * 0.28f, w * 0.52f), CornerRadius(w * 0.14f))
    drawArc(color, 0f, 180f, false, topLeft = Offset(w * 0.22f, w * 0.26f), size = Size(w * 0.56f, w * 0.5f), style = line(r))
    drawLine(color, Offset(w * 0.5f, w * 0.76f), Offset(w * 0.5f, w * 0.92f), strokeWidth = r * 0.15f, cap = StrokeCap.Round)
}

/** A magnifying glass. */
internal fun DrawScope.drawSearch(color: Color) {
    val w = size.minDimension
    val r = w / 2f
    drawCircle(color, radius = w * 0.3f, center = Offset(w * 0.42f, w * 0.42f), style = line(r))
    drawLine(color, Offset(w * 0.64f, w * 0.64f), Offset(w * 0.9f, w * 0.9f), strokeWidth = r * 0.17f, cap = StrokeCap.Round)
}

/** An arrow pointing back (left). */
internal fun DrawScope.drawBack(color: Color) {
    val w = size.minDimension
    val r = w / 2f
    drawLine(color, Offset(w * 0.15f, w * 0.5f), Offset(w * 0.85f, w * 0.5f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    val p = Path().apply {
        moveTo(w * 0.45f, w * 0.18f)
        lineTo(w * 0.15f, w * 0.5f)
        lineTo(w * 0.45f, w * 0.82f)
    }
    drawPath(p, color, style = Stroke(r * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A clock: recently used. */
internal fun DrawScope.drawClock(color: Color) {
    val r = size.minDimension / 2f
    val c = center
    drawCircle(color, radius = r * 0.88f, center = c)
    drawLine(Color.Black.copy(alpha = 0.7f), c, c - Offset(0f, r * 0.55f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
    drawLine(Color.Black.copy(alpha = 0.7f), c, c + Offset(r * 0.4f, 0f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
}

/** A padlock: private typing. */
internal fun DrawScope.drawLock(color: Color) {
    val w = size.minDimension
    val r = w / 2f
    drawRoundRect(color, Offset(w * 0.2f, w * 0.44f), Size(w * 0.6f, w * 0.46f), CornerRadius(w * 0.08f))
    drawArc(color, 180f, 180f, false, topLeft = Offset(w * 0.3f, w * 0.12f), size = Size(w * 0.4f, w * 0.6f), style = line(r))
}

/** An x: close. */
internal fun DrawScope.drawClose(color: Color) {
    val w = size.minDimension
    drawLine(color, Offset(w * 0.2f, w * 0.2f), Offset(w * 0.8f, w * 0.8f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.8f, w * 0.2f), Offset(w * 0.2f, w * 0.8f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
}

/** A backspace sign: a tag pointing left with an x in it, centered on [c]. */
internal fun DrawScope.drawBackspace(c: Offset, brush: Brush, d: Float) {
    val w = 22f * d
    val h = 15f * d
    val l = c.x - w / 2f
    val t = c.y - h / 2f
    val tag = Path().apply {
        moveTo(l, c.y)
        lineTo(l + w * 0.3f, t)
        lineTo(l + w, t)
        lineTo(l + w, t + h)
        lineTo(l + w * 0.3f, t + h)
        close()
    }
    val stroke = Stroke(1.8f * d, join = StrokeJoin.Round, cap = StrokeCap.Round)
    drawPath(tag, brush, style = stroke)
    val x = l + w * 0.62f
    val k = h * 0.22f
    drawLine(brush, Offset(x - k, c.y - k), Offset(x + k, c.y + k), strokeWidth = 1.8f * d, cap = StrokeCap.Round)
    drawLine(brush, Offset(x + k, c.y - k), Offset(x - k, c.y + k), strokeWidth = 1.8f * d, cap = StrokeCap.Round)
}
