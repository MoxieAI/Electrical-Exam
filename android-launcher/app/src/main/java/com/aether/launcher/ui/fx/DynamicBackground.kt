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
import com.aether.launcher.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Float, val bright: Float)
private class Mote(val x: Float, val y: Float, val size: Float, val speed: Float, val sway: Float)

/**
 * The living home-screen sky, in three parallax depths:
 * far   - twinkling stars, aurora ribbons and the occasional shooting star
 * mid   - huge soft color glows drifting on slow Lissajous paths
 * near  - motes of light rising through the screen
 * Every value is read inside the draw block, so animating costs a redraw, not a recomposition.
 */
@Composable
fun DynamicBackground(palette: State<Palette>, tilt: State<Offset>, modifier: Modifier = Modifier) {
    val time = LocalAnimTime.current
    val stars = remember {
        val r = Random(7)
        List(120) {
            Star(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.3f, r.nextFloat() * 6.28f, 0.6f + r.nextFloat() * 2.2f, 0.4f + r.nextFloat() * 0.6f)
        }
    }
    val motes = remember {
        val r = Random(11)
        List(28) { Mote(r.nextFloat(), r.nextFloat(), 1.2f + r.nextFloat() * 2.4f, 0.012f + r.nextFloat() * 0.03f, r.nextFloat() * 6.28f) }
    }
    val path = remember { Path() }

    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        val p = palette.value
        val tl = tilt.value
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
            for (s in stars) {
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
        if (p.aurora > 0.01f) drawAurora(path, t, p, far)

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
                Brush.radialGradient(listOf(glows[i].copy(alpha = glowAlpha), glows[i].copy(alpha = 0f)), center = c, radius = r),
                radius = r,
                center = c,
            )
        }

        if (p.grid > 0.01f) drawGrid(t, p, mid)

        // Near layer
        val near = Offset(tl.x * 36.dp.toPx(), tl.y * 36.dp.toPx())
        for (m in motes) {
            val y = (((m.y - t * m.speed) % 1f) + 1f) % 1f
            val x = m.x + 0.02f * sin(t * 0.8f + m.sway)
            val fade = sin(y * PI).toFloat()
            drawCircle(
                p.accent,
                radius = m.size * density,
                center = Offset(x * w, y * h) + near,
                alpha = 0.32f * fade,
            )
        }

        // Keep the dock legible over bright themes.
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)), startY = h * 0.68f, endY = h),
        )
    }
}

private fun DrawScope.drawAurora(path: Path, t: Float, p: Palette, shift: Offset) {
    val w = size.width
    val h = size.height
    val colors = arrayOf(p.glow1, p.glow2, p.glow3)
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
