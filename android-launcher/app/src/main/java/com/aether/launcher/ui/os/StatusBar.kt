package com.aether.launcher.ui.os

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.system.BatteryState
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.system.Net
import com.aether.launcher.system.Ringer
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

/**
 * The height Aether keeps clear at the top of the screen. While Aether draws its own status
 * bar the system's is hidden, so the system's inset can't be trusted to stay put; screens
 * pad by this instead. Null means "use the system's status bar inset".
 */
val LocalStatusBarHeight = compositionLocalOf<Dp?> { null }

/** The system status bar's height, whether it's showing or not. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun systemStatusBarHeight(): Dp = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()

/** Pads the top by the status bar's height (Aether's or the system's), without jumping when it hides. */
@Composable
fun Modifier.osStatusBarPadding(): Modifier = padding(top = LocalStatusBarHeight.current ?: systemStatusBarHeight())

/** What the center pill of the status bar is showing, if anything. */
sealed interface Island {
    data class Song(val title: String, val color: Color?, val playing: Boolean) : Island
    data class Charging(val percent: Int) : Island
    data class Focus(val minutesLeft: Int) : Island
}

/** Hours and minutes in the phone's 12/24-hour choice, ticking on the minute. */
@Composable
fun rememberClockText(): String {
    val context = LocalContext.current
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    val text by produceState(LocalTime.now().format(DateTimeFormatter.ofPattern(pattern)), pattern) {
        while (true) {
            val now = LocalTime.now()
            value = now.format(DateTimeFormatter.ofPattern(pattern))
            delay((60 - now.second) * 1000L - now.nano / 1_000_000L + 50L)
        }
    }
    return text
}

/**
 * Aether's own status bar, drawn in the world's font and accent: the time and who's waiting
 * on the left, a pill in the middle for the song, charging or focus, and the phone's switches
 * and battery on the right. Tap the left half for notifications, the right for the control
 * center; long-press for the app switcher.
 */
@Composable
fun AetherStatusBar(
    status: DeviceStatus,
    battery: BatteryState,
    alertApps: List<AppInfo>,
    alertCount: Int,
    island: Island?,
    accent: Color,
    height: Dp,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    clock: String = rememberClockText(),
) {
    val ink = Color.White
    Box(
        modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(24.dp))
            .drawBehind {
                // A soft scrim so the bar reads over any sky, fading into the screen below.
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Black.copy(alpha = 0.12f), Color.Transparent)))
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { if (it.x < size.width / 2f) onLeft() else onRight() },
                    onLongPress = { onLongPress() },
                )
            }
            .semantics { contentDescription = "Status bar. Tap the left for notifications, the right for the control center, hold for recent apps" },
    ) {
        Row(
            Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: time, then the apps waiting on you.
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                BasicText(clock, style = TextStyle(color = ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1, softWrap = false)
                if (alertApps.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    alertApps.take(3).forEach { app ->
                        Image(app.icon, null, Modifier.padding(end = 3.dp).size(13.dp).clip(CircleShape))
                    }
                    if (alertCount > alertApps.take(3).size) {
                        Box(Modifier.size(4.dp).background(ink.copy(alpha = 0.8f), CircleShape))
                    }
                }
            }
            IslandPill(island, accent)
            // Right: switches, network and battery.
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                StatusIcons(status, ink, accent)
                Spacer(Modifier.width(6.dp))
                BatteryMeter(battery, ink)
            }
        }
    }
}

