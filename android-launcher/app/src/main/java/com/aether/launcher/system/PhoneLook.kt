package com.aether.launcher.system

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import com.aether.launcher.data.Prefs
import org.json.JSONException
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * The whole phone's look and feel, through the secure and global settings Android keeps for
 * itself: the system colors (Material You), status bar icons, motion speed, screen filters,
 * Always-on display, pop-up notifications and Private DNS. Each needs the secure settings
 * permission that Power mode unlocks; without it every write returns false and changes nothing.
 * Reads never throw: a setting the phone won't show is read through the shell when Power mode
 * is on and the caller is off the main thread, and otherwise reads as its usual value.
 */
object PhoneLook {
    // ---- Phone colors ----

    /** Material You's color styles, as the system's own wallpaper and style page names them. */
    enum class Style(val label: String, val key: String) {
        TONAL("Soft", "TONAL_SPOT"),
        VIBRANT("Vibrant", "VIBRANT"),
        EXPRESSIVE("Expressive", "EXPRESSIVE"),
        RAINBOW("Rainbow", "RAINBOW"),
        FRUIT_SALAD("Fruit salad", "FRUIT_SALAD"),
        MONO("Mono", "MONOCHROMATIC"),
    }

    /** The secure setting System UI reads the phone's colors from. */
    const val THEME = "theme_customization_overlay_packages"

    private const val SOURCE = "android.theme.customization.color_source"
    private const val PALETTE = "android.theme.customization.system_palette"
    private const val ACCENT = "android.theme.customization.accent_color"
    private const val STYLE = "android.theme.customization.theme_style"
    private const val INDEX = "android.theme.customization.color_index"
    private const val STAMP = "_applied_timestamp"

    /**
     * [current] with the phone's colors set to grow from [color] in [style]; anything else in it
     * (like a font or icon shape the phone's style page set) is kept.
     */
    fun paintedJson(current: String?, color: Int, style: Style, now: Long): String {
        val json = parse(current)
        val hex = String.format(Locale.US, "%08X", color or OPAQUE)
        json.put(SOURCE, "preset")
        json.put(PALETTE, hex)
        json.put(ACCENT, hex)
        json.put(STYLE, style.key)
        json.put(INDEX, "-1")
        // System UI applies the colors again when this changes.
        json.put(STAMP, now)
        return json.toString()
    }

    /** [current] with Aether's colors taken out and the phone back on its wallpaper's colors. */
    fun wallpaperJson(current: String?, now: Long): String {
        val json = parse(current)
        listOf(PALETTE, ACCENT, STYLE, INDEX).forEach { json.remove(it) }
        json.put(SOURCE, "home_wallpaper")
        json.put(STAMP, now)
        return json.toString()
    }

    /** The color the phone's colors grow from right now, when they were set from a color rather than the wallpaper. */
    fun paintedColor(current: String?): Int? {
        val json = parse(current)
        if (json.optString(SOURCE) != "preset") return null
        return json.optString(PALETTE).takeIf { it.isNotBlank() }?.removePrefix("#")?.toLongOrNull(16)?.toInt()
    }

    /** Paints the whole phone from [color]. The phone's own setting is saved first, once, for [unpaint]. */
    fun paint(context: Context, color: Int, style: Style): Boolean {
        if (!Power.canWriteSecure(context)) return false
        val prefs = Prefs(context)
        val now = secure(context, THEME)
        if (prefs.phoneColorsBefore == null) prefs.phoneColorsBefore = now.orEmpty()
        val ok = putSecure(context, THEME, paintedJson(now, color, style, System.currentTimeMillis()))
        if (ok) prefs.paintedColor = color or OPAQUE
        return ok
    }

    /** Puts back the phone's colors from before Aether painted them (or its wallpaper's colors when it had none saved). */
    fun unpaint(context: Context): Boolean {
        if (!Power.canWriteSecure(context)) return false
        val prefs = Prefs(context)
        val before = prefs.phoneColorsBefore
        val next = if (before.isNullOrBlank()) {
            wallpaperJson(secure(context, THEME), System.currentTimeMillis())
        } else {
            // A new stamp, so System UI applies it even though it's what it had before.
            parse(before).put(STAMP, System.currentTimeMillis()).toString()
        }
        val ok = putSecure(context, THEME, next)
        if (ok) {
            prefs.phoneColorsBefore = null
            prefs.paintedColor = 0
        }
        return ok
    }

    // ---- Status bar icons ----

