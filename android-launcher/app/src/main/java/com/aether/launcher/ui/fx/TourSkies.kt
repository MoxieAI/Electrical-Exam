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
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * The world tour's skies: a snack bar, blue skies, a night drive, a safari, the solar system,
 * the constellations, the pyramids, an explorer's map, a circuit board, a forest, a coral reef
 * and a dino valley. Like every sky they are pure functions of time, so the live wallpaper
 * paints the same picture. [drawTourSky] is the far layer (behind the glows) and
 * [drawTourGround] the near one.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f
private const val TAU = (PI * 2).toFloat()

/** The far layer of every world-tour sky; each part fades with its palette weight. */
internal fun DrawScope.drawTourSky(t: Float, p: Palette, far: Offset) {
    if (p.diner > 0.01f) dinerSky(t, p.diner, far)
    if (p.skies > 0.01f) blueSky(t, p.skies, far)
    if (p.highway > 0.01f) citySky(t, p.highway, far)
    if (p.safari > 0.01f) safariSky(t, p.safari, far)
    if (p.orrery > 0.01f) orrerySky(t, p.orrery, far)
    if (p.stargaze > 0.01f) starSky(t, p.stargaze, far)
    if (p.dunes > 0.01f) desertSky(t, p.dunes, far)
    if (p.atlas > 0.01f) mapSky(t, p.atlas, far)
    if (p.circuit > 0.01f) boardSky(t, p.circuit)
    if (p.forest > 0.01f) forestSky(t, p.forest, far)
    if (p.reef > 0.01f) reefSky(t, p.reef, far)
    if (p.dino > 0.01f) dinoSky(t, p.dino, far)
}

/** The near layer: tablecloths, roads, herds, dunes, islands, trees, coral and ferns. */
internal fun DrawScope.drawTourGround(t: Float, p: Palette) {
    if (p.diner > 0.01f) dinerGround(p.diner)
    if (p.skies > 0.01f) cloudSea(t, p.skies)
    if (p.highway > 0.01f) highway(t, p.highway)
    if (p.safari > 0.01f) savanna(t, p.safari)
    if (p.orrery > 0.01f) planetHorizon(p.orrery)
    if (p.stargaze > 0.01f) campHill(t, p.stargaze)
    if (p.dunes > 0.01f) dunes(t, p.dunes)
    if (p.atlas > 0.01f) islands(t, p.atlas)
    if (p.circuit > 0.01f) boardParts(t, p.circuit)
    if (p.forest > 0.01f) woods(t, p.forest)
    if (p.reef > 0.01f) reefFloor(t, p.reef)
    if (p.dino > 0.01f) jungle(t, p.dino)
}

// ---------------- Snack bar ----------------

private fun DrawScope.dinerSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    // Soft polka dots on the wall.
    val step = 34f * d
    var y = step * 0.5f
    var row = 0
    while (y < h * 0.8f) {
        var x = if (row % 2 == 0) step * 0.5f else step
        while (x < w) {
            drawCircle(Color.White, radius = 4f * d, center = Offset(x, y), alpha = 0.12f * a)
            x += step
        }
        y += step
        row++
    }
    // A giant donut for a sun, turning slowly.
    val sc = Offset(w * 0.76f, h * 0.3f) + shift * 0.5f
    glow(sc, 120f * d, Color(0xFFFF8FC8), 0.45f * a)
    rotate(t * 6f, pivot = sc) { donut(sc, 56f * d, Color(0xFFFF6FB0), a) }
    // Treats bobbing in the air.
    val rnd = Random(41)
    repeat(7) { i ->
        val x = w * (0.06f + rnd.nextFloat() * 0.88f)
        val yy = h * (0.36f + rnd.nextFloat() * 0.38f) + sin(t * (0.6f + rnd.nextFloat() * 0.5f) + i) * 10f * d
        val r = (13f + rnd.nextFloat() * 10f) * d
        val c = Offset(x, yy) + shift
        rotate(sin(t * 0.5f + i * 1.7f) * 16f, pivot = c) { treat(i, c, r, TreatColors[i.mod(TreatColors.size)], 0.9f * a) }
    }
}

private fun DrawScope.dinerGround(a: Float) {
    val w = size.width
    val h = size.height
    val top = h * 0.8f
    drawRect(Color.White, topLeft = Offset(0f, top), size = Size(w, h - top), alpha = a)
    val rows = 6
    val cols = 12
    val cell = Path()
    for (r in 0 until rows) {
        val f0 = (r / rows.toFloat()).let { it * it }
        val f1 = ((r + 1) / rows.toFloat()).let { it * it }
        val y0 = top + (h - top) * f0
        val y1 = top + (h - top) * f1
        val s0 = 0.75f + 0.6f * f0
        val s1 = 0.75f + 0.6f * f1
        for (c in -2 until cols + 2) {
            if ((r + c) % 2 != 0) continue
            val u0 = (c / cols.toFloat() - 0.5f)
            val u1 = ((c + 1) / cols.toFloat() - 0.5f)
            cell.reset()
            cell.moveTo(w / 2f + u0 * w * s0, y0)
            cell.lineTo(w / 2f + u1 * w * s0, y0)
            cell.lineTo(w / 2f + u1 * w * s1, y1)
            cell.lineTo(w / 2f + u0 * w * s1, y1)
            cell.close()
            drawPath(cell, Color(0xFFE0303C), alpha = 0.9f * a)
        }
    }
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent), startY = top, endY = top + 18f * density), topLeft = Offset(0f, top), size = Size(w, 18f * density), alpha = a)
}

// ---------------- Blue skies ----------------

