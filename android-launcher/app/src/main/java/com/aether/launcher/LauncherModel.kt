package com.aether.launcher

import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Vip
import com.aether.launcher.system.PhoneEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** What the launcher UI needs from its state holder; lets tests drive the real screen with fake apps. */
interface LauncherModel {
    val apps: StateFlow<List<AppInfo>>

    /** Apps pinned to each home page: [0] is the main page with the clock, then the layers to its left. */
    val pages: StateFlow<List<List<AppInfo>>>
    val dock: StateFlow<List<AppInfo>>
    val settings: StateFlow<LauncherSettings>
    val isDefaultLauncher: StateFlow<Boolean>
    val showSwipeHint: StateFlow<Boolean>

    /** The app a swipe to the left opens, if one is chosen. */
    val swipeApp: StateFlow<AppInfo?>

    /** Waiting notifications per package name. Empty without notification access. */
    val notifications: StateFlow<Map<String, Int>>
    val notificationAccess: StateFlow<Boolean>

    /** Emits when Home is pressed while the launcher is already in front. */
    val homePresses: SharedFlow<Unit>

    /** Returns a message to show the user, or null on success. */
    fun togglePin(app: AppInfo, page: Int): String?

    /** Moves an app from one home page to another. Returns a message, or null on success. */
    fun moveToPage(app: AppInfo, from: Int, to: Int): String?

    /** Returns a message to show the user, or null on success. */
    fun toggleDock(app: AppInfo): String?
    fun setSwipeApp(app: AppInfo?)
    fun updateSettings(settings: LauncherSettings)
    fun onResumed()
    fun onDrawerOpened()

    /** True once, on first launch, so the screen can offer to become the home screen right away. */
    fun shouldAskForHome(): Boolean

    /** Per-app material overrides, by app key. */
    val appMaterials: StateFlow<Map<String, IconMaterial>> get() = NoMaterials

    /** Gives one app its own material, or clears it with null. */
    fun setAppMaterial(app: AppInfo, material: IconMaterial?) = Unit

    /** Use-shine by app key: above 0 a well-loved app gleams, below 0 a forgotten one tarnishes. */
    val shine: StateFlow<Map<String, Float>> get() = NoShine

    /** Counts a launch for use-shine. */
    fun onAppLaunched(app: AppInfo) = Unit

    /** Apps installed and removed while the launcher runs. */
    val packageEvents: SharedFlow<PhoneEvent> get() = NoEvents

    val vips: StateFlow<List<Vip>> get() = NoVips
    fun setVips(list: List<Vip>) = Unit

    /** Apps that melt into the focus puddle during focus. */
    val focusApps: StateFlow<Set<String>> get() = NoFocusApps
    fun toggleFocusApp(app: AppInfo) = Unit

    /** When focus ends (wall-clock millis), 0 when it's off. */
    val focusUntil: StateFlow<Long> get() = NoFocusUntil

    /** Starts focus for [minutes], or ends it with null. */
    fun setFocus(minutes: Int?) = Unit

    /** Recently opened apps for the app switcher, newest first. */
    val recents: StateFlow<List<RecentApp>> get() = NoRecents

    /** Takes one app out of the switcher (until it's opened again), or every app with null. */
    fun forgetRecent(key: String?) = Unit

    /** When each package was last in front, from usage access, so apps opened elsewhere show too. */
    fun addSystemRecents(byPackage: Map<String, Long>) = Unit
}

/** An app in the switcher and when it was last opened. */
data class RecentApp(val app: AppInfo, val lastMillis: Long)

private val NoMaterials = MutableStateFlow<Map<String, IconMaterial>>(emptyMap())
private val NoShine = MutableStateFlow<Map<String, Float>>(emptyMap())
private val NoEvents = MutableSharedFlow<PhoneEvent>()
private val NoVips = MutableStateFlow<List<Vip>>(emptyList())
private val NoFocusApps = MutableStateFlow<Set<String>>(emptySet())
private val NoFocusUntil = MutableStateFlow(0L)
private val NoRecents = MutableStateFlow<List<RecentApp>>(emptyList())
