package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * Screen overlays for the themed worlds. Like the other overlays, every position is a pure
 * function of time and a fixed seed, so nothing is stored between frames.
 */

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f

/** Wizard: glowing runes drifting up and fading. */
internal fun DrawScope.runes(seeds: List<FloatArray>, t: Float, p: Palette) {
    val d = density
    val cols = listOf(p.glow1, p.glow2, p.glow3, p.accent)
    for ((i, s) in seeds.take(20).withIndex()) {
        val k = wrap(s[1] + t * (0.012f + s[2] * 0.016f))
        val y = size.height * (1.05f - k * 1.1f)
        val x = s[0] * size.width + sin(t * (0.4f + s[3]) + s[4] * 6f) * 16f * d
        val hgt = (12f + s[4] * 14f) * d
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        val glow = 0.6f + 0.4f * sin(t * (2f + s[3] * 2f) + i)
        val c = cols[i.mod(cols.size)]
        rotate(sin(t * 0.5f + i) * 12f, pivot = Offset(x, y)) {
            drawRune(i * 5 + 3, Offset(x, y), hgt, c, 0.25f * fade * glow, 5f * d)
            drawRune(i * 5 + 3, Offset(x, y), hgt, Color.White, 0.75f * fade * glow, 1.4f * d)
        }
    }
}

/** Military: a night-vision tint, corner brackets, a compass tape, a range ladder and readouts. */
internal fun DrawScope.hud(t: Float, p: Palette) {
    val d = density
    val w = size.width
    val h = size.height
    val g = Color(0xFF7CFF9E)
    drawRect(Color(0xFF3DFF7A), alpha = 0.045f)
    var y = 0f
    while (y < h) {
        drawLine(Color.Black, Offset(0f, y), Offset(w, y), strokeWidth = 1f * d, alpha = 0.07f)
        y += 4f * d
    }
    // A scan band rolling down.
    val band = wrap(t * 0.09f) * (h + 200f * d) - 100f * d
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, g.copy(alpha = 0.08f), Color.Transparent), startY = band - 60f * d, endY = band + 60f * d))
    // Corner brackets.
    val inset = 14f * d
    val len = 30f * d
    val sw = 2f * d
    for ((cx, cy) in listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)) {
        val x0 = if (cx == 0f) inset else w - inset
        val y0 = if (cy == 0f) inset + 26f * d else h - inset - 6f * d
        val dx = if (cx == 0f) len else -len
        val dy = if (cy == 0f) len else -len
        drawLine(g, Offset(x0, y0), Offset(x0 + dx, y0), strokeWidth = sw, alpha = 0.7f)
        drawLine(g, Offset(x0, y0), Offset(x0, y0 + dy), strokeWidth = sw, alpha = 0.7f)
    }
    // Compass tape across the top.
    val heading = 180f + 50f * sin(t * 0.08f)
    val tapeY = 52f * d
    val tapeW = w * 0.62f
    val left = (w - tapeW) / 2f
    val pxPerDeg = tapeW / 90f
    val firstTick = (floor((heading - 45f) / 5f) * 5f).toInt()
    var deg = firstTick
    while (deg <= heading + 45f) {
        val x = left + (deg - (heading - 45f)) * pxPerDeg
        if (x in left..(left + tapeW)) {
            val major = deg % 15 == 0
            drawLine(g, Offset(x, tapeY), Offset(x, tapeY + (if (major) 9f else 4f) * d), strokeWidth = 1.2f * d, alpha = 0.6f)
            if (deg % 45 == 0) {
                val label = when (((deg % 360) + 360) % 360) {
                    0 -> "N"; 90 -> "E"; 180 -> "S"; 270 -> "W"; else -> (((deg % 360) + 360) % 360).toString()
                }
                HudPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawLabel(label, x, tapeY + 22f * d, 10f * d, g, 0.75f, HudPaint)
            }
        }
        deg += 5
    }
    val mid = Path().apply {
        moveTo(w / 2f, tapeY - 2f * d)
        lineTo(w / 2f - 5f * d, tapeY - 9f * d)
        lineTo(w / 2f + 5f * d, tapeY - 9f * d)
        close()
    }
    drawPath(mid, g, alpha = 0.85f)
    // Range ladder on the left edge.
    val ladderX = 10f * d
    val step = 18f * d
    val scroll = (t * 9f * d) % step
    var ly = h * 0.3f + scroll
    while (ly < h * 0.7f) {
        drawLine(g, Offset(ladderX, ly), Offset(ladderX + 8f * d, ly), strokeWidth = 1f * d, alpha = 0.45f)
        ly += step
    }
    // Readouts on the right.
    HudPaint.textAlign = android.graphics.Paint.Align.RIGHT
    val rx = w - 12f * d
    val lines = listOf(
        "SYS OK",
        "HDG " + ((heading % 360f + 360f) % 360f).roundSafe().toString().padStart(3, '0'),
        "GRID 34T",
        "SIG " + (70 + (sin(t * 0.7f) * 20f).roundSafe()) + "%",
    )
    for ((i, line) in lines.withIndex()) drawLabel(line, rx, h * 0.42f + i * 14f * d, 9.5f * d, g, 0.6f, HudPaint)
    HudPaint.textAlign = android.graphics.Paint.Align.LEFT
    if ((t * 1.5f).toInt() % 2 == 0) drawCircle(Color(0xFFFF4D4D), radius = 3f * d, center = Offset(inset + 8f * d, inset + 48f * d), alpha = 0.9f)
    drawLabel("REC", inset + 16f * d, inset + 52f * d, 10f * d, g, 0.7f, HudPaint)
}

