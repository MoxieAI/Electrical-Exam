package com.aether.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Loads launchable apps for every user profile and watches for installs and removals. */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val cache = ConcurrentHashMap<String, AppInfo>()
    private var callback: LauncherApps.Callback? = null

    private val iconSizePx: Int
        get() = (ICON_DP * context.resources.displayMetrics.density).toInt().coerceIn(96, 192)

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.Default) {
        val density = context.resources.displayMetrics.densityDpi
        val activities = userManager.userProfiles.flatMap { user ->
            runCatching { launcherApps.getActivityList(null, user) }
                .getOrDefault(emptyList())
                .map { it to user }
        }.filter { (info, _) -> info.componentName.packageName != context.packageName }

        coroutineScope {
            activities.map { (info, user) ->
                async { runCatching { toAppInfo(info, user, density) }.getOrNull() }
            }.awaitAll()
        }.filterNotNull().sortedBy { it.label.lowercase() }
    }

    fun invalidate(packageName: String?) {
        if (packageName == null) cache.clear() else cache.keys.removeAll { it.startsWith("$packageName/") }
    }

    /** [change] is 1 for an install, -1 for a removal and 0 for anything else. */
    fun startWatching(onChange: (packageName: String?, change: Int) -> Unit) {
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChange(packageName, -1)
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChange(packageName, 1)
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChange(packageName, 0)
            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
                onChange(packageNames?.singleOrNull(), 0)
            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
                onChange(packageNames?.singleOrNull(), 0)
        }
        launcherApps.registerCallback(cb, Handler(Looper.getMainLooper()))
        callback = cb
    }

    fun stopWatching() {
        callback?.let { launcherApps.unregisterCallback(it) }
        callback = null
    }

    /**
     * First-run layout: a dock of phone / messages / browser / camera and a home grid of
     * everyday apps, resolved from whatever this device has installed.
     */
    fun defaultLayout(apps: List<AppInfo>): Pair<List<String>, List<String>> {
        val me = Process.myUserHandle()
        val byPackage = apps.filter { it.user == me }.groupBy { it.packageName }
        val pm = context.packageManager

        fun packageFor(intent: Intent): String? {
            val resolved = runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull()
            if (resolved != null && resolved != "android" && resolved in byPackage) return resolved
            return runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
                .map { it.activityInfo.packageName }
                .firstOrNull { it in byPackage }
        }

        fun main(category: String) = Intent(Intent.ACTION_MAIN).addCategory(category)

        val dockIntents = listOf(
            Intent(Intent.ACTION_DIAL),
            main(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_VIEW, "https://example.com".toUri()).addCategory(Intent.CATEGORY_BROWSABLE),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        val homeIntents = listOf(
            main(Intent.CATEGORY_APP_EMAIL),
            main(Intent.CATEGORY_APP_CALENDAR),
            main(Intent.CATEGORY_APP_GALLERY),
            main(Intent.CATEGORY_APP_MAPS),
            main(Intent.CATEGORY_APP_MUSIC),
            main(Intent.CATEGORY_APP_CONTACTS),
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(Settings.ACTION_SETTINGS),
        )

        val dockPackages = dockIntents.mapNotNull(::packageFor).distinct()
        val homePackages = (homeIntents.mapNotNull(::packageFor) + listOfNotNull("com.android.vending".takeIf { it in byPackage }))
            .distinct()
            .filterNot { it in dockPackages }
            .toMutableList()
        // Top up a sparse device with whatever else is installed.
        if (homePackages.size < 8) {
            byPackage.keys.sorted()
                .filterNot { it in dockPackages || it in homePackages }
                .take(8 - homePackages.size)
                .forEach(homePackages::add)
        }

        val dock = dockPackages.mapNotNull { byPackage[it]?.firstOrNull()?.key }.take(MAX_DOCK)
        val home = homePackages.mapNotNull { byPackage[it]?.firstOrNull()?.key }.take(8)
        return dock to home
    }

    /**
     * First-run layers to the left of home, grouped by what the apps are for:
     * talk, then play and watch, then everything else. Apps already on home or the dock are skipped.
     */
    fun defaultLayers(apps: List<AppInfo>, taken: Set<String>, count: Int): List<List<String>> {
        val me = Process.myUserHandle()
        val free = apps.filter { it.user == me && it.key !in taken }
        val talk = setOf(AppKind.MESSAGES, AppKind.SOCIAL, AppKind.MAIL, AppKind.PHONE, AppKind.CONTACTS)
        val play = setOf(AppKind.MUSIC, AppKind.VIDEO, AppKind.GAME, AppKind.PHOTOS, AppKind.CAMERA)
        val groups = listOf(
            free.filter { it.kind in talk },
            free.filter { it.kind in play },
            free.filter { it.kind !in talk && it.kind !in play },
        )
        return List(count) { i -> groups.getOrNull(i).orEmpty().take(MAX_LAYER).map { it.key } }
    }

    private fun toAppInfo(info: LauncherActivityInfo, user: UserHandle, densityDpi: Int): AppInfo {
        val key = "${info.componentName.flattenToString()}#${userManager.getSerialNumberForUser(user)}"
        cache[key]?.let { return it }

        val size = iconSizePx
        val bitmap = info.getBadgedIcon(densityDpi).toBitmap(size, size, Bitmap.Config.ARGB_8888)
        val flags = info.applicationInfo.flags
        val canUninstall = flags and ApplicationInfo.FLAG_SYSTEM == 0 ||
            flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0

        val label = info.label?.toString()?.trim().orEmpty().ifEmpty { info.componentName.packageName }
        return AppInfo(
            key = key,
            label = label,
            packageName = info.componentName.packageName,
            component = info.componentName,
            user = user,
            icon = bitmap.asImageBitmap().also { it.prepareToDraw() },
            glyph = glyphOf(info, densityDpi, size),
            accent = accentOf(bitmap),
            canUninstall = canUninstall,
            kind = AppKind.guess(info.componentName.packageName, label, info.applicationInfo.category),
        ).also { cache[key] = it }
    }

    /**
     * Pulls the glyph out of an adaptive icon: the monochrome (themed icon) layer when the app
     * ships one (Android 13+), otherwise the foreground layer. Rejected when it covers almost
     * the whole tile (a full-bleed picture, not a glyph) or almost nothing.
     */
    private fun glyphOf(info: LauncherActivityInfo, densityDpi: Int, size: Int): ImageBitmap? {
        val adaptive = runCatching { info.getIcon(densityDpi) }.getOrNull() as? AdaptiveIconDrawable ?: return null
        val layer = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) adaptive.monochrome else null)
            ?: adaptive.foreground
            ?: return null
        val bitmap = createBitmap(size, size)
        // Layers are 108dp with only the middle 72dp visible, so they overhang by a quarter.
        val overhang = size / 4
        layer.setBounds(-overhang, -overhang, size + overhang, size + overhang)
        runCatching { layer.draw(Canvas(bitmap)) }.onFailure { return null }

        val probe = bitmap.scale(24, 24)
        var solid = 0
        for (y in 0 until probe.height) for (x in 0 until probe.width) {
            if (android.graphics.Color.alpha(probe[x, y]) > 128) solid++
        }
        if (probe !== bitmap) probe.recycle()
        val coverage = solid / (24f * 24f)
        if (coverage < 0.02f || coverage > 0.55f) return null
        return bitmap.asImageBitmap().also { it.prepareToDraw() }
    }

    /** A saturated, bright color that represents the icon, weighted toward its most colorful pixels. */
    private fun accentOf(bitmap: Bitmap): Color {
        val small = bitmap.scale(16, 16)
        val hsv = FloatArray(3)
        var r = 0.0
        var g = 0.0
        var b = 0.0
        var total = 0.0
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val c = small[x, y]
                val alpha = android.graphics.Color.alpha(c) / 255f
                if (alpha < 0.5f) continue
                android.graphics.Color.colorToHSV(c, hsv)
                val weight = (hsv[1] * hsv[1] * hsv[2] + 0.02f) * alpha
                r += android.graphics.Color.red(c) * weight
                g += android.graphics.Color.green(c) * weight
                b += android.graphics.Color.blue(c) * weight
                total += weight
            }
        }
        if (small !== bitmap) small.recycle()
        if (total <= 0.0) return NEUTRAL_ACCENT

        val avg = android.graphics.Color.rgb((r / total).toInt(), (g / total).toInt(), (b / total).toInt())
        android.graphics.Color.colorToHSV(avg, hsv)
        if (hsv[1] < 0.12f) return NEUTRAL_ACCENT
        hsv[1] = hsv[1].coerceIn(0.5f, 0.95f)
        hsv[2] = hsv[2].coerceAtLeast(0.9f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    companion object {
        const val MAX_DOCK = 5
        const val MAX_HOME = 16
        const val MAX_LAYER = 24
        const val MAX_LAYERS = 5
        private const val ICON_DP = 56
        private val NEUTRAL_ACCENT = Color(0xFFCFE0FF)
    }
}
