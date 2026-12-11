package com.aether.launcher.ui.fx

import com.aether.launcher.ui.theme.themed
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.Palette
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Waiting notifications per package, for drip badges. Empty when notification effects are off. */
val LocalBadges = compositionLocalOf<Map<String, Int>> { emptyMap() }

/** 0 clear, 1 cloudy, 2 rain, 3 storm. */
fun weatherLevel(total: Int): Float = when {
    total <= 0 -> 0f
    total < 5 -> 1f
    total < 20 -> 2f
    else -> 3f
}

/**
 * With [sky], the sky reflects your notifications: clear when you're caught up, clouds rolling
 * in with a few, rain with more, a thunderstorm past twenty, and a rainbow when you clear them
 * all. With [pool], a pool of liquid metal at the bottom rises with the count.
 */
@Composable
fun NotificationWeather(
    total: Int,
    palette: State<Palette>,
    material: ChromeMaterial,
    modifier: Modifier = Modifier,
    sky: Boolean = true,
    pool: Boolean = true,
) {
    val time = LocalAnimTime.current
    val level by animateFloatAsState(if (sky) weatherLevel(total) else 0f, tween(2500, easing = LinearEasing), label = "weather")
    val poolLevel by animateFloatAsState(if (pool) total.coerceAtMost(30) / 30f else 0f, tween(1800), label = "pool")
    val rainbow = remember { Animatable(0f) }
    val last = remember { IntArray(1) { -1 } }
    LaunchedEffect(total) {
        val before = last[0]
        last[0] = total
        if (sky && before > 0 && total == 0) {
            rainbow.snapTo(1f)
            rainbow.animateTo(0f, tween(7000, delayMillis = 1500))
        }
    }
    val drops = remember { Random(7).let { r -> List(80) { FloatArray(3) { r.nextFloat() } } } }

    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        val clouds = level.coerceIn(0f, 1f)
        val rain = (level - 1f).coerceIn(0f, 1f)
        val storm = (level - 2f).coerceIn(0f, 1f)
        if (rainbow.value > 0f) drawRainbow(rainbow.value)
        if (clouds > 0f) {
            if (rain > 0f) drawRain(drops, t, rain, material)
            if (storm > 0f) drawLightning(t, storm, palette.value.accent)
            drawClouds(t, clouds, storm, material)
        }
        if (poolLevel > 0.005f) drawPool(t, poolLevel, material, palette.value.accent)
    }
}

private fun DrawScope.drawClouds(t: Float, amount: Float, storm: Float, m: ChromeMaterial) {
    val w = size.width
    val d = density
    val tint = lerp(lerp(Color.White, m.light, 0.4f), Color(0xFF2A2E38), storm * 0.8f)
    for (i in 0 until 5) {
        val speed = 6f + i * 2.2f
        val span = w + 260f * d
        val x = ((i * 0.27f * span + t * speed * d) % span) - 130f * d
        val y = (40f + (i % 3) * 46f + sin(t * 0.3f + i) * 6f) * d
        val s = (0.8f + (i % 2) * 0.35f) * d
        val a = amount * (0.28f + 0.22f * storm)
        for ((dx, dy, r) in listOf(Triple(-38f, 8f, 30f), Triple(0f, -6f, 40f), Triple(40f, 6f, 32f), Triple(10f, 16f, 34f))) {
            drawCircle(tint, r * s, Offset(x + dx * s, y + dy * s), alpha = a)
        }
    }
}

private fun DrawScope.drawRain(drops: List<FloatArray>, t: Float, amount: Float, m: ChromeMaterial) {
    val h = size.height
    val d = density
    val n = (drops.size * amount).toInt()
    for (i in 0 until n) {
        val s = drops[i]
        val len = (14f + s[2] * 16f) * d
        val y = ((s[1] + t * (0.55f + s[2] * 0.35f)) % 1f) * (h + len) - len + 60f * d
        val x = s[0] * size.width - (y / h) * 30f * d
        drawLine(m.light, Offset(x, y), Offset(x - 4f * d, y + len), strokeWidth = 1.2f * d, cap = StrokeCap.Round, alpha = 0.45f * amount)
    }
}

