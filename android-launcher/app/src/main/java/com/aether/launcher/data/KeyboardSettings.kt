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
}

/** What's behind the keys. */
enum class KeyBackdrop(val label: String) {
    WORLD("My world, moving"),
    STILL("My world, still"),
    GLOW("Accent glow"),
    DARK("Dark"),
    BLACK("Black"),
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
    val numberRow: Boolean = true,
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
) {
    fun encode(): String = listOf(
        "shape" to shape.name, "colors" to colors.name, "backdrop" to backdrop.name, "font" to (font?.name ?: ""),
        "height" to height.toString(), "numberRow" to numberRow.toString(), "popups" to popups.toString(),
        "keyFx" to keyFx.toString(), "sound" to sound.toString(), "vibrate" to vibrate.toString(), "buddy" to buddy.toString(),
        "glide" to glide.toString(), "trail" to trail.name, "suggestions" to suggestions.toString(),
        "autocorrect" to autocorrect.toString(), "autoCaps" to autoCaps.toString(),
        "doubleSpacePeriod" to doubleSpacePeriod.toString(), "blockRude" to blockRude.toString(),
        "learnWords" to learnWords.toString(), "letterStyle" to letterStyle.name,
    ).joinToString(";") { (k, v) -> "$k=$v" }

    companion object {
        const val MIN_HEIGHT = 80
        const val MAX_HEIGHT = 130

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
                numberRow = bool("numberRow", d.numberRow),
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
            )
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
            name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default
    }
}
