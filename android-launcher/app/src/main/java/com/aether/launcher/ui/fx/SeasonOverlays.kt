package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * The seasonal screen overlays. Like the others, every piece is a pure function of time and
 * its seed (s[0..4] in 0..1), so the layer keeps no state.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f

/** Little sheet ghosts drifting up and swaying, fading in and out. */
internal fun DrawScope.ghostsOverlay(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(9).withIndex()) {
        val k = wrap(s[1] + t * (0.012f + s[2] * 0.012f))
        val y = size.height * (1.1f - k * 1.25f)
        val x = size.width * s[0] + sin(t * (0.5f + s[3] * 0.6f) + i) * 40f * d
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f) * (0.55f + 0.45f * sin(t * (0.7f + s[4]) + i * 2f).coerceAtLeast(0f))
        val r = (11f + s[4] * 10f) * d
        rotate(sin(t * 1.3f + i) * 10f, pivot = Offset(x, y)) {
            ghost(Offset(x, y), r, t + i, 0.55f * fade, tint = if (s[3] < 0.3f) Color(0xFFD8FFF0) else Color.White)
        }
    }
}

/** Puffs of Holi color powder drifting and settling, with a fine dust. */
internal fun DrawScope.colorPowder(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(14).withIndex()) {
        val period = 5f + s[2] * 5f
        val k = wrap(t / period + s[3])
        val col = HoliColors[i.mod(HoliColors.size)]
        val c = Offset(size.width * s[0], size.height * (0.1f + s[1] * 0.85f) - k * 40f * d)
        val grow = 1f - (1f - k) * (1f - k)
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        val r = (30f + s[4] * 50f) * d * (0.3f + grow)
        for (j in 0 until 3) glow(c + Offset(cos(j * 2.1f + i) * r * 0.4f, sin(j * 2.1f + i) * r * 0.3f), r, col, 0.22f * fade)
        for (j in 0 until 6) {
            val a = j * 1.05f + i
            drawCircle(col, radius = (1f + (j % 2)) * d, center = c + Offset(cos(a), sin(a)) * r * (0.6f + grow * 0.6f), alpha = 0.5f * fade)
        }
    }
}

/** Chalky conversation hearts tumbling down. */
internal fun DrawScope.candyHearts(seeds: List<FloatArray>, t: Float) {
    val d = density
    val path = Path()
    for ((i, s) in seeds.take(16).withIndex()) {
        val y = wrap(s[1] + t * (0.018f + s[2] * 0.02f)) * (size.height + 60f * d) - 30f * d
        val x = size.width * s[0] + sin(t * (0.6f + s[3]) + i) * 18f * d
        val r = (14f + s[4] * 8f) * d
        rotate(sin(t * (0.8f + s[2]) + i) * 25f, pivot = Offset(x, y)) {
            candyHeart(Offset(x, y), r, CandyHeartColors[i.mod(CandyHeartColors.size)], CandyHeartWords[i.mod(CandyHeartWords.size)], 0.8f, path)
        }
    }
}

/** A swag of string lights across the top of the screen, bulbs chasing and twinkling. */
internal fun DrawScope.stringLights(t: Float) {
    val d = density
    val w = size.width
    val top = 4f * d
    val sagDepth = 26f * d
    val swags = 3
    val wire = Path()
    for (sIdx in 0 until swags) {
        val x0 = w * sIdx / swags
        val x1 = w * (sIdx + 1) / swags
        if (sIdx == 0) wire.moveTo(x0, top)
        wire.quadraticTo((x0 + x1) / 2f, top + sagDepth * 2f, x1, top)
    }
    drawPath(wire, Color(0xFF1C3A22), style = Stroke(1.6f * d))
    val bulbs = 21
    val chase = floor(t * 3f).toInt()
    for (i in 0 until bulbs) {
        val f = (i + 0.5f) / bulbs
        val seg = (f * swags).toInt().coerceAtMost(swags - 1)
        val u = f * swags - seg
        val x = w * f
        val y = top + 4f * sagDepth * u * (1f - u)
        val c = XmasLights[i.mod(XmasLights.size)]
        val on = if ((i + chase) % 4 == 0) 1f else 0.45f + 0.25f * sin(t * 4f + i * 1.9f)
        val bulb = Offset(x, y + 6f * d)
        drawRect(Color(0xFF2A4A30), topLeft = Offset(x - 2f * d, y), size = Size(4f * d, 4f * d))
        glow(bulb, 16f * d, c, 0.5f * on)
        drawOval(c, topLeft = Offset(bulb.x - 3.2f * d, bulb.y - 3f * d), size = Size(6.4f * d, 9f * d), alpha = 0.5f + 0.5f * on)
        drawCircle(Color.White, radius = 1.1f * d, center = Offset(bulb.x - 1f * d, bulb.y - 0.5f * d), alpha = 0.7f * on)
    }
}

