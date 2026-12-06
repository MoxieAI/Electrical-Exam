package com.aether.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.aether.launcher.R
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.TextFont
import com.aether.launcher.system.BatteryState
import com.aether.launcher.ui.motion.LocalAnimTime
import kotlin.math.roundToInt
import kotlin.math.sin

/** The text font chosen in settings, for labels, the date line and search. Null = system. */
val LocalTextFamily = staticCompositionLocalOf<FontFamily?> { null }

private val TextWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** A family that has every weight we use; variable fonts get each weight from their wght axis. */
fun textFamily(font: TextFont): FontFamily? {
    fun variable(res: Int) = FontFamily(
        TextWeights.map { w -> Font(res, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))) },
    )
    return when (font) {
        TextFont.SYSTEM -> null
        TextFont.SPACE_GROTESK -> variable(R.font.text_space_grotesk)
        TextFont.SYNE -> variable(R.font.text_syne)
        TextFont.OUTFIT -> variable(R.font.text_outfit)
        TextFont.FREDOKA -> variable(R.font.text_fredoka)
        TextFont.CHAKRA_PETCH -> FontFamily(Font(R.font.text_chakra_petch))
        TextFont.EXO_2 -> variable(R.font.text_exo_2)
        TextFont.MANROPE -> variable(R.font.text_manrope)
        TextFont.SORA -> variable(R.font.text_sora)
        TextFont.LEXEND -> variable(R.font.text_lexend)
        TextFont.RAJDHANI -> FontFamily(Font(R.font.text_rajdhani))
        TextFont.UNCIAL_ANTIQUA -> FontFamily(Font(R.font.text_uncial_antiqua))
        TextFont.STARDOS_STENCIL -> FontFamily(Font(R.font.text_stardos_stencil))
        TextFont.SHARE_TECH_MONO -> FontFamily(Font(R.font.text_share_tech_mono))
        TextFont.SNIGLET -> FontFamily(Font(R.font.text_sniglet))
        TextFont.QUICKSAND -> variable(R.font.text_quicksand)
        TextFont.BEBAS_NEUE -> FontFamily(Font(R.font.text_bebas_neue))
        TextFont.CHEWY -> FontFamily(Font(R.font.text_chewy))
        TextFont.SPECIAL_ELITE -> FontFamily(Font(R.font.text_special_elite))
        TextFont.GRENZE_GOTISCH -> variable(R.font.text_grenze_gotisch)
    }
}

/** How big each clock face is drawn, so they all fill about the same width. */
fun clockScale(font: ClockFont): Float = when (font) {
    ClockFont.CLASSIC -> 1f
    ClockFont.CLIMATE_CRISIS -> 0.78f
    ClockFont.TILT_PRISM -> 0.86f
    ClockFont.RUBIK_WET_PAINT -> 0.86f
    ClockFont.RUBIK_BUBBLES -> 0.84f
    ClockFont.CREEPSTER -> 1f
    ClockFont.SYNCOPATE -> 0.62f
    ClockFont.HONK -> 0.9f
    ClockFont.KALNIA_GLAZE -> 0.9f
    ClockFont.WORKBENCH -> 0.9f
    ClockFont.MONOTON -> 0.74f
    ClockFont.ORBITRON -> 0.74f
    ClockFont.UNBOUNDED -> 0.72f
    ClockFont.CINZEL_DECORATIVE -> 0.8f
    ClockFont.UNIFRAKTUR -> 1f
    ClockFont.BLACK_OPS -> 0.86f
    ClockFont.MAJOR_MONO -> 0.7f
    ClockFont.CHERRY_BOMB -> 0.86f
    ClockFont.PACIFICO -> 0.84f
    ClockFont.RUBIK_GLITCH -> 0.84f
    ClockFont.BANGERS -> 1.04f
    ClockFont.LUCKIEST_GUY -> 0.86f
    ClockFont.PERMANENT_MARKER -> 0.92f
    ClockFont.METAL_MANIA -> 1f
    ClockFont.PIRATA_ONE -> 1.04f
}

/** Color fonts carry their own colors, so the chrome fill is skipped for them. */
fun isColorFont(font: ClockFont) = font == ClockFont.HONK || font == ClockFont.KALNIA_GLAZE

private fun varFont(res: Int, vararg axes: Pair<String, Float>) = FontFamily(
    Font(res, variationSettings = FontVariation.Settings(*axes.map { (k, v) -> FontVariation.Setting(k, v) }.toTypedArray())),
)

/**
 * The clock's font family, with "living" axes wired to the phone. Axis values snap to
 * steps, so the clock only re-lays out when a step changes (a few times a second at most),
 * and Compose caches each step's typeface.
 */
