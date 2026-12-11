package com.aether.launcher.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.data.Motes
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random
import com.aether.launcher.ui.theme.hsv

internal class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Float, val bright: Float)
internal class Mote(val x: Float, val y: Float, val size: Float, val speed: Float, val sway: Float)

/**
 * The living home-screen sky, in three parallax depths:
 * far   - twinkling stars, aurora ribbons and the occasional shooting star
 * mid   - huge soft color glows drifting on slow Lissajous paths
 * near  - motes of light rising through the screen
 * Every value is read inside the draw block, so animating costs a redraw, not a recomposition.
 */
@Composable
fun DynamicBackground(palette: State<Palette>, tilt: State<Offset>, modifier: Modifier = Modifier, motes: Motes = Motes.AUTO) {
    val time = LocalAnimTime.current
    val sky = remember { SkyAssets() }
    Canvas(modifier.fillMaxSize()) {
        val p = palette.value
        drawSky(sky, time.value, p, tilt.value, moteAmount(motes, p))
    }
}

/** How much of the drifting motes to draw: [Motes.AUTO] fades them out over your own wallpaper. */
fun moteAmount(motes: Motes, p: Palette): Float = when (motes) {
    Motes.ON -> 1f
    Motes.OFF -> 0f
    Motes.AUTO -> (1f - p.wallpaper).coerceIn(0f, 1f)
}

/** The stars, motes and scratch path the sky reuses every frame. */
class SkyAssets {
    internal val stars = Random(7).let { r ->
        List(120) { Star(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.3f, r.nextFloat() * 6.28f, 0.6f + r.nextFloat() * 2.2f, 0.4f + r.nextFloat() * 0.6f) }
    }
    internal val motes = Random(11).let { r ->
        List(28) { Mote(r.nextFloat(), r.nextFloat(), 1.2f + r.nextFloat() * 2.4f, 0.012f + r.nextFloat() * 0.03f, r.nextFloat() * 6.28f) }
    }
    internal val path = Path()
}

