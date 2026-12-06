package com.aether.launcher.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.aether.launcher.data.AppKind
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAU = (2 * PI).toFloat()
private val Ink = Color(0xFF14161C)
private val Paper = Color(0xFFF2F4F8)

/** Unit-square drawing helpers: (0,0) is the top-left of the largest centered square. */
private class Scene(val s: Float, val ox: Float, val oy: Float, val m: ChromeMaterial, val glow: Color, val t: Float) {
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun r(v: Float) = v * s
    fun sz(w: Float, h: Float) = Size(w * s, h * s)
    fun cr(v: Float) = CornerRadius(v * s)
    fun metal(y0: Float, y1: Float) = Brush.verticalGradient(*m.ramp.toTypedArray(), startY = oy + y0 * s, endY = oy + y1 * s)
    fun path(vararg xy: Float) = Path().apply {
        moveTo(ox + xy[0] * s, oy + xy[1] * s)
        var i = 2
        while (i < xy.size) {
            lineTo(ox + xy[i] * s, oy + xy[i + 1] * s)
            i += 2
        }
        close()
    }
}

/**
 * Draws a looping animation of what an app does, in liquid metal with [glow] as the neon
 * accent: a shutter for the camera, bouncing bars for music, chat bubbles popping in.
 * Returns false for [AppKind.OTHER], which has no scene; callers draw the app's tile instead.
 */
fun DrawScope.drawAppScene(kind: AppKind, t: Float, m: ChromeMaterial, glow: Color): Boolean {
    val s = size.minDimension
    val c = Scene(s, (size.width - s) / 2f, (size.height - s) / 2f, m, glow, t)
    when (kind) {
        AppKind.CAMERA -> camera(c)
        AppKind.PHOTOS -> photos(c)
        AppKind.MUSIC -> music(c)
        AppKind.VIDEO -> video(c)
        AppKind.MESSAGES -> messages(c)
        AppKind.PHONE -> phone(c)
        AppKind.MAIL -> mail(c)
        AppKind.BROWSER -> browser(c)
        AppKind.MAPS -> maps(c)
        AppKind.CLOCK -> clock(c)
        AppKind.CALENDAR -> calendar(c)
        AppKind.SETTINGS -> settings(c)
        AppKind.STORE -> store(c)
        AppKind.GAME -> game(c)
        AppKind.SOCIAL -> social(c)
        AppKind.WEATHER -> weather(c)
        AppKind.NOTES -> notes(c)
        AppKind.CALCULATOR -> calculator(c)
        AppKind.CONTACTS -> contacts(c)
        AppKind.FILES -> files(c)
        AppKind.OTHER -> return false
    }
    return true
}

private fun smooth(a: Float, b: Float, x: Float): Float {
    val k = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return k * k * (3f - 2f * k)
}

private fun easeBack(u: Float): Float {
    val x = u.coerceIn(0f, 1f) - 1f
    return 1f + x * x * (2.7f * x + 1.7f)
}

private val ScenePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }

private fun DrawScope.text(str: String, at: Offset, size: Float, color: Color, align: Paint.Align = Paint.Align.CENTER) {
    ScenePaint.textSize = size
    ScenePaint.color = color.toArgb()
    ScenePaint.textAlign = align
    drawContext.canvas.nativeCanvas.drawText(str, at.x, at.y, ScenePaint)
}

private fun heart(center: Offset, r: Float) = Path().apply {
    moveTo(center.x, center.y + r * 0.9f)
    cubicTo(center.x - r * 1.5f, center.y - r * 0.1f, center.x - r * 0.8f, center.y - r * 1.25f, center.x, center.y - r * 0.45f)
    cubicTo(center.x + r * 0.8f, center.y - r * 1.25f, center.x + r * 1.5f, center.y - r * 0.1f, center.x, center.y + r * 0.9f)
    close()
}

