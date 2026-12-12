package com.aether.launcher.ui.os

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.themed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** The special access Android makes an app ask for, and what Aether does with each. */
enum class OsAccess(val title: String, val why: String) {
    HOME("Default home app", "So Aether opens when you press Home."),
    NOTIFICATIONS("Notification access", "The notification center, who's waiting in the status bar, the song in the control center, and the buddies' reactions. Read on the phone, never sent anywhere."),
    USAGE("Usage access", "Lets the app switcher show apps you opened from anywhere, not just from Aether."),
    DND("Do Not Disturb access", "The Do Not Disturb tile and silent mode in the control center."),
    WRITE_SETTINGS("Modify system settings", "The brightness slider and the auto-rotate tile."),
    SYSTEM_ACTIONS("System actions", "Lock, screenshot, the power menu and the system's recents, from Aether's buttons and double-tap to lock. An accessibility service that reads nothing on screen."),
}

/** Aether OS's own switches, all in [LauncherSettings]. */
private class OsToggle(val label: String, val description: String, val get: (LauncherSettings) -> Boolean, val set: (LauncherSettings, Boolean) -> LauncherSettings)

private val OsToggles = listOf(
    OsToggle("Aether status bar", "Time, alerts, network and battery in the world's font. Swipe down from the very top for Android's own.", { it.statusBar }, { s, v -> s.copy(statusBar = v) }),
    OsToggle("Control center", "Tap Controls in the notification center, pull down on it again, or tap the right of the status bar.", { it.controlCenter }, { s, v -> s.copy(controlCenter = v) }),
    OsToggle("Split the pull-down", "The right half of home pulls the control center and the left half notifications. Off, the whole width pulls notifications.", { it.splitPullDown }, { s, v -> s.copy(splitPullDown = v) }),
    OsToggle("App switcher", "Hold the status bar, or Recents in the control center.", { it.appSwitcher }, { s, v -> s.copy(appSwitcher = v) }),
    OsToggle("Boot animation", "Plays when Aether starts fresh.", { it.bootIntro }, { s, v -> s.copy(bootIntro = v) }),
    OsToggle("Double-tap to lock", "Two taps on empty space locks the phone. Needs system actions.", { it.doubleTapLock }, { s, v -> s.copy(doubleTapLock = v) }),
)

/**
 * The Aether OS hub: what Aether is, which special access it has (and why it wants each),
 * and the OS features' switches. Opens from the control center and from settings.
 */
@Composable
fun SystemHub(
    open: Boolean,
    settings: LauncherSettings,
    access: Map<OsAccess, Boolean>,
    appCount: Int,
    accent: Color,
    onChange: (LauncherSettings) -> Unit,
    onGrant: (OsAccess) -> Unit,
    onReplayBoot: () -> Unit,
    onAndroidSettings: () -> Unit,
    onClose: () -> Unit,
    onPower: () -> Unit = {},
) {
    BackHandler(enabled = open, onBack = onClose)
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) { it / 5 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 5 },
    ) {
        val context = LocalContext.current
        val version = remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "dev"
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xF20A0A12), Color(0xF2121220))))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Column(
                Modifier.fillMaxSize().osStatusBarPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    HubPill("Done", accent, onClose)
                }
                // Hero: the logo, the name, the build.
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val time = LocalAnimTime.current
                    Canvas(Modifier.size(120.dp)) { aetherLogo(accent, time.value, 1f) }
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        "Aether OS",
                        style = TextStyle(color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.02.em).themed,
                    )
                    BasicText(
                        "Version $version · Android ${Build.VERSION.RELEASE}",
                        style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp).themed,
                    )
                    BasicText(
                        "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} · $appCount apps",
                        style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp).themed,
                    )
                }
                PowerCard(accent, onPower)
                SectionTitle("System access")
                val granted = access.count { it.value }
                BasicText(
                    "$granted of ${OsAccess.entries.size} on. Each one is optional; Aether works without them and tells you what turns on with each.",
                    style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp).themed,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OsAccess.entries.forEach { a -> AccessRow(a, access[a] == true, accent) { onGrant(a) } }
                }
                SectionTitle("Features")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OsToggles.forEach { t ->
                        ToggleRow(t.label, t.description, t.get(settings), accent) { onChange(t.set(settings, it)) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubPill("Replay boot", accent, onReplayBoot)
                    HubPill("Android settings", accent, onAndroidSettings)
                }
                Spacer(Modifier.height(16.dp))
                BasicText(
                    "Aether is a home screen app. Android keeps the lock screen, calls and the real recents screen to itself, so those stay Android's, and Aether opens them for you.",
                    style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.5.sp).themed,
                )
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

