package com.aether.launcher.ui.nightstand

import android.app.AlarmManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.ui.buddy.drawMoonPhase
import com.aether.launcher.ui.buddy.drawZzz
import com.aether.launcher.ui.buddy.moonPhase
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.fx.DynamicBackground
import com.aether.launcher.ui.home.ClockWidget
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.radialBrush
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.sin

/**
 * The nightstand: a dim night sky, your clock in your font and style, tonight's moon, the
 * next alarm, a charge ring, and your buddy asleep on a little shelf. Everything drifts a
 * few pixels every minute so nothing burns into the screen. Needs [com.aether.launcher.ui.AetherLook].
 */
@Composable
fun NightstandScreen(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val time = LocalAnimTime.current
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val family = LocalTextFamily.current
    val battery = rememberBattery()
    val palette = remember { androidx.compose.runtime.mutableStateOf(paletteFor(ThemeMode.GALAXY, 23f)) }
    val noTilt = remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
    // Burn-in guard: a new small offset every minute.
    val shift by produceState(Offset.Zero) {
        var n = 0
        while (true) {
            delay(60_000)
            n++
            value = Offset(((n * 37) % 25 - 12).toFloat(), ((n * 53) % 21 - 10).toFloat())
        }
    }
    val alarm by produceState<String?>(null) {
        while (true) {
            value = runCatching {
                context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime?.let {
                    DateTimeFormatter.ofPattern("EEE h:mm a").format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
                }
            }.getOrNull()
            delay(60_000)
        }
    }
    val dim = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp, fontFamily = family)

    Box(modifier.fillMaxSize().background(Color.Black)) {
        DynamicBackground(palette, noTilt, Modifier.fillMaxSize().graphicsLayer { alpha = 0.45f })
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shift.x * density
                    translationY = shift.y * density
                }
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val phase = remember { moonPhase() }
                Canvas(Modifier.size(34.dp)) { drawMoonPhase(center, size.minDimension / 2f, phase) }
                Spacer(Modifier.width(10.dp))
                BasicText(moonName(phase), style = dim)
                Spacer(Modifier.weight(1f))
                if (alarm != null) {
                    Glyph(GlyphType.BELL, Color.White.copy(alpha = 0.6f), Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    BasicText(alarm!!, style = dim)
                }
            }
            Spacer(Modifier.weight(1f))
            ClockWidget(
                accent = { material.rim ?: material.light },
                font = settings.clockFont,
                face = settings.clockFace,
                style = settings.clockStyle,
                onTimeTap = {},
                onDateTap = {},
                drippingColon = settings.drippingColon,
                modifier = Modifier.graphicsLayer { alpha = 0.85f },
            )
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                // The charge ring.
                Box(contentAlignment = Alignment.Center) {
                    val b = battery.value
                    Canvas(Modifier.size(64.dp)) {
                        val stroke = 4.dp.toPx()
                        val inset = stroke / 2f
                        drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, topLeft = Offset(inset, inset), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                        val sweep = 360f * (b.percent.coerceIn(0, 100) / 100f)
                        val glow = if (b.charging) 0.75f + 0.25f * sin(time.value * 2f) else 0.8f
                        drawArc(
                            Brush.sweepGradient(listOf(material.light, material.mid, material.light)),
                            -90f, sweep, false,
                            topLeft = Offset(inset, inset), size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round), alpha = glow,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (b.charging) Glyph(GlyphType.BOLT, material.light, Modifier.size(12.dp))
                        BasicText(if (b.percent >= 0) "${b.percent}%" else "", style = dim.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (settings.buddy) {
                    Canvas(Modifier.size(width = 120.dp, height = 90.dp)) { drawSleepingBuddy(time.value, material) }
                }
            }
        }
    }
}

/** A chrome blob asleep on a little shelf, breathing slowly, with Zs floating up. */
private fun DrawScope.drawSleepingBuddy(t: Float, m: com.aether.launcher.ui.theme.ChromeMaterial) {
    val d = density
    val shelfY = size.height - 10f * d
    drawRoundRect(
        Brush.verticalGradient(listOf(m.light.copy(alpha = 0.5f), m.dark.copy(alpha = 0.5f))),
        topLeft = Offset(4f * d, shelfY),
        size = Size(size.width - 8f * d, 6f * d),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * d),
    )
    val breath = sin(t * 1.1f)
    val rx = 30f * d * (1f + 0.03f * breath)
    val ry = 22f * d * (1f - 0.03f * breath)
    val c = Offset(size.width * 0.42f, shelfY - ry)
    drawOval(
        radialBrush(listOf(m.light, m.mid, m.dark), center = Offset(c.x - rx * 0.35f, c.y - ry * 0.5f), radius = rx * 1.6f),
        topLeft = Offset(c.x - rx, c.y - ry),
        size = Size(rx * 2f, ry * 2f),
    )
    drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(c.x - rx * 0.6f, c.y - ry * 0.75f), size = Size(rx * 0.5f, ry * 0.3f))
    val ink = Color(0xFF1B1D24)
    for (side in listOf(-1f, 1f)) {
        drawArc(
            ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(c.x + side * rx * 0.38f - rx * 0.13f, c.y - ry * 0.12f),
            size = Size(rx * 0.26f, ry * 0.24f),
            style = Stroke(1.6f * d, cap = StrokeCap.Round),
        )
    }
    drawZzz(t, Offset(c.x + rx * 0.7f, c.y - ry * 0.6f), d)
}

private fun moonName(phase: Float): String = when {
    phase < 0.03f || phase > 0.97f -> "New moon"
    phase < 0.22f -> "Waxing crescent"
    phase < 0.28f -> "First quarter"
    phase < 0.47f -> "Waxing gibbous"
    phase < 0.53f -> "Full moon"
    phase < 0.72f -> "Waning gibbous"
    phase < 0.78f -> "Last quarter"
    else -> "Waning crescent"
}