    /** Status bar icons that can be hidden, by their System UI slot names. */
    enum class BarIcon(val label: String, val slot: String) {
        ALARM("Alarm", "alarm_clock"),
        RINGER("Ringer", "volume"),
        DND("Do Not Disturb", "zen"),
        BLUETOOTH("Bluetooth", "bluetooth"),
        WIFI("Wi-Fi", "wifi"),
        MOBILE("Mobile signal", "mobile"),
        AIRPLANE("Airplane", "airplane"),
        HOTSPOT("Hotspot", "hotspot"),
        VPN("VPN", "vpn"),
        LOCATION("Location", "location"),
        CAST("Cast", "cast"),
        NFC("NFC", "nfc"),
        DATA_SAVER("Data saver", "data_saver"),
        WORK("Work profile", "managed_profile"),
        HEADSET("Headphones", "headset"),
        ROTATE("Rotate", "rotate"),
    }

    /** The secure setting System UI hides status bar icons by. */
    const val ICONS = "icon_blacklist"

    /** What System UI hides when the setting has never been written. */
    private const val ICONS_USUAL = "rotate,headset"

    fun iconSlots(current: String?): List<String> =
        (current ?: ICONS_USUAL).split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun iconList(current: String?, slot: String, hide: Boolean): String {
        val slots = iconSlots(current).filter { it != slot }
        return (if (hide) slots + slot else slots).joinToString(",")
    }

    fun hiddenIcons(context: Context): Set<BarIcon> {
        val slots = iconSlots(secure(context, ICONS)).toSet()
        return BarIcon.entries.filter { it.slot in slots }.toSet()
    }

    fun hideIcon(context: Context, icon: BarIcon, hide: Boolean): Boolean =
        Power.canWriteSecure(context) && putSecure(context, ICONS, iconList(secure(context, ICONS), icon.slot, hide))

    // ---- Motion ----

    /** Animation speeds: a scale for every animation on the phone, 0 for none. */
    val SPEEDS = listOf(0f to "None", 0.5f to "Quick", 1f to "Normal", 1.5f to "Relaxed", 2f to "Dreamy")

