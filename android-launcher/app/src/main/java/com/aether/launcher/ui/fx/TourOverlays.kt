package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.aether.launcher.data.ScreenFx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * The world tour's screen overlays. Like the others, every piece is a pure function of time
 * and its seed (s[0..4] in 0..1), so the layer keeps no state.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f
private const val TAU = (PI * 2).toFloat()

/** Draws [fx] if it is one of the world tour's overlays; returns false if it isn't. */
internal fun DrawScope.drawTourOverlay(fx: ScreenFx, seeds: List<FloatArray>, t: Float): Boolean {
    when (fx) {
        ScreenFx.SPRINKLES -> sprinkles(seeds, t)
        ScreenFx.CLOUDS -> clouds(seeds, t)
        ScreenFx.LIGHT_TRAILS -> lightTrails(seeds, t)
        ScreenFx.BUTTERFLIES -> butterflies(seeds, t)
        ScreenFx.ASTEROIDS -> asteroids(seeds, t)
        ScreenFx.CONSTELLATIONS -> constellations(seeds, t)
        ScreenFx.SANDSTORM -> sandstorm(seeds, t)
        ScreenFx.ROUTES -> routes(seeds, t)
        ScreenFx.DATA_PULSES -> dataPulses(seeds, t)
        ScreenFx.FALLING_LEAVES -> fallingLeaves(seeds, t)
        ScreenFx.FISH_SCHOOL -> fishSchool(seeds, t)
        ScreenFx.PTEROS -> pteros(seeds, t)
        else -> return false
    }
    return true
}

private fun DrawScope.sprinkles(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(48).withIndex()) {
        val y = wrap(s[1] + t * (0.03f + s[2] * 0.03f)) * size.height
        val x = s[0] * size.width + sin(t * (1f + s[3]) + i) * 8f * d
        val ang = t * (2f + s[4] * 4f) + i
        val len = 5f * d
        val dir = Offset(cos(ang), sin(ang)) * len
        val c = Offset(x, y)
        drawLine(TreatColors[i.mod(TreatColors.size)], c - dir, c + dir, strokeWidth = 2.6f * d, cap = StrokeCap.Round, alpha = 0.85f)
    }
}

private fun DrawScope.clouds(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(6).withIndex()) {
        val r = (40f + s[2] * 50f) * d
        val x = wrap(s[0] + t * (0.004f + s[3] * 0.006f)) * (size.width + r * 4f) - r * 2f
        val y = size.height * (0.12f + s[1] * 0.7f)
        cloud(Offset(x, y), r, 0.22f + s[4] * 0.15f)
        if (i == 0) {
            val k = wrap(t / 15f)
            if (k < 0.5f) paperPlane(Offset(-20f * d + k * 2f * (size.width + 40f * d), size.height * 0.3f + sin(t * 2f) * 10f * d), 8f * d, sin(t * 2f) * 0.1f, Color.White, 0.8f)
        }
    }
}

private fun DrawScope.lightTrails(seeds: List<FloatArray>, t: Float) {
    val d = density
    val w = size.width
    for ((i, s) in seeds.take(14).withIndex()) {
        val right = i % 2 == 0
        val len = (120f + s[2] * 140f) * d
        val k = wrap(s[0] + t * (0.18f + s[3] * 0.22f))
        val head = if (right) -len + k * (w + len * 2f) else w + len - k * (w + len * 2f)
        val tail = if (right) head - len else head + len
        val y = size.height * (0.1f + s[1] * 0.85f)
        val color = if (right) Color(0xFFFFF1B8) else Color(0xFFFF2E3A)
        val from = minOf(head, tail)
        val to = maxOf(head, tail).coerceAtLeast(from + 1f)
        val brush = Brush.horizontalGradient(
            if (right) listOf(Color.Transparent, color) else listOf(color, Color.Transparent),
            startX = from, endX = to,
        )
        drawLine(brush, Offset(from, y), Offset(to, y), strokeWidth = (1.5f + s[4] * 2.5f) * d, cap = StrokeCap.Round, alpha = 0.7f)
    }
}

private fun DrawScope.butterflies(seeds: List<FloatArray>, t: Float) {
    val d = density
    val colors = listOf(Color(0xFFFFB347), Color(0xFF5FD3FF), Color(0xFFFF7AB6), Color(0xFFFFE066), Color(0xFFB57BFF))
    for ((i, s) in seeds.take(10).withIndex()) {
        val x = size.width * (s[0] + 0.1f * sin(t * (0.25f + s[2] * 0.3f) + i * 2f))
        val y = size.height * wrap(s[1] - t * (0.006f + s[3] * 0.01f)) + sin(t * 2f + i) * 14f * d
        butterfly(Offset(x, y), (6f + s[4] * 4f) * d, sin(t * (10f + s[2] * 6f) + i), colors[i.mod(colors.size)], 0.85f)
    }
}