/** Draws the whole sky; shared by the home screen and the live wallpaper. */
fun DrawScope.drawSky(sky: SkyAssets, t: Float, p: Palette, tl: Offset, motes: Float = 1f) {
    val w = size.width
    val h = size.height

    // Sky
    val skyAlpha = 1f - p.wallpaper
    if (skyAlpha > 0.01f) {
        drawRect(
            Brush.verticalGradient(listOf(p.skyTop, lerp(p.skyTop, p.skyBottom, 0.55f), p.skyBottom)),
            alpha = skyAlpha,
        )
    }
    if (p.wallpaper > 0.01f) drawRect(Color.Black, alpha = 0.2f * p.wallpaper)

    // Far layer
    val far = Offset(tl.x * 10.dp.toPx(), tl.y * 10.dp.toPx())
    if (p.stars > 0.01f) {
        for (s in sky.stars) {
            val twinkle = 0.5f + 0.5f * sin(t * s.speed + s.phase)
            val alpha = p.stars * s.bright * (0.25f + 0.75f * twinkle) * (1f - s.y * 0.7f)
            drawCircle(
                Color.White,
                radius = s.radius * density * 0.7f,
                center = Offset(s.x * w, s.y * h * 0.8f) + far,
                alpha = alpha.coerceIn(0f, 1f),
            )
        }
        drawShootingStar(t, p.stars, far)
    }
    if (p.aurora > 0.01f) drawAurora(sky.path, t, p, far)
    if (p.galaxy > 0.01f) drawGalaxy(sky.stars, t, p, far)
    if (p.warp > 0.01f) drawWarp(sky.stars, t, p)
    if (p.matrix > 0.01f) drawCodeRain(t, p)
    // The themed worlds paint their far scenery here.
    if (p.blueprint > 0.01f) drawBlueprint(t, p)
    if (p.toon > 0.01f) drawToon(t, p)
    if (p.zine > 0.01f) drawZine(t, p)
    if (p.silk > 0.01f) drawSilk(t, p)
    if (p.gothic > 0.01f) drawGothic(t, p, far)
    if (p.sparkle > 0.01f) drawSparkleDream(t, p, far)
    // The seasonal worlds.
    if (p.harvest > 0.01f) drawHarvestSky(t, p, far)
    if (p.holi > 0.01f) drawHoliSky(t, p, far)
    if (p.valentine > 0.01f) drawValentineSky(t, p, far)
    if (p.xmas > 0.01f) drawXmasSky(t, p, far)
    if (p.diwali > 0.01f) drawDiwaliSky(t, p, far)
    if (p.hanukkah > 0.01f) drawHanukkahSky(t, p, far)
    if (p.kwanzaa > 0.01f) drawKwanzaaSky(t, p, far)
    if (p.lunar > 0.01f) drawLunarSky(t, p, far)
    // The world tour.
    drawTourSky(t, p, far)

    // Mid layer
    val mid = Offset(tl.x * 22.dp.toPx(), tl.y * 22.dp.toPx())
    val glows = arrayOf(p.glow1, p.glow2, p.glow3)
    val glowAlpha = 0.36f * (1f - 0.55f * p.wallpaper)
    for (i in 0 until 3) {
        val c = Offset(
            w * (0.5f + 0.4f * sin(t * (0.045f + 0.013f * i) + i * 2.1f)),
            h * (0.58f + 0.3f * cos(t * (0.037f + 0.011f * i) + i * 1.3f)),
        ) + mid
        val r = w * (0.62f + 0.12f * sin(t * 0.21f + i))
        drawCircle(
            radialBrush(listOf(glows[i].copy(alpha = glowAlpha), glows[i].copy(alpha = 0f)), center = c, radius = r),
            radius = r,
            center = c,
        )
    }

    if (p.grid > 0.01f) drawGrid(t, p, mid)
    if (p.lava > 0.01f) drawLavaLamp(t, p, mid)
    if (p.liquid > 0.01f) drawLiquidChrome(t, p, tl)
    if (p.rgb > 0.01f) drawRgbWave(t, p)
    if (p.arcane > 0.01f) drawArcane(sky.stars, t, p, mid)
    if (p.radar > 0.01f) drawRadar(t, p, mid)
    if (p.shatter > 0.01f) drawShatter(t, p, mid)
    if (p.gothic > 0.01f) drawGothicGround(t, p)
    if (p.harvest > 0.01f) drawHarvestGround(t, p)
    if (p.xmas > 0.01f) drawXmasGround(t, p)
    if (p.diwali > 0.01f) drawDiwaliGround(t, p)
    if (p.hanukkah > 0.01f) drawHanukkahGround(t, p)
    if (p.kwanzaa > 0.01f) drawKwanzaaGround(t, p)
    if (p.lunar > 0.01f) drawLunarGround(t, p)
    drawTourGround(t, p)

    // Near layer
    val near = Offset(tl.x * 36.dp.toPx(), tl.y * 36.dp.toPx())
    if (motes > 0.01f) for (m in sky.motes) {
        val y = (((m.y - t * m.speed) % 1f) + 1f) % 1f
        val x = m.x + 0.02f * sin(t * 0.8f + m.sway)
        val fade = sin(y * PI).toFloat()
        drawCircle(
            p.accent,
            radius = m.size * density,
            center = Offset(x * w, y * h) + near,
            alpha = 0.32f * fade * motes,
        )
    }

    // Keep the dock legible over bright themes.
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)), startY = h * 0.68f, endY = h),
    )
}

