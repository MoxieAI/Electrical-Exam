package com.aether.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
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
)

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
}

fun materialFor(material: IconMaterial): ChromeMaterial? = when (material) {
    IconMaterial.LIQUID_CHROME -> Materials.LiquidChrome
    IconMaterial.DRIP_GOLD -> Materials.DripGold
    IconMaterial.HOLO -> Materials.Holo
    IconMaterial.TOXIC -> Materials.Toxic
    IconMaterial.ICE -> Materials.Ice
    IconMaterial.OBSIDIAN -> Materials.Obsidian
    IconMaterial.ORIGINAL -> null
}

/** How icons look right now; provided once at the root so every icon reads the same look. */
@Immutable
data class IconLook(
    val material: ChromeMaterial?,
    val motion: IconMotion,
    val glow: Boolean,
    val drips: Boolean,
    val sparkles: Boolean,
) {
    companion object {
        fun from(s: LauncherSettings) = IconLook(materialFor(s.material), s.iconMotion, s.glowRings, s.drips, s.sparkles)
    }
}

val LocalIconLook = staticCompositionLocalOf { IconLook.from(LauncherSettings()) }
