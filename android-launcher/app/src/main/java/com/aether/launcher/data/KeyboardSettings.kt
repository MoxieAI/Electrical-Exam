package com.aether.launcher.data

import com.aether.launcher.ui.keyboard.LetterStyle

/** How key caps are shaped. */
enum class KeyShape(val label: String) {
    MATCH("Like your icons"),
    ROUND("Round"),
    SOFT("Soft"),
    SQUARE("Square"),
    PILL("Pill"),
    BUBBLE("Bubble"),
    OUTLINE("Outline"),
    FLAT("No caps, just letters"),
}

/**
 * Key colors: the cap's top and bottom, the letters, and the rim (ARGB). [WORLD] takes them from
 * your material and world instead.
 */
enum class KeyColors(val label: String, val top: Long, val bottom: Long, val text: Long, val rim: Long) {
    WORLD("Match my world", 0, 0, 0, 0),
    GLASS("Clear glass", 0x30FFFFFF, 0x18FFFFFF, 0xFFFFFFFF, 0x66FFFFFF),
    MIDNIGHT("Midnight", 0xFF262A36, 0xFF171A22, 0xFFE8ECF5, 0xFF3A4152),
    PAPER("Paper", 0xFFFDFDFB, 0xFFE9E7E1, 0xFF22252B, 0xFFCFCBC2),
    NEON("Neon", 0xFF0E0A1A, 0xFF07050F, 0xFF7CFFEA, 0xFFFF3DF2),
    CANDY("Candy", 0xFFFFC6E2, 0xFFFF9CCB, 0xFF5A1640, 0xFFFFFFFF),
    OCEAN("Ocean", 0xFF1A5A7A, 0xFF0D3550, 0xFFD8F6FF, 0xFF4FC3E8),
    FOREST("Forest", 0xFF2E5A3A, 0xFF1B3A24, 0xFFE6F5DC, 0xFF7FBF7A),
    SUNSET("Sunset", 0xFFFF8A5B, 0xFFD94A6B, 0xFFFFF4E6, 0xFFFFD27A),
    GOLD("Gold", 0xFF3A2E12, 0xFF1E1708, 0xFFFFD86B, 0xFFE0B040),
    MONO("Black and white", 0xFF111111, 0xFF000000, 0xFFFFFFFF, 0xFF555555),
    CUSTOM("My own colors", 0, 0, 0, 0),
}

/** Your own colors for the keys, as ARGB: the caps, the letters, the edges and what's behind. */
data class KeyCustom(
    val key: Int = 0xFF2A2F3A.toInt(),
    val text: Int = 0xFFFFFFFF.toInt(),
    val rim: Int = 0xFF7CF6FF.toInt(),
    val back: Int = 0xFF10131A.toInt(),
) {
    fun encode(): String = listOf(key, text, rim, back).joinToString(",") { "%08X".format(it) }

    companion object {
        fun decode(raw: String?): KeyCustom {
            val v = raw?.split(',')?.map { it.trim().toLongOrNull(16)?.takeIf { n -> n in 0..0xFFFFFFFFL }?.toInt() }
            if (v == null || v.size != 4 || v.any { it == null }) return KeyCustom()
            return KeyCustom(v[0]!!, v[1]!!, v[2]!!, v[3]!!)
        }
    }
}

/** The sound each key makes, when sound is on. */
enum class KeySound(val label: String) {
    PHONE("Phone's click"),
    TICK("Soft tick"),
    TYPEWRITER("Typewriter"),
    CLACKY("Clacky"),
    WOOD("Wood"),
    BUBBLE("Bloop"),
    POP("Pop"),
    DRIP("Drips"),
    ARCADE("Arcade"),
}

/**
 * How the keys move when you press them. Every look has one; you can pick your own.
 */
enum class KeyMotion(val label: String) {
    /** Pushed in, then a little bounce back. */
    SPRING("Spring"),

    /** Squashes under your finger and wobbles back. */
    JELLY("Jelly"),

    /** Jumps up toward your finger, bigger, and drops back. */
    POP("Pop up"),

    /** Lights up, and the light spills onto the keys around it. */
    GLOW("Light up"),

    /** Sends a wave across the keys. */
    WAVE("Wave"),

    /** Barely moves. */
    STILL("Still keys"),
}

