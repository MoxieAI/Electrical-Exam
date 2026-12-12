package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/*
 * The nine themed skies: wizard, military, math, magical girl, girly, edgy, cartoon, punk
 * and goth. Each is drawn from time alone, so the sky keeps no state and the live
 * wallpaper paints exactly the same picture.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f
private fun deg(rad: Float) = rad * 180f / PI.toFloat()

/** Wizard: a huge magic circle of runes turning slowly, with constellations above. */
internal fun DrawScope.drawArcane(stars: List<Star>, t: Float, p: Palette, shift: Offset) {
    val a = p.arcane
    val w = size.width
    val h = size.height
    val d = density
    // Constellations: join some neighboring stars in the upper sky.
    for (i in 0 until stars.size - 1 step 2) {
        val s1 = stars[i]
        val s2 = stars[i + 1]
        if (s1.y > 0.45f || s2.y > 0.45f) continue
        val p1 = Offset(s1.x * w, s1.y * h * 0.8f)
        val p2 = Offset(s2.x * w, s2.y * h * 0.8f)
        if ((p1 - p2).getDistance() > w * 0.3f) continue
        drawLine(p.glow3, p1, p2, strokeWidth = 0.7f * d, alpha = 0.22f * a)
    }

    val c = Offset(w * 0.5f, h * 0.43f) + shift
    val r = w * 0.44f
    val pulse = 0.75f + 0.25f * sin(t * 0.8f)
    val gold = p.glow2
    val violet = p.glow1
    val al = 0.42f * a * pulse
    val stroke = 1.4f * d
    drawCircle(radialBrush(listOf(violet.copy(alpha = 0.26f * a), Color.Transparent), center = c, radius = r * 1.25f), radius = r * 1.25f, center = c)
    // Outer double ring with runes riding between.
    drawCircle(gold, r, c, alpha = al * 0.35f, style = Stroke(stroke * 5f))
    drawCircle(gold, r, c, alpha = al, style = Stroke(stroke))
    drawCircle(gold, r * 0.86f, c, alpha = al, style = Stroke(stroke * 0.8f))
    rotate(t * 4f, pivot = c) {
        val n = 20
        for (i in 0 until n) {
            val ang = i * TAU_F / n
            val pos = c + Offset(cos(ang), sin(ang)) * (r * 0.93f)
            rotate(deg(ang) + 90f, pivot = pos) {
                drawRune(i * 7, pos, r * 0.085f, gold, al * 1.3f, stroke * 0.9f)
            }
        }
    }
    // A hexagram turning the other way.
    rotate(-t * 7f, pivot = c) {
        val rr = r * 0.74f
        for (flip in 0..1) {
            val tri = Path()
            for (k in 0..2) {
                val ang = -PI.toFloat() / 2f + flip * PI.toFloat() + k * TAU_F / 3f
                val pt = c + Offset(cos(ang), sin(ang)) * rr
                if (k == 0) tri.moveTo(pt.x, pt.y) else tri.lineTo(pt.x, pt.y)
            }
            tri.close()
            drawPath(tri, violet, alpha = al * 0.5f, style = Stroke(stroke * 4f, join = StrokeJoin.Round))
            drawPath(tri, gold, alpha = al, style = Stroke(stroke, join = StrokeJoin.Round))
        }
        drawCircle(gold, rr, c, alpha = al * 0.8f, style = Stroke(stroke * 0.8f))
    }
    // An inner dial of ticks and a tiny sigil.
    rotate(t * 12f, pivot = c) {
        for (i in 0 until 36) {
            val ang = i * TAU_F / 36f
            val inner = r * (if (i % 3 == 0) 0.36f else 0.39f)
            drawLine(gold, c + Offset(cos(ang), sin(ang)) * inner, c + Offset(cos(ang), sin(ang)) * (r * 0.42f), strokeWidth = stroke * 0.8f, alpha = al)
        }
    }
    drawCircle(gold, r * 0.42f, c, alpha = al, style = Stroke(stroke))
    drawPath(star5Path(c, r * 0.18f, 0.38f, turn = -t * 0.2f), gold, alpha = al * 0.9f, style = Stroke(stroke, join = StrokeJoin.Round))
    drawCircle(Color.White, radius = 3f * d, center = c, alpha = 0.6f * a * pulse)
}

