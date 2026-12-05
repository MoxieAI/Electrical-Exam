package com.aether.launcher.data

// Enum order is part of the share-code format: only ever add entries at the end.

/** What every icon is made of. Everything except [ORIGINAL] turns the app's glyph into metal on a dark tile. */
enum class IconMaterial(val label: String) {
    LIQUID_CHROME("Liquid Chrome"),
    DRIP_GOLD("Drip Gold"),
    HOLO("Holo"),
    TOXIC("Toxic"),
    ICE("Ice"),
    OBSIDIAN("Obsidian"),
    ORIGINAL("Original icons"),
    BUBBLEGUM("Bubblegum"),
    MOLTEN("Molten"),
    ROSE_GOLD("Rose Gold"),
    VOLT("Volt"),
}

/** Background look. [AUTO] blends through dawn, day, sunset and night with the real clock. */
enum class ThemeMode(val label: String) {
    GRAPHITE("Graphite"),
    AUTO("Time of day"),
    AURORA("Aurora"),
    SUNSET("Sunset"),
    OCEAN("Ocean"),
    NEON("Neon"),
    WALLPAPER("My wallpaper"),
    CANDY("Candy"),
    EMBER("Ember"),
    GRID("Y2K grid"),
}

/** Idle animation every app icon plays. */
enum class IconMotion(val label: String) {
    WAVE("Wave"),
    FLOAT("Float"),
    BREATHE("Breathe"),
    WOBBLE("Wobble"),
    ORBIT("Orbit"),
    JELLY("Jelly"),
    NONE("Still"),
}

/** Effect drawn wherever a finger touches the screen. */
enum class TouchFx(val label: String) {
    CHROME("Chrome drops"),
    SPARKS("Sparks"),
    RIPPLE("Ripple"),
    CONFETTI("Confetti"),
    STARDUST("Stardust"),
    NONE("Off"),
    BUBBLES("Bubbles"),
    SNOWFLAKES("Snowflakes"),
    EMBERS("Embers"),
    HEARTS("Hearts"),
}

/**
 * Display fonts for the clock. "Living" fonts have axes wired to the phone:
 * Climate Crisis melts as the battery drains, Tilt Prism turns as you tilt the phone,
 * Unbounded gets bolder as it charges, Honk morphs slowly, Workbench glows while charging.
 */
enum class ClockFont(val label: String, val living: String? = null) {
    CLASSIC("Classic"),
    CLIMATE_CRISIS("Climate Crisis", "melts as battery drains"),
    TILT_PRISM("Tilt Prism", "turns as you tilt"),
    RUBIK_WET_PAINT("Wet Paint"),
    RUBIK_BUBBLES("Bubbles"),
    CREEPSTER("Creepster"),
    SYNCOPATE("Syncopate"),
    HONK("Honk", "morphs and shines"),
    KALNIA_GLAZE("Kalnia Glaze"),
    WORKBENCH("Workbench", "scanlines, glows when charging"),
    MONOTON("Monoton"),
    ORBITRON("Orbitron"),
    UNBOUNDED("Unbounded", "bolder as it charges"),
}

/** Text font for labels, the date line, search and settings. */
enum class TextFont(val label: String) {
    SYSTEM("System"),
    SPACE_GROTESK("Space Grotesk"),
    SYNE("Syne"),
    OUTFIT("Outfit"),
    FREDOKA("Fredoka"),
    CHAKRA_PETCH("Chakra Petch"),
    EXO_2("Exo 2"),
    MANROPE("Manrope"),
    SORA("Sora"),
    LEXEND("Lexend"),
    RAJDHANI("Rajdhani"),
}

/** How the clock's letters move. */
enum class ClockStyle(val label: String) {
    ROLL("Roll"),
    CHROME("Chrome sweep"),
    DRIP("Drip-in"),
    NEON("Neon flicker"),
    JELLY("Jelly"),
}

/** A layer of weather-like particles over the background. */
enum class ScreenFx(val label: String) {
    NONE("None"),
    GLITTER("Glitter fall"),
    CHROME_RAIN("Chrome rain"),
    SNOW("Snow"),
    BUBBLES("Bubbles"),
    EMBERS("Embers"),
    SCANLINES("Scanlines"),
}

/** How the app drawer lays apps out. Every layout has the A–Z rail on the right. */
enum class DrawerLayout(val label: String) {
    GRID("Grid"),
    COVER_FLOW("Cover flow"),
    WHEEL("Jukebox wheel"),
}

