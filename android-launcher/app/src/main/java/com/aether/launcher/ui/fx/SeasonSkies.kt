package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * The eight seasonal skies, one for each seasonal collection on Google Fonts. Like the other
 * skies they are drawn from time alone, so the live wallpaper paints the same picture.
 * "Far" parts sit behind the glows; "ground" parts sit in front of them.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f
private const val TAU = (PI * 2).toFloat()

/** Candles light one at a time after the world appears, then stay lit. */
private fun litCount(t: Float, total: Int, start: Float = 1.5f, step: Float = 0.9f) =
    ((t - start) / step).toInt().coerceIn(0, total)

// ---------------- Halloween ----------------

/** A huge harvest moon with a witch crossing it, and bats. */
internal fun DrawScope.drawHarvestSky(t: Float, p: Palette, shift: Offset) {
    val a = p.harvest
    val w = size.width
    val h = size.height
    val d = density
    val mc = Offset(w * 0.68f, h * 0.3f) + shift * 0.5f
    val mr = 56f * d
    glow(mc, mr * 3.5f, Color(0xFFFF9A3D), 0.4f * a)
    drawCircle(radialBrush(listOf(Color(0xFFFFE0A0), Color(0xFFFFA040), Color(0xFFE0601A)), center = mc - Offset(mr * 0.3f, mr * 0.3f), radius = mr * 1.4f), radius = mr, center = mc, alpha = a)
    for ((o, r) in listOf(Offset(0.3f, -0.2f) to 0.2f, Offset(-0.25f, 0.25f) to 0.14f, Offset(0.1f, 0.42f) to 0.1f)) {
        drawCircle(Color(0xFFB84A06), radius = mr * r, center = mc + o * mr, alpha = 0.22f * a)
    }
    // The witch: every 14 seconds she rides across the moon.
    val k = wrap(t / 14f)
    if (k < 0.45f) {
        val f = k / 0.45f
        val wx = -60f * d + f * (w + 120f * d)
        val wy = mc.y + 30f * d - sin(f * PI.toFloat()) * 70f * d
        witch(Offset(wx, wy), 16f * d, t, a)
    }
    val rnd = Random(31)
    repeat(5) {
        val speed = 0.025f + rnd.nextFloat() * 0.03f
        val bx = wrap(rnd.nextFloat() + t * speed) * (w + 80f * d) - 40f * d
        val by = h * (0.05f + rnd.nextFloat() * 0.3f) + sin(t * 2f + it) * 16f * d
        drawBat(bx, by, (4f + rnd.nextFloat() * 4f) * d, sin(t * (13f + it) + it), Color(0xFFFF7A1A), 0.8f * a)
    }
    // A spider lowering itself on a thread from the top.
    val sx = w * 0.12f
    val drop = h * 0.2f + (0.5f + 0.5f * sin(t * 0.4f)) * h * 0.14f
    drawLine(Color.White, Offset(sx, 0f), Offset(sx, drop), strokeWidth = 0.8f * d, alpha = 0.5f * a)
    drawCircle(Color(0xFF15081F), radius = 6f * d, center = Offset(sx, drop + 6f * d), alpha = a)
    for (i in 0 until 4) for (s in listOf(-1f, 1f)) {
        val leg = Path().apply {
            moveTo(sx, drop + 6f * d)
            quadraticTo(sx + s * 9f * d, drop + (1f + i * 3f) * d, sx + s * 12f * d, drop + (6f + i * 4f + sin(t * 8f + i) * 1.5f) * d)
        }
        drawPath(leg, Color(0xFF15081F), alpha = a, style = Stroke(1.4f * d))
    }
    drawCircle(Color(0xFFFF3B3B), radius = 1.2f * d, center = Offset(sx - 2f * d, drop + 5f * d), alpha = a)
    drawCircle(Color(0xFFFF3B3B), radius = 1.2f * d, center = Offset(sx + 2f * d, drop + 5f * d), alpha = a)
}