/** Military: a radar sweeping over a tactical grid and contour map, with blips lighting up. */
internal fun DrawScope.drawRadar(t: Float, p: Palette, shift: Offset) {
    val a = p.radar
    val w = size.width
    val h = size.height
    val d = density
    val green = p.glow1
    // Tactical grid.
    val cell = 44f * d
    var x = (shift.x % cell)
    while (x < w) {
        drawLine(green, Offset(x, 0f), Offset(x, h), strokeWidth = 0.6f * d, alpha = 0.06f * a)
        x += cell
    }
    var y = (shift.y % cell)
    while (y < h) {
        drawLine(green, Offset(0f, y), Offset(w, y), strokeWidth = 0.6f * d, alpha = 0.06f * a)
        y += cell
    }
    // Contour lines, like a topographic map.
    for (k in 0..1) {
        val tc = if (k == 0) Offset(w * 0.18f, h * 0.8f) else Offset(w * 0.86f, h * 0.16f)
        for (ring in 1..6) {
            val path = Path()
            for (i in 0..48) {
                val ang = i * TAU_F / 48f
                val rr = ring * 24f * d * (1f + 0.14f * sin(ang * 3f + ring * 0.9f + k * 2f) + 0.06f * sin(ang * 5f - ring))
                val pt = tc + Offset(cos(ang) * rr, sin(ang) * rr * 0.8f)
                if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(path, p.glow3, alpha = 0.11f * a, style = Stroke(0.9f * d))
        }
    }

    val c = Offset(w * 0.5f, h * 0.44f) + shift
    val r = w * 0.46f
    for (i in 1..4) drawCircle(green, r * i / 4f, c, alpha = 0.22f * a, style = Stroke(1f * d))
    drawLine(green, c - Offset(r, 0f), c + Offset(r, 0f), strokeWidth = 0.8f * d, alpha = 0.2f * a)
    drawLine(green, c - Offset(0f, r), c + Offset(0f, r), strokeWidth = 0.8f * d, alpha = 0.2f * a)
    for (i in 0 until 72) {
        val ang = i * TAU_F / 72f
        val len = if (i % 6 == 0) 10f * d else 4f * d
        drawLine(green, c + Offset(cos(ang), sin(ang)) * r, c + Offset(cos(ang), sin(ang)) * (r + len), strokeWidth = 1f * d, alpha = 0.3f * a)
    }
    // The sweep: a bright arm with a fading wedge behind it.
    val sweep = (t * 60f) % 360f
    rotate(sweep, pivot = c) {
        drawCircle(
            Brush.sweepGradient(0f to Color.Transparent, 0.78f to Color.Transparent, 1f to green.copy(alpha = 0.42f * a), center = c),
            radius = r, center = c,
        )
        drawLine(green, c, c + Offset(r, 0f), strokeWidth = 2f * d, alpha = 0.85f * a)
    }
    // Contacts glow when the arm passes, then fade; two are hostile.
    val rnd = Random(5)
    repeat(8) { i ->
        val ang = rnd.nextFloat() * 360f
        val dist = r * (0.2f + rnd.nextFloat() * 0.75f)
        val drift = sin(t * 0.05f + i) * 6f * d
        val pos = c + Offset(cos(ang * PI.toFloat() / 180f), sin(ang * PI.toFloat() / 180f)) * dist + Offset(drift, 0f)
        val since = ((sweep - ang) % 360f + 360f) % 360f
        val glow = exp(-since / 80f)
        val col = if (i % 4 == 1) Color(0xFFFF5252) else green
        drawCircle(col, radius = 3.2f * d, center = pos, alpha = (0.12f + 0.88f * glow) * a)
        if (since < 70f) drawCircle(col, radius = (3f + since / 70f * 14f) * d, center = pos, alpha = (1f - since / 70f) * 0.7f * a, style = Stroke(1.2f * d))
    }
}

/** Math: graph paper with a unit circle drawing a sine wave, a Lissajous knot and a golden spiral. */
internal fun DrawScope.drawBlueprint(t: Float, p: Palette) {
    val a = p.blueprint
    val w = size.width
    val h = size.height
    val d = density
    val ink = Color.White
    val minor = 16f * d
    var i = 0
    var x = 0f
    while (x < w) {
        drawLine(ink, Offset(x, 0f), Offset(x, h), strokeWidth = (if (i % 5 == 0) 1f else 0.5f) * d, alpha = (if (i % 5 == 0) 0.15f else 0.06f) * a)
        x += minor
        i++
    }
    i = 0
    var y = 0f
    while (y < h) {
        drawLine(ink, Offset(0f, y), Offset(w, y), strokeWidth = (if (i % 5 == 0) 1f else 0.5f) * d, alpha = (if (i % 5 == 0) 0.15f else 0.06f) * a)
        y += minor
        i++
    }
    // Unit circle at the left feeding a scrolling sine wave.
    val cy = h * 0.56f
    val rr = w * 0.12f
    val cc = Offset(rr + 24f * d, cy)
    val th = t * 0.9f
    drawLine(ink, Offset(0f, cy), Offset(w, cy), strokeWidth = 1f * d, alpha = 0.35f * a)
    drawLine(ink, Offset(cc.x, cy - rr * 1.5f), Offset(cc.x, cy + rr * 1.5f), strokeWidth = 1f * d, alpha = 0.35f * a)
    drawCircle(p.glow1, rr, cc, alpha = 0.6f * a, style = Stroke(1.5f * d))
    val pt = cc + Offset(cos(th) * rr, -sin(th) * rr)
    drawLine(p.glow3, cc, pt, strokeWidth = 1.5f * d, alpha = 0.8f * a)
    drawArc(p.glow3, 0f, -deg(th % TAU_F), false, topLeft = cc - Offset(rr * 0.3f, rr * 0.3f), size = Size(rr * 0.6f, rr * 0.6f), alpha = 0.7f * a, style = Stroke(1.2f * d))
    val x0 = cc.x + rr + 14f * d
    drawLine(p.glow3, pt, Offset(x0, pt.y), strokeWidth = 1f * d, alpha = 0.5f * a, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * d, 4f * d)))
    val wave = Path()
    var sx = x0
    while (sx <= w) {
        val sy = cy - sin(th - (sx - x0) / rr) * rr
        if (sx == x0) wave.moveTo(sx, sy) else wave.lineTo(sx, sy)
        sx += 3f * d
    }
    drawPath(wave, p.glow1, alpha = 0.8f * a, style = Stroke(2f * d, cap = StrokeCap.Round))
    drawCircle(p.glow3, radius = 3.5f * d, center = pt, alpha = a)
    drawCircle(p.glow3, radius = 3.5f * d, center = Offset(x0, pt.y), alpha = a)

    // A Lissajous knot in the upper right that slowly changes phase.
    val lc = Offset(w * 0.76f, h * 0.2f)
    val la = w * 0.13f
    val knot = Path()
    for (k in 0..160) {
        val s = k / 160f * TAU_F
        val px = lc.x + sin(3f * s + t * 0.25f) * la
        val py = lc.y + sin(2f * s) * la * 0.8f
        if (k == 0) knot.moveTo(px, py) else knot.lineTo(px, py)
    }
    drawPath(knot, p.glow1, alpha = 0.32f * a, style = Stroke(1.2f * d))
    // A golden spiral turning at the bottom right.
    val gc = Offset(w * 0.74f, h * 0.84f)
    val r0 = w * 0.26f / exp(0.3063f * 4f * PI.toFloat())
    val spiral = Path()
    for (k in 0..140) {
        val s = k / 140f * 4f * PI.toFloat()
        val sr = r0 * exp(0.3063f * s)
        val ang = s + t * 0.15f
        val px = gc.x + cos(ang) * sr
        val py = gc.y + sin(ang) * sr
        if (k == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
    }
    drawPath(spiral, p.glow3, alpha = 0.3f * a, style = Stroke(1.4f * d))
}