data class LauncherSettings(
    val material: IconMaterial = IconMaterial.LIQUID_CHROME,
    val theme: ThemeMode = ThemeMode.GRAPHITE,
    val iconMotion: IconMotion = IconMotion.WAVE,
    val touchFx: TouchFx = TouchFx.CHROME,
    val drips: Boolean = true,
    val sparkles: Boolean = true,
    val glowRings: Boolean = true,
    val buddy: Boolean = true,
    val parallax: Boolean = true,
    val trails: Boolean = true,
    val showLabels: Boolean = true,
    val clockFont: ClockFont = ClockFont.CLIMATE_CRISIS,
    val textFont: TextFont = TextFont.SPACE_GROTESK,
    val clockStyle: ClockStyle = ClockStyle.CHROME,
    val screenFx: ScreenFx = ScreenFx.GLITTER,
    /** One tap in a hundred is a critical hit; fast taps build a combo that ends in Fever mode. */
    val crits: Boolean = true,
    /** Unread notifications show as drips, a rising pool and the weather. Needs notification access. */
    val notificationFx: Boolean = true,
    /** Each tap style has its own vibration pattern. */
    val richHaptics: Boolean = true,
    val drawerLayout: DrawerLayout = DrawerLayout.GRID,
    /** Extra home pages to the left of the main one, each with its own apps. */
    val layers: Int = 3,
    /** Icons become a small animation of what the app does (a shutter, a beat, a chat). */
    val livingIcons: Boolean = false,
)

/**
 * The ten looks from the idea book. A preset sets the material, background, motion, taps,
 * fonts and overlays together; it leaves layout and behavior choices alone.
 */
enum class Preset(
    val label: String,
    val material: IconMaterial,
    val theme: ThemeMode,
    val motion: IconMotion,
    val touchFx: TouchFx,
    val clockFont: ClockFont,
    val textFont: TextFont,
    val clockStyle: ClockStyle,
    val screenFx: ScreenFx,
    val drips: Boolean = true,
    val sparkles: Boolean = true,
) {
    LIQUID_CHROME(
        "Liquid Chrome", IconMaterial.LIQUID_CHROME, ThemeMode.GRAPHITE, IconMotion.WAVE, TouchFx.CHROME,
        ClockFont.CLIMATE_CRISIS, TextFont.SPACE_GROTESK, ClockStyle.CHROME, ScreenFx.GLITTER,
    ),
    DRIP_GOLD(
        "Drip Gold", IconMaterial.DRIP_GOLD, ThemeMode.GRAPHITE, IconMotion.FLOAT, TouchFx.CHROME,
        ClockFont.RUBIK_WET_PAINT, TextFont.SYNE, ClockStyle.DRIP, ScreenFx.GLITTER,
    ),
    HOLO_Y2K(
        "Holo Y2K", IconMaterial.HOLO, ThemeMode.AURORA, IconMotion.ORBIT, TouchFx.STARDUST,
        ClockFont.MONOTON, TextFont.OUTFIT, ClockStyle.CHROME, ScreenFx.GLITTER, drips = false,
    ),
    BUBBLEGUM(
        "Bubblegum", IconMaterial.BUBBLEGUM, ThemeMode.CANDY, IconMotion.JELLY, TouchFx.BUBBLES,
        ClockFont.RUBIK_BUBBLES, TextFont.FREDOKA, ClockStyle.JELLY, ScreenFx.BUBBLES, drips = false,
    ),
    TOXIC_DRIP(
        "Toxic Drip", IconMaterial.TOXIC, ThemeMode.GRID, IconMotion.JELLY, TouchFx.CHROME,
        ClockFont.CREEPSTER, TextFont.CHAKRA_PETCH, ClockStyle.DRIP, ScreenFx.CHROME_RAIN,
    ),
    ICE_CHROME(
        "Ice Chrome", IconMaterial.ICE, ThemeMode.OCEAN, IconMotion.BREATHE, TouchFx.SNOWFLAKES,
        ClockFont.TILT_PRISM, TextFont.EXO_2, ClockStyle.ROLL, ScreenFx.SNOW, drips = false,
    ),
    OBSIDIAN(
        "Obsidian", IconMaterial.OBSIDIAN, ThemeMode.GRAPHITE, IconMotion.NONE, TouchFx.SPARKS,
        ClockFont.SYNCOPATE, TextFont.MANROPE, ClockStyle.ROLL, ScreenFx.NONE, drips = false, sparkles = false,
    ),
    MOLTEN(
        "Molten", IconMaterial.MOLTEN, ThemeMode.EMBER, IconMotion.FLOAT, TouchFx.EMBERS,
        ClockFont.HONK, TextFont.SORA, ClockStyle.ROLL, ScreenFx.EMBERS,
    ),
    ROSE_GOLD(
        "Rose Gold", IconMaterial.ROSE_GOLD, ThemeMode.CANDY, IconMotion.BREATHE, TouchFx.HEARTS,
        ClockFont.KALNIA_GLAZE, TextFont.LEXEND, ClockStyle.ROLL, ScreenFx.GLITTER, drips = false,
    ),
    VOLT(
        "Volt", IconMaterial.VOLT, ThemeMode.GRID, IconMotion.WOBBLE, TouchFx.SPARKS,
        ClockFont.WORKBENCH, TextFont.RAJDHANI, ClockStyle.NEON, ScreenFx.SCANLINES,
    ),
    ;

    fun applyTo(s: LauncherSettings) = s.copy(
        material = material, theme = theme, iconMotion = motion, touchFx = touchFx, drips = drips, sparkles = sparkles,
        clockFont = clockFont, textFont = textFont, clockStyle = clockStyle, screenFx = screenFx,
    )

    fun matches(s: LauncherSettings) = s.material == material && s.theme == theme && s.iconMotion == motion &&
        s.touchFx == touchFx && s.clockFont == clockFont && s.screenFx == screenFx
}