/** Lens with an iris that opens and closes; the flash fires when it snaps shut. */
private fun DrawScope.camera(c: Scene) {
    val t = c.t
    drawRoundRect(c.metal(0.14f, 0.3f), c.p(0.32f, 0.16f), c.sz(0.3f, 0.14f), c.cr(0.04f))
    drawRoundRect(c.metal(0.22f, 0.82f), c.p(0.08f, 0.24f), c.sz(0.84f, 0.58f), c.cr(0.11f))
    val center = c.p(0.5f, 0.53f)
    drawCircle(Color.Black.copy(alpha = 0.5f), c.r(0.25f), center)
    drawCircle(Ink, c.r(0.2f), center)
    val k = 0.5f + 0.5f * sin(t * 1.7f)
    val hole = c.r(0.03f + 0.14f * k)
    val rot = k * 1.2f
    clipPath(Path().apply { addOval(Rect(center, c.r(0.2f))) }) {
        val hex = Path()
        for (i in 0 until 6) {
            val a = rot + i * TAU / 6f
            val v = center + Offset(cos(a), sin(a)) * hole
            if (i == 0) hex.moveTo(v.x, v.y) else hex.lineTo(v.x, v.y)
            drawLine(c.m.mid, v, v + Offset(cos(a + 2.1f), sin(a + 2.1f)) * c.r(0.3f), strokeWidth = c.r(0.014f))
        }
        hex.close()
        drawPath(hex, radialBrush(listOf(c.glow, Color.Black), center = center, radius = hole * 1.3f))
    }
    drawCircle(c.metal(0.28f, 0.78f), c.r(0.23f), center, style = Stroke(c.r(0.04f)))
    drawCircle(Color.White.copy(alpha = 0.7f), c.r(0.028f), c.p(0.43f, 0.46f))
    val flash = ((0.1f - k) / 0.1f).coerceIn(0f, 1f)
    drawCircle(Color.White.copy(alpha = 0.3f * flash), c.r(0.4f), c.p(0.8f, 0.34f))
    drawCircle(if (flash > 0f) Color.White else c.m.light, c.r(0.045f), c.p(0.8f, 0.34f))
}

/** Polaroids fanned out; the front one keeps sliding up to show itself. */
private fun DrawScope.photos(c: Scene) {
    val t = c.t
    fun polaroid(angle: Float, cx: Float, cy: Float, sky: Color) {
        rotate(angle, c.p(cx, cy)) {
            val x = cx - 0.19f
            val y = cy - 0.23f
            drawRoundRect(Color.Black.copy(alpha = 0.35f), c.p(x, y + 0.015f), c.sz(0.38f, 0.46f), c.cr(0.03f))
            drawRoundRect(c.metal(y, y + 0.46f), c.p(x, y), c.sz(0.38f, 0.46f), c.cr(0.03f))
            drawRect(Brush.verticalGradient(listOf(sky, Ink), startY = c.p(0f, y + 0.03f).y, endY = c.p(0f, y + 0.33f).y), c.p(x + 0.03f, y + 0.03f), c.sz(0.32f, 0.3f))
            drawCircle(Color.White.copy(alpha = 0.9f), c.r(0.035f), c.p(x + 0.25f, y + 0.1f))
            drawPath(c.path(x + 0.03f, y + 0.33f, x + 0.13f, y + 0.17f, x + 0.2f, y + 0.26f, x + 0.25f, y + 0.2f, x + 0.35f, y + 0.33f), c.metal(y + 0.17f, y + 0.33f))
        }
    }
    polaroid(-14f + 2f * sin(t * 0.7f), 0.38f, 0.52f, c.glow.copy(alpha = 0.6f))
    polaroid(11f + 2f * sin(t * 0.8f + 1f), 0.62f, 0.5f, c.m.mid)
    val lift = 0.09f * sin(t * 1.3f).coerceAtLeast(0f)
    polaroid(3f * sin(t * 0.9f), 0.5f, 0.56f - lift, c.glow)
}

/** Equalizer bars bouncing to a beat, with notes floating up. */
private fun DrawScope.music(c: Scene) {
    val t = c.t
    for (i in 0 until 5) {
        val h = 0.12f + 0.46f * abs(sin(t * (2.6f + i * 0.55f) + i * 1.7f))
        val x = 0.16f + i * 0.14f
        drawRoundRect(c.metal(0.84f - h, 0.84f), c.p(x, 0.84f - h), c.sz(0.11f, h), c.cr(0.03f))
        drawRoundRect(c.glow, c.p(x, 0.81f - h - 0.035f), c.sz(0.11f, 0.03f), c.cr(0.015f))
    }
    for (j in 0 until 2) {
        val u = (t * 0.35f + j * 0.5f) % 1f
        val x = 0.3f + j * 0.36f + 0.04f * sin(t * 2f + j)
        val y = 0.45f - u * 0.32f
        val a = sin(u * PI.toFloat())
        drawCircle(c.glow, c.r(0.04f), c.p(x, y), alpha = a)
        drawLine(c.glow, c.p(x + 0.035f, y), c.p(x + 0.035f, y - 0.14f), strokeWidth = c.r(0.018f), alpha = a)
        drawLine(c.glow, c.p(x + 0.035f, y - 0.14f), c.p(x + 0.09f, y - 0.11f), strokeWidth = c.r(0.018f), cap = StrokeCap.Round, alpha = a)
    }
}