private fun DrawScope.witch(c: Offset, r: Float, t: Float, a: Float) {
    val ink = Color(0xFF15081F)
    drawLine(ink, c + Offset(-r * 2.2f, r * 0.4f), c + Offset(r * 1.6f, -r * 0.1f), strokeWidth = r * 0.25f, cap = StrokeCap.Round, alpha = a)
    for (i in 0 until 6) drawLine(ink, c + Offset(-r * 2.1f, r * 0.4f), c + Offset(-r * (2.9f + sin(t * 20f + i) * 0.1f), r * (0.1f + i * 0.14f)), strokeWidth = r * 0.12f, alpha = a)
    drawPath(Path().apply { moveTo(c.x - r * 0.6f, c.y + r * 0.2f); lineTo(c.x + r * 0.5f, c.y + r * 0.1f); lineTo(c.x, c.y - r * 1.1f); close() }, ink, alpha = a)
    drawCircle(ink, radius = r * 0.36f, center = c + Offset(r * 0.05f, -r * 1.2f), alpha = a)
    drawPath(Path().apply { moveTo(c.x - r * 0.7f, c.y - r * 1.35f); lineTo(c.x + r * 0.7f, c.y - r * 1.45f); lineTo(c.x + r * 0.3f, c.y - r * 2.6f); close() }, ink, alpha = a)
    val cape = sin(t * 10f) * r * 0.3f
    drawPath(Path().apply { moveTo(c.x, c.y - r); quadraticTo(c.x - r * 1.4f, c.y - r * 0.6f + cape, c.x - r * 1.6f, c.y + r * 0.1f); lineTo(c.x - r * 0.4f, c.y + r * 0.2f); close() }, ink, alpha = a)
}

/** Halloween ground: a pumpkin patch with glowing jack-o'-lanterns and curling vines. */
internal fun DrawScope.drawHarvestGround(t: Float, p: Palette) {
    val a = p.harvest
    val w = size.width
    val h = size.height
    val d = density
    val ground = h * 0.86f
    val hill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, ground)
        var x = 0f
        while (x <= w + 20f) {
            lineTo(x, ground - sin(x / w * 5f + 0.6f) * 14f * d)
            x += 20f
        }
        lineTo(w, h)
        close()
    }
    drawPath(hill, Brush.verticalGradient(listOf(Color(0xFF1A0A1E), Color(0xFF07030A)), startY = ground - 20f * d, endY = h), alpha = a)
    // Vines.
    for (v in 0 until 3) {
        val vine = Path().apply {
            moveTo(0f, ground + (8f + v * 12f) * d)
            var x = 0f
            while (x < w) {
                quadraticTo(x + 20f * d, ground + (v * 12f - 6f) * d, x + 40f * d, ground + (8f + v * 12f) * d)
                x += 40f * d
            }
        }
        drawPath(vine, Color(0xFF2E5A1E), alpha = 0.7f * a, style = Stroke(2f * d))
    }
    val rnd = Random(9)
    repeat(6) { i ->
        val x = w * (0.08f + i * 0.17f + rnd.nextFloat() * 0.05f)
        val r = (15f + rnd.nextFloat() * 12f) * d
        val y = ground + r * 0.3f + rnd.nextFloat() * 18f * d
        val light = (0.6f + 0.4f * sin(t * (5f + i) + i * 2f) * sin(t * 1.7f + i)).coerceIn(0.2f, 1f)
        pumpkin(Offset(x, y), r, light, a, grin = i % 3)
    }
}

// ---------------- Holi ----------------

