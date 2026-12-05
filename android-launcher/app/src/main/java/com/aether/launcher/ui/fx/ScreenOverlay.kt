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
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val COUNT = 64

/**
 * A layer of falling or rising particles: glitter, chrome rain, snow, bubbles or embers,
 * drawn behind the icons. Scanlines are the exception and sit in front ([front] = true).
 * Every particle's position is a pure function of time and its seed, so the layer keeps
 * no state and costs one small canvas pass per frame.
 */
@Composable
fun ScreenOverlay(
    fx: ScreenFx,
    palette: State<Palette>,
    material: ChromeMaterial,
    front: Boolean,
    modifier: Modifier = Modifier,
) {
    if (fx == ScreenFx.NONE || front != (fx == ScreenFx.SCANLINES)) return
    val time = LocalAnimTime.current
    val seeds = remember { Random(23).let { r -> List(COUNT) { FloatArray(5) { r.nextFloat() } } } }
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        when (fx) {
            ScreenFx.GLITTER -> glitter(seeds, t, material, palette.value.accent)
            ScreenFx.CHROME_RAIN -> chromeRain(seeds, t, material)
            ScreenFx.SNOW -> snow(seeds, t)
            ScreenFx.BUBBLES -> bubbles(seeds, t, palette.value.accent)
            ScreenFx.EMBERS -> embers(seeds, t)
            ScreenFx.SCANLINES -> scanlines(t, palette.value.accent)
            ScreenFx.NONE -> Unit
        }
    }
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
            Brush.radialGradient(listOf(c.copy(alpha = 0.5f), c.copy(alpha = 0f)), center = Offset(x, y), radius = r * 5f),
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
