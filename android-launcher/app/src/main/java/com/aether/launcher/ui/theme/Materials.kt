package com.aether.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconLabel
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.LauncherSettings

/**
 * A metal. [ramp] runs top to bottom through the glyph: bright sky, then the dark "horizon
 * band" that makes a surface read as chrome, then a bright floor. Rolling the ramp up and
 * down over time is what makes the metal look liquid.
 */
@Immutable
data class ChromeMaterial(
    val ramp: List<Pair<Float, Color>>,
    /** Neon rim color, or null to give every app a rim in its own color. */
    val rim: Color?,
    val tileTop: Color,
    val tileBottom: Color,
    /** Light, mid and shadow tones for drips, droplets and chrome-drop particles. */
    val light: Color,
    val mid: Color,
    val dark: Color,
    val label: Color = Color(0xFFDDE2E9),
    /** Holo: the rim cycles through the rainbow instead of holding one color. */
    val iridescent: Boolean = false,
    /** How the glyph is filled; most metals pour [ramp] into it. */
    val fill: MaterialFill = MaterialFill.CHROME,
)

/** The ways a glyph can be filled. Anything but [CHROME] is animated or textured. */
enum class MaterialFill {
    CHROME,
    /** A nebula with stars twinkling inside the glyph. */
    GALAXY,
    /** Gamer RGB: the rainbow scrolls through the glyph. */
    RGB,
    /** No fill: the glyph is a glowing laser outline. */
    LASER,
    /** Chrome with flecks of glitter that catch the light. */
    GLITTER,
    /** Pink, cyan and violet plasma blobs drifting. */
    PLASMA,
    /** Glowing lava under a cracked dark crust. */
    LAVA,
    /** A carbon-fiber weave on the tile, chrome glyph. */
    CARBON,
}

private fun ramp(vararg colors: Long): List<Pair<Float, Color>> {
    val stops = floatArrayOf(0f, 0.18f, 0.38f, 0.48f, 0.55f, 0.72f, 0.86f, 1f)
    return colors.mapIndexed { i, c -> stops[i] to Color(c) }
}

