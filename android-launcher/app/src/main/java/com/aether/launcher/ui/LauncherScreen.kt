package com.aether.launcher.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

import com.aether.launcher.system.Haptics
import com.aether.launcher.ui.fx.LocalBadges
import com.aether.launcher.ui.fx.NotificationWeather
import com.aether.launcher.ui.fx.ScreenOverlay
import com.aether.launcher.ui.home.HomePager
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.textFamily
import kotlinx.coroutines.flow.drop
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aether.launcher.LauncherModel
import com.aether.launcher.data.AppInfo
import com.aether.launcher.system.SystemActions
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.ui.buddy.DripBuddy
import com.aether.launcher.ui.buddy.rememberBuddyState
import com.aether.launcher.ui.drawer.AppDrawer
import com.aether.launcher.ui.drawer.DrawerController
import com.aether.launcher.ui.fx.DynamicBackground
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.fx.ambientTouch
import com.aether.launcher.ui.home.HomeLayer
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalShockwaves
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.motion.ShockwaveField
import com.aether.launcher.ui.motion.rememberAnimationTime
import com.aether.launcher.ui.motion.rememberTilt
import com.aether.launcher.ui.overlay.QuickAction
import com.aether.launcher.ui.overlay.QuickActionsOverlay
import com.aether.launcher.ui.overlay.QuickTarget
import com.aether.launcher.ui.overlay.SettingsSheet
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.rememberAnimatedPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Which way the current home-screen drag turned out to go. */
private class HomeDrag {
    var mode = 0 // 0 undecided, 1 drawer, 2 pull-down
    var pullDown = 0f
}

/**
 * Layers, bottom to top: animated sky, home (clock, pinned apps, dock), app drawer,
 * long-press menu, settings sheet, touch-effects overlay.
 */
