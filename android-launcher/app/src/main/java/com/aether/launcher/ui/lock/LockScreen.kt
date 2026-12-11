package com.aether.launcher.ui.lock

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.shownWeather
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.WeatherRepo
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.system.rememberNowPlaying
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.fx.DynamicBackground
import com.aether.launcher.ui.fx.ScreenOverlay
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.fx.WeatherSkin
import com.aether.launcher.ui.home.ClockWidget
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.rememberAnimatedPalette
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** How far up, as a share of the screen, a swipe has to go to unlock. */
private const val UNLOCK_AT = 0.2f

/**
 * Aether's lock screen: your world's sky, overlays and weather, the clock in your font, the
 * next alarm, the battery, which apps have something new (icons and counts only, never what
 * it says), the song playing, your buddy, and the torch and camera. It sits over the phone's
 * own lock, never instead of it: [onUnlock] asks the phone's lock (PIN, pattern, fingerprint)
 * to let you in, and passes the app whose bubble you tapped, to open once you're in.
 * Needs [com.aether.launcher.ui.AetherLook].
 */
@Composable
fun LockScreen(
    settings: LauncherSettings,
    onUnlock: (open: String?) -> Unit,
    onCamera: () -> Unit,
    modifier: Modifier = Modifier,
    /** Bumped when the phone's lock was backed out of, so the screen slides back down. */
    resets: Int = 0,
) {
    val context = LocalContext.current
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val look = LocalIconLook.current
    val material = look.material ?: Materials.LiquidChrome
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hour by produceState(currentHour()) {
        while (true) {
            delay(60_000)
            value = currentHour()
        }
    }
    val palette = rememberAnimatedPalette(paletteFor(settings.theme, hour))
    val battery by rememberBattery()
    val song by rememberNowPlaying(true)
    val counts by NotificationCounts.counts.collectAsState()
    val alarm by produceState(OsControls.nextAlarm(context)) {
        while (true) {
            delay(60_000)
            value = OsControls.nextAlarm(context)
        }
    }
    val weather = remember(settings, hour.toInt()) { shownWeather(settings, WeatherRepo(context).cached(), hour.toInt()) }
    val fx = remember { TouchFxState(density.density) }
    SideEffect {
        fx.style = if (settings.touchFx == TouchFx.NONE) TouchFx.RIPPLE else settings.touchFx
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = false
        fx.pack = settings.clickPack
        fx.trailFx = if (settings.trailFx == TrailFx.OFF) TrailFx.MATCH else settings.trailFx
        fx.energy = 0.55f + settings.mood * 0.5f
    }
    // How far the screen has slid up, in pixels.
    val lift = remember { Animatable(0f) }
    var heightPx by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(resets) {
        if (resets > 0) lift.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 320f))
    }
    var hint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(2_200)
            hint = null
        }
    }
    var torch by remember { mutableStateOf(OsControls.torchIsOn(context)) }
    // When the buddy was last tapped, on the animation clock.
    var poked by remember { mutableFloatStateOf(-100f) }

    fun accent() = palette.value.accent

    fun unlock(open: String?) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        scope.launch {
            lift.animateTo(heightPx * 0.45f, tween(180))
            onUnlock(open)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { p ->
                        tracker.resetTracking()
                        fx.trail(p, accent())
                    },
                    onDragEnd = {
                        fx.lift()
                        val v = tracker.calculateVelocity().y
                        if (lift.value > heightPx * UNLOCK_AT || v < -1_400f) {
                            unlock(null)
                        } else {
                            scope.launch { lift.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f)) }
                        }
                    },
                    onDragCancel = {
                        fx.lift()
                        scope.launch { lift.animateTo(0f) }
                    },
                ) { change, amount ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    scope.launch { lift.snapTo((lift.value - amount.y).coerceIn(0f, heightPx)) }
                    fx.trail(change.position, accent())
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    fx.burst(p, accent(), 0.8f)
                    hint = "Swipe up to unlock"
                }
            },
    ) {
        // The world, drawing back a little as the screen lifts, as if you were stepping into it.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val k = (lift.value / heightPx).coerceIn(0f, 1f)
                    scaleX = 1f + 0.08f * k
                    scaleY = 1f + 0.08f * k
                },
        ) {
            DynamicBackground(palette, tilt, motes = settings.motes)
            listOf(settings.screenFx, settings.screenFx2).filter { it != ScreenFx.NONE }.distinct().forEach {
                ScreenOverlay(it, palette, material, front = null)
            }
            WeatherSkin(weather)
            // Darker at the top and bottom, where the words are.
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.5f))))
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = -lift.value
                    alpha = 1f - (lift.value / (heightPx * 0.4f)).coerceIn(0f, 1f)
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(14.dp))
            // A padlock whose shackle lifts open as you swipe.
            Canvas(Modifier.size(26.dp).semantics { contentDescription = "Locked" }) {
                val open = (lift.value / (heightPx * UNLOCK_AT)).coerceIn(0f, 1f)
                val s = size.minDimension
                val w = 1.8.dp.toPx()
                // The shackle rises out of the body, then swings open on its left leg.
                val rise = s * 0.12f * open
                rotate(-30f * open, pivot = Offset(s * 0.3f, s * 0.46f - rise)) {
                    drawArc(
                        Color.White, 180f, 180f, false,
                        topLeft = Offset(s * 0.3f, s * 0.12f - rise), size = Size(s * 0.4f, s * 0.48f),
                        style = Stroke(w, cap = StrokeCap.Round),
                    )
                    drawLine(Color.White, Offset(s * 0.3f, s * 0.36f - rise), Offset(s * 0.3f, s * 0.5f - rise), strokeWidth = w)
                    drawLine(Color.White, Offset(s * 0.7f, s * 0.36f - rise), Offset(s * 0.7f, s * 0.5f - rise), strokeWidth = w)
                }
                drawRoundRect(Color.White, topLeft = Offset(s * 0.2f, s * 0.46f), size = Size(s * 0.6f, s * 0.46f), cornerRadius = CornerRadius(s * 0.08f))
                drawCircle(Color.Black.copy(alpha = 0.5f), radius = s * 0.06f, center = Offset(s * 0.5f, s * 0.66f))
            }
            Spacer(Modifier.height(18.dp))
            ClockWidget(
                accent = { palette.value.accent },
                font = settings.clockFont,
                face = settings.clockFace,
                style = settings.clockStyle,
                onTimeTap = {},
                onDateTap = {},
                drippingColon = settings.drippingColon,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                alarm?.let { Chip(GlyphType.ALARM, it) }
                if (battery.percent >= 0) {
                    Chip(if (battery.charging) GlyphType.BOLT else GlyphType.BATTERY, (if (battery.charging) "Charging · " else "") + "${battery.percent}%")
                }
                weather?.let { Chip(GlyphType.SUN, "${it.sky.label} · ${it.tempC.toInt()}°") }
            }
            Spacer(Modifier.weight(1f))
            val waiting = counts.filterValues { it > 0 }
            if (waiting.isNotEmpty()) {
                AppBubbles(waiting, palette.value.accent) { pkg -> unlock(pkg) }
                Spacer(Modifier.height(14.dp))
            }
            song?.let { now ->
                SongCard(now.title, now.artist, now.playing, now.color ?: palette.value.accent) { OsControls.media(context, it) }
                Spacer(Modifier.height(10.dp))
            }
            if (settings.buddy) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .semantics { contentDescription = "Your buddy" }
                        .pointerInput(Unit) {
                            detectTapGestures { p ->
                                poked = time.value
                                fx.burst(p, accent(), 1.1f)
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            }
                        },
                ) {
                    val t = time.value
                    val since = t - poked
                    val awake = since in 0f..8f
                    val night = hour >= 22f || hour < 6f
                    val hop = if (since in 0f..0.6f) sin(since / 0.6f * PI.toFloat()) * 28.dp.toPx() else 0f
                    val floor = size.height - 12.dp.toPx()
                    // A little ledge to stand on, in the world's accent.
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, palette.value.accent.copy(alpha = 0.55f), Color.Transparent)),
                        topLeft = Offset(size.width * 0.3f, floor),
                        size = Size(size.width * 0.4f, 3.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    drawBuddyAt(
                        settings.buddySpecies, settings.buddyArt, material, size.width / 2f, floor - hop, t, palette.value.accent,
                        scale = 0.9f, napping = night && !awake, charging = battery.charging,
                        battery = battery.percent.coerceIn(0, 100), happy = if (since in 0f..2.5f) 1f else 0f,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Shortcut(GlyphType.TORCH, "Torch", torch, palette.value.accent, onTap = { hint = "Hold the torch to switch it" }) {
                    if (OsControls.hasTorch(context) && OsControls.setTorch(context, !torch)) {
                        torch = !torch
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    } else {
                        hint = "This phone's torch can't be reached"
                    }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(22.dp, 14.dp)) {
                        val y = sin(time.value * 3f) * 3.dp.toPx()
                        val w = 2.2.dp.toPx()
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(size.width * 0.1f, size.height * 0.85f + y), Offset(size.width * 0.5f, size.height * 0.2f + y), w, StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(size.width * 0.9f, size.height * 0.85f + y), Offset(size.width * 0.5f, size.height * 0.2f + y), w, StrokeCap.Round)
                    }
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        hint ?: "Swipe up to unlock",
                        style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium).themed,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Shortcut(GlyphType.CAMERA, "Camera", false, palette.value.accent, onTap = { hint = "Hold the camera to open it" }) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onCamera()
                }
            }
        }
        TouchFxLayer(fx, Modifier.fillMaxSize())
    }
}