private fun DrawScope.blueSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.82f, h * 0.14f) + shift * 0.4f
    glow(sun, 110f * d, Color(0xFFFFF1A8), 0.7f * a)
    drawCircle(Color(0xFFFFF6C8), radius = 30f * d, center = sun, alpha = a)
    for (i in 0 until 12) {
        val ang = i * TAU / 12f + t * 0.05f
        drawLine(Color(0xFFFFF1A8), sun + Offset(cos(ang), sin(ang)) * (40f * d), sun + Offset(cos(ang), sin(ang)) * (54f * d), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = 0.6f * a)
    }
    val rnd = Random(12)
    repeat(5) { i ->
        val r = (36f + rnd.nextFloat() * 34f) * d
        val x = wrap(rnd.nextFloat() + t * 0.004f * (1f + i * 0.35f)) * (w + r * 4f) - r * 2f
        val y = h * (0.2f + rnd.nextFloat() * 0.45f)
        cloud(Offset(x, y) + shift * (0.3f + i * 0.1f), r, 0.75f * a)
    }
    // A jet drawing a contrail high up, every 12 seconds.
    val kj = wrap(t / 12f)
    if (kj < 0.6f) {
        val f = kj / 0.6f
        val y = h * 0.22f
        val x = -30f * d + f * (w + 60f * d)
        drawLine(Color.White, Offset(-30f * d, y + 2f * d), Offset(x - 12f * d, y + 2f * d), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = 0.55f * a * (1f - f * 0.5f))
        paperPlane(Offset(x, y), 9f * d, 0f, Color.White, a)
    }
    // Hot-air balloons drifting.
    balloon(Offset(w * 0.2f, h * 0.47f + sin(t * 0.4f) * 12f * d) + shift, 20f * d, listOf(Color(0xFFFF5A4E), Color(0xFFFFD84F)), 0.95f * a)
    balloon(Offset(w * 0.66f, h * 0.6f + sin(t * 0.33f + 2f) * 10f * d) + shift, 14f * d, listOf(Color(0xFF4FA8FF), Color.White), 0.9f * a)
    // A little plane towing a banner, every 20 seconds.
    val kb = wrap(t / 20f + 0.5f)
    if (kb < 0.55f) {
        val f = kb / 0.55f
        val y = h * 0.36f + sin(f * 9f) * 8f * d
        val x = -40f * d + f * (w + 260f * d)
        val bw = 110f * d
        val bh = 26f * d
        val bl = x - 40f * d - bw
        drawLine(Color(0xFF6B7385), Offset(x - 14f * d, y), Offset(bl + bw, y), strokeWidth = 1f * d, alpha = a)
        val flag = Path().apply {
            moveTo(bl, y - bh / 2f + sin(t * 6f) * 3f * d)
            quadraticTo(bl + bw / 2f, y - bh / 2f + sin(t * 6f + 2f) * 4f * d, bl + bw, y - bh / 2f)
            lineTo(bl + bw, y + bh / 2f)
            quadraticTo(bl + bw / 2f, y + bh / 2f + sin(t * 6f + 2f) * 4f * d, bl, y + bh / 2f + sin(t * 6f) * 3f * d)
            close()
        }
        drawPath(flag, Color.White, alpha = 0.95f * a)
        artText("HELLO!", Offset(bl + bw / 2f, y), 14f * d, Color(0xFFFF5A4E), a)
        propPlane(Offset(x, y), 18f * d, t, Color(0xFFFF5A4E), a)
    }
}

private fun DrawScope.cloudSea(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    for (layer in 0..1) {
        val y = h * (0.86f + layer * 0.06f)
        val r = (56f + layer * 18f) * d
        val n = (w / (r * 1.3f)).toInt() + 3
        for (i in 0 until n) {
            val x = wrap(i / n.toFloat() + t * 0.003f * (layer + 1)) * (w + r * 2f) - r
            cloud(Offset(x, y + sin(i * 2.1f) * 8f * d), r, a, if (layer == 0) Color(0xFFE6F2FF) else Color.White)
        }
    }
}

// ---------------- Night drive ----------------

private fun DrawScope.citySky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val moon = Offset(w * 0.8f, h * 0.15f) + shift * 0.4f
    glow(moon, 70f * d, Color(0xFFFFE8D0), 0.35f * a)
    drawCircle(Color(0xFFFFF1E0), radius = 20f * d, center = moon, alpha = a)
    val base = h * 0.76f
    for (layer in 0..1) {
        val rnd = Random(60 + layer)
        var x = -10f * d + shift.x * (layer + 1)
        val color = if (layer == 0) Color(0xFF2A1A48) else Color(0xFF120A24)
        while (x < w + 10f * d) {
            val bw = (26f + rnd.nextFloat() * 34f) * d
            val bh = (if (layer == 0) 90f else 50f) * d + rnd.nextFloat() * (if (layer == 0) 170f else 120f) * d
            drawRect(color, topLeft = Offset(x, base - bh), size = Size(bw - 3f * d, bh), alpha = a)
            if (layer == 1) {
                var wy = base - bh + 8f * d
                var k = 0
                while (wy < base - 6f * d) {
                    var wx = x + 5f * d
                    while (wx < x + bw - 10f * d) {
                        val on = hash01((x + wx * 3f + wy).toInt() + (t / 7f).toInt() * 13 + k) > 0.55f
                        if (on) drawRect(if (k % 3 == 0) Color(0xFF7DF9FF) else Color(0xFFFFD27A), topLeft = Offset(wx, wy), size = Size(4f * d, 5f * d), alpha = 0.75f * a)
                        wx += 9f * d
                        k++
                    }
                    wy += 11f * d
                }
            }
            x += bw
        }
    }
}

