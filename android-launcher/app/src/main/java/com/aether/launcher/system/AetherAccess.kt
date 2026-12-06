package com.aether.launcher.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Aether's optional system actions: lock the screen, take a screenshot, the power menu and
 * the system's own recents. Android only gives these to an accessibility service that the
 * user switches on themselves. This one reads nothing on the screen and watches no events;
 * it only presses those buttons when you ask from Aether.
 */
class AetherAccessService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance?.get() === this) instance = null
        super.onDestroy()
    }

    companion object {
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