/** A screen with film running along its edges, a pulsing play button and a moving progress bar. */
private fun DrawScope.video(c: Scene) {
    val t = c.t
    drawRoundRect(c.metal(0.2f, 0.76f), c.p(0.08f, 0.2f), c.sz(0.84f, 0.56f), c.cr(0.07f))
    drawRoundRect(Ink, c.p(0.14f, 0.3f), c.sz(0.72f, 0.36f), c.cr(0.04f))
    val off = (t * 0.25f) % 0.1f
    for (i in -1 until 9) {
        val x = 0.14f + i * 0.1f + off
        if (x < 0.13f || x > 0.82f) continue
        drawRoundRect(Ink, c.p(x, 0.235f), c.sz(0.05f, 0.035f), c.cr(0.008f))
        drawRoundRect(Ink, c.p(x, 0.69f), c.sz(0.05f, 0.035f), c.cr(0.008f))
    }
    scale(1f + 0.12f * sin(t * 3f), c.p(0.5f, 0.48f)) {
        drawCircle(c.glow.copy(alpha = 0.25f), c.r(0.13f), c.p(0.5f, 0.48f))
        drawPath(c.path(0.45f, 0.39f, 0.45f, 0.57f, 0.6f, 0.48f), c.glow)
    }
    val prog = (t * 0.12f) % 1f
    drawRoundRect(Color.White.copy(alpha = 0.25f), c.p(0.14f, 0.82f), c.sz(0.72f, 0.025f), c.cr(0.012f))
    drawRoundRect(c.glow, c.p(0.14f, 0.82f), c.sz(0.72f * prog, 0.025f), c.cr(0.012f))
    drawCircle(Color.White, c.r(0.028f), c.p(0.14f + 0.72f * prog, 0.8325f))
}

/** A conversation: two bubbles pop in, then someone is typing. */
private fun DrawScope.messages(c: Scene) {
    val t = c.t
    val cycle = (t % 4.5f) / 4.5f
    val out = 1f - smooth(0.9f, 1f, cycle)
    fun pop(start: Float) = easeBack((cycle - start) / 0.1f) * out
    fun bubble(x: Float, y: Float, w: Float, left: Boolean, k: Float, brush: Brush) {
        if (k <= 0.01f) return
        scale(k, c.p(if (left) x else x + w, y + 0.16f)) {
            drawRoundRect(brush, c.p(x, y), c.sz(w, 0.17f), c.cr(0.085f))
            val tail = if (left) {
                c.path(x + 0.03f, y + 0.12f, x - 0.03f, y + 0.19f, x + 0.1f, y + 0.16f)
            } else {
                c.path(x + w - 0.03f, y + 0.12f, x + w + 0.03f, y + 0.19f, x + w - 0.1f, y + 0.16f)
            }
            drawPath(tail, brush)
        }
    }
    bubble(0.08f, 0.12f, 0.54f, true, pop(0f), c.metal(0.12f, 0.29f))
    bubble(0.38f, 0.38f, 0.54f, false, pop(0.2f), Brush.verticalGradient(listOf(c.glow, c.glow.copy(alpha = 0.65f)), startY = c.p(0f, 0.38f).y, endY = c.p(0f, 0.55f).y))
    val k3 = pop(0.42f)
    bubble(0.08f, 0.64f, 0.34f, true, k3, c.metal(0.64f, 0.81f))
    if (k3 > 0.9f) {
        for (i in 0..2) {
            val bounce = abs(sin(t * 6f - i * 0.8f)) * 0.03f
            drawCircle(c.m.dark, c.r(0.026f), c.p(0.17f + i * 0.08f, 0.725f - bounce))
        }
    }
}

