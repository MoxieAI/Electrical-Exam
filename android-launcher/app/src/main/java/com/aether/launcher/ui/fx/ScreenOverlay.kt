package com.aether.launcher.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.Palette
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import com.aether.launcher.ui.theme.hsv

private const val COUNT = 64

/**
 * A layer of weather over the home screen: glitter, chrome rain, snow, bubbles, embers,
 * stardust, fireflies, petals, lasers, lightning, code rain, hearts, aurora curtains,
 * meteors and confetti, drawn behind the icons. Scanlines, film grain and the RGB edge glow
 * sit in front ([front] = true).
 * Every particle's position is a pure function of time and its seed, so the layer keeps
 * no state and costs one small canvas pass per frame.
 */
@Composable
fun ScreenOverlay(
    fx: ScreenFx,
    palette: State<Palette>,
    material: ChromeMaterial,
    /** True for the layer over the icons, false for the one behind, null to draw it wherever it is placed. */
    front: Boolean?,
    modifier: Modifier = Modifier,
) {
    if (fx == ScreenFx.NONE || (front != null && front != fx.inFront)) return
    val time = LocalAnimTime.current
    val seeds = remember { overlaySeeds() }
    Canvas(modifier.fillMaxSize()) { drawScreenFx(fx, seeds, time.value, palette.value, material) }
}

/** The random seeds the overlays scatter their bits with. */
internal fun overlaySeeds(): List<FloatArray> = Random(23).let { r -> List(COUNT) { FloatArray(5) { r.nextFloat() } } }

/** Draws one screen overlay at time [t]. */
internal fun DrawScope.drawScreenFx(fx: ScreenFx, seeds: List<FloatArray>, t: Float, palette: Palette, material: ChromeMaterial) {
    when (fx) {
        ScreenFx.GLITTER -> glitter(seeds, t, material, palette.accent)
        ScreenFx.CHROME_RAIN -> chromeRain(seeds, t, material)
        ScreenFx.SNOW -> snow(seeds, t)
        ScreenFx.BUBBLES -> bubbles(seeds, t, palette.accent)
        ScreenFx.EMBERS -> embers(seeds, t)
        ScreenFx.SCANLINES -> scanlines(t, palette.accent)
        ScreenFx.STARDUST -> stardust(seeds, t, palette.accent)
        ScreenFx.FIREFLIES -> fireflies(seeds, t)
        ScreenFx.PETALS -> petals(seeds, t)
        ScreenFx.LASERS -> lasers(t, palette)
        ScreenFx.LIGHTNING -> lightning(t, palette.accent)
        ScreenFx.CODE_RAIN -> codeRain(t)
        ScreenFx.HEARTS -> hearts(seeds, t)
        ScreenFx.AURORA -> auroraCurtains(t, palette)
        ScreenFx.METEORS -> meteors(seeds, t)
        ScreenFx.FILM_GRAIN -> filmGrain(t)
        ScreenFx.CONFETTI -> confetti(seeds, t)
        ScreenFx.RGB_GLOW -> rgbGlow(t)
        ScreenFx.RUNES -> runes(seeds, t, palette)
        ScreenFx.HUD -> hud(t, palette)
        ScreenFx.FORMULAS -> formulas(seeds, t, palette)
        ScreenFx.SPARKLES -> sparkles(seeds, t)
        ScreenFx.BOWS -> bows(seeds, t)
        ScreenFx.CRACKED -> cracked(t)
        ScreenFx.ACTION_LINES -> actionLines(t)
        ScreenFx.SPRAY_PAINT -> sprayPaint(t, palette)
        ScreenFx.BATS -> batsAndFog(seeds, t, palette)
        ScreenFx.GHOSTS -> ghostsOverlay(seeds, t)
        ScreenFx.COLOR_POWDER -> colorPowder(seeds, t)
        ScreenFx.CANDY_HEARTS -> candyHearts(seeds, t)
        ScreenFx.STRING_LIGHTS -> stringLights(t)
        ScreenFx.FIREWORKS -> fireworksOverlay(seeds, t)
        ScreenFx.GELT -> geltRain(seeds, t)
        ScreenFx.KENTE -> kenteStreamers(seeds, t)
        ScreenFx.SKY_LANTERNS -> skyLanterns(seeds, t)
        ScreenFx.SPRINKLES, ScreenFx.CLOUDS, ScreenFx.LIGHT_TRAILS, ScreenFx.BUTTERFLIES, ScreenFx.ASTEROIDS,
        ScreenFx.CONSTELLATIONS, ScreenFx.SANDSTORM, ScreenFx.ROUTES, ScreenFx.DATA_PULSES, ScreenFx.FALLING_LEAVES,
        ScreenFx.FISH_SCHOOL, ScreenFx.PTEROS,
        -> drawTourOverlay(fx, seeds, t)
        ScreenFx.NONE -> Unit
    }
}