private fun DrawScope.highway(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val top = h * 0.76f
    val bottom = h * 0.92f
    drawRect(Color(0xFF15121F), topLeft = Offset(0f, top), size = Size(w, bottom - top), alpha = a)
    drawRect(Color(0xFF08060E), topLeft = Offset(0f, bottom), size = Size(w, h - bottom), alpha = a)
    drawLine(Color(0xFFFF2E63), Offset(0f, top), Offset(w, top), strokeWidth = 2f * d, alpha = 0.8f * a)
    // Streetlamps going by.
    val gap = 130f * d
    val off = (t * 70f * d) % gap
    var lx = -off
    while (lx < w + gap) {
        drawLine(Color(0xFF3A3450), Offset(lx, top), Offset(lx, top - 70f * d), strokeWidth = 3f * d, alpha = a)
        drawLine(Color(0xFF3A3450), Offset(lx, top - 70f * d), Offset(lx + 16f * d, top - 70f * d), strokeWidth = 3f * d, alpha = a)
        glow(Offset(lx + 16f * d, top - 66f * d), 40f * d, Color(0xFFFFC870), 0.45f * a)
        drawCircle(Color(0xFFFFE8B0), radius = 3.5f * d, center = Offset(lx + 16f * d, top - 66f * d), alpha = a)
        lx += gap
    }
    // Lane dashes.
    val mid = (top + bottom) / 2f
    val dash = 46f * d
    val doff = (t * 160f * d) % dash
    var dx = -doff
    while (dx < w) {
        drawLine(Color(0xFFFFE08A), Offset(dx, mid), Offset(dx + dash * 0.5f, mid), strokeWidth = 2.5f * d, alpha = 0.8f * a)
        dx += dash
    }
    // Cars, two lanes going opposite ways.
    val colors = listOf(Color(0xFFFF2E63), Color(0xFF2EE6FF), Color(0xFFFFB020), Color(0xFFB57BFF))
    for (i in 0 until 4) {
        val right = i % 2 == 0
        val speed = 0.07f + i * 0.015f
        val k = wrap(t * speed + i * 0.27f)
        val len = 64f * d
        val x = if (right) -len + k * (w + len * 2f) else w + len - k * (w + len * 2f)
        val y = if (right) bottom - 6f * d else mid - 4f * d
        car(Offset(x, y), len, colors[i], if (right) 1f else -1f, t, a)
    }
}

// ---------------- Safari ----------------

private fun DrawScope.safariSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sc = Offset(w * 0.5f, h * 0.66f) + shift * 0.3f
    val r = 96f * d
    glow(sc, r * 2.6f, Color(0xFFFFB347), 0.5f * a)
    drawCircle(radialBrush(listOf(Color(0xFFFFF1B8), Color(0xFFFFB347), Color(0xFFFF7A3D)), center = sc, radius = r), radius = r, center = sc, alpha = a)
    for (i in 0 until 4) {
        val y = sc.y + r * (0.15f + i * 0.2f)
        drawLine(Color(0xFFFF8A4A), Offset(sc.x - r, y), Offset(sc.x + r, y), strokeWidth = (2f + i) * d, alpha = 0.55f * a)
    }
    // Birds crossing.
    val rnd = Random(9)
    repeat(6) { i ->
        val x = wrap(rnd.nextFloat() + t * (0.012f + rnd.nextFloat() * 0.01f)) * (w + 40f * d) - 20f * d
        val y = h * (0.22f + rnd.nextFloat() * 0.2f) + sin(t * 1.5f + i) * 6f * d
        val s = (5f + rnd.nextFloat() * 4f) * d
        val flap = sin(t * 7f + i * 2f) * s * 0.5f
        val bird = Path().apply {
            moveTo(x - s, y - flap)
            quadraticTo(x - s * 0.4f, y - s * 0.4f, x, y)
            quadraticTo(x + s * 0.4f, y - s * 0.4f, x + s, y - flap)
        }
        drawPath(bird, Color(0xFF2A0F1E), alpha = 0.8f * a, style = Stroke(1.6f * d, cap = StrokeCap.Round))
    }
}

private fun DrawScope.savanna(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val horizon = h * 0.75f
    val ink = Color(0xFF2A0F1E)
    val ground = Path().apply {
        moveTo(0f, horizon + 6f * d)
        var x = 0f
        while (x <= w) {
            lineTo(x, horizon + sin(x / w * 5f) * 6f * d)
            x += 12f * d
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(ground, ink, alpha = a)
    acacia(Offset(w * 0.12f, horizon + 2f * d), 112f * d, ink, a)
    acacia(Offset(w * 0.8f, horizon), 76f * d, ink, a)
    acacia(Offset(w * 0.97f, horizon), 54f * d, ink, a)
    // The herd walks by.
    val k = wrap(t / 80f)
    val span = w + 260f * d
    giraffe(Offset(k * span - 120f * d, horizon + 2f * d), 82f * d, t, ink, a)
    elephant(Offset(wrap(k + 0.35f) * span - 120f * d, horizon + 3f * d), 46f * d, t, ink, a)
    elephant(Offset(wrap(k + 0.39f) * span - 120f * d, horizon + 3f * d), 30f * d, t + 0.7f, ink, a)
    // Grass tufts along the bottom.
    val rnd = Random(17)
    repeat(14) {
        val x = rnd.nextFloat() * w
        val y = h * (0.86f + rnd.nextFloat() * 0.12f)
        for (j in -2..2) drawLine(Color(0xFF4A1F2E), Offset(x, y), Offset(x + j * 4f * d + sin(t + it) * 2f * d, y - (10f + abs(j) * -2f + 6f) * d), strokeWidth = 1.5f * d, alpha = a)
    }
}

// ---------------- Solar system ----------------

private fun DrawScope.orrerySky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.5f, h * 0.5f) + shift * 0.5f
    class Orb(val rx: Float, val speed: Float, val r: Float, val light: Color, val dark: Color, val ring: Boolean, val bands: Boolean, val moon: Boolean)
    val orbs = listOf(
        Orb(0.2f, 0.32f, 5f, Color(0xFFFFB08A), Color(0xFF8A3A1A), false, false, false),
        Orb(0.3f, 0.21f, 8f, Color(0xFF8FE0FF), Color(0xFF1A5A8A), false, false, true),
        Orb(0.42f, 0.14f, 13f, Color(0xFFFFD8A0), Color(0xFFB0602A), false, true, false),
        Orb(0.54f, 0.1f, 10f, Color(0xFFFFE8B0), Color(0xFF9A7A3A), true, false, false),
        Orb(0.66f, 0.07f, 7f, Color(0xFFBFE6FF), Color(0xFF3A5AA8), false, false, false),
    )
    val tilt = 0.36f
    for (o in orbs) {
        val rx = w * o.rx
        drawOval(Color.White, topLeft = Offset(sun.x - rx, sun.y - rx * tilt), size = Size(rx * 2f, rx * tilt * 2f), alpha = 0.1f * a, style = Stroke(1f * d))
    }
    fun drawOrb(o: Orb, i: Int) {
        val ang = t * o.speed + i * 1.7f
        val rx = w * o.rx
        val c = sun + Offset(cos(ang) * rx, sin(ang) * rx * tilt)
        val depth = 0.85f + 0.15f * sin(ang)
        planet(c, o.r * d * depth, o.light, o.dark, a, ring = o.ring, bands = o.bands)
        if (o.moon) {
            val ma = t * 1.3f
            drawCircle(Color(0xFFDDDDE8), radius = 2.2f * d, center = c + Offset(cos(ma) * 15f * d, sin(ma) * 6f * d), alpha = a)
        }
    }
    for ((i, o) in orbs.withIndex()) if (sin(t * o.speed + i * 1.7f) < 0f) drawOrb(o, i)
    glow(sun, 90f * d, Color(0xFFFFB347), 0.7f * a)
    drawCircle(radialBrush(listOf(Color(0xFFFFF6D0), Color(0xFFFFB347), Color(0xFFFF7A1A)), center = sun, radius = 26f * d), radius = 26f * d, center = sun, alpha = a)
    for ((i, o) in orbs.withIndex()) if (sin(t * o.speed + i * 1.7f) >= 0f) drawOrb(o, i)
}