/** Magical girl: a glowing crescent, flowing ribbons, rising hearts and twinkles. */
internal fun DrawScope.drawSparkleDream(t: Float, p: Palette, shift: Offset) {
    val a = p.sparkle
    val w = size.width
    val h = size.height
    val d = density
    // Two ribbons flowing across the sky.
    for (k in 0..1) {
        val col = if (k == 0) p.glow1 else p.glow2
        val base = h * (0.3f + 0.32f * k)
        val top = Path()
        val bottom = ArrayList<Offset>()
        var x = -20f * d
        while (x <= w + 20f * d) {
            val y = base + h * 0.05f * sin(x / w * 4f + t * 0.5f + k * 2f)
            val thick = 16f * d * (0.55f + 0.45f * sin(x / w * 6f + t * 0.8f + k))
            if (x < 0f) top.moveTo(x, y) else top.lineTo(x, y)
            bottom += Offset(x, y + thick)
            x += 10f * d
        }
        for (pt in bottom.asReversed()) top.lineTo(pt.x, pt.y)
        top.close()
        drawPath(top, Brush.horizontalGradient(listOf(col.copy(alpha = 0.05f * a), col.copy(alpha = 0.3f * a), col.copy(alpha = 0.05f * a))))
    }
    // The moon.
    val mc = Offset(w * 0.8f, h * 0.13f) + shift * 0.6f
    val mr = 30f * d
    drawCircle(radialBrush(listOf(Color(0xFFFFF4C9).copy(alpha = 0.45f * a), Color.Transparent), center = mc, radius = mr * 3f), radius = mr * 3f, center = mc)
    drawPath(crescentShape(mc, mr), Color(0xFFFFF4C9), alpha = 0.95f * a)
    drawPath(twinklePath(mc + Offset(-mr * 0.9f, mr * 0.7f), mr * 0.35f), Color.White, alpha = (0.5f + 0.5f * sin(t * 3f)) * a)
    // Hearts drifting up.
    val rnd = Random(41)
    repeat(9) {
        val k = wrap(rnd.nextFloat() + t * (0.012f + rnd.nextFloat() * 0.012f))
        val hx = rnd.nextFloat() * w + sin(t * 0.6f + it) * 14f * d
        val hy = h * (1.05f - k * 1.1f)
        val hr = (8f + rnd.nextFloat() * 14f) * d
        val col = if (it % 2 == 0) Color(0xFFFF8AD8) else Color(0xFFFFC4EC)
        drawPath(heartShape(Offset(hx, hy), hr), col, alpha = 0.22f * a * sin(k * PI.toFloat()))
    }
    // Twinkles.
    val tw = Path()
    val cols = listOf(Color.White, p.glow2, p.glow3, Color(0xFFFFB8EC))
    repeat(22) {
        val sx = rnd.nextFloat() * w
        val sy = rnd.nextFloat() * h * 0.85f
        val ph = rnd.nextFloat() * 6.28f
        val k = (0.5f + 0.5f * sin(t * (1.5f + rnd.nextFloat() * 2f) + ph)).let { it * it }
        val sr = (4f + rnd.nextFloat() * 7f) * d * (0.4f + 0.6f * k)
        drawPath(twinklePath(Offset(sx, sy), sr, into = tw), cols[it.mod(cols.size)], alpha = (0.2f + 0.8f * k) * a)
    }
}