@Composable
fun rememberClockFamily(font: ClockFont, battery: State<BatteryState>, tilt: State<Offset>): FontFamily? {
    val time = LocalAnimTime.current
    // One number per font that captures its current living state.
    val step by remember(font) {
        derivedStateOf {
            val b = battery.value
            when (font) {
                // 1979 = solid ice, 2050 = melted: the clock melts as the battery drains.
                ClockFont.CLIMATE_CRISIS -> if (b.percent < 0) 0 else ((100 - b.percent) / 5f).roundToInt()
                // Letters turn as you tilt the phone, in 3° steps.
                ClockFont.TILT_PRISM -> {
                    val t = tilt.value
                    ((t.x * 15f).roundToInt().coerceIn(-15, 15) + 15) * 31 + ((t.y * 15f).roundToInt().coerceIn(-15, 15) + 15)
                }
                // Bolder as it charges.
                ClockFont.UNBOUNDED -> if (b.percent < 0) 10 else (b.percent / 10f).roundToInt()
                // Slowly morphs between shapes.
                ClockFont.HONK -> ((sin(time.value * 0.25f) * 0.5f + 0.5f) * 15f).roundToInt()
                // CRT bleed pulses while charging.
                ClockFont.WORKBENCH -> if (b.charging) ((sin(time.value * 2f) * 0.5f + 0.5f) * 5f).roundToInt() + 1 else 0
                else -> 0
            }
        }
    }
    return remember(font, step) { clockFamily(font, step) }
}

/** A clock face's family at one living [step] (see [rememberClockFamily]). */
fun clockFamily(font: ClockFont, step: Int): FontFamily? = when (font) {
    ClockFont.CLASSIC -> null
    ClockFont.CLIMATE_CRISIS -> varFont(R.font.clock_climate_crisis, "YEAR" to 1979f + step * 71f / 20f)
    ClockFont.TILT_PRISM -> {
        val x = step / 31 - 15
        val y = step % 31 - 15
        // Tilting toward you rotates around X; side to side around Y.
        varFont(R.font.clock_tilt_prism, "XROT" to (y * 3f).coerceIn(-45f, 45f), "YROT" to (-x * 3f).coerceIn(-45f, 45f))
    }
    ClockFont.RUBIK_WET_PAINT -> FontFamily(Font(R.font.clock_rubik_wet_paint))
    ClockFont.RUBIK_BUBBLES -> FontFamily(Font(R.font.clock_rubik_bubbles))
    ClockFont.CREEPSTER -> FontFamily(Font(R.font.clock_creepster))
    ClockFont.SYNCOPATE -> FontFamily(Font(R.font.clock_syncopate))
    ClockFont.HONK -> varFont(R.font.clock_honk, "MORF" to step * 3f, "SHLN" to 50f)
    ClockFont.KALNIA_GLAZE -> varFont(R.font.clock_kalnia_glaze, "wght" to 600f)
    ClockFont.WORKBENCH -> varFont(R.font.clock_workbench, "SCAN" to 40f, "BLED" to step * 16f)
    ClockFont.MONOTON -> FontFamily(Font(R.font.clock_monoton))
    ClockFont.ORBITRON -> FontFamily(Font(R.font.clock_orbitron))
    ClockFont.UNBOUNDED -> varFont(R.font.clock_unbounded, "wght" to 200f + step * 70f)
    ClockFont.CINZEL_DECORATIVE -> FontFamily(Font(R.font.clock_cinzel_decorative))
    ClockFont.UNIFRAKTUR -> FontFamily(Font(R.font.clock_unifraktur))
    ClockFont.BLACK_OPS -> FontFamily(Font(R.font.clock_black_ops))
    ClockFont.MAJOR_MONO -> FontFamily(Font(R.font.clock_major_mono))
    ClockFont.CHERRY_BOMB -> FontFamily(Font(R.font.clock_cherry_bomb))
    ClockFont.PACIFICO -> FontFamily(Font(R.font.clock_pacifico))
    ClockFont.RUBIK_GLITCH -> FontFamily(Font(R.font.clock_rubik_glitch))
    ClockFont.BANGERS -> FontFamily(Font(R.font.clock_bangers))
    ClockFont.LUCKIEST_GUY -> FontFamily(Font(R.font.clock_luckiest_guy))
    ClockFont.PERMANENT_MARKER -> FontFamily(Font(R.font.clock_permanent_marker))
    ClockFont.METAL_MANIA -> FontFamily(Font(R.font.clock_metal_mania))
    ClockFont.PIRATA_ONE -> FontFamily(Font(R.font.clock_pirata_one))
}

/** A representative still of each face, for previews in settings. */
fun clockPreviewFamily(font: ClockFont): FontFamily? = clockFamily(
    font,
    when (font) {
        ClockFont.CLIMATE_CRISIS -> 6
        ClockFont.TILT_PRISM -> 18 * 31 + 13
        ClockFont.UNBOUNDED -> 8
        ClockFont.HONK -> 6
        else -> 0
    },
)

/** This style in the chosen text font, so every label, sheet and card wears it. */
val androidx.compose.ui.text.TextStyle.themed: androidx.compose.ui.text.TextStyle
    @Composable @androidx.compose.runtime.ReadOnlyComposable
    get() = LocalTextFamily.current?.let { copy(fontFamily = it) } ?: this