@Composable
private fun IslandPill(island: Island?, accent: Color) {
    val time = LocalAnimTime.current
    AnimatedVisibility(
        visible = island != null,
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f), initialScale = 0.4f),
        exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.4f),
    ) {
        val shown = island ?: return@AnimatedVisibility
        val tint = when (shown) {
            is Island.Song -> shown.color ?: accent
            is Island.Charging -> Color(0xFF6BFF8A)
            is Island.Focus -> accent
        }
        Row(
            Modifier
                .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 400f))
                .widthIn(max = 150.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.72f))
                .drawBehind {
                    // A thin halo in the pill's color, breathing.
                    val k = 0.35f + 0.25f * sin(time.value * 2.4f)
                    drawRoundRect(tint.copy(alpha = k), cornerRadius = CornerRadius(size.height / 2f), style = Stroke(1.dp.toPx()))
                }
                .padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(12.dp)) {
                when (shown) {
                    is Island.Song -> equalizer(time.value, tint, shown.playing)
                    is Island.Charging -> bolt(tint)
                    is Island.Focus -> focusRing(tint, time.value)
                }
            }
            Spacer(Modifier.width(5.dp))
            val text = when (shown) {
                is Island.Song -> shown.title
                is Island.Charging -> "${shown.percent}%"
                is Island.Focus -> "Focus ${shown.minutesLeft}m"
            }
            BasicText(
                text,
                style = TextStyle(color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium).themed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusIcons(status: DeviceStatus, ink: Color, accent: Color) {
    val icons = buildList {
        if (status.dnd) add(StatusIcon.DND)
        when (status.ringer) {
            Ringer.VIBRATE -> add(StatusIcon.VIBRATE)
            Ringer.SILENT -> add(StatusIcon.SILENT)
            Ringer.RING -> Unit
        }
        if (status.vpn) add(StatusIcon.VPN)
        if (status.bluetooth == true) add(StatusIcon.BLUETOOTH)
        if (status.airplane) add(StatusIcon.AIRPLANE)
        else when (status.net) {
            Net.WIFI -> add(StatusIcon.WIFI)
            Net.CELL, Net.NONE -> add(StatusIcon.SIGNAL)
            Net.ETHERNET -> add(StatusIcon.ETHERNET)
        }
    }
    Canvas(Modifier.height(12.dp).width((icons.size * 16).dp)) {
        val step = 16.dp.toPx()
        icons.forEachIndexed { i, icon ->
            val box = Size(12.dp.toPx(), 12.dp.toPx())
            val o = Offset(i * step + 2.dp.toPx(), 0f)
            when (icon) {
                StatusIcon.DND -> moonIcon(o, box, ink)
                StatusIcon.VIBRATE -> vibrateIcon(o, box, ink)
                StatusIcon.SILENT -> silentIcon(o, box, ink)
                StatusIcon.VPN -> keyIcon(o, box, ink)
                StatusIcon.BLUETOOTH -> bluetoothIcon(o, box, ink)
                StatusIcon.AIRPLANE -> planeIcon(o, box, accent)
                StatusIcon.WIFI -> wifiIcon(o, box, ink, status.bars)
                StatusIcon.SIGNAL -> signalIcon(o, box, ink, if (status.net == Net.NONE && status.bars < 0) 0 else status.bars, status.net == Net.CELL)
                StatusIcon.ETHERNET -> ethernetIcon(o, box, ink)
            }
        }
    }
}

private enum class StatusIcon { DND, VIBRATE, SILENT, VPN, BLUETOOTH, AIRPLANE, WIFI, SIGNAL, ETHERNET }

@Composable
private fun BatteryMeter(battery: BatteryState, ink: Color) {
    val time = LocalAnimTime.current
    val pct = battery.percent
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (pct >= 0) {
            BasicText("$pct", style = TextStyle(color = ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(3.dp))
        }
        Canvas(Modifier.size(24.dp, 12.dp)) {
            val d = density
            val body = Size(size.width - 3f * d, size.height)
            val fillColor = when {
                battery.charging -> Color(0xFF6BFF8A)
                pct in 0..15 -> Color(0xFFFF4D5E)
                pct in 16..30 -> Color(0xFFFFC23D)
                else -> ink
            }
            drawRoundRect(ink.copy(alpha = 0.55f), size = body, cornerRadius = CornerRadius(3.5f * d), style = Stroke(1.2f * d))
            drawRoundRect(ink.copy(alpha = 0.55f), topLeft = Offset(body.width + 0.8f * d, size.height * 0.32f), size = Size(1.8f * d, size.height * 0.36f), cornerRadius = CornerRadius(1f * d))
            val inset = 2.2f * d
            val frac = if (pct < 0) 0.6f else (pct / 100f).coerceIn(0.04f, 1f)
            val fillW = (body.width - inset * 2f) * frac
            drawRoundRect(fillColor, topLeft = Offset(inset, inset), size = Size(fillW, body.height - inset * 2f), cornerRadius = CornerRadius(1.8f * d))
            if (battery.charging) {
                // A glint sweeping through the charge, left to right.
                val k = (time.value * 0.7f) % 1f
                val x = inset + (body.width - inset * 2f) * k
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.8f), Color.Transparent), startX = x - 5f * d, endX = x + 5f * d),
                    topLeft = Offset(inset, inset),
                    size = Size(fillW, body.height - inset * 2f),
                )
            }
        }
    }
}