/** Clouds of color powder blooming across a bright sky, with a sun and petals. */
internal fun DrawScope.drawHoliSky(t: Float, p: Palette, shift: Offset) {
    val a = p.holi
    val w = size.width
    val h = size.height
    val d = density
    val sun = Offset(w * 0.78f, h * 0.12f) + shift * 0.4f
    glow(sun, 140f * d, Color(0xFFFFC24A), 0.55f * a)
    drawCircle(Color(0xFFFFE08A), radius = 30f * d, center = sun, alpha = 0.9f * a)
    // Big powder clouds: each blooms, drifts and fades on its own clock.
    for (i in 0 until 9) {
        val period = 7f + i % 4
        val k = wrap(t / period + i * 0.37f)
        val col = HoliColors[i.mod(HoliColors.size)]
        val cx = w * wrap(0.1f + i * 0.29f + k * 0.08f)
        val cy = h * (0.12f + (i * 0.17f) % 0.75f) - k * 30f * d
        val grow = 1f - (1f - k).let { it * it * it }
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        val r = (70f + (i % 3) * 30f) * d * (0.4f + grow)
        for (j in 0 until 5) {
            val o = Offset(cos(j * 1.3f + i) * r * 0.45f, sin(j * 1.7f + i) * r * 0.35f)
            glow(Offset(cx, cy) + o, r * 0.8f, col, 0.38f * fade * a)
        }
        // Specks thrown out of the cloud.
        for (j in 0 until 10) {
            val ang = j * 0.63f + i
            val dist = r * (0.5f + grow * 0.9f)
            drawCircle(col, radius = (1.5f + (j % 3)) * d, center = Offset(cx + cos(ang) * dist, cy + sin(ang) * dist * 0.8f + k * 30f * d), alpha = 0.7f * fade * a)
        }
    }
    // Marigold petals drifting down.
    val rnd = Random(77)
    repeat(14) {
        val x = wrap(rnd.nextFloat() + sin(t * 0.3f + it) * 0.02f) * w
        val y = wrap(rnd.nextFloat() + t * (0.02f + rnd.nextFloat() * 0.02f)) * h
        val col = if (it % 2 == 0) Color(0xFFFF9A1A) else Color(0xFFFFD000)
        drawOval(col, topLeft = Offset(x - 4f * d, y - 2.5f * d), size = Size(8f * d, 5f * d), alpha = 0.85f * a)
    }
}

// ---------------- Valentine's ----------------

/** A rose sky with a giant soft heart, heart balloons rising on strings and a cupid's arrow now and then. */
internal fun DrawScope.drawValentineSky(t: Float, p: Palette, shift: Offset) {
    val a = p.valentine
    val w = size.width
    val h = size.height
    val d = density
    val hp = Path()
    val big = Offset(w * 0.5f, h * 0.26f) + shift * 0.5f
    val beat = 1f + 0.05f * (sin(t * 4.2f).coerceAtLeast(0f)).let { it * it * it }
    glow(big, 220f * d, Color(0xFFFF4F8B), 0.35f * a)
    drawPath(heartOf(big, 90f * d * beat, hp), radialBrush(listOf(Color(0xFFFF9EC2), Color(0xFFFF2E6A).copy(alpha = 0.6f)), center = big - Offset(30f * d, 40f * d), radius = 160f * d), alpha = 0.35f * a)
    // Bokeh.
    val rnd = Random(14)
    repeat(18) {
        val x = rnd.nextFloat() * w
        val y = rnd.nextFloat() * h * 0.8f
        val r = (6f + rnd.nextFloat() * 18f) * d
        glow(Offset(x, y) + shift * 0.3f, r, Color(0xFFFFD1E0), (0.15f + 0.15f * sin(t + it)) * a)
    }
    // Balloons rising.
    repeat(7) { i ->
        val speed = 0.018f + (i % 3) * 0.008f
        val k = wrap(i * 0.17f + t * speed)
        val x = w * (0.08f + (i * 0.137f) % 0.84f) + sin(t * 0.8f + i) * 14f * d
        val y = h * (1.1f - k * 1.3f)
        val r = (14f + (i % 3) * 5f) * d
        val col = listOf(Color(0xFFFF2E6A), Color(0xFFFF7AA8), Color(0xFFFFFFFF), Color(0xFFE0103C))[i % 4]
        val string = Path().apply {
            moveTo(x, y + r)
            quadraticTo(x + sin(t * 2f + i) * 8f * d, y + r * 2.4f, x - 4f * d, y + r * 3.6f)
        }
        drawPath(string, Color.White, alpha = 0.5f * a, style = Stroke(1f * d))
        drawPath(heartOf(Offset(x, y), r, hp), col, alpha = 0.9f * a)
        drawCircle(Color.White, radius = r * 0.18f, center = Offset(x - r * 0.4f, y - r * 0.35f), alpha = 0.6f * a)
    }
    // Cupid's arrow: every 9 seconds it flies across and pierces the big heart.
    val k = wrap(t / 9f)
    if (k < 0.25f) {
        val f = k / 0.25f
        val head = Offset(-60f * d + f * (w + 120f * d), big.y + (0.5f - f) * 120f * d)
        val dir = Offset(1f, -0.12f)
        val tail = head - dir * 70f * d
        drawLine(Color(0xFFFFE08A), tail, head, strokeWidth = 2.5f * d, alpha = a)
        drawPath(Path().apply { moveTo(head.x + 10f * d, head.y - 1f * d); lineTo(head.x - 2f * d, head.y - 6f * d); lineTo(head.x - 2f * d, head.y + 5f * d); close() }, Color(0xFFFFE08A), alpha = a)
        for (s in listOf(-1f, 1f)) drawLine(Color(0xFFFF7AA8), tail, tail + Offset(-10f * d, s * 7f * d), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = a)
        for (j in 1..6) drawCircle(Color.White, radius = 1.5f * d, center = tail - dir * (j * 9f * d), alpha = (1f - j / 7f) * a)
    }
}