private fun DrawScope.planetHorizon(a: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h + w * 1.05f)
    val r = w * 1.2f
    drawCircle(radialBrush(listOf(Color(0xFF6FB8FF), Color(0xFF2A3A8A), Color(0xFF0A0A2A)), center = Offset(c.x - r * 0.2f, c.y - r), radius = r * 1.2f), radius = r, center = c, alpha = a)
    drawCircle(Color(0xFF8FD8FF), radius = r, center = c, alpha = 0.5f * a, style = Stroke(3f * density))
    glow(Offset(w * 0.5f, h - (r - w * 1.05f)), w * 0.6f, Color(0xFF6FB8FF), 0.25f * a)
}

// ---------------- Constellations ----------------

/** Invented star patterns: points in a unit box and the lines between them. */
private val Patterns: List<Pair<List<Offset>, List<Pair<Int, Int>>>> = listOf(
    listOf(Offset(0f, 0.6f), Offset(0.3f, 0.2f), Offset(0.55f, 0.45f), Offset(0.8f, 0.1f), Offset(1f, 0.5f)) to listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4),
    listOf(Offset(0.5f, 0f), Offset(0.2f, 0.4f), Offset(0.8f, 0.4f), Offset(0.35f, 1f), Offset(0.65f, 1f), Offset(0.5f, 0.55f)) to listOf(0 to 1, 0 to 2, 1 to 5, 2 to 5, 5 to 3, 5 to 4),
    listOf(Offset(0f, 0f), Offset(0.4f, 0.1f), Offset(0.6f, 0.5f), Offset(1f, 0.6f), Offset(0.5f, 1f)) to listOf(0 to 1, 1 to 2, 2 to 3, 2 to 4),
    listOf(Offset(0.1f, 0.8f), Offset(0.3f, 0.3f), Offset(0.7f, 0.2f), Offset(0.9f, 0.7f), Offset(0.5f, 0.95f)) to listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 0),
)

private fun DrawScope.starSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    // The milky way: a soft band of glow and dust across the sky.
    val rnd = Random(77)
    repeat(28) {
        val f = rnd.nextFloat()
        val c = Offset(f * w, h * (0.62f - f * 0.48f)) + Offset(0f, (rnd.nextFloat() - 0.5f) * 70f * d) + shift * 0.5f
        glow(c, (34f + rnd.nextFloat() * 40f) * d, if (it % 3 == 0) Color(0xFFB0A0FF) else Color(0xFFCFE0FF), 0.08f * a)
    }
    repeat(90) {
        val f = rnd.nextFloat()
        val c = Offset(f * w, h * (0.62f - f * 0.48f)) + Offset(0f, (rnd.nextFloat() - 0.5f) * 90f * d) + shift * 0.5f
        drawCircle(Color.White, radius = 0.8f * d, center = c, alpha = 0.5f * a * (0.5f + 0.5f * sin(t * 2f + it)))
    }
    // Constellations draw themselves, then fade, one after another.
    val spots = listOf(Offset(0.08f, 0.3f), Offset(0.6f, 0.2f), Offset(0.1f, 0.58f), Offset(0.58f, 0.52f))
    for ((i, pat) in Patterns.withIndex()) {
        val (pts, lines) = pat
        val box = Offset(w * spots[i].x, h * spots[i].y) + shift * 0.6f
        val bw = w * 0.32f
        val bh = h * 0.14f
        fun at(p: Offset) = Offset(box.x + p.x * bw, box.y + p.y * bh)
        val k = wrap(t / 16f + i * 0.25f)
        val draw = (k / 0.3f).coerceIn(0f, 1f)
        val fade = if (k > 0.8f) (1f - k) / 0.2f else 1f
        for ((j, line) in lines.withIndex()) {
            val local = (draw * lines.size - j).coerceIn(0f, 1f)
            if (local <= 0f) continue
            val p0 = at(pts[line.first])
            val p1 = at(pts[line.second])
            drawLine(Color(0xFFB0C8FF), p0, p0 + (p1 - p0) * local, strokeWidth = 1.2f * d, alpha = 0.55f * a * fade)
        }
        for ((j, pt) in pts.withIndex()) {
            val c = at(pt)
            val tw = 0.6f + 0.4f * sin(t * 3f + j + i * 2f)
            glow(c, 10f * d, Color(0xFFCFE0FF), 0.6f * a * tw)
            drawCircle(Color.White, radius = 2.2f * d * tw, center = c, alpha = a)
        }
    }
}