// ---- Tiny status icons, drawn in a box of [s] at [o]. ----

private fun DrawScope.wifiIcon(o: Offset, s: Size, c: Color, bars: Int) {
    val center = Offset(o.x + s.width / 2f, o.y + s.height * 0.92f)
    val lit = if (bars < 0) 3 else bars.coerceIn(0, 4)
    drawCircle(c, radius = s.width * 0.09f, center = center)
    for (i in 1..3) {
        val r = s.width * (0.2f + i * 0.17f)
        val on = lit >= i + 1 || (i == 3 && lit >= 4)
        drawArc(
            if (on) c else c.copy(alpha = 0.3f), startAngle = -135f, sweepAngle = 90f, useCenter = false,
            topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2f, r * 2f),
            style = Stroke(s.width * 0.12f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.signalIcon(o: Offset, s: Size, c: Color, bars: Int, connected: Boolean) {
    val w = s.width / 5.2f
    for (i in 0 until 4) {
        val h = s.height * (0.3f + i * 0.23f)
        val on = bars > i
        drawRoundRect(
            if (on) c else c.copy(alpha = 0.3f),
            topLeft = Offset(o.x + i * w * 1.35f, o.y + s.height - h), size = Size(w, h), cornerRadius = CornerRadius(w * 0.3f),
        )
    }
    if (!connected) {
        // No data: a small x.
        val x = o.x + s.width * 0.82f
        val y = o.y + s.height * 0.2f
        val r = s.width * 0.14f
        drawLine(c, Offset(x - r, y - r), Offset(x + r, y + r), strokeWidth = s.width * 0.1f)
        drawLine(c, Offset(x - r, y + r), Offset(x + r, y - r), strokeWidth = s.width * 0.1f)
    }
}

private fun DrawScope.ethernetIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    drawRect(c, topLeft = Offset(o.x + w * 0.38f, o.y), size = Size(w * 0.24f, s.height * 0.3f))
    drawLine(c, Offset(o.x + w * 0.5f, o.y + s.height * 0.3f), Offset(o.x + w * 0.5f, o.y + s.height * 0.6f), strokeWidth = w * 0.1f)
    drawLine(c, Offset(o.x + w * 0.15f, o.y + s.height * 0.6f), Offset(o.x + w * 0.85f, o.y + s.height * 0.6f), strokeWidth = w * 0.1f)
    for (x in listOf(0.15f, 0.85f)) drawRect(c, topLeft = Offset(o.x + w * (x - 0.1f), o.y + s.height * 0.72f), size = Size(w * 0.2f, s.height * 0.28f))
}

private fun DrawScope.moonIcon(o: Offset, s: Size, c: Color) {
    val r = s.width * 0.42f
    val center = Offset(o.x + s.width / 2f, o.y + s.height / 2f)
    val p = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center, r))
    }
    val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(center + Offset(r * 0.55f, -r * 0.35f), r * 0.85f)) }
    drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, p, cut), c)
}