/** A phone that rings in bursts, sending out sound waves. */
private fun DrawScope.phone(c: Scene) {
    val t = c.t
    val ringing = t % 2.2f < 1.3f
    val center = c.p(0.5f, 0.5f)
    if (ringing) {
        for (i in 0..2) {
            val u = (t * 1.4f + i / 3f) % 1f
            val r = c.r(0.22f + u * 0.24f)
            for (start in floatArrayOf(150f, -30f)) {
                drawArc(
                    c.glow, start, 60f, false,
                    topLeft = center - Offset(r, r), size = Size(r * 2f, r * 2f),
                    style = Stroke(c.r(0.026f), cap = StrokeCap.Round), alpha = 1f - u,
                )
            }
        }
    }
    rotate(if (ringing) sin(t * 38f) * 9f else 0f, center) {
        drawRoundRect(c.metal(0.2f, 0.8f), c.p(0.35f, 0.2f), c.sz(0.3f, 0.6f), c.cr(0.06f))
        drawRoundRect(Ink, c.p(0.375f, 0.26f), c.sz(0.25f, 0.44f), c.cr(0.03f))
        drawCircle(c.glow, c.r(0.045f), c.p(0.5f, 0.6f), alpha = if (ringing) 1f else 0.4f)
        drawCircle(c.m.light, c.r(0.018f), c.p(0.5f, 0.755f))
    }
}

/** An envelope whose flap opens and a letter rises out. */
private fun DrawScope.mail(c: Scene) {
    val u = (c.t % 3.6f) / 3.6f
    val open = smooth(0.08f, 0.28f, u) * (1f - smooth(0.82f, 0.96f, u))
    val rise = smooth(0.28f, 0.48f, u) * (1f - smooth(0.7f, 0.86f, u))
    drawRoundRect(c.m.dark, c.p(0.12f, 0.4f), c.sz(0.76f, 0.44f), c.cr(0.04f))
    val tipY = 0.4f + 0.27f * (1f - 2f * open)
    val flap = c.path(0.12f, 0.4f, 0.88f, 0.4f, 0.5f, tipY)
    if (open > 0.5f) drawPath(flap, c.metal(tipY, 0.4f))
    val ly = 0.46f - rise * 0.28f
    drawRoundRect(Paper, c.p(0.2f, ly), c.sz(0.6f, 0.34f), c.cr(0.02f))
    for (i in 0..2) {
        val len = if (i == 2) 0.26f else 0.44f
        drawLine(c.glow, c.p(0.27f, ly + 0.08f + i * 0.07f), c.p(0.27f + len, ly + 0.08f + i * 0.07f), strokeWidth = c.r(0.022f), cap = StrokeCap.Round)
    }
    drawPath(c.path(0.12f, 0.5f, 0.5f, 0.7f, 0.88f, 0.5f, 0.88f, 0.84f, 0.12f, 0.84f), c.metal(0.5f, 0.84f))
    if (open <= 0.5f) drawPath(flap, c.metal(0.4f, tipY))
}

/** A spinning wireframe globe with a satellite in orbit. */
private fun DrawScope.browser(c: Scene) {
    val t = c.t
    val ctr = c.p(0.5f, 0.5f)
    val radius = c.r(0.3f)
    drawCircle(radialBrush(listOf(c.glow.copy(alpha = 0.35f), Color.Transparent), ctr, radius * 1.5f), radius * 1.5f, ctr)
    drawCircle(Ink, radius, ctr)
    for (i in 0 until 4) {
        val rx = abs(cos(t * 0.8f + i * PI.toFloat() / 4f)) * radius
        drawOval(c.metal(0.2f, 0.8f), Offset(ctr.x - rx, ctr.y - radius), Size(rx * 2f, radius * 2f), style = Stroke(c.r(0.016f)))
    }
    for (lat in floatArrayOf(-0.5f, 0f, 0.5f)) {
        val y = ctr.y + lat * radius
        val hw = radius * sqrt(1f - lat * lat)
        drawLine(c.m.mid, Offset(ctr.x - hw, y), Offset(ctr.x + hw, y), strokeWidth = c.r(0.014f))
    }
    drawCircle(c.metal(0.2f, 0.8f), radius, ctr, style = Stroke(c.r(0.03f)))
    drawOval(c.glow.copy(alpha = 0.35f), Offset(ctr.x - radius * 1.4f, ctr.y - radius * 0.45f), Size(radius * 2.8f, radius * 0.9f), style = Stroke(c.r(0.008f)))
    val a = t * 1.6f
    val sat = Offset(ctr.x + cos(a) * radius * 1.4f, ctr.y + sin(a) * radius * 0.45f)
    drawCircle(c.glow, c.r(0.04f), sat)
    drawCircle(Color.White, c.r(0.016f), sat)
}