/** Effects that sit over the icons instead of behind them. */
val ScreenFx.inFront get() = this == ScreenFx.SCANLINES || this == ScreenFx.FILM_GRAIN || this == ScreenFx.RGB_GLOW ||
    this == ScreenFx.HUD || this == ScreenFx.CRACKED || this == ScreenFx.ACTION_LINES || this == ScreenFx.STRING_LIGHTS

private fun DrawScope.stardust(seeds: List<FloatArray>, t: Float, accent: Color) {
    val d = density
    for (s in seeds) {
        val x = wrap(s[0] + t * 0.008f * (0.5f + s[2])) * size.width
        val y = wrap(s[1] - t * 0.006f * (0.5f + s[3])) * size.height
        val tw = (0.5f + 0.5f * sin(t * (1f + s[4] * 3f) + s[3] * 9f)).let { it * it }
        val r = (0.8f + s[4] * 1.6f) * d
        drawCircle(if (s[2] < 0.3f) accent else Color.White, radius = r, center = Offset(x, y), alpha = 0.2f + 0.7f * tw)
        if (s[4] > 0.85f) drawCircle(Color.White, radius = r * 4f, center = Offset(x, y), alpha = 0.08f * tw)
    }
}

private fun DrawScope.fireflies(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds.take(26)) {
        val x = size.width * (s[0] + 0.06f * sin(t * (0.3f + s[2] * 0.4f) + s[3] * 6f))
        val y = size.height * (0.3f + 0.65f * s[1] + 0.04f * cos(t * (0.25f + s[4] * 0.4f) + s[2] * 6f))
        val blink = sin(t * (0.8f + s[4]) + s[3] * 10f).coerceAtLeast(0f).pow(3)
        val c = Color(0xFFD8FF6A)
        drawCircle(radialBrush(listOf(c.copy(alpha = 0.5f), Color.Transparent), center = Offset(x, y), radius = 14f * d), radius = 14f * d, center = Offset(x, y), alpha = blink)
        drawCircle(Color(0xFFFFFFE0), radius = 1.8f * d, center = Offset(x, y), alpha = 0.2f + 0.8f * blink)
    }
}

private fun DrawScope.petals(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds.take(30)) {
        val y = wrap(s[1] + t * (0.02f + s[2] * 0.025f)) * size.height
        val x = s[0] * size.width + sin(t * (0.6f + s[3]) + s[4] * 6f) * 30f * d
        val r = (4f + s[4] * 4f) * d
        rotate((t * (40f + s[2] * 80f) + s[3] * 360f) % 360f, pivot = Offset(x, y)) {
            val flip = abs(cos(t * (1f + s[2] * 2f) + s[3] * 6f)).coerceAtLeast(0.25f)
            val petal = Path().apply {
                moveTo(x, y - r)
                cubicTo(x + r * flip, y - r * 0.5f, x + r * 0.7f * flip, y + r * 0.7f, x, y + r)
                cubicTo(x - r * 0.7f * flip, y + r * 0.7f, x - r * flip, y - r * 0.5f, x, y - r)
                close()
            }
            drawPath(petal, if (s[2] < 0.5f) Color(0xFFFF5C8A) else Color(0xFFFFA8C5), alpha = 0.8f)
        }
    }
}