/** Math: equations and symbols floating up like chalk dust. */
internal fun DrawScope.formulas(seeds: List<FloatArray>, t: Float, p: Palette) {
    val d = density
    MathPaint.textAlign = android.graphics.Paint.Align.CENTER
    for ((i, s) in seeds.take(16).withIndex()) {
        val k = wrap(s[1] + t * (0.008f + s[2] * 0.01f))
        val y = size.height * (1.05f - k * 1.1f)
        val x = (0.12f + s[0] * 0.76f) * size.width + sin(t * 0.3f + s[3] * 6f) * 10f * d
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        if (i % 3 == 0) {
            drawLabel(MathGlyphs[i.mod(MathGlyphs.size)], x, y, (26f + s[4] * 20f) * d, p.glow1, 0.16f * fade, MathPaint)
        } else {
            drawLabel(Formulas[i.mod(Formulas.size)], x, y, (12f + s[4] * 6f) * d, Color.White, 0.3f * fade, MathPaint)
        }
    }
}

/** Magical girl: pastel twinkles, tiny hearts and stars floating up. */
internal fun DrawScope.sparkles(seeds: List<FloatArray>, t: Float) {
    val d = density
    val cols = listOf(Color.White, Color(0xFFFFB8EC), Color(0xFF9AE6FF), Color(0xFFFFF07A), Color(0xFFD6B8FF))
    val tw = Path()
    for ((i, s) in seeds.withIndex()) {
        val k = wrap(s[1] + t * (0.01f + s[2] * 0.02f))
        val y = size.height * (1.02f - k * 1.04f)
        val x = s[0] * size.width + sin(t * (0.6f + s[3]) + s[4] * 6f) * 12f * d
        val twinkle = (0.5f + 0.5f * sin(t * (2f + s[4] * 4f) + s[3] * 9f)).let { it * it }
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        val c = cols[i.mod(cols.size)]
        when (i % 5) {
            0 -> drawPath(heartShape(Offset(x, y), (3f + s[4] * 3f) * d), Color(0xFFFF8AD8), alpha = 0.6f * fade)
            1 -> drawPath(star5Path(Offset(x, y), (3f + s[4] * 3f) * d, turn = t * (0.5f + s[2])), c, alpha = 0.7f * fade * (0.4f + 0.6f * twinkle))
            else -> {
                val r = (2f + s[4] * 6f) * d * (0.3f + 0.7f * twinkle)
                drawPath(twinklePath(Offset(x, y), r, into = tw), c, alpha = (0.3f + 0.7f * twinkle) * fade)
                drawCircle(c, radius = r * 1.8f, center = Offset(x, y), alpha = 0.08f * twinkle * fade)
            }
        }
    }
}

