package com.aether.launcher.data

import android.content.Context
import androidx.core.content.edit

/** Small SharedPreferences wrapper for settings and the home/dock layout. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("aether", Context.MODE_PRIVATE)

    fun loadSettings(): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            material = enumOr(sp.getString(KEY_MATERIAL, null), d.material),
            theme = enumOr(sp.getString(KEY_THEME, null), d.theme),
            iconMotion = enumOr(sp.getString(KEY_MOTION, null), d.iconMotion),
            touchFx = enumOr(sp.getString(KEY_FX, null), d.touchFx),
            drips = sp.getBoolean(KEY_DRIPS, d.drips),
            sparkles = sp.getBoolean(KEY_SPARKLES, d.sparkles),
            glowRings = sp.getBoolean(KEY_GLOW, d.glowRings),
            buddy = sp.getBoolean(KEY_BUDDY, d.buddy),
            parallax = sp.getBoolean(KEY_PARALLAX, d.parallax),
            trails = sp.getBoolean(KEY_TRAILS, d.trails),
            showLabels = sp.getBoolean(KEY_LABELS, d.showLabels),
            clockFont = enumOr(sp.getString(KEY_CLOCK_FONT, null), d.clockFont),
            textFont = enumOr(sp.getString(KEY_TEXT_FONT, null), d.textFont),
            clockStyle = enumOr(sp.getString(KEY_CLOCK_STYLE, null), d.clockStyle),
            screenFx = enumOr(sp.getString(KEY_SCREEN_FX, null), d.screenFx),
            crits = sp.getBoolean(KEY_CRITS, d.crits),
            notificationFx = sp.getBoolean(KEY_NOTIFY_FX, d.notificationFx),
            richHaptics = sp.getBoolean(KEY_HAPTICS, d.richHaptics),
            drawerLayout = enumOr(sp.getString(KEY_DRAWER_LAYOUT, null), d.drawerLayout),
            layers = sp.getInt(KEY_LAYER_COUNT, d.layers).coerceIn(1, AppRepository.MAX_LAYERS),
            livingIcons = sp.getBoolean(KEY_LIVING, d.livingIcons),
        )
    }

    fun saveSettings(s: LauncherSettings) = sp.edit {
        putString(KEY_MATERIAL, s.material.name)
        putString(KEY_THEME, s.theme.name)
        putString(KEY_MOTION, s.iconMotion.name)
        putString(KEY_FX, s.touchFx.name)
        putBoolean(KEY_DRIPS, s.drips)
        putBoolean(KEY_SPARKLES, s.sparkles)
        putBoolean(KEY_GLOW, s.glowRings)
        putBoolean(KEY_BUDDY, s.buddy)
        putBoolean(KEY_PARALLAX, s.parallax)
        putBoolean(KEY_TRAILS, s.trails)
        putBoolean(KEY_LABELS, s.showLabels)
        putString(KEY_CLOCK_FONT, s.clockFont.name)
        putString(KEY_TEXT_FONT, s.textFont.name)
        putString(KEY_CLOCK_STYLE, s.clockStyle.name)
        putString(KEY_SCREEN_FX, s.screenFx.name)
        putBoolean(KEY_CRITS, s.crits)
        putBoolean(KEY_NOTIFY_FX, s.notificationFx)
        putBoolean(KEY_HAPTICS, s.richHaptics)
        putString(KEY_DRAWER_LAYOUT, s.drawerLayout.name)
        putInt(KEY_LAYER_COUNT, s.layers)
        putBoolean(KEY_LIVING, s.livingIcons)
    }

    /** Null until the first layout has been seeded. */
    fun favorites(): List<String>? = readList(KEY_FAVORITES)
    fun setFavorites(keys: List<String>) = writeList(KEY_FAVORITES, keys)

    fun dock(): List<String>? = readList(KEY_DOCK)
    fun setDock(keys: List<String>) = writeList(KEY_DOCK, keys)

    /** Apps on each layer to the left of home; null until the layers have been seeded. */
    fun layers(): List<List<String>>? {
        if (!sp.contains(KEY_LAYERS_SEEDED)) return null
        return List(AppRepository.MAX_LAYERS) { readList("$KEY_LAYER_PREFIX$it").orEmpty() }
    }

    fun setLayers(layers: List<List<String>>) = sp.edit {
        putBoolean(KEY_LAYERS_SEEDED, true)
        layers.forEachIndexed { i, keys -> putString("$KEY_LAYER_PREFIX$i", keys.joinToString("\n")) }
    }

    /** The app a swipe to the left opens. */
    var swipeApp: String?
        get() = sp.getString(KEY_SWIPE_APP, null)
        set(value) = sp.edit { putString(KEY_SWIPE_APP, value) }

    /** Whether the "make this your home screen" dialog has been shown once on its own. */
    var askedForHome: Boolean
        get() = sp.getBoolean(KEY_ASKED_HOME, false)
        set(value) = sp.edit { putBoolean(KEY_ASKED_HOME, value) }

    var drawerOpenedOnce: Boolean
        get() = sp.getBoolean(KEY_DRAWER_OPENED, false)
        set(value) = sp.edit { putBoolean(KEY_DRAWER_OPENED, value) }

    private fun readList(key: String): List<String>? {
        val raw = sp.getString(key, null) ?: return null
        return if (raw.isEmpty()) emptyList() else raw.split('\n')
    }

    private fun writeList(key: String, keys: List<String>) = sp.edit {
        putString(key, keys.joinToString("\n"))
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private companion object {
        const val KEY_MATERIAL = "material"
        const val KEY_THEME = "theme"
        const val KEY_MOTION = "icon_motion"
        const val KEY_FX = "touch_fx"
        const val KEY_DRIPS = "drips"
        const val KEY_SPARKLES = "sparkles"
        const val KEY_GLOW = "glow"
        const val KEY_BUDDY = "buddy"
        const val KEY_PARALLAX = "parallax"
        const val KEY_TRAILS = "trails"
        const val KEY_LABELS = "labels"
        const val KEY_CLOCK_FONT = "clock_font"
        const val KEY_TEXT_FONT = "text_font"
        const val KEY_CLOCK_STYLE = "clock_style"
        const val KEY_SCREEN_FX = "screen_fx"
        const val KEY_CRITS = "crits"
        const val KEY_NOTIFY_FX = "notify_fx"
        const val KEY_HAPTICS = "rich_haptics"
        const val KEY_DRAWER_LAYOUT = "drawer_layout"
        const val KEY_LAYER_COUNT = "layer_count"
        const val KEY_LIVING = "living_icons"
        const val KEY_LAYERS_SEEDED = "layers_seeded"
        const val KEY_LAYER_PREFIX = "layer_"
        const val KEY_SWIPE_APP = "swipe_app"
        const val KEY_ASKED_HOME = "asked_home"
        const val KEY_FAVORITES = "favorites"
        const val KEY_DOCK = "dock"
        const val KEY_DRAWER_OPENED = "drawer_opened"
    }
}
