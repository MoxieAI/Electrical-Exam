package com.aether.launcher.system

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.ShortcutItem
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.roundToInt

/** Everything that talks to the OS: launching, app info, uninstall, shortcuts, home role. */
object SystemActions {

    /** Launches [app], animating the new window out of [bounds] (root coordinates). */
    fun launch(context: Context, view: View, app: AppInfo, bounds: Rect?): Boolean = try {
        launcherApps(context).startMainActivity(
            app.component, app.user, bounds?.toScreenRect(view), revealOptions(view, bounds),
        )
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    } catch (e: IllegalStateException) {
        false
    }

    fun appInfo(context: Context, view: View, app: AppInfo, bounds: Rect?): Boolean = runCatching {
        launcherApps(context).startAppDetailsActivity(
            app.component, app.user, bounds?.toScreenRect(view), revealOptions(view, bounds),
        )
    }.isSuccess

    fun uninstall(context: Context, app: AppInfo): Boolean {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun startShortcut(context: Context, view: View, shortcut: ShortcutInfo, bounds: Rect?): Boolean =
        runCatching {
            launcherApps(context).startShortcut(shortcut, bounds?.toScreenRect(view), revealOptions(view, bounds))
        }.isSuccess

    /**
     * App shortcuts for the long-press menu. Android only hands these to the default home
     * app, so this is empty until Aether is set as the home screen.
     */
    fun loadShortcuts(context: Context, app: AppInfo): List<ShortcutItem> {
        val la = launcherApps(context)
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST,
            )
        val shortcuts = runCatching { la.getShortcuts(query, app.user) }.getOrNull().orEmpty()
        val density = context.resources.displayMetrics.densityDpi
        val sizePx = (36 * context.resources.displayMetrics.density).toInt()
        return shortcuts
            .filter { it.isEnabled }
            .sortedWith(compareBy<ShortcutInfo>({ !it.isDeclaredInManifest }, { it.rank }))
            .take(4)
            .map { info ->
                val icon = runCatching {
                    la.getShortcutIconDrawable(info, density)
                        ?.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                        ?.asImageBitmap()
                }.getOrNull()
                ShortcutItem(info, (info.shortLabel ?: info.longLabel ?: "").toString(), icon)
            }
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /** The system "choose your home app" dialog where available, else the Home settings page. */
    fun homeRoleIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings(context: Context): Boolean = startSafely(context, Intent(Settings.ACTION_HOME_SETTINGS))

    fun openAlarms(context: Context) = startSafely(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))

    fun openCalendar(context: Context) =
        startSafely(context, Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR))

    /**
     * Pulls down the notification shade. This is a hidden platform API that most launchers
     * use; some devices block it, in which case this returns false and nothing happens.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(context: Context): Boolean = try {
        val service = context.getSystemService("statusbar")
        if (service == null) {
            false
        } else {
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
            true
        }
    } catch (t: Throwable) {
        false
    }

    private fun startSafely(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    private fun launcherApps(context: Context) = context.getSystemService(LauncherApps::class.java)

    private fun revealOptions(view: View, bounds: Rect?): Bundle? {
        if (bounds == null || bounds.isEmpty) return null
        return ActivityOptions.makeClipRevealAnimation(
            view,
            bounds.left.roundSafe(),
            bounds.top.roundSafe(),
            bounds.width.roundSafe(),
            bounds.height.roundSafe(),
        ).toBundle()
    }

    private fun Rect.toScreenRect(view: View): android.graphics.Rect {
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        return android.graphics.Rect(
            (left + location[0]).roundSafe(),
            (top + location[1]).roundSafe(),
            (right + location[0]).roundSafe(),
            (bottom + location[1]).roundSafe(),
        )
    }

    /** True while Do Not Disturb (or any filter stricter than "all") is on. */
    fun doNotDisturb(context: Context): Boolean = runCatching {
        val f = context.getSystemService(android.app.NotificationManager::class.java).currentInterruptionFilter
        f != android.app.NotificationManager.INTERRUPTION_FILTER_ALL && f != android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }.getOrDefault(false)

    /**
     * True when Aether sky is what the phone's lock screen shows: set for the lock screen itself,
     * or set for the home screen while the lock screen has no picture of its own.
     */
    fun wallpaperOnLock(context: Context): Boolean = runCatching {
        val wm = android.app.WallpaperManager.getInstance(context)
        val mine = android.content.ComponentName(context, AetherWallpaper::class.java)
        val lock = if (Build.VERSION.SDK_INT >= 34) wm.getWallpaperInfo(android.app.WallpaperManager.FLAG_LOCK)?.component else null
        lock == mine || (wm.getWallpaperId(android.app.WallpaperManager.FLAG_LOCK) < 0 && wm.wallpaperInfo?.component == mine)
    }.getOrDefault(false)

    /** Opens the live wallpaper preview for Aether sky, or the picker if that isn't offered. */
    fun setLiveWallpaper(context: Context): Boolean {
        val direct = Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, android.content.ComponentName(context, AetherWallpaper::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(direct) }.isSuccess) return true
        val picker = Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(picker) }.isSuccess
    }
}
