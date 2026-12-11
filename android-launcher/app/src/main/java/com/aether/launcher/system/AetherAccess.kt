package com.aether.launcher.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.core.content.ContextCompat
import androidx.savedstate.SavedStateRegistryOwner
import com.aether.launcher.LockActivity
import com.aether.launcher.data.Prefs
import java.lang.ref.WeakReference

/**
 * Aether's optional system service, which the user switches on themselves in accessibility
 * settings. It does two things:
 * - presses system buttons when you ask from Aether: lock the screen, take a screenshot, the
 *   power menu and the system's own recents;
 * - with Effects over other apps on, draws your tap effect over other apps (see [AppFxOverlay]).
 *   Only then does it listen for clicks and scrolls, and from those it only takes where on the
 *   screen the thing you touched is. It never reads text or what you type, and keeps nothing.
 * - with Aether's lock screen on, puts it up over the phone's own lock each time the screen
 *   goes off (see [LockActivity]); Android lets an accessibility service open a screen then.
 * With the effects off it watches no events at all.
 */
class AetherAccessService : AccessibilityService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private var overlay: AppFxOverlay? = null
    private var screenOff: BroadcastReceiver? = null
    private val main = Handler(Looper.getMainLooper())
    private val sync = Runnable { syncOverlay() }

    // Settings are saved a key at a time; catch up once they settle.
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        main.removeCallbacks(sync)
        main.postDelayed(sync, 150L)
    }

    override fun onCreate() {
        super.onCreate()
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = WeakReference(this)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        Prefs.shared(this).registerOnSharedPreferenceChangeListener(prefsListener)
        syncOverlay()
    }

    /** Puts the effects layer up or takes it down to match the setting, and listens only while it's up. */
    private fun syncOverlay() {
        val settings = runCatching { Prefs(this).loadSettings() }.getOrNull() ?: return
        watchScreen(settings.lockScreen)
        if (settings.fxOverApps) {
            val o = overlay ?: AppFxOverlay(this).also { overlay = it }
            o.show(settings)
            listen(o.showing)
        } else {
            overlay?.destroy()
            overlay = null
            listen(false)
        }
    }

    /** While the lock screen is on, the screen going off brings it up, ready for when it comes back on. */
    private fun watchScreen(on: Boolean) {
        if (on == (screenOff != null)) return
        if (on) {
            val r = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_OFF) LockActivity.show(this@AetherAccessService)
                }
            }
            // Screen off is a protected broadcast: only the system can send it.
            if (runCatching { ContextCompat.registerReceiver(this, r, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_EXPORTED) }.isSuccess) {
                screenOff = r
            }
        } else {
            runCatching { unregisterReceiver(screenOff) }
            screenOff = null
        }
    }

    /** True while the lock screen is waiting for the screen to go off. */
    internal val lockWatching: Boolean get() = screenOff != null

    private fun listen(on: Boolean) {
        val info = serviceInfo ?: return
        if (on) {
            info.eventTypes = AccessibilityEvent.TYPE_VIEW_CLICKED or AccessibilityEvent.TYPE_VIEW_LONG_CLICKED or AccessibilityEvent.TYPE_VIEW_SCROLLED
            info.packageNames = null
            info.notificationTimeout = 0L
        } else {
            info.eventTypes = AccessibilityEvent.TYPE_ANNOUNCEMENT
            info.packageNames = arrayOf(NO_PACKAGE)
            info.notificationTimeout = 1000L
        }
        runCatching { serviceInfo = info }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        runCatching { overlay?.onEvent(e) }
    }

    override fun onInterrupt() = Unit

    /** True while the effects layer is up over other apps. */
    internal val effectsShowing: Boolean get() = overlay?.showing == true

    override fun onDestroy() {
        main.removeCallbacks(sync)
        Prefs.shared(this).unregisterOnSharedPreferenceChangeListener(prefsListener)
        overlay?.destroy()
        overlay = null
        watchScreen(false)
        if (instance?.get() === this) instance = null
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    companion object {
        /** A package that doesn't exist: listening to it means listening to nothing. */
        private const val NO_PACKAGE = "com.aether.launcher.none"

        @Volatile
        private var instance: WeakReference<AetherAccessService>? = null

        val running: Boolean get() = instance?.get() != null

        /** True when the user has switched the service on in accessibility settings. */
        fun enabled(context: Context): Boolean {
            if (running) return true
            val me = ComponentName(context, AetherAccessService::class.java).flattenToString()
            val list = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            return list.split(':').any { it.equals(me, ignoreCase = true) }
        }

        fun perform(action: SystemAction): Boolean {
            val s = instance?.get() ?: return false
            if (Build.VERSION.SDK_INT < action.minSdk) return false
            return runCatching { s.performGlobalAction(action.global) }.getOrDefault(false)
        }
    }
}

/**
 * The system buttons Aether can press once its accessibility service is on. Each one carries
 * the Android version it needs ([minSdk]), checked before it is pressed.
 */
@SuppressLint("InlinedApi")
enum class SystemAction(val label: String, val global: Int, val minSdk: Int) {
    LOCK("Lock screen", AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, 28),
    SCREENSHOT("Screenshot", AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, 28),
    POWER("Power menu", AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, 21),
    RECENTS("System recents", AccessibilityService.GLOBAL_ACTION_RECENTS, 16),
    QUICK_SETTINGS("Quick settings", AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, 17),
}