private fun DrawScope.campHill(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val ink = Color(0xFF040817)
    val hill = Path().apply {
        moveTo(0f, h * 0.86f)
        quadraticTo(w * 0.3f, h * 0.76f, w * 0.6f, h * 0.84f)
        quadraticTo(w * 0.85f, h * 0.9f, w, h * 0.82f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(hill, ink, alpha = a)
    telescope(Offset(w * 0.3f, h * 0.805f), 46f * d, ink, a)
    // A tent glowing from inside, with a little fire.
    val tent = Offset(w * 0.6f, h * 0.84f)
    glow(tent + Offset(0f, -14f * d), 60f * d, Color(0xFFFFB347), 0.3f * a)
    drawPath(Path().apply {
        moveTo(tent.x - 28f * d, tent.y)
        lineTo(tent.x, tent.y - 34f * d)
        lineTo(tent.x + 28f * d, tent.y)
        close()
    }, Color(0xFF3A2A5A), alpha = a)
    drawPath(Path().apply {
        moveTo(tent.x - 9f * d, tent.y)
        lineTo(tent.x, tent.y - 22f * d)
        lineTo(tent.x + 9f * d, tent.y)
        close()
    }, Color(0xFFFFC870), alpha = 0.9f * a)
    flame(Offset(tent.x + 48f * d, tent.y + 2f * d), 16f * d, t, a)
    for (x in listOf(0.82f, 0.9f, 0.97f)) pine(Offset(w * x, h * (0.86f - (x - 0.82f) * 0.2f)), (60f + x * 20f) * d, ink, a)
}

// ---------------- Pyramids ----------------

private fun DrawScope.desertSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.24f, h * 0.2f) + shift * 0.4f
    glow(sun, 140f * d, Color(0xFFFFF1C8), 0.6f * a)
    drawCircle(Color(0xFFFFFBEA), radius = 38f * d, center = sun, alpha = a)
    val horizon = h * 0.7f
    pyramid(Offset(w * 0.4f, horizon), w * 0.28f, w * 0.17f, Color(0xFFF2C46B), Color(0xFFB8803A), 0.8f * a)
    pyramid(Offset(w * 0.64f, horizon), w * 0.52f, w * 0.34f, Color(0xFFF7CF7A), Color(0xFFC08A3E), a)
    pyramid(Offset(w * 0.9f, horizon), w * 0.3f, w * 0.19f, Color(0xFFF2C46B), Color(0xFFB8803A), 0.85f * a)
    // Heat shimmer over the sand.
    for (i in 0 until 4) {
        val y = horizon - (6f + i * 9f) * d
        val path = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x <= w) {
                lineTo(x, y + sin(x / (30f * d) + t * 3f + i) * 2f * d)
                x += 10f * d
            }
        }
        drawPath(path, Color.White, alpha = 0.08f * a, style = Stroke(1.2f * d))
    }
}

private fun DrawScope.dunes(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val colors = listOf(Color(0xFFE8A85A), Color(0xFFD98E44), Color(0xFFC4763A))
    fun crest(layer: Int, x: Float) = h * (0.72f + layer * 0.07f) + sin(x / w * (3f + layer) + layer * 1.3f) * (14f + layer * 6f) * d
    for (layer in 0..2) {
        val path = Path().apply {
            moveTo(0f, crest(layer, 0f))
            var x = 0f
            while (x <= w) {
                lineTo(x, crest(layer, x))
                x += 10f * d
            }
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path, colors[layer], alpha = a)
        if (layer == 0) {
            // A caravan along the first crest.
            for (i in 0 until 3) {
                val x = wrap(t / 90f + i * 0.045f) * (w + 120f * d) - 60f * d
                camel(Offset(x, crest(0, x) + 1f * d), 30f * d, t + i * 0.6f, Color(0xFF5A3418), a)
            }
        }
    }
    // An oasis.
    drawOval(Color(0xFF4FC3E8), topLeft = Offset(w * 0.02f, h * 0.9f), size = Size(w * 0.24f, 16f * d), alpha = 0.9f * a)
    palm(Offset(w * 0.06f, h * 0.905f), 84f * d, t, Color(0xFF2E5A1E), a)
    palm(Offset(w * 0.18f, h * 0.91f), 62f * d, t + 1f, Color(0xFF3A6B26), a)
}

// ---------------- Explorer's map ----------------

private fun DrawScope.mapSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val step = 52f * d
    var x = (shift.x % step + step) % step
    while (x < w) {
        drawLine(Color(0xFFF2DCA8), Offset(x, 0f), Offset(x, h), strokeWidth = 1f * d, alpha = 0.1f * a)
        x += step
    }
    var y = (shift.y % step + step) % step
    while (y < h) {
        drawLine(Color(0xFFF2DCA8), Offset(0f, y), Offset(w, y), strokeWidth = 1f * d, alpha = 0.1f * a)
        y += step
    }
    globe(Offset(w * 0.74f, h * 0.36f) + shift * 0.5f, 62f * d, t * 0.05f, a)
    compassRose(Offset(w * 0.16f, h * 0.62f) + shift * 0.4f, 40f * d, sin(t * 0.4f) * 6f, Color(0xFFF2DCA8), 0.85f * a)
    // Dotted routes, with a little plane flying one of them.
    val routes = listOf(
        Offset(0.1f, 0.45f) to Offset(0.62f, 0.28f),
        Offset(0.3f, 0.74f) to Offset(0.9f, 0.6f),
        Offset(0.05f, 0.3f) to Offset(0.45f, 0.55f),
    )
    for ((i, r) in routes.withIndex()) {
        val p0 = Offset(r.first.x * w, r.first.y * h)
        val p1 = Offset(r.second.x * w, r.second.y * h)
        val ctrl = Offset((p0.x + p1.x) / 2f, minOf(p0.y, p1.y) - 70f * d)
        fun at(f: Float) = Offset(
            (1 - f) * (1 - f) * p0.x + 2 * (1 - f) * f * ctrl.x + f * f * p1.x,
            (1 - f) * (1 - f) * p0.y + 2 * (1 - f) * f * ctrl.y + f * f * p1.y,
        )
        for (j in 0..24) {
            if (j % 2 == 1) continue
            drawCircle(Color(0xFFFF7A5A), radius = 1.8f * d, center = at(j / 24f), alpha = 0.75f * a)
        }
        drawCircle(Color(0xFFFF7A5A), radius = 4f * d, center = p0, alpha = a)
        mapPin(p1, 6f * d, Color(0xFFFF5A4E), a)
        if (i == 0) {
            val f = wrap(t / 9f)
            val p = at(f)
            val q = at((f + 0.02f).coerceAtMost(1f))
            paperPlane(p, 8f * d, kotlin.math.atan2(q.y - p.y, q.x - p.x), Color.White, a)
        }
    }
}