// ---------------- Christmas ----------------

/** A snowy night: a crescent moon, a sleigh crossing now and then, and snowy hills. */
internal fun DrawScope.drawXmasSky(t: Float, p: Palette, shift: Offset) {
    val a = p.xmas
    val w = size.width
    val h = size.height
    val d = density
    val mc = Offset(w * 0.8f, h * 0.12f) + shift * 0.5f
    glow(mc, 150f * d, Color(0xFFDDEBFF), 0.35f * a)
    drawCircle(Color(0xFFF4F8FF), radius = 30f * d, center = mc, alpha = a)
    drawCircle(Color(0xFF071430), radius = 26f * d, center = mc + Offset(12f * d, -6f * d), alpha = a)
    // Santa's sleigh: every 18 seconds.
    val k = wrap(t / 18f + 0.3f)
    if (k < 0.35f) {
        val f = k / 0.35f
        val sx = w + 60f * d - f * (w + 300f * d)
        val sy = h * 0.2f + sin(f * 8f) * 10f * d
        val ink = Color(0xFF0A1530)
        for (i in 0 until 4) {
            val rx = sx - (40f + i * 26f) * d
            val ry = sy + sin(t * 10f + i) * 3f * d
            drawOval(ink, topLeft = Offset(rx - 9f * d, ry - 4f * d), size = Size(18f * d, 8f * d), alpha = a)
            drawLine(ink, Offset(rx - 6f * d, ry), Offset(rx - 9f * d, ry - 9f * d), strokeWidth = 1.5f * d, alpha = a)
        }
        drawCircle(Color(0xFFFF3B3B), radius = 2.5f * d, center = Offset(sx - 149f * d, sy + sin(t * 10f + 3f) * 3f * d), alpha = a)
        drawLine(ink, Offset(sx - 40f * d, sy), Offset(sx, sy + 4f * d), strokeWidth = 1f * d, alpha = a)
        drawPath(Path().apply { moveTo(sx, sy - 6f * d); lineTo(sx + 26f * d, sy - 6f * d); quadraticTo(sx + 32f * d, sy + 6f * d, sx + 20f * d, sy + 8f * d); lineTo(sx - 4f * d, sy + 8f * d); close() }, ink, alpha = a)
        for (j in 1..10) drawCircle(Color(0xFFFFE27A), radius = 1.3f * d, center = Offset(sx + 30f * d + j * 9f * d, sy + 6f * d + sin(j + t * 5f) * 3f * d), alpha = (1f - j / 11f) * a)
    }
}