/** Fireworks popping across the screen, each with a rising spark first. */
internal fun DrawScope.fireworksOverlay(seeds: List<FloatArray>, t: Float) {
    val d = density
    val colors = listOf(Color(0xFFFFB020), Color(0xFFFF3D7F), Color(0xFF7AE0FF), Color(0xFFB8FF6B), Color(0xFFFFE8A8), Color(0xFFC08BFF))
    for ((i, s) in seeds.take(7).withIndex()) {
        val period = 2.8f + s[2] * 2.5f
        val k = wrap(t / period + s[3])
        val cycle = floor(t / period + s[3]).toInt()
        // Each cycle lands somewhere new.
        val jx = wrap(s[0] + cycle * 0.618f)
        val jy = wrap(s[1] + cycle * 0.382f)
        val c = Offset(size.width * (0.1f + jx * 0.8f), size.height * (0.08f + jy * 0.5f))
        if (k < 0.2f) {
            val rise = k / 0.2f
            val y = size.height * 1.02f + (c.y - size.height * 1.02f) * (1f - (1f - rise) * (1f - rise))
            drawCircle(Color(0xFFFFE8A8), radius = 1.6f * d, center = Offset(c.x, y), alpha = 0.9f)
            for (j in 1..4) drawCircle(Color(0xFFFFB020), radius = 1f * d, center = Offset(c.x + sin(t * 30f + j) * d, y + j * 6f * d), alpha = 0.5f * (1f - j / 5f))
        } else {
            firework(c, (40f + s[4] * 40f) * d, (k - 0.2f) / 0.8f, colors[(i + cycle).mod(colors.size)], 0.85f, rays = 14 + (i % 3) * 4)
        }
    }
}

/** Gold chocolate coins raining and flipping. */
internal fun DrawScope.geltRain(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(22).withIndex()) {
        val y = wrap(s[1] + t * (0.03f + s[2] * 0.04f)) * (size.height + 40f * d) - 20f * d
        val x = size.width * s[0] + sin(t * (0.7f + s[3]) + i) * 10f * d
        val r = (5f + s[4] * 6f) * d
        gelt(Offset(x, y), r, t * (2f + s[3] * 4f) + i, 0.85f)
        // A glint now and then.
        val glint = sin(t * (2f + s[2] * 3f) + i * 3f).coerceAtLeast(0f).let { it * it * it * it }
        if (glint > 0.05f) {
            drawLine(Color.White, Offset(x - r * 1.4f, y - r * 0.6f), Offset(x + r * 1.4f, y - r * 0.6f), strokeWidth = 0.8f * d, alpha = glint)
            drawLine(Color.White, Offset(x, y - r * 2f), Offset(x, y + r * 0.8f), strokeWidth = 0.8f * d, alpha = glint)
        }
    }
}

/** Ribbons of kente cloth fluttering down like streamers. */
internal fun DrawScope.kenteStreamers(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(10).withIndex()) {
        val len = (50f + s[4] * 40f) * d
        val y = wrap(s[1] + t * (0.02f + s[2] * 0.02f)) * (size.height + len * 2f) - len
        val x = size.width * s[0] + sin(t * (0.5f + s[3] * 0.5f) + i) * 26f * d
        val ang = 70f + sin(t * (0.9f + s[2]) + i * 2f) * 25f
        val rad = ang * PI.toFloat() / 180f
        val a = Offset(x, y)
        val b = a + Offset(cos(rad), sin(rad)) * len
        // Flutter: the band twists, shown as its width breathing.
        val twist = abs(cos(t * (2f + s[3] * 2f) + i))
        kenteBand(a, b, (4f + 6f * twist) * d, s[0] + t * 0.05f, 0.75f)
    }
    // Tiny gold sparks of adinkra-like dots between them.
    for ((i, s) in seeds.drop(20).take(24).withIndex()) {
        val x = size.width * s[0]
        val y = wrap(s[1] - t * 0.01f) * size.height
        val tw = sin(t * (1f + s[2] * 2f) + i).coerceAtLeast(0f)
        drawCircle(Color(0xFFFFB830), radius = (0.8f + s[4]) * d, center = Offset(x, y), alpha = 0.6f * tw)
    }
}

/** Paper sky lanterns rising and swaying, smaller (further away) ones fainter. */
internal fun DrawScope.skyLanterns(seeds: List<FloatArray>, t: Float) {
    val d = density
    val list = seeds.take(14).withIndex().sortedBy { it.value[4] }
    for ((i, s) in list) {
        val k = wrap(s[1] + t * (0.01f + s[2] * 0.012f))
        val y = size.height * (1.08f - k * 1.2f)
        val x = size.width * s[0] + sin(t * (0.3f + s[3] * 0.4f) + i) * 20f * d
        val depth = 0.45f + s[4] * 0.55f
        val r = 11f * d * depth
        val fade = (k / 0.1f).coerceIn(0f, 1f) * ((1f - k) / 0.25f).coerceIn(0f, 1f)
        rotate(sin(t * 0.9f + i) * 6f, pivot = Offset(x, y)) {
            skyLantern(Offset(x, y), r, t + i, (0.35f + 0.6f * depth) * fade, if (i % 3 == 0) Color(0xFFFF8A3D) else Color(0xFFFFB040))
        }
    }
}