private fun DrawScope.islands(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val spots = listOf(Triple(0.18f, 0.86f, 52f), Triple(0.62f, 0.9f, 70f), Triple(0.9f, 0.8f, 34f))
    for ((i, s) in spots.withIndex()) {
        val c = Offset(w * s.first, h * s.second)
        val r = s.third * d
        drawOval(Color(0xFFF2DCA8), topLeft = Offset(c.x - r, c.y - r * 0.5f), size = Size(r * 2f, r), alpha = a)
        drawOval(Color(0xFF6FD39A), topLeft = Offset(c.x - r * 0.75f, c.y - r * 0.38f), size = Size(r * 1.5f, r * 0.7f), alpha = a)
        drawOval(Color(0xFF3FA86A), topLeft = Offset(c.x - r * 0.3f, c.y - r * 0.3f), size = Size(r * 0.7f, r * 0.4f), alpha = a)
        if (i == 1) {
            // X marks the spot.
            val xs = 7f * d
            drawLine(Color(0xFFE0203C), c + Offset(-xs, -xs), c + Offset(xs, xs), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = a)
            drawLine(Color(0xFFE0203C), c + Offset(-xs, xs), c + Offset(xs, -xs), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = a)
        }
        // Little waves around it.
        for (j in 0 until 5) {
            val ang = j * TAU / 5f + i
            val wc = c + Offset(cos(ang) * r * 1.35f, sin(ang) * r * 0.7f) + Offset(sin(t + j) * 3f * d, 0f)
            val wave = Path().apply {
                moveTo(wc.x - 8f * d, wc.y)
                quadraticTo(wc.x - 4f * d, wc.y - 4f * d, wc.x, wc.y)
                quadraticTo(wc.x + 4f * d, wc.y + 4f * d, wc.x + 8f * d, wc.y)
            }
            drawPath(wave, Color.White, alpha = 0.45f * a, style = Stroke(1.4f * d, cap = StrokeCap.Round))
        }
    }
}

// ---------------- Circuit board ----------------

private fun DrawScope.boardSky(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val cell = 26f * d
    val rnd = Random(5)
    val trace = Color(0xFF1E8F6A)
    repeat(18) { i ->
        var p = Offset((rnd.nextInt((w / cell).toInt().coerceAtLeast(1)) + 0.5f) * cell, (rnd.nextInt((h / cell).toInt().coerceAtLeast(1)) + 0.5f) * cell)
        val pts = ArrayList<Offset>(8)
        pts += p
        var dir = rnd.nextInt(4)
        repeat(4 + rnd.nextInt(3)) {
            dir = (dir + if (rnd.nextBoolean()) 1 else 3) % 4
            val len = (2 + rnd.nextInt(4)) * cell
            p += when (dir) {
                0 -> Offset(len, 0f)
                1 -> Offset(0f, len)
                2 -> Offset(-len, 0f)
                else -> Offset(0f, -len)
            }
            pts += p
        }
        var total = 0f
        for (j in 1 until pts.size) {
            drawLine(trace, pts[j - 1], pts[j], strokeWidth = 2f * d, cap = StrokeCap.Square, alpha = 0.6f * a)
            total += (pts[j] - pts[j - 1]).getDistance()
        }
        for (end in listOf(pts.first(), pts.last())) {
            drawCircle(trace, radius = 4f * d, center = end, alpha = 0.8f * a, style = Stroke(1.6f * d))
        }
        // A pulse running along it.
        var want = wrap(t * (0.08f + (i % 5) * 0.02f) + i * 0.13f) * total
        for (j in 1 until pts.size) {
            val seg = (pts[j] - pts[j - 1]).getDistance()
            if (want <= seg && seg > 0f) {
                val c = pts[j - 1] + (pts[j] - pts[j - 1]) * (want / seg)
                glow(c, 14f * d, Color(0xFF2EFFB0), 0.8f * a)
                drawCircle(Color.White, radius = 2f * d, center = c, alpha = a)
                break
            }
            want -= seg
        }
    }
    chip(Offset(w * 0.2f, h * 0.42f), 46f * d, t, a)
    chip(Offset(w * 0.8f, h * 0.56f), 58f * d, t + 1f, a)
    chip(Offset(w * 0.5f, h * 0.7f), 38f * d, t + 2f, a)
}

private fun DrawScope.boardParts(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val rnd = Random(8)
    repeat(16) { i ->
        val c = Offset(rnd.nextFloat() * w, h * (0.84f + rnd.nextFloat() * 0.13f))
        if (i % 2 == 0) {
            drawRoundRect(Color(0xFFE8D6A8), topLeft = Offset(c.x - 9f * d, c.y - 3.5f * d), size = Size(18f * d, 7f * d), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * d), alpha = a)
            for ((j, band) in listOf(Color(0xFFB0102A), Color(0xFF15161B), Color(0xFFFFB020)).withIndex()) {
                drawRect(band, topLeft = Offset(c.x - 5f * d + j * 4f * d, c.y - 3.5f * d), size = Size(1.8f * d, 7f * d), alpha = a)
            }
        } else {
            drawRect(Color(0xFF7A4A2A), topLeft = Offset(c.x - 5f * d, c.y - 4f * d), size = Size(10f * d, 8f * d), alpha = a)
            drawRect(Color(0xFFD8C27A), topLeft = Offset(c.x - 6.5f * d, c.y - 4f * d), size = Size(1.5f * d, 8f * d), alpha = a)
            drawRect(Color(0xFFD8C27A), topLeft = Offset(c.x + 5f * d, c.y - 4f * d), size = Size(1.5f * d, 8f * d), alpha = a)
        }
        artText(if (i % 2 == 0) "R${i + 1}" else "C${i + 1}", c + Offset(0f, -10f * d), 7f * d, Color.White, 0.35f * a)
    }
    val led = 0.5f + 0.5f * sin(t * 5f)
    glow(Offset(w * 0.92f, h * 0.83f), 18f * d, Color(0xFFFF2E63), 0.8f * a * led)
    drawCircle(Color(0xFFFF2E63), radius = 3f * d, center = Offset(w * 0.92f, h * 0.83f), alpha = a)
}

// ---------------- Forest ----------------