/** Christmas ground: snowy hills, a lit tree and little houses with warm windows. */
internal fun DrawScope.drawXmasGround(t: Float, p: Palette) {
    val a = p.xmas
    val w = size.width
    val h = size.height
    val d = density
    for (layer in 0..1) {
        val base = h * (0.8f + layer * 0.07f)
        val hill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, base)
            var x = 0f
            while (x <= w + 20f) {
                lineTo(x, base - sin(x / w * (3f + layer * 2f) + layer) * 22f * d)
                x += 16f
            }
            lineTo(w, h)
            close()
        }
        drawPath(hill, Brush.verticalGradient(listOf(Color(0xFFE8F2FF), Color(0xFF9CB8DA)), startY = base - 30f * d, endY = h), alpha = a * (0.75f + layer * 0.25f))
    }
    for (i in 0 until 3) {
        val x = w * (0.12f + i * 0.14f)
        val y = h * 0.81f - sin(x / w * 3f) * 22f * d
        drawRect(Color(0xFF3A2238), topLeft = Offset(x - 14f * d, y - 18f * d), size = Size(28f * d, 20f * d), alpha = a)
        drawPath(Path().apply { moveTo(x - 18f * d, y - 18f * d); lineTo(x, y - 32f * d); lineTo(x + 18f * d, y - 18f * d); close() }, Color(0xFFF4F8FF), alpha = a)
        val flick = 0.7f + 0.3f * sin(t * 3f + i * 2f)
        drawRect(Color(0xFFFFC85A), topLeft = Offset(x - 5f * d, y - 12f * d), size = Size(10f * d, 8f * d), alpha = flick * a)
        glow(Offset(x, y - 8f * d), 22f * d, Color(0xFFFFC85A), 0.3f * flick * a)
    }
    xmasTree(Offset(w * 0.82f, h * 0.9f), h * 0.21f, t, a)
    for ((i, c) in listOf(Color(0xFFE0203C), Color(0xFF1FAF5A), Color(0xFF4FB8FF)).withIndex()) {
        gift(Offset(w * (0.7f + i * 0.07f), h * 0.9f), (9f + i * 2f) * d, 0f, c, Color(0xFFFFD36B), a)
    }
}

// ---------------- Diwali ----------------

/** A glowing rangoli turning slowly behind fireworks and hanging lanterns. */
internal fun DrawScope.drawDiwaliSky(t: Float, p: Palette, shift: Offset) {
    val a = p.diwali
    val w = size.width
    val h = size.height
    val d = density
    val rc = Offset(w * 0.5f, h * 0.42f) + shift * 0.5f
    rangoli(rc, w * 0.62f, t * 4f, 1f, listOf(Color(0xFFFF3D7F), Color(0xFFFFB020), Color(0xFF7A3BFF), Color(0xFF16C5B0)), 0.12f * a)
    // Fireworks: five on staggered clocks.
    for (i in 0 until 5) {
        val period = 3.2f + i * 0.7f
        val k = wrap(t / period + i * 0.23f)
        val c = Offset(w * (0.15f + (i * 0.19f) % 0.7f), h * (0.08f + (i % 3) * 0.1f))
        if (k < 0.25f) {
            val rise = k / 0.25f
            drawCircle(Color(0xFFFFE08A), radius = 2f * d, center = Offset(c.x, c.y + (1f - rise) * h * 0.25f), alpha = a)
        } else {
            firework(c, (50f + i * 8f) * d, (k - 0.25f) / 0.75f, listOf(Color(0xFFFFB020), Color(0xFFFF3D7F), Color(0xFF7AE0FF), Color(0xFFB8FF6B))[i % 4], a)
        }
    }
    // Hanging lanterns (akash kandil) along the top.
    for (i in 0 until 4) {
        val x = w * (0.12f + i * 0.25f)
        val len = (40f + (i % 2) * 30f) * d
        drawLine(Color(0xFFFFC24A), Offset(x, 0f), Offset(x, len), strokeWidth = 1f * d, alpha = 0.7f * a)
        val sway = sin(t * 1.2f + i) * 5f
        val c = Offset(x + sway * d * 0.5f, len + 18f * d)
        glow(c, 50f * d, Color(0xFFFF8A2E), 0.35f * a)
        val star = Path().apply {
            for (j in 0 until 10) {
                val ang = -PI.toFloat() / 2f + j * PI.toFloat() / 5f
                val rr = if (j % 2 == 0) 18f * d else 9f * d
                val pt = c + Offset(cos(ang), sin(ang)) * rr
                if (j == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        drawPath(star, radialBrush(listOf(Color(0xFFFFF2B0), Color(0xFFFF8A2E), Color(0xFFE0203C)), center = c, radius = 20f * d), alpha = a)
        for (j in -1..1) drawLine(Color(0xFFFFC24A), c + Offset(j * 4f * d, 12f * d), c + Offset(j * 5f * d, 30f * d), strokeWidth = 1.2f * d, alpha = a)
    }
}

/** Diwali ground: a row of flickering diyas and a rangoli on the floor. */
internal fun DrawScope.drawDiwaliGround(t: Float, p: Palette) {
    val a = p.diwali
    val w = size.width
    val h = size.height
    val d = density
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1A0820)), startY = h * 0.78f, endY = h), alpha = a)
    val n = 7
    for (i in 0 until n) {
        val x = w * (i + 0.5f) / n
        diya(Offset(x, h * 0.93f), 13f * d, t + i * 1.3f, a)
    }
}