private fun DrawScope.lasers(t: Float, p: Palette) {
    val d = density
    val colors = listOf(p.glow1, p.glow2, p.glow3, p.accent)
    for (i in 0 until 6) {
        val fromLeft = i % 2 == 0
        val origin = Offset(if (fromLeft) 0f else size.width, size.height)
        val sweep = sin(t * (0.35f + i * 0.07f) + i * 1.3f)
        val angle = (if (fromLeft) -60f else -120f) + sweep * 28f
        val rad = angle * PI.toFloat() / 180f
        val end = origin + Offset(cos(rad), sin(rad)) * (size.height * 1.4f)
        val c = colors[i.mod(colors.size)]
        drawLine(c, origin, end, strokeWidth = 7f * d, alpha = 0.08f)
        drawLine(c, origin, end, strokeWidth = 2.5f * d, alpha = 0.3f)
        drawLine(Color.White, origin, end, strokeWidth = 0.8f * d, alpha = 0.5f)
    }
}

private fun DrawScope.lightning(t: Float, accent: Color) {
    val period = 5f
    val cycle = floor(t / period).toInt()
    val k = (t % period) / period * period
    if (k > 0.35f) return
    val r = Random(cycle * 31 + 7)
    // A flash and a jagged bolt.
    drawRect(Color.White, alpha = 0.12f * (1f - k / 0.35f))
    var p = Offset(size.width * (0.15f + r.nextFloat() * 0.7f), 0f)
    val bolt = Path().apply { moveTo(p.x, p.y) }
    val steps = 12
    for (i in 1..steps) {
        p = Offset(p.x + (r.nextFloat() - 0.5f) * size.width * 0.12f, size.height * 0.55f * i / steps)
        bolt.lineTo(p.x, p.y)
    }
    val flick = if ((k * 30f).toInt() % 3 == 0) 0.4f else 1f
    drawPath(bolt, accent, alpha = 0.35f * flick, style = Stroke(8f * density, cap = StrokeCap.Round))
    drawPath(bolt, Color.White, alpha = flick, style = Stroke(2f * density, cap = StrokeCap.Round))
}

private fun DrawScope.codeRain(t: Float) {
    val cell = 13f * density
    val cols = (size.width / cell).toInt() + 1
    for (col in 0 until cols) {
        if (col % 2 == 1) continue
        val speed = 0.25f + ((col * 7919) % 13) / 13f * 0.5f
        val len = 6 + (col * 31) % 8
        val head = ((t * speed + col * 0.37f) % 1.5f) * size.height
        for (i in 0 until len) {
            val y = head - i * cell
            if (y < 0f || y > size.height) continue
            val k = 1f - i / len.toFloat()
            val bits = (col * 131 + i * 17 + (t * 5f).toInt()) % 7
            for (b in 0 until 3) {
                if ((bits shr b) and 1 == 1) {
                    drawRect(if (i == 0) Color.White else Color(0xFF00FF66), topLeft = Offset(col * cell, y + b * cell * 0.28f), size = Size(cell * 0.5f, cell * 0.16f), alpha = 0.4f * k)
                }
            }
        }
    }
}

private fun DrawScope.hearts(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds.take(22)) {
        val k = wrap(s[1] + t * (0.02f + s[2] * 0.03f))
        val y = size.height * (1f - k)
        val x = s[0] * size.width + sin(t * (0.8f + s[3]) + s[4] * 6f) * 20f * d
        val r = (4f + s[4] * 6f) * d
        val c = Offset(x, y)
        val heart = Path().apply {
            moveTo(c.x, c.y + r * 0.9f)
            cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
            cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
            close()
        }
        drawPath(heart, if (s[2] < 0.5f) Color(0xFFFF6FAE) else Color(0xFFFFB3D6), alpha = 0.55f * sin(k * PI.toFloat()))
    }
}

private fun DrawScope.auroraCurtains(t: Float, p: Palette) {
    val cols = 26
    val w = size.width / cols
    val colors = listOf(p.glow1, p.glow2, p.glow3)
    for (i in 0 until cols) {
        val x = i * w + sin(t * 0.3f + i * 0.4f) * w * 0.6f
        val top = size.height * (0.04f + 0.06f * sin(t * 0.25f + i * 0.33f))
        val len = size.height * (0.28f + 0.12f * sin(t * 0.4f + i * 0.21f))
        val c = colors[(i / 4).mod(colors.size)]
        val a = 0.18f + 0.12f * sin(t * 0.7f + i)
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, c.copy(alpha = a), c.copy(alpha = a * 0.4f), Color.Transparent), startY = top, endY = top + len),
            topLeft = Offset(x, top), size = Size(w * 1.6f, len),
        )
    }
}