object Materials {
    val LiquidChrome = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFE9EDF2, 0xFFB9C0C9, 0xFF3A3F47, 0xFF6E757F, 0xFFDDE2E8, 0xFFFFFFFF, 0xFF9AA1AA),
        rim = null,
        tileTop = Color(0xFF2A2D33), tileBottom = Color(0xFF0D0E11),
        light = Color(0xFFFFFFFF), mid = Color(0xFFB8BEC7), dark = Color(0xFF4A5059),
    )
    val DripGold = ChromeMaterial(
        ramp = ramp(0xFFFFFBE6, 0xFFFFE8A3, 0xFFE7B94A, 0xFF6B4210, 0xFF9C6A1C, 0xFFF6CF6A, 0xFFFFF1C1, 0xFFB98222),
        rim = Color(0xFFFFC94A),
        tileTop = Color(0xFF2B2418), tileBottom = Color(0xFF0E0B06),
        light = Color(0xFFFFF4C8), mid = Color(0xFFE9B949), dark = Color(0xFF7A4E12),
        label = Color(0xFFF3DFA8),
    )
    val Holo = ChromeMaterial(
        ramp = ramp(0xFFFFE3F7, 0xFFC9F0FF, 0xFFD9C8FF, 0xFF3A3A66, 0xFF7C86D0, 0xFFBFFFE9, 0xFFFFE6CF, 0xFFB6B0FF),
        rim = null,
        tileTop = Color(0xFF26243A), tileBottom = Color(0xFF0D0C17),
        light = Color(0xFFFFFFFF), mid = Color(0xFFD3C8FF), dark = Color(0xFF6A6FB8),
        label = Color(0xFFE6E0FF),
        iridescent = true,
    )
    val Toxic = ChromeMaterial(
        ramp = ramp(0xFFF4FFE0, 0xFFC8FF6A, 0xFF8BE22B, 0xFF1E4A0B, 0xFF3F7A16, 0xFFB6F54A, 0xFFEFFFD0, 0xFF6FB52A),
        rim = Color(0xFF9DFF2E),
        tileTop = Color(0xFF1C2A16), tileBottom = Color(0xFF070C05),
        light = Color(0xFFEFFFCF), mid = Color(0xFF9BEA3A), dark = Color(0xFF2F6A12),
        label = Color(0xFFD8FFA6),
    )
    val Ice = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFE3F6FF, 0xFFA9DFF7, 0xFF2F5E7A, 0xFF5C93B3, 0xFFC9EEFF, 0xFFFFFFFF, 0xFF8FC4DE),
        rim = Color(0xFF7FD8FF),
        tileTop = Color(0xFF1C2A35), tileBottom = Color(0xFF070D12),
        light = Color(0xFFFFFFFF), mid = Color(0xFFAEDDF5), dark = Color(0xFF3E7495),
        label = Color(0xFFD9F2FF),
    )
    val Obsidian = ChromeMaterial(
        ramp = ramp(0xFFC9CDD4, 0xFF7B8089, 0xFF3D4148, 0xFF08090B, 0xFF1B1E23, 0xFF5D626B, 0xFFADB2BA, 0xFF2A2D33),
        rim = Color(0xFF8E949D),
        tileTop = Color(0xFF15161A), tileBottom = Color(0xFF050506),
        light = Color(0xFFD5D9DF), mid = Color(0xFF6E737C), dark = Color(0xFF1A1C20),
        label = Color(0xFFB9BEC6),
    )
    val Bubblegum = ChromeMaterial(
        ramp = ramp(0xFFFFF0FA, 0xFFFFC2E8, 0xFFFF85CF, 0xFF7A1F5C, 0xFFC2479A, 0xFFFFA8DD, 0xFFFFE6F6, 0xFFE070B8),
        rim = Color(0xFFFF6EC7),
        tileTop = Color(0xFF331A2C), tileBottom = Color(0xFF120710),
        light = Color(0xFFFFF0FA), mid = Color(0xFFFF9AD8), dark = Color(0xFF8E2A6B),
        label = Color(0xFFFFD6F0),
    )
    val Molten = ChromeMaterial(
        ramp = ramp(0xFFFFF4D6, 0xFFFFC266, 0xFFFF7A1A, 0xFF4A0E04, 0xFF9C2A0A, 0xFFFF9A3D, 0xFFFFE0A8, 0xFFE0521A),
        rim = Color(0xFFFF5A1F),
        tileTop = Color(0xFF2E1610), tileBottom = Color(0xFF0E0504),
        light = Color(0xFFFFE9B8), mid = Color(0xFFFF8A2E), dark = Color(0xFF7A1E08),
        label = Color(0xFFFFD2A8),
    )
    val RoseGold = ChromeMaterial(
        ramp = ramp(0xFFFFF5F0, 0xFFFFD9CC, 0xFFE8A898, 0xFF5E2E28, 0xFF9A5A4E, 0xFFF2BBAA, 0xFFFFEDE6, 0xFFC98676),
        rim = Color(0xFFFFB3A1),
        tileTop = Color(0xFF2E2220), tileBottom = Color(0xFF100A09),
        light = Color(0xFFFFF1EB), mid = Color(0xFFEDB2A2), dark = Color(0xFF7E443A),
        label = Color(0xFFFFDDD3),
    )
    val Volt = ChromeMaterial(
        ramp = ramp(0xFFF0FFFF, 0xFFB8FBFF, 0xFF3EE6FF, 0xFF06323F, 0xFF0B7C99, 0xFF6FF2FF, 0xFFE0FFFF, 0xFF1FB8D6),
        rim = Color(0xFF29F2FF),
        tileTop = Color(0xFF0F2229), tileBottom = Color(0xFF03090C),
        light = Color(0xFFE6FFFF), mid = Color(0xFF52E8FF), dark = Color(0xFF0A5A70),
        label = Color(0xFFC8FAFF),
    )
    val Galaxy = ChromeMaterial(
        ramp = ramp(0xFFF2E6FF, 0xFFB98CFF, 0xFF6A3DE8, 0xFF1A0B3D, 0xFF3B1E8C, 0xFFE07BFF, 0xFFFFD6F5, 0xFF7E5BFF),
        rim = Color(0xFFB57CFF),
        tileTop = Color(0xFF160E2E), tileBottom = Color(0xFF05030D),
        light = Color(0xFFF4E8FF), mid = Color(0xFFA77BFF), dark = Color(0xFF2A1466),
        label = Color(0xFFE2D2FF),
        fill = MaterialFill.GALAXY,
    )
    val Rgb = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFFF4D6D, 0xFFFFC14D, 0xFF2B2B33, 0xFF4DFF88, 0xFF4DB8FF, 0xFFC44DFF, 0xFFFFFFFF),
        rim = null,
        tileTop = Color(0xFF16171C), tileBottom = Color(0xFF050507),
        light = Color(0xFFFFFFFF), mid = Color(0xFF9AA1FF), dark = Color(0xFF2A2D3A),
        label = Color(0xFFE6E8FF),
        iridescent = true,
        fill = MaterialFill.RGB,
    )
    val Laser = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFFF9CF2, 0xFFFF2BD6, 0xFF3D0033, 0xFF8A0074, 0xFFFF5CE1, 0xFFFFD6F8, 0xFFFF2BD6),
        rim = Color(0xFFFF2BD6),
        tileTop = Color(0xFF14060F), tileBottom = Color(0xFF040103),
        light = Color(0xFFFFE6FA), mid = Color(0xFFFF5CE1), dark = Color(0xFF6A0058),
        label = Color(0xFFFFB8F2),
        fill = MaterialFill.LASER,
    )
    val Glitter = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFFFE3F4, 0xFFE8B8FF, 0xFF4A3358, 0xFF9B7AB8, 0xFFF3D2FF, 0xFFFFFFFF, 0xFFC9A3E6),
        rim = Color(0xFFF0A8FF),
        tileTop = Color(0xFF241A2C), tileBottom = Color(0xFF0A070D),
        light = Color(0xFFFFFFFF), mid = Color(0xFFE2B8FF), dark = Color(0xFF5E4370),
        label = Color(0xFFF6DDFF),
        fill = MaterialFill.GLITTER,
    )
    val Plasma = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFF7DF9FF, 0xFFB04DFF, 0xFF1B0638, 0xFFFF3DA8, 0xFF7DF9FF, 0xFFFFFFFF, 0xFFB04DFF),
        rim = Color(0xFF7DF9FF),
        tileTop = Color(0xFF130A26), tileBottom = Color(0xFF04020A),
        light = Color(0xFFE8FFFF), mid = Color(0xFFB04DFF), dark = Color(0xFF34106B),
        label = Color(0xFFD9F9FF),
        fill = MaterialFill.PLASMA,
    )
    val Lava = ChromeMaterial(
        ramp = ramp(0xFFFFF6C8, 0xFFFFD04A, 0xFFFF7A12, 0xFF2A0602, 0xFF8C1C04, 0xFFFF5A12, 0xFFFFC94A, 0xFFE03A08),
        rim = Color(0xFFFF6A1A),
        tileTop = Color(0xFF241008), tileBottom = Color(0xFF0A0402),
        light = Color(0xFFFFE9A8), mid = Color(0xFFFF7A1A), dark = Color(0xFF5A1204),
        label = Color(0xFFFFC9A0),
        fill = MaterialFill.LAVA,
    )
    val Pearl = ChromeMaterial(
        ramp = ramp(0xFFFFFFFF, 0xFFFFF4FB, 0xFFE9E4FF, 0xFF8C8AA3, 0xFFC9D6E8, 0xFFFFF0F6, 0xFFFFFFFF, 0xFFDCD3F0),
        rim = null,
        tileTop = Color(0xFF2C2A33), tileBottom = Color(0xFF111015),
        light = Color(0xFFFFFFFF), mid = Color(0xFFE5DDF5), dark = Color(0xFF8A84A0),
        label = Color(0xFFF5F0FF),
        iridescent = true,
    )
    val Carbon = ChromeMaterial(
        ramp = ramp(0xFFF2F4F7, 0xFFC4C9D1, 0xFF8A9099, 0xFF1A1C20, 0xFF3A3E45, 0xFFB2B8C0, 0xFFE8EBEF, 0xFF6E747D),
        rim = Color(0xFFFF2E3A),
        tileTop = Color(0xFF1B1C1F), tileBottom = Color(0xFF08080A),
        light = Color(0xFFF2F4F7), mid = Color(0xFF9AA0A8), dark = Color(0xFF2C2F34),
        label = Color(0xFFE2E5EA),
        fill = MaterialFill.CARBON,
    )
}

