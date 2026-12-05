package com.aether.launcher

import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.LauncherSettings
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** What the launcher UI needs from its state holder; lets tests drive the real screen with fake apps. */
interface LauncherModel {
    val apps: StateFlow<List<AppInfo>>
    val favorites: StateFlow<List<AppInfo>>
    val dock: StateFlow<List<AppInfo>>
    val settings: StateFlow<LauncherSettings>
    val isDefaultLauncher: StateFlow<Boolean>
    val showSwipeHint: StateFlow<Boolean>

    /** Emits when Home is pressed while the launcher is already in front. */
    val homePresses: SharedFlow<Unit>

    /** Returns a message to show the user, or null on success. */
    fun toggleFavorite(app: AppInfo): String?

    /** Returns a message to show the user, or null on success. */
    fun toggleDock(app: AppInfo): String?
    fun updateSettings(settings: LauncherSettings)
    fun onResumed()
    fun onDrawerOpened()
}
