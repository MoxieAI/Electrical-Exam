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
    }

    /** Null until the first layout has been seeded. */
    fun favorites(): List<String>? = readList(KEY_FAVORITES)
    fun setFavorites(keys: List<String>) = writeList(KEY_FAVORITES, keys)

    fun dock(): List<String>? = readList(KEY_DOCK)
    fun setDock(keys: List<String>) = writeList(KEY_DOCK, keys)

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
        const val KEY_FAVORITES = "favorites"
        const val KEY_DOCK = "dock"
        const val KEY_DRAWER_OPENED = "drawer_opened"
    }
}