/** Girly: pink satin folds, polka dots and a few bows floating by. */
internal fun DrawScope.drawSilk(t: Float, p: Palette) {
    val a = p.silk
    val w = size.width
    val h = size.height
    val d = density
    if (w < 1f || h < 1f) return
    rotate(-26f, pivot = center) {
        val bands = 8
        val bandH = h * 1.6f / bands
        for (i in 0 until bands) {
            val y0 = -h * 0.3f + i * bandH + sin(t * 0.35f + i) * bandH * 0.12f
            val path = Path()
            var x = -w * 0.6f
            path.moveTo(x, y0)
            while (x <= w * 1.6f) {
                path.lineTo(x, y0 + sin(x / w * 5f + t * 0.5f + i * 1.1f) * bandH * 0.18f)
                x += w / 24f
            }
            path.lineTo(w * 1.6f, y0 + bandH * 1.2f)
            path.lineTo(-w * 0.6f, y0 + bandH * 1.2f)
            path.close()
            drawPath(
                path,
                Brush.verticalGradient(
                    listOf(p.glow3.copy(alpha = 0.22f * a), p.glow1.copy(alpha = 0.1f * a), Color.Black.copy(alpha = 0.12f * a)),
                    startY = y0, endY = y0 + bandH,
                ),
            )
        }
    }
    // Polka dots drifting slowly.
    val gap = 34f * d
    val drift = (t * 4f * d) % gap
    var row = 0
    var y = -gap + drift
    while (y < h + gap) {
        var x = (if (row % 2 == 0) 0f else gap / 2f) - gap + drift
        while (x < w + gap) {
            drawCircle(Color.White, radius = 2.6f * d, center = Offset(x, y), alpha = 0.09f * a)
            x += gap
        }
        y += gap
        row++
    }
    // Bows.
    val rnd = Random(77)
    repeat(5) {
        val bx = wrap(rnd.nextFloat() + t * 0.008f * (1f + it * 0.2f)) * (w + 80f * d) - 40f * d
        val by = h * (0.12f + rnd.nextFloat() * 0.75f) + sin(t * 0.7f + it) * 10f * d
        rotate(sin(t * 0.9f + it) * 14f, pivot = Offset(bx, by)) {
            drawBow(Offset(bx, by), (9f + rnd.nextFloat() * 8f) * d, if (it % 2 == 0) Color(0xFFFF6FA8) else Color(0xFFFFE3EE), 0.38f * a)
        }
    }
    val tw = Path()
    repeat(12) {
        val sx = rnd.nextFloat() * w
        val sy = rnd.nextFloat() * h
        val k = (0.5f + 0.5f * sin(t * (2f + rnd.nextFloat() * 2f) + it)).let { it * it * it }
        drawPath(twinklePath(Offset(sx, sy), 6f * d * k, into = tw), Color.White, alpha = 0.7f * k * a)
    }
}