private fun DrawScope.vibrateIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    drawRoundRect(c, topLeft = Offset(o.x + w * 0.32f, o.y + s.height * 0.08f), size = Size(w * 0.36f, s.height * 0.84f), cornerRadius = CornerRadius(w * 0.08f), style = Stroke(w * 0.1f))
    for (side in listOf(-1f, 1f)) {
        val x = o.x + w * 0.5f + side * w * 0.33f
        drawLine(c, Offset(x, o.y + s.height * 0.3f), Offset(x, o.y + s.height * 0.7f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        val x2 = o.x + w * 0.5f + side * w * 0.48f
        drawLine(c, Offset(x2, o.y + s.height * 0.38f), Offset(x2, o.y + s.height * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.silentIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    // A bell with a slash.
    val bell = Path().apply {
        moveTo(o.x + w * 0.2f, o.y + s.height * 0.75f)
        quadraticTo(o.x + w * 0.28f, o.y + s.height * 0.6f, o.x + w * 0.28f, o.y + s.height * 0.42f)
        quadraticTo(o.x + w * 0.3f, o.y + s.height * 0.12f, o.x + w * 0.5f, o.y + s.height * 0.12f)
        quadraticTo(o.x + w * 0.7f, o.y + s.height * 0.12f, o.x + w * 0.72f, o.y + s.height * 0.42f)
        quadraticTo(o.x + w * 0.72f, o.y + s.height * 0.6f, o.x + w * 0.8f, o.y + s.height * 0.75f)
        close()
    }
    drawPath(bell, c, style = Stroke(w * 0.1f))
    drawCircle(c, radius = w * 0.08f, center = Offset(o.x + w * 0.5f, o.y + s.height * 0.88f))
    drawLine(c, Offset(o.x + w * 0.1f, o.y + s.height * 0.05f), Offset(o.x + w * 0.9f, o.y + s.height * 0.95f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
}

private fun DrawScope.keyIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    drawCircle(c, radius = w * 0.22f, center = Offset(o.x + w * 0.3f, o.y + s.height * 0.5f), style = Stroke(w * 0.1f))
    drawLine(c, Offset(o.x + w * 0.5f, o.y + s.height * 0.5f), Offset(o.x + w * 0.95f, o.y + s.height * 0.5f), strokeWidth = w * 0.1f)
    drawLine(c, Offset(o.x + w * 0.82f, o.y + s.height * 0.5f), Offset(o.x + w * 0.82f, o.y + s.height * 0.72f), strokeWidth = w * 0.1f)
}

private fun DrawScope.bluetoothIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    val h = s.height
    val p = Path().apply {
        moveTo(o.x + w * 0.25f, o.y + h * 0.28f)
        lineTo(o.x + w * 0.72f, o.y + h * 0.7f)
        lineTo(o.x + w * 0.5f, o.y + h * 0.92f)
        lineTo(o.x + w * 0.5f, o.y + h * 0.08f)
        lineTo(o.x + w * 0.72f, o.y + h * 0.3f)
        lineTo(o.x + w * 0.25f, o.y + h * 0.72f)
    }
    drawPath(p, c, style = Stroke(w * 0.1f, cap = StrokeCap.Round))
}

private fun DrawScope.planeIcon(o: Offset, s: Size, c: Color) {
    val w = s.width
    val h = s.height
    val p = Path().apply {
        moveTo(o.x + w * 0.5f, o.y)
        lineTo(o.x + w * 0.58f, o.y + h * 0.38f)
        lineTo(o.x + w, o.y + h * 0.6f)
        lineTo(o.x + w * 0.58f, o.y + h * 0.58f)
        lineTo(o.x + w * 0.56f, o.y + h * 0.82f)
        lineTo(o.x + w * 0.7f, o.y + h)
        lineTo(o.x + w * 0.3f, o.y + h)
        lineTo(o.x + w * 0.44f, o.y + h * 0.82f)
        lineTo(o.x + w * 0.42f, o.y + h * 0.58f)
        lineTo(o.x, o.y + h * 0.6f)
        lineTo(o.x + w * 0.42f, o.y + h * 0.38f)
        close()
    }
    drawPath(p, c)
}

private fun DrawScope.bolt(c: Color) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(w * 0.6f, 0f)
        lineTo(w * 0.15f, h * 0.58f)
        lineTo(w * 0.48f, h * 0.58f)
        lineTo(w * 0.38f, h)
        lineTo(w * 0.85f, h * 0.4f)
        lineTo(w * 0.52f, h * 0.4f)
        close()
    }
    drawPath(p, c)
}

private fun DrawScope.equalizer(t: Float, c: Color, playing: Boolean) {
    val w = size.width / 4f
    for (i in 0 until 4) {
        val k = if (playing) 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (6f + i * 1.7f) + i * 1.3f)) else 0.3f
        val h = size.height * k
        drawRoundRect(c, topLeft = Offset(i * w + w * 0.15f, size.height - h), size = Size(w * 0.7f, h), cornerRadius = CornerRadius(w * 0.3f))
    }
}

private fun DrawScope.focusRing(c: Color, t: Float) {
    val r = size.minDimension * 0.4f
    drawCircle(c.copy(alpha = 0.35f), radius = r, style = Stroke(size.minDimension * 0.14f))
    drawArc(c, -90f, ((t * 40f) % 360f), false, topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(size.minDimension * 0.14f, cap = StrokeCap.Round))
    drawCircle(c, radius = r * 0.25f + r * 0.1f * sin(t * PI.toFloat()))
}

