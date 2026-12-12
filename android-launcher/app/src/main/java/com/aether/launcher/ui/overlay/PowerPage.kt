package com.aether.launcher.ui.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.DisplayMetrics
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.Bedtime
import com.aether.launcher.system.BedtimePlan
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.PhoneLook
import com.aether.launcher.system.PhoneSwitch
import com.aether.launcher.system.Power
import com.aether.launcher.system.PowerActions
import com.aether.launcher.system.PowerLevel
import com.aether.launcher.system.Protected
import com.aether.launcher.system.Restart
import com.aether.launcher.system.RootShell
import com.aether.launcher.system.SetupStep
import com.aether.launcher.system.ShizukuBridge
import com.aether.launcher.system.Via
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private val PowerTitle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val PowerBody = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
private val PowerHint = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp)
private val Good = Color(0xFF6BFF8A)

/** Bedtime's start and end times on offer, in minutes after midnight. */
private val BedStarts = listOf(21 * 60, 22 * 60, 22 * 60 + 30, 23 * 60, 0)
private val BedEnds = listOf(6 * 60, 6 * 60 + 30, 7 * 60, 7 * 60 + 30, 8 * 60)

/** Display sizes offered, as a share of the phone's own density. */
private val Sizes = listOf(0.85f to "Smaller", 1f to "Default", 1.12f to "Larger", 1.25f to "Largest")

/** Everything the page shows about the phone, read off the main thread. */
private data class PhoneNow(
    val level: PowerLevel = PowerLevel.LOCKED,
    val via: Via? = null,
    val shizuku: ShizukuBridge.Status = ShizukuBridge.Status.NOT_INSTALLED,
    val rootSeen: Boolean = false,
    val paint: Boolean = false,
    val style: PhoneLook.Style = PhoneLook.Style.TONAL,
    val icons: Set<PhoneLook.BarIcon> = emptySet(),
    val speed: Float = 1f,
    val screen: Map<PhoneLook.Screen, Boolean> = emptyMap(),
    val dns: PhoneLook.Dns? = PhoneLook.Dns.AUTO,
    val switches: Map<PhoneSwitch, Boolean?> = emptyMap(),
    val frozen: List<String> = emptyList(),
    val bedtime: BedtimePlan = BedtimePlan(),
    val bedtimeOn: Boolean = false,
    val dndAccess: Boolean = false,
    val devOptions: Boolean = false,
    val wireless: Boolean = false,
)

private fun readPhone(context: Context, withShell: Boolean): PhoneNow {
    val prefs = Prefs(context)
    val shell = Power.shell(context)
    val status = OsControls.read(context)
    return PhoneNow(
        level = Power.level(context),
        via = shell?.via,
        shizuku = ShizukuBridge.status(context),
        rootSeen = RootShell.present(),
        paint = prefs.paintPhone,
        style = PhoneLook.Style.entries.firstOrNull { it.name == prefs.paintStyle } ?: PhoneLook.Style.TONAL,
        icons = PhoneLook.hiddenIcons(context),
        speed = PhoneLook.animationScale(context),
        screen = PhoneLook.Screen.entries.associateWith { PhoneLook.screen(context, it) },
        dns = PhoneLook.dns(context),
        switches = mapOf(
            PhoneSwitch.WIFI to status.wifi,
            PhoneSwitch.BLUETOOTH to status.bluetooth,
            PhoneSwitch.MOBILE_DATA to status.mobileData,
            PhoneSwitch.AIRPLANE to status.airplane,
            PhoneSwitch.LOCATION to status.location,
            PhoneSwitch.NFC to status.nfc,
            PhoneSwitch.BATTERY_SAVER to status.batterySaver,
        ),
        frozen = if (withShell && shell != null) PowerActions.frozen(shell) else emptyList(),
        bedtime = Bedtime.plan(context),
        bedtimeOn = Bedtime.active(context),
        dndAccess = status.dndAccess,
        devOptions = PhoneLook.developerOptions(context),
        wireless = PhoneLook.wirelessDebugging(context),
    )
}

/** A question that needs a yes before it happens. */
private class Ask(val title: String, val text: String, val yes: String, val action: () -> Unit)

/**
 * Power mode: the phone's own switches, past what a home screen app may touch, after a one-time
 * unlock only the user can do (Shizuku, a computer, or root). Locked parts say what opens them.
 */