private fun DrawScope.meteors(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds.take(10)) {
        val period = 3f + s[2] * 4f
        val k = wrap(t / period + s[3])
        if (k > 0.25f) continue
        val q = k / 0.25f
        val start = Offset(size.width * (s[0] * 1.2f - 0.1f), size.height * s[1] * 0.4f)
        val dir = Offset(-0.7f, 0.7f)
        val head = start + dir * (size.width * 0.6f * q)
        val tail = head - dir * (70f * d)
        val a = sin(q * PI.toFloat())
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), start = tail, end = head), tail, head, strokeWidth = 2f * d, cap = StrokeCap.Round, alpha = a)
        drawCircle(Color(0xFFFFE9B0), radius = 2.4f * d, center = head, alpha = a)
    }
}

private fun DrawScope.filmGrain(t: Float) {
    val r = Random(floor(t * 24f).toInt())
    val d = density
    repeat(260) {
        val x = r.nextFloat() * size.width
        val y = r.nextFloat() * size.height
        drawRect(if (r.nextBoolean()) Color.White else Color.Black, topLeft = Offset(x, y), size = Size(1.2f * d, 1.2f * d), alpha = 0.12f)
    }
    // A soft vignette.
    drawRect(radialBrush(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), center = center, radius = size.maxDimension * 0.75f))
}

private fun DrawScope.confetti(seeds: List<FloatArray>, t: Float) {
    val d = density
    val cols = listOf(Color(0xFFFF5C8A), Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4CC9F0), Color(0xFFB388FF))
    for (s in seeds.take(44)) {
        val y = wrap(s[1] + t * (0.03f + s[2] * 0.05f)) * size.height
        val x = s[0] * size.width + sin(t * (1f + s[3]) + s[4] * 6f) * 18f * d
        val flip = abs(cos(t * (2f + s[2] * 4f) + s[3] * 6f)).coerceAtLeast(0.15f)
        val c = cols[(s[4] * cols.size).toInt().coerceAtMost(cols.size - 1)]
        rotate((s[3] * 360f + t * 90f) % 360f, pivot = Offset(x, y)) {
            drawRect(c, topLeft = Offset(x - 4f * d, y - 2f * d * flip), size = Size(8f * d, 4f * d * flip), alpha = 0.75f)
        }
    }
}

private fun DrawScope.rgbGlow(t: Float) {
    val hue = (t * 60f) % 360f
    val e = 14f * density
    val c1 = hsv(hue, 0.9f, 1f).copy(alpha = 0.45f)
    val c2 = hsv((hue + 120f) % 360f, 0.9f, 1f).copy(alpha = 0.45f)
    val c3 = hsv((hue + 240f) % 360f, 0.9f, 1f).copy(alpha = 0.45f)
    drawRect(Brush.verticalGradient(listOf(c1, Color.Transparent), endY = e))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, c2), startY = size.height - e))
    drawRect(Brush.horizontalGradient(listOf(c3, Color.Transparent), endX = e))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, c1), startX = size.width - e))
}

private fun wrap(x: Float) = ((x % 1f) + 1f) % 1f

private fun DrawScope.glitter(seeds: List<FloatArray>, t: Float, m: ChromeMaterial, accent: Color) {
    val d = density
    for (s in seeds) {
        val y = wrap(s[1] + t * (0.025f + s[2] * 0.04f)) * size.height
        val x = s[0] * size.width + sin(t * 0.7f + s[3] * 6f) * 14f * d
        val twinkle = (0.5f + 0.5f * sin(t * (3f + s[4] * 5f) + s[3] * 9f)).let { it * it }
        val r = (1.2f + s[4] * 2.6f) * d * (0.4f + 0.6f * twinkle)
        val c = when ((s[2] * 3).toInt()) {
            0 -> Color.White
            1 -> m.light
            else -> m.rim ?: accent
        }
        val a = 0.15f + 0.75f * twinkle
        drawLine(c, Offset(x - r * 2f, y), Offset(x + r * 2f, y), strokeWidth = r * 0.45f, cap = StrokeCap.Round, alpha = a)
        drawLine(c, Offset(x, y - r * 2f), Offset(x, y + r * 2f), strokeWidth = r * 0.45f, cap = StrokeCap.Round, alpha = a)
        drawCircle(Color.White, radius = r * 0.5f, center = Offset(x, y), alpha = a)
    }
}