/** A two-armed spiral galaxy turning slowly behind the icons. */
private fun DrawScope.drawGalaxy(stars: List<Star>, t: Float, p: Palette, shift: Offset) {
    val c = Offset(size.width * 0.5f, size.height * 0.36f) + shift * 1.5f
    val r = size.width * 0.7f
    val a = p.galaxy
    drawCircle(radialBrush(listOf(Color(0xFFFFE6F7).copy(alpha = 0.55f * a), p.glow1.copy(alpha = 0.25f * a), Color.Transparent), center = c, radius = r * 0.55f), radius = r * 0.55f, center = c)
    val spin = t * 0.04f
    for ((i, s) in stars.withIndex()) {
        val arm = i % 2
        val k = s.y
        val angle = spin + arm * PI.toFloat() + k * 5.2f + (s.x - 0.5f) * 0.6f
        val dist = r * (0.06f + 0.9f * k)
        val pos = c + Offset(cos(angle) * dist, sin(angle) * dist * 0.42f)
        val col = if (i % 3 == 0) p.glow2 else if (i % 3 == 1) p.glow3 else Color.White
        val twinkle = 0.6f + 0.4f * sin(t * s.speed + s.phase)
        drawCircle(col, radius = s.radius * density * (1.2f - k * 0.5f), center = pos, alpha = (a * twinkle * (1f - k * 0.6f)).coerceIn(0f, 1f))
    }
    drawCircle(Color.White, radius = 3f * density, center = c, alpha = 0.9f * a)
}

/** Stars streak outward from the middle as if flying through them. */
private fun DrawScope.drawWarp(stars: List<Star>, t: Float, p: Palette) {
    val c = Offset(size.width / 2f, size.height * 0.42f)
    val maxR = size.height * 0.8f
    for (s in stars) {
        val k = ((t * 0.18f * s.speed + s.phase) % 1f)
        val depth = k * k
        val dir = Offset(cos(s.x * 6.283f), sin(s.x * 6.283f))
        val head = c + dir * (maxR * depth)
        val tail = c + dir * (maxR * depth * 0.82f)
        drawLine(
            Brush.linearGradient(listOf(Color.Transparent, if (s.bright > 0.8f) p.glow2 else Color.White), start = tail, end = head),
            tail, head, strokeWidth = (0.5f + 2.2f * depth) * density, cap = StrokeCap.Round, alpha = (p.warp * (0.2f + depth)).coerceIn(0f, 1f),
        )
    }
}

/** Columns of glyphs falling, each with a bright head. */
private fun DrawScope.drawCodeRain(t: Float, p: Palette) {
    val cell = 14f * density
    val cols = (size.width / cell).toInt() + 1
    for (col in 0 until cols) {
        val speed = 0.4f + ((col * 7919) % 13) / 13f * 0.8f
        val len = 8 + (col * 31) % 10
        val head = ((t * speed + (col * 0.37f)) % 1.4f) * size.height
        for (i in 0 until len) {
            val y = head - i * cell
            if (y < 0f || y > size.height) continue
            val k = 1f - i / len.toFloat()
            val bits = ((col * 131 + i * 17 + (t * 6f).toInt() * (if (i == 0) 1 else 0)) % 7)
            val c = if (i == 0) Color.White else p.glow1
            // Glyph: a little block pattern instead of real characters, so no font is needed.
            for (b in 0 until 3) {
                if ((bits shr b) and 1 == 1) drawRect(c, topLeft = Offset(col * cell + 2f * density, y + b * cell * 0.28f), size = androidx.compose.ui.geometry.Size(cell * 0.55f, cell * 0.18f), alpha = (p.matrix * k * 0.85f).coerceIn(0f, 1f))
            }
        }
    }
}

