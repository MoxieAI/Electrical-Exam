package com.aether.launcher.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import com.aether.launcher.system.WidgetHost
import com.aether.launcher.system.Inbox
import com.aether.launcher.system.Share
import com.aether.launcher.data.LookGuide
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.system.NotificationCenter
import com.aether.launcher.ui.overlay.NotificationPanel
import com.aether.launcher.ui.overlay.cardSkinFor
import com.aether.launcher.data.Social
import com.aether.launcher.ui.overlay.FriendsPanel
import com.aether.launcher.ui.overlay.ImportSheet
import androidx.activity.result.PickVisualMediaRequest
import kotlinx.coroutines.Dispatchers
import android.app.Activity
import android.content.ContextWrapper
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aether.launcher.system.AetherAccessService
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.SystemAction
import com.aether.launcher.system.rememberDeviceStatus
import com.aether.launcher.ui.os.AccessDisclosure
import com.aether.launcher.ui.os.AetherStatusBar
import com.aether.launcher.ui.os.AppSwitcher
import com.aether.launcher.ui.os.BootIntro
import com.aether.launcher.ui.os.BootState
import com.aether.launcher.ui.os.CrashNotice
import com.aether.launcher.ui.os.ControlCenter
import com.aether.launcher.ui.os.Island
import com.aether.launcher.ui.os.LocalStatusBarHeight
import com.aether.launcher.ui.os.OsAccess
import com.aether.launcher.ui.os.OsButton
import com.aether.launcher.ui.os.OsTile
import com.aether.launcher.ui.os.SystemHub
import com.aether.launcher.ui.os.osStatusBarPadding
import com.aether.launcher.ui.os.timeoutText
import com.aether.launcher.ui.os.systemStatusBarHeight
import kotlinx.coroutines.withContext
import com.aether.launcher.ui.home.HostedWidgets
import com.aether.launcher.ui.home.WidgetPicker
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aether.launcher.LauncherModel
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppKind
import com.aether.launcher.data.TouchFx as TouchFxStyle
import com.aether.launcher.system.Haptics
import com.aether.launcher.system.Keyword
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.system.NotificationReaction
import com.aether.launcher.system.PhoneEvent
import com.aether.launcher.system.PhoneEventKind
import com.aether.launcher.system.PhoneEventsEffect
import com.aether.launcher.system.SystemActions
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.system.rememberNowPlaying
import com.aether.launcher.data.Growth
import com.aether.launcher.data.LifeSignals
import com.aether.launcher.system.LocalBeat
import com.aether.launcher.system.WeatherRepo
import com.aether.launcher.ui.fx.WeatherSkin
import com.aether.launcher.system.SoundBoard
import com.aether.launcher.system.rememberBeat
import com.aether.launcher.ui.buddy.BuddyHouse
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import com.aether.launcher.ui.buddy.BuddyLook
import com.aether.launcher.ui.buddy.BuddyMoments
import com.aether.launcher.ui.buddy.BuddyPlatforms
import com.aether.launcher.ui.buddy.DripBuddy
import com.aether.launcher.ui.buddy.LifeEvent
import com.aether.launcher.ui.buddy.LocalPlatforms
import com.aether.launcher.ui.buddy.rememberBuddyLife
import com.aether.launcher.ui.drawer.AppDrawer
import com.aether.launcher.ui.drawer.DrawerController
import com.aether.launcher.ui.fx.DynamicBackground
import com.aether.launcher.ui.fx.LocalBadges
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.fx.NotificationWeather
import com.aether.launcher.data.WeatherSource
import com.aether.launcher.data.shownWeather
import com.aether.launcher.data.wantsRealWeather
import com.aether.launcher.ui.fx.Rain
import com.aether.launcher.ui.fx.ScreenOverlay
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.fx.ambientTouch
import com.aether.launcher.ui.home.HomeLayer
import com.aether.launcher.ui.home.HomePager
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalShockwaves
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.motion.ShockwaveField
import com.aether.launcher.ui.motion.rememberAnimationTime
import com.aether.launcher.ui.motion.rememberTilt
import com.aether.launcher.ui.overlay.AppStylePicker
import com.aether.launcher.ui.overlay.QuickAction
import com.aether.launcher.ui.overlay.QuickActionsOverlay
import com.aether.launcher.ui.overlay.QuickTarget
import com.aether.launcher.ui.overlay.SettingsSheet
import com.aether.launcher.ui.overlay.KeyboardStudioPage
import com.aether.launcher.ui.overlay.PowerPage
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.Bedtime
import com.aether.launcher.system.Net
import com.aether.launcher.system.PhoneLook
import com.aether.launcher.system.PhoneSwitch
import com.aether.launcher.system.Power
import com.aether.launcher.system.PowerActions
import androidx.compose.ui.graphics.toArgb
import com.aether.launcher.ui.keyboard.KeyboardStudio
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.LocalAppMaterials
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalMelted
import com.aether.launcher.ui.theme.LocalShine
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.rememberAnimatedPalette
import com.aether.launcher.ui.theme.textFamily
import com.aether.launcher.ui.theme.tintedBy
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Which way the current home-screen drag turned out to go. */
private class HomeDrag {
    var mode = 0 // 0 undecided, 1 drawer, 2 pull-down
    var pullDown = 0f
    /** Where the drag began, to tell a pull on the left (notifications) from the right (control center). */
    var startX = 0f
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Layers, bottom to top: animated sky, home (clock, pinned apps, dock), app drawer,
 * long-press menu, settings sheet, touch-effects overlay.
 */
@Composable
fun LauncherScreen(vm: LauncherModel) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val pages by vm.pages.collectAsStateWithLifecycle()
    val dock by vm.dock.collectAsStateWithLifecycle()
    val swipeApp by vm.swipeApp.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val notificationAccess by vm.notificationAccess.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isDefault by vm.isDefaultLauncher.collectAsStateWithLifecycle()
    val showSwipeHint by vm.showSwipeHint.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val time = rememberAnimationTime()
    val look = remember(settings) { IconLook.from(settings) }
    val material = look.material ?: Materials.LiquidChrome
    val textFamily = remember(settings.textFont, settings.textFace) { textFamily(settings.textFont, settings.textFace, context.filesDir) }
    val haptics = remember { Haptics(context) }
    val sounds = remember { SoundBoard(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    LaunchedEffect(settings.sounds) { if (settings.sounds) sounds.start() }
    var customTapSet by remember { mutableStateOf(sounds.hasCustomTap) }
    var audioGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val beat = rememberBeat(settings.beatSync && audioGranted)
    val weatherRepo = remember { WeatherRepo(context) }
    var weatherCity by remember { mutableStateOf(weatherRepo.city) }
    var locationGranted by remember { mutableStateOf(weatherRepo.hasLocationPermission()) }
    val realWeather = wantsRealWeather(settings)
    val weather by produceState(if (realWeather) weatherRepo.cached() else null, realWeather, weatherCity, locationGranted) {
        if (!realWeather) {
            value = null
            return@produceState
        }
        while (true) {
            value = weatherRepo.refresh() ?: value
            delay(30 * 60_000L)
        }
    }
    val fx = remember { TouchFxState(density.density) }
    SideEffect {
        fx.style = settings.touchFx
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = settings.crits
        val rich = settings.richHaptics
        fx.onBurst = { style, crit ->
            if (rich) haptics.tap(style, crit)
            sounds.tap(crit)
        }
        sounds.enabled = settings.sounds
        sounds.voice = settings.voice
        sounds.pack = settings.clickPack
        fx.pack = settings.clickPack
        fx.trailFx = settings.trailFx
        fx.energy = look.energy
        fx.onPack = if (settings.richHaptics) haptics::pack else null
    }
    val shockwaves = remember { ShockwaveField() }
    val tilt = rememberTilt(settings.parallax)
    val hour by produceState(currentHour()) {
        while (true) {
            delay(30_000)
            value = currentHour()
        }
    }
    // The song feeds the theme color (vibe from song), the control center and the status bar pill.
    val nowPlaying by rememberNowPlaying((settings.vibeFromSong || settings.controlCenter || settings.statusBar) && notificationAccess)
    val songColor = nowPlaying?.takeIf { it.playing && settings.vibeFromSong }?.color
    // What's on the glass and what the buddies dress for: the real sky, the one you picked, or none.
    val skyNow = shownWeather(settings, weather, hour.toInt())
    val palette = rememberAnimatedPalette(paletteFor(settings.theme, hour).let { if (songColor != null) it.tintedBy(songColor) else it })
    // Power mode: the world's own color, which the whole phone takes on while painting is on.
    val worldColor = remember(settings.theme) { paletteFor(settings.theme, 12f).accent }
    LaunchedEffect(worldColor) {
        val prefs = Prefs(context)
        val argb = worldColor.toArgb() or 0xFF000000.toInt()
        if (prefs.paintPhone && prefs.paintedColor != argb && Power.canWriteSecure(context)) {
            val style = PhoneLook.Style.entries.firstOrNull { it.name == prefs.paintStyle } ?: PhoneLook.Style.TONAL
            withContext(Dispatchers.IO) { PhoneLook.paint(context, argb, style) }
        }
    }
    val battery = rememberBattery()
    val life = rememberBuddyLife()
    val buddy = life.states[0]
    val platforms = remember { BuddyPlatforms() }
    // The crew on screen: your buddy, up to two more, and a visitor if a slot is free.
    val visitor = life.journal.visitor?.takeIf { it.until > System.currentTimeMillis() }
    val crew = remember(settings.buddySpecies, settings.crew2, settings.crew3, settings.buddyArt, visitor) {
        val slots = mutableListOf<Pair<com.aether.launcher.data.BuddySpecies, com.aether.launcher.data.BuddyArt>?>(
            settings.buddySpecies to settings.buddyArt,
            settings.crew2?.let { it to settings.buddyArt },
            settings.crew3?.let { it to settings.buddyArt },
        )
        if (visitor != null) {
            val free = slots.indexOfFirst { it == null }.takeIf { it > 0 } ?: 2
            slots[free] = visitor.species to visitor.art
        }
        slots.toList()
    }
    val dockCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val drawer = remember { DrawerController(scope) }
    val pager = remember { HomePager(scope) }
    SideEffect { pager.layers = (pages.size - 1).coerceAtLeast(0) }
    var quick by remember { mutableStateOf<QuickTarget?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var notifOpen by remember { mutableStateOf(false) }
    // ---- Aether OS ----
    var controlOpen by remember { mutableStateOf(false) }
    var controlEditing by remember { mutableStateOf(false) }
    // However it's put away, it opens next time ready to use, not mid-edit.
    LaunchedEffect(controlOpen) { if (!controlOpen) controlEditing = false }
    var switcherOpen by remember { mutableStateOf(false) }
    var hubOpen by remember { mutableStateOf(false) }
    var keyboardOpen by remember { mutableStateOf(false) }
    var powerOpen by remember { mutableStateOf(false) }
    var accessAsk by remember { mutableStateOf<SystemAction?>(null) }
    var booting by remember { mutableStateOf(settings.bootIntro && !BootState.played) }
    val recents by vm.recents.collectAsStateWithLifecycle()
    val deviceStatus = rememberDeviceStatus(settings.statusBar || settings.controlCenter)
    var systemActionsOn by remember { mutableStateOf(AetherAccessService.enabled(context)) }
    var usageAccess by remember { mutableStateOf(OsControls.hasUsageAccess(context)) }
    var accessTick by remember { mutableIntStateOf(0) }
    val leftAt = remember { longArrayOf(0L) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { leftAt[0] = System.currentTimeMillis() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // Back after a while: the buddies wave hello.
        if (settings.buddy && leftAt[0] > 0L && System.currentTimeMillis() - leftAt[0] > 20_000L) life.states.forEach { it.greet() }
        systemActionsOn = AetherAccessService.enabled(context)
        usageAccess = OsControls.hasUsageAccess(context)
        accessTick++
        deviceStatus.refresh()
        // Bedtime keeps its own alarm; this catches a night it missed (a restart, a frozen alarm).
        scope.launch(Dispatchers.IO) { runCatching { Bedtime.sync(context) } }
    }
    val notifCards by NotificationCenter.cards.collectAsStateWithLifecycle()
    // A new notification: the buddies look up at the status bar with a little "!".
    val lastCardCount = remember { intArrayOf(-1) }
    LaunchedEffect(notifCards.size) {
        val n = notifCards.size
        if (settings.buddy && lastCardCount[0] >= 0 && n > lastCardCount[0]) life.states.forEach { it.notice(Offset(view.width * 0.3f, 0f)) }
        lastCardCount[0] = n
    }
    var styleTarget by remember { mutableStateOf<AppInfo?>(null) }
    val appMaterials by vm.appMaterials.collectAsStateWithLifecycle()
    val shine by vm.shine.collectAsStateWithLifecycle()
    val vips by vm.vips.collectAsStateWithLifecycle()
    val focusApps by vm.focusApps.collectAsStateWithLifecycle()
    val focusUntil by vm.focusUntil.collectAsStateWithLifecycle()
    // Ticks once a minute (and when focus changes) so focus ends on time.
    val focusOn by produceState(focusUntil > System.currentTimeMillis(), focusUntil) {
        while (true) {
            value = focusUntil > System.currentTimeMillis()
            if (!value) break
            delay((focusUntil - System.currentTimeMillis()).coerceIn(1_000L, 60_000L))
        }
    }
    val melted = if (focusOn) focusApps else emptySet()
    val intro = remember { Animatable(0f) }
    val homeDrag = remember { HomeDrag() }
    val homeGesturesEnabled by remember {
        derivedStateOf { !drawer.isOpen && quick == null && !settingsOpen && styleTarget == null && !notifOpen && !controlOpen && !switcherOpen && !hubOpen && !booting }
    }
    val drawerVisible by remember { derivedStateOf { drawer.isOpen || drawer.value > 0.001f } }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun launchApp(app: AppInfo, bounds: Rect?, force: Boolean = false) {
        if (!force && app.key in melted) {
            // Melted into the focus puddle: a wobble and a reminder instead.
            view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
            val mins = ((focusUntil - System.currentTimeMillis()) / 60_000L + 1).coerceAtLeast(1)
            toast("${app.label} is in the focus puddle for $mins more min. Long-press it and tap Open to use it anyway")
            return
        }
        if (!SystemActions.launch(context, view, app, bounds)) {
            toast("Couldn't open ${app.label}")
        } else {
            vm.onAppLaunched(app)
            life.appOpened(app.key, app.label, currentHour().toInt())
            sounds.launch()
        }
    }

    // Hide Android's status bar while Aether draws its own; a swipe from the very top still shows it.
    DisposableEffect(settings.statusBar) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            if (settings.statusBar) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.statusBars()) }
    }

    /** Lock, screenshot, power menu or system recents, through Aether's accessibility service. */
    fun systemAction(action: SystemAction) {
        if (!AetherAccessService.running) {
            accessAsk = action
            return
        }
        controlOpen = false
        switcherOpen = false
        notifOpen = false
        scope.launch {
            // Let the panels slide away first, so a screenshot shows the home screen.
            delay(if (action == SystemAction.SCREENSHOT) 450L else 120L)
            if (!AetherAccessService.perform(action)) toast("This Android version can't do \"${action.label}\" from an app")
        }
    }

    /**
     * Flips a radio in place through Power mode's shell; false (doing nothing) without one, so
     * the tile opens the system's panel as before. A refusal opens the panel too.
     */
    fun powerSwitch(which: PhoneSwitch, on: Boolean): Boolean {
        val shell = Power.shell(context) ?: return false
        scope.launch {
            val r = withContext(Dispatchers.IO) { PowerActions.switch(shell, which, on) }
            if (!r.ok) {
                toast("${which.label} didn't switch: ${r.line.ifBlank { "the phone said no" }}")
                val panel = when (which) {
                    PhoneSwitch.MOBILE_DATA -> OsControls.Panel.INTERNET
                    PhoneSwitch.BATTERY_SAVER -> OsControls.Panel.SAVER
                    else -> OsControls.Panel.entries.firstOrNull { it.name == which.name } ?: OsControls.Panel.INTERNET
                }
                OsControls.openPanel(context, panel)
            }
            // Radios take a moment to settle.
            delay(700)
            deviceStatus.refresh()
        }
        return true
    }

    /** Runs a phone-wide change off the main thread; before Power mode is unlocked, opens the Power page instead. */
    fun phoneWide(name: String, work: () -> Boolean) {
        if (!Power.canWriteSecure(context)) {
            toast("$name needs Power mode. Unlock it once and it works from here")
            controlOpen = false
            powerOpen = true
            return
        }
        scope.launch {
            if (!withContext(Dispatchers.IO) { runCatching(work).getOrDefault(false) }) toast("The phone said no to $name")
            deviceStatus.refresh()
        }
    }

    fun osTile(tile: OsTile, at: Offset) {
        val s = deviceStatus.value
        fx.burst(at, palette.value.accent, 0.7f, poke = false)
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        when (tile) {
            OsTile.WIFI -> if (!powerSwitch(PhoneSwitch.WIFI, !(s.wifi ?: (s.net == Net.WIFI)))) OsControls.toggleWifi(context, s)
            OsTile.INTERNET -> if (!powerSwitch(PhoneSwitch.MOBILE_DATA, s.mobileData == false)) OsControls.openPanel(context, OsControls.Panel.INTERNET)
            OsTile.BLUETOOTH -> if (!powerSwitch(PhoneSwitch.BLUETOOTH, s.bluetooth != true)) OsControls.openPanel(context, OsControls.Panel.BLUETOOTH)
            OsTile.AIRPLANE -> if (!powerSwitch(PhoneSwitch.AIRPLANE, !s.airplane)) OsControls.openPanel(context, OsControls.Panel.AIRPLANE)
            OsTile.TORCH -> if (!s.hasTorch || !OsControls.setTorch(context, !s.torch)) toast("This phone's torch can't be reached")
            OsTile.DND -> if (!OsControls.setDnd(context, !s.dnd)) toast("Allow Do Not Disturb access for Aether, then tap again")
            OsTile.SOUND -> {
                val next = OsControls.cycleRinger(context, s)
                when {
                    next == null -> OsControls.openPanel(context, OsControls.Panel.SOUND)
                    next == com.aether.launcher.system.Ringer.RING && s.ringer == com.aether.launcher.system.Ringer.VIBRATE && !s.dndAccess ->
                        toast("Silent needs Do Not Disturb access; back to ring")
                    else -> Unit
                }
            }
            OsTile.LOCATION -> if (!powerSwitch(PhoneSwitch.LOCATION, !s.location)) OsControls.openPanel(context, OsControls.Panel.LOCATION)
            OsTile.ROTATE -> if (!OsControls.setAutoRotate(context, !s.autoRotate)) {
                toast("Allow \"Modify system settings\" for Aether, then tap again")
                OsControls.openWriteSettings(context)
            }
            OsTile.SCREENSHOT -> systemAction(SystemAction.SCREENSHOT)
            OsTile.LOCK -> systemAction(SystemAction.LOCK)
            OsTile.POWER -> systemAction(SystemAction.POWER)
            OsTile.TIMEOUT -> {
                val next = OsControls.nextTimeout(s.screenTimeout)
                if (OsControls.setScreenTimeout(context, next)) {
                    toast("Screen stays on for ${timeoutText(next)}")
                } else {
                    toast("Allow \"Modify system settings\" for Aether, then tap again")
                    OsControls.openWriteSettings(context)
                }
            }
            OsTile.SAVER -> if (!powerSwitch(PhoneSwitch.BATTERY_SAVER, !s.batterySaver)) OsControls.openPanel(context, OsControls.Panel.SAVER)
            OsTile.NFC -> when {
                s.nfc == null -> toast("This phone has no NFC")
                !powerSwitch(PhoneSwitch.NFC, s.nfc != true) -> OsControls.openPanel(context, OsControls.Panel.NFC)
            }
            OsTile.HOTSPOT -> OsControls.openPanel(context, OsControls.Panel.HOTSPOT)
            OsTile.CAST -> OsControls.openPanel(context, OsControls.Panel.CAST)
            OsTile.ALARM -> if (!OsControls.openAlarms(context)) toast("No clock app answered")
            OsTile.CAMERA -> if (OsControls.openCamera(context)) controlOpen = false else toast("No camera app answered")
            OsTile.STORAGE -> OsControls.openPanel(context, OsControls.Panel.STORAGE)
            OsTile.NIGHT_LIGHT -> phoneWide("Night light") { PhoneLook.setScreen(context, PhoneLook.Screen.NIGHT_LIGHT, !s.nightLight) }
            OsTile.GRAYSCALE -> phoneWide("Grayscale") { PhoneLook.setScreen(context, PhoneLook.Screen.GRAYSCALE, !s.grayscale) }
            OsTile.BLOCK_ADS -> phoneWide("Block ads") { PhoneLook.setDns(context, if (s.blockAds) PhoneLook.Dns.AUTO else PhoneLook.Dns.BLOCK_ADS) }
            OsTile.BEDTIME -> if (!s.secure && !s.dndAccess) {
                toast("Bedtime needs Power mode or Do Not Disturb access")
                controlOpen = false
                powerOpen = true
            } else {
                scope.launch {
                    withContext(Dispatchers.IO) { Bedtime.toggleNow(context) }
                    toast(if (Bedtime.active(context)) "Bedtime until ${Bedtime.timeText(context, Bedtime.plan(context).end)}" else "Bedtime's over. Everything is back")
                    deviceStatus.refresh()
                }
            }
        }
        deviceStatus.refresh()
    }

    // Apps opened outside Aether join the switcher when usage access is on.
    LaunchedEffect(switcherOpen, usageAccess) {
        if (switcherOpen && usageAccess) vm.addSystemRecents(withContext(Dispatchers.IO) { OsControls.usageRecents(context) })
    }

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.onResumed()
    }
    val audioRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        audioGranted = granted
        if (!granted) {
            vm.updateSettings(vm.settings.value.copy(beatSync = false))
            toast("Without the audio permission the buddy dances at a steady tempo instead")
        }
    }
    LaunchedEffect(settings.beatSync) {
        if (settings.beatSync && !audioGranted) audioRequest.launch(Manifest.permission.RECORD_AUDIO)
    }
    val locationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
        if (granted) {
            weatherRepo.city = ""
            weatherCity = ""
        } else {
            toast("No problem. Type a city instead")
        }
    }
    val tapSoundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val problem = sounds.setCustomTap(uri)
            customTapSet = sounds.hasCustomTap
            toast(problem ?: if (settings.sounds) "Taps use your sound now" else "Saved. Turn on Sounds to hear it")
        }
    }
    // Other apps' widgets on the first page.
    val widgetHost = remember { WidgetHost.get(context) }
    var widgetPicker by remember { mutableStateOf(false) }
    lateinit var widgetStep: (WidgetHost.Next) -> Unit
    val widgetBind = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        widgetStep(widgetHost.bound(res.resultCode == android.app.Activity.RESULT_OK))
    }
    widgetStep = { next ->
        when (next) {
            is WidgetHost.Next.Bind -> runCatching { widgetBind.launch(next.intent) }.onFailure { widgetStep(widgetHost.bound(false)) }
            is WidgetHost.Next.Configure -> {
                val activity = context as? android.app.Activity
                // The result arrives in MainActivity, which finishes adding it.
                if (activity == null || !widgetHost.configure(activity, next.id)) widgetStep(widgetHost.configured(true))
                widgetPicker = false
            }
            WidgetHost.Next.Added -> {
                widgetPicker = false
                settingsOpen = false
                toast("Widget added to your first page")
            }
            is WidgetHost.Next.Failed -> toast(next.why)
        }
    }
    // Codes arriving from links, shared text, the clipboard or QR pictures.
    var importing by remember { mutableStateOf<Social.Found?>(null) }
    val incoming by Inbox.incoming.collectAsState()
    LaunchedEffect(incoming) {
        val text = incoming ?: return@LaunchedEffect
        Inbox.incoming.value = null
        val found = Social.find(text)
        if (found == null) {
            toast("No Aether code in that")
        } else {
            settingsOpen = false
            life.houseOpen = false
            importing = found
        }
    }
    val scanPicture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.Default) { Share.loadPicture(context, uri)?.let(Share::readQr) }
            if (text == null) toast("Couldn't find a QR code in that picture") else Inbox.incoming.value = text
        }
    }
    fun shareLook() {
        val code = SetupCode.encode(settings)
        runCatching {
            Share.send(context, Share.lookCard(settings, code), "aether-look.png", "My Aether look: ${Social.link(code)}\nOr paste $code in Aether's settings.", "Share your look")
        }.onFailure { toast("Couldn't share the card") }
    }
    fun inviteBuddy() {
        val v = Social.Visit(settings.buddySpecies, settings.buddyArt, settings.personality, life.journal.stage, life.journal.worn, Share.myNameIndex(context))
        val code = Social.visitCode(v)
        runCatching {
            Share.send(context, Share.visitCard(v, code, settings.theme), "aether-visit.png", "${v.name} the ${v.species.label} wants to visit! ${Social.link(code)}\nOr paste $code in Aether's settings.", "Send your buddy")
        }.onFailure { toast("Couldn't share the card") }
    }
    fun lookAction(a: LookGuide.Action) {
        when (a) {
            is LookGuide.Action.Focus -> {
                vm.setFocus(a.minutes)
                settingsOpen = false
                toast(if (focusApps.isEmpty()) "Focus is on. Long-press apps and tap Focus to choose what melts" else "Focus for ${a.minutes} min")
            }
            LookGuide.Action.EndFocus -> vm.setFocus(null)
            is LookGuide.Action.Open -> {
                val q = a.query.lowercase()
                val app = apps.firstOrNull { it.label.lowercase() == q } ?: apps.firstOrNull { it.label.lowercase().startsWith(q) } ?: apps.firstOrNull { q in it.label.lowercase() }
                if (app == null) toast("No app called \"${a.query}\"") else {
                    settingsOpen = false
                    launchApp(app, null)
                }
            }
        }
    }
    val setAsDefault: () -> Unit = {
        if (isDefault) {
            SystemActions.openHomeSettings(context)
        } else {
            runCatching { roleRequest.launch(SystemActions.homeRoleIntent(context)) }
                .onFailure { SystemActions.openHomeSettings(context) }
        }
    }

    fun grantAccess(a: OsAccess) {
        when (a) {
            OsAccess.HOME -> setAsDefault()
            OsAccess.NOTIFICATIONS -> NotificationCounts.openAccessSettings(context)
            OsAccess.USAGE -> OsControls.openUsageAccess(context)
            OsAccess.DND -> OsControls.openDndAccess(context)
            OsAccess.WRITE_SETTINGS -> OsControls.openWriteSettings(context)
            OsAccess.SYSTEM_ACTIONS -> if (systemActionsOn) OsControls.openAccessibility(context) else accessAsk = SystemAction.LOCK
        }
    }

    // First launch after installing: offer to become the home screen right away. Android
    // only lets the user make that choice, so this opens the system's own dialog once.
    LaunchedEffect(Unit) {
        delay(1200)
        if (vm.shouldAskForHome()) setAsDefault()
    }

    fun openSwipeApp() {
        val app = swipeApp
        val w = view.width.toFloat()
        val h = view.height.toFloat()
        if (app == null) {
            toast("Long-press any app and tap Swipe app to choose what opens here")
            return
        }
        val at = Offset(w - 40f * density.density, h / 2f)
        fx.burst(at, app.accent, 1.4f)
        val size = 56f * density.density
        launchApp(app, Rect(at.x - size / 2f, at.y - size / 2f, at.x + size / 2f, at.y + size / 2f))
    }

    // A launcher never closes on Back; open overlays register their own handlers on top.
    BackHandler { }

    // Icons pop back in every time you come home.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        scope.launch {
            intro.snapTo(0f)
            intro.animateTo(1f, tween(900, easing = LinearEasing))
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { life.resumed(System.currentTimeMillis(), settings.buddySpecies) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { life.paused(System.currentTimeMillis()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        life.houseOpen = false
        drawer.snapClosed()
        quick = null
        settingsOpen = false
        notifOpen = false
        controlOpen = false
        switcherOpen = false
        hubOpen = false
        accessAsk = null
    }

    // Chrome Keys' gear opens its page.
    LaunchedEffect(Unit) {
        snapshotFlow { KeyboardStudio.requested }.collect {
            if (it) {
                KeyboardStudio.requested = false
                settingsOpen = false
                keyboardOpen = true
            }
        }
    }
    LaunchedEffect(vm) {
        vm.homePresses.collect {
            if (keyboardOpen || powerOpen) {
                keyboardOpen = false
                powerOpen = false
            } else if (quick != null || settingsOpen || notifOpen || controlOpen || switcherOpen || hubOpen || drawer.isOpen || drawer.value > 0.01f) {
                quick = null
                settingsOpen = false
                notifOpen = false
                controlOpen = false
                switcherOpen = false
                hubOpen = false
                drawer.close()
            } else if (pager.current != 0 || pager.value != 0f) {
                // Home from a layer goes back to the main page first.
                pager.animateTo(0)
            } else {
                val origin = Offset(view.width / 2f, view.height.toFloat())
                shockwaves.emit(origin, time.value, 1.3f)
                fx.wave(origin, palette.value.accent)
                life.states.forEach { it.startle() }
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
        }
    }
    LaunchedEffect(drawer) {
        snapshotFlow { drawer.isOpen }.collect {
            if (it) {
                vm.onDrawerOpened()
                sounds.drawer()
            }
        }
    }
    // A tick the moment a pull to the left is far enough to open the swipe app.
    LaunchedEffect(pager) {
        snapshotFlow { pager.armed }.drop(1).collect { if (it) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    // Plugging in makes Drip do a happy flip.
    LaunchedEffect(battery) {
        snapshotFlow { battery.value.charging }.drop(1).collect { charging ->
            if (charging) {
                buddy.cheer()
                fx.wave(Offset(view.width / 2f, view.height.toFloat()), palette.value.accent)
            }
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun onScreen() = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)

    // The phone's own moments: charging, 100%, unlocking, installs, airplane mode, shakes, 2 am.
    fun react(e: PhoneEvent) {
        val accent = palette.value.accent
        val center = Offset(view.width / 2f, view.height / 2f)
        when (e.kind) {
            PhoneEventKind.PLUGGED -> {
                fx.chargeBolt(Color(0xFF5CFF8A))
                fx.banner("Charging", Color(0xFF5CFF8A))
            }
            PhoneEventKind.UNPLUGGED -> fx.banner("Unplugged at ${battery.value.percent}%", accent)
            PhoneEventKind.FULL -> {
                fx.fireworks(7)
                fx.banner("100%. Fully charged", Color(0xFF5CFF8A))
                buddy.cheer()
            }
            PhoneEventKind.LOW -> {
                fx.edgeGlow(Color(0xFFFF4A3D), 3)
                fx.banner("Battery low: the chrome is going dull", Color(0xFFFF8A3D), 3f)
            }
            PhoneEventKind.UNLOCK -> fx.curtain(accent)
            PhoneEventKind.INSTALL -> fx.comet(e.label ?: "app", accent)
            PhoneEventKind.UNINSTALL -> fx.tombstone(e.label.orEmpty())
            PhoneEventKind.AIRPLANE_ON -> fx.plane(Color(0xFF7DF9FF), "Airplane mode on")
            PhoneEventKind.AIRPLANE_OFF -> fx.banner("Airplane mode off", accent)
            PhoneEventKind.HEADPHONES_IN -> {
                fx.rain(Rain.NOTES, accent, 26)
                fx.banner("Headphones in", accent)
            }
            PhoneEventKind.HEADPHONES_OUT -> fx.banner("Headphones out", accent)
            PhoneEventKind.SHAKE -> {
                // Everything tumbles.
                shockwaves.emit(center, time.value, 2.2f)
                life.states.forEach { it.startle() }
                fx.rain(Rain.CONFETTI, accent, 30)
            }
            PhoneEventKind.LATE_NIGHT -> fx.moon("It's late. Sleep?")
        }
    }

    // New notifications: your VIPs get their own signature, keywords set off effects, and
    // anything else plays a small effect for the kind of app it came from.
    fun reactTo(r: NotificationReaction) {
        val accent = palette.value.accent
        val center = Offset(view.width / 2f, view.height * 0.42f)
        r.vip?.let { v ->
            val c = Color(v.color)
            fx.edgeGlow(c, 2)
            fx.edgeBursts(c, v.fx, 5)
        }
        when (r.keyword) {
            Keyword.LOVE -> fx.rain(Rain.HEARTS, Color(0xFFFF5C8A), 36)
            Keyword.PARTY -> {
                fx.rain(Rain.CONFETTI, accent, 50)
                fx.fireworks(3)
            }
            Keyword.LAUGH -> {
                shockwaves.emit(center, time.value, 1.6f)
                fx.comic(center, "HA HA!")
            }
            Keyword.URGENT -> fx.edgeGlow(Color(0xFFFF3D3D), 5)
            Keyword.MONEY -> fx.rain(Rain.COINS, accent, 34)
            Keyword.NIGHT -> fx.rain(Rain.STARS, Color(0xFFB9C4FF), 40)
            Keyword.FIRE -> fx.rain(Rain.EMBERS, accent, 50)
            null -> if (r.vip == null) {
                val kind = apps.firstOrNull { it.packageName == r.packageName }?.kind
                val top = Offset(view.width / 2f, 30f * density.density)
                when (kind) {
                    AppKind.MESSAGES, AppKind.SOCIAL -> fx.burst(top, accent, 1f, style = TouchFxStyle.BUBBLES, poke = false)
                    AppKind.MUSIC, AppKind.VIDEO -> fx.burst(top, accent, 1f, style = TouchFxStyle.NOTES, poke = false)
                    AppKind.MAIL -> fx.burst(top, accent, 1f, style = TouchFxStyle.PIXELS, poke = false)
                    AppKind.GAME, AppKind.STORE -> fx.burst(top, accent, 1f, style = TouchFxStyle.COINS, poke = false)
                    AppKind.CALENDAR, AppKind.CLOCK -> fx.burst(top, accent, 1f, style = TouchFxStyle.RIPPLE, poke = false)
                    else -> Unit
                }
            }
        }
    }

    SideEffect {
        life.enabled = settings.buddy && settings.buddyLife
        life.personality = settings.personality
        life.names = crew.filterNotNull().map { it.first.label }
        val b = battery.value
        life.quiet = settings.quietHours && (hour >= 23 || hour < 7 || SystemActions.doNotDisturb(context))
        sounds.quiet = life.quiet
        val w = skyNow
        life.signals = LifeSignals(
            raining = w?.sky?.wet == true,
            sunny = w?.sky == com.aether.launcher.data.Sky.CLEAR && w.isDay,
            cold = w != null && (w.tempC < 5f || w.sky == com.aether.launcher.data.Sky.SNOW),
            hot = w != null && w.tempC > 28f,
            hour = hour.toInt(),
            playing = nowPlaying?.playing == true,
            charging = b.charging,
            battery = b.percent,
            unread = if (settings.notificationFx) notifications.values.sum() else 0,
            crewmates = crew.count { it != null } - 1,
            freedom = settings.freedom,
            canClimb = settings.freedom == com.aether.launcher.data.Freedom.FREE_ROAM,
        )
    }
    LaunchedEffect(life) {
        life.events.collect { e ->
            if (!onScreen()) return@collect
            val accent = palette.value.accent
            when (e) {
                is LifeEvent.Banner -> fx.banner(e.text, accent, 4f)
                is LifeEvent.Evolved -> {
                    fx.fireworks(5)
                    fx.banner("${e.name} grew into a ${Growth.stageNames[e.stage]}!", accent, 4f)
                }
                LifeEvent.Confetti -> fx.rain(Rain.CONFETTI, accent, 40)
                is LifeEvent.Voice -> sounds.speak(e.index, e.excited)
            }
        }
    }

    PhoneEventsEffect(settings.phoneReactions) { e ->
        scope.launch {
            // Let the activity come to the front first after an unlock.
            delay(200)
            if (onScreen()) react(e)
        }
    }
    LaunchedEffect(vm, settings.phoneReactions) {
        if (settings.phoneReactions) vm.packageEvents.collect { if (onScreen()) react(it) }
    }
    LaunchedEffect(settings.messageReactions, settings.notificationFx) {
        if (settings.messageReactions && settings.notificationFx) {
            NotificationCounts.reactions.collect { if (onScreen()) reactTo(it) }
        }
    }

    val homeDragState = rememberDraggableState { delta ->
        if (homeDrag.mode == 0) homeDrag.mode = if (delta < 0f) 1 else 2
        if (homeDrag.mode == 1) drawer.dragBy(delta) else homeDrag.pullDown += delta
    }
    val pullThresholdPx = with(density) { 72.dp.toPx() }

    val pagerDragState = rememberDraggableState { pager.dragBy(it) }
    // The notification center lets the world show through, as it always has; the OS panels frost it.
    val osVeil = animateFloatAsState(if (controlOpen || switcherOpen || hubOpen) 1f else 0f, tween(260), label = "veil")
    val sysBarHeight = systemStatusBarHeight()
    val barHeight = if (settings.statusBar) maxOf(sysBarHeight, 26.dp) else null

    CompositionLocalProvider(
        LocalAnimTime provides time,
        LocalTouchFx provides fx,
        LocalShockwaves provides shockwaves,
        LocalTilt provides tilt,
        LocalIconLook provides look,
        LocalTextFamily provides textFamily,
        LocalBadges provides (if (settings.notificationFx) notifications else emptyMap()),
        LocalAppMaterials provides appMaterials,
        LocalShine provides shine,
        LocalMelted provides melted,
        LocalPlatforms provides platforms,
        LocalBeat provides beat,
        LocalStatusBarHeight provides barHeight,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged {
                    drawer.rangePx = it.height * 0.62f
                    pager.widthPx = it.width.toFloat().coerceAtLeast(1f)
                }
                .ambientTouch(
                    fx = fx,
                    shockwaves = shockwaves,
                    time = time,
                    accent = { palette.value.accent },
                    trails = { settings.trails },
                    onEmptyLongPress = {
                        if (homeGesturesEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            settingsOpen = true
                        }
                    },
                    onTwoFingerTap = { at -> if (settings.buddy && homeGesturesEnabled) buddy.summon(at) },
                    onPinch = { pinchIn ->
                        if (homeGesturesEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (pinchIn) drawer.open() else settingsOpen = true
                        }
                    },
                    onEmptyDoubleTap = {
                        if (settings.doubleTapLock && homeGesturesEnabled) systemAction(SystemAction.LOCK)
                    },
                )
                .draggable(
                    state = pagerDragState,
                    orientation = Orientation.Horizontal,
                    enabled = homeGesturesEnabled,
                    onDragStopped = { velocity ->
                        // A hard flick between pages leaves speed lines behind.
                        if (kotlin.math.abs(velocity) > 1500f && settings.trails && pager.value > 0.05f) fx.swoosh(if (velocity > 0f) 1f else -1f, palette.value.accent)
                        pager.settle(velocity, onOpen = ::openSwipeApp)
                    },
                )
                .draggable(
                    state = homeDragState,
                    orientation = Orientation.Vertical,
                    enabled = homeGesturesEnabled,
                    onDragStarted = { at ->
                        homeDrag.mode = 0
                        homeDrag.pullDown = 0f
                        homeDrag.startX = at.x
                    },
                    onDragStopped = { velocity ->
                        when (homeDrag.mode) {
                            1 -> drawer.settle(velocity)
                            2 -> if (homeDrag.pullDown > pullThresholdPx || velocity > 1800f) {
                                if (settings.controlCenter && settings.splitPullDown && homeDrag.startX > pager.widthPx / 2f) {
                                    // Split: the right half pulls down the control center, like the system's quick settings.
                                    controlOpen = true
                                    deviceStatus.refresh()
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                } else if (settings.notificationCenter) {
                                    notifOpen = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                } else {
                                    SystemActions.expandNotifications(context)
                                }
                            }
                        }
                        homeDrag.mode = 0
                        homeDrag.pullDown = 0f
                    },
                ),
        ) {
            DynamicBackground(palette, tilt, motes = settings.motes)
            val overlays = remember(settings.screenFx, settings.screenFx2) {
                listOf(settings.screenFx, settings.screenFx2).filter { it != ScreenFx.NONE }.distinct()
            }
            if (!settings.overlayFront) overlays.forEach { ScreenOverlay(it, palette, material, front = false) }
            val notificationSky = settings.weatherFx && settings.weatherSource == WeatherSource.NOTIFICATIONS
            if (settings.notificationFx || notificationSky) {
                NotificationWeather(notifications.values.sum(), palette, material, sky = notificationSky, pool = settings.notificationFx)
            }
            WeatherSkin(skyNow)

            // Home and Drip share one layer, so both recede and blur together behind the drawer
            // and drift together against the tilt.
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val p = drawer.value.coerceIn(0f, 1f)
                    val t = tilt.value
                    translationX = -t.x * 6.dp.toPx()
                    translationY = -t.y * 6.dp.toPx() - p * 48.dp.toPx()
                    // On the real beat, the whole home screen gives a tiny pulse.
                    time.value
                    val pulse = beat?.level()?.let { 1f + 0.012f * it } ?: 1f
                    val s = (1f - 0.07f * p) * pulse
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.85f * p
                    // OS panels (control center, switcher, notifications, hub) frost the home screen too.
                    val blur = 24.dp.toPx() * maxOf(p, osVeil.value)
                    renderEffect = if (blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
                },
            ) {
                HomeLayer(
                    pages = pages,
                    dock = dock,
                    settings = settings,
                    palette = palette,
                    pager = pager,
                    swipeApp = swipeApp,
                    isDefault = isDefault,
                    showSwipeHint = showSwipeHint,
                    appear = { intro.value },
                    onLaunch = ::launchApp,
                    onLongPress = { app, bounds, page -> quick = QuickTarget(app, bounds, page) },
                    onSetDefault = setAsDefault,
                    onOpenDrawer = { drawer.open() },
                    onTimeTap = { SystemActions.openAlarms(context) },
                    onDateTap = { SystemActions.openCalendar(context) },
                    onDockPositioned = { dockCoords[0] = it },
                    nowPlaying = nowPlaying?.takeIf { settings.vibeFromSong },
                    weather = weather,
                    widgets = { HostedWidgets(widgetHost) },
                    focusEndsAt = if (focusOn) focusUntil else 0L,
                    focusMelted = melted.size,
                    onFocusTap = { toast("Hold the puddle to end focus early") },
                    onEndFocus = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        vm.setFocus(null)
                        toast("Focus over. Everything's solid again")
                    },
                )
                if (settings.buddy && !drawerVisible) {
                    val sleepy = {
                        val b = battery.value
                        val night = hour < 6 || hour > 22
                        night || (b.percent in 0..14 && !b.charging) || (life.quiet && life.enabled)
                    }
                    crew.forEachIndexed { i, slot ->
                        if (slot != null) key(i, slot.first) {
                            val (species, art) = slot
                            DripBuddy(
                                state = life.states[i],
                                dock = { dockCoords[0] },
                                sleepy = sleepy,
                                charging = { battery.value.charging },
                                accent = { palette.value.accent },
                                look = {
                                    val j = life.journal
                                    BuddyLook(
                                        species = species,
                                        art = art,
                                        unread = if (settings.notificationFx) notifications.values.sum() else 0,
                                        battery = battery.value.percent,
                                        night = hour < 6 || hour >= 20,
                                        playing = nowPlaying?.playing == true,
                                        hour = hour.toInt(),
                                        sky = skyNow?.sky,
                                        tempC = skyNow?.tempC,
                                        streak = j.streak,
                                        idleMin = life.awayMinutes,
                                        stage = if (i == 0 && settings.buddyLife) j.stage else 1,
                                        shiny = i == 0 && settings.buddyLife && life.shinyToday,
                                        fit = if (i == 0 && settings.buddyLife) j.worn else null,
                                    )
                                },
                                dancing = { nowPlaying?.playing == true || beat?.hearing == true },
                                beat = beat?.let { b -> { b.level() } },
                                life = life,
                                index = i,
                                platforms = platforms,
                                freedom = { settings.freedom },
                                onOpenHouse = {
                                    if (settings.buddyLife) {
                                        life.houseFor = i
                                        life.houseOpen = true
                                    } else {
                                        toast("Turn on Buddy life in settings to open the Buddy House")
                                    }
                                },
                            )
                        }
                    }
                    if (settings.buddyLife) BuddyMoments(life)
                }
            }

            if (!settings.overlayFront) overlays.forEach { ScreenOverlay(it, palette, material, front = true) }

            // Low battery: the metal dulls under a gray film until you plug in.
            val dull = settings.phoneReactions && battery.value.percent in 0..15 && !battery.value.charging
            if (dull) Spacer(Modifier.fillMaxSize().background(Color(0xFF3A3A3A).copy(alpha = 0.22f)))

            if (drawerVisible) {
                AppDrawer(
                    apps = apps,
                    drawer = drawer,
                    settings = settings,
                    palette = palette,
                    onLaunch = ::launchApp,
                    onLongPress = { app, bounds -> quick = QuickTarget(app, bounds, null) },
                    onOpenSettings = { settingsOpen = true },
                    onLayoutChange = { vm.updateSettings(settings.copy(drawerLayout = it)) },
                )
            }

            // "Over everything": every overlay sits on top of the icons and the drawer.
            if (settings.overlayFront) overlays.forEach { ScreenOverlay(it, palette, material, front = null) }

            QuickActionsOverlay(
                target = quick,
                isPinned = { target ->
                    val page = target.page ?: pager.current
                    pages.getOrNull(page)?.any { it.key == target.app.key } == true
                },
                isDocked = { app -> dock.any { it.key == app.key } },
                isSwipeApp = { app -> swipeApp?.key == app.key },
                canMove = pages.size > 1,
                isFocusApp = { app -> app.key in focusApps },
                onAction = { action, target ->
                    quick = null
                    val app = target.app
                    // From the drawer or dock, Pin means "on the page I came from".
                    val page = target.page ?: pager.current
                    val message = when (action) {
                        QuickAction.OPEN -> { launchApp(app, target.bounds, force = true); null }
                        QuickAction.PIN -> vm.togglePin(app, page) ?: if (page == 0) null else "Pinned to Layer $page"
                        QuickAction.UNPIN -> vm.togglePin(app, page)
                        QuickAction.MOVE -> vm.moveToPage(app, page, (page + 1) % pages.size.coerceAtLeast(1))
                        QuickAction.SWIPE -> { vm.setSwipeApp(app); "Swipe left on the home screen to open ${app.label}" }
                        QuickAction.SWIPE_OFF -> { vm.setSwipeApp(null); null }
                        QuickAction.DOCK, QuickAction.UNDOCK -> vm.toggleDock(app)
                        QuickAction.INFO -> { SystemActions.appInfo(context, view, app, target.bounds); null }
                        QuickAction.UNINSTALL -> { SystemActions.uninstall(context, app); null }
                        QuickAction.STYLE -> { styleTarget = app; null }
                        QuickAction.FOCUS -> {
                            vm.toggleFocusApp(app)
                            if (focusOn) "${app.label} melted into the focus puddle" else "${app.label} will melt into the puddle when you start focus"
                        }
                        QuickAction.UNFOCUS -> { vm.toggleFocusApp(app); "${app.label} stays solid during focus" }
                    }
                    message?.let(::toast)
                },
                onShortcut = { item, bounds ->
                    quick = null
                    if (!SystemActions.startShortcut(context, view, item.info, bounds)) toast("Couldn't open shortcut")
                },
                onDismiss = { quick = null },
            )

            AppStylePicker(
                app = styleTarget,
                current = styleTarget?.let { appMaterials[it.key] },
                onPick = { app, m ->
                    vm.setAppMaterial(app, m)
                    styleTarget = null
                },
                onDismiss = { styleTarget = null },
            )

            SettingsSheet(
                open = settingsOpen,
                settings = settings,
                isDefault = isDefault,
                accent = palette.value.accent,
                onChange = vm::updateSettings,
                onSetDefault = setAsDefault,
                onDismiss = { settingsOpen = false },
                notificationAccess = notificationAccess,
                swipeApp = swipeApp,
                onClearSwipeApp = { vm.setSwipeApp(null) },
                vips = vips,
                onVipsChange = vm::setVips,
                focusUntil = if (focusOn) focusUntil else 0L,
                focusCount = focusApps.size,
                onFocus = { minutes ->
                    vm.setFocus(minutes)
                    if (minutes != null) settingsOpen = false
                },
                weatherCity = weatherCity,
                weatherNow = weather,
                onWeatherCity = { c ->
                    weatherRepo.city = c
                    weatherCity = weatherRepo.city
                },
                onUseLocation = {
                    if (weatherRepo.hasLocationPermission()) {
                        weatherRepo.city = ""
                        weatherCity = ""
                        locationGranted = true
                    } else {
                        locationRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                customTapSet = customTapSet,
                onPickTapSound = { runCatching { tapSoundPicker.launch(arrayOf("audio/*")) }.onFailure { toast("No file picker on this phone") } },
                onClearTapSound = {
                    sounds.clearCustomTap()
                    customTapSet = false
                },
                onSaveChime = {
                    sounds.start()
                    val uri = sounds.saveChime()
                    toast(if (uri != null) "Saved \"Aether chime\" to Notifications. Pick it in Sound settings" else "Saving sounds needs Android 10 or newer")
                },
                widgets = widgetHost.ids.map { id -> id to (widgetHost.info(id)?.let { widgetHost.label(it) } ?: "Widget") },
                onAddWidget = { widgetPicker = true },
                onRemoveWidget = widgetHost::remove,
                onMoveWidget = widgetHost::move,
                onLiveWallpaper = { if (!SystemActions.setLiveWallpaper(context)) toast("This phone has no live wallpaper picker") },
                onLookAction = ::lookAction,
                onOpenOs = {
                    settingsOpen = false
                    hubOpen = true
                },
                onShareCard = ::shareLook,
                onScanPicture = {
                    runCatching { scanPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .onFailure { toast("No photo picker on this phone") }
                },
                onImportText = { Inbox.incoming.value = it },
                onKeyboard = {
                    settingsOpen = false
                    keyboardOpen = true
                },
                onPower = {
                    settingsOpen = false
                    powerOpen = true
                },
                onCustomizeControls = {
                    settingsOpen = false
                    controlOpen = true
                    controlEditing = true
                    deviceStatus.refresh()
                },
            )

            KeyboardStudioPage(
                open = keyboardOpen,
                settings = settings,
                accent = palette.value.accent,
                onDismiss = { keyboardOpen = false },
            )

            BuddyHouse(
                open = life.houseOpen,
                life = life,
                species = settings.buddySpecies,
                art = settings.buddyArt,
                personality = settings.personality,
                accent = palette.value.accent,
                habitLabel = remember(life.houseOpen, hour) {
                    life.habit(hour.toInt(), dock.map { it.key }.toSet())?.let { key -> apps.firstOrNull { it.key == key }?.label }
                },
                onDismiss = { life.houseOpen = false },
                onToast = ::toast,
                extra = {
                    FriendsPanel(
                        life = life,
                        accent = palette.value.accent,
                        onInvite = ::inviteBuddy,
                        onGift = { code ->
                            runCatching {
                                Share.sendText(context, "A gift for your Aether buddy: ${Social.link(code)}\nOr paste $code in Aether's settings.", "Send the gift")
                            }.onFailure { toast("Couldn't share the gift") }
                        },
                        onToast = ::toast,
                    )
                },
            )

            ImportSheet(
                found = importing,
                settings = settings,
                life = life,
                accent = palette.value.accent,
                onApply = vm::updateSettings,
                onDismiss = { importing = null },
                onToast = ::toast,
            )

            WidgetPicker(
                open = widgetPicker,
                host = widgetHost,
                accent = palette.value.accent,
                onPick = { widgetStep(widgetHost.begin(it)) },
                onDismiss = { widgetPicker = false },
            )

            NotificationPanel(
                open = notifOpen,
                cards = notifCards,
                skin = cardSkinFor(settings.cardSkin, settings.theme),
                accent = palette.value.accent,
                hasAccess = notificationAccess,
                appFor = { pkg -> appsByPackage[pkg] },
                onOpenCard = { card, at ->
                    fx.burst(at, palette.value.accent, 0.8f, poke = false)
                    if (NotificationCenter.open(context, card)) notifOpen = false else toast("This one can't be opened from here")
                },
                onDismissCard = { card, at ->
                    fx.burst(at, palette.value.accent, 1f, poke = false)
                    NotificationCenter.dismiss(card)
                },
                onArrive = { at -> fx.burst(at, palette.value.accent, 0.6f, poke = false) },
                onClearAll = {
                    NotificationCenter.clearAll()
                    fx.edgeBursts(palette.value.accent, settings.touchFx, 6)
                },
                controlsLabel = if (settings.controlCenter) "Controls" else "Quick settings",
                onControls = {
                    notifOpen = false
                    if (settings.controlCenter) {
                        controlOpen = true
                        deviceStatus.refresh()
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    } else if (!OsControls.expandQuickSettings(context)) {
                        toast("This phone won't let apps open quick settings")
                    }
                },
                onGrantAccess = { NotificationCounts.openAccessSettings(context) },
                onClose = { notifOpen = false },
                style = settings.cardLook,
            )

            ControlCenter(
                open = controlOpen,
                status = deviceStatus.value,
                battery = battery.value,
                nowPlaying = nowPlaying,
                systemActions = systemActionsOn,
                accent = palette.value.accent,
                sky = palette.value,
                onTile = ::osTile,
                onBrightness = { if (OsControls.setBrightness(context, it)) deviceStatus.refresh() },
                onBrightnessLocked = {
                    toast("Allow \"Modify system settings\" so Aether can set brightness")
                    OsControls.openWriteSettings(context)
                },
                onAutoBrightness = {
                    OsControls.setAutoBrightness(context, !deviceStatus.value.autoBrightness)
                    deviceStatus.refresh()
                },
                onVolume = { stream, level ->
                    OsControls.setVolume(context, stream, level)
                    deviceStatus.refresh()
                },
                onMedia = {
                    OsControls.media(context, it)
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                },
                onOpenSong = {
                    val open = nowPlaying?.open
                    if (open != null && runCatching { open.send() }.isSuccess) controlOpen = false
                },
                onButton = { b ->
                    controlOpen = false
                    controlEditing = false
                    when (b) {
                        OsButton.RECENTS -> switcherOpen = true
                        OsButton.SYSTEM -> if (!OsControls.expandQuickSettings(context)) toast("This phone won't let apps open quick settings")
                        OsButton.HUB -> hubOpen = true
                        OsButton.SETTINGS -> settingsOpen = true
                    }
                },
                onClose = {
                    controlOpen = false
                    controlEditing = false
                },
                look = settings.controlLook,
                onLook = { vm.updateSettings(vm.settings.value.copy(controlLook = it)) },
                editing = controlEditing,
                onEditing = { controlEditing = it },
            )

            AppSwitcher(
                open = switcherOpen,
                recents = recents,
                accent = palette.value.accent,
                usageAccess = usageAccess,
                onOpen = { app, bounds ->
                    switcherOpen = false
                    launchApp(app, bounds)
                },
                onForget = { app, at ->
                    if (at != null) fx.burst(at, app?.accent ?: palette.value.accent, 1f, poke = false)
                    if (app == null) fx.edgeBursts(palette.value.accent, settings.touchFx, 6)
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    vm.forgetRecent(app?.key)
                },
                onSystemRecents = { systemAction(SystemAction.RECENTS) },
                onUsageAccess = { OsControls.openUsageAccess(context) },
                onClose = { switcherOpen = false },
            )

            SystemHub(
                open = hubOpen,
                settings = settings,
                access = remember(accessTick, isDefault, notificationAccess, systemActionsOn, usageAccess, deviceStatus.value.dndAccess, deviceStatus.value.canWriteSettings) {
                    mapOf(
                        OsAccess.HOME to isDefault,
                        OsAccess.NOTIFICATIONS to notificationAccess,
                        OsAccess.USAGE to usageAccess,
                        OsAccess.DND to deviceStatus.value.dndAccess,
                        OsAccess.WRITE_SETTINGS to deviceStatus.value.canWriteSettings,
                        OsAccess.SYSTEM_ACTIONS to systemActionsOn,
                    )
                },
                appCount = apps.size,
                accent = palette.value.accent,
                onChange = vm::updateSettings,
                onGrant = ::grantAccess,
                onReplayBoot = {
                    hubOpen = false
                    booting = true
                },
                onAndroidSettings = { OsControls.openSettings(context) },
                onClose = { hubOpen = false },
                onPower = { powerOpen = true },
            )

            PowerPage(
                open = powerOpen,
                apps = apps,
                worldColor = worldColor,
                accent = palette.value.accent,
                onDismiss = {
                    powerOpen = false
                    deviceStatus.refresh()
                },
            )

            // Aether's status bar rides on top of everything but the boot screen.
            if (barHeight != null) {
                val b = battery.value
                AetherStatusBar(
                    status = deviceStatus.value,
                    battery = b,
                    alertApps = remember(notifCards, appsByPackage) { notifCards.map { it.packageName }.distinct().mapNotNull { appsByPackage[it] } },
                    alertCount = notifCards.size,
                    island = when {
                        nowPlaying?.playing == true -> Island.Song(nowPlaying!!.title, nowPlaying?.color, true)
                        focusOn -> Island.Focus(((focusUntil - System.currentTimeMillis()) / 60_000L + 1).toInt().coerceAtLeast(1))
                        b.charging && b.percent in 0..99 -> Island.Charging(b.percent)
                        else -> null
                    },
                    accent = palette.value.accent,
                    height = barHeight,
                    onLeft = {
                        controlOpen = false
                        switcherOpen = false
                        if (settings.notificationCenter) notifOpen = !notifOpen else SystemActions.expandNotifications(context)
                    },
                    onRight = {
                        notifOpen = false
                        switcherOpen = false
                        if (settings.controlCenter) {
                            controlOpen = !controlOpen
                            deviceStatus.refresh()
                        } else {
                            OsControls.expandQuickSettings(context)
                        }
                    },
                    onLongPress = {
                        if (settings.appSwitcher) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            notifOpen = false
                            controlOpen = false
                            switcherOpen = true
                        }
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            AccessDisclosure(
                open = accessAsk != null,
                accent = palette.value.accent,
                onAllow = {
                    accessAsk = null
                    if (!OsControls.openAccessibility(context)) toast("Couldn't open accessibility settings")
                },
                onDismiss = { accessAsk = null },
            )

            // After a crash: what broke, with Copy and Share, and a way out of a crash loop.
            CrashNotice(
                accent = palette.value.accent,
                onResetLook = { vm.updateSettings(com.aether.launcher.data.Preset.entries.first().applyTo(vm.settings.value)) },
                modifier = Modifier.align(Alignment.TopCenter).osStatusBarPadding(),
            )

            TouchFxLayer(fx)

            if (booting) {
                BootIntro(palette.value.accent) { booting = false }
            }
        }
    }
}