// ---------------- Hanukkah ----------------

/** A deep blue night with a soft star of silver light. */
internal fun DrawScope.drawHanukkahSky(t: Float, p: Palette, shift: Offset) {
    val a = p.hanukkah
    val w = size.width
    val h = size.height
    val d = density
    val c = Offset(w * 0.5f, h * 0.2f) + shift * 0.4f
    val r = 70f * d
    glow(c, r * 2.6f, Color(0xFF8CC8FF), 0.28f * a)
    // Two interlaced triangles of light, slowly breathing.
    val breathe = 0.8f + 0.2f * sin(t * 0.8f)
    for (k in 0..1) {
        val tri = Path().apply {
            for (i in 0 until 3) {
                val ang = -PI.toFloat() / 2f + i * TAU / 3f + k * PI.toFloat()
                val pt = c + Offset(cos(ang), sin(ang)) * r
                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        drawPath(tri, Color(0xFFD9E6FF), alpha = 0.18f * breathe * a, style = Stroke(10f * d))
        drawPath(tri, Color(0xFFF4F8FF), alpha = 0.55f * breathe * a, style = Stroke(1.6f * d))
    }
    // Twinkling stars around it.
    val rnd = Random(5)
    repeat(30) {
        val x = rnd.nextFloat() * w
        val y = rnd.nextFloat() * h * 0.6f
        val tw = (0.5f + 0.5f * sin(t * (1f + rnd.nextFloat() * 2f) + it)).let { it * it }
        drawCircle(Color(0xFFD9E6FF), radius = (0.8f + rnd.nextFloat() * 1.4f) * d, center = Offset(x, y), alpha = tw * a)
    }
}

/** Hanukkah ground: a menorah on a windowsill, its candles lighting one by one. */
internal fun DrawScope.drawHanukkahGround(t: Float, p: Palette) {
    val a = p.hanukkah
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF081438)), startY = h * 0.75f, endY = h), alpha = a)
    drawRect(Color(0xFF1A2A5A), topLeft = Offset(0f, h * 0.92f), size = Size(w, h * 0.08f), alpha = 0.9f * a)
    menorah(Offset(w * 0.5f, h * 0.88f), w * 0.62f, litCount(t, 8), t, a)
}

// ---------------- Kwanzaa ----------------

/** Woven kente light bands slowly sliding across a warm night. */
internal fun DrawScope.drawKwanzaaSky(t: Float, p: Palette, shift: Offset) {
    val a = p.kwanzaa
    val w = size.width
    val h = size.height
    val d = density
    for (i in 0 until 4) {
        val y = h * (0.1f + i * 0.13f) + shift.y * 0.4f
        kenteBand(Offset(-20f * d, y), Offset(w + 20f * d, y + sin(t * 0.3f + i) * 10f * d), 18f * d, t * 0.05f * (if (i % 2 == 0) 1f else -1f) + i * 0.3f, 0.22f * a)
    }
    val sun = Offset(w * 0.5f, h * 0.55f)
    glow(sun, w * 0.7f, Color(0xFFFFB830), 0.25f * a)
}

/** Kwanzaa ground: a kinara on a woven mat, candles lighting from the center out. */
internal fun DrawScope.drawKwanzaaGround(t: Float, p: Palette) {
    val a = p.kwanzaa
    val w = size.width
    val h = size.height
    val d = density
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1A0A04)), startY = h * 0.74f, endY = h), alpha = a)
    kenteBand(Offset(0f, h * 0.94f), Offset(w, h * 0.94f), 26f * d, 0f, 0.9f * a)
    kinara(Offset(w * 0.5f, h * 0.9f), w * 0.7f, litCount(t, 7), t, a)
}

// ---------------- Lunar New Year ----------------

