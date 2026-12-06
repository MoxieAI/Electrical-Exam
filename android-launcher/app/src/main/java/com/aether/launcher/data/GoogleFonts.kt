package com.aether.launcher.data

import java.io.InputStream

/** The seasonal collections on Google Fonts. Order matches the bits in the font index. */
enum class Season(val label: String) {
    HALLOWEEN("Halloween"),
    HOLI("Holi"),
    VALENTINES("Valentine's Day"),
    CHRISTMAS("Christmas"),
    DIWALI("Diwali"),
    HANUKKAH("Hanukkah"),
    KWANZAA("Kwanzaa"),
    LUNAR_NEW_YEAR("Lunar New Year"),
}

/** A family's broad shape, from its Google Fonts classification. */
enum class FontCategory(val code: Char, val label: String) {
    DISPLAY('x', "Display"),
    SANS('a', "Sans"),
    SERIF('r', "Serif"),
    SLAB('l', "Slab"),
    SCRIPT('c', "Script"),
    MONO('n', "Mono"),
}

/** Moods and themes a family is tagged with, used as collections in the font library. */
enum class FontTheme(val code: Char, val label: String) {
    BLACKLETTER('k', "Blackletter"),
    BRUSH('b', "Brush"),
    PIXEL('p', "Pixel"),
    DISTRESSED('d', "Distressed"),
    WACKY('w', "Wacky"),
    TECHNO('t', "Techno"),
    BLOBBY('o', "Blobby"),
    STENCIL('s', "Stencil"),
    MEDIEVAL('m', "Medieval"),
    INLINE('i', "Inline"),
    SHADED('h', "Shaded"),
    WOODTYPE('y', "Woodtype"),
    HANDWRITTEN('H', "Handwritten"),
    FORMAL('F', "Formal script"),
    ROUNDED('R', "Rounded"),
    MONOSPACE('M', "Monospace"),
    CUTE('C', "Cute"),
    FUTURISTIC('U', "Futuristic"),
    FANCY('A', "Fancy"),
    LOUD('L', "Loud"),
    VINTAGE('V', "Vintage"),
}

/** One family from Google Fonts. */
data class FontFamilyInfo(val name: String, val seasons: Int, val category: FontCategory, val themes: String) {
    fun inSeason(s: Season) = seasons and (1 shl s.ordinal) != 0
    fun has(t: FontTheme) = t.code in themes
    val seasonList get() = Season.entries.filter { inSeason(it) }
}

/**
 * Every family on fonts.google.com, from a frozen index in the app's assets (assets/fonts).
 * The index's order is part of the share-code format: a code stores a family's position, so
 * new families are only ever added at the end.
 */
object GoogleFonts {
    @Volatile
    var families: List<FontFamilyInfo> = emptyList()
        private set
    @Volatile
    private var byName: Map<String, Int> = emptyMap()

    val loaded get() = families.isNotEmpty()

    /** Reads the index once; later calls do nothing. */
    fun ensureLoaded(open: () -> InputStream) {
        if (loaded) return
        synchronized(this) {
            if (!loaded) load(open().bufferedReader().use { it.readText() })
        }
    }

    /** Parses index text: `Name;seasonBits;categoryThemes` per line; `#` lines are comments. */
    fun load(text: String) {
        val list = text.lineSequence()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split(';')
                if (parts.size < 3) return@mapNotNull null
                val codes = parts[2]
                FontFamilyInfo(
                    name = parts[0],
                    seasons = parts[1].toIntOrNull() ?: 0,
                    category = FontCategory.entries.firstOrNull { it.code == codes.firstOrNull() } ?: FontCategory.DISPLAY,
                    themes = codes.drop(1),
                )
            }
            .toList()
        byName = list.withIndex().associate { (i, f) -> f.name.lowercase() to i }
        families = list
    }

    /** The family's position in the frozen index, or -1. */
    fun indexOf(name: String): Int = byName[name.lowercase()] ?: -1

    fun at(index: Int): FontFamilyInfo? = families.getOrNull(index)

    operator fun get(name: String): FontFamilyInfo? = at(indexOf(name))

    fun season(s: Season): List<FontFamilyInfo> = families.filter { it.inSeason(s) }

    /**
     * Families whose name contains every word of [query] (case ignored), in the given season,
     * theme or category when set. Names that start with the query come first.
     */
    fun search(
        query: String,
        season: Season? = null,
        theme: FontTheme? = null,
        category: FontCategory? = null,
    ): List<FontFamilyInfo> {
        val words = query.lowercase().split(' ').filter { it.isNotBlank() }
        val q = query.trim().lowercase()
        return families.asSequence()
            .filter { season == null || it.inSeason(season) }
            .filter { theme == null || it.has(theme) }
            .filter { category == null || it.category == category }
            .filter { f -> words.all { f.name.lowercase().contains(it) } }
            .sortedBy { if (q.isNotEmpty() && it.name.lowercase().startsWith(q)) 0 else 1 }
            .toList()
    }
}