/** Edgy: cracked black glass, barbed wire, claw slashes and glitch lines. */
internal fun DrawScope.drawShatter(t: Float, p: Palette, shift: Offset) {
    val a = p.shatter
    val w = size.width
    val h = size.height
    val d = density
    val rnd = Random(13)
    for ((ix, impact) in listOf(Offset(w * 0.74f, h * 0.28f), Offset(w * 0.2f, h * 0.68f)).withIndex()) {
        val c = impact + shift * 0.5f
        val arms = 11
        val pts = Array(arms) { arrayOfNulls<Offset>(5) }
        val cracks = Path()
        for (arm in 0 until arms) {
            var pt = c
            val a0 = arm * TAU_F / arms + rnd.nextFloat() * 0.4f
            cracks.moveTo(pt.x, pt.y)
            for (s in 0 until 5) {
                val ang = a0 + (rnd.nextFloat() - 0.5f) * 0.5f
                pt += Offset(cos(ang), sin(ang)) * (w * (0.05f + 0.06f * s) * (0.7f + rnd.nextFloat() * 0.6f))
                cracks.lineTo(pt.x, pt.y)
                pts[arm][s] = pt
            }
        }
        // The web: rings joining the arms.
        for (s in 0 until 3) {
            for (arm in 0 until arms) {
                val p1 = pts[arm][s]!!
                val p2 = pts[(arm + 1) % arms][s]!!
                cracks.moveTo(p1.x, p1.y)
                val mid = (p1 + p2) / 2f + (c - (p1 + p2) / 2f) * 0.12f
                cracks.quadraticTo(mid.x, mid.y, p2.x, p2.y)
            }
        }
        val pulse = 0.5f + 0.5f * sin(t * 1.6f + ix * 2f)
        drawPath(cracks, p.glow1, alpha = 0.3f * pulse * a, style = Stroke(4f * d, join = StrokeJoin.Round))
        drawPath(cracks, Color.White, alpha = 0.28f * a, style = Stroke(1f * d, join = StrokeJoin.Round))
        drawCircle(radialBrush(listOf(Color.White.copy(alpha = 0.35f * a), Color.Transparent), center = c, radius = 18f * d), radius = 18f * d, center = c)
    }
    // Barbed wire sagging across.
    val y0 = h * 0.6f
    val sag = 26f * d
    val sway = sin(t * 0.6f) * 4f * d
    for (strand in 0..1) {
        val path = Path()
        var x = 0f
        while (x <= w) {
            val u = (x - w / 2f) / (w / 2f)
            val y = y0 + sag * (1f - u * u) + sway + sin(x / (7f * d) + strand * PI.toFloat()) * 2.2f * d
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 3f * d
        }
        drawPath(path, Color(0xFF8A8A8A), alpha = 0.55f * a, style = Stroke(1.6f * d))
    }
    var bx = 18f * d
    while (bx < w) {
        val u = (bx - w / 2f) / (w / 2f)
        val by = y0 + sag * (1f - u * u) + sway
        for (k in 0..1) {
            val ang = (if (k == 0) 0.9f else -0.9f)
            val dx = cos(ang) * 7f * d
            val dy = sin(ang) * 7f * d
            drawLine(Color(0xFFB0B0B0), Offset(bx - dx, by - dy), Offset(bx + dx, by + dy), strokeWidth = 1.4f * d, alpha = 0.6f * a)
        }
        bx += 38f * d
    }
    // Claw slashes rip across every few seconds.
    val period = 7f
    val cycle = floor(t / period).toInt()
    val k = (t % period)
    if (k < 2.4f) {
        val r2 = Random(cycle * 17 + 3)
        val sc = Offset(w * (0.2f + r2.nextFloat() * 0.6f), h * (0.15f + r2.nextFloat() * 0.6f))
        val draw = (k / 0.25f).coerceAtMost(1f)
        val fade = if (k < 0.25f) 1f else 1f - (k - 0.25f) / 2.15f
        drawClaw(sc, 90f * d, draw, p.glow1, fade * a, d)
    }
    // Glitch bars.
    val g = Random(floor(t * 8f).toInt())
    if (g.nextFloat() < 0.25f) {
        repeat(1 + g.nextInt(3)) {
            val gy = g.nextFloat() * h
            drawRect(if (g.nextBoolean()) p.glow1 else Color.White, topLeft = Offset(0f, gy), size = Size(w, (1f + g.nextFloat() * 3f) * d), alpha = 0.14f * a)
        }
    }
}