/** A pin drops onto a map grid, bounces and sends out ripples. */
private fun DrawScope.maps(c: Scene) {
    val t = c.t
    val line = c.m.mid.copy(alpha = 0.55f)
    for (i in 0..5) {
        val y = 0.62f + i * 0.02f + i * i * 0.008f
        drawLine(line, c.p(0.04f, y), c.p(0.96f, y), strokeWidth = c.r(0.008f))
    }
    for (i in -3..3) drawLine(line, c.p(0.5f + i * 0.06f, 0.62f), c.p(0.5f + i * 0.2f, 0.94f), strokeWidth = c.r(0.008f))
    val u = (t % 2.6f) / 2.6f
    val land = 0.3f
    val y = if (u < land) {
        val k = u / land
        -0.2f + k * k * 0.92f
    } else {
        val k = u - land
        0.72f - abs(sin(k * 14f)) * 0.12f * exp(-k * 9f)
    }
    if (u > land) {
        for (i in 0..1) {
            val k = (u - land) * 1.6f - i * 0.25f
            if (k in 0f..1f) {
                drawOval(c.glow, c.p(0.5f - 0.3f * k, 0.72f - 0.07f * k), c.sz(0.6f * k, 0.14f * k), alpha = 1f - k, style = Stroke(c.r(0.02f)))
            }
        }
    }
    drawOval(Color.Black.copy(alpha = 0.35f), c.p(0.43f, 0.705f), c.sz(0.14f, 0.03f))
    val tip = c.p(0.5f, y)
    val head = c.p(0.5f, y - 0.27f)
    val r = c.r(0.14f)
    val pin = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x - r * 0.3f, tip.y - r * 0.6f, head.x - r, head.y + r * 0.6f, head.x - r, head.y)
        arcTo(Rect(head, r), 180f, 180f, false)
        cubicTo(head.x + r, head.y + r * 0.6f, tip.x + r * 0.3f, tip.y - r * 0.6f, tip.x, tip.y)
        close()
    }
    drawPath(pin, c.metal(y - 0.42f, y))
    drawCircle(c.glow, c.r(0.055f), head)
}

/** A clock face with racing hands and a ticking second hand. */
private fun DrawScope.clock(c: Scene) {
    val t = c.t
    val ctr = c.p(0.5f, 0.5f)
    val radius = c.r(0.36f)
    drawCircle(c.metal(0.14f, 0.86f), radius, ctr)
    drawCircle(Ink, radius * 0.86f, ctr)
    for (i in 0 until 12) {
        val a = i * TAU / 12f
        val d = Offset(cos(a), sin(a))
        drawLine(c.m.light, ctr + d * radius * 0.74f, ctr + d * radius * (if (i % 3 == 0) 0.58f else 0.66f), strokeWidth = c.r(0.02f), cap = StrokeCap.Round)
    }
    fun hand(angle: Float, len: Float, width: Float, color: Color) {
        val d = Offset(sin(angle), -cos(angle))
        drawLine(color, ctr - d * radius * 0.1f, ctr + d * radius * len, strokeWidth = c.r(width), cap = StrokeCap.Round)
    }
    hand(t * 0.25f, 0.4f, 0.04f, c.m.light)
    hand(t * 1.5f, 0.6f, 0.028f, c.m.light)
    hand((t * 2f).toInt() * TAU / 60f, 0.68f, 0.012f, c.glow)
    drawCircle(c.glow, c.r(0.03f), ctr)
}