private fun DrawScope.drawLightning(t: Float, amount: Float, accent: Color) {
    val period = 5.3f
    val u = t % period
    if (u > 0.35f) return
    val strike = (t / period).toInt()
    val flash = (1f - u / 0.35f) * amount
    drawRect(Color.White, alpha = 0.22f * flash)
    val r = Random(strike)
    val d = density
    var p = Offset(size.width * (0.2f + 0.6f * r.nextFloat()), 70f * d)
    val bolt = Path().apply { moveTo(p.x, p.y) }
    repeat(7) {
        p += Offset((r.nextFloat() - 0.5f) * 60f * d, (40f + r.nextFloat() * 40f) * d)
        bolt.lineTo(p.x, p.y)
    }
    drawPath(bolt, accent, alpha = flash * 0.6f, style = Stroke(9f * d, cap = StrokeCap.Round))
    drawPath(bolt, Color.White, alpha = flash, style = Stroke(2.5f * d, cap = StrokeCap.Round))
}

private fun DrawScope.drawRainbow(amount: Float) {
    val colors = listOf(0xFFFF5A5A, 0xFFFFA24D, 0xFFFFE45C, 0xFF5CFF8A, 0xFF4DB8FF, 0xFFA77BFF)
    val c = Offset(size.width / 2f, size.height * 0.62f)
    val band = 9f * density
    val base = size.width * 0.62f
    colors.forEachIndexed { i, argb ->
        val r = base - i * band
        drawArc(
            Color(argb), 180f, 180f, false,
            topLeft = c - Offset(r, r), size = Size(r * 2f, r * 2f),
            style = Stroke(band), alpha = 0.32f * amount,
        )
    }
}

private fun DrawScope.drawPool(t: Float, level: Float, m: ChromeMaterial, accent: Color) {
    val w = size.width
    val h = size.height
    val d = density
    val top = h - (8f + level * 44f) * d
    val surface = Path().apply {
        moveTo(0f, h)
        var x = 0f
        lineTo(0f, top)
        while (x <= w) {
            val y = top + sin(x / (38f * d) + t * 2f) * 3f * d + sin(x / (17f * d) - t * 3.1f) * 1.5f * d
            lineTo(x, y)
            x += 6f * d
        }
        lineTo(w, h)
        close()
    }
    drawPath(surface, Brush.verticalGradient(m.ramp.map { it.second }, startY = top - 6f * d, endY = h), alpha = 0.8f)
    drawPath(surface, accent, alpha = 0.18f)
    // A highlight skating along the surface.
    val hx = ((t * 0.12f) % 1f) * w
    drawLine(Color.White, Offset(hx - 30f * d, top + 2f * d), Offset(hx + 30f * d, top + 2f * d), strokeWidth = 2f * d, cap = StrokeCap.Round, alpha = 0.6f)
}

/** A liquid-metal drop hanging off an icon's corner, with the count inside. It wobbles as it hangs. */
@Composable
fun DripBadge(count: Int, material: ChromeMaterial, rim: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    val time = LocalAnimTime.current
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = time.value
            val r = this.size.minDimension / 2f
            val sag = 1f + 0.08f * sin(t * 3.2f) + 0.05f * abs(sin(t * 1.1f))
            val c = Offset(r, r)
            val drop = Path().apply {
                moveTo(c.x, c.y - r)
                cubicTo(c.x + r * 0.56f, c.y - r, c.x + r, c.y - r * 0.56f, c.x + r, c.y)
                cubicTo(c.x + r, c.y + r * 0.6f * sag, c.x + r * 0.3f, c.y + r * 0.9f * sag, c.x, c.y + r * 1.35f * sag)
                cubicTo(c.x - r * 0.3f, c.y + r * 0.9f * sag, c.x - r, c.y + r * 0.6f * sag, c.x - r, c.y)
                cubicTo(c.x - r, c.y - r * 0.56f, c.x - r * 0.56f, c.y - r, c.x, c.y - r)
                close()
            }
            drawPath(drop, rim, alpha = 0.35f, style = Stroke(3f * density))
            drawPath(drop, Brush.verticalGradient(material.ramp.map { it.second }, startY = 0f, endY = r * 2.3f))
            drawPath(drop, rim, style = Stroke(1.2f * density))
            drawCircle(Color.White, r * 0.18f, Offset(c.x - r * 0.4f, c.y - r * 0.4f), alpha = 0.8f)
        }
        BasicText(
            if (count > 99) "99+" else count.toString(),
            style = TextStyle(color = Color(0xFF111318), fontSize = if (count > 9) 8.sp else 10.sp, fontWeight = FontWeight.Black).themed,
        )
    }
}