/** Three tapered claw marks, drawn in from top right to bottom left as [progress] goes 0..1. */
internal fun DrawScope.drawClaw(c: Offset, len: Float, progress: Float, color: Color, alpha: Float, d: Float) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    val dir = Offset(-0.55f, 0.83f)
    val normal = Offset(0.83f, 0.55f)
    for (i in -1..1) {
        val start = c + normal * (i * len * 0.22f) - dir * (len * 0.5f) + dir * (abs(i) * len * 0.08f)
        val l = len * (1f - abs(i) * 0.15f) * progress
        val end = start + dir * l
        val wide = 5f * d
        val mid = (start + end) / 2f
        val path = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(mid.x + normal.x * wide, mid.y + normal.y * wide, end.x, end.y)
            quadraticTo(mid.x - normal.x * wide * 0.3f, mid.y - normal.y * wide * 0.3f, start.x, start.y)
            close()
        }
        drawPath(path, color, alpha = a * 0.5f, style = Stroke(6f * d, join = StrokeJoin.Round))
        drawPath(path, color, alpha = a)
        drawLine(Color.White, start, end, strokeWidth = 1.2f * d, cap = StrokeCap.Round, alpha = a * 0.9f)
    }
}

/** Cartoon: a turning sunburst, halftone dots and puffy outlined clouds. */
internal fun DrawScope.drawToon(t: Float, p: Palette) {
    val a = p.toon
    val w = size.width
    val h = size.height
    val d = density
    val c = Offset(w * 0.5f, h * 0.36f)
    rotate(t * 3f, pivot = c) {
        val rays = 18
        val far = size.maxDimension * 1.2f
        for (i in 0 until rays) {
            val a0 = i * TAU_F / rays
            val a1 = a0 + TAU_F / rays / 2f
            val ray = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + cos(a0) * far, c.y + sin(a0) * far)
                lineTo(c.x + cos(a1) * far, c.y + sin(a1) * far)
                close()
            }
            drawPath(ray, p.glow1, alpha = 0.13f * a)
        }
    }
    drawCircle(radialBrush(listOf(Color(0xFFFFF3B0).copy(alpha = 0.5f * a), Color.Transparent), center = c, radius = w * 0.4f), radius = w * 0.4f, center = c)
    // Halftone dots getting bigger toward the bottom.
    val gap = 12f * d
    var y = h * 0.55f
    var row = 0
    while (y < h) {
        val k = (y - h * 0.55f) / (h * 0.45f)
        val rr = (0.4f + 2.6f * k) * d
        var x = if (row % 2 == 0) 0f else gap / 2f
        while (x < w) {
            drawCircle(Color.Black, radius = rr, center = Offset(x, y), alpha = 0.13f * a)
            x += gap
        }
        y += gap
        row++
    }
    // Clouds with fat black outlines.
    val rnd = Random(91)
    repeat(3) {
        val speed = 0.01f + rnd.nextFloat() * 0.01f
        val cw = (70f + rnd.nextFloat() * 40f) * d
        val cx = wrap(rnd.nextFloat() + t * speed) * (w + cw * 2f) - cw
        val cy = h * (0.08f + it * 0.24f + rnd.nextFloat() * 0.06f)
        val puffs = listOf(Offset(-0.6f, 0.15f) to 0.32f, Offset(-0.2f, -0.15f) to 0.42f, Offset(0.25f, -0.05f) to 0.38f, Offset(0.62f, 0.18f) to 0.28f, Offset(0f, 0.25f) to 0.36f)
        for ((o, r) in puffs) drawCircle(Color.Black, radius = cw * r + 3f * d, center = Offset(cx + o.x * cw, cy + o.y * cw), alpha = 0.6f * a)
        for ((o, r) in puffs) drawCircle(Color.White, radius = cw * r, center = Offset(cx + o.x * cw, cy + o.y * cw), alpha = 0.6f * a)
        drawCircle(Color(0xFFBFE4FF), radius = cw * 0.2f, center = Offset(cx + cw * 0.1f, cy + cw * 0.2f), alpha = 0.3f * a)
    }
    // "Ding" stars that pop in and out.
    repeat(6) {
        val sx = rnd.nextFloat() * w
        val sy = rnd.nextFloat() * h * 0.7f
        val k = sin(t * (1.2f + rnd.nextFloat()) + it * 2f).coerceAtLeast(0f)
        if (k > 0.05f) {
            val star = star5Path(Offset(sx, sy), 9f * d * k, 0.45f, turn = t)
            drawPath(star, Color.Black, alpha = 0.7f * a * k, style = Stroke(3f * d, join = StrokeJoin.Round))
            drawPath(star, Color(0xFFFFF27A), alpha = a * k)
        }
    }
}