@Composable
private fun Chip(glyph: GlyphType, text: String) {
    Row(
        Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)).border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(glyph, Color.White, Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        BasicText(text, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1)
    }
}

/** The apps with something new, as icons with counts. What the notifications say stays hidden. */
@Composable
private fun AppBubbles(counts: Map<String, Int>, accent: Color, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val top = remember(counts) { counts.entries.sortedByDescending { it.value }.take(6) }
    val total = counts.values.sum()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(
            if (total == 1) "1 new" else "$total new",
            style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold).themed,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            top.forEach { (pkg, n) ->
                val icon = remember(pkg) { appIcon(context, pkg) }
                val name = remember(pkg) { appName(context, pkg) }
                Box(
                    Modifier.size(50.dp).clickable(onClickLabel = "Unlock and open") { onOpen(pkg) }
                        .semantics { contentDescription = "$name, $n new" },
                ) {
                    Box(
                        Modifier.size(44.dp).align(Alignment.Center).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)).border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (icon != null) {
                            Image(icon, null, Modifier.size(32.dp))
                        } else {
                            BasicText(name.take(1).uppercase(), style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold).themed)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = 2.dp).clip(CircleShape).background(accent).padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        BasicText(if (n > 99) "99+" else "$n", style = TextStyle(color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold).themed)
                    }
                }
            }
            if (counts.size > top.size) {
                BasicText("+${counts.size - top.size}", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed)
            }
        }
    }
}