/** Girly: bows tumbling down with a little glitter. */
internal fun DrawScope.bows(seeds: List<FloatArray>, t: Float) {
    val d = density
    val cols = listOf(Color(0xFFFF6FA8), Color(0xFFFFB3D1), Color(0xFFFFE3EE), Color(0xFFE0457E))
    for ((i, s) in seeds.take(16).withIndex()) {
        val y = wrap(s[1] + t * (0.018f + s[2] * 0.02f)) * (size.height + 40f * d) - 20f * d
        val x = s[0] * size.width + sin(t * (0.7f + s[3]) + s[4] * 6f) * 22f * d
        rotate(sin(t * (1f + s[2]) + i) * 30f, pivot = Offset(x, y)) {
            drawBow(Offset(x, y), (5f + s[4] * 6f) * d, cols[i.mod(cols.size)], 0.85f)
        }
    }
    val tw = Path()
    for ((i, s) in seeds.drop(16).take(20).withIndex()) {
        val y = wrap(s[1] + t * 0.03f) * size.height
        val x = s[0] * size.width
        val k = (0.5f + 0.5f * sin(t * (3f + s[4] * 4f) + i)).let { it * it * it }
        drawPath(twinklePath(Offset(x, y), 4f * d * k, into = tw), Color.White, alpha = 0.8f * k)
    }
}

/** Edgy: the screen looks cracked, with a glint sliding across now and then. */
internal fun DrawScope.cracked(t: Float) {
    val d = density
    val w = size.width
    val h = size.height
    val rnd = Random(404)
    for ((impact, reach) in listOf(Offset(w * 0.86f, h * 0.83f) to w * 0.7f, Offset(w * 0.08f, h * 0.1f) to w * 0.3f)) {
        val arms = 12
        val pts = Array(arms) { arrayOfNulls<Offset>(5) }
        val path = Path()
        for (arm in 0 until arms) {
            var pt = impact
            val a0 = arm * TAU_F / arms + rnd.nextFloat() * 0.35f
            path.moveTo(pt.x, pt.y)
            for (s in 0 until 5) {
                val ang = a0 + (rnd.nextFloat() - 0.5f) * 0.45f
                pt += Offset(cos(ang), sin(ang)) * (reach / 5f * (0.6f + rnd.nextFloat() * 0.8f))
                path.lineTo(pt.x, pt.y)
                pts[arm][s] = pt
                if (s == 2 && rnd.nextFloat() < 0.5f) {
                    val side = pt + Offset(cos(ang + 0.8f), sin(ang + 0.8f)) * (reach * 0.12f)
                    path.lineTo(side.x, side.y)
                    path.moveTo(pt.x, pt.y)
                }
            }
        }
        for (s in 0 until 2) {
            for (arm in 0 until arms) {
                val p1 = pts[arm][s]!!
                val p2 = pts[(arm + 1) % arms][s]!!
                path.moveTo(p1.x, p1.y)
                path.lineTo(p2.x, p2.y)
            }
        }
        translateBy(1.2f * d) { drawPath(path, Color.Black, alpha = 0.3f, style = Stroke(1.2f * d, join = StrokeJoin.Round)) }
        drawPath(path, Color.White, alpha = 0.38f, style = Stroke(0.9f * d, join = StrokeJoin.Round))
        drawCircle(Color.White, radius = 7f * d, center = impact, alpha = 0.35f)
        drawCircle(Color.White, radius = 14f * d, center = impact, alpha = 0.2f, style = Stroke(1f * d))
    }
    // A glint sweeping across every six seconds.
    val k = (t % 6f) / 1.2f
    if (k < 1f) {
        val x = -w * 0.3f + k * w * 1.6f
        drawRect(
            Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent), start = Offset(x - 60f * d, 0f), end = Offset(x + 60f * d, h * 0.3f)),
        )
    }
}

private inline fun DrawScope.translateBy(px: Float, block: DrawScope.() -> Unit) {
    drawContext.transform.translate(px, px)
    block()
    drawContext.transform.translate(-px, -px)
}

