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
    /** 0..1 a spiral galaxy turning behind everything. */
    val galaxy: Float = 0f,
    /** 0..1 a pool of liquid chrome with ripples. */
    val liquid: Float = 0f,
    /** 0..1 stars streaking past at warp speed. */
    val warp: Float = 0f,
    /** 0..1 lava-lamp blobs rising and falling. */
    val lava: Float = 0f,
    /** 0..1 a gamer RGB wave across the screen. */
    val rgb: Float = 0f,
    /** 0..1 falling green code. */
    val matrix: Float = 0f,
    /** 0..1 a turning magic circle of runes. */
    val arcane: Float = 0f,
    /** 0..1 a radar sweep over a tactical map. */
    val radar: Float = 0f,
    /** 0..1 graph paper with live plots. */
    val blueprint: Float = 0f,
    /** 0..1 a magical-girl moon, ribbons and twinkles. */
    val sparkle: Float = 0f,
    /** 0..1 pink satin folds and polka dots. */
    val silk: Float = 0f,
    /** 0..1 cracked black glass and barbed wire. */
    val shatter: Float = 0f,
    /** 0..1 a cartoon sunburst with puffy clouds. */
    val toon: Float = 0f,
    /** 0..1 a punk collage of torn paper and spray paint. */
    val zine: Float = 0f,
    /** 0..1 a gothic night: moon, spires, bats and fog. */
    val gothic: Float = 0f,
    /** 0..1 a pumpkin patch under a harvest moon. */
    val harvest: Float = 0f,
    /** 0..1 clouds of Holi color powder. */
    val holi: Float = 0f,
    /** 0..1 a rose sky of heart balloons. */
    val valentine: Float = 0f,
    /** 0..1 a snowy Christmas eve with a lit tree. */
    val xmas: Float = 0f,
    /** 0..1 diyas, a rangoli and fireworks. */
    val diwali: Float = 0f,
    /** 0..1 a menorah under a blue night. */
    val hanukkah: Float = 0f,
    /** 0..1 a kinara and woven kente light. */
    val kwanzaa: Float = 0f,
    /** 0..1 red lanterns and a dragon. */
    val lunar: Float = 0f,
    /** 0..1 a snack-bar counter of floating treats. */
    val diner: Float = 0f,
    /** 0..1 a bright sky with clouds and a little plane. */
    val skies: Float = 0f,
    /** 0..1 a highway at night with city lights. */
    val highway: Float = 0f,
    /** 0..1 a savanna sunset with acacias and a herd. */
    val safari: Float = 0f,
    /** 0..1 planets turning around the sun. */
    val orrery: Float = 0f,
    /** 0..1 constellations over a hill and a telescope. */
    val stargaze: Float = 0f,
    /** 0..1 pyramids on desert dunes. */
    val dunes: Float = 0f,
    /** 0..1 an explorer's map and a turning globe. */
    val atlas: Float = 0f,
    /** 0..1 a circuit board with running pulses. */
    val circuit: Float = 0f,
    /** 0..1 a forest glade with sunbeams. */
    val forest: Float = 0f,
    /** 0..1 a coral reef with light rays and kelp. */
    val reef: Float = 0f,
    /** 0..1 a valley of dinosaurs and a smoking volcano. */
    val dino: Float = 0f,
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
    galaxy = mix(a.galaxy, b.galaxy, t),
    liquid = mix(a.liquid, b.liquid, t),
    warp = mix(a.warp, b.warp, t),
    lava = mix(a.lava, b.lava, t),
    rgb = mix(a.rgb, b.rgb, t),
    matrix = mix(a.matrix, b.matrix, t),
    arcane = mix(a.arcane, b.arcane, t),
    radar = mix(a.radar, b.radar, t),
    blueprint = mix(a.blueprint, b.blueprint, t),
    sparkle = mix(a.sparkle, b.sparkle, t),
    silk = mix(a.silk, b.silk, t),
    shatter = mix(a.shatter, b.shatter, t),
    toon = mix(a.toon, b.toon, t),
    zine = mix(a.zine, b.zine, t),
    gothic = mix(a.gothic, b.gothic, t),
    harvest = mix(a.harvest, b.harvest, t),
    holi = mix(a.holi, b.holi, t),
    valentine = mix(a.valentine, b.valentine, t),
    xmas = mix(a.xmas, b.xmas, t),
    diwali = mix(a.diwali, b.diwali, t),
    hanukkah = mix(a.hanukkah, b.hanukkah, t),
    kwanzaa = mix(a.kwanzaa, b.kwanzaa, t),
    lunar = mix(a.lunar, b.lunar, t),
    diner = mix(a.diner, b.diner, t),
    skies = mix(a.skies, b.skies, t),
    highway = mix(a.highway, b.highway, t),
    safari = mix(a.safari, b.safari, t),
    orrery = mix(a.orrery, b.orrery, t),
    stargaze = mix(a.stargaze, b.stargaze, t),
    dunes = mix(a.dunes, b.dunes, t),
    atlas = mix(a.atlas, b.atlas, t),
    circuit = mix(a.circuit, b.circuit, t),
    forest = mix(a.forest, b.forest, t),
    reef = mix(a.reef, b.reef, t),
    dino = mix(a.dino, b.dino, t),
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
    val Galaxy = Palette(
        Color(0xFF05020F), Color(0xFF140A2E),
        Color(0xFFB04DFF), Color(0xFFFF6EC7), Color(0xFF4DE1FF),
        accent = Color(0xFFD9B8FF), stars = 1f, aurora = 0f, galaxy = 1f,
    )
    val Liquid = Palette(
        Color(0xFF15181D), Color(0xFF05060A),
        Color(0xFF9AA3AE), Color(0xFF5A6270), Color(0xFFDDE2E9),
        accent = Color(0xFFF2F5F9), stars = 0.2f, aurora = 0f, liquid = 1f,
    )
    val Warp = Palette(
        Color(0xFF000000), Color(0xFF060A1A),
        Color(0xFF3D5AFE), Color(0xFF00E5FF), Color(0xFFB388FF),
        accent = Color(0xFFB3E5FF), stars = 0f, aurora = 0f, warp = 1f,
    )
    val LavaLamp = Palette(
        Color(0xFF2A0730), Color(0xFF12020F),
        Color(0xFFFF4FA3), Color(0xFFFF8A3D), Color(0xFFB04DFF),
        accent = Color(0xFFFF8AC2), stars = 0f, aurora = 0f, lava = 1f,
    )
    val Rgb = Palette(
        Color(0xFF07070B), Color(0xFF0E0E16),
        Color(0xFFFF2E63), Color(0xFF08D9D6), Color(0xFF7A00FF),
        accent = Color(0xFF08D9D6), stars = 0.2f, aurora = 0f, rgb = 1f,
    )
    val Matrix = Palette(
        Color(0xFF000400), Color(0xFF001A08),
        Color(0xFF00FF66), Color(0xFF00B347), Color(0xFF66FF99),
        accent = Color(0xFF66FF99), stars = 0f, aurora = 0f, matrix = 1f,
    )
    val Arcane = Palette(
        Color(0xFF0B0620), Color(0xFF1E0F3D),
        Color(0xFF8A5CFF), Color(0xFFFFC857), Color(0xFF3DD6FF),
        accent = Color(0xFFFFD27A), stars = 0.9f, aurora = 0.15f, arcane = 1f,
    )
    val Radar = Palette(
        Color(0xFF040805), Color(0xFF0C1A0F),
        Color(0xFF3DFF7A), Color(0xFF1F7A3A), Color(0xFFB5A642),
        accent = Color(0xFF7CFF9E), stars = 0.1f, aurora = 0f, radar = 1f,
    )
    val Blueprint = Palette(
        Color(0xFF0B2A5C), Color(0xFF051634),
        Color(0xFF7FC8FF), Color(0xFF3D7BD9), Color(0xFFFFD166),
        accent = Color(0xFFBFE6FF), stars = 0f, aurora = 0f, blueprint = 1f,
    )
    val Sparkle = Palette(
        Color(0xFF2E1660), Color(0xFFC0569E),
        Color(0xFFFF7EDB), Color(0xFF9AE6FF), Color(0xFFFFF07A),
        accent = Color(0xFFFFB8EC), stars = 0.8f, aurora = 0f, sparkle = 1f,
    )
    val Silk = Palette(
        Color(0xFF4A1230), Color(0xFFC94F86),
        Color(0xFFFFB3D1), Color(0xFFFF6FA8), Color(0xFFFFE3EE),
        accent = Color(0xFFFFC2DC), stars = 0.15f, aurora = 0f, silk = 1f,
    )
    val Shatter = Palette(
        Color(0xFF080808), Color(0xFF170004),
        Color(0xFFFF1E3C), Color(0xFF5A0010), Color(0xFF8A8A8A),
        accent = Color(0xFFFF2E4D), stars = 0f, aurora = 0f, shatter = 1f,
    )
    val Toon = Palette(
        Color(0xFF1560C8), Color(0xFF4CB8F5),
        Color(0xFFFFE066), Color(0xFFFF6B6B), Color(0xFF6BFFB8),
        accent = Color(0xFFFFD84F), stars = 0f, aurora = 0f, toon = 1f,
    )
    val Zine = Palette(
        Color(0xFF141414), Color(0xFF242424),
        Color(0xFFFF2FA0), Color(0xFFCCFF00), Color(0xFF00E1FF),
        accent = Color(0xFFFF2FA0), stars = 0f, aurora = 0f, zine = 1f,
    )
    val Gothic = Palette(
        Color(0xFF06030C), Color(0xFF1A0B24),
        Color(0xFF7A1FA2), Color(0xFFB0102A), Color(0xFF4B3B78),
        accent = Color(0xFFC9A9FF), stars = 0.7f, aurora = 0f, gothic = 1f,
    )
    val Harvest = Palette(
        Color(0xFF12061E), Color(0xFF3A1430),
        Color(0xFFFF7A1A), Color(0xFF8A2BE2), Color(0xFF5CFF6A),
        accent = Color(0xFFFF8C2B), stars = 0.6f, aurora = 0f, harvest = 1f,
    )
    val Holi = Palette(
        Color(0xFF4A0F6A), Color(0xFFD9512A),
        Color(0xFFFF2E9A), Color(0xFF00C2FF), Color(0xFFFFD000),
        accent = Color(0xFFFF2E9A), stars = 0f, aurora = 0f, holi = 1f,
    )
    val Valentine = Palette(
        Color(0xFF3A0618), Color(0xFFB0124A),
        Color(0xFFFF4F8B), Color(0xFFFF9EC2), Color(0xFFFFD1E0),
        accent = Color(0xFFFF6FA0), stars = 0.25f, aurora = 0f, valentine = 1f,
    )
    val Xmas = Palette(
        Color(0xFF040B24), Color(0xFF123A5E),
        Color(0xFFE0203C), Color(0xFF1FAF5A), Color(0xFFFFD36B),
        accent = Color(0xFFFFD36B), stars = 0.8f, aurora = 0f, xmas = 1f,
    )
    val Diwali = Palette(
        Color(0xFF0D0626), Color(0xFF3B0F4A),
        Color(0xFFFFB020), Color(0xFFFF3D7F), Color(0xFF7A3BFF),
        accent = Color(0xFFFFC24A), stars = 0.7f, aurora = 0f, diwali = 1f,
    )
    val Hanukkah = Palette(
        Color(0xFF040C2E), Color(0xFF0E2A6B),
        Color(0xFF4FA8FF), Color(0xFFD9E6FF), Color(0xFFFFD36B),
        accent = Color(0xFF8CC8FF), stars = 1f, aurora = 0f, hanukkah = 1f,
    )
    val Kwanzaa = Palette(
        Color(0xFF120806), Color(0xFF3A1408),
        Color(0xFFE0262B), Color(0xFF1E9E48), Color(0xFFFFB830),
        accent = Color(0xFFFFB830), stars = 0.4f, aurora = 0f, kwanzaa = 1f,
    )
    val Lunar = Palette(
        Color(0xFF2A0306), Color(0xFF7A0E14),
        Color(0xFFFF3B2F), Color(0xFFFFC23D), Color(0xFFFF8A3D),
        accent = Color(0xFFFFC23D), stars = 0.3f, aurora = 0f, lunar = 1f,
    )
    val Diner = Palette(
        Color(0xFFFF9EC8), Color(0xFFFFE3B0),
        Color(0xFFFF5FA2), Color(0xFF5FD3FF), Color(0xFFFFD84F),
        accent = Color(0xFFFF4F8E), stars = 0f, aurora = 0f, diner = 1f,
    )
    val Skies = Palette(
        Color(0xFF2E8BFF), Color(0xFFBFE6FF),
        Color(0xFFFFFFFF), Color(0xFFFFD66B), Color(0xFF7FD0FF),
        accent = Color(0xFFFF5A4E), stars = 0f, aurora = 0f, skies = 1f,
    )
    val Highway = Palette(
        Color(0xFF05040F), Color(0xFF2A1240),
        Color(0xFFFF2E63), Color(0xFF2EE6FF), Color(0xFFFFB020),
        accent = Color(0xFFFF2E63), stars = 0.35f, aurora = 0f, highway = 1f,
    )
    val Safari = Palette(
        Color(0xFF3A1A4A), Color(0xFFFF9A3C),
        Color(0xFFFFB347), Color(0xFFFF6A3D), Color(0xFFFFE08A),
        accent = Color(0xFFFFB347), stars = 0.15f, aurora = 0f, safari = 1f,
    )
    val Orrery = Palette(
        Color(0xFF02030C), Color(0xFF0E1638),
        Color(0xFFFFB347), Color(0xFF4FA8FF), Color(0xFFB57BFF),
        accent = Color(0xFFFFC870), stars = 1f, aurora = 0f, orrery = 1f,
    )
    val Stargaze = Palette(
        Color(0xFF01030E), Color(0xFF0B1E4A),
        Color(0xFF6F8CFF), Color(0xFFB0C8FF), Color(0xFF7A4BFF),
        accent = Color(0xFFCFE0FF), stars = 1f, aurora = 0.2f, stargaze = 1f,
    )
    val Dunes = Palette(
        Color(0xFFFF8A3D), Color(0xFFFFE0A3),
        Color(0xFFFFD36B), Color(0xFFFF9A3C), Color(0xFFE0B04A),
        accent = Color(0xFFFFC24A), stars = 0f, aurora = 0f, dunes = 1f,
    )
    val Atlas = Palette(
        Color(0xFF0B3A5C), Color(0xFF2A7FA8),
        Color(0xFFF2DCA8), Color(0xFF6FD39A), Color(0xFFFF7A5A),
        accent = Color(0xFFF2DCA8), stars = 0.1f, aurora = 0f, atlas = 1f,
    )
    val Circuit = Palette(
        Color(0xFF021410), Color(0xFF062E26),
        Color(0xFF2EFFB0), Color(0xFF00C2FF), Color(0xFFFFC23D),
        accent = Color(0xFF2EFFB0), stars = 0f, aurora = 0f, circuit = 1f,
    )
    val Forest = Palette(
        Color(0xFF0E2A1C), Color(0xFF3F6B2E),
        Color(0xFFB8FF7A), Color(0xFFFFE08A), Color(0xFF4FD18B),
        accent = Color(0xFFB8FF7A), stars = 0f, aurora = 0f, forest = 1f,
    )
    val Reef = Palette(
        Color(0xFF00A6C8), Color(0xFF032A5C),
        Color(0xFF5FFFE0), Color(0xFFFF7A9A), Color(0xFFFFD84F),
        accent = Color(0xFF5FFFE0), stars = 0f, aurora = 0f, reef = 1f,
    )
    val Dino = Palette(
        Color(0xFFFF7A3D), Color(0xFF6B8F3A),
        Color(0xFFFFB347), Color(0xFF8FD14F), Color(0xFFFF4F2E),
        accent = Color(0xFFFFB347), stars = 0f, aurora = 0f, dino = 1f,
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
    ThemeMode.GALAXY -> Palettes.Galaxy
    ThemeMode.LIQUID -> Palettes.Liquid
    ThemeMode.WARP -> Palettes.Warp
    ThemeMode.LAVA_LAMP -> Palettes.LavaLamp
    ThemeMode.RGB -> Palettes.Rgb
    ThemeMode.MATRIX -> Palettes.Matrix
    ThemeMode.ARCANE -> Palettes.Arcane
    ThemeMode.RADAR -> Palettes.Radar
    ThemeMode.BLUEPRINT -> Palettes.Blueprint
    ThemeMode.SPARKLE -> Palettes.Sparkle
    ThemeMode.SILK -> Palettes.Silk
    ThemeMode.SHATTER -> Palettes.Shatter
    ThemeMode.TOON -> Palettes.Toon
    ThemeMode.ZINE -> Palettes.Zine
    ThemeMode.GOTHIC -> Palettes.Gothic
    ThemeMode.HARVEST -> Palettes.Harvest
    ThemeMode.HOLI -> Palettes.Holi
    ThemeMode.VALENTINE -> Palettes.Valentine
    ThemeMode.WINTER_NIGHT -> Palettes.Xmas
    ThemeMode.DIWALI -> Palettes.Diwali
    ThemeMode.HANUKKAH -> Palettes.Hanukkah
    ThemeMode.KWANZAA -> Palettes.Kwanzaa
    ThemeMode.LUNAR -> Palettes.Lunar
    ThemeMode.DINER -> Palettes.Diner
    ThemeMode.SKIES -> Palettes.Skies
    ThemeMode.HIGHWAY -> Palettes.Highway
    ThemeMode.SAFARI -> Palettes.Safari
    ThemeMode.ORRERY -> Palettes.Orrery
    ThemeMode.STARGAZE -> Palettes.Stargaze
    ThemeMode.DUNES -> Palettes.Dunes
    ThemeMode.ATLAS -> Palettes.Atlas
    ThemeMode.CIRCUIT -> Palettes.Circuit
    ThemeMode.FOREST -> Palettes.Forest
    ThemeMode.REEF -> Palettes.Reef
    ThemeMode.DINO -> Palettes.Dino
}

/** Pins the time of day for the picture tests, so a buddy isn't asleep because they ran at night. */
internal var fixedHour: Float? = null

fun currentHour(): Float = fixedHour ?: LocalTime.now().let { it.hour + it.minute / 60f }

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

/** The palette leaning toward [color] (the album art of the song playing). */
fun Palette.tintedBy(color: Color, amount: Float = 0.55f) = copy(
    accent = color,
    glow1 = androidx.compose.ui.graphics.lerp(glow1, color, amount),
    glow2 = androidx.compose.ui.graphics.lerp(glow2, color, amount * 0.5f),
    glow3 = androidx.compose.ui.graphics.lerp(glow3, color, amount * 0.35f),
)