/** A red night with a dragon weaving across the sky and fireworks. */
internal fun DrawScope.drawLunarSky(t: Float, p: Palette, shift: Offset) {
    val a = p.lunar
    val w = size.width
    val h = size.height
    val d = density
    val mc = Offset(w * 0.24f, h * 0.36f) + shift * 0.5f
    glow(mc, 120f * d, Color(0xFFFFD86B), 0.35f * a)
    drawCircle(Color(0xFFFFE8A8), radius = 32f * d, center = mc, alpha = 0.9f * a)
    // Fireworks.
    for (i in 0 until 3) {
        val k = wrap(t / (3.6f + i) + i * 0.3f)
        firework(Offset(w * (0.55f + i * 0.15f), h * (0.08f + i * 0.06f)), (44f + i * 10f) * d, k, listOf(Color(0xFFFFC23D), Color(0xFFFF5A3D), Color(0xFFFFE8A8))[i], a)
    }
    // The dragon: every 16 seconds it swims across the sky.
    val k = wrap(t / 16f)
    if (k < 0.55f) {
        val f = k / 0.55f
        val headX = -120f * d + f * (w + 600f * d)
        val baseY = h * 0.3f
        val seg = 13f * d
        fun at(s: Float) = Offset(headX - s * seg * 1.3f, baseY + sin(f * 9f - s * 0.45f + t) * 34f * d)
        for (s in 24 downTo 1) {
            val c = at(s.toFloat())
            if (c.x < -30f * d || c.x > w + 30f * d) continue
            dragonScale(c, seg * (1f - s / 40f), s, a)
            if (s % 6 == 3) {
                for (side in listOf(-1f, 1f)) drawLine(Color(0xFFFFC23D), c, c + Offset(-6f * d, side * 16f * d), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = a)
            }
        }
        val head = at(0f)
        val next = at(0.5f)
        dragonHead(head, seg * 1.2f, kotlin.math.atan2(head.y - next.y, head.x - next.x), t, a)
    }
}

/** Lunar New Year ground: rows of red lanterns swaying with the luck character, and plum blossoms. */
internal fun DrawScope.drawLunarGround(t: Float, p: Palette) {
    val a = p.lunar
    val w = size.width
    val h = size.height
    val d = density
    // A string of lanterns across the top.
    // A string of lanterns across the right half, clear of the clock.
    val x0 = w * 0.52f
    val sag = Path().apply {
        moveTo(x0, 26f * d)
        quadraticTo((x0 + w) / 2f, 70f * d, w, 26f * d)
    }
    drawPath(sag, Color(0xFFFFC23D), alpha = 0.8f * a, style = Stroke(1.5f * d))
    for (i in 0 until 3) {
        val f = (i + 0.5f) / 3f
        val y = 26f * d + (1f - (2f * f - 1f).let { it * it }) * 22f * d
        redLantern(Offset(x0 + (w - x0) * f, y), 18f * d, sin(t * 1.4f + i) * 6f, 0.8f + 0.2f * sin(t * 3f + i), a, mark = "福")
    }
    // Plum blossom branch in the lower corner.
    val branch = Path().apply {
        moveTo(w * 0.02f, h * 0.98f)
        cubicTo(w * 0.12f, h * 0.88f, w * 0.22f, h * 0.9f, w * 0.36f, h * 0.82f)
    }
    drawPath(branch, Color(0xFF2A1008), alpha = a, style = Stroke(5f * d, cap = StrokeCap.Round))
    val rnd = Random(88)
    repeat(9) {
        val f = rnd.nextFloat()
        val bx = w * (0.04f + f * 0.32f)
        val by = h * (0.97f - f * 0.15f) + (rnd.nextFloat() - 0.5f) * 20f * d
        for (j in 0 until 5) {
            val ang = j * TAU / 5f + it
            drawCircle(Color(0xFFFFB3C7), radius = 3.2f * d, center = Offset(bx + cos(ang) * 3.5f * d, by + sin(ang) * 3.5f * d), alpha = 0.95f * a)
        }
        drawCircle(Color(0xFFFFE08A), radius = 1.5f * d, center = Offset(bx, by), alpha = a)
    }
    // Falling blossom petals.
    repeat(8) {
        val x = wrap(rnd.nextFloat() + t * 0.01f) * w
        val y = wrap(rnd.nextFloat() + t * (0.03f + it * 0.004f)) * h
        drawOval(Color(0xFFFFC8D6), topLeft = Offset(x, y), size = Size(5f * d, 3.5f * d), alpha = 0.8f * a * abs(sin(t + it)))
    }
}
