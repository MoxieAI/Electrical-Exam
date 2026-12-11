package com.aether.launcher.system

import android.app.KeyguardManager
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Effects over other apps: a see-through layer over the whole screen that never takes a
 * touch. Tap a button in any app and your tap effect bursts on it; hold one for a bigger
 * burst; scroll a list and a streak runs the way you swiped.
 *
 * Android doesn't tell anyone where your finger lands in another app, so this goes by the
 * accessibility events for clicks and scrolls and the place on screen of the thing that was
 * clicked or scrolled. It never reads what that thing says, and keeps nothing. It stays quiet
 * on the lock screen (so a PIN pad gives nothing away), in password fields, on keyboards, and
 * in Aether itself, which draws its own.
 */
internal class AppFxOverlay(private val service: AetherAccessService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private val keyguard = service.getSystemService(KeyguardManager::class.java)
    private val density = service.resources.displayMetrics.density
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var view: ComposeView? = null
    private var fx: TouchFxState? = null
    private var settings = LauncherSettings()
    private val bounds = Rect()
    private val origin = IntArray(2)
    private var lastStreak = 0L

    val showing get() = view != null

    /** Shows the layer (or just picks up new settings if it's already up). */
    fun show(s: LauncherSettings) {
        settings = s
        val state = fx ?: TouchFxState(density).also { fx = it }
        state.style = if (s.touchFx == TouchFx.NONE) TouchFx.RIPPLE else s.touchFx
        val m = IconLook.from(s).material ?: Materials.LiquidChrome
        state.metal = Triple(m.light, m.mid, m.dark)
        state.crits = false
        state.pack = s.clickPack
        state.trailFx = if (s.trailFx == TrailFx.OFF) TrailFx.MATCH else s.trailFx
        state.energy = 0.55f + s.mood * 0.5f
        if (view != null) return
        val v = ComposeView(service).apply {
            setViewTreeLifecycleOwner(service as LifecycleOwner)
            setViewTreeSavedStateRegistryOwner(service as SavedStateRegistryOwner)
            // Only the effects layer: it runs frames while something is flying and sleeps otherwise.
            setContent { TouchFxLayer(state) }
        }
        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = "Aether effects"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (runCatching { wm?.addView(v, params) }.isSuccess && wm != null) view = v
    }

    fun hide() {
        view?.let { v -> runCatching { wm?.removeViewImmediate(v) } }
        view = null
        fx = null
    }

    fun destroy() {
        hide()
        scope.cancel()
    }

    fun onEvent(e: AccessibilityEvent) {
        val state = fx ?: return
        val v = view ?: return
        if (!wanted(e)) return
        val node = e.source ?: return
        node.getBoundsInScreen(bounds)
        if (node.isPassword || bounds.isEmpty) return
        v.getLocationOnScreen(origin)
        val c = Offset(bounds.exactCenterX() - origin[0], bounds.exactCenterY() - origin[1])
        val color = paletteFor(settings.theme, currentHour()).accent
        when (e.eventType) {
            AccessibilityEvent.TYPE_VIEW_CLICKED -> state.burst(c, color, 0.8f, poke = false)
            AccessibilityEvent.TYPE_VIEW_LONG_CLICKED -> state.burst(c, color, 1.4f, poke = false)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> streak(state, c, e, color)
            else -> Unit
        }
    }

    /** Not on the lock screen, not in password fields, not on a keyboard, not in Aether. */
    private fun wanted(e: AccessibilityEvent): Boolean {
        if (keyguard?.isKeyguardLocked == true || e.isPassword) return false
        val pkg = e.packageName?.toString() ?: return false
        if (pkg == service.packageName) return false
        val ime = Settings.Secure.getString(service.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        return pkg != ime
    }

    /** A streak through the middle of what scrolled, the way the finger went, a few times a second at most. */
    private fun streak(state: TouchFxState, c: Offset, e: AccessibilityEvent, color: androidx.compose.ui.graphics.Color) {
        val now = SystemClock.uptimeMillis()
        if (now - lastStreak < 160L) return
        lastStreak = now
        val dx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) e.scrollDeltaX.toFloat() else 0f
        val dy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) e.scrollDeltaY.toFloat() else 1f
        // Content scrolls down when the finger goes up, so the streak runs against the scroll.
        val dir = when {
            abs(dx) > abs(dy) -> Offset(if (dx > 0f) -1f else 1f, 0f)
            else -> Offset(0f, if (dy >= 0f) -1f else 1f)
        }
        val len = 70f * density
        scope.launch {
            for (i in 0..7) {
                state.trail(c - dir * len + dir * (len * 2f * i / 7f), color)
                delay(16)
            }
            state.lift()
        }
    }
}