    fun animationScale(context: Context): Float =
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)

    fun setAnimationScale(context: Context, scale: Float): Boolean {
        if (!Power.canWriteSecure(context)) return false
        val s = scale.coerceIn(0f, 10f)
        val cr = context.contentResolver
        return runCatching {
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, s) &&
                Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, s) &&
                Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, s)
        }.getOrDefault(false)
    }

    // ---- Screen switches ----

    enum class Screen(val label: String, val description: String) {
        NIGHT_LIGHT("Night light", "Warmer colors that are easier on your eyes at night"),
        GRAYSCALE("Grayscale", "The whole phone in black and white. Makes it a lot less tempting to scroll"),
        INVERT("Invert colors", "Light turns dark and dark turns light, in every app"),
        ALWAYS_ON("Always-on display", "The time and alerts stay on the screen while it's off"),
        STAY_AWAKE("Stay awake while charging", "The screen never sleeps while the phone charges"),
        POP_UPS("Pop-up notifications", "Notifications drop down over the app you're in. Off, they wait in the shade"),
    }

    private const val NIGHT = "night_display_activated"
    private const val DALTONIZER_ON = "accessibility_display_daltonizer_enabled"
    private const val DALTONIZER = "accessibility_display_daltonizer"
    private const val INVERSION = "accessibility_display_inversion_enabled"
    private const val DOZE = "doze_always_on"
    private const val HEADS_UP = "heads_up_notifications_enabled"

    /** Stay awake on AC, USB and wireless charging. */
    private const val PLUGGED_ALL = 7

    /** The daltonizer's mode for gray: monochromacy. */
    private const val MONOCHROME = 0

    fun screen(context: Context, which: Screen): Boolean = when (which) {
        Screen.NIGHT_LIGHT -> secureInt(context, NIGHT, 0) == 1
        Screen.GRAYSCALE -> secureInt(context, DALTONIZER_ON, 0) == 1 && secureInt(context, DALTONIZER, -1) == MONOCHROME
        Screen.INVERT -> secureInt(context, INVERSION, 0) == 1
        Screen.ALWAYS_ON -> secureInt(context, DOZE, 0) == 1
        Screen.STAY_AWAKE -> globalInt(context, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 0
        Screen.POP_UPS -> globalInt(context, HEADS_UP, 1) == 1
    }

    fun setScreen(context: Context, which: Screen, on: Boolean): Boolean {
        if (!Power.canWriteSecure(context)) return false
        val v = if (on) 1 else 0
        return when (which) {
            Screen.NIGHT_LIGHT -> putSecureInt(context, NIGHT, v)
            Screen.GRAYSCALE -> (!on || putSecureInt(context, DALTONIZER, MONOCHROME)) && putSecureInt(context, DALTONIZER_ON, v)
            Screen.INVERT -> putSecureInt(context, INVERSION, v)
            Screen.ALWAYS_ON -> putSecureInt(context, DOZE, v)
            Screen.STAY_AWAKE -> putGlobalInt(context, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, if (on) PLUGGED_ALL else 0)
            Screen.POP_UPS -> putGlobalInt(context, HEADS_UP, v)
        }
    }

    /** What [which] is set to right now, raw, so [restore] can put back exactly that. */
    fun snapshot(context: Context, which: Screen): String = when (which) {
        Screen.NIGHT_LIGHT -> secureInt(context, NIGHT, 0).toString()
        Screen.GRAYSCALE -> "${secureInt(context, DALTONIZER_ON, 0)}/${secureInt(context, DALTONIZER, -1)}"
        Screen.INVERT -> secureInt(context, INVERSION, 0).toString()
        Screen.ALWAYS_ON -> secureInt(context, DOZE, 0).toString()
        Screen.STAY_AWAKE -> globalInt(context, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0).toString()
        Screen.POP_UPS -> globalInt(context, HEADS_UP, 1).toString()
    }

    /** Puts [which] back the way [snapshot] found it. */
    fun restore(context: Context, which: Screen, snapshot: String): Boolean {
        if (!Power.canWriteSecure(context)) return false
        if (which == Screen.GRAYSCALE) {
            val on = snapshot.substringBefore('/').toIntOrNull() ?: return false
            val mode = snapshot.substringAfter('/', "").toIntOrNull() ?: -1
            return (mode < 0 || putSecureInt(context, DALTONIZER, mode)) && putSecureInt(context, DALTONIZER_ON, on)
        }
        val v = snapshot.toIntOrNull() ?: return false
        return when (which) {
            Screen.NIGHT_LIGHT -> putSecureInt(context, NIGHT, v)
            Screen.INVERT -> putSecureInt(context, INVERSION, v)
            Screen.ALWAYS_ON -> putSecureInt(context, DOZE, v)
            Screen.STAY_AWAKE -> putGlobalInt(context, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, v)
            Screen.POP_UPS -> putGlobalInt(context, HEADS_UP, v)
            Screen.GRAYSCALE -> false
        }
    }

    // ---- Private DNS ----

    /** Private DNS: who answers when the phone looks up a site, sent encrypted. */
    enum class Dns(val label: String, val mode: String, val host: String?) {
        OFF("Off", "off", null),
        AUTO("Automatic", "opportunistic", null),
        BLOCK_ADS("Block ads", "hostname", "dns.adguard-dns.com"),
        FAMILY("Family safe", "hostname", "family.adguard-dns.com"),
        CLOUDFLARE("Cloudflare", "hostname", "one.one.one.one"),
        GOOGLE("Google", "hostname", "dns.google"),
    }

    private const val DNS_MODE = "private_dns_mode"
    private const val DNS_HOST = "private_dns_specifier"

    /** The phone's Private DNS, or null when it's set to a server Aether doesn't list. */
    fun dns(context: Context): Dns? {
        val mode = global(context, DNS_MODE) ?: return Dns.AUTO
        if (mode != "hostname") return Dns.entries.firstOrNull { it.mode == mode } ?: Dns.AUTO
        val host = global(context, DNS_HOST)
        return Dns.entries.firstOrNull { it.host == host }
    }

    fun setDns(context: Context, dns: Dns): Boolean {
        if (!Power.canWriteSecure(context)) return false
        if (dns.host != null && !putGlobal(context, DNS_HOST, dns.host)) return false
        return putGlobal(context, DNS_MODE, dns.mode)
    }

    // ---- Developer options ----

    private const val ADB_WIFI = "adb_wifi_enabled"

    /** Developer options are on (Build number tapped seven times). */
    fun developerOptions(context: Context): Boolean = globalInt(context, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1

    fun wirelessDebugging(context: Context): Boolean = globalInt(context, ADB_WIFI, 0) == 1

    /**
     * Turns on wireless debugging, which Shizuku starts from. Android may still ask to allow the
     * Wi-Fi network the first time; that question is the phone's, and only you can answer it.
     */
    fun setWirelessDebugging(context: Context, on: Boolean): Boolean =
        Power.canWriteSecure(context) && putGlobalInt(context, ADB_WIFI, if (on) 1 else 0)

    // ---- Aether's own services ----

    /** Adds [component] to the accessibility services that are on, keeping the others, and turns accessibility on. */
    fun enableService(context: Context, component: String): Boolean {
        if (!Power.canWriteSecure(context)) return false
        val now = secure(context, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        return putSecure(context, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, withService(now, component)) &&
            putSecureInt(context, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
    }

    /** [current], a colon-separated list of components, with [component] added unless it's there. */
    fun withService(current: String?, component: String): String {
        val list = current.orEmpty().split(':').map { it.trim() }.filter { it.isNotEmpty() }
        val want = normalized(component)
        if (list.any { normalized(it).equals(want, ignoreCase = true) }) return list.joinToString(":")
        return (list + component).joinToString(":")
    }

    /** pkg/.Cls and pkg/pkg.Cls are the same component. */
    private fun normalized(component: String): String {
        val pkg = component.substringBefore('/')
        val cls = component.substringAfter('/', "")
        return "$pkg/" + if (cls.startsWith('.')) pkg + cls else cls
    }

    // ---- Plumbing ----

    private const val OPAQUE = 0xFF000000.toInt()

    private fun parse(text: String?): JSONObject =
        if (text.isNullOrBlank()) {
            JSONObject()
        } else {
            try {
                JSONObject(text)
            } catch (e: JSONException) {
                JSONObject()
            }
        }

    private fun secure(context: Context, key: String): String? =
        runCatching { Settings.Secure.getString(context.contentResolver, key) }.getOrElse { shellRead(context, "secure", key) }

    private fun global(context: Context, key: String): String? =
        runCatching { Settings.Global.getString(context.contentResolver, key) }.getOrElse { shellRead(context, "global", key) }

    private fun secureInt(context: Context, key: String, usual: Int): Int =
        runCatching { Settings.Secure.getInt(context.contentResolver, key, usual) }
            .getOrElse { shellRead(context, "secure", key)?.toIntOrNull() ?: usual }

    private fun globalInt(context: Context, key: String, usual: Int): Int =
        runCatching { Settings.Global.getInt(context.contentResolver, key, usual) }
            .getOrElse { shellRead(context, "global", key)?.toIntOrNull() ?: usual }

    /**
     * Some phones keep a few settings from apps even when the app may change them. With Power
     * mode on, the shell can still read them. Never on the main thread: the shell takes time.
     */
    internal fun shellRead(context: Context, table: String, key: String): String? {
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        if (table != "secure" && table != "global" || !SETTING_KEY.matches(key)) return null
        // The Power page reads every few seconds; a hidden setting costs one shell call per
        // few seconds, not one per read. Aether's own writes clear it at once.
        val now = SystemClock.elapsedRealtime()
        shellReads["$table/$key"]?.let { (at, value) -> if (now - at < SHELL_READ_FRESH_MS) return value }
        val shell = Power.shell(context) ?: return null
        val result = runCatching { shell.run("settings get $table $key") }.getOrNull() ?: return null
        val value = result.line.takeIf { result.ok && it.isNotEmpty() && it != "null" }
        shellReads["$table/$key"] = now to value
        return value
    }

    private val SETTING_KEY = Regex("^[A-Za-z0-9_.]{1,128}$")
    private const val SHELL_READ_FRESH_MS = 3_000L
    private val shellReads = ConcurrentHashMap<String, Pair<Long, String?>>()

    private fun putSecure(context: Context, key: String, value: String): Boolean = written("secure", key) {
        Settings.Secure.putString(context.contentResolver, key, value)
    }

    private fun putGlobal(context: Context, key: String, value: String): Boolean = written("global", key) {
        Settings.Global.putString(context.contentResolver, key, value)
    }

    private fun putSecureInt(context: Context, key: String, value: Int): Boolean = written("secure", key) {
        Settings.Secure.putInt(context.contentResolver, key, value)
    }

    private fun putGlobalInt(context: Context, key: String, value: Int): Boolean = written("global", key) {
        Settings.Global.putInt(context.contentResolver, key, value)
    }

    private inline fun written(table: String, key: String, write: () -> Boolean): Boolean {
        shellReads.remove("$table/$key")
        return runCatching(write).getOrDefault(false)
    }
}