/** A desk calendar tearing off a day at a time. */
private fun DrawScope.calendar(c: Scene) {
    val t = c.t
    val period = 1.8f
    val day = (t / period).toInt() % 31 + 1
    val flip = smooth(0.72f, 1f, (t % period) / period)
    drawRoundRect(c.metal(0.18f, 0.86f), c.p(0.14f, 0.18f), c.sz(0.72f, 0.68f), c.cr(0.08f))
    drawRoundRect(c.glow, c.p(0.14f, 0.18f), c.sz(0.72f, 0.18f), c.cr(0.08f))
    drawRect(c.glow, c.p(0.14f, 0.28f), c.sz(0.72f, 0.08f))
    for (x in floatArrayOf(0.3f, 0.65f)) drawRoundRect(c.m.light, c.p(x, 0.11f), c.sz(0.05f, 0.13f), c.cr(0.025f))
    val pageTop = c.p(0f, 0.4f).y
    drawRoundRect(Paper, c.p(0.19f, 0.4f), c.sz(0.62f, 0.41f), c.cr(0.03f))
    text("${day % 31 + 1}", c.p(0.5f, 0.72f), c.r(0.28f), Ink)
    scale(1f, 1f - flip, Offset(center.x, pageTop)) {
        drawRoundRect(Paper, c.p(0.19f, 0.4f), c.sz(0.62f, 0.41f), c.cr(0.03f))
        text("$day", c.p(0.5f, 0.72f), c.r(0.28f), Ink)
    }
}

