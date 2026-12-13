package com.aether.launcher.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray

/**
 * What the keyboard keeps that's yours alone: the copies you pin and your GIF key. Kept apart
 * from the other settings and left out of the phone's backups (see the backup rules), so they
 * stay on this phone.
 */
class KeyVault(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun pins(): List<String> = decodePins(sp.getString(KEY_PINS, null))

    fun setPins(pins: List<String>) = sp.edit { putString(KEY_PINS, encodePins(pins)) }

    /** Your own key for a GIF service (Tenor or GIPHY); empty when there's none. */
    fun gifKey(): String = sp.getString(KEY_GIF, null).orEmpty()

    fun setGifKey(key: String) = sp.edit { putString(KEY_GIF, key.trim()) }

    companion object {
        /** The file's name; the backup rules leave it out. */
        const val FILE = "keyboard_private"
        private const val KEY_PINS = "pins"
        private const val KEY_GIF = "gif_key"

        /** The most copies you can pin. */
        const val MAX_PINS = 30

        fun encodePins(pins: List<String>): String = JSONArray(pins.distinct().take(MAX_PINS)).toString()

        fun decodePins(raw: String?): List<String> = runCatching {
            val a = JSONArray(raw ?: return emptyList())
            List(a.length()) { a.optString(it) }.filter { it.isNotEmpty() }.distinct().take(MAX_PINS)
        }.getOrDefault(emptyList())
    }
}