private fun appIcon(context: Context, pkg: String): ImageBitmap? = runCatching {
    context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
}.getOrNull()

private fun appName(context: Context, pkg: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
}.getOrNull() ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }

@Composable
private fun SongCard(title: String, artist: String?, playing: Boolean, tint: Color, onMedia: (OsControls.MediaKey) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.4f), Color.Black.copy(alpha = 0.3f))))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!artist.isNullOrBlank()) {
                BasicText(artist, style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        SongButton(GlyphType.PREV, "Previous", 34) { onMedia(OsControls.MediaKey.PREVIOUS) }
        SongButton(if (playing) GlyphType.PAUSE else GlyphType.PLAY, if (playing) "Pause" else "Play", 40) { onMedia(OsControls.MediaKey.PLAY_PAUSE) }
        SongButton(GlyphType.NEXT, "Next", 34) { onMedia(OsControls.MediaKey.NEXT) }
    }
}

@Composable
private fun SongButton(glyph: GlyphType, label: String, size: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White, Modifier.size((size * 0.45f).dp)) }
}

/** The torch and camera in the bottom corners. They need a hold, so a pocket can't set them off. */
@Composable
private fun Shortcut(glyph: GlyphType, label: String, on: Boolean, accent: Color, onTap: () -> Unit, onHold: () -> Unit) {
    Box(
        Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (on) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.36f))
            .border(1.dp, accent.copy(alpha = 0.65f), CircleShape)
            .combinedClickable(onClickLabel = "Hold to use", onLongClickLabel = label, onLongClick = onHold, onClick = onTap)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, if (on) Color(0xFF141414) else Color.White, Modifier.size(24.dp)) }
}