/** Cartoon: manga speed lines rushing in from the edges, with a big burst every few seconds. */
internal fun DrawScope.actionLines(t: Float) {
    val d = density
    val c = Offset(size.width / 2f, size.height * 0.45f)
    val outer = size.maxDimension
    val rnd = Random(floor(t * 12f).toInt())
    val burst = ((t % 4f) / 0.6f).let { if (it < 1f) 1f - it else 0f }
    val count = 64
    for (i in 0 until count) {
        val ang = i * TAU_F / count + rnd.nextFloat() * 0.08f
        val inner = outer * (0.42f + rnd.nextFloat() * 0.16f - burst * 0.12f)
        val half = (1.5f + rnd.nextFloat() * 3.5f) * d
        val dir = Offset(cos(ang), sin(ang))
        val normal = Offset(-dir.y, dir.x)
        val tip = c + dir * inner
        val base = c + dir * outer
        val wedge = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x + normal.x * half, base.y + normal.y * half)
            lineTo(base.x - normal.x * half, base.y - normal.y * half)
            close()
        }
        drawPath(wedge, Color.White, alpha = 0.12f + 0.2f * burst)
    }
}

/** Punk: neon splats spray onto the screen, drip, and fade out to make room for the next. */
internal fun DrawScope.sprayPaint(t: Float, p: Palette) {
    val d = density
    val cols = listOf(p.glow1, p.glow2, p.glow3, Color(0xFFFF2FA0), Color(0xFFCCFF00))
    for (slot in 0 until 6) {
        val period = 9f + slot * 1.3f
        val local = (t + slot * 2.7f) % period
        val cycle = floor((t + slot * 2.7f) / period).toInt()
        val life = 7f
        if (local > life) continue
        val r2 = Random(cycle * 31 + slot * 7)
        val c = Offset(size.width * (0.1f + r2.nextFloat() * 0.8f), size.height * (0.12f + r2.nextFloat() * 0.7f))
        val r = (18f + r2.nextFloat() * 22f) * d
        val col = cols[(slot + cycle).mod(cols.size)]
        val grow = (local / 0.15f).coerceAtMost(1f)
        val fade = if (local > life - 1.5f) (life - local) / 1.5f else 1f
        val a = 0.5f * fade
        // A mist of tiny dots.
        repeat(30) {
            val ang = r2.nextFloat() * TAU_F
            val dist = r * (1.1f + r2.nextFloat() * 1.3f)
            drawCircle(col, radius = (0.6f + r2.nextFloat() * 1.2f) * d, center = c + Offset(cos(ang), sin(ang)) * dist * grow, alpha = a * 0.6f)
        }
        drawPath(splatShape(c, r * grow, cycle * 13 + slot), col, alpha = a)
        drawDrips(c, r, cycle + slot, r * 2.6f * (local / 3f).coerceAtMost(1f), col, a)
    }
}

/** Goth: bats wheeling across and fog rolling along the bottom. */
internal fun DrawScope.batsAndFog(seeds: List<FloatArray>, t: Float, p: Palette) {
    val d = density
    val w = size.width
    val h = size.height
    for ((i, s) in seeds.take(12).withIndex()) {
        val speed = 0.025f + s[2] * 0.04f
        val dirRight = i % 2 == 0
        val k = wrap(s[0] + t * speed)
        val x = (if (dirRight) k else 1f - k) * (w + 80f * d) - 40f * d
        val y = h * (0.08f + s[1] * 0.6f) + sin(t * (1.5f + s[3]) + i) * 26f * d
        val flap = sin(t * (14f + s[4] * 8f) + i)
        drawBat(x, y, (4f + s[4] * 5f) * d, flap, p.glow1, 0.85f)
    }
    for (i in 0 until 8) {
        val fx = wrap(i * 0.19f + t * 0.015f * (1f + i % 3 * 0.5f)) * (w + 300f * d) - 150f * d
        val fy = h * (0.8f + (i % 4) * 0.05f)
        val fr = (120f + (i % 3) * 50f) * d
        drawOval(
            radialBrush(listOf(Color(0xFFD8CCE8).copy(alpha = 0.13f), Color.Transparent), center = Offset(fx, fy), radius = fr),
            topLeft = Offset(fx - fr, fy - fr * 0.4f), size = Size(fr * 2f, fr * 0.8f),
        )
    }
}
