package com.aether.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class GlyphType {
    OPEN, STAR, STAR_OUTLINE, DOCK, UNDOCK, INFO, TRASH, SEARCH, GEAR, CLOSE, CHEVRON_UP, BOLT, SPARKLE, PAGES, SWIPE, SWIPE_OFF, BELL, LAYOUT, DROP,
    BACK, PLUS, WIFI, BLUETOOTH, TORCH, MOON, PLANE, VOLUME, MUTE, VIBRATE, SUN, LOCK, POWER, SCREENSHOT, RECENTS, HOME, LOCATION,
    ROTATE, PLAY, PAUSE, NEXT, PREV, SIGNAL, DATA, FONT, SHIELD, GRID, TIMER, BATTERY, NFC, HOTSPOT, CAST, ALARM, CAMERA, STORAGE,
    NIGHT_LIGHT, GRAYSCALE, BLOCK_ADS, BEDTIME, EDIT,
}

/** Small line icons drawn in code, so the app needs no icon library. */
@Composable
fun Glyph(type: GlyphType, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawGlyph(type, color) }
}

fun DrawScope.drawGlyph(type: GlyphType, color: Color) {
    val s = size.minDimension
    val sw = s * 0.09f
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float = sw) =
        drawLine(color, p(x0, y0), p(x1, y1), strokeWidth = width, cap = StrokeCap.Round)
    fun poly(vararg pts: Float, close: Boolean = false): Path = Path().apply {
        moveTo(pts[0] * s, pts[1] * s)
        var i = 2
        while (i < pts.size) {
            lineTo(pts[i] * s, pts[i + 1] * s)
            i += 2
        }
        if (close) close()
    }

    when (type) {
        GlyphType.OPEN -> {
            line(0.28f, 0.72f, 0.72f, 0.28f)
            drawPath(poly(0.40f, 0.28f, 0.72f, 0.28f, 0.72f, 0.60f), color, style = stroke)
        }
        GlyphType.STAR, GlyphType.STAR_OUTLINE -> {
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) 0.44f else 0.19f
                val a = -PI / 2 + i * PI / 5
                val x = (0.5f + r * cos(a).toFloat()) * s
                val y = (0.53f + r * sin(a).toFloat()) * s
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            if (type == GlyphType.STAR) drawPath(path, color) else drawPath(path, color, style = stroke)
        }
        GlyphType.DOCK, GlyphType.UNDOCK -> {
            drawRoundRect(color, topLeft = p(0.14f, 0.60f), size = Size(0.72f * s, 0.2f * s), cornerRadius = CornerRadius(0.08f * s), style = stroke)
            for (i in 0..2) drawCircle(color, radius = 0.06f * s, center = p(0.32f + i * 0.18f, 0.40f))
            if (type == GlyphType.UNDOCK) line(0.14f, 0.14f, 0.86f, 0.86f)
        }
        GlyphType.INFO -> {
            drawCircle(color, radius = 0.4f * s, center = p(0.5f, 0.5f), style = stroke)
            drawCircle(color, radius = 0.06f * s, center = p(0.5f, 0.31f))
            line(0.5f, 0.45f, 0.5f, 0.70f)
        }
        GlyphType.TRASH -> {
            line(0.2f, 0.28f, 0.8f, 0.28f)
            line(0.4f, 0.17f, 0.6f, 0.17f)
            drawPath(poly(0.27f, 0.36f, 0.32f, 0.84f, 0.68f, 0.84f, 0.73f, 0.36f), color, style = stroke)
            line(0.44f, 0.46f, 0.45f, 0.72f, sw * 0.8f)
            line(0.56f, 0.46f, 0.55f, 0.72f, sw * 0.8f)
        }
        GlyphType.SEARCH -> {
            drawCircle(color, radius = 0.27f * s, center = p(0.43f, 0.43f), style = stroke)
            line(0.63f, 0.63f, 0.84f, 0.84f)
        }
        GlyphType.GEAR -> {
            // A cog: eight square teeth around a ring, and the hole in the middle.
            val c = p(0.5f, 0.5f)
            val step = (PI / 4).toFloat()
            val cog = Path()
            for (i in 0 until 8) {
                val a = i * step
                listOf(a - 0.24f to 0.33f, a - 0.15f to 0.45f, a + 0.15f to 0.45f, a + 0.24f to 0.33f, a + step / 2f to 0.33f).forEachIndexed { k, (angle, reach) ->
                    val q = c + Offset(cos(angle), sin(angle)) * (reach * s)
                    if (i == 0 && k == 0) cog.moveTo(q.x, q.y) else cog.lineTo(q.x, q.y)
                }
            }
            cog.close()
            drawPath(cog, color, style = stroke)
            drawCircle(color, radius = 0.12f * s, center = c, style = stroke)
        }
        GlyphType.CLOSE -> {
            line(0.25f, 0.25f, 0.75f, 0.75f)
            line(0.75f, 0.25f, 0.25f, 0.75f)
        }
        GlyphType.CHEVRON_UP -> drawPath(poly(0.2f, 0.64f, 0.5f, 0.36f, 0.8f, 0.64f), color, style = stroke)
        GlyphType.BOLT -> drawPath(
            poly(0.58f, 0.06f, 0.2f, 0.56f, 0.47f, 0.56f, 0.4f, 0.94f, 0.8f, 0.42f, 0.53f, 0.42f, close = true),
            color,
        )
        GlyphType.SPARKLE -> {
            val path = Path().apply {
                moveTo(0.5f * s, 0.06f * s)
                cubicTo(0.55f * s, 0.38f * s, 0.62f * s, 0.45f * s, 0.94f * s, 0.5f * s)
                cubicTo(0.62f * s, 0.55f * s, 0.55f * s, 0.62f * s, 0.5f * s, 0.94f * s)
                cubicTo(0.45f * s, 0.62f * s, 0.38f * s, 0.55f * s, 0.06f * s, 0.5f * s)
                cubicTo(0.38f * s, 0.45f * s, 0.45f * s, 0.38f * s, 0.5f * s, 0.06f * s)
                close()
            }
            drawPath(path, color)
        }
        GlyphType.DROP -> {
            // A droplet over a little puddle.
            val drop = Path().apply {
                moveTo(0.5f * s, 0.08f * s)
                cubicTo(0.62f * s, 0.28f * s, 0.74f * s, 0.4f * s, 0.74f * s, 0.54f * s)
                cubicTo(0.74f * s, 0.68f * s, 0.63f * s, 0.76f * s, 0.5f * s, 0.76f * s)
                cubicTo(0.37f * s, 0.76f * s, 0.26f * s, 0.68f * s, 0.26f * s, 0.54f * s)
                cubicTo(0.26f * s, 0.4f * s, 0.38f * s, 0.28f * s, 0.5f * s, 0.08f * s)
                close()
            }
            drawPath(drop, color, style = stroke)
            drawLine(color, Offset(0.16f * s, 0.9f * s), Offset(0.84f * s, 0.9f * s), strokeWidth = sw, cap = StrokeCap.Round)
        }
        GlyphType.PAGES -> {
            // Two stacked pages and an arrow to the left.
            drawRoundRect(color, topLeft = p(0.40f, 0.18f), size = Size(0.42f * s, 0.56f * s), cornerRadius = CornerRadius(0.08f * s), style = stroke)
            drawPath(poly(0.30f, 0.30f, 0.30f, 0.84f, 0.66f, 0.84f), color, style = stroke)
            line(0.06f, 0.50f, 0.26f, 0.50f)
            drawPath(poly(0.14f, 0.42f, 0.06f, 0.50f, 0.14f, 0.58f), color, style = stroke)
        }
        GlyphType.SWIPE, GlyphType.SWIPE_OFF -> {
            // A fingertip and two chevrons pointing left.
            drawCircle(color, radius = 0.13f * s, center = p(0.72f, 0.5f), style = stroke)
            drawPath(poly(0.44f, 0.32f, 0.28f, 0.5f, 0.44f, 0.68f), color, style = stroke)
            drawPath(poly(0.26f, 0.32f, 0.10f, 0.5f, 0.26f, 0.68f), color, style = stroke)
            if (type == GlyphType.SWIPE_OFF) line(0.14f, 0.14f, 0.86f, 0.86f)
        }
        GlyphType.LAYOUT -> {
            // Cover flow: two covers turned away in perspective, one facing you in front.
            fun quad(x0: Float, y0: Float, x1: Float, y1: Float) = Path().apply {
                moveTo(x0 * s, y0 * s)
                lineTo(x1 * s, y1 * s)
                lineTo(x1 * s, (1f - y1) * s)
                lineTo(x0 * s, (1f - y0) * s)
                close()
            }
            drawPath(quad(0.04f, 0.30f, 0.30f, 0.20f), color, style = stroke)
            drawPath(quad(0.96f, 0.30f, 0.70f, 0.20f), color, style = stroke)
            drawRoundRect(color, topLeft = p(0.31f, 0.16f), size = Size(0.38f * s, 0.68f * s), cornerRadius = CornerRadius(0.06f * s))
        }
        GlyphType.BELL -> {
            drawPath(
                Path().apply {
                    moveTo(0.22f * s, 0.70f * s)
                    cubicTo(0.30f * s, 0.60f * s, 0.26f * s, 0.24f * s, 0.5f * s, 0.20f * s)
                    cubicTo(0.74f * s, 0.24f * s, 0.70f * s, 0.60f * s, 0.78f * s, 0.70f * s)
                    close()
                },
                color,
                style = stroke,
            )
            drawCircle(color, radius = 0.07f * s, center = p(0.5f, 0.80f))
        }
        GlyphType.BACK -> {
            line(0.62f, 0.20f, 0.32f, 0.50f)
            line(0.32f, 0.50f, 0.62f, 0.80f)
        }
        GlyphType.PLUS -> {
            line(0.5f, 0.2f, 0.5f, 0.8f)
            line(0.2f, 0.5f, 0.8f, 0.5f)
        }
        GlyphType.WIFI -> {
            for (i in 0..2) {
                val r = (0.16f + i * 0.16f) * s
                drawArc(color, 225f, 90f, false, topLeft = Offset(0.5f * s - r, 0.78f * s - r), size = Size(r * 2, r * 2), style = stroke)
            }
            drawCircle(color, radius = 0.06f * s, center = p(0.5f, 0.78f))
        }
        GlyphType.BLUETOOTH -> drawPath(poly(0.30f, 0.32f, 0.70f, 0.68f, 0.50f, 0.86f, 0.50f, 0.14f, 0.70f, 0.32f, 0.30f, 0.68f), color, style = stroke)
        GlyphType.TORCH -> {
            drawPath(poly(0.30f, 0.14f, 0.70f, 0.14f, 0.70f, 0.30f, 0.60f, 0.46f, 0.60f, 0.86f, 0.40f, 0.86f, 0.40f, 0.46f, 0.30f, 0.30f, close = true), color, style = stroke)
            line(0.5f, 0.56f, 0.5f, 0.64f)
        }
        GlyphType.MOON -> drawPath(
            Path().apply {
                moveTo(0.62f * s, 0.14f * s)
                cubicTo(0.20f * s, 0.16f * s, 0.14f * s, 0.80f * s, 0.56f * s, 0.86f * s)
                cubicTo(0.70f * s, 0.88f * s, 0.82f * s, 0.80f * s, 0.86f * s, 0.70f * s)
                cubicTo(0.56f * s, 0.74f * s, 0.40f * s, 0.40f * s, 0.62f * s, 0.14f * s)
                close()
            },
            color,
            style = stroke,
        )
        GlyphType.PLANE -> {
            line(0.5f, 0.12f, 0.5f, 0.84f)
            drawPath(poly(0.14f, 0.58f, 0.5f, 0.40f, 0.86f, 0.58f), color, style = stroke)
            drawPath(poly(0.36f, 0.86f, 0.5f, 0.78f, 0.64f, 0.86f), color, style = stroke)
        }
        GlyphType.VOLUME, GlyphType.MUTE -> {
            drawPath(poly(0.14f, 0.40f, 0.30f, 0.40f, 0.50f, 0.22f, 0.50f, 0.78f, 0.30f, 0.60f, 0.14f, 0.60f, close = true), color, style = stroke)
            if (type == GlyphType.VOLUME) {
                drawArc(color, -45f, 90f, false, topLeft = p(0.46f, 0.32f), size = Size(0.24f * s, 0.36f * s), style = stroke)
                drawArc(color, -50f, 100f, false, topLeft = p(0.44f, 0.18f), size = Size(0.42f * s, 0.64f * s), style = stroke)
            } else {
                line(0.62f, 0.38f, 0.86f, 0.62f)
                line(0.86f, 0.38f, 0.62f, 0.62f)
            }
        }
        GlyphType.VIBRATE -> {
            drawRoundRect(color, topLeft = p(0.34f, 0.18f), size = Size(0.32f * s, 0.64f * s), cornerRadius = CornerRadius(0.06f * s), style = stroke)
            line(0.20f, 0.36f, 0.20f, 0.64f)
            line(0.80f, 0.36f, 0.80f, 0.64f)
            line(0.08f, 0.42f, 0.08f, 0.58f)
            line(0.92f, 0.42f, 0.92f, 0.58f)
        }
        GlyphType.SUN -> {
            drawCircle(color, radius = 0.16f * s, center = p(0.5f, 0.5f), style = stroke)
            for (i in 0 until 8) {
                val a = i * PI / 4
                line(0.5f + 0.27f * cos(a).toFloat(), 0.5f + 0.27f * sin(a).toFloat(), 0.5f + 0.38f * cos(a).toFloat(), 0.5f + 0.38f * sin(a).toFloat())
            }
        }
        GlyphType.LOCK -> {
            drawRoundRect(color, topLeft = p(0.24f, 0.44f), size = Size(0.52f * s, 0.40f * s), cornerRadius = CornerRadius(0.07f * s), style = stroke)
            drawArc(color, 180f, 180f, false, topLeft = p(0.34f, 0.18f), size = Size(0.32f * s, 0.40f * s), style = stroke)
            line(0.34f, 0.38f, 0.34f, 0.44f)
            line(0.66f, 0.38f, 0.66f, 0.44f)
        }
        GlyphType.POWER -> {
            drawArc(color, -60f, 300f, false, topLeft = p(0.18f, 0.20f), size = Size(0.64f * s, 0.64f * s), style = stroke)
            line(0.5f, 0.12f, 0.5f, 0.46f)
        }
        GlyphType.SCREENSHOT -> {
            line(0.14f, 0.30f, 0.14f, 0.14f); line(0.14f, 0.14f, 0.30f, 0.14f)
            line(0.70f, 0.14f, 0.86f, 0.14f); line(0.86f, 0.14f, 0.86f, 0.30f)
            line(0.86f, 0.70f, 0.86f, 0.86f); line(0.86f, 0.86f, 0.70f, 0.86f)
            line(0.30f, 0.86f, 0.14f, 0.86f); line(0.14f, 0.86f, 0.14f, 0.70f)
            drawCircle(color, radius = 0.12f * s, center = p(0.5f, 0.5f), style = stroke)
        }
        GlyphType.RECENTS -> {
            drawRoundRect(color, topLeft = p(0.30f, 0.14f), size = Size(0.40f * s, 0.72f * s), cornerRadius = CornerRadius(0.06f * s), style = stroke)
            line(0.14f, 0.26f, 0.14f, 0.74f)
            line(0.86f, 0.26f, 0.86f, 0.74f)
        }
        GlyphType.HOME -> drawPath(poly(0.16f, 0.48f, 0.5f, 0.18f, 0.84f, 0.48f, 0.74f, 0.48f, 0.74f, 0.84f, 0.26f, 0.84f, 0.26f, 0.48f, close = true), color, style = stroke)
        GlyphType.LOCATION -> {
            drawPath(
                Path().apply {
                    moveTo(0.5f * s, 0.88f * s)
                    cubicTo(0.18f * s, 0.54f * s, 0.20f * s, 0.12f * s, 0.5f * s, 0.12f * s)
                    cubicTo(0.80f * s, 0.12f * s, 0.82f * s, 0.54f * s, 0.5f * s, 0.88f * s)
                    close()
                },
                color,
                style = stroke,
            )
            drawCircle(color, radius = 0.09f * s, center = p(0.5f, 0.40f), style = stroke)
        }
        GlyphType.ROTATE -> {
            drawArc(color, 200f, 280f, false, topLeft = p(0.18f, 0.18f), size = Size(0.64f * s, 0.64f * s), style = stroke)
            drawPath(poly(0.10f, 0.30f, 0.22f, 0.44f, 0.36f, 0.32f), color, style = stroke)
        }
        GlyphType.PLAY -> drawPath(poly(0.30f, 0.18f, 0.80f, 0.5f, 0.30f, 0.82f, close = true), color)
        GlyphType.PAUSE -> {
            drawRoundRect(color, topLeft = p(0.26f, 0.18f), size = Size(0.16f * s, 0.64f * s), cornerRadius = CornerRadius(0.04f * s))
            drawRoundRect(color, topLeft = p(0.58f, 0.18f), size = Size(0.16f * s, 0.64f * s), cornerRadius = CornerRadius(0.04f * s))
        }
        GlyphType.NEXT, GlyphType.PREV -> {
            val flip = if (type == GlyphType.PREV) -1f else 1f
            fun fx(x: Float) = 0.5f + (x - 0.5f) * flip
            drawPath(poly(fx(0.18f), 0.22f, fx(0.62f), 0.5f, fx(0.18f), 0.78f, close = true), color)
            drawRoundRect(color, topLeft = p(if (flip > 0) 0.66f else 0.20f, 0.22f), size = Size(0.13f * s, 0.56f * s), cornerRadius = CornerRadius(0.03f * s))
        }
        GlyphType.SIGNAL -> for (i in 0..3) {
            drawRoundRect(color, topLeft = p(0.14f + i * 0.2f, 0.70f - i * 0.16f), size = Size(0.13f * s, (0.16f + i * 0.16f) * s), cornerRadius = CornerRadius(0.03f * s))
        }
        GlyphType.DATA -> {
            line(0.36f, 0.82f, 0.36f, 0.18f); drawPath(poly(0.20f, 0.34f, 0.36f, 0.18f, 0.52f, 0.34f), color, style = stroke)
            line(0.64f, 0.18f, 0.64f, 0.82f); drawPath(poly(0.48f, 0.66f, 0.64f, 0.82f, 0.80f, 0.66f), color, style = stroke)
        }
        GlyphType.FONT -> {
            drawPath(poly(0.14f, 0.84f, 0.38f, 0.16f, 0.62f, 0.84f), color, style = stroke)
            line(0.24f, 0.58f, 0.52f, 0.58f)
            drawCircle(color, radius = 0.12f * s, center = p(0.76f, 0.72f), style = stroke)
            line(0.88f, 0.58f, 0.88f, 0.84f)
        }
        GlyphType.SHIELD -> drawPath(
            Path().apply {
                moveTo(0.5f * s, 0.12f * s)
                lineTo(0.82f * s, 0.24f * s)
                cubicTo(0.82f * s, 0.56f * s, 0.70f * s, 0.76f * s, 0.5f * s, 0.88f * s)
                cubicTo(0.30f * s, 0.76f * s, 0.18f * s, 0.56f * s, 0.18f * s, 0.24f * s)
                close()
            },
            color,
            style = stroke,
        )
        GlyphType.TIMER -> {
            // A phone with a clock on its face: how long the screen stays on.
            drawRoundRect(color, topLeft = p(0.26f, 0.10f), size = Size(0.48f * s, 0.80f * s), cornerRadius = CornerRadius(0.08f * s), style = stroke)
            drawCircle(color, radius = 0.15f * s, center = p(0.5f, 0.48f), style = Stroke(sw * 0.8f))
            line(0.5f, 0.48f, 0.5f, 0.39f, sw * 0.8f)
            line(0.5f, 0.48f, 0.57f, 0.52f, sw * 0.8f)
        }
        GlyphType.BATTERY -> {
            drawRoundRect(color, topLeft = p(0.30f, 0.18f), size = Size(0.40f * s, 0.70f * s), cornerRadius = CornerRadius(0.07f * s), style = stroke)
            line(0.42f, 0.10f, 0.58f, 0.10f, sw * 1.3f)
            // A leaf inside, for saving.
            drawPath(
                Path().apply {
                    moveTo(0.40f * s, 0.74f * s)
                    cubicTo(0.38f * s, 0.46f * s, 0.52f * s, 0.36f * s, 0.62f * s, 0.34f * s)
                    cubicTo(0.64f * s, 0.56f * s, 0.54f * s, 0.70f * s, 0.40f * s, 0.74f * s)
                    close()
                },
                color,
            )
        }
        GlyphType.NFC -> {
            // A card tapping, with the touch waves.
            drawRoundRect(color, topLeft = p(0.10f, 0.30f), size = Size(0.40f * s, 0.52f * s), cornerRadius = CornerRadius(0.06f * s), style = stroke)
            for (i in 0..2) {
                val r = (0.12f + i * 0.11f) * s
                drawArc(color, -55f, 110f, false, topLeft = Offset(0.52f * s - r, 0.42f * s - r), size = Size(r * 2, r * 2), style = stroke)
            }
        }
        GlyphType.HOTSPOT -> {
            drawCircle(color, radius = 0.07f * s, center = p(0.5f, 0.5f))
            for (side in listOf(-1f, 1f)) for (i in 0..1) {
                val r = (0.18f + i * 0.15f) * s
                drawArc(color, if (side > 0) -45f else 135f, 90f, false, topLeft = Offset(0.5f * s - r, 0.5f * s - r), size = Size(r * 2, r * 2), style = stroke)
            }
            line(0.5f, 0.58f, 0.5f, 0.88f)
        }
        GlyphType.CAST -> {
            drawPath(poly(0.12f, 0.36f, 0.12f, 0.18f, 0.88f, 0.18f, 0.88f, 0.80f, 0.56f, 0.80f), color, style = stroke)
            drawCircle(color, radius = 0.05f * s, center = p(0.16f, 0.80f))
            for (i in 0..1) {
                val r = (0.18f + i * 0.16f) * s
                drawArc(color, 270f, 90f, false, topLeft = Offset(0.12f * s - r, 0.84f * s - r), size = Size(r * 2, r * 2), style = stroke)
            }
        }
        GlyphType.ALARM -> {
            drawCircle(color, radius = 0.30f * s, center = p(0.5f, 0.55f), style = stroke)
            line(0.5f, 0.55f, 0.5f, 0.38f)
            line(0.5f, 0.55f, 0.62f, 0.62f)
            drawArc(color, 200f, 60f, false, topLeft = p(0.06f, 0.08f), size = Size(0.36f * s, 0.36f * s), style = stroke)
            drawArc(color, 280f, 60f, false, topLeft = p(0.58f, 0.08f), size = Size(0.36f * s, 0.36f * s), style = stroke)
            line(0.30f, 0.80f, 0.22f, 0.90f)
            line(0.70f, 0.80f, 0.78f, 0.90f)
        }
        GlyphType.CAMERA -> {
            drawRoundRect(color, topLeft = p(0.10f, 0.30f), size = Size(0.80f * s, 0.54f * s), cornerRadius = CornerRadius(0.08f * s), style = stroke)
            drawPath(poly(0.34f, 0.30f, 0.40f, 0.18f, 0.60f, 0.18f, 0.66f, 0.30f), color, style = stroke)
            drawCircle(color, radius = 0.14f * s, center = p(0.5f, 0.57f), style = stroke)
            drawCircle(color, radius = 0.035f * s, center = p(0.78f, 0.40f))
        }
        GlyphType.STORAGE -> for (i in 0..2) {
            // A stack of drives, the top one with a light.
            val y = 0.16f + i * 0.24f
            drawRoundRect(color, topLeft = p(0.14f, y), size = Size(0.72f * s, 0.18f * s), cornerRadius = CornerRadius(0.05f * s), style = stroke)
            drawCircle(color, radius = 0.03f * s, center = p(0.74f, y + 0.09f))
        }
        GlyphType.NIGHT_LIGHT -> {
            // A sun setting behind the horizon: warmer evening colors.
            drawArc(color, 180f, 180f, false, topLeft = p(0.30f, 0.44f), size = Size(0.40f * s, 0.40f * s), style = stroke)
            line(0.12f, 0.64f, 0.88f, 0.64f)
            line(0.30f, 0.80f, 0.70f, 0.80f)
            for (i in 0..4) {
                val a = PI + PI * (i + 1) / 6
                line(0.5f + 0.28f * cos(a).toFloat(), 0.64f + 0.28f * sin(a).toFloat(), 0.5f + 0.40f * cos(a).toFloat(), 0.64f + 0.40f * sin(a).toFloat())
            }
        }
        GlyphType.GRAYSCALE -> {
            // A circle, half filled: color gone to black and white.
            drawCircle(color, radius = 0.36f * s, center = p(0.5f, 0.5f), style = stroke)
            drawArc(color, 90f, 180f, true, topLeft = p(0.14f, 0.14f), size = Size(0.72f * s, 0.72f * s))
        }
        GlyphType.BLOCK_ADS -> {
            // A shield with a slash: ads and trackers stopped.
            drawPath(
                Path().apply {
                    moveTo(0.5f * s, 0.12f * s)
                    lineTo(0.82f * s, 0.24f * s)
                    cubicTo(0.82f * s, 0.56f * s, 0.70f * s, 0.76f * s, 0.5f * s, 0.88f * s)
                    cubicTo(0.30f * s, 0.76f * s, 0.18f * s, 0.56f * s, 0.18f * s, 0.24f * s)
                    close()
                },
                color,
                style = stroke,
            )
            line(0.36f, 0.36f, 0.64f, 0.64f)
            line(0.64f, 0.36f, 0.36f, 0.64f)
        }
        GlyphType.EDIT -> {
            // A pencil, point down to the left.
            drawPath(poly(0.64f, 0.18f, 0.82f, 0.36f, 0.38f, 0.8f, 0.18f, 0.82f, 0.2f, 0.62f, close = true), color, style = stroke)
            line(0.54f, 0.28f, 0.72f, 0.46f)
        }
        GlyphType.BEDTIME -> {
            // A moon with a little z: the phone winding down for the night.
            drawPath(
                Path().apply {
                    moveTo(0.54f * s, 0.22f * s)
                    cubicTo(0.16f * s, 0.24f * s, 0.12f * s, 0.82f * s, 0.50f * s, 0.86f * s)
                    cubicTo(0.64f * s, 0.88f * s, 0.74f * s, 0.82f * s, 0.80f * s, 0.72f * s)
                    cubicTo(0.50f * s, 0.74f * s, 0.34f * s, 0.46f * s, 0.54f * s, 0.22f * s)
                    close()
                },
                color,
                style = stroke,
            )
            drawPath(poly(0.64f, 0.14f, 0.86f, 0.14f, 0.64f, 0.38f, 0.86f, 0.38f), color, style = Stroke(sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        GlyphType.GRID -> for (i in 0..1) for (j in 0..1) {
            drawRoundRect(color, topLeft = p(0.16f + i * 0.38f, 0.16f + j * 0.38f), size = Size(0.30f * s, 0.30f * s), cornerRadius = CornerRadius(0.06f * s), style = stroke)
        }
    }
}