private fun DrawScope.chromeRain(seeds: List<FloatArray>, t: Float, m: ChromeMaterial) {
    val d = density
    for (s in seeds) {
        val len = (18f + s[4] * 34f) * d
        val y = wrap(s[1] + t * (0.35f + s[2] * 0.45f)) * (size.height + len) - len
        val x = s[0] * size.width
        drawLine(
            Brush.verticalGradient(listOf(Color.Transparent, m.mid.copy(alpha = 0.55f), m.light), startY = y, endY = y + len),
            Offset(x, y),
            Offset(x, y + len),
            strokeWidth = (1f + s[3] * 1.4f) * d,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.snow(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds) {
        val y = wrap(s[1] + t * (0.03f + s[2] * 0.045f)) * size.height
        val x = s[0] * size.width + sin(t * (0.6f + s[3]) + s[4] * 6f) * 22f * d
        val r = (1.2f + s[4] * 2.8f) * d
        drawCircle(Color.White, radius = r, center = Offset(x, y), alpha = 0.35f + 0.5f * s[2])
    }
}

private fun DrawScope.bubbles(seeds: List<FloatArray>, t: Float, accent: Color) {
    val d = density
    for (s in seeds.take(36)) {
        val y = (1f - wrap(s[1] + t * (0.03f + s[2] * 0.04f))) * size.height
        val x = s[0] * size.width + sin(t * (0.8f + s[3]) + s[4] * 6f) * 16f * d
        val r = (3f + s[4] * 9f) * d
        drawCircle(accent.copy(alpha = 0.06f), radius = r, center = Offset(x, y))
        drawCircle(Color.White, radius = r, center = Offset(x, y), alpha = 0.3f, style = Stroke(0.9f * d))
        drawCircle(Color.White, radius = r * 0.2f, center = Offset(x - r * 0.4f, y - r * 0.4f), alpha = 0.6f)
    }
}

private fun DrawScope.embers(seeds: List<FloatArray>, t: Float) {
    val d = density
    for (s in seeds.take(44)) {
        val k = wrap(s[1] + t * (0.04f + s[2] * 0.05f))
        val y = size.height * (1f - k * 0.85f)
        val x = s[0] * size.width + sin(t * (1.1f + s[3]) + s[4] * 6f) * 18f * d
        val fade = sin(k * PI.toFloat()).coerceIn(0f, 1f)
        val flicker = 0.6f + 0.4f * sin(t * (12f + s[4] * 10f) + s[3] * 20f)
        val r = (1f + s[4] * 2f) * d
        val c = if (s[2] < 0.5f) Color(0xFFFF8A2E) else Color(0xFFFFC266)
        drawCircle(
            radialBrush(listOf(c.copy(alpha = 0.5f), c.copy(alpha = 0f)), center = Offset(x, y), radius = r * 5f),
            radius = r * 5f,
            center = Offset(x, y),
            alpha = fade * flicker,
        )
        drawCircle(Color(0xFFFFF0C8), radius = r, center = Offset(x, y), alpha = fade * flicker)
    }
}

private fun DrawScope.scanlines(t: Float, accent: Color) {
    val d = density
    val gap = 3f * d
    var y = 0f
    while (y < size.height) {
        drawLine(Color.Black, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f * d, alpha = 0.16f)
        y += gap
    }
    // A slow bright band rolling down, like an old CRT.
    val band = wrap(t * 0.12f) * (size.height + 160f * d) - 80f * d
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.07f), Color.Transparent),
            startY = band - 80f * d,
            endY = band + 80f * d,
        ),
    )
}