/** Punk: a photocopied collage of torn paper, tape, spray splats, scribbles and specks. */
internal fun DrawScope.drawZine(t: Float, p: Palette) {
    val a = p.zine
    val w = size.width
    val h = size.height
    val d = density
    val rnd = Random(29)
    // Torn paper scraps.
    repeat(7) {
        val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
        val sw = (70f + rnd.nextFloat() * 90f) * d
        val sh = (40f + rnd.nextFloat() * 70f) * d
        val rot = (rnd.nextFloat() - 0.5f) * 40f
        val corners = listOf(Offset(-sw, -sh), Offset(sw, -sh), Offset(sw, sh), Offset(-sw, sh))
        val scrap = Path()
        for (e in 0 until 4) {
            val p0 = corners[e]
            val p1 = corners[(e + 1) % 4]
            for (s in 0 until 9) {
                val q = p0 + (p1 - p0) * (s / 9f)
                val jag = Offset((rnd.nextFloat() - 0.5f) * 6f * d, (rnd.nextFloat() - 0.5f) * 6f * d)
                val pt = c + q * 0.5f + jag
                if (e == 0 && s == 0) scrap.moveTo(pt.x, pt.y) else scrap.lineTo(pt.x, pt.y)
            }
        }
        scrap.close()
        val paper = if (it % 3 == 0) Color(0xFFFFC6E0) else Color(0xFFEDE6D6)
        rotate(rot, pivot = c) { drawPath(scrap, paper, alpha = (0.07f + rnd.nextFloat() * 0.06f) * a) }
    }
    // Tape.
    repeat(4) {
        val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
        rotate((rnd.nextFloat() - 0.5f) * 90f, pivot = c) {
            drawRect(Color(0xFFFFF3A0), topLeft = c - Offset(36f * d, 9f * d), size = Size(72f * d, 18f * d), alpha = 0.12f * a)
        }
    }
    // Spray splats with running drips.
    val neon = listOf(p.glow1, p.glow2, p.glow3, p.glow1)
    repeat(4) {
        val c = Offset(w * (0.12f + rnd.nextFloat() * 0.76f), h * (0.1f + rnd.nextFloat() * 0.75f))
        val r = (22f + rnd.nextFloat() * 26f) * d
        val col = neon[it]
        drawPath(splatShape(c, r, it * 13 + 5), col, alpha = 0.32f * a)
        drawDrips(c, r, it, r * (1.2f + 0.3f * sin(t * 0.3f + it)), col, 0.32f * a)
    }
    // Scribbled stars and Xs.
    repeat(3) {
        val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
        drawPath(star5Path(c, (14f + rnd.nextFloat() * 10f) * d, 0.42f, turn = rnd.nextFloat()), Color.White, alpha = 0.26f * a, style = Stroke(2f * d, join = StrokeJoin.Round))
    }
    repeat(4) {
        val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
        val s = (8f + rnd.nextFloat() * 6f) * d
        drawLine(Color.White, c - Offset(s, s), c + Offset(s, s), strokeWidth = 2.4f * d, cap = StrokeCap.Round, alpha = 0.26f * a)
        drawLine(Color.White, c + Offset(-s, s), c + Offset(s, -s), strokeWidth = 2.4f * d, cap = StrokeCap.Round, alpha = 0.26f * a)
    }
    // Photocopier specks, jumping a few times a second.
    val specks = Random(floor(t * 3f).toInt())
    repeat(140) {
        drawRect(
            if (specks.nextBoolean()) Color.Black else Color.White,
            topLeft = Offset(specks.nextFloat() * w, specks.nextFloat() * h),
            size = Size(1.4f * d, 1.4f * d), alpha = 0.14f * a,
        )
    }
}

