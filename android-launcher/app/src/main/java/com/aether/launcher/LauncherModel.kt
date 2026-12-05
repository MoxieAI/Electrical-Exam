package com.aether.launcher

import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.LauncherSettings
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
}
