package com.aether.launcher.ui.fx

import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import com.aether.launcher.ui.theme.themed
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.Sky
import com.aether.launcher.data.WeatherNow
import com.aether.launcher.ui.motion.LocalAnimTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * The weather outside, on the glass: rain running down the screen, storm flashes, snow and
 * frost in the corners, drifting fog, a sun glow or stars, and heat shimmer on hot days.
 */
@Composable
fun WeatherSkin(weather: WeatherNow?, modifier: Modifier = Modifier) {
    if (weather == null) return
    val time = LocalAnimTime.current
    val seeds = remember { Random(23).let { r -> List(90) { FloatArray(4) { r.nextFloat() } } } }
    Canvas(modifier.fillMaxSize()) { drawWeather(weather, time.value, seeds) }
}

fun DrawScope.drawWeather(w: WeatherNow, t: Float, seeds: List<FloatArray>) {
    val d = density
    val width = size.width
    val height = size.height
    when (w.sky) {
        Sky.RAIN, Sky.DRIZZLE, Sky.STORM -> {
            val n = if (w.sky == Sky.DRIZZLE) 30 else 70
            // Streaks falling past...
            for (i in 0 until n) {
                val s = seeds[i]
                val speed = 0.55f + s[1] * 0.5f
                val y = ((s[0] + t * speed) % 1.2f) - 0.1f
                val x = s[2] * width + y * 30f * d
                val len = (14f + 18f * s[3]) * d
                drawLine(Color(0xFFBFE6FF).copy(alpha = 0.18f + 0.18f * s[3]), Offset(x, y * height), Offset(x - 4f * d, y * height - len), strokeWidth = 1.1f * d, cap = StrokeCap.Round)
            }
            // ...and drops on the glass that slide down in fits and starts, leaving a trail.
            for (i in 0 until 14) {
                val s = seeds[n + i]
                val cycle = 6f + s[1] * 6f
                val q = ((t + s[0] * cycle) % cycle) / cycle
                val slide = (q * q * 1.3f).coerceAtMost(1f)
                val x = s[2] * width
                val y = (s[3] * 0.5f + slide * 0.6f) * height
                val r = (2.5f + 3f * s[1]) * d
                drawLine(Color.White.copy(alpha = 0.07f), Offset(x, s[3] * 0.5f * height), Offset(x, y), strokeWidth = r * 0.7f)
                drawCircle(radialBrush(listOf(Color.White.copy(alpha = 0.55f), Color(0x3388CCFF)), center = Offset(x - r * 0.3f, y - r * 0.3f), radius = r * 1.3f), radius = r, center = Offset(x, y))
            }
            if (w.sky == Sky.STORM) {
                val flash = ((t % 7.3f) - 6.9f).let { if (it in 0f..0.4f) 1f - it / 0.4f else 0f } + ((t % 11.1f) - 10.8f).let { if (it in 0f..0.2f) 1f else 0f } * 0.6f
                if (flash > 0f) drawRect(Color(0xFFE6F0FF), alpha = 0.22f * flash.coerceAtMost(1f))
            }
            drawRect(Color(0xFF0A1830), alpha = 0.12f)
        }
        Sky.SNOW -> {
            for (i in 0 until 70) {
                val s = seeds[i]
                val y = ((s[0] + t * (0.05f + 0.06f * s[1])) % 1.1f) - 0.05f
                val x = (s[2] + 0.03f * sin(t * (0.6f + s[3]) + i)) * width
                drawCircle(Color.White, radius = (1.2f + 2.4f * s[3]) * d, center = Offset(x, y * height), alpha = 0.55f + 0.35f * s[1])
            }
            frost(0.9f)
        }
        Sky.FOG -> for (i in 0 until 4) {
            val y = height * (0.2f + i * 0.2f)
            val x = ((t * (8f + i * 3f) * d) % (width * 1.6f)) - width * 0.6f
            drawOval(radialBrush(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), center = Offset(x + width * 0.4f, y), radius = width * 0.6f), topLeft = Offset(x - width * 0.2f, y - height * 0.08f), size = Size(width * 1.2f, height * 0.16f))
        }
        Sky.CLOUDY -> for (i in 0 until 3) {
            val x = ((t * (5f + 2f * i) * d + i * width * 0.5f) % (width * 1.8f)) - width * 0.4f
            drawCircle(radialBrush(listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent), center = Offset(x, height * (0.15f + 0.25f * i)), radius = width * 0.5f), radius = width * 0.5f, center = Offset(x, height * (0.15f + 0.25f * i)))
        }
        Sky.CLEAR -> if (w.isDay) {
            val c = Offset(width * 0.86f, height * 0.06f)
            drawCircle(radialBrush(listOf(Color(0x55FFE9A8), Color.Transparent), center = c, radius = width * 0.55f), radius = width * 0.55f, center = c)
            for (i in 0 until 5) {
                // Soft rays fanning down and to the left.
                val a = 0.35f + i * 0.28f + 0.04f * sin(t * 0.3f + i)
                val end = Offset(c.x - kotlin.math.cos(a) * width * 1.1f, c.y + kotlin.math.sin(a) * width * 1.1f)
                drawLine(Color(0xFFFFF2C2).copy(alpha = 0.05f), c, end, strokeWidth = 26f * d)
            }
        } else {
            for (i in 0 until 26) {
                val s = seeds[i]
                val tw = 0.5f + 0.5f * sin(t * (1f + 2f * s[3]) + i)
                drawCircle(Color.White, radius = (0.8f + s[1]) * d, center = Offset(s[0] * width, s[2] * height * 0.45f), alpha = 0.25f + 0.6f * tw * s[3])
            }
        }
    }
    if (w.tempC <= 0f && w.sky != Sky.SNOW) frost(0.6f)
    if (w.tempC >= 30f) {
        // Heat shimmer: faint wavy bands rising off the bottom of the screen.
        val path = Path()
        for (b in 0 until 4) {
            path.reset()
            val y0 = height * (0.82f + b * 0.045f)
            path.moveTo(0f, y0)
            var x = 0f
            while (x <= width) {
                path.lineTo(x, y0 + sin(x / (24f * d) + t * 3f + b) * 3f * d)
                x += 8f * d
            }
            drawPath(path, Color(0xFFFFD9A0).copy(alpha = 0.08f), style = Stroke(6f * d))
        }
    }
}