/** The way into Power mode, at the top of the hub. */
@Composable
private fun PowerCard(accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.3f), Color.White.copy(alpha = 0.05f))))
            .border(1.dp, accent.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp)
            .semantics(mergeDescendants = true) { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText("Power mode", style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold).themed)
            Spacer(Modifier.height(2.dp))
            BasicText(
                "Control the whole phone, not just the home screen: its colors, status bar, motion, screen, Wi-Fi and the rest, apps and restart.",
                style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp).themed,
            )
        }
        Spacer(Modifier.width(10.dp))
        BasicText("›", style = TextStyle(color = accent, fontSize = 28.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun SectionTitle(text: String) {
    BasicText(
        text.uppercase(),
        style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.12.em).themed,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp),
    )
}

@Composable
private fun AccessRow(a: OsAccess, on: Boolean, accent: Color, onGrant: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (on) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .clickable(onClick = onGrant)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { stateDescription = if (on) "On" else "Off" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(if (on) Color(0xFF6BFF8A) else Color.White.copy(alpha = 0.25f), CircleShape))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            BasicText(a.title, style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed)
            BasicText(a.why, style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp).themed)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.clip(CircleShape).background(if (on) Color.White.copy(alpha = 0.08f) else accent.copy(alpha = 0.85f)).padding(horizontal = 11.dp, vertical = 5.dp),
        ) {
            BasicText(
                if (on) "On" else "Allow",
                style = TextStyle(color = if (on) Color.White.copy(alpha = 0.8f) else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.SemiBold).themed,
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, description: String, checked: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { onToggle(!checked) }
            .padding(14.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(label, style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed)
            BasicText(description, style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp).themed)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(44.dp, 26.dp).clip(CircleShape).background(if (checked) accent else Color.White.copy(alpha = 0.18f)).padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(20.dp).background(Color.White, CircleShape)) }
    }
}

@Composable
private fun HubPill(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f)).border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1, softWrap = false) }
}

/**
 * Asked before Aether sends you to accessibility settings: says plainly what the service
 * does and doesn't do, as Android's rules ask.
 */
@Composable
fun AccessDisclosure(open: Boolean, accent: Color, onAllow: () -> Unit, onDismiss: () -> Unit) {
    BackHandler(enabled = open, onBack = onDismiss)
    AnimatedVisibility(visible = open, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(visible = true, enter = scaleIn(spring(dampingRatio = 0.7f), initialScale = 0.9f), exit = scaleOut()) {
                Column(
                    Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF15151E))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})
                        .padding(22.dp),
                ) {
                    BasicText("Turn on system actions?", style = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold).themed)
                    Spacer(Modifier.height(10.dp))
                    val body = listOf(
                        "Android only lets an accessibility service lock the screen, take a screenshot, open the power menu or show the system's recents. Aether includes a small one for exactly that.",
                        "It only acts when you tap one of those buttons in Aether (or double-tap to lock, if you turn that on).",
                        "It doesn't read what's on your screen, see what you type, or watch other apps, and nothing leaves your phone.",
                        "On the next screen, find \"Aether system actions\" and switch it on. You can switch it off there any time.",
                        "If the switch is greyed out, Android wants a step first for apps installed from a file: Settings, Apps, Aether, then the ⋮ menu, Allow restricted settings.",
                    )
                    body.forEach {
                        BasicText(it, style = TextStyle(color = Color.White.copy(alpha = 0.78f), fontSize = 13.5.sp, lineHeight = 19.sp).themed, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                        Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onDismiss).padding(horizontal = 16.dp, vertical = 10.dp)) {
                            BasicText("Not now", style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium).themed)
                        }
                        Box(Modifier.clip(RoundedCornerShape(50)).background(accent).clickable(onClick = onAllow).padding(horizontal = 16.dp, vertical = 10.dp)) {
                            BasicText("Open settings", style = TextStyle(color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed)
                        }
                    }
                }
            }
        }
    }
}

/** Whether the boot animation already played in this process. Tests set it to skip the intro. */
object BootState {
    @Volatile
    var played = false
}

/** The boot animation: plays once, about two seconds, tap to skip. */
@Composable
fun BootIntro(accent: Color, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        BootState.played = true
        progress.animateTo(1f, tween(2100, easing = LinearEasing))
        done()
    }
    BootScreen(
        progress = { progress.value },
        accent = accent,
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { done() } }.semantics { contentDescription = "Aether OS is starting. Tap to skip" },
    )
}

/**
 * One frame of the boot animation at [progress] (0..1): sparks pull in to form the logo, the
 * name writes itself in, a bar fills, then the screen opens like an iris onto home.
 */