private fun DrawScope.forestSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.15f, h * 0.06f) + shift * 0.3f
    glow(sun, 160f * d, Color(0xFFFFF1B8), 0.55f * a)
    for (i in 0 until 5) {
        val ang = 0.55f + i * 0.14f + sin(t * 0.2f + i) * 0.02f
        val len = h * 1.1f
        val spread = 0.025f
        val ray = Path().apply {
            moveTo(sun.x, sun.y)
            lineTo(sun.x + cos(ang - spread) * len, sun.y + sin(ang - spread) * len)
            lineTo(sun.x + cos(ang + spread) * len, sun.y + sin(ang + spread) * len)
            close()
        }
        drawPath(ray, Color(0xFFFFF6C8), alpha = (0.07f + 0.03f * sin(t * 0.7f + i * 2f)) * a)
    }
    for (layer in 0..1) {
        val base = h * (0.55f + layer * 0.08f)
        val color = if (layer == 0) Color(0xFF6F9A6A) else Color(0xFF4F7A4A)
        val hills = Path().apply {
            moveTo(0f, base)
            var x = 0f
            while (x <= w) {
                lineTo(x, base + sin(x / w * (4f + layer * 2f) + layer) * 22f * d - abs(sin(x / w * 9f + layer)) * 10f * d)
                x += 10f * d
            }
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(hills, color, alpha = 0.55f * a)
    }
}

private fun DrawScope.woods(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val rnd = Random(33)
    val back = Color(0xFF2E5A2A)
    val front = Color(0xFF16301A)
    repeat(11) { i ->
        val x = (i + rnd.nextFloat() * 0.6f) / 11f * w
        val hh = (90f + rnd.nextFloat() * 70f) * d
        if (i % 3 == 0) leafyTree(Offset(x, h * 0.8f), hh, back, a) else pine(Offset(x, h * 0.8f), hh, back, a)
    }
    // Mist drifting between the rows.
    for (i in 0..1) {
        val x = wrap(t * 0.01f + i * 0.5f) * (w + 300f * d) - 150f * d
        drawOval(Color.White, topLeft = Offset(x - 160f * d, h * (0.74f + i * 0.06f)), size = Size(320f * d, 30f * d), alpha = 0.12f * a)
    }
    repeat(7) { i ->
        val x = (i + rnd.nextFloat() * 0.5f) / 7f * w
        val hh = (140f + rnd.nextFloat() * 80f) * d
        pine(Offset(x, h * 0.96f), hh, front, a)
    }
    fern(Offset(w * 0.04f, h), 80f * d, t, Color(0xFF3F8A3A), a, lean = 1f)
    fern(Offset(w * 0.96f, h), 70f * d, t + 1f, Color(0xFF3F8A3A), a, lean = -1f)
    for ((i, x) in listOf(0.22f, 0.27f).withIndex()) {
        val base = Offset(w * x, h * 0.97f)
        val r = (9f - i * 3f) * d
        drawRect(Color(0xFFF2E6D0), topLeft = Offset(base.x - r * 0.3f, base.y - r * 1.2f), size = Size(r * 0.6f, r * 1.2f), alpha = a)
        drawArc(Color(0xFFE0303C), 180f, 180f, true, topLeft = Offset(base.x - r, base.y - r * 1.9f), size = Size(r * 2f, r * 1.6f), alpha = a)
        drawCircle(Color.White, radius = r * 0.18f, center = Offset(base.x - r * 0.35f, base.y - r * 1.5f), alpha = a)
        drawCircle(Color.White, radius = r * 0.14f, center = Offset(base.x + r * 0.35f, base.y - r * 1.35f), alpha = a)
    }
}

// ---------------- Coral reef ----------------

private fun DrawScope.reefSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    // The surface far above, shimmering.
    for (i in 0 until 3) {
        val y = (10f + i * 12f) * d
        val path = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x <= w) {
                lineTo(x, y + sin(x / (24f * d) + t * 2f + i) * 3f * d)
                x += 8f * d
            }
        }
        drawPath(path, Color.White, alpha = (0.25f - i * 0.07f) * a, style = Stroke(2f * d))
    }
    for (i in 0 until 6) {
        val x0 = w * (0.1f + i * 0.17f) + sin(t * 0.3f + i) * 20f * d
        val beam = Path().apply {
            moveTo(x0 - 10f * d, 0f)
            lineTo(x0 + 10f * d, 0f)
            lineTo(x0 + 70f * d, h * 0.8f)
            lineTo(x0 + 20f * d, h * 0.8f)
            close()
        }
        drawPath(beam, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), startY = 0f, endY = h * 0.8f), alpha = a * (0.6f + 0.4f * sin(t * 0.8f + i * 1.7f)))
    }
    // A ray gliding past now and then.
    val k = wrap(t / 26f)
    if (k < 0.5f) {
        val f = k / 0.5f
        val c = Offset(-80f * d + f * (w + 160f * d), h * 0.38f + sin(f * 6f) * 20f * d) + shift
        val flap = sin(t * 2f) * 10f * d
        val r = 40f * d
        drawPath(Path().apply {
            moveTo(c.x + r * 0.5f, c.y)
            quadraticTo(c.x, c.y - r * 0.2f - flap, c.x - r * 0.4f, c.y - r * 0.9f - flap)
            quadraticTo(c.x - r * 0.3f, c.y, c.x - r * 0.4f, c.y + r * 0.9f + flap)
            quadraticTo(c.x, c.y + r * 0.2f + flap, c.x + r * 0.5f, c.y)
            close()
        }, Color(0xFF0A3A6A), alpha = 0.75f * a)
        drawLine(Color(0xFF0A3A6A), Offset(c.x - r * 0.3f, c.y), Offset(c.x - r * 1.3f, c.y + sin(t * 3f) * 4f * d), strokeWidth = 2f * d, alpha = 0.75f * a)
    }
    // Far schools of fish.
    val rnd = Random(21)
    repeat(3) { s ->
        val dir = if (s % 2 == 0) 1f else -1f
        val k2 = wrap(t * (0.02f + s * 0.006f) + s * 0.3f)
        val cx = if (dir > 0f) -60f * d + k2 * (w + 120f * d) else w + 60f * d - k2 * (w + 120f * d)
        val cy = h * (0.3f + s * 0.12f)
        repeat(7) {
            val o = Offset((rnd.nextFloat() - 0.5f) * 60f * d, (rnd.nextFloat() - 0.5f) * 30f * d + sin(t * 2f + it) * 3f * d)
            fish(Offset(cx, cy) + o + shift * 0.5f, 4f * d, dir, t + it, Color(0xFF0A4A7A), 0.7f * a)
        }
    }
}

