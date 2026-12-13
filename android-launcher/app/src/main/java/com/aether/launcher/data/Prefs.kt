package com.aether.launcher.data

import android.content.Context
import androidx.core.content.edit

/** Someone whose messages get their own signature: a color (ARGB) and an effect. */
data class Vip(val name: String, val color: Long, val fx: TouchFx)

/** Launch count and last-opened time for one app. */
data class AppUsage(val launches: Int, val lastMillis: Long)

/** Small SharedPreferences wrapper for settings and the home/dock layout. */
class Prefs(context: Context) {
    private val sp = shared(context)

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
            iconShape = enumOr(sp.getString(KEY_SHAPE, null), d.iconShape),
            iconFx = sp.getString(KEY_ICON_FX, null)?.let { raw ->
                raw.split(',').mapNotNull { n -> IconFx.entries.firstOrNull { it.name == n } }.toSet()
            } ?: d.iconFx,
            labelStyle = enumOr(sp.getString(KEY_LABEL_STYLE, null), d.labelStyle),
            labelSize = sp.getInt(KEY_LABEL_SIZE, d.labelSize).coerceIn(0, 2),
            mood = sp.getFloat(KEY_MOOD, d.mood).coerceIn(0f, 1f),
            clickPack = enumOr(sp.getString(KEY_CLICK_PACK, null), d.clickPack),
            dockStyle = enumOr(sp.getString(KEY_DOCK_STYLE, null), d.dockStyle),
            useShine = sp.getBoolean(KEY_USE_SHINE, d.useShine),
            drippingColon = sp.getBoolean(KEY_DRIP_COLON, d.drippingColon),
            gravity = sp.getBoolean(KEY_GRAVITY, d.gravity),
            phoneReactions = sp.getBoolean(KEY_PHONE_REACTIONS, d.phoneReactions),
            messageReactions = sp.getBoolean(KEY_MESSAGE_REACTIONS, d.messageReactions),
            vibeFromSong = sp.getBoolean(KEY_VIBE_FROM_SONG, d.vibeFromSong),
            buddySpecies = enumOr(sp.getString(KEY_BUDDY_SPECIES, null), d.buddySpecies),
            buddyArt = enumOr(sp.getString(KEY_BUDDY_ART, null), d.buddyArt),
            personality = enumOr(sp.getString(KEY_PERSONALITY, null), d.personality),
            freedom = enumOr(sp.getString(KEY_FREEDOM, null), d.freedom),
            crew2 = sp.getString(KEY_CREW2, null)?.let { n -> BuddySpecies.entries.firstOrNull { it.name == n } },
            crew3 = sp.getString(KEY_CREW3, null)?.let { n -> BuddySpecies.entries.firstOrNull { it.name == n } },
            voice = enumOr(sp.getString(KEY_VOICE, null), d.voice),
            buddyLife = sp.getBoolean(KEY_BUDDY_LIFE, d.buddyLife),
            sounds = sp.getBoolean(KEY_SOUNDS, d.sounds),
            weatherFx = sp.getBoolean(KEY_WEATHER_FX, d.weatherFx),
            beatSync = sp.getBoolean(KEY_BEAT_SYNC, d.beatSync),
            quietHours = sp.getBoolean(KEY_QUIET_HOURS, d.quietHours),
            screenFx2 = enumOr(sp.getString(KEY_SCREEN_FX2, null), d.screenFx2),
            overlayFront = sp.getBoolean(KEY_OVERLAY_FRONT, d.overlayFront),
            trailFx = enumOr(sp.getString(KEY_TRAIL_FX, null), d.trailFx),
            pageFx = enumOr(sp.getString(KEY_PAGE_FX, null), d.pageFx),
            notificationCenter = sp.getBoolean(KEY_NOTIFICATION_CENTER, d.notificationCenter),
            cardSkin = enumOr(sp.getString(KEY_CARD_SKIN, null), d.cardSkin),
            cardLook = CardLook.decode(sp.getString(KEY_CARD_LOOK, null)),
            clockFace = sp.getString(KEY_CLOCK_FACE, null) ?: d.clockFace,
            textFace = sp.getString(KEY_TEXT_FACE, null) ?: d.textFace,
            statusBar = sp.getBoolean(KEY_STATUS_BAR, d.statusBar),
            controlCenter = sp.getBoolean(KEY_CONTROL_CENTER, d.controlCenter),
            controlLook = ControlLook.decode(sp.getString(KEY_CONTROL_LOOK, null)),
            splitPullDown = sp.getBoolean(KEY_SPLIT_PULL_DOWN, d.splitPullDown),
            appSwitcher = sp.getBoolean(KEY_APP_SWITCHER, d.appSwitcher),
            bootIntro = sp.getBoolean(KEY_BOOT_INTRO, d.bootIntro),
            doubleTapLock = sp.getBoolean(KEY_DOUBLE_TAP_LOCK, d.doubleTapLock),
            weatherSource = enumOr(sp.getString(KEY_WEATHER_SOURCE, null), d.weatherSource),
            pickedSky = enumOr(sp.getString(KEY_PICKED_SKY, null), d.pickedSky),
            motes = enumOr(sp.getString(KEY_MOTES, null), d.motes),
            fxOverApps = sp.getBoolean(KEY_FX_OVER_APPS, d.fxOverApps),
            appTrails = sp.getBoolean(KEY_APP_TRAILS, d.appTrails),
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
        putString(KEY_SHAPE, s.iconShape.name)
        putString(KEY_ICON_FX, s.iconFx.joinToString(",") { it.name })
        putString(KEY_LABEL_STYLE, s.labelStyle.name)
        putInt(KEY_LABEL_SIZE, s.labelSize)
        putFloat(KEY_MOOD, s.mood)
        putString(KEY_CLICK_PACK, s.clickPack.name)
        putString(KEY_DOCK_STYLE, s.dockStyle.name)
        putBoolean(KEY_USE_SHINE, s.useShine)
        putBoolean(KEY_DRIP_COLON, s.drippingColon)
        putBoolean(KEY_GRAVITY, s.gravity)
        putBoolean(KEY_PHONE_REACTIONS, s.phoneReactions)
        putBoolean(KEY_MESSAGE_REACTIONS, s.messageReactions)
        putBoolean(KEY_VIBE_FROM_SONG, s.vibeFromSong)
        putString(KEY_BUDDY_SPECIES, s.buddySpecies.name)
        putString(KEY_BUDDY_ART, s.buddyArt.name)
        putString(KEY_PERSONALITY, s.personality.name)
        putString(KEY_FREEDOM, s.freedom.name)
        putString(KEY_CREW2, s.crew2?.name)
        putString(KEY_CREW3, s.crew3?.name)
        putString(KEY_VOICE, s.voice.name)
        putBoolean(KEY_BUDDY_LIFE, s.buddyLife)
        putBoolean(KEY_SOUNDS, s.sounds)
        putBoolean(KEY_WEATHER_FX, s.weatherFx)
        putBoolean(KEY_BEAT_SYNC, s.beatSync)
        putBoolean(KEY_QUIET_HOURS, s.quietHours)
        putString(KEY_SCREEN_FX2, s.screenFx2.name)
        putBoolean(KEY_OVERLAY_FRONT, s.overlayFront)
        putString(KEY_TRAIL_FX, s.trailFx.name)
        putString(KEY_PAGE_FX, s.pageFx.name)
        putBoolean(KEY_NOTIFICATION_CENTER, s.notificationCenter)
        putString(KEY_CARD_SKIN, s.cardSkin.name)
        putString(KEY_CARD_LOOK, s.cardLook.encode())
        putString(KEY_CLOCK_FACE, s.clockFace)
        putString(KEY_TEXT_FACE, s.textFace)
        putBoolean(KEY_STATUS_BAR, s.statusBar)
        putBoolean(KEY_CONTROL_CENTER, s.controlCenter)
        putString(KEY_CONTROL_LOOK, s.controlLook.encode())
        putBoolean(KEY_SPLIT_PULL_DOWN, s.splitPullDown)
        putBoolean(KEY_APP_SWITCHER, s.appSwitcher)
        putBoolean(KEY_BOOT_INTRO, s.bootIntro)
        putBoolean(KEY_DOUBLE_TAP_LOCK, s.doubleTapLock)
        putString(KEY_WEATHER_SOURCE, s.weatherSource.name)
        putString(KEY_PICKED_SKY, s.pickedSky.name)
        putString(KEY_MOTES, s.motes.name)
        putBoolean(KEY_FX_OVER_APPS, s.fxOverApps)
        putBoolean(KEY_APP_TRAILS, s.appTrails)
    }

    /**
     * Your VIPs: a name as it shows in a notification's title, with their color and effect.
     * Only these three things are stored.
     */
    fun vips(): List<Vip> = readList(KEY_VIPS).orEmpty().mapNotNull { line ->
        val parts = line.split('|')
        if (parts.size != 3) return@mapNotNull null
        val color = parts[1].toLongOrNull() ?: return@mapNotNull null
        val fx = TouchFx.entries.firstOrNull { it.name == parts[2] } ?: return@mapNotNull null
        Vip(parts[0], color, fx)
    }

    fun setVips(list: List<Vip>) = writeList(KEY_VIPS, list.map { "${it.name.replace('|', ' ')}|${it.color}|${it.fx.name}" })

    /** Chrome Keys' own settings. */
    fun keyboard(): KeyboardSettings = KeyboardSettings.decode(sp.getString(KEY_KEYBOARD, null))
    fun setKeyboard(k: KeyboardSettings) = sp.edit { putString(KEY_KEYBOARD, k.encode()) }

    /** Words you taught Chrome Keys. Never learned in password or incognito fields; stays on the phone. */
    fun keyboardWords(): List<String> = readList(KEY_KEYBOARD_WORDS).orEmpty().filter { it.isNotBlank() }
    fun setKeyboardWords(words: List<String>) = writeList(KEY_KEYBOARD_WORDS, words.map { it.replace('\n', ' ') })

    /** Emoji you've used on the keyboard lately, newest first. */
    fun emojiRecents(): List<String> = readList(KEY_EMOJI_RECENT).orEmpty().filter { it.isNotBlank() }
    fun setEmojiRecents(list: List<String>) = writeList(KEY_EMOJI_RECENT, list.filter { '\n' !in it })

    /** The skin tone picked for each emoji: the plain emoji to the toned one. */
    fun emojiTones(): Map<String, String> = readList(KEY_EMOJI_TONES).orEmpty().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) parts[0] to parts[1] else null
    }.toMap()

    fun setEmojiTones(tones: Map<String, String>) = writeList(KEY_EMOJI_TONES, tones.map { (k, v) -> "$k\t$v" }.filter { '\n' !in it })

    /** Emoticons used lately, newest first. */
    fun recentFaces(): List<String> = readList(KEY_RECENT_FACES).orEmpty().filter { it.isNotBlank() }
    fun setRecentFaces(list: List<String>) = writeList(KEY_RECENT_FACES, list.filter { '\n' !in it })

    /** Power mode: the user picked root as Aether's shell (root apps ask once, then remember). */
    var powerRoot: Boolean
        get() = sp.getBoolean(KEY_POWER_ROOT, false)
        set(value) = sp.edit { putBoolean(KEY_POWER_ROOT, value) }

    /** Power mode: the whole phone takes the world's colors, in this style (a [com.aether.launcher.system.PhoneLook.Style] name). */
    var paintPhone: Boolean
        get() = sp.getBoolean(KEY_PAINT_PHONE, false)
        set(value) = sp.edit { putBoolean(KEY_PAINT_PHONE, value) }
    var paintStyle: String?
        get() = sp.getString(KEY_PAINT_STYLE, null)
        set(value) = sp.edit { putString(KEY_PAINT_STYLE, value) }

    /** The color last painted onto the phone (ARGB), so a world change repaints only when it differs. */
    var paintedColor: Int
        get() = sp.getInt(KEY_PAINTED_COLOR, 0)
        set(value) = sp.edit { putInt(KEY_PAINTED_COLOR, value) }

    /**
     * The phone's own color setting from before Aether first painted it, kept so "Back to my
     * colors" can put it back exactly. Null when nothing was saved; "" when the phone had none.
     */
    var phoneColorsBefore: String?
        get() = if (sp.contains(KEY_PHONE_COLORS_BEFORE)) sp.getString(KEY_PHONE_COLORS_BEFORE, "") else null
        set(value) = sp.edit { if (value == null) remove(KEY_PHONE_COLORS_BEFORE) else putString(KEY_PHONE_COLORS_BEFORE, value) }

    /** Apps that melt into the focus puddle while focus is on (app keys). */
    fun focusApps(): Set<String> = readList(KEY_FOCUS_APPS).orEmpty().toSet()
    fun setFocusApps(keys: Set<String>) = writeList(KEY_FOCUS_APPS, keys.sorted())

    /** When the current focus session ends (wall-clock millis); 0 when focus is off. */
    var focusUntil: Long
        get() = sp.getLong(KEY_FOCUS_UNTIL, 0L)
        set(value) = sp.edit { putLong(KEY_FOCUS_UNTIL, value) }

    /** Per-app material overrides: package name to material. */
    fun appMaterials(): Map<String, IconMaterial> =
        readList(KEY_APP_MATERIALS).orEmpty().mapNotNull { line ->
            val parts = line.split('=')
            val m = parts.getOrNull(1)?.let { n -> IconMaterial.entries.firstOrNull { it.name == n } }
            if (parts.size == 2 && m != null) parts[0] to m else null
        }.toMap()

    fun setAppMaterials(map: Map<String, IconMaterial>) =
        writeList(KEY_APP_MATERIALS, map.map { (k, v) -> "$k=${v.name}" })

    /** How often and how recently each app was opened, for use-shine. Stays on the phone. */
    fun usage(): Map<String, AppUsage> =
        readList(KEY_USAGE).orEmpty().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 3) return@mapNotNull null
            val count = parts[1].toIntOrNull() ?: return@mapNotNull null
            val last = parts[2].toLongOrNull() ?: return@mapNotNull null
            parts[0] to AppUsage(count, last)
        }.toMap()

    fun setUsage(map: Map<String, AppUsage>) =
        writeList(KEY_USAGE, map.map { (k, u) -> "$k|${u.launches}|${u.lastMillis}" })

    /** Apps swiped out of the app switcher, and when ("*" is Clear all). */
    fun hiddenRecents(): Map<String, Long> =
        readList(KEY_HIDDEN_RECENTS).orEmpty().mapNotNull { line ->
            val k = line.substringBeforeLast('|')
            line.substringAfterLast('|').toLongOrNull()?.let { k to it }
        }.toMap()

    fun setHiddenRecents(map: Map<String, Long>) = writeList(KEY_HIDDEN_RECENTS, map.map { (k, t) -> "$k|$t" })

    /** When usage tracking started, so apps aren't called "unused" on day one. */
    var usageSince: Long
        get() = sp.getLong(KEY_USAGE_SINCE, 0L)
        set(value) = sp.edit { putLong(KEY_USAGE_SINCE, value) }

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

    companion object {
        private const val KEY_MATERIAL = "material"
        private const val KEY_THEME = "theme"
        private const val KEY_MOTION = "icon_motion"
        private const val KEY_FX = "touch_fx"
        private const val KEY_DRIPS = "drips"
        private const val KEY_SPARKLES = "sparkles"
        private const val KEY_GLOW = "glow"
        private const val KEY_BUDDY = "buddy"
        private const val KEY_PARALLAX = "parallax"
        private const val KEY_TRAILS = "trails"
        private const val KEY_LABELS = "labels"
        private const val KEY_CLOCK_FONT = "clock_font"
        private const val KEY_TEXT_FONT = "text_font"
        private const val KEY_CLOCK_STYLE = "clock_style"
        private const val KEY_SCREEN_FX = "screen_fx"
        private const val KEY_CRITS = "crits"
        private const val KEY_NOTIFY_FX = "notify_fx"
        private const val KEY_HAPTICS = "rich_haptics"
        private const val KEY_DRAWER_LAYOUT = "drawer_layout"
        private const val KEY_LAYER_COUNT = "layer_count"
        private const val KEY_LIVING = "living_icons"
        private const val KEY_SHAPE = "icon_shape"
        private const val KEY_ICON_FX = "icon_fx"
        private const val KEY_LABEL_STYLE = "label_style"
        private const val KEY_LABEL_SIZE = "label_size"
        private const val KEY_MOOD = "mood"
        private const val KEY_CLICK_PACK = "click_pack"
        private const val KEY_DOCK_STYLE = "dock_style"
        private const val KEY_USE_SHINE = "use_shine"
        private const val KEY_DRIP_COLON = "dripping_colon"
        private const val KEY_GRAVITY = "gravity"
        private const val KEY_PHONE_REACTIONS = "phone_reactions"
        private const val KEY_MESSAGE_REACTIONS = "message_reactions"
        private const val KEY_VIBE_FROM_SONG = "vibe_from_song"
        private const val KEY_BUDDY_SPECIES = "buddy_species"
        private const val KEY_BUDDY_ART = "buddy_art"
        private const val KEY_PERSONALITY = "personality"
        private const val KEY_FREEDOM = "freedom"
        private const val KEY_CREW2 = "crew2"
        private const val KEY_CREW3 = "crew3"
        private const val KEY_VOICE = "voice"
        private const val KEY_BUDDY_LIFE = "buddy_life"
        private const val KEY_SOUNDS = "sounds"
        private const val KEY_WEATHER_FX = "weather_fx"
        private const val KEY_BEAT_SYNC = "beat_sync"
        private const val KEY_QUIET_HOURS = "quiet_hours"
        private const val KEY_SCREEN_FX2 = "screen_fx2"
        private const val KEY_OVERLAY_FRONT = "overlay_front"
        private const val KEY_TRAIL_FX = "trail_fx"
        private const val KEY_PAGE_FX = "page_fx"
        private const val KEY_NOTIFICATION_CENTER = "notification_center"
        private const val KEY_CARD_SKIN = "card_skin"
        private const val KEY_CARD_LOOK = "card_look"
        private const val KEY_CLOCK_FACE = "clock_face"
        private const val KEY_TEXT_FACE = "text_face"
        private const val KEY_STATUS_BAR = "status_bar"
        private const val KEY_CONTROL_CENTER = "control_center"
        private const val KEY_CONTROL_LOOK = "control_look"
        private const val KEY_SPLIT_PULL_DOWN = "split_pull_down"
        private const val KEY_APP_SWITCHER = "app_switcher"
        private const val KEY_BOOT_INTRO = "boot_intro"
        private const val KEY_DOUBLE_TAP_LOCK = "double_tap_lock"
        private const val KEY_WEATHER_SOURCE = "weather_source"
        private const val KEY_PICKED_SKY = "picked_sky"
        private const val KEY_MOTES = "motes"
        private const val KEY_FX_OVER_APPS = "fx_over_apps"
        private const val KEY_APP_TRAILS = "app_trails"

        /** The one settings file, also watched by the accessibility service for live changes. */
        fun shared(context: Context): android.content.SharedPreferences = context.getSharedPreferences("aether", Context.MODE_PRIVATE)
        private const val KEY_VIPS = "vips"
        private const val KEY_KEYBOARD = "keyboard"
        private const val KEY_KEYBOARD_WORDS = "keyboard_words"
        private const val KEY_EMOJI_RECENT = "emoji_recent"
        private const val KEY_EMOJI_TONES = "emoji_tones"
        private const val KEY_RECENT_FACES = "recent_faces"
        private const val KEY_POWER_ROOT = "power_root"
        private const val KEY_PAINT_PHONE = "paint_phone"
        private const val KEY_PAINT_STYLE = "paint_style"
        private const val KEY_PAINTED_COLOR = "painted_color"
        private const val KEY_PHONE_COLORS_BEFORE = "phone_colors_before"
        private const val KEY_FOCUS_APPS = "focus_apps"
        private const val KEY_FOCUS_UNTIL = "focus_until"
        private const val KEY_APP_MATERIALS = "app_materials"
        private const val KEY_USAGE = "usage"
        private const val KEY_HIDDEN_RECENTS = "hidden_recents"
        private const val KEY_USAGE_SINCE = "usage_since"
        private const val KEY_LAYERS_SEEDED = "layers_seeded"
        private const val KEY_LAYER_PREFIX = "layer_"
        private const val KEY_SWIPE_APP = "swipe_app"
        private const val KEY_ASKED_HOME = "asked_home"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_DOCK = "dock"
        private const val KEY_DRAWER_OPENED = "drawer_opened"
    }
}