/** Frost creeping in from the corners. */
private fun DrawScope.frost(strength: Float) {
    val r = size.minDimension * 0.55f
    for (c in listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))) {
        drawCircle(radialBrush(listOf(Color(0xFFDFF4FF).copy(alpha = 0.32f * strength), Color(0x10DFF4FF), Color.Transparent), center = c, radius = r), radius = r, center = c)
    }
    val rnd = Random(5)
    for (i in 0 until 22) {
        val corner = i % 4
        val cx = if (corner % 2 == 0) 0f else size.width
        val cy = if (corner < 2) 0f else size.height
        val ang = rnd.nextFloat() * PI.toFloat() / 2f
        val len = r * (0.25f + 0.35f * rnd.nextFloat())
        val dx = (if (corner % 2 == 0) 1f else -1f) * kotlin.math.cos(ang) * len
        val dy = (if (corner < 2) 1f else -1f) * kotlin.math.sin(ang) * len
        drawLine(Color.White.copy(alpha = 0.18f * strength), Offset(cx, cy), Offset(cx + dx, cy + dy), strokeWidth = 0.8f * density)
    }
}

/** "14° · Rain · Lisbon" under the clock, with a tiny animated icon. */
@Composable
fun WeatherChip(weather: WeatherNow?, accent: Color, modifier: Modifier = Modifier) {
    if (weather == null) return
    val time = LocalAnimTime.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape).background(Color.White.copy(alpha = 0.08f)).border(1.dp, Color.White.copy(alpha = 0.14f), shape).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(16.dp)) { drawSkyIcon(weather, time.value, accent) }
        Spacer(Modifier.width(6.dp))
        val place = weather.place.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
        BasicText(
            "${weather.tempC.roundSafe()}° · ${weather.sky.label}$place",
            style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Medium).themed,
            maxLines = 1,
        )
    }
}

private fun DrawScope.drawSkyIcon(w: WeatherNow, t: Float, accent: Color) {
    val c = center
    val r = size.minDimension / 2f
    when (w.sky) {
        Sky.CLEAR -> if (w.isDay) {
            drawCircle(Color(0xFFFFD23F), radius = r * 0.45f, center = c)
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4f + t * 0.5f
                drawLine(Color(0xFFFFD23F), c + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * r * 0.65f, c + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * r * 0.95f, strokeWidth = 1.4f * density, cap = StrokeCap.Round)
            }
        } else {
            drawCircle(Color(0xFFE8ECFF), radius = r * 0.7f, center = c)
            drawCircle(Color(0xFF1A1D2E), radius = r * 0.6f, center = c + Offset(r * 0.35f, -r * 0.2f))
        }
        else -> {
            val cloud = Color(0xFFE4E9F2)
            drawCircle(cloud, radius = r * 0.38f, center = c + Offset(-r * 0.3f, 0f))
            drawCircle(cloud, radius = r * 0.48f, center = c + Offset(r * 0.1f, -r * 0.15f))
            drawCircle(cloud, radius = r * 0.32f, center = c + Offset(r * 0.5f, r * 0.05f))
            when (w.sky) {
                Sky.RAIN, Sky.DRIZZLE, Sky.STORM -> for (i in 0 until 3) {
                    val q = ((t * 1.5f + i / 3f) % 1f)
                    drawLine(Color(0xFF7FD8FF), c + Offset(-r * 0.4f + i * r * 0.4f, r * (0.35f + q * 0.5f)), c + Offset(-r * 0.45f + i * r * 0.4f, r * (0.55f + q * 0.5f)), strokeWidth = 1.3f * density)
                }
                Sky.SNOW -> for (i in 0 until 3) drawCircle(Color.White, radius = 1.2f * density, center = c + Offset(-r * 0.4f + i * r * 0.4f, r * (0.5f + 0.3f * abs(sin(t * 2f + i)))))
                else -> Unit
            }
            if (w.sky == Sky.STORM && (t % 2f) < 0.15f) drawCircle(accent, radius = r, center = c, alpha = 0.3f)
        }
    }
}