/** Soft lava blobs rising, merging and sinking. */
private fun DrawScope.drawLavaLamp(t: Float, p: Palette, shift: Offset) {
    val glows = arrayOf(p.glow1, p.glow2, p.glow3)
    for (i in 0 until 7) {
        val period = 14f + i * 3f
        val k = ((t / period + i * 0.17f) % 1f)
        val y = size.height * (1.1f - 1.2f * (0.5f - 0.5f * cos(k * 6.283f)))
        val x = size.width * (0.15f + 0.7f * ((i * 0.37f) % 1f)) + sin(t * 0.3f + i) * size.width * 0.06f
        val r = size.width * (0.16f + 0.07f * sin(t * 0.2f + i * 1.3f))
        val col = glows[i % 3]
        val c = Offset(x, y) + shift
        drawCircle(radialBrush(listOf(col.copy(alpha = 0.85f * p.lava), col.copy(alpha = 0.35f * p.lava), Color.Transparent), center = c, radius = r * 1.3f), radius = r * 1.3f, center = c)
    }
}

/** A pool of liquid chrome: bright bands that ripple and roll with the tilt. */
private fun DrawScope.drawLiquidChrome(t: Float, p: Palette, tilt: Offset) {
    val h = size.height
    val w = size.width
    if (w < 1f || h < 1f) return
    val bands = 9
    for (i in 0 until bands) {
        val y0 = h * (i / bands.toFloat()) + sin(t * 0.5f + i) * h * 0.02f + tilt.y * 20f * density
        val path = Path()
        path.moveTo(0f, y0)
        var x = 0f
        while (x <= w) {
            path.lineTo(x, y0 + sin(x / w * 7f + t * 0.8f + i * 0.9f) * h * 0.018f + sin(x / w * 3f - t * 0.4f) * h * 0.012f)
            x += w / 30f
        }
        path.lineTo(w, y0 + h / bands + h * 0.04f)
        path.lineTo(0f, y0 + h / bands + h * 0.04f)
        path.close()
        val light = i % 3 == 1
        drawPath(
            path,
            Brush.verticalGradient(
                listOf(if (light) Color(0xFFE9EDF2) else Color(0xFF2A2F37), if (light) Color(0xFF6B737D) else Color(0xFF0E1014)),
                startY = y0, endY = y0 + h / bands,
            ),
            alpha = 0.55f * p.liquid,
        )
    }
    // Ripples spreading out from a few points.
    for (i in 0 until 3) {
        val k = ((t * 0.25f + i / 3f) % 1f)
        val c = Offset(w * (0.25f + 0.25f * i), h * (0.3f + 0.2f * ((i * 7) % 3)))
        drawCircle(Color.White, radius = w * 0.45f * k, center = c, alpha = 0.25f * (1f - k) * p.liquid, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * density))
    }
}