@Composable
fun PowerPage(open: Boolean, apps: List<AppInfo>, worldColor: Color, accent: Color, onDismiss: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(
            if (open) 1f else 0f,
            if (open) spring(dampingRatio = 0.85f, stiffness = 300f) else spring(dampingRatio = 1f, stiffness = 500f),
        )
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!open && !visible) return

    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf(PhoneNow()) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf<Ask?>(null) }
    var setupDone by remember { mutableStateOf<List<Pair<SetupStep, Boolean>>?>(null) }

    BackHandler(enabled = open) { if (ask != null) ask = null else onDismiss() }

    fun refresh(withShell: Boolean = true) {
        scope.launch { phone = withContext(Dispatchers.IO) { readPhone(context, withShell) } }
    }

    /** Runs [work] off the main thread, shows what it says, then reads the phone again. */
    fun act(work: () -> String?) {
        if (busy) return
        busy = true
        scope.launch {
            val said = withContext(Dispatchers.IO) { runCatching(work).getOrElse { it.message ?: "That didn't work" } }
            busy = false
            if (said != null) message = said
            refresh()
        }
    }

    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        refresh()
        // Shizuku is started in its own app, so the page keeps checking while it's open.
        while (true) {
            delay(2_500)
            refresh(withShell = false)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (open) refresh() }
    LaunchedEffect(message) {
        if (message != null) {
            delay(3_500)
            message = null
        }
    }

    val level = phone.level
    val settingsOpen = level != PowerLevel.LOCKED
    val full = level == PowerLevel.FULL

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = (1f - progress.value) * size.height }
            .background(Brush.verticalGradient(listOf(Color(0xFA1A1222), Color(0xFF0A0A12))))
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText("Power", style = PowerTitle.themed, modifier = Modifier.weight(1f))
                SmallButton("Done", accent, onDismiss)
            }
            Spacer(Modifier.height(6.dp))
            LevelBadge(level, phone.via, accent)
            Spacer(Modifier.height(10.dp))
            BasicText(
                "Aether runs on Android like every app does. Power mode reaches the phone's own switches, the ones Android keeps " +
                    "for itself, after a one-time unlock that only you can do. Everything here can be switched back, here or in " +
                    "your phone's settings.",
                style = PowerHint.themed,
            )

            // ---- Unlock ----
            Section(if (full) "UNLOCKED" else "UNLOCK")
            if (full) {
                BasicText(
                    "Aether has the phone's shell through ${phone.via?.label ?: "Shizuku"}." +
                        if (phone.via == Via.SHIZUKU) " Shizuku stops when the phone restarts; start it again in its app and Aether picks it back up." else "",
                    style = PowerHint.themed,
                )
            } else {
                if (settingsOpen) {
                    BasicText(
                        "Phone-wide settings are open, and stay open after restarts. Switches, apps, display size and restart also need " +
                            "Shizuku running, or root. Phones stop Shizuku when they restart: start it again and Aether picks it back up.",
                        style = PowerHint.themed,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                UnlockCard(
                    if (settingsOpen) "Shizuku stopped? Start it again" else "Shizuku, on the phone",
                    "No computer needed. Shizuku is a free app that lends its shell to apps you allow. Four steps, once; after a restart only step 3.",
                    accent,
                ) {
                    BasicText(shizukuLine(phone.shizuku), style = PowerHint.themed.copy(color = Color.White.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(6.dp))
                    ShizukuSteps(
                        phone,
                        accent,
                        onMessage = { message = it },
                        onWireless = {
                            act { if (PhoneLook.setWirelessDebugging(context, true)) "Wireless debugging is on. If the phone asks, allow this Wi-Fi" else "The phone said no" }
                        },
                        onConnect = {
                            ShizukuBridge.ask { granted ->
                                if (granted) {
                                    act { if (Power.shell(context)?.let { Power.grantSecure(context, it) } == true) "Connected. The whole page is open" else "Connected" }
                                } else {
                                    message = "Shizuku wasn't allowed"
                                }
                            }
                        },
                    )
                }
                if (!settingsOpen) {
                    Spacer(Modifier.height(10.dp))
                    UnlockCard(
                        "One command from a computer",
                        "Turn on USB debugging in Developer options, plug the phone in and run this once. It stays after restarts. " +
                            "It opens phone-wide settings; switches, apps and restart need Shizuku or root.",
                        accent,
                    ) {
                        val command = remember { Power.adbCommand(context) }
                        BasicText(
                            command,
                            style = TextStyle(color = Good, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(10.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        SmallButton("Copy", accent) {
                            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("ADB command", command))
                            message = "Copied"
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                UnlockCard(
                    "Root",
                    if (phone.rootSeen) "This phone looks rooted. Your root app asks once, then Aether can do everything here." else "If your phone is rooted, your root app asks once, then Aether can do everything here.",
                    accent,
                ) {
                    SmallButton("Use root", accent) {
                        act {
                            if (RootShell.request()) {
                                prefs.powerRoot = true
                                Power.grantSecure(context, RootShell)
                                "Root it is. The whole page is open"
                            } else {
                                "Root wasn't given"
                            }
                        }
                    }
                }
            }

            // ---- One-tap setup ----
            if (full) {
                Section("ONE-TAP SETUP")
                BasicText(
                    "Turns on everything Aether can use without digging through settings: notification access, usage access, " +
                        "modify system settings, Do Not Disturb access, system actions and Chrome Keys in your keyboard list.",
                    style = PowerHint.themed,
                )
                Spacer(Modifier.height(10.dp))
                SmallButton(if (busy) "Working…" else "Set it all up", accent) {
                    act {
                        val shell = Power.shell(context) ?: return@act "Lost the shell. Check Shizuku is running"
                        val done = PowerActions.setup(context, shell)
                        setupDone = done
                        val n = done.count { it.second }
                        if (n == done.size) "All set" else "$n of ${done.size} turned on"
                    }
                }
                setupDone?.let { done ->
                    Spacer(Modifier.height(10.dp))
                    done.forEach { (step, ok) ->
                        Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(if (ok) "✓" else "✕", style = PowerBody.copy(color = if (ok) Good else Color(0xFFFF7A7A)))
                            Spacer(Modifier.width(10.dp))
                            BasicText(step.label, style = PowerHint.themed.copy(color = Color.White.copy(alpha = 0.85f)))
                        }
                    }
                }
            }

            // ---- Phone colors ----
            Section("WHOLE-PHONE COLORS")
            Locked(settingsOpen, "Unlock to paint the phone")
            Toggle(
                "Paint the phone with my world",
                "Android's own colors, in quick settings, settings and apps that follow Material You, grow from this world's color and change when you change worlds",
                phone.paint,
                accent,
            ) { on ->
                if (!settingsOpen) {
                    message = "Unlock Power mode first"
                    return@Toggle
                }
                act {
                    prefs.paintPhone = on
                    if (on) {
                        if (PhoneLook.paint(context, worldColor.toArgb(), phone.style)) "Painting the phone…" else "The phone said no"
                    } else {
                        if (PhoneLook.unpaint(context)) "Back to your colors" else "The phone said no"
                    }
                }
            }
            if (phone.paint) {
                Spacer(Modifier.height(4.dp))
                Chips {
                    PhoneLook.Style.entries.forEach { s ->
                        Chip(s.label, phone.style == s, accent, dot = SolidColor(worldColor)) {
                            act {
                                prefs.paintStyle = s.name
                                PhoneLook.paint(context, worldColor.toArgb(), s)
                                null
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            BasicText("Phones whose maker replaced Material You may ignore this.", style = PowerHint.themed)

            // ---- Status bar ----
            Section("STATUS BAR ICONS")
            Locked(settingsOpen, "Unlock to hide status bar icons")
            BasicText("Tap an icon to hide it from Android's status bar; tap again to bring it back.", style = PowerHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                PhoneLook.BarIcon.entries.forEach { icon ->
                    val hidden = icon in phone.icons
                    Chip(if (hidden) "${icon.label}  ✕" else icon.label, hidden, accent) {
                        if (settingsOpen) act { if (PhoneLook.hideIcon(context, icon, !hidden)) null else "The phone said no" } else message = "Unlock Power mode first"
                    }
                }
            }

            // ---- Motion ----
            Section("MOTION")
            Locked(settingsOpen, "Unlock to change the phone's animation speed")
            BasicText("How fast every animation on the phone plays: opening apps, menus, everything.", style = PowerHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                PhoneLook.SPEEDS.forEach { (scale, label) ->
                    Chip(label, abs(phone.speed - scale) < 0.01f, accent) {
                        if (settingsOpen) act { if (PhoneLook.setAnimationScale(context, scale)) null else "The phone said no" } else message = "Unlock Power mode first"
                    }
                }
            }

            // ---- Screen ----
            Section("SCREEN")
            Locked(settingsOpen, "Unlock to use these")
            PhoneLook.Screen.entries.forEach { s ->
                Toggle(s.label, s.description, phone.screen[s] == true, accent) { on ->
                    if (settingsOpen) act { if (PhoneLook.setScreen(context, s, on)) null else "The phone said no" } else message = "Unlock Power mode first"
                }
            }

            // ---- Bedtime ----
            Section("BEDTIME")
            BedtimeSection(phone, settingsOpen, accent, onPlan = { plan -> act { Bedtime.setPlan(context, plan); null } }) {
                act {
                    Bedtime.toggleNow(context)
                    if (Bedtime.active(context)) "Good night. Bedtime until ${Bedtime.timeText(context, Bedtime.plan(context).end)}" else "Everything is back the way it was"
                }
            }

            // ---- Private DNS ----
            Section("PRIVATE DNS")
            Locked(settingsOpen, "Unlock to pick who answers the phone's lookups")
            BasicText(
                "Who the phone asks for each site's address, sent encrypted. Block ads stops most ads and trackers in every app and browser.",
                style = PowerHint.themed,
            )
            Spacer(Modifier.height(8.dp))
            Chips {
                if (phone.dns == null) Chip("Your own server", true, accent) {}
                PhoneLook.Dns.entries.forEach { d ->
                    Chip(d.label, phone.dns == d, accent) {
                        if (settingsOpen) act { if (PhoneLook.setDns(context, d)) null else "The phone said no" } else message = "Unlock Power mode first"
                    }
                }
            }

            // ---- Switches ----
            Section("SWITCHES")
            Locked(full, "Needs Shizuku or root")
            BasicText("These flip in place. The control center's tiles for them do too now.", style = PowerHint.themed)
            PhoneSwitch.entries.forEach { sw ->
                val on = phone.switches[sw]
                Toggle(sw.label, if (on == null) "The phone won't say if it's on" else if (on) "On" else "Off", on == true, accent) { want ->
                    val shell = if (full) Power.shell(context) else null
                    if (shell == null) message = "Needs Shizuku or root" else act { PowerActions.switch(shell, sw, want).let { if (it.ok) null else it.line.ifBlank { "The phone said no" } } }
                }
            }

            // ---- Apps ----
            Section("APPS")
            Locked(full, "Needs Shizuku or root")
            AppControl(apps, phone.frozen, full, accent, onMessage = { message = it }, onAsk = { ask = it }, act = ::act)

            // ---- Display size ----
            Section("DISPLAY SIZE")
            Locked(full, "Needs Shizuku or root")
            val stable = DisplayMetrics.DENSITY_DEVICE_STABLE
            val now = LocalResources.current.displayMetrics.densityDpi
            BasicText("Everything on screen bigger or smaller, in every app.", style = PowerHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                Sizes.forEach { (share, label) ->
                    val dpi = (stable * share).roundToInt()
                    Chip(label, abs(now - dpi) <= 8, accent) {
                        val shell = if (full) Power.shell(context) else null
                        if (shell == null) message = "Needs Shizuku or root" else act { PowerActions.density(shell, if (share == 1f) null else dpi).let { if (it.ok) null else it.line } }
                    }
                }
            }

            // ---- Restart ----
            Section("RESTART")
            Locked(full, "Needs Shizuku or root")
            Chips {
                Restart.entries.forEach { r ->
                    Chip(r.label, false, accent) {
                        val shell = if (full) Power.shell(context) else null
                        if (shell == null) {
                            message = "Needs Shizuku or root"
                        } else {
                            ask = Ask(r.label + "?", r.warning, r.label) { act { PowerActions.restart(shell, r).let { if (it.ok) null else it.line } } }
                        }
                    }
                }
            }

            Section("WHAT NO APP CAN DO")
            BasicText(
                "No app can replace Android itself: the lock screen's PIN pad, the calling screen, the real recents screen and the " +
                    "font other apps draw their text in stay Android's. Changing those takes a custom ROM, which means unlocking the " +
                    "bootloader and wiping the phone. Power mode goes as far as an app can.",
                style = PowerHint.themed,
            )
            Spacer(Modifier.height(60.dp))
        }

        // The latest result, over the bottom of the page.
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(160)) + slideInVertically { it },
            exit = fadeOut(tween(220)) + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
        ) {
            BasicText(
                message.orEmpty(),
                style = PowerBody.copy(fontSize = 14.sp).themed,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xF0202030))
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .semantics { contentDescription = "Power message" },
            )
        }

        ask?.let { q -> AskCard(q, accent, onNo = { ask = null }, onYes = { ask = null; q.action() }) }
    }
}

private fun shizukuLine(status: ShizukuBridge.Status): String = when (status) {
    ShizukuBridge.Status.NOT_INSTALLED -> "Shizuku isn't installed yet."
    ShizukuBridge.Status.NOT_RUNNING -> "Shizuku is installed but not running. Open it and start it with wireless debugging."
    ShizukuBridge.Status.TOO_OLD -> "This Shizuku is too old for Aether. Update it."
    ShizukuBridge.Status.NEEDS_PERMISSION -> "Shizuku is running. Tap Connect and allow Aether."
    ShizukuBridge.Status.READY -> "Connected ✓"
}

/** Shizuku's setup as numbered steps, each ticked off as the phone gets there. */
@Composable
private fun ShizukuSteps(phone: PhoneNow, accent: Color, onMessage: (String) -> Unit, onWireless: () -> Unit, onConnect: () -> Unit) {
    val context = LocalContext.current
    val status = phone.shizuku
    val installed = status != ShizukuBridge.Status.NOT_INSTALLED && status != ShizukuBridge.Status.TOO_OLD
    val running = status == ShizukuBridge.Status.NEEDS_PERMISSION || status == ShizukuBridge.Status.READY
    fun open(action: String, otherwise: String) {
        if (runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isFailure) onMessage(otherwise)
    }
    Step(1, "Install Shizuku", if (status == ShizukuBridge.Status.TOO_OLD) "This one is too old. Update it" else "Free, from the app store", installed, accent) {
        if (!installed) {
            SmallButton(if (status == ShizukuBridge.Status.TOO_OLD) "Update Shizuku" else "Get Shizuku", accent) {
                if (!ShizukuBridge.get(context)) onMessage("No app store answered")
            }
        }
    }
    Step(2, "Turn on Developer options", if (phone.devOptions) "On" else "In About phone, tap Build number seven times", phone.devOptions, accent) {
        if (!phone.devOptions) SmallButton("Open About phone", accent) { open(Settings.ACTION_DEVICE_INFO_SETTINGS, "Open Settings, then About phone") }
    }
    Step(
        3,
        "Start Shizuku",
        if (running) {
            "Running"
        } else {
            "Shizuku starts from wireless debugging, on Wi-Fi. The first time, it pairs with a code from Developer options › Wireless " +
                "debugging (Shizuku shows where). Then tap Start in Shizuku."
        },
        running,
        accent,
    ) {
        if (installed && !running) {
            SmallButton("Open Shizuku", accent) { if (!ShizukuBridge.open(context)) onMessage("Shizuku didn't open") }
            when {
                phone.wireless -> Unit
                // With phone-wide settings open, Aether can switch it on itself.
                phone.level != PowerLevel.LOCKED -> SmallButton("Turn on wireless debugging", accent, onWireless)
                phone.devOptions -> SmallButton("Open Developer options", accent) {
                    open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "Open Settings, then Developer options")
                }
            }
        }
    }
    Step(4, "Let Aether in", if (status == ShizukuBridge.Status.READY) "Connected" else "Shizuku asks you once", status == ShizukuBridge.Status.READY, accent) {
        if (status == ShizukuBridge.Status.NEEDS_PERMISSION) SmallButton("Connect", accent, onConnect)
    }
}

/** One numbered step: a ✓ once it's done, what to do, and the buttons that do it. */
@Composable
private fun Step(n: Int, title: String, text: String, done: Boolean, accent: Color, buttons: @Composable () -> Unit) {
    Row(Modifier.padding(top = 10.dp)) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (done) Good.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                .border(1.dp, if (done) Good else accent.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(if (done) "✓" else "$n", style = PowerHint.copy(color = if (done) Good else Color.White, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            BasicText(title, style = PowerBody.themed.copy(color = if (done) Color.White.copy(alpha = 0.7f) else Color.White))
            Spacer(Modifier.height(2.dp))
            BasicText(text, style = PowerHint.themed)
            if (!done) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
            }
        }
    }
}

/** Bedtime: the phone winds down every night by itself and puts everything back in the morning. */
@Composable
private fun BedtimeSection(phone: PhoneNow, settingsOpen: Boolean, accent: Color, onPlan: (BedtimePlan) -> Unit, onNow: () -> Unit) {
    val context = LocalContext.current
    val plan = phone.bedtime
    fun time(minute: Int) = if (minute == 0) "Midnight" else Bedtime.timeText(context, minute)
    BasicText(
        "Every night the phone winds down by itself, and every morning it puts back exactly what it changed.",
        style = PowerHint.themed,
    )
    if (!settingsOpen) {
        Spacer(Modifier.height(6.dp))
        BasicText(
            "🔒 Gray, warm and quiet need Power mode unlocked. Do Not Disturb works with its own access.",
            style = PowerHint.themed.copy(color = Color.White.copy(alpha = 0.8f)),
        )
    }
    Toggle(
        "Every night",
        if (plan.enabled) "From ${time(plan.start)} to ${time(plan.end)}" else "Off. Start it by hand below any time",
        plan.enabled,
        accent,
    ) { on -> onPlan(plan.copy(enabled = on)) }
    BasicText("Starts", style = PowerHint.themed)
    Spacer(Modifier.height(6.dp))
    Chips { BedStarts.forEach { m -> Chip(time(m), plan.start == m, accent) { onPlan(plan.copy(start = m)) } } }
    Spacer(Modifier.height(10.dp))
    BasicText("Ends", style = PowerHint.themed)
    Spacer(Modifier.height(6.dp))
    Chips { BedEnds.forEach { m -> Chip(time(m), plan.end == m, accent) { onPlan(plan.copy(end = m)) } } }
    Toggle("Go gray", "Black and white makes scrolling a lot less tempting", plan.grayscale, accent) { onPlan(plan.copy(grayscale = it)) }
    Toggle("Warm the screen", "Night light, easier on your eyes", plan.nightLight, accent) { onPlan(plan.copy(nightLight = it)) }
    Toggle(
        "Silence the phone",
        if (phone.dndAccess) "Do Not Disturb: only your favorites and alarms get through" else "Do Not Disturb needs its own access: tap Allow Do Not Disturb below",
        plan.doNotDisturb,
        accent,
    ) { onPlan(plan.copy(doNotDisturb = it)) }
    Toggle("Hold pop-ups", "Notifications wait in the shade instead of dropping over what you're doing", plan.quiet, accent) { onPlan(plan.copy(quiet = it)) }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        SmallButton(if (phone.bedtimeOn) "End bedtime now" else "Start bedtime now", accent, onNow)
        if (!phone.dndAccess && plan.doNotDisturb) {
            Spacer(Modifier.width(10.dp))
            SmallButton("Allow Do Not Disturb", accent) { OsControls.openDndAccess(context) }
        }
    }
    if (phone.bedtimeOn) {
        Spacer(Modifier.height(6.dp))
        BasicText("Bedtime is on until ${time(plan.end)}. Changes to the list above start tomorrow night.", style = PowerHint.themed)
    }
}

@Composable
private fun LevelBadge(level: PowerLevel, via: Via?, accent: Color) {
    val (text, color) = when (level) {
        PowerLevel.LOCKED -> "Locked: Aether has an app's usual rights" to Color.White.copy(alpha = 0.55f)
        PowerLevel.SETTINGS -> "Phone-wide settings unlocked" to accent
        PowerLevel.FULL -> "Full control through ${via?.label ?: "Shizuku"}" to Good
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        BasicText(text, style = PowerHint.themed.copy(color = color, fontWeight = FontWeight.SemiBold))
    }
}

/** A line under a section title saying what opens it, while it's locked. */
@Composable
private fun Locked(open: Boolean, text: String) {
    if (open) return
    BasicText("🔒 $text", style = PowerHint.themed.copy(color = Color(0xFFFFC46B)))
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun UnlockCard(title: String, text: String, accent: Color, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.3f), shape)
            .padding(14.dp),
    ) {
        BasicText(title, style = PowerBody.themed)
        Spacer(Modifier.height(4.dp))
        BasicText(text, style = PowerHint.themed)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

/** Find an app to stop or freeze, and the frozen ones to bring back. */
@Composable
private fun AppControl(
    apps: List<AppInfo>,
    frozen: List<String>,
    full: Boolean,
    accent: Color,
    onMessage: (String) -> Unit,
    onAsk: (Ask) -> Unit,
    act: (() -> String?) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    BasicText(
        "Stop an app that's misbehaving, or freeze one you never use: it stays installed with its data but can't open, run in the background or notify you until you unfreeze it.",
        style = PowerHint.themed,
    )
    Spacer(Modifier.height(10.dp))
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        if (query.isEmpty()) BasicText("Find an app", style = PowerHint.themed.copy(fontSize = 15.sp))
        BasicTextField(
            query,
            { query = it.take(40) },
            singleLine = true,
            textStyle = PowerBody.copy(fontWeight = FontWeight.Normal).themed,
            cursorBrush = SolidColor(accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Find an app" },
        )
    }
    val guarded = remember(apps) { Protected.packages(context) }
    val found = remember(query, apps, guarded) {
        if (query.isBlank()) emptyList() else apps.filter { it.label.contains(query.trim(), ignoreCase = true) && it.packageName !in guarded }.distinctBy { it.packageName }.take(8)
    }
    found.forEach { app ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(app.icon, contentDescription = null, modifier = Modifier.size(34.dp))
            Spacer(Modifier.width(12.dp))
            BasicText(app.label, style = PowerBody.copy(fontSize = 14.sp).themed, modifier = Modifier.weight(1f))
            SmallButton("Stop", accent) {
                val shell = if (full) Power.shell(context) else null
                if (shell == null) onMessage("Needs Shizuku or root") else act { PowerActions.forceStop(context, shell, app.packageName).let { if (it.ok) "${app.label} stopped" else it.line } }
            }
            Spacer(Modifier.width(8.dp))
            SmallButton("Freeze", accent) {
                val shell = if (full) Power.shell(context) else null
                if (shell == null) {
                    onMessage("Needs Shizuku or root")
                } else {
                    onAsk(
                        Ask(
                            "Freeze ${app.label}?",
                            "It disappears from your apps and can't open, run or notify you until you unfreeze it here. Its data stays.",
                            "Freeze",
                        ) { act { PowerActions.freeze(context, shell, app.packageName).let { if (it.ok) "${app.label} frozen" else it.line } } },
                    )
                }
            }
        }
    }
    if (query.isNotBlank() && found.isEmpty()) {
        Spacer(Modifier.height(8.dp))
        BasicText("No app by that name that's safe to stop", style = PowerHint.themed)
    }
    if (frozen.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        BasicText("Frozen", style = PowerBody.themed)
        frozen.forEach { pkg ->
            val label = remember(pkg) { labelOf(context, pkg) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(label, style = PowerBody.copy(fontSize = 14.sp).themed, modifier = Modifier.weight(1f))
                SmallButton("Unfreeze", accent) {
                    val shell = Power.shell(context)
                    if (shell == null) onMessage("Needs Shizuku or root") else act { PowerActions.unfreeze(shell, pkg).let { if (it.ok) "$label is back" else it.line } }
                }
            }
        }
    }
}

private fun labelOf(context: Context, pkg: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS).loadLabel(pm).toString()
}.getOrDefault(pkg)

@Composable
private fun AskCard(q: Ask, accent: Color, onNo: () -> Unit, onYes: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .pointerInput(Unit) { detectTapGestures { onNo() } },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier
                .padding(28.dp)
                .clip(shape)
                .background(Color(0xFF1C1C2A))
                .border(1.dp, accent.copy(alpha = 0.5f), shape)
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(20.dp),
        ) {
            BasicText(q.title, style = PowerTitle.copy(fontSize = 19.sp).themed)
            Spacer(Modifier.height(8.dp))
            BasicText(q.text, style = PowerHint.copy(fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.8f)).themed)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                SmallButton("Cancel", Color.White.copy(alpha = 0.5f), onNo)
                SmallButton(q.yes, accent, onYes)
            }
        }
    }
}