private fun DrawScope.reefFloor(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    for ((i, x) in listOf(0.03f, 0.12f, 0.88f, 0.97f).withIndex()) kelp(Offset(w * x, h), (220f + i * 30f) * d, t + i, Color(0xFF2E8F4A), a)
    val sand = Path().apply {
        moveTo(0f, h * 0.88f)
        var x = 0f
        while (x <= w) {
            lineTo(x, h * 0.88f + sin(x / w * 7f) * 6f * d)
            x += 10f * d
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(sand, Color(0xFFE8D19A), alpha = a)
    val corals = listOf(
        Triple(0.2f, Color(0xFFFF7A9A), 90f), Triple(0.34f, Color(0xFFFF9A3C), 64f), Triple(0.55f, Color(0xFFB57BFF), 110f),
        Triple(0.7f, Color(0xFFFFD84F), 70f), Triple(0.8f, Color(0xFFFF5A7A), 86f),
    )
    for (c in corals) coral(Offset(w * c.first, h * 0.89f), c.third * d, c.second, t, a)
    // Brain coral and a starfish on the sand.
    drawOval(Color(0xFFFF9AB8), topLeft = Offset(w * 0.44f - 22f * d, h * 0.885f - 16f * d), size = Size(44f * d, 26f * d), alpha = a)
    drawPath(star5(Offset(w * 0.64f, h * 0.94f), 11f * d, 0.45f, 0.3f), Color(0xFFFF7A3D), alpha = a)
    val colors = listOf(Color(0xFFFF9A3C), Color(0xFFFFD84F), Color(0xFF5FD3FF), Color(0xFFFF7A9A), Color(0xFFB57BFF), Color(0xFF8AFF7A))
    for (i in 0 until 6) {
        val speed = 0.03f + i * 0.007f
        val k = wrap(t * speed + i * 0.21f)
        // Swim across and back: facing flips at each end.
        val there = k < 0.5f
        val f = if (there) k * 2f else 2f - k * 2f
        val x = -30f * d + f * (w + 60f * d)
        val y = h * (0.62f + (i % 3) * 0.08f) + sin(t * 1.2f + i) * 10f * d
        fish(Offset(x, y), (7f + (i % 3) * 2f) * d, if (there) 1f else -1f, t + i, colors[i], a)
    }
}

// ---------------- Dino valley ----------------

private fun DrawScope.dinoSky(t: Float, a: Float, shift: Offset) {
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.3f, h * 0.32f) + shift * 0.4f
    glow(sun, 150f * d, Color(0xFFFFD08A), 0.55f * a)
    drawCircle(Color(0xFFFFF1D0), radius = 40f * d, center = sun, alpha = 0.9f * a)
    volcano(Offset(w * 0.8f, h * 0.76f), w * 0.55f, h * 0.2f, t, a)
    val rnd = Random(4)
    repeat(3) { i ->
        val x = wrap(rnd.nextFloat() + t * (0.015f + i * 0.005f)) * (w + 100f * d) - 50f * d
        val y = h * (0.18f + i * 0.08f) + sin(t * 0.8f + i) * 12f * d
        ptero(Offset(x, y) + shift * 0.6f, (12f - i * 2f) * d, sin(t * 3f + i * 2f), Color(0xFF3A1A10), 0.85f * a)
    }
}

private fun DrawScope.jungle(t: Float, a: Float) {
    val w = size.width
    val h = size.height
    val d = density
    val ground = Path().apply {
        moveTo(0f, h * 0.78f)
        var x = 0f
        while (x <= w) {
            lineTo(x, h * 0.77f + sin(x / w * 4f + 1f) * 10f * d)
            x += 10f * d
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(ground, Color(0xFF3F5A26), alpha = a)
    val k = wrap(t / 100f)
    sauropod(Offset(-150f * d + k * (w + 300f * d), h * 0.785f), 120f * d, t, Color(0xFF2A3A1A), a)
    palm(Offset(w * 0.06f, h * 0.96f), 130f * d, t, Color(0xFF1E3A12), a)
    palm(Offset(w * 0.93f, h * 0.97f), 96f * d, t + 1f, Color(0xFF1E3A12), a)
    for ((i, x) in listOf(0.18f, 0.3f, 0.78f, 0.86f).withIndex()) fern(Offset(w * x, h), (60f + i * 8f) * d, t + i, Color(0xFF2E5A1E), a, lean = if (i % 2 == 0) 1f else -1f)
    // A nest of speckled eggs.
    val nest = Offset(w * 0.6f, h * 0.93f)
    drawOval(Color(0xFF7A5A2A), topLeft = Offset(nest.x - 34f * d, nest.y - 8f * d), size = Size(68f * d, 22f * d), alpha = a)
    for ((i, ox) in listOf(-16f, 0f, 16f).withIndex()) {
        val wobble = if (i == 1) sin(t * 9f) * (if (wrap(t / 6f) < 0.15f) 8f else 0f) else 0f
        rotate(wobble, pivot = Offset(nest.x + ox * d, nest.y)) {
            drawOval(Color(0xFFF2E6D0), topLeft = Offset(nest.x + ox * d - 9f * d, nest.y - 22f * d), size = Size(18f * d, 24f * d), alpha = a)
            drawCircle(Color(0xFF8FBF6A), radius = 2f * d, center = Offset(nest.x + ox * d - 3f * d, nest.y - 14f * d), alpha = a)
            drawCircle(Color(0xFF8FBF6A), radius = 1.5f * d, center = Offset(nest.x + ox * d + 3f * d, nest.y - 8f * d), alpha = a)
        }
    }
    drawOval(Color(0xFF5A3A1A), topLeft = Offset(nest.x - 36f * d, nest.y - 2f * d), size = Size(72f * d, 14f * d), alpha = a)
}

/** A stable 0..1 hash of an integer. */
private fun hash01(i: Int): Float {
    val v = sin(i * 12.9898f) * 43758.547f
    return v - kotlin.math.floor(v)
}