@Composable
fun LauncherScreen(vm: LauncherModel) {
    val apps by vm.apps.collectAsStateWithLifecycle()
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
    val textFamily = remember(settings.textFont) { textFamily(settings.textFont) }
    val haptics = remember { Haptics(context) }
    val fx = remember { TouchFxState(density.density) }
    SideEffect {
        fx.style = settings.touchFx
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = settings.crits
        fx.onBurst = if (settings.richHaptics) haptics::tap else null
    }
    val shockwaves = remember { ShockwaveField() }
    val tilt = rememberTilt(settings.parallax)
    val hour by produceState(currentHour()) {
        while (true) {
            delay(30_000)
            value = currentHour()
        }
    }
    val palette = rememberAnimatedPalette(paletteFor(settings.theme, hour))
    val battery = rememberBattery()
    val buddy = rememberBuddyState()
    val dockCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val drawer = remember { DrawerController(scope) }
    val pager = remember { HomePager(scope) }
    SideEffect { pager.layers = (pages.size - 1).coerceAtLeast(0) }
    var quick by remember { mutableStateOf<QuickTarget?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    val intro = remember { Animatable(0f) }
    val homeDrag = remember { HomeDrag() }
    val homeGesturesEnabled by remember { derivedStateOf { !drawer.isOpen && quick == null && !settingsOpen } }
    val drawerVisible by remember { derivedStateOf { drawer.isOpen || drawer.value > 0.001f } }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun launchApp(app: AppInfo, bounds: Rect?) {
        if (!SystemActions.launch(context, view, app, bounds)) toast("Couldn't open ${app.label}")
    }

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.onResumed()
    }
    val setAsDefault: () -> Unit = {
        if (isDefault) {
            SystemActions.openHomeSettings(context)
        } else {
            runCatching { roleRequest.launch(SystemActions.homeRoleIntent(context)) }
                .onFailure { SystemActions.openHomeSettings(context) }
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
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        drawer.snapClosed()
        quick = null
        settingsOpen = false
    }

    LaunchedEffect(vm) {
        vm.homePresses.collect {
            if (quick != null || settingsOpen || drawer.isOpen || drawer.value > 0.01f) {
                quick = null
                settingsOpen = false
                drawer.close()
            } else if (pager.current != 0 || pager.value != 0f) {
                // Home from a layer goes back to the main page first.
                pager.animateTo(0)
            } else {
                val origin = Offset(view.width / 2f, view.height.toFloat())
                shockwaves.emit(origin, time.value, 1.3f)
                fx.wave(origin, palette.value.accent)
                buddy.startle()
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
        }
    }
    LaunchedEffect(drawer) {
        snapshotFlow { drawer.isOpen }.collect { if (it) vm.onDrawerOpened() }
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

    val homeDragState = rememberDraggableState { delta ->
        if (homeDrag.mode == 0) homeDrag.mode = if (delta < 0f) 1 else 2
        if (homeDrag.mode == 1) drawer.dragBy(delta) else homeDrag.pullDown += delta
    }
    val pullThresholdPx = with(density) { 72.dp.toPx() }

    val pagerDragState = rememberDraggableState { pager.dragBy(it) }

    CompositionLocalProvider(
        LocalAnimTime provides time,
        LocalTouchFx provides fx,
        LocalShockwaves provides shockwaves,
        LocalTilt provides tilt,
        LocalIconLook provides look,
        LocalTextFamily provides textFamily,
        LocalBadges provides (if (settings.notificationFx) notifications else emptyMap()),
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
                )
                .draggable(
                    state = pagerDragState,
                    orientation = Orientation.Horizontal,
                    enabled = homeGesturesEnabled,
                    onDragStopped = { velocity -> pager.settle(velocity, onOpen = ::openSwipeApp) },
                )
                .draggable(
                    state = homeDragState,
                    orientation = Orientation.Vertical,
                    enabled = homeGesturesEnabled,
                    onDragStarted = {
                        homeDrag.mode = 0
                        homeDrag.pullDown = 0f
                    },
                    onDragStopped = { velocity ->
                        when (homeDrag.mode) {
                            1 -> drawer.settle(velocity)
                            2 -> if (homeDrag.pullDown > pullThresholdPx || velocity > 1800f) {
                                SystemActions.expandNotifications(context)
                            }
                        }
                        homeDrag.mode = 0
                        homeDrag.pullDown = 0f
                    },
                ),
        ) {
            DynamicBackground(palette, tilt)
            ScreenOverlay(settings.screenFx, palette, material, front = false)
            if (settings.notificationFx) NotificationWeather(notifications.values.sum(), palette, material)

            // Home and Drip share one layer, so both recede and blur together behind the drawer
            // and drift together against the tilt.
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val p = drawer.value.coerceIn(0f, 1f)
                    val t = tilt.value
                    translationX = -t.x * 6.dp.toPx()
                    translationY = -t.y * 6.dp.toPx() - p * 48.dp.toPx()
                    val s = 1f - 0.07f * p
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.85f * p
                    val blur = 24.dp.toPx() * p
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
                )
                if (settings.buddy && !drawerVisible) {
                    DripBuddy(
                        state = buddy,
                        dock = { dockCoords[0] },
                        sleepy = {
                            val b = battery.value
                            val night = hour < 6 || hour > 22
                            night || (b.percent in 0..14 && !b.charging)
                        },
                        charging = { battery.value.charging },
                        accent = { palette.value.accent },
                    )
                }
            }

            ScreenOverlay(settings.screenFx, palette, material, front = true)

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

            QuickActionsOverlay(
                target = quick,
                isPinned = { target ->
                    val page = target.page ?: pager.current
                    pages.getOrNull(page)?.any { it.key == target.app.key } == true
                },
                isDocked = { app -> dock.any { it.key == app.key } },
                isSwipeApp = { app -> swipeApp?.key == app.key },
                canMove = pages.size > 1,
                onAction = { action, target ->
                    quick = null
                    val app = target.app
                    // From the drawer or dock, Pin means "on the page I came from".
                    val page = target.page ?: pager.current
                    val message = when (action) {
                        QuickAction.OPEN -> { launchApp(app, target.bounds); null }
                        QuickAction.PIN -> vm.togglePin(app, page) ?: if (page == 0) null else "Pinned to Layer $page"
                        QuickAction.UNPIN -> vm.togglePin(app, page)
                        QuickAction.MOVE -> vm.moveToPage(app, page, (page + 1) % pages.size.coerceAtLeast(1))
                        QuickAction.SWIPE -> { vm.setSwipeApp(app); "Swipe left on the home screen to open ${app.label}" }
                        QuickAction.SWIPE_OFF -> { vm.setSwipeApp(null); null }
                        QuickAction.DOCK, QuickAction.UNDOCK -> vm.toggleDock(app)
                        QuickAction.INFO -> { SystemActions.appInfo(context, view, app, target.bounds); null }
                        QuickAction.UNINSTALL -> { SystemActions.uninstall(context, app); null }
                    }
                    message?.let(::toast)
                },
                onShortcut = { item, bounds ->
                    quick = null
                    if (!SystemActions.startShortcut(context, view, item.info, bounds)) toast("Couldn't open shortcut")
                },
                onDismiss = { quick = null },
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
            )

            TouchFxLayer(fx)
        }
    }
}