private fun gear(center: Offset, r: Float, teeth: Int, rot: Float) = Path().apply {
    val n = teeth * 4
    for (i in 0 until n) {
        val a = rot + i * TAU / n
        val rr = if ((i / 2) % 2 == 0) r else r * 0.78f
        val p = center + Offset(cos(a), sin(a)) * rr
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** Two gears turning together. */
private fun DrawScope.settings(c: Scene) {
    val t = c.t
    val big = c.p(0.4f, 0.42f)
    val small = c.p(0.71f, 0.72f)
    drawPath(gear(small, c.r(0.17f), 7, -t * 1f + 0.2f), c.metal(0.55f, 0.89f))
    drawCircle(Ink, c.r(0.06f), small)
    drawPath(gear(big, c.r(0.27f), 10, t * 0.7f), c.metal(0.15f, 0.69f))
    drawCircle(Ink, c.r(0.1f), big)
    drawCircle(c.glow, c.r(0.1f), big, style = Stroke(c.r(0.02f)))
}

/** A shopping bag that hops, with sparkles around it. */
private fun DrawScope.store(c: Scene) {
    val t = c.t
    val hop = abs(sin(t * 2.4f)) * 0.07f
    drawOval(Color.Black.copy(alpha = 0.3f - hop * 2f), c.p(0.24f, 0.86f), c.sz(0.52f, 0.05f))
    translate(top = -c.r(hop)) {
        drawArc(c.m.light, 180f, 180f, false, topLeft = c.p(0.35f, 0.2f), size = c.sz(0.3f, 0.26f), style = Stroke(c.r(0.035f), cap = StrokeCap.Round))
        drawPath(c.path(0.2f, 0.33f, 0.8f, 0.33f, 0.86f, 0.84f, 0.14f, 0.84f), c.metal(0.33f, 0.84f))
        drawPath(c.path(0.43f, 0.47f, 0.43f, 0.7f, 0.63f, 0.585f), c.glow)
    }
    for (i in 0..2) {
        val k = sin(t * 3f + i * 2.1f).coerceAtLeast(0f)
        if (k > 0.05f) {
            val at = c.p(floatArrayOf(0.12f, 0.88f, 0.8f)[i], floatArrayOf(0.3f, 0.25f, 0.62f)[i])
            drawPath(sparklePath(at, c.r(0.06f) * k), Color.White, alpha = k)
        }
    }
}

/** A game controller rocking, buttons lighting up in turn. */
private fun DrawScope.game(c: Scene) {
    val t = c.t
    rotate(sin(t * 1.5f) * 7f, c.p(0.5f, 0.5f)) {
        drawCircle(c.metal(0.5f, 0.78f), c.r(0.14f), c.p(0.25f, 0.62f))
        drawCircle(c.metal(0.5f, 0.78f), c.r(0.14f), c.p(0.75f, 0.62f))
        drawRoundRect(c.metal(0.32f, 0.7f), c.p(0.1f, 0.32f), c.sz(0.8f, 0.36f), c.cr(0.18f))
        drawRoundRect(Ink, c.p(0.19f, 0.455f), c.sz(0.17f, 0.055f), c.cr(0.01f))
        drawRoundRect(Ink, c.p(0.2475f, 0.3975f), c.sz(0.055f, 0.17f), c.cr(0.01f))
        val active = (t * 4f).toInt() % 4
        val xs = floatArrayOf(0.7f, 0.77f, 0.7f, 0.63f)
        val ys = floatArrayOf(0.41f, 0.48f, 0.55f, 0.48f)
        for (i in 0..3) drawCircle(if (i == active) c.glow else Ink, c.r(0.036f), c.p(xs[i], ys[i]))
    }
}

/** A heart beating, with little hearts floating away. */
private fun DrawScope.social(c: Scene) {
    val t = c.t
    for (i in 0 until 4) {
        val u = (t * 0.45f + i * 0.25f) % 1f
        val x = 0.2f + i * 0.2f + 0.04f * sin(t * 2f + i)
        drawPath(heart(c.p(x, 0.82f - u * 0.6f), c.r(0.05f)), c.glow, alpha = sin(u * PI.toFloat()) * 0.8f)
    }
    val q = (t % 1.1f) / 1.1f
    val beat = 1f + 0.14f * (exp(-((q - 0.1f) * 18f).let { it * it }) + 0.7f * exp(-((q - 0.32f) * 18f).let { it * it }))
    scale(beat, c.p(0.5f, 0.5f)) {
        drawPath(heart(c.p(0.5f, 0.5f), c.r(0.22f)), c.glow.copy(alpha = 0.3f), style = Stroke(c.r(0.06f)))
        drawPath(heart(c.p(0.5f, 0.5f), c.r(0.22f)), c.metal(0.28f, 0.72f))
    }
}

/** The sun turning behind a drifting cloud, with rain falling. */
private fun DrawScope.weather(c: Scene) {
    val t = c.t
    val sun = c.p(0.63f, 0.34f)
    rotate(t * 20f, sun) {
        for (i in 0 until 8) {
            val d = Offset(cos(i * TAU / 8f), sin(i * TAU / 8f))
            drawLine(c.glow, sun + d * c.r(0.17f), sun + d * c.r(0.24f), strokeWidth = c.r(0.03f), cap = StrokeCap.Round)
        }
    }
    drawCircle(c.glow, c.r(0.13f), sun)
    for (i in 0 until 6) {
        val u = (t * 1.2f + i * 0.37f) % 1f
        val x = 0.26f + i * 0.08f
        val y = 0.64f + u * 0.28f
        drawLine(c.m.light, c.p(x, y), c.p(x - 0.02f, y + 0.06f), strokeWidth = c.r(0.018f), cap = StrokeCap.Round, alpha = 1f - u)
    }
    val dx = sin(t * 0.6f) * 0.03f
    val cloud = Path().apply {
        addOval(Rect(c.p(0.14f + dx, 0.46f), c.p(0.44f + dx, 0.68f)))
        addOval(Rect(c.p(0.28f + dx, 0.33f), c.p(0.6f + dx, 0.64f)))
        addOval(Rect(c.p(0.46f + dx, 0.46f), c.p(0.76f + dx, 0.68f)))
        addRect(Rect(c.p(0.28f + dx, 0.55f), c.p(0.62f + dx, 0.68f)))
    }
    drawPath(cloud, c.metal(0.33f, 0.68f))
}

/** A pencil writing lines on a page. */
private fun DrawScope.notes(c: Scene) {
    val t = c.t
    drawRoundRect(Paper, c.p(0.17f, 0.1f), c.sz(0.66f, 0.8f), c.cr(0.05f))
    for (i in 0..4) drawLine(c.glow.copy(alpha = 0.3f), c.p(0.23f, 0.28f + i * 0.12f), c.p(0.77f, 0.28f + i * 0.12f), strokeWidth = c.r(0.008f))
    val progress = ((t % 3.4f) / 3.4f) * 3.4f // lines written so far
    val ink = Path()
    var tip = c.p(0.26f, 0.24f)
    for (l in 0 until 3) {
        val k = (progress - l).coerceIn(0f, 1f)
        if (k <= 0f) break
        val steps = (k * 24).toInt().coerceAtLeast(1)
        for (i in 0..steps) {
            val x = 0.26f + 0.46f * k * i / steps * (if (l == 2) 0.6f else 1f)
            val p = c.p(x, 0.255f + l * 0.12f + sin(x * 70f) * 0.014f)
            if (i == 0) ink.moveTo(p.x, p.y) else ink.lineTo(p.x, p.y)
            tip = p
        }
    }
    drawPath(ink, Ink, style = Stroke(c.r(0.016f), cap = StrokeCap.Round))
    rotate(35f, tip) {
        drawRoundRect(c.metal(0f, 0.1f), Offset(tip.x - c.r(0.03f), tip.y - c.r(0.42f)), c.sz(0.06f, 0.34f), c.cr(0.01f))
        drawPath(Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - c.r(0.03f), tip.y - c.r(0.08f))
            lineTo(tip.x + c.r(0.03f), tip.y - c.r(0.08f))
            close()
        }, c.glow)
    }
}