@Composable
fun BootScreen(progress: () -> Float, accent: Color, modifier: Modifier = Modifier) {
    val time = LocalAnimTime.current
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress()
                val out = ((p - 0.82f) / 0.18f).coerceIn(0f, 1f)
                alpha = 1f - out
                val s = 1f + out * 0.25f
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = progress()
                drawRect(Color(0xFF05050A))
                // A soft bloom of the accent behind the logo.
                val c = Offset(size.width / 2f, size.height * 0.42f)
                val bloom = (p / 0.4f).coerceIn(0f, 1f)
                drawCircle(radialBrush(listOf(accent.copy(alpha = 0.35f * bloom), Color.Transparent), c, size.width * 0.7f), size.width * 0.7f, c)
                bootSparks(c, p, accent, time.value)
                val logo = ((p - 0.12f) / 0.35f).coerceIn(0f, 1f)
                if (logo > 0f) {
                    val r = 60.dp.toPx()
                    translate(c.x - r, c.y - r) { drawLogoIn(Size(r * 2f, r * 2f), accent, time.value, logo) }
                }
                // Progress bar.
                val bar = ((p - 0.3f) / 0.5f).coerceIn(0f, 1f)
                val bw = size.width * 0.36f
                val y = size.height * 0.68f
                val x0 = (size.width - bw) / 2f
                drawLine(Color.White.copy(alpha = 0.12f), Offset(x0, y), Offset(x0 + bw, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                if (bar > 0f) {
                    drawLine(accent, Offset(x0, y), Offset(x0 + bw * bar, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(Color.White.copy(alpha = 0.8f), 3.dp.toPx(), Offset(x0 + bw * bar, y))
                }
            },
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(top = 170.dp).graphicsLayer {
                val k = ((progress() - 0.35f) / 0.25f).coerceIn(0f, 1f)
                alpha = k
                translationY = (1f - k) * 14.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                "AETHER",
                style = TextStyle(color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.em, textAlign = TextAlign.Center).themed,
            )
            BasicText(
                "O S",
                style = TextStyle(color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.em, textAlign = TextAlign.Center).themed,
            )
        }
    }
}

private fun DrawScope.bootSparks(c: Offset, p: Float, accent: Color, t: Float) {
    val rnd = Random(7)
    val pull = (p / 0.45f).coerceIn(0f, 1f)
    val ease = 1f - (1f - pull) * (1f - pull) * (1f - pull)
    val ring = 60.dp.toPx()
    for (i in 0 until 70) {
        val a0 = rnd.nextFloat() * 2f * PI.toFloat()
        val d0 = size.maxDimension * (0.45f + rnd.nextFloat() * 0.5f)
        val from = c + Offset(cos(a0) * d0, sin(a0) * d0)
        val a1 = i / 70f * 2f * PI.toFloat() + t * 0.6f
        val to = c + Offset(cos(a1) * ring, sin(a1) * ring)
        val pos = from + (to - from) * ease
        val fade = if (pull >= 1f) (1f - (p - 0.45f) / 0.3f).coerceIn(0f, 1f) else 1f
        val col = if (i % 3 == 0) Color.White else accent
        drawCircle(col.copy(alpha = 0.85f * fade), (1.2f + rnd.nextFloat() * 1.6f) * density, pos)
        if (pull < 1f) drawLine(col.copy(alpha = 0.25f * fade), pos, pos + (from - to) * 0.04f, strokeWidth = density)
    }
}

/** The Aether mark: a core inside two tilted orbits, with a moon going round. */
fun DrawScope.aetherLogo(accent: Color, t: Float, reveal: Float) = drawLogoIn(size, accent, t, reveal)

private fun DrawScope.drawLogoIn(box: Size, accent: Color, t: Float, reveal: Float) {
    val c = Offset(box.width / 2f, box.height / 2f)
    val r = box.minDimension / 2f
    drawCircle(radialBrush(listOf(accent.copy(alpha = 0.55f * reveal), Color.Transparent), c, r), r, c)
    val sw = r * 0.06f
    for (k in 0 until 2) {
        val tilt = if (k == 0) 28f else -28f
        val w = r * 1.6f
        val h = r * 0.62f
        rotate(tilt, c) {
            drawArc(
                Color.White.copy(alpha = 0.9f), startAngle = -90f + t * 40f * (if (k == 0) 1f else -1f), sweepAngle = 360f * reveal, useCenter = false,
                topLeft = Offset(c.x - w / 2f, c.y - h / 2f), size = Size(w, h), style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
    }
    // The core.
    val core = r * 0.3f * (0.6f + 0.4f * reveal)
    drawCircle(radialBrush(listOf(Color.White, accent), c, core), core, c)
    // A moon on the first orbit.
    if (reveal > 0.6f) {
        val a = t * 1.4f
        val local = Offset(cos(a) * r * 0.8f, sin(a) * r * 0.31f)
        val rad = 28f * PI.toFloat() / 180f
        val pos = c + Offset(local.x * cos(rad) - local.y * sin(rad), local.x * sin(rad) + local.y * cos(rad))
        drawCircle(accent, r * 0.09f * ((reveal - 0.6f) / 0.4f), pos)
    }
}