/** Goth, far part: a pale moon that blushes red now and then, wisps of cloud and bats. */
internal fun DrawScope.drawGothic(t: Float, p: Palette, shift: Offset) {
    val a = p.gothic
    val w = size.width
    val h = size.height
    val d = density
    val mc = Offset(w * 0.72f, h * 0.15f) + shift * 0.6f
    val mr = 42f * d
    val blood = (0.5f + 0.5f * sin(t * 0.12f)).let { it * it }
    drawCircle(radialBrush(listOf(Color(0xFFE8D8FF).copy(alpha = 0.3f * a), Color.Transparent), center = mc, radius = mr * 3.2f), radius = mr * 3.2f, center = mc)
    drawCircle(Color(0xFFF1E9FF), radius = mr, center = mc, alpha = 0.9f * a)
    drawCircle(p.glow2, radius = mr, center = mc, alpha = 0.45f * blood * a)
    for ((o, r) in listOf(Offset(-0.3f, -0.2f) to 0.22f, Offset(0.25f, 0.15f) to 0.16f, Offset(-0.1f, 0.4f) to 0.12f, Offset(0.35f, -0.35f) to 0.09f)) {
        drawCircle(Color(0xFF6B5A86), radius = mr * r, center = mc + o * mr, alpha = 0.18f * a)
    }
    // Wisps drifting over the moon.
    for (i in 0..2) {
        val wx = wrap(i * 0.37f + t * 0.01f * (1f + i * 0.3f)) * (w + 200f * d) - 100f * d
        val wy = mc.y + (i - 1) * 22f * d
        drawOval(Color(0xFF120818), topLeft = Offset(wx - 70f * d, wy - 6f * d), size = Size(140f * d, 12f * d), alpha = 0.7f * a)
    }
    // Bats looping across the sky.
    val rnd = Random(66)
    repeat(6) {
        val speed = 0.03f + rnd.nextFloat() * 0.03f
        val bx = wrap(rnd.nextFloat() + t * speed) * (w + 80f * d) - 40f * d
        val by = h * (0.06f + rnd.nextFloat() * 0.38f) + sin(t * 2f + it) * 18f * d
        val flap = sin(t * (14f + it) + it)
        drawBat(bx, by, (5f + rnd.nextFloat() * 4f) * d, flap, p.glow1, 0.85f * a)
    }
}

/** Goth, near part: spires against the sky with flickering windows, and fog rolling in. */
internal fun DrawScope.drawGothicGround(t: Float, p: Palette) {
    val a = p.gothic
    val w = size.width
    val h = size.height
    val d = density
    val ground = h * 0.78f
    val rnd = Random(48)
    val skyline = Path().apply { moveTo(0f, h) }
    skyline.lineTo(0f, ground)
    val windows = ArrayList<Rect>()
    var x = 0f
    while (x < w) {
        val tw = (22f + rnd.nextFloat() * 34f) * d
        val th = (30f + rnd.nextFloat() * 110f) * d
        val roof = th * (0.35f + rnd.nextFloat() * 0.3f)
        skyline.lineTo(x, ground - th)
        skyline.lineTo(x + tw / 2f, ground - th - roof)
        skyline.lineTo(x + tw, ground - th)
        skyline.lineTo(x + tw, ground - th * 0.3f)
        if (rnd.nextFloat() < 0.7f) windows += Rect(Offset(x + tw / 2f - 3f * d, ground - th * 0.7f), Size(6f * d, 10f * d))
        x += tw
        val gapW = rnd.nextFloat() * 16f * d
        skyline.lineTo(x, ground - th * 0.3f)
        skyline.lineTo(x + gapW, ground - th * 0.3f)
        x += gapW
    }
    skyline.lineTo(w, h)
    skyline.close()
    drawPath(skyline, Color(0xFF040108), alpha = 0.95f * a)
    for ((i, r) in windows.withIndex()) {
        val flick = 0.55f + 0.45f * sin(t * (5f + i % 3) + i * 1.7f) * sin(t * 1.3f + i)
        drawRect(Color(0xFFFFB45C), topLeft = r.topLeft, size = r.size, alpha = flick.coerceIn(0f, 1f) * 0.8f * a)
        drawCircle(radialBrush(listOf(Color(0xFFFFB45C).copy(alpha = 0.3f * a * flick.coerceIn(0f, 1f)), Color.Transparent), center = r.center, radius = 14f * d), radius = 14f * d, center = r.center)
    }
    // Fog.
    for (i in 0 until 7) {
        val fx = wrap(i * 0.23f + t * 0.012f * (1f + i % 3 * 0.4f)) * (w + 300f * d) - 150f * d
        val fy = h * (0.74f + (i % 4) * 0.06f)
        val fr = (110f + (i % 3) * 40f) * d
        drawOval(
            radialBrush(listOf(Color(0xFFD8CCE8).copy(alpha = 0.1f * a), Color.Transparent), center = Offset(fx, fy), radius = fr),
            topLeft = Offset(fx - fr, fy - fr * 0.4f), size = Size(fr * 2f, fr * 0.8f),
        )
    }
}
