package com.aether.launcher.data

/** What every icon is made of. Everything except [ORIGINAL] turns the app's glyph into metal on a dark tile. */
enum class IconMaterial(val label: String) {
    LIQUID_CHROME("Liquid Chrome"),
    DRIP_GOLD("Drip Gold"),
    HOLO("Holo"),
    TOXIC("Toxic"),
    ICE("Ice"),
    OBSIDIAN("Obsidian"),
    ORIGINAL("Original icons"),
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
)

/**
 * One-tap looks from the idea book. A preset sets the material, background, motion and
 * touch effect together; it leaves layout choices (labels, buddy, parallax) alone.
 */
enum class Preset(
    val label: String,
    val material: IconMaterial,
    val theme: ThemeMode,
    val motion: IconMotion,
    val touchFx: TouchFx,
    val drips: Boolean = true,
    val sparkles: Boolean = true,
) {
    LIQUID_CHROME("Liquid Chrome", IconMaterial.LIQUID_CHROME, ThemeMode.GRAPHITE, IconMotion.WAVE, TouchFx.CHROME),
    DRIP_GOLD("Drip Gold", IconMaterial.DRIP_GOLD, ThemeMode.GRAPHITE, IconMotion.FLOAT, TouchFx.CHROME),
    HOLO_Y2K("Holo Y2K", IconMaterial.HOLO, ThemeMode.AURORA, IconMotion.ORBIT, TouchFx.STARDUST, drips = false),
    TOXIC_DRIP("Toxic Drip", IconMaterial.TOXIC, ThemeMode.NEON, IconMotion.JELLY, TouchFx.CHROME),
    ICE_CHROME("Ice Chrome", IconMaterial.ICE, ThemeMode.OCEAN, IconMotion.BREATHE, TouchFx.RIPPLE, drips = false),
    OBSIDIAN("Obsidian", IconMaterial.OBSIDIAN, ThemeMode.GRAPHITE, IconMotion.NONE, TouchFx.SPARKS, drips = false, sparkles = false),
    ;

    fun applyTo(s: LauncherSettings) = s.copy(
        material = material, theme = theme, iconMotion = motion, touchFx = touchFx, drips = drips, sparkles = sparkles,
    )

    fun matches(s: LauncherSettings) = s.material == material && s.theme == theme && s.iconMotion == motion && s.touchFx == touchFx
}
