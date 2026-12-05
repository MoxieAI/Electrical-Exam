package com.aether.launcher.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.ui.motion.mix
import com.aether.launcher.ui.motion.smoothstep
import java.time.LocalTime

/** Everything the animated sky needs. Palettes interpolate, so themes cross-fade. */
@Immutable
data class Palette(
    val skyTop: Color,
    val skyBottom: Color,
    val glow1: Color,
    val glow2: Color,
    val glow3: Color,
    val accent: Color,
    /** 0..1 starfield strength. */
    val stars: Float,
    /** 0..1 aurora ribbon strength. */
    val aurora: Float,
    /** 0 = paint our sky, 1 = let the system wallpaper show through. */
    val wallpaper: Float = 0f,
    /** 0..1 strength of a Y2K perspective grid on the floor. */
    val grid: Float = 0f,
)

fun lerp(a: Palette, b: Palette, t: Float) = Palette(
    skyTop = lerp(a.skyTop, b.skyTop, t),
    skyBottom = lerp(a.skyBottom, b.skyBottom, t),
    glow1 = lerp(a.glow1, b.glow1, t),
    glow2 = lerp(a.glow2, b.glow2, t),
    glow3 = lerp(a.glow3, b.glow3, t),
    accent = lerp(a.accent, b.accent, t),
    stars = mix(a.stars, b.stars, t),
    aurora = mix(a.aurora, b.aurora, t),
    wallpaper = mix(a.wallpaper, b.wallpaper, t),
    grid = mix(a.grid, b.grid, t),
)

object Palettes {
    /** Charcoal and silver dust: the backdrop that makes chrome icons pop. */
    val Graphite = Palette(
        Color(0xFF1C1E23), Color(0xFF08090B),
        Color(0xFF8C95A8), Color(0xFF4E5666), Color(0xFFB4BBC8),
        accent = Color(0xFFE3E8EF), stars = 0.5f, aurora = 0f,
    )
    val Night = Palette(
        Color(0xFF03060F), Color(0xFF0B1638),
        Color(0xFF00F5A0), Color(0xFF00C2FF), Color(0xFF7B2FF7),
        accent = Color(0xFF5CFFD0), stars = 1f, aurora = 1f,
    )
    val Dawn = Palette(
        Color(0xFF2A1B54), Color(0xFFF08A6C),
        Color(0xFFFF9A8B), Color(0xFFFFD27F), Color(0xFFA78BFA),
        accent = Color(0xFFFFC09F), stars = 0.35f, aurora = 0.25f,
    )
    val Day = Palette(
        Color(0xFF16448F), Color(0xFF3EA6E0),
        Color(0xFF7FE0FF), Color(0xFFB5F2FF), Color(0xFF6E8BFF),
        accent = Color(0xFFFFF1B8), stars = 0f, aurora = 0.12f,
    )
    val Sunset = Palette(
        Color(0xFF1E0F45), Color(0xFFE8566C),
        Color(0xFFFF8E53), Color(0xFFFE6B8B), Color(0xFF8E2DE2),
        accent = Color(0xFFFFB199), stars = 0.45f, aurora = 0.35f,
    )
    val Ocean = Palette(
        Color(0xFF02101D), Color(0xFF033F5C),
        Color(0xFF00C9A7), Color(0xFF0096C7), Color(0xFF48CAE4),
        accent = Color(0xFF7DF9FF), stars = 0.4f, aurora = 0.5f,
    )
    val Neon = Palette(
        Color(0xFF0B0120), Color(0xFF26004D),
        Color(0xFFFF00E5), Color(0xFF00F0FF), Color(0xFF7A00FF),
        accent = Color(0xFFFF5CE1), stars = 0.8f, aurora = 0.75f,
    )
    /** Pink-to-violet dusk for the sweet looks. */
    val Candy = Palette(
        Color(0xFF1A0B24), Color(0xFF4A1248),
        Color(0xFFFF6EC7), Color(0xFFFFA8D9), Color(0xFF9D5CFF),
        accent = Color(0xFFFF9AD8), stars = 0.6f, aurora = 0.2f,
    )
    /** Charcoal lit from below by a lava glow. */
    val Ember = Palette(
        Color(0xFF120806), Color(0xFF2A0E06),
        Color(0xFFFF5A1F), Color(0xFFFF9A3D), Color(0xFF8A1A08),
        accent = Color(0xFFFFA45C), stars = 0.25f, aurora = 0f,
    )
    /** Deep blue-black with a glowing perspective grid: 2001 screensaver energy. */
    val Grid = Palette(
        Color(0xFF02040C), Color(0xFF071A2E),
        Color(0xFF00E5FF), Color(0xFF7A00FF), Color(0xFF00FFA3),
        accent = Color(0xFF29F2FF), stars = 0.7f, aurora = 0f, grid = 1f,
    )
    val Wallpaper = Night.copy(stars = 0.3f, aurora = 0.15f, wallpaper = 1f, accent = Color(0xFFE6F0FF))
}

private val dayCycle = listOf(
    0f to Palettes.Night,
    5f to Palettes.Night,
    6.5f to Palettes.Dawn,
    8.5f to Palettes.Day,
    16.5f to Palettes.Day,
    18.5f to Palettes.Sunset,
    20.5f to Palettes.Night,
    24f to Palettes.Night,
)

fun paletteForTimeOfDay(hour: Float): Palette {
    val h = ((hour % 24f) + 24f) % 24f
    for (i in 0 until dayCycle.size - 1) {
        val (h0, p0) = dayCycle[i]
        val (h1, p1) = dayCycle[i + 1]
        if (h in h0..h1) return lerp(p0, p1, smoothstep((h - h0) / (h1 - h0)))
    }
    return Palettes.Night
}

fun paletteFor(mode: ThemeMode, hour: Float): Palette = when (mode) {
    ThemeMode.GRAPHITE -> Palettes.Graphite
    ThemeMode.AUTO -> paletteForTimeOfDay(hour)
    ThemeMode.AURORA -> Palettes.Night
    ThemeMode.SUNSET -> Palettes.Sunset
    ThemeMode.OCEAN -> Palettes.Ocean
    ThemeMode.NEON -> Palettes.Neon
    ThemeMode.WALLPAPER -> Palettes.Wallpaper
    ThemeMode.CANDY -> Palettes.Candy
    ThemeMode.EMBER -> Palettes.Ember
    ThemeMode.GRID -> Palettes.Grid
}

fun currentHour(): Float = LocalTime.now().let { it.hour + it.minute / 60f }

/**
 * Cross-fades to each new [target]. Returned as State so the background reads it while
 * drawing, which keeps a 1.4 s fade from recomposing the whole screen every frame.
 */
@Composable
fun rememberAnimatedPalette(target: Palette): State<Palette> {
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target == to) return@LaunchedEffect
        from = lerp(from, to, progress.value)
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1400))
    }
    return remember { derivedStateOf { lerp(from, to, progress.value) } }
}