private fun DrawScope.asteroids(seeds: List<FloatArray>, t: Float) {
    val d = density
    val rock = Path()
    for ((i, s) in seeds.take(16).withIndex()) {
        val r = (4f + s[2] * 10f) * d
        val x = wrap(s[0] + t * (0.006f + s[3] * 0.01f)) * (size.width + r * 4f) - r * 2f
        val y = wrap(s[1] + t * (0.003f + s[4] * 0.004f)) * size.height
        val c = Offset(x, y)
        rock.reset()
        for (j in 0 until 7) {
            val ang = j * TAU / 7f
            val rr = r * (0.7f + 0.3f * ((s[(j % 5)] * 7f + j * 0.37f) % 1f))
            val p = c + Offset(cos(ang), sin(ang)) * rr
            if (j == 0) rock.moveTo(p.x, p.y) else rock.lineTo(p.x, p.y)
        }
        rock.close()
        rotate(t * (20f + s[4] * 40f) + i * 40f, pivot = c) {
            drawPath(rock, Color(0xFF8A7A6A), alpha = 0.85f)
            drawCircle(Color(0xFF5A4A3E), radius = r * 0.22f, center = c + Offset(r * 0.2f, -r * 0.1f), alpha = 0.8f)
        }
    }
}

private fun DrawScope.constellations(seeds: List<FloatArray>, t: Float) {
    val d = density
    val stars = seeds.take(24).map { Offset(it[0] * size.width, it[1] * size.height) }
    for (i in 0 until stars.size - 1 step 2) {
        val a = (sin(t * 0.4f + i) * 0.5f + 0.5f).let { it * it }
        if ((stars[i] - stars[i + 1]).getDistance() < size.width * 0.45f) {
            drawLine(Color(0xFFB0C8FF), stars[i], stars[i + 1], strokeWidth = 1f * d, alpha = 0.35f * a)
        }
    }
    for ((i, c) in stars.withIndex()) {
        val tw = 0.5f + 0.5f * sin(t * (1.5f + seeds[i][2] * 2f) + i)
        val r = (3f + seeds[i][3] * 4f) * d * tw
        drawLine(Color.White, c - Offset(r, 0f), c + Offset(r, 0f), strokeWidth = 1f * d, cap = StrokeCap.Round, alpha = 0.8f * tw)
        drawLine(Color.White, c - Offset(0f, r), c + Offset(0f, r), strokeWidth = 1f * d, cap = StrokeCap.Round, alpha = 0.8f * tw)
        drawCircle(Color(0xFFCFE0FF), radius = 1.6f * d, center = c, alpha = 0.9f)
    }
}

private fun DrawScope.sandstorm(seeds: List<FloatArray>, t: Float) {
    val d = density
    val w = size.width
    for ((i, s) in seeds.withIndex()) {
        val x = wrap(s[0] + t * (0.08f + s[2] * 0.12f)) * w
        val y = s[1] * size.height + sin(t * 2f + s[3] * 6f) * 8f * d
        drawCircle(if (i % 3 == 0) Color(0xFFFFE0A3) else Color(0xFFE8A85A), radius = (0.8f + s[4] * 1.4f) * d, center = Offset(x, y), alpha = 0.7f)
    }
    for (i in 0 until 3) {
        val y = size.height * (0.3f + i * 0.22f)
        val x = wrap(t * 0.05f + i * 0.37f) * (w + 400f * d) - 200f * d
        drawOval(Color(0xFFFFE0A3), topLeft = Offset(x - 200f * d, y - 10f * d), size = Size(400f * d, 20f * d), alpha = 0.1f)
    }
}

private fun DrawScope.routes(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (i in 0 until 5) {
        val s = seeds[i]
        val p0 = Offset(s[0] * size.width, s[1] * size.height)
        val p1 = Offset(s[2] * size.width, s[3] * size.height)
        val ctrl = Offset((p0.x + p1.x) / 2f, minOf(p0.y, p1.y) - (40f + s[4] * 80f) * d)
        val k = wrap(t / (7f + i) + s[4])
        val drawn = (k / 0.5f).coerceAtMost(1f)
        val fade = if (k > 0.8f) (1f - k) / 0.2f else 1f
        val dots = 20
        for (j in 0..dots) {
            val f = j / dots.toFloat()
            if (f > drawn || j % 2 == 1) continue
            val p = Offset(
                (1 - f) * (1 - f) * p0.x + 2 * (1 - f) * f * ctrl.x + f * f * p1.x,
                (1 - f) * (1 - f) * p0.y + 2 * (1 - f) * f * ctrl.y + f * f * p1.y,
            )
            drawCircle(Color(0xFFFF7A5A), radius = 1.8f * d, center = p, alpha = 0.8f * fade)
        }
        if (drawn >= 1f) mapPin(p1, 5f * d, Color(0xFFFF5A4E), fade)
    }
}