/** A rainbow wave sweeping across, like a gaming keyboard. */
private fun DrawScope.drawRgbWave(t: Float, p: Palette) {
    val w = size.width
    val shift = (t * 0.15f % 1f) * w
    val hues = List(7) { hsv((it * 60f) % 360f, 0.9f, 1f) }
    drawRect(
        Brush.linearGradient(hues.map { it.copy(alpha = 0.16f * p.rgb) }, start = Offset(-shift, 0f), end = Offset(w - shift, size.height * 0.3f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated),
    )
    // A glowing underline across the bottom.
    drawRect(
        Brush.horizontalGradient(hues.map { it.copy(alpha = 0.7f * p.rgb) }, startX = -shift, endX = w - shift, tileMode = androidx.compose.ui.graphics.TileMode.Repeated),
        topLeft = Offset(0f, size.height - 4f * density), size = androidx.compose.ui.geometry.Size(w, 4f * density),
    )
}

private fun DrawScope.drawAurora(path: Path, t: Float, p: Palette, shift: Offset) {
    val w = size.width
    val h = size.height
    val colors = arrayOf(p.glow1, p.glow2, p.glow3)
    if (w < 1f || h < 1f) return
    val step = w / 36f
    for (k in 0 until 3) {
        val color = colors[k]
        val baseY = h * (0.14f + 0.08f * k) + shift.y * 1.5f
        val amp = h * 0.045f
        val band = h * (0.07f + 0.025f * k)

        path.reset()
        var x = -step
        path.moveTo(x, baseY)
        while (x <= w + step) {
            val y = baseY +
                amp * sin(x / w * 6.28f * (0.8f + 0.25f * k) + t * (0.25f + 0.07f * k) + k * 1.7f) +
                amp * 0.5f * sin(x / w * 13f - t * 0.4f + k)
            path.lineTo(x + shift.x * 2f, y)
            x += step
        }
        x = w + step
        while (x >= -step) {
            val y = baseY + band + amp * 0.6f * sin(x / w * 5f + t * 0.3f + k * 2.3f)
            path.lineTo(x + shift.x * 2f, y)
            x -= step
        }
        path.close()

        drawPath(
            path,
            Brush.verticalGradient(
                0f to color.copy(alpha = 0f),
                0.3f to color.copy(alpha = 0.3f * p.aurora),
                1f to color.copy(alpha = 0f),
                startY = baseY - amp,
                endY = baseY + band + amp,
            ),
            blendMode = BlendMode.Plus,
        )
    }
}

/** Every ~9 s a streak crosses the upper sky, from a position seeded by the cycle number. */
private fun DrawScope.drawShootingStar(t: Float, strength: Float, shift: Offset) {
    if (strength < 0.5f) return
    val cycle = 9f
    val phase = (t % cycle) / cycle
    if (phase > 0.1f) return
    val seed = floor(t / cycle).toInt()
    val r = Random(seed)
    val k = phase / 0.1f
    val start = Offset(size.width * (0.15f + r.nextFloat() * 0.6f), size.height * (0.05f + r.nextFloat() * 0.2f)) + shift
    val dir = Offset(0.82f, 0.42f)
    val travel = size.width * 0.45f
    val head = start + dir * (travel * k)
    val tail = head - dir * (90.dp.toPx() * (1f - k * 0.5f))
    val alpha = strength * sin(k * PI).toFloat()
    drawLine(
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = alpha)), start = tail, end = head),
        start = tail,
        end = head,
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(Color.White, radius = 2.2.dp.toPx(), center = head, alpha = alpha)
}

/** A Y2K perspective grid rolling toward you across the bottom of the screen. */
private fun DrawScope.drawGrid(t: Float, p: Palette, shift: Offset) {
    val w = size.width
    val h = size.height
    val horizon = h * 0.52f + shift.y
    val vanish = Offset(w / 2f + shift.x * 2f, horizon)
    val line = p.glow1
    val stroke = 1.2f * density
    // Glow along the horizon.
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, p.glow2.copy(alpha = 0.35f * p.grid), Color.Transparent),
            startY = horizon - 40f * density,
            endY = horizon + 40f * density,
        ),
        topLeft = Offset(0f, horizon - 40f * density),
        size = androidx.compose.ui.geometry.Size(w, 80f * density),
    )
    drawLine(line.copy(alpha = 0.8f * p.grid), Offset(0f, horizon), Offset(w, horizon), strokeWidth = stroke * 1.5f)
    // Rays from the vanishing point.
    val rays = 14
    for (i in -rays..rays) {
        val x = w / 2f + i * w * 0.16f
        drawLine(
            Brush.verticalGradient(
                listOf(line.copy(alpha = 0f), line.copy(alpha = 0.55f * p.grid)),
                startY = horizon,
                endY = h,
            ),
            start = vanish,
            end = Offset(vanish.x + (x - vanish.x) * 3f, h + (h - horizon) * 2f),
            strokeWidth = stroke,
        )
    }
    // Cross lines, spaced in perspective and scrolling toward the viewer.
    val scroll = (t * 0.35f) % 1f
    for (i in 0 until 12) {
        val k = (i + scroll) / 12f
        val depth = k * k
        val y = horizon + (h - horizon) * depth
        drawLine(
            line.copy(alpha = (0.15f + 0.6f * depth) * p.grid),
            Offset(0f, y),
            Offset(w, y),
            strokeWidth = stroke * (0.6f + depth),
        )
    }
}