/** The key motion that suits how your icons move at home. */
fun motionFor(icons: IconMotion): KeyMotion = when (icons) {
    IconMotion.JELLY, IconMotion.WOBBLE, IconMotion.MELT -> KeyMotion.JELLY
    IconMotion.WAVE, IconMotion.FLOAT, IconMotion.SWING, IconMotion.ORBIT -> KeyMotion.WAVE
    IconMotion.BREATHE, IconMotion.HEARTBEAT, IconMotion.GLITCH -> KeyMotion.GLOW
    IconMotion.BOUNCE, IconMotion.DANCE, IconMotion.SPIN, IconMotion.SHAKE -> KeyMotion.POP
    IconMotion.TILT, IconMotion.NONE -> KeyMotion.SPRING
}

/** One-handed: the keys squeeze toward one side, with the other side left for your thumb's reach. */
enum class KeyHand(val label: String) {
    BOTH("Both hands"),
    LEFT("Left hand"),
    RIGHT("Right hand"),
}

/** What's behind the keys. */
enum class KeyBackdrop(val label: String) {
    WORLD("My world, moving"),
    STILL("My world, still"),
    GLOW("Accent glow"),
    AURORA("Aurora"),
    STARS("Night sky"),
    COLOR("My color"),
    PHOTO("My photo"),
    DARK("Dark"),
    BLACK("Black"),
}

/** Other ways to say a word, after you type it: none, everyday ones first, or fancier ones first. */
enum class WordWays(val label: String) {
    OFF("Off"),
    EVERYDAY("Everyday first"),
    FANCIER("Fancier first"),
}

/**
 * Everything about Chrome Keys you can change. Stored as one line of `name=value` pairs, so new
 * settings can be added without losing old ones.
 */