private fun DrawScope.dataPulses(seeds: List<FloatArray>, t: Float) {
    val d = density
    val cell = 26f * d
    for ((i, s) in seeds.take(16).withIndex()) {
        val horizontal = i % 2 == 0
        val k = wrap(s[0] + t * (0.06f + s[2] * 0.1f))
        val color = if (i % 3 == 0) Color(0xFF00C2FF) else Color(0xFF2EFFB0)
        if (horizontal) {
            val y = (floor(s[1] * size.height / cell) + 0.5f) * cell
            val x = k * (size.width + 80f * d) - 40f * d
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, color), startX = x - 50f * d, endX = x), Offset(x - 50f * d, y), Offset(x, y), strokeWidth = 2f * d, alpha = 0.8f)
            glow(Offset(x, y), 10f * d, color, 0.7f)
        } else {
            val x = (floor(s[1] * size.width / cell) + 0.5f) * cell
            val y = k * (size.height + 80f * d) - 40f * d
            drawLine(Brush.verticalGradient(listOf(Color.Transparent, color), startY = y - 50f * d, endY = y), Offset(x, y - 50f * d), Offset(x, y), strokeWidth = 2f * d, alpha = 0.8f)
            glow(Offset(x, y), 10f * d, color, 0.7f)
        }
    }
    for ((i, s) in seeds.drop(16).take(14).withIndex()) {
        val y = wrap(s[1] - t * (0.01f + s[2] * 0.02f)) * size.height
        artText(if (i % 2 == 0) "1" else "0", Offset(s[0] * size.width, y), 10f * d, Color(0xFF2EFFB0), 0.25f + 0.2f * sin(t * 3f + i))
    }
}

private fun DrawScope.fallingLeaves(seeds: List<FloatArray>, t: Float) {
    val d = density
    val colors = listOf(Color(0xFF6FCF4A), Color(0xFF3FA83A), Color(0xFFFFB347), Color(0xFFE0603A), Color(0xFFB8FF7A))
    for ((i, s) in seeds.take(22).withIndex()) {
        val y = wrap(s[1] + t * (0.02f + s[2] * 0.025f)) * size.height
        val x = s[0] * size.width + sin(t * (0.8f + s[3]) + i) * 30f * d
        val c = Offset(x, y)
        rotate(sin(t * (1.5f + s[4]) + i) * 70f + i * 30f, pivot = c) { leaf(c, (5f + s[4] * 4f) * d, colors[i.mod(colors.size)], 0.85f) }
    }
}

private fun DrawScope.fishSchool(seeds: List<FloatArray>, t: Float) {
    val d = density
    val w = size.width
    for (school in 0..1) {
        val dir = if (school == 0) 1f else -1f
        val k = wrap(t / (18f + school * 5f) + school * 0.5f)
        val cx = if (dir > 0f) -80f * d + k * (w + 160f * d) else w + 80f * d - k * (w + 160f * d)
        val cy = size.height * (0.35f + school * 0.25f) + sin(k * TAU * 2f) * 40f * d
        for ((i, s) in seeds.drop(school * 18).take(18).withIndex()) {
            val o = Offset((s[0] - 0.5f) * 110f * d, (s[1] - 0.5f) * 60f * d + sin(t * 3f + i) * 4f * d)
            fish(Offset(cx, cy) + o, (4f + s[2] * 2f) * d, dir, t + i, if (school == 0) Color(0xFFFFD84F) else Color(0xFF5FD3FF), 0.85f)
        }
    }
    for ((i, s) in seeds.drop(40).take(10).withIndex()) {
        val y = wrap(s[1] - t * (0.03f + s[2] * 0.03f)) * size.height
        val x = s[0] * size.width + sin(t * 2f + i) * 6f * d
        drawCircle(Color.White, radius = (2f + s[3] * 3f) * d, center = Offset(x, y), alpha = 0.5f, style = Stroke(1f * d))
    }
}

private fun DrawScope.pteros(seeds: List<FloatArray>, t: Float) {
    val d = density
    for ((i, s) in seeds.take(5).withIndex()) {
        val k = wrap(s[0] + t * (0.01f + s[2] * 0.012f))
        val x = k * (size.width + 100f * d) - 50f * d
        val y = size.height * (0.1f + s[1] * 0.5f) + sin(t * 0.7f + i) * 20f * d
        ptero(Offset(x, y), (9f + s[3] * 8f) * d, sin(t * (2f + s[4] * 2f) + i), Color(0xFF3A1A10), 0.7f)
    }
}