fun materialFor(material: IconMaterial): ChromeMaterial? = when (material) {
    IconMaterial.LIQUID_CHROME -> Materials.LiquidChrome
    IconMaterial.DRIP_GOLD -> Materials.DripGold
    IconMaterial.HOLO -> Materials.Holo
    IconMaterial.TOXIC -> Materials.Toxic
    IconMaterial.ICE -> Materials.Ice
    IconMaterial.OBSIDIAN -> Materials.Obsidian
    IconMaterial.ORIGINAL -> null
    IconMaterial.BUBBLEGUM -> Materials.Bubblegum
    IconMaterial.MOLTEN -> Materials.Molten
    IconMaterial.ROSE_GOLD -> Materials.RoseGold
    IconMaterial.VOLT -> Materials.Volt
    IconMaterial.GALAXY -> Materials.Galaxy
    IconMaterial.RGB -> Materials.Rgb
    IconMaterial.LASER -> Materials.Laser
    IconMaterial.GLITTER -> Materials.Glitter
    IconMaterial.PLASMA -> Materials.Plasma
    IconMaterial.LAVA -> Materials.Lava
    IconMaterial.PEARL -> Materials.Pearl
    IconMaterial.CARBON -> Materials.Carbon
}

/** How icons look right now; provided once at the root so every icon reads the same look. */
@Immutable
data class IconLook(
    val material: ChromeMaterial?,
    val motion: IconMotion,
    val glow: Boolean,
    val drips: Boolean,
    val sparkles: Boolean,
    val living: Boolean = false,
    val shape: IconShape = IconShape.SQUIRCLE,
    val fx: Set<IconFx> = emptySet(),
    val labelStyle: IconLabel = IconLabel.AUTO,
    val labelSize: Int = 1,
    /** 0 calm .. 1 chaos: scales how big and how often things move. */
    val mood: Float = 0.5f,
    val useShine: Boolean = true,
    val gravity: Boolean = false,
) {
    /** Multiplier for motion amplitudes: 0.35 at calm, 1 in the middle, 1.9 at chaos. */
    val energy: Float get() = 0.35f + mood * 1.3f + (mood - 0.5f).coerceAtLeast(0f) * 0.3f

    companion object {
        fun from(s: LauncherSettings) = IconLook(
            materialFor(s.material), s.iconMotion, s.glowRings, s.drips, s.sparkles, s.livingIcons,
            s.iconShape, s.iconFx, s.labelStyle, s.labelSize, s.mood, s.useShine, s.gravity,
        )
    }
}

val LocalIconLook = staticCompositionLocalOf { IconLook.from(LauncherSettings()) }

/** Per-app material overrides (package name to material); apps not in it use the global look. */
val LocalAppMaterials = staticCompositionLocalOf<Map<String, IconMaterial>> { emptyMap() }

/**
 * Use-shine per package: above 0 the app is used a lot and gleams, below 0 it hasn't been
 * opened in weeks and has tarnished. Missing means neutral.
 */
val LocalShine = staticCompositionLocalOf<Map<String, Float>> { emptyMap() }

/**
 * Apps melted into the focus puddle right now (package keys). Empty when focus is off.
 */
val LocalMelted = staticCompositionLocalOf<Set<String>> { emptySet() }