data class KeyboardSettings(
    val shape: KeyShape = KeyShape.MATCH,
    val colors: KeyColors = KeyColors.WORLD,
    val backdrop: KeyBackdrop = KeyBackdrop.WORLD,
    /** Null uses the launcher's text font. */
    val font: TextFont? = null,
    /** Key height, percent of normal. */
    val height: Int = 100,
    /** A row of numbers over the letters; off, like the phone's keyboard, with numbers on the top row's long press. */
    val numberRow: Boolean = false,
    /** The bubble over a key while it's held. */
    val popups: Boolean = true,
    /** Bursts and ripples when keys are hit. */
    val keyFx: Boolean = true,
    val sound: Boolean = false,
    val vibrate: Boolean = true,
    val buddy: Boolean = true,
    val glide: Boolean = true,
    /** The glide trail: [TrailFx.MATCH] uses your swipe trail, [TrailFx.OFF] hides it. */
    val trail: TrailFx = TrailFx.MATCH,
    val suggestions: Boolean = true,
    val autocorrect: Boolean = true,
    val autoCaps: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val blockRude: Boolean = true,
    val learnWords: Boolean = true,
    val letterStyle: LetterStyle = LetterStyle.NORMAL,
    /** A world the keyboard wears instead of your home screen's; null follows home. */
    val world: Preset? = null,
    val custom: KeyCustom = KeyCustom(),
    /** What bursts on a key; null uses your tap effect. */
    val keyEffect: TouchFx? = null,
    val soundPack: KeySound = KeySound.PHONE,
    /** Letters on the keys, percent of normal. */
    val letterSize: Int = 100,
    val hand: KeyHand = KeyHand.BOTH,
    /** How much your photo is darkened behind the keys, percent. */
    val photoDim: Int = 35,
    /** When the photo was last picked, so the keyboard loads the new one. */
    val photoStamp: Long = 0L,
    /** How the keys move; null moves like your world (or the look you're wearing sets it). */
    val motion: KeyMotion? = null,
    /** Soft light drifting behind the keys, glowing where you touch, livelier the faster you type. */
    val living: Boolean = true,
    /** How far the keyboard sits up from the bottom of the screen, dp. */
    val lift: Int = 0,
    /** Copies wait in the clipboard panel for an hour (in memory only). */
    val clipboard: Boolean = true,
    /** An emoji for the word you're typing, at the end of the suggestion strip ("pizza" offers 🍕). */
    val emojiSuggest: Boolean = true,
    /** Other ways to say the word you just typed, in the strip ("hello" offers hi, greetings…). */
    val ways: WordWays = WordWays.EVERYDAY,
) {
    fun encode(): String = listOf(
        "shape" to shape.name, "colors" to colors.name, "backdrop" to backdrop.name, "font" to (font?.name ?: ""),
        "height" to height.toString(), "numberRow" to numberRow.toString(), "popups" to popups.toString(),
        "keyFx" to keyFx.toString(), "sound" to sound.toString(), "vibrate" to vibrate.toString(), "buddy" to buddy.toString(),
        "glide" to glide.toString(), "trail" to trail.name, "suggestions" to suggestions.toString(),
        "autocorrect" to autocorrect.toString(), "autoCaps" to autoCaps.toString(),
        "doubleSpacePeriod" to doubleSpacePeriod.toString(), "blockRude" to blockRude.toString(),
        "learnWords" to learnWords.toString(), "letterStyle" to letterStyle.name,
        "world" to (world?.name ?: ""), "custom" to custom.encode(), "keyEffect" to (keyEffect?.name ?: ""),
        "soundPack" to soundPack.name, "letterSize" to letterSize.toString(), "hand" to hand.name,
        "photoDim" to photoDim.toString(), "photoStamp" to photoStamp.toString(),
        "motion" to (motion?.name ?: ""), "living" to living.toString(), "lift" to lift.toString(),
        "clipboard" to clipboard.toString(), "emojiSuggest" to emojiSuggest.toString(), "ways" to ways.name,
        "layout" to LAYOUT.toString(),
    ).joinToString(";") { (k, v) -> "$k=$v" }

    companion object {
        const val MIN_HEIGHT = 70
        const val MAX_HEIGHT = 150
        const val MIN_LETTERS = 80
        const val MAX_LETTERS = 140
        const val MAX_DIM = 80
        const val MAX_LIFT = 40

        /**
         * Which layout the settings were saved with. Before 2 the number row was on by default;
         * since then the keys are laid out like the phone's own keyboard, without it, so older
         * settings start without it once.
         */
        private const val LAYOUT = 2

        fun decode(raw: String?): KeyboardSettings {
            if (raw.isNullOrBlank()) return KeyboardSettings()
            val m = raw.split(';').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else part.substring(0, i) to part.substring(i + 1)
            }.toMap()
            val d = KeyboardSettings()
            fun bool(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
            return KeyboardSettings(
                shape = enumOr(m["shape"], d.shape),
                colors = enumOr(m["colors"], d.colors),
                backdrop = enumOr(m["backdrop"], d.backdrop),
                font = m["font"]?.takeIf { it.isNotEmpty() }?.let { n -> TextFont.entries.firstOrNull { it.name == n } },
                height = (m["height"]?.toIntOrNull() ?: d.height).coerceIn(MIN_HEIGHT, MAX_HEIGHT),
                numberRow = if ((m["layout"]?.toIntOrNull() ?: 1) < LAYOUT) d.numberRow else bool("numberRow", d.numberRow),
                popups = bool("popups", d.popups),
                keyFx = bool("keyFx", d.keyFx),
                sound = bool("sound", d.sound),
                vibrate = bool("vibrate", d.vibrate),
                buddy = bool("buddy", d.buddy),
                glide = bool("glide", d.glide),
                trail = enumOr(m["trail"], d.trail),
                suggestions = bool("suggestions", d.suggestions),
                autocorrect = bool("autocorrect", d.autocorrect),
                autoCaps = bool("autoCaps", d.autoCaps),
                doubleSpacePeriod = bool("doubleSpacePeriod", d.doubleSpacePeriod),
                blockRude = bool("blockRude", d.blockRude),
                learnWords = bool("learnWords", d.learnWords),
                letterStyle = enumOr(m["letterStyle"], d.letterStyle),
                world = m["world"]?.takeIf { it.isNotEmpty() }?.let { n -> Preset.entries.firstOrNull { it.name == n } },
                custom = KeyCustom.decode(m["custom"]),
                keyEffect = m["keyEffect"]?.takeIf { it.isNotEmpty() }?.let { n -> TouchFx.entries.firstOrNull { it.name == n } },
                soundPack = enumOr(m["soundPack"], d.soundPack),
                letterSize = (m["letterSize"]?.toIntOrNull() ?: d.letterSize).coerceIn(MIN_LETTERS, MAX_LETTERS),
                hand = enumOr(m["hand"], d.hand),
                photoDim = (m["photoDim"]?.toIntOrNull() ?: d.photoDim).coerceIn(0, MAX_DIM),
                photoStamp = m["photoStamp"]?.toLongOrNull() ?: d.photoStamp,
                motion = m["motion"]?.takeIf { it.isNotEmpty() }?.let { n -> KeyMotion.entries.firstOrNull { it.name == n } },
                living = bool("living", d.living),
                lift = (m["lift"]?.toIntOrNull() ?: d.lift).coerceIn(0, MAX_LIFT),
                clipboard = bool("clipboard", d.clipboard),
                emojiSuggest = bool("emojiSuggest", d.emojiSuggest),
                ways = enumOr(m["ways"], d.ways),
            )
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
            name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default
    }
}