/**
 * A chosen font face, stored as text: a Google family name ("Nosifer"), or a font file you
 * imported ("file:MyFont.ttf"). Empty means the built-in choice (the clock or text font enum).
 */
object Faces {
    const val FILE = "file:"

    fun isFile(face: String) = face.startsWith(FILE)
    fun fileName(face: String) = face.removePrefix(FILE)
    fun label(face: String) = if (isFile(face)) fileName(face).substringBeforeLast('.') else face

    /** A safe file name for an imported font: letters, digits, dashes and one extension. */
    fun importName(displayName: String): String {
        val base = displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifEmpty { "font" }.take(40)
        val ext = displayName.substringAfterLast('.', "ttf").lowercase().takeIf { it == "ttf" || it == "otf" } ?: "ttf"
        return "$base.$ext"
    }
}

/** The Google family each built-in clock font is, so the library can show it as already in the app. */
val ClockFont.googleName: String?
    get() = when (this) {
        ClockFont.CLASSIC -> null
        ClockFont.CLIMATE_CRISIS -> "Climate Crisis"
        ClockFont.TILT_PRISM -> "Tilt Prism"
        ClockFont.RUBIK_WET_PAINT -> "Rubik Wet Paint"
        ClockFont.RUBIK_BUBBLES -> "Rubik Bubbles"
        ClockFont.CREEPSTER -> "Creepster"
        ClockFont.SYNCOPATE -> "Syncopate"
        ClockFont.HONK -> "Honk"
        ClockFont.KALNIA_GLAZE -> "Kalnia Glaze"
        ClockFont.WORKBENCH -> "Workbench"
        ClockFont.MONOTON -> "Monoton"
        ClockFont.ORBITRON -> "Orbitron"
        ClockFont.UNBOUNDED -> "Unbounded"
        ClockFont.CINZEL_DECORATIVE -> "Cinzel Decorative"
        ClockFont.UNIFRAKTUR -> "UnifrakturMaguntia"
        ClockFont.BLACK_OPS -> "Black Ops One"
        ClockFont.MAJOR_MONO -> "Major Mono Display"
        ClockFont.CHERRY_BOMB -> "Cherry Bomb One"
        ClockFont.PACIFICO -> "Pacifico"
        ClockFont.RUBIK_GLITCH -> "Rubik Glitch"
        ClockFont.BANGERS -> "Bangers"
        ClockFont.LUCKIEST_GUY -> "Luckiest Guy"
        ClockFont.PERMANENT_MARKER -> "Permanent Marker"
        ClockFont.METAL_MANIA -> "Metal Mania"
        ClockFont.PIRATA_ONE -> "Pirata One"
    }

/** The Google family each built-in text font is. */
val TextFont.googleName: String?
    get() = when (this) {
        TextFont.SYSTEM -> null
        TextFont.SPACE_GROTESK -> "Space Grotesk"
        TextFont.SYNE -> "Syne"
        TextFont.OUTFIT -> "Outfit"
        TextFont.FREDOKA -> "Fredoka"
        TextFont.CHAKRA_PETCH -> "Chakra Petch"
        TextFont.EXO_2 -> "Exo 2"
        TextFont.MANROPE -> "Manrope"
        TextFont.SORA -> "Sora"
        TextFont.LEXEND -> "Lexend"
        TextFont.RAJDHANI -> "Rajdhani"
        TextFont.UNCIAL_ANTIQUA -> "Uncial Antiqua"
        TextFont.STARDOS_STENCIL -> "Stardos Stencil"
        TextFont.SHARE_TECH_MONO -> "Share Tech Mono"
        TextFont.SNIGLET -> "Sniglet"
        TextFont.QUICKSAND -> "Quicksand"
        TextFont.BEBAS_NEUE -> "Bebas Neue"
        TextFont.CHEWY -> "Chewy"
        TextFont.SPECIAL_ELITE -> "Special Elite"
        TextFont.GRENZE_GOTISCH -> "Grenze Gotisch"
    }

/**
 * Settings with [name] as the clock face: a built-in clock font when it is one, else the face.
 * Picking any face keeps the enum as the fallback while a downloaded font loads.
 */
fun LauncherSettings.withClockFace(name: String): LauncherSettings {
    val builtIn = ClockFont.entries.firstOrNull { it.googleName.equals(name, ignoreCase = true) }
    return if (builtIn != null) copy(clockFont = builtIn, clockFace = "") else copy(clockFace = name)
}

/** Settings with [name] as the text face, the same way as [withClockFace]. */
fun LauncherSettings.withTextFace(name: String): LauncherSettings {
    val builtIn = TextFont.entries.firstOrNull { it.googleName.equals(name, ignoreCase = true) }
    return if (builtIn != null) copy(textFont = builtIn, textFace = "") else copy(textFace = name)
}

/** The clock's face as a display name. */
val LauncherSettings.clockFaceLabel get() = if (clockFace.isNotEmpty()) Faces.label(clockFace) else clockFont.label
val LauncherSettings.textFaceLabel get() = if (textFace.isNotEmpty()) Faces.label(textFace) else textFont.label