/** Keys lighting up as a number is punched in. */
private fun DrawScope.calculator(c: Scene) {
    val t = c.t
    drawRoundRect(c.metal(0.08f, 0.92f), c.p(0.2f, 0.08f), c.sz(0.6f, 0.84f), c.cr(0.07f))
    drawRoundRect(Ink, c.p(0.26f, 0.15f), c.sz(0.48f, 0.17f), c.cr(0.03f))
    val step = (t * 3f).toInt()
    val lit = (step * 7) % 12
    for (row in 0..2) for (col in 0..3) {
        val i = row * 4 + col
        drawRoundRect(if (i == lit) c.glow else Ink, c.p(0.26f + col * 0.125f, 0.39f + row * 0.165f), c.sz(0.1f, 0.13f), c.cr(0.025f))
    }
    text("${(step * 37) % 1000}", c.p(0.71f, 0.28f), c.r(0.12f), c.glow, Paint.Align.RIGHT)
}

/** A person with friends orbiting around them. */
private fun DrawScope.contacts(c: Scene) {
    val t = c.t
    val cy = c.p(0f, 0.53f).y
    val cx = c.p(0.5f, 0f).x
    fun friends(front: Boolean) {
        for (i in 0..2) {
            val a = t * 1.3f + i * TAU / 3f
            if ((sin(a) > 0f) != front) continue
            drawCircle(c.glow, c.r(if (front) 0.045f else 0.03f), Offset(cx + cos(a) * c.r(0.4f), cy + sin(a) * c.r(0.13f)), alpha = if (front) 1f else 0.5f)
        }
    }
    drawOval(c.glow.copy(alpha = 0.35f), c.p(0.1f, 0.4f), c.sz(0.8f, 0.26f), style = Stroke(c.r(0.012f)))
    friends(front = false)
    drawCircle(c.metal(0.2f, 0.46f), c.r(0.12f), c.p(0.5f, 0.33f))
    drawArc(c.metal(0.5f, 0.78f), 180f, 180f, true, topLeft = c.p(0.28f, 0.51f), size = c.sz(0.44f, 0.5f))
    friends(front = true)
}

/** A folder with pages popping in and out. */
private fun DrawScope.files(c: Scene) {
    val t = c.t
    drawPath(
        c.path(0.1f, 0.24f, 0.38f, 0.24f, 0.45f, 0.32f, 0.9f, 0.32f, 0.9f, 0.84f, 0.1f, 0.84f),
        Brush.verticalGradient(listOf(c.m.mid, c.m.dark), startY = c.p(0f, 0.24f).y, endY = c.p(0f, 0.84f).y),
    )
    for (i in 0..2) {
        val u = (t * 0.8f + i * 0.33f) % 1f
        val lift = sin(u * PI.toFloat()) * 0.2f
        val x = 0.2f + i * 0.2f
        drawRoundRect(Paper, c.p(x, 0.4f - lift), c.sz(0.2f, 0.3f), c.cr(0.02f))
        for (l in 0..2) drawLine(c.glow, c.p(x + 0.04f, 0.46f - lift + l * 0.06f), c.p(x + 0.15f, 0.46f - lift + l * 0.06f), strokeWidth = c.r(0.015f), cap = StrokeCap.Round)
    }
    drawPath(c.path(0.1f, 0.47f, 0.9f, 0.47f, 0.86f, 0.84f, 0.14f, 0.84f), c.metal(0.47f, 0.84f))
}
