package com.aether.launcher.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.TrailFx
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import com.aether.launcher.ui.motion.ShockwaveField
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.motion.easeOutCubic
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import com.aether.launcher.ui.theme.hsv

private const val TAU = (PI * 2).toFloat()
private const val MAX_RIBBON = 240

/**
 * The continuous trail a swipe draws where a line reads better than a sprinkle (gliding on the
 * keyboard, scrolling in other apps): your swipe trail if it's a ribbon, or else the ribbon that
 * goes with your tap effect.
 */
fun swipeRibbon(trail: TrailFx, tap: TouchFx): TrailFx = when (trail) {
    TrailFx.OFF -> TrailFx.OFF
    TrailFx.MATCH -> when (tap) {
        TouchFx.CIRCUIT, TouchFx.EQUATION, TouchFx.PIXELS -> TrailFx.TRACE
        TouchFx.EMBERS, TouchFx.PUMPKIN, TouchFx.FIRECRACKER, TouchFx.NITRO -> TrailFx.FIRE
        TouchFx.HEARTS, TouchFx.KISS, TouchFx.BOWS -> TrailFx.HEARTS
        TouchFx.LIGHTNING -> TrailFx.LIGHTNING
        TouchFx.SPELL, TouchFx.WAND, TouchFx.PORTAL -> TrailFx.MAGIC
        TouchFx.SPRAY -> TrailFx.SPRAY
        TouchFx.BAT_SWARM -> TrailFx.BATS
        TouchFx.SLASH, TouchFx.TARGET -> TrailFx.SLASH
        TouchFx.STARDUST, TouchFx.PLANETS, TouchFx.DIAMONDS -> TrailFx.STARLIGHT
        TouchFx.CONSTELLATION -> TrailFx.STAR_LINE
        TouchFx.PAWS -> TrailFx.PAWS
        TouchFx.LEAVES, TouchFx.PETALS, TouchFx.RANGOLI -> TrailFx.VINE
        TouchFx.FISH, TouchFx.BUBBLES -> TrailFx.BUBBLE_STREAM
        TouchFx.SNACKS, TouchFx.CONFETTI -> TrailFx.SPRINKLE
        TouchFx.PAPER_PLANES -> TrailFx.CONTRAIL
        TouchFx.DRUM -> TrailFx.KENTE
        TouchFx.SAND, TouchFx.STOMP -> TrailFx.SAND
        TouchFx.PIN_DROP -> TrailFx.ROUTE
        TouchFx.GULAL -> TrailFx.RAINBOW
        TouchFx.SNOWFLAKES, TouchFx.GIFT -> TrailFx.CANDY_CANE
        else -> TrailFx.COMET
    }
    else -> trail
}
private const val KIND_SPARK = 0
private const val KIND_DOT = 1
private const val KIND_CONFETTI = 2
private const val KIND_STAR = 3
private const val KIND_BEAD = 4
private const val KIND_BUBBLE = 5
private const val KIND_SNOW = 6
private const val KIND_EMBER = 7
private const val KIND_HEART = 8
private const val KIND_COIN = 9
private const val KIND_PETAL = 10
private const val KIND_PIXEL = 11
private const val KIND_DIAMOND = 12
private const val KIND_NOTE = 13
private const val KIND_SHARD = 14
private const val KIND_BAT = 15
private const val KIND_PUFF = 16
private const val KIND_SKULL = 17
private const val KIND_BALL = 18
private const val KIND_COMET = 19
private const val KIND_RUNE = 20
private const val KIND_SYMBOL = 21
private const val KIND_TWINKLE = 22
private const val KIND_BOW = 23
private const val KIND_CASING = 24
private const val KIND_PAINT = 25
private const val KIND_PUMPKIN = 26
private const val KIND_GHOST = 27
private const val KIND_POWDER = 28
private const val KIND_KISS = 29
private const val KIND_CANDY = 30
private const val KIND_ORNAMENT = 31
private const val KIND_DREIDEL = 32
private const val KIND_GELT = 33
private const val KIND_KENTE = 34
private const val KIND_LANTERN = 35
private const val KIND_CRACKER = 36

// The world tour's particles, drawn by drawTourParticle().
private const val KIND_TOUR = 100
private const val KIND_TREAT = KIND_TOUR
private const val KIND_SPRINKLE = KIND_TOUR + 1
private const val KIND_PLANE = KIND_TOUR + 2
private const val KIND_PAW = KIND_TOUR + 3
private const val KIND_PLANET = KIND_TOUR + 4
private const val KIND_BIT = KIND_TOUR + 5
private const val KIND_LEAF = KIND_TOUR + 6
private const val KIND_FISH = KIND_TOUR + 7
private const val KIND_PEBBLE = KIND_TOUR + 8

private const val STAMP_CROWN = 0
private const val STAMP_COMIC = 1
private const val STAMP_PORTAL = 2
private const val STAMP_GUM = 3
private const val STAMP_CRACK = 4
private const val STAMP_BEAM = 5
private const val STAMP_FLASH = 6
private const val STAMP_BREAKER = 7
private const val STAMP_DIZZY = 8
private const val STAMP_EDGE = 9
private const val STAMP_BANNER = 10
private const val STAMP_FIREWORK = 11
private const val STAMP_CURTAIN = 12
private const val STAMP_TOMB = 13
private const val STAMP_PLANE = 14
private const val STAMP_MOON = 15
private const val STAMP_SPELL = 16
private const val STAMP_LOCK = 17
private const val STAMP_AXES = 18
private const val STAMP_TWINKLE = 19
private const val STAMP_SLASH = 20
private const val STAMP_BOING = 21
private const val STAMP_SPLAT = 22
private const val STAMP_HEART = 23
private const val STAMP_PUMPKIN = 24
private const val STAMP_POWDER = 25
private const val STAMP_KISS = 26
private const val STAMP_GIFT = 27
private const val STAMP_RANGOLI = 28
private const val STAMP_DREIDEL = 29
private const val STAMP_DRUM = 30
private const val STAMP_CRACKERS = 31

// The world tour's stamps, drawn by drawTourStamp().
private const val STAMP_NITRO = 100
private const val STAMP_PAWS = 101
private const val STAMP_ORBIT = 102
private const val STAMP_CONSTELLATION = 103
private const val STAMP_PYRAMID = 104
private const val STAMP_PIN = 105
private const val STAMP_CIRCUIT = 106
private const val STAMP_SPROUT = 107
private const val STAMP_STOMP = 108

/** Things that can rain down the whole screen. */
enum class Rain { HEARTS, COINS, CONFETTI, STARS, PETALS, NOTES, SNOW, EMBERS, BUBBLES }

/** Touch slots a click pack fills. */
const val SLOT_TAP = 0
const val SLOT_DOUBLE = 1
const val SLOT_RELEASE = 2
const val SLOT_CHARGE = 3

private val Gold = listOf(Color(0xFFFFF4C2), Color(0xFFFFD54A), Color(0xFFE0A526))
private val BunnyColors = listOf(Color(0xFFFF5FA8), Color(0xFF1A0A14), Color(0xFFFFB3D6), Color(0xFF2A1240))
private val FrostColors = listOf(Color.White, Color(0xFFBFEFFF), Color(0xFF8AD8FF))
private val CopperColors = listOf(Color(0xFFFFB067), Color(0xFFFF8A2B), Color(0xFFFFE0B0), Color(0xFF4DE1FF))
private val PetalColors = listOf(Color(0xFFFF5C8A), Color(0xFFFF8FB1), Color(0xFFE0284F), Color(0xFFFFC2D4))
private val CosmicColors = listOf(Color(0xFFB04DFF), Color(0xFF4DE1FF), Color(0xFFFF6EC7), Color.White)
private val GumColors = listOf(Color(0xFFFF8FD0), Color(0xFFFF5FB8), Color(0xFFFFC2E6))
private val ComicWords = listOf("POW!", "BAM!", "ZAP!", "WHAM!", "BOOM!", "KAPOW!", "BONK!")
private val MemeWords = listOf("BONK", "OOF", "bruh", "+1", "nice", "GG")
private val SpellColors = listOf(Color(0xFFFFD27A), Color(0xFFB794FF), Color(0xFF7DF9FF))
private val PastelColors = listOf(Color.White, Color(0xFFFFB8EC), Color(0xFF9AE6FF), Color(0xFFFFF07A), Color(0xFFD6B8FF))
private val BowColors = listOf(Color(0xFFFF6FA8), Color(0xFFFFB3D1), Color(0xFFFFE3EE), Color(0xFFE0457E))
private val SprayColors = listOf(Color(0xFFFF2FA0), Color(0xFFCCFF00), Color(0xFF00E1FF), Color(0xFFFF6A00))
private val BoingWords = listOf("BOING!", "SPROING!", "POP!", "ZOINK!", "BLOOP!")
private val SpookyWords = listOf("BOO!", "TRICK!", "TREAT!", "EEK!")
private val MarigoldColors = listOf(Color(0xFFFF9A1A), Color(0xFFFFD000), Color(0xFFFF6A00), Color(0xFFFFB84D))
private val GiftColors = listOf(Color(0xFFE0203C), Color(0xFF1FAF5A), Color(0xFF2E7DFF), Color(0xFFB04DFF), Color(0xFFFFB020))
private val HanukkahColors = listOf(Color.White, Color(0xFF7FB8FF), Color(0xFF3D7BFF), Color(0xFFD8E6FF))
private val LunarColors = listOf(Color(0xFFFF2E2E), Color(0xFFFFC23D), Color(0xFFFF6A2E), Color(0xFFFFE8A8))
private val SandColors = listOf(Color(0xFFFFE0A3), Color(0xFFE8A85A), Color(0xFFD98E44), Color(0xFFF2C46B))
private val LeafColors = listOf(Color(0xFF6FCF4A), Color(0xFF3FA83A), Color(0xFFB8FF7A), Color(0xFFFFB347), Color(0xFFE0603A))
private val FishColors = listOf(Color(0xFFFF9A3C), Color(0xFFFFD84F), Color(0xFF5FD3FF), Color(0xFFFF7A9A), Color(0xFFB57BFF))
private val PlanetColors = listOf(Color(0xFFFFB08A), Color(0xFF8FE0FF), Color(0xFFFFD8A0), Color(0xFFB57BFF), Color(0xFF8AFF7A))
private val SnackWords = listOf("YUM!", "NOM!", "MMM!", "SNACK!")
private val KissColors = listOf(Color(0xFFE0103C), Color(0xFFFF2E6A), Color(0xFFB0003A), Color(0xFFFF5C8A))

/** The color a click pack paints with. */
fun packColor(pack: ClickPack, t: Float = 0f): Color = when (pack) {
    ClickPack.NONE -> Color.White
    ClickPack.CROWN_RIG -> Color(0xFFFFD54A)
    ClickPack.NIGHT_BUNNY -> Color(0xFFFF5FA8)
    ClickPack.LIQUID_CHROME -> Color(0xFFDDE2E9)
    ClickPack.VOLT -> Color(0xFF4DE1FF)
    ClickPack.BUBBLEGUM -> Color(0xFFFF8FD0)
    ClickPack.FROST -> Color(0xFFBFEFFF)
    ClickPack.MOLTEN -> Color(0xFFFF7A1A)
    ClickPack.HOLO_Y2K -> hsv((t * 90f) % 360f, 0.6f, 1f)
    ClickPack.CARTOON -> Color(0xFFFFD84F)
    ClickPack.MEME -> Color(0xFFFFFFFF)
    ClickPack.JOB_SITE -> Color(0xFFFF9A3D)
    ClickPack.COSMIC -> Color(0xFFB04DFF)
    ClickPack.LUXURY -> Color(0xFFF5E6B0)
    ClickPack.PHYSICS -> Color(0xFF5CFFD0)
}
private const val MAX_PARTICLES = 700
private const val CRACKERS = 7

private val EmberColors = listOf(Color(0xFFFFE08A), Color(0xFFFFA43B), Color(0xFFFF5A1F), Color(0xFFFF2E12))
private val FeverColors = listOf(
    Color(0xFFFF4FD8), Color(0xFFFFD84F), Color(0xFF4FFFB0), Color(0xFF4FC3FF), Color(0xFFB04FFF),
)

private val ConfettiColors = listOf(
    Color(0xFFFF5C8A), Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4CC9F0), Color(0xFFB388FF), Color(0xFFFF9F1C),
)

/**
 * A tiny particle system for click effects. Everything lives in plain lists that are
 * mutated on the main thread; [frame] is bumped each step so the overlay redraws, and the
 * frame loop only runs while something is alive.
 */
class TouchFxState(private val density: Float) {
    var style: TouchFx = TouchFx.CHROME

    /** Light, mid and shadow tones for chrome drops; follows the current material. */
    var metal: Triple<Color, Color, Color> = Triple(Color.White, Color(0xFFB8BEC7), Color(0xFF4A5059))

    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val life: Float, val size: Float, val color: Color, val kind: Int,
        var rot: Float, val spin: Float, val gravity: Float, val drag: Float, val phase: Float,
    ) {
        var age = 0f
    }

    private class Ring(
        val x: Float, val y: Float, val maxRadius: Float, val life: Float,
        val color: Color, val width: Float, var age: Float,
    )

    private class Bolt(val path: Path, val color: Color, val width: Float, val life: Float) {
        var age = 0f
    }

    private class Stamp(
        val kind: Int, val x: Float, val y: Float, val size: Float, val color: Color, val life: Float,
        val rot: Float = 0f, val text: String = "", val path: Path? = null, delay: Float = 0f,
    ) {
        var age = -delay
        var fired = false
        var fireCount = 0
    }

    private val particles = ArrayList<Particle>(256)
    private val rings = ArrayList<Ring>(16)
    private val bolts = ArrayList<Bolt>(8)
    private val stamps = ArrayList<Stamp>(8)

    /** A themed rig that replaces the tap style for every slot. */
    var pack: ClickPack = ClickPack.NONE

    /** What a dragging finger leaves behind; ribbon styles draw a continuous stroke. */
    var trailFx: TrailFx = TrailFx.MATCH

    /** Stretches how long a ribbon lasts: a glide on the keyboard keeps the whole word's path. */
    var linger = 1f

    /** A soft shadow under ribbons, so they show on the white pages of other apps too. */
    var shadow = false

    /** True when the trail is a continuous ribbon, so the finger should report small moves. */
    val ribbonOn: Boolean get() = trailFx != TrailFx.MATCH && trailFx != TrailFx.OFF

    /** [start]: the first point of a stroke, not joined to the one before it. */
    private class RibbonPt(val x: Float, val y: Float, val t: Float, val n: Int = 0, val start: Boolean = false)

    /** The finger lifted: the next ribbon point starts a stroke of its own. */
    private var ribbonBroken = true

    private val ribbon = ArrayList<RibbonPt>(96)
    private var ribbonCalls = 0
    private var ribbonColor = Color.White

    /** Scales how much every effect throws around (the mood dial). */
    var energy = 1f

    /** Called for each pack effect so the screen can play the pack's vibration. */
    var onPack: ((pack: ClickPack, slot: Int, crit: Boolean) -> Unit)? = null

    /** Size of the overlay, so storms can start at the top of the screen and balls bounce off the bottom. */
    private var screen = Size(1080f, 2200f)

    /** Where a finger is held to charge, and how full the charge is (0..1). */
    private var chargeAt: Offset = Offset.Unspecified
    private var chargeLevel = 0f

    /** The glow under a dragging finger. */
    private var cursor: Offset = Offset.Unspecified
    private var lastTapAt: Offset = Offset.Unspecified
    private var lastTapClock = -10f
    private val random = Random(System.nanoTime())

    var frame by mutableLongStateOf(0L)
        private set
    var running by mutableStateOf(false)
        private set

    /** Critical hits and the tap combo are on. */
    var crits = true

    /** Called for every burst so the screen can play a matching vibration. */
    var onBurst: ((style: TouchFx, crit: Boolean) -> Unit)? = null

    private class Popup(val text: String, val x: Float, val y: Float, val color: Color, val size: Float, val life: Float) {
        var age = 0f
    }

    private val popups = ArrayList<Popup>(8)
    private var combo = 0
    private var lastComboTap = -10f
    private var clock = 0f

    /** Seconds of Fever mode left. Everything glows and taps splash in rainbow. */
    var fever = 0f
        private set

    /** Where the last tap landed (root coordinates) and a counter, so the buddy can react. */
    var lastPoke: Offset = Offset.Unspecified
        private set
    var pokes = 0
        private set
    /** Where a finger is touching the screen right now (root coordinates), for buddies to watch. */
    var finger: Offset = Offset.Unspecified

    /** The main click effect, in the current [style] unless one is given. */
    fun burst(at: Offset, color: Color, power: Float = 1f, style: TouchFx = this.style, poke: Boolean = true) {
        burstInternal(at, color, power, style, poke, critRoll = poke)
    }

    private fun burstInternal(at: Offset, baseColor: Color, basePower: Float, style: TouchFx, poke: Boolean, critRoll: Boolean) {
        val d = density
        if (poke) {
            lastPoke = at
            pokes++
        }
        if (style == TouchFx.NONE) return
        var power = basePower
        var color = baseColor
        if (fever > 0f) {
            power *= 1.5f
            color = FeverColors[random.nextInt(FeverColors.size)]
        }
        // One tap in a hundred is a critical hit: a giant splash and a CRIT! pop-up.
        val crit = critRoll && crits && random.nextInt(100) == 0
        if (crit) {
            power *= 2.4f
            popups += Popup("CRIT!", at.x, at.y - 30f * d, Color(0xFFFFE066), 30f * d, 1.1f)
            rings += Ring(at.x, at.y, 160f * d, 0.7f, Color.White, 5f * d, 0f)
        }
        if (poke && pack != ClickPack.NONE) {
            // A click pack owns the tap: its own effect, its own vibration, its own crit.
            onPack?.invoke(pack, SLOT_TAP, crit)
            packEffect(at, color, power, if (crit) SLOT_RELEASE else SLOT_TAP)
            trim()
            running = true
            return
        }
        if (poke) onBurst?.invoke(style, crit)
        when (style) {
            TouchFx.NONE -> return
            TouchFx.COINS -> {
                spray(at, (12 * power).toInt().coerceAtLeast(6), KIND_COIN, Gold, 200f, 460f, 1.1f, 4f, 6f, 1100f, 1.2f, spread = 2.4f, spin = 900f)
                rings += Ring(at.x, at.y, 34f * d * power, 0.4f, Gold[1], 2.4f * d, 0f)
            }
            TouchFx.PETALS -> {
                spray(at, (10 * power).toInt().coerceAtLeast(6), KIND_PETAL, PetalColors, 80f, 240f, 1.8f, 4f, 7f, 120f, 2.2f, spin = 260f)
            }
            TouchFx.PIXELS -> {
                spray(at, (18 * power).toInt().coerceAtLeast(8), KIND_PIXEL, listOf(color, Color.White, color, Color(0xFF7DF9FF)), 80f, 300f, 0.8f, 2.5f, 4f, 300f, 2f)
                rings += Ring(at.x, at.y, 28f * d * power, 0.3f, color, 3f * d, 0f)
            }
            TouchFx.LIGHTNING -> {
                repeat(3) {
                    val a = random.nextFloat() * TAU
                    val len = (50f + random.nextFloat() * 60f) * d * power
                    bolt(at, at + Offset(cos(a) * len, sin(a) * len), color, 2.2f * d, 0.35f)
                }
                spray(at, 8, KIND_SPARK, listOf(Color.White, color), 160f, 380f, 0.4f, 1.4f, 2.4f, 400f, 2.2f)
                rings += Ring(at.x, at.y, 30f * d * power, 0.25f, Color.White, 3f * d, 0f)
            }
            TouchFx.DIAMONDS -> {
                spray(at, (8 * power).toInt().coerceAtLeast(5), KIND_DIAMOND, listOf(Color.White, Color(0xFFBFEFFF), color), 140f, 320f, 1.1f, 4f, 7f, 700f, 1.5f, spread = 2.6f, spin = 200f)
                rings += Ring(at.x, at.y, 36f * d * power, 0.4f, Color.White, 1.5f * d, 0f)
            }
            TouchFx.NOTES -> {
                spray(at, (6 * power).toInt().coerceAtLeast(4), KIND_NOTE, listOf(color, Color.White, Color(0xFFFF6EC7), Color(0xFF7DF9FF)), 70f, 180f, 1.5f, 6f, 9f, -80f, 1.8f, spread = 2.2f, spin = 60f)
                rings += Ring(at.x, at.y, 30f * d * power, 0.5f, color, 1.5f * d, 0f)
            }
            TouchFx.PORTAL -> {
                stamps += Stamp(STAMP_PORTAL, at.x, at.y, 34f * d * power, color, 0.9f)
                spray(at, 8, KIND_STAR, CosmicColors, 30f, 120f, 0.9f, 2.5f, 4f, -10f, 1.2f)
            }
            TouchFx.COMIC -> {
                stamps += Stamp(STAMP_COMIC, at.x, at.y, 30f * d * power, Color(0xFFFFD84F), 0.8f, (random.nextFloat() - 0.5f) * 24f, ComicWords[random.nextInt(ComicWords.size)])
                spray(at, 4, KIND_PUFF, listOf(Color.White, Color(0xFFE8E8E8)), 60f, 140f, 0.6f, 6f, 10f, 0f, 3f)
            }
            TouchFx.SPELL -> {
                stamps += Stamp(STAMP_SPELL, at.x, at.y, 46f * d * power, Color(0xFFFFC857), 1.1f, random.nextFloat() * 360f)
                spray(at, (6 * power).toInt().coerceAtLeast(4), KIND_RUNE, SpellColors, 40f, 140f, 1.4f, 10f, 14f, -90f, 1.6f, spin = 60f)
                spray(at, 10, KIND_STAR, listOf(Color(0xFFFFD27A), Color.White, Color(0xFFB794FF)), 60f, 220f, 0.9f, 2.5f, 4f, -20f, 1.4f)
            }
            TouchFx.TARGET -> {
                stamps += Stamp(STAMP_LOCK, at.x, at.y, 26f * d * power, Color(0xFF7CFF9E), 0.95f)
                spray(at, (3 * power).toInt().coerceAtLeast(2), KIND_CASING, listOf(Color(0xFFE0B04A)), 170f, 280f, 1f, 3.5f, 4.5f, 1100f, 0.6f, angle = -1.0f, spread = 0.7f, spin = 1500f)
                rings += Ring(at.x, at.y, 46f * d * power, 0.55f, Color(0xFF7CFF9E), 1.5f * d, -0.3f)
            }
            TouchFx.EQUATION -> {
                stamps += Stamp(STAMP_AXES, at.x, at.y, 28f * d * power, Color(0xFF7FC8FF), 1.15f)
                spray(at, (7 * power).toInt().coerceAtLeast(4), KIND_SYMBOL, listOf(Color.White, Color(0xFF7FC8FF), Color(0xFFFFD166)), 70f, 210f, 1.3f, 10f, 15f, -40f, 1.6f, spin = 90f)
            }
            TouchFx.WAND -> {
                stamps += Stamp(STAMP_TWINKLE, at.x, at.y, 24f * d * power, Color(0xFFFFB8EC), 0.75f)
                spray(at, (12 * power).toInt().coerceAtLeast(6), KIND_TWINKLE, PastelColors, 80f, 260f, 1.1f, 3f, 7f, -30f, 1.8f, spin = 200f)
                spray(at, 3, KIND_HEART, listOf(Color(0xFFFF8AD8), Color(0xFFFFC4EC)), 50f, 130f, 1.2f, 4f, 6f, -60f, 1.5f, spin = 60f)
                rings += Ring(at.x, at.y, 40f * d * power, 0.45f, Color(0xFF9AE6FF), 2f * d, 0f)
            }
            TouchFx.BOWS -> {
                stamps += Stamp(STAMP_HEART, at.x, at.y, 20f * d * power, Color(0xFFFF6FA8), 0.8f)
                spray(at, (5 * power).toInt().coerceAtLeast(3), KIND_BOW, BowColors, 90f, 230f, 1.4f, 7f, 10f, 280f, 1.4f, spin = 300f)
                spray(at, 4, KIND_HEART, listOf(Color(0xFFFF6FA8), Color(0xFFFFB3D1)), 60f, 160f, 1.2f, 4f, 6f, -80f, 1.6f, spin = 60f)
            }
            TouchFx.SLASH -> {
                stamps += Stamp(STAMP_SLASH, at.x, at.y, 52f * d * power, Color(0xFFFF2E4D), 0.8f, (random.nextFloat() - 0.5f) * 50f)
                spray(at, (6 * power).toInt().coerceAtLeast(4), KIND_SHARD, listOf(Color(0xFFFF2E4D), Color.White, Color(0xFF5A0010)), 160f, 380f, 0.9f, 4f, 7f, 900f, 1.2f, spin = 600f)
                spray(at, 10, KIND_SPARK, listOf(Color(0xFFFF2E4D), Color.White), 200f, 460f, 0.35f, 1.4f, 2.4f, 300f, 2f)
            }
            TouchFx.BOING -> {
                stamps += Stamp(STAMP_BOING, at.x, at.y, 24f * d * power, Color(0xFFFFD84F), 0.95f, text = BoingWords[random.nextInt(BoingWords.size)])
                stamps += Stamp(STAMP_DIZZY, at.x, at.y - 30f * d, 18f * d, Color(0xFFFFE066), 1.2f)
                spray(at, 5, KIND_PUFF, listOf(Color.White, Color(0xFFF0F0F0)), 80f, 170f, 0.6f, 6f, 10f, 0f, 3f)
            }
            TouchFx.SPRAY -> {
                val paint = SprayColors[random.nextInt(SprayColors.size)]
                stamps += Stamp(STAMP_SPLAT, at.x, at.y, 22f * d * power, paint, 2.4f, random.nextInt(1, 9999).toFloat())
                spray(at, (14 * power).toInt().coerceAtLeast(8), KIND_PAINT, listOf(paint), 150f, 430f, 0.7f, 1.4f, 3f, 700f, 1.2f)
            }
            TouchFx.PUMPKIN -> {
                // A jack-o'-lantern pops up grinning, ghosts drift out of it.
                stamps += Stamp(STAMP_PUMPKIN, at.x, at.y, 22f * d * power, Color(0xFFFF7A1A), 1.1f, random.nextInt(3).toFloat())
                spray(at, 2, KIND_GHOST, listOf(Color.White, Color(0xFFD8FFF0)), 50f, 110f, 1.6f, 8f, 11f, -70f, 1.4f, spread = 2.2f, spin = 30f)
                spray(at, 10, KIND_EMBER, EmberColors, 60f, 200f, 0.9f, 1.5f, 3f, -100f, 1.5f)
                if (random.nextInt(3) == 0) popups += Popup(SpookyWords[random.nextInt(SpookyWords.size)], at.x, at.y - 48f * d, Color(0xFFFF9A2E), 22f * d, 0.9f)
            }
            TouchFx.GULAL -> {
                // A fistful of color powder thrown in the air.
                stamps += Stamp(STAMP_POWDER, at.x, at.y, 34f * d * power, HoliColors[random.nextInt(HoliColors.size)], 1.3f, random.nextInt(1, 9999).toFloat())
                spray(at, (8 * power).toInt().coerceAtLeast(5), KIND_POWDER, HoliColors, 80f, 260f, 1.3f, 6f, 10f, 60f, 2.2f)
                spray(at, 18, KIND_DOT, HoliColors, 120f, 380f, 0.9f, 1f, 2f, 300f, 1.8f)
            }
            TouchFx.KISS -> {
                stamps += Stamp(STAMP_KISS, at.x, at.y, 20f * d * power, KissColors[random.nextInt(KissColors.size)], 1.4f, (random.nextFloat() - 0.5f) * 40f)
                spray(at, (5 * power).toInt().coerceAtLeast(3), KIND_HEART, listOf(Color(0xFFFF2E6A), Color(0xFFFF8FB8), Color.White), 70f, 180f, 1.3f, 4f, 7f, -70f, 1.6f, spin = 60f)
                if (random.nextInt(2) == 0) spray(at, 1, KIND_CANDY, CandyHeartColors, 90f, 160f, 1.6f, 13f, 15f, -40f, 1.2f, spin = 60f)
            }
            TouchFx.GIFT -> {
                // A present drops in, bounces and bursts open (see step()).
                stamps += Stamp(STAMP_GIFT, at.x, at.y, 16f * d * power, GiftColors[random.nextInt(GiftColors.size)], 1.3f)
                spray(at, 5, KIND_SNOW, listOf(Color.White), 40f, 120f, 1.2f, 3f, 5f, 60f, 2f, spin = 90f)
            }
            TouchFx.RANGOLI -> {
                stamps += Stamp(STAMP_RANGOLI, at.x, at.y, 40f * d * power, Color(0xFFFF3D7F), 1.3f, random.nextFloat() * 360f)
                spray(at, (10 * power).toInt().coerceAtLeast(6), KIND_PETAL, MarigoldColors, 90f, 240f, 1.6f, 4f, 6f, 160f, 2f, spin = 260f)
                spray(at, 8, KIND_EMBER, EmberColors, 40f, 160f, 0.9f, 1.4f, 2.6f, -90f, 1.5f)
            }
            TouchFx.DREIDEL -> {
                stamps += Stamp(STAMP_DREIDEL, at.x, at.y, 18f * d * power, Color(0xFF4FA8FF), 1.6f, random.nextFloat() * 6f, delay = 0f)
                spray(at, (5 * power).toInt().coerceAtLeast(3), KIND_GELT, Gold, 150f, 330f, 1.3f, 5f, 7f, 900f, 1.2f, spread = 2.2f, spin = 600f)
                spray(at, 8, KIND_STAR, HanukkahColors, 50f, 180f, 0.9f, 2.5f, 4f, -20f, 1.4f)
            }
            TouchFx.DRUM -> {
                // Doom: the drum skin thumps, rings of kente color ripple out.
                stamps += Stamp(STAMP_DRUM, at.x, at.y, 22f * d * power, Color(0xFFFFB830), 0.9f)
                for ((i, c) in KenteColors.take(3).withIndex()) rings += Ring(at.x, at.y, (50f + i * 22f) * d * power, 0.6f, c, (4f - i) * d, -i * 0.07f)
                spray(at, (7 * power).toInt().coerceAtLeast(4), KIND_KENTE, KenteColors, 140f, 320f, 1.2f, 5f, 8f, 700f, 1.4f, spin = 500f)
            }
            TouchFx.FIRECRACKER -> {
                stamps += Stamp(STAMP_CRACKERS, at.x, at.y, 9f * d * power, Color(0xFFFF2E2E), 1.4f)
                spray(at, 6, KIND_CONFETTI, listOf(Color(0xFFFF2E2E), Color(0xFFB00A10), Color(0xFFFFC23D)), 160f, 360f, 1.2f, 3f, 4.5f, 800f, 1.6f)
            }
            TouchFx.SNACKS -> {
                spray(at, (4 * power).toInt().coerceAtLeast(3), KIND_TREAT, TreatColors, 140f, 300f, 1.3f, 9f, 13f, 700f, 1.1f, spread = 2.4f, spin = 240f)
                spray(at, (14 * power).toInt().coerceAtLeast(8), KIND_SPRINKLE, TreatColors, 120f, 340f, 0.9f, 2.5f, 3.5f, 600f, 1.4f, spin = 900f)
                rings += Ring(at.x, at.y, 34f * d * power, 0.4f, Color(0xFFFF5FA2), 2.5f * d, 0f)
                if (random.nextInt(4) == 0) popups += Popup(SnackWords[random.nextInt(SnackWords.size)], at.x, at.y - 44f * d, Color(0xFFFF4F8E), 22f * d, 0.9f)
            }
            TouchFx.PAPER_PLANES -> {
                spray(at, (3 * power).toInt().coerceAtLeast(2), KIND_PLANE, listOf(Color.White, Color(0xFFFFF1C8), Color(0xFFDDEBFF)), 220f, 380f, 1.4f, 9f, 12f, -60f, 0.5f)
                spray(at, 4, KIND_PUFF, listOf(Color.White, Color(0xFFEAF4FF)), 40f, 110f, 0.7f, 6f, 10f, -20f, 2.5f)
                rings += Ring(at.x, at.y, 30f * d * power, 0.4f, Color.White, 2f * d, 0f)
            }
            TouchFx.NITRO -> {
                stamps += Stamp(STAMP_NITRO, at.x, at.y, 40f * d * power, Color(0xFFFF2E63), 0.6f, random.nextFloat() * 360f)
                spray(at, 6, KIND_PUFF, listOf(Color(0xFF6B6F7A), Color(0xFF9AA0AA)), 60f, 160f, 0.8f, 6f, 10f, -40f, 2.5f)
                spray(at, 12, KIND_SPARK, listOf(Color(0xFFFFB020), Color(0xFFFF2E63), Color.White), 220f, 520f, 0.35f, 1.4f, 2.4f, 300f, 2f)
                spray(at, 8, KIND_PIXEL, listOf(Color.White, Color(0xFF15161B)), 120f, 300f, 0.9f, 3f, 4.5f, 500f, 1.6f)
                if (random.nextInt(4) == 0) popups += Popup("VROOM!", at.x, at.y - 46f * d, Color(0xFF2EE6FF), 22f * d, 0.9f)
            }
            TouchFx.PAWS -> {
                stamps += Stamp(STAMP_PAWS, at.x, at.y, 7f * d * power, Color(0xFF5A3418), 1.4f, random.nextFloat() * 360f)
                spray(at, 4, KIND_PAW, listOf(Color(0xFFFFB347), Color(0xFF8A5A2A)), 60f, 160f, 1f, 4f, 6f, 0f, 2f, spin = 60f)
                rings += Ring(at.x, at.y, 28f * d * power, 0.4f, Color(0xFFFFB347), 2f * d, 0f)
            }
            TouchFx.PLANETS -> {
                stamps += Stamp(STAMP_ORBIT, at.x, at.y, 30f * d * power, Color(0xFFFFC870), 1.1f, random.nextFloat() * 360f)
                spray(at, (3 * power).toInt().coerceAtLeast(2), KIND_PLANET, PlanetColors, 90f, 200f, 1.4f, 5f, 8f, 0f, 1.6f, spin = 40f)
                spray(at, 8, KIND_STAR, listOf(Color.White, Color(0xFFFFC870)), 50f, 180f, 0.9f, 2.5f, 4f, 0f, 1.4f)
            }
            TouchFx.CONSTELLATION -> {
                stamps += Stamp(STAMP_CONSTELLATION, at.x, at.y, 46f * d * power, Color(0xFFB0C8FF), 1.6f, random.nextFloat() * 1000f)
                spray(at, 8, KIND_TWINKLE, listOf(Color.White, Color(0xFFCFE0FF), Color(0xFFB0A0FF)), 40f, 160f, 1f, 3f, 5f, 0f, 1.6f, spin = 120f)
            }
            TouchFx.SAND -> {
                stamps += Stamp(STAMP_PYRAMID, at.x, at.y, 22f * d * power, Color(0xFFF2C46B), 1.2f)
                spray(at, (22 * power).toInt().coerceAtLeast(12), KIND_DOT, SandColors, 100f, 320f, 1f, 1f, 2.2f, 520f, 1.4f)
                spray(at, 4, KIND_PUFF, listOf(Color(0xFFFFE0A3), Color(0xFFE8A85A)), 40f, 120f, 0.8f, 7f, 11f, -10f, 2.5f)
            }
            TouchFx.PIN_DROP -> {
                // The pin drops in and bounces; ripples spread from where it lands.
                stamps += Stamp(STAMP_PIN, at.x, at.y, 9f * d * power, Color(0xFFFF5A4E), 1.3f)
                for (i in 0 until 3) rings += Ring(at.x, at.y, (30f + i * 18f) * d * power, 0.8f, Color(0xFFFF7A5A), 2f * d, -0.26f - i * 0.12f)
            }
            TouchFx.CIRCUIT -> {
                stamps += Stamp(STAMP_CIRCUIT, at.x, at.y, 60f * d * power, Color(0xFF2EFFB0), 0.9f, random.nextFloat() * 1000f)
                spray(at, 5, KIND_BIT, listOf(Color(0xFF2EFFB0), Color(0xFF00C2FF)), 40f, 140f, 1f, 8f, 11f, -40f, 1.6f)
                rings += Ring(at.x, at.y, 20f * d * power, 0.3f, Color(0xFF2EFFB0), 2f * d, 0f)
            }
            TouchFx.LEAVES -> {
                stamps += Stamp(STAMP_SPROUT, at.x, at.y, 16f * d * power, Color(0xFF6FCF4A), 1.3f)
                spray(at, (8 * power).toInt().coerceAtLeast(5), KIND_LEAF, LeafColors, 80f, 240f, 1.6f, 4f, 7f, 90f, 2.2f, spin = 300f)
            }
            TouchFx.FISH -> {
                spray(at, (5 * power).toInt().coerceAtLeast(3), KIND_FISH, FishColors, 160f, 320f, 1.1f, 5f, 8f, 0f, 1.2f)
                spray(at, 8, KIND_BUBBLE, listOf(Color.White, Color(0xFF5FFFE0)), 30f, 100f, 1.3f, 2f, 5f, -120f, 1.5f)
                rings += Ring(at.x, at.y, 36f * d * power, 0.5f, Color(0xFF5FFFE0), 1.6f * d, 0f)
            }
            TouchFx.STOMP -> {
                stamps += Stamp(STAMP_STOMP, at.x, at.y, 20f * d * power, Color(0xFF5A3A1A), 1.3f, (random.nextFloat() - 0.5f) * 40f)
                rings += Ring(at.x, at.y, 60f * d * power, 0.45f, Color(0xFFFFE0A3), 3f * d, 0f)
                spray(at, 8, KIND_PEBBLE, listOf(Color(0xFF8A6A4A), Color(0xFF5A3A1A), Color(0xFFB08A5A)), 140f, 300f, 0.9f, 2f, 4f, 900f, 1f, spread = 2.4f)
                spray(at, 5, KIND_PUFF, listOf(Color(0xFFD8C8A8), Color(0xFFB8A888)), 50f, 130f, 0.8f, 7f, 11f, -10f, 2.5f)
                if (random.nextInt(3) == 0) popups += Popup("RAWR!", at.x, at.y - 46f * d, Color(0xFF8FD14F), 24f * d, 0.9f)
            }
            TouchFx.BAT_SWARM -> {
                spray(at, (6 * power).toInt().coerceAtLeast(4), KIND_BAT, listOf(Color(0xFFB04DFF), Color(0xFFE0203C)), 140f, 300f, 1.6f, 5f, 8f, -80f, 0.9f, spread = 3f)
                spray(at, 4, KIND_PUFF, listOf(Color(0xFF3B1450), Color(0xFF5A1F6E)), 30f, 80f, 0.9f, 7f, 11f, -30f, 2f)
                rings += Ring(at.x, at.y, 34f * d * power, 0.5f, Color(0xFFE0203C), 2f * d, 0f)
            }
            TouchFx.BUBBLES -> {
                repeat((10 * power).toInt().coerceAtLeast(5)) {
                    val a = random.nextFloat() * TAU
                    val speed = (40f + random.nextFloat() * 120f) * d
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed - 60f * d,
                        life = 1.2f + random.nextFloat() * 0.8f,
                        size = (4f + random.nextFloat() * 8f) * d,
                        color = color, kind = KIND_BUBBLE, rot = 0f, spin = 0f,
                        gravity = -90f * d, drag = 1.8f, phase = random.nextFloat() * TAU,
                    )
                }
                rings += Ring(at.x, at.y, 30f * d * power, 0.4f, color.copy(alpha = 0.7f), 1.5f * d, 0f)
            }
            TouchFx.SNOWFLAKES -> {
                repeat((12 * power).toInt().coerceAtLeast(6)) {
                    val a = random.nextFloat() * TAU
                    val speed = (60f + random.nextFloat() * 160f) * d
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 1.3f + random.nextFloat() * 0.6f,
                        size = (3.5f + random.nextFloat() * 4f) * d,
                        color = if (random.nextFloat() < 0.5f) Color.White else color,
                        kind = KIND_SNOW, rot = random.nextFloat() * 60f, spin = (random.nextFloat() - 0.5f) * 180f,
                        gravity = 70f * d, drag = 2.4f, phase = random.nextFloat() * TAU,
                    )
                }
                rings += Ring(at.x, at.y, 40f * d * power, 0.5f, Color.White.copy(alpha = 0.8f), 1.2f * d, 0f)
            }
            TouchFx.EMBERS -> {
                repeat((18 * power).toInt().coerceAtLeast(8)) {
                    val a = (-PI / 2).toFloat() + (random.nextFloat() - 0.5f) * 2.2f
                    val speed = (80f + random.nextFloat() * 240f) * d
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 0.9f + random.nextFloat() * 0.8f,
                        size = (1.5f + random.nextFloat() * 2.5f) * d,
                        color = EmberColors[random.nextInt(EmberColors.size)],
                        kind = KIND_EMBER, rot = 0f, spin = 0f,
                        gravity = -140f * d, drag = 1.6f, phase = random.nextFloat() * TAU,
                    )
                }
                rings += Ring(at.x, at.y, 34f * d * power, 0.35f, Color(0xFFFF7A1A), 2.5f * d, 0f)
            }
            TouchFx.HEARTS -> {
                repeat((8 * power).toInt().coerceAtLeast(5)) {
                    val a = (-PI / 2).toFloat() + (random.nextFloat() - 0.5f) * 2.6f
                    val speed = (90f + random.nextFloat() * 200f) * d
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 1.1f + random.nextFloat() * 0.5f,
                        size = (5f + random.nextFloat() * 5f) * d,
                        color = if (random.nextFloat() < 0.4f) Color(0xFFFF6FAE) else color,
                        kind = KIND_HEART, rot = (random.nextFloat() - 0.5f) * 40f, spin = (random.nextFloat() - 0.5f) * 90f,
                        gravity = -40f * d, drag = 2f, phase = random.nextFloat() * TAU,
                    )
                }
                rings += Ring(at.x, at.y, 36f * d * power, 0.45f, Color(0xFFFF8FBF), 2f * d, 0f)
            }
            TouchFx.CHROME -> {
                // Beads of liquid metal splash up and fall back, inside a liquid ring.
                repeat((14 * power).toInt().coerceAtLeast(6)) {
                    val a = (-PI / 2).toFloat() + (random.nextFloat() - 0.5f) * 3.6f
                    val speed = (120f + random.nextFloat() * 300f) * d * power.coerceAtMost(1.4f)
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 0.7f + random.nextFloat() * 0.35f,
                        size = (2.2f + random.nextFloat() * 2.8f) * d,
                        color = color, kind = KIND_BEAD, rot = 0f, spin = 0f,
                        gravity = 1300f * d, drag = 1.1f, phase = 0f,
                    )
                }
                rings += Ring(at.x, at.y, 38f * d * power, 0.45f, metal.first, 2.4f * d, 0f)
                rings += Ring(at.x, at.y, 26f * d * power, 0.4f, color, 1.4f * d, -0.05f)
            }
            TouchFx.SPARKS -> {
                repeat((16 * power).toInt().coerceAtLeast(6)) {
                    val a = random.nextFloat() * TAU
                    val speed = (140f + random.nextFloat() * 320f) * d * power.coerceAtMost(1.4f)
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 0.45f + random.nextFloat() * 0.35f,
                        size = (1.6f + random.nextFloat() * 1.6f) * d,
                        color = if (random.nextFloat() < 0.3f) Color.White else color,
                        kind = KIND_SPARK, rot = 0f, spin = 0f, gravity = 520f * d, drag = 2.2f, phase = 0f,
                    )
                }
                rings += Ring(at.x, at.y, 34f * d * power, 0.35f, color, 2.5f * d, 0f)
            }
            TouchFx.RIPPLE -> repeat(3) { i ->
                rings += Ring(at.x, at.y, (70f + i * 26f) * d * power, 0.8f, color, (3f - i * 0.6f) * d, -i * 0.11f)
            }
            TouchFx.CONFETTI -> repeat((22 * power).toInt().coerceAtLeast(8)) {
                val a = (-PI / 2).toFloat() + (random.nextFloat() - 0.5f) * 2.4f
                val speed = (220f + random.nextFloat() * 360f) * d
                particles += Particle(
                    at.x, at.y, cos(a) * speed, sin(a) * speed,
                    life = 1.1f + random.nextFloat() * 0.6f,
                    size = (3f + random.nextFloat() * 2.5f) * d,
                    color = if (random.nextFloat() < 0.25f) color else ConfettiColors[random.nextInt(ConfettiColors.size)],
                    kind = KIND_CONFETTI,
                    rot = random.nextFloat() * 360f, spin = (random.nextFloat() - 0.5f) * 720f,
                    gravity = 900f * d, drag = 1.6f, phase = random.nextFloat() * TAU,
                )
            }
            TouchFx.STARDUST -> {
                repeat(12) {
                    val a = random.nextFloat() * TAU
                    val speed = (40f + random.nextFloat() * 120f) * d
                    particles += Particle(
                        at.x, at.y, cos(a) * speed, sin(a) * speed,
                        life = 0.9f + random.nextFloat() * 0.6f,
                        size = (3f + random.nextFloat() * 3f) * d,
                        color = if (random.nextFloat() < 0.4f) Color.White else color,
                        kind = KIND_STAR, rot = 0f, spin = 0f, gravity = -20f * d, drag = 1.2f,
                        phase = random.nextFloat() * TAU,
                    )
                }
                rings += Ring(at.x, at.y, 46f * d * power, 0.6f, color.copy(alpha = 0.7f), 1.5f * d, 0f)
            }
        }
        trim()
        running = true
    }

    /**
     * A tap on empty space. Quick taps in a row build a combo: x3, x4... and at x10,
     * Fever mode switches on for a few seconds.
     */
    fun comboTap(at: Offset) {
        if (!crits || style == TouchFx.NONE) return
        combo = if (clock - lastComboTap < 0.7f) combo + 1 else 1
        lastComboTap = clock
        if (combo >= 3) {
            val big = combo % 10 == 0
            popups += Popup("x$combo", at.x + 26f * density, at.y - 26f * density, Color.White, (16f + combo.coerceAtMost(30)) * density, 0.7f)
            if (big) {
                fever = 6f
                popups += Popup("FEVER!", at.x, at.y - 70f * density, Color(0xFFFF4FD8), 40f * density, 1.4f)
                repeat(3) { i ->
                    rings += Ring(at.x, at.y, (220f + i * 90f) * density, 0.9f, FeverColors[i], 4f * density, -i * 0.08f)
                }
            }
        }
        running = true
    }

    /** A couple of small particles dropped along a dragging finger. */
    fun trail(at: Offset, color: Color) {
        cursor = at
        if (trailFx == TrailFx.OFF) return
        if (ribbonOn) {
            ribbonTrail(at, color)
            trim()
            running = true
            return
        }
        if (pack != ClickPack.NONE) {
            packTrail(at, color)
            trim()
            running = true
            return
        }
        if (style == TouchFx.NONE) return
        val d = density
        val kind = when (style) {
                    TouchFx.STARDUST -> KIND_STAR
                    TouchFx.CHROME -> KIND_BEAD
                    TouchFx.BUBBLES -> KIND_BUBBLE
                    TouchFx.SNOWFLAKES -> KIND_SNOW
                    TouchFx.EMBERS -> KIND_EMBER
                    TouchFx.HEARTS -> KIND_HEART
                    TouchFx.PIXELS -> KIND_PIXEL
                    TouchFx.PETALS -> KIND_PETAL
                    TouchFx.DIAMONDS -> KIND_DIAMOND
                    TouchFx.LIGHTNING -> KIND_SPARK
                    TouchFx.PORTAL -> KIND_STAR
                    TouchFx.SPELL -> KIND_RUNE
                    TouchFx.TARGET, TouchFx.SLASH -> KIND_SPARK
                    TouchFx.EQUATION -> KIND_SYMBOL
                    TouchFx.WAND -> KIND_TWINKLE
                    TouchFx.BOWS -> KIND_HEART
                    TouchFx.BOING -> KIND_STAR
                    TouchFx.SPRAY -> KIND_PAINT
                    TouchFx.BAT_SWARM -> KIND_BAT
                    TouchFx.PUMPKIN -> KIND_EMBER
                    TouchFx.GULAL -> KIND_POWDER
                    TouchFx.KISS -> KIND_HEART
                    TouchFx.GIFT -> KIND_SNOW
                    TouchFx.RANGOLI -> KIND_PETAL
                    TouchFx.DREIDEL -> KIND_STAR
                    TouchFx.DRUM -> KIND_KENTE
                    TouchFx.FIRECRACKER -> KIND_SPARK
                    TouchFx.SNACKS -> KIND_SPRINKLE
                    TouchFx.PAPER_PLANES -> KIND_PUFF
                    TouchFx.NITRO -> KIND_SPARK
                    TouchFx.PAWS -> KIND_PAW
                    TouchFx.PLANETS -> KIND_STAR
                    TouchFx.CONSTELLATION -> KIND_TWINKLE
                    TouchFx.CIRCUIT -> KIND_BIT
                    TouchFx.LEAVES -> KIND_LEAF
                    TouchFx.FISH -> KIND_BUBBLE
                    TouchFx.STOMP -> KIND_PEBBLE
                    else -> KIND_DOT
                }
        // Runes, symbols and bats are big, so fewer of them.
        val big = kind == KIND_RUNE || kind == KIND_SYMBOL || kind == KIND_BAT || kind == KIND_TWINKLE || kind == KIND_POWDER || kind == KIND_KENTE ||
            kind == KIND_PAW || kind == KIND_BIT || kind == KIND_LEAF
        val count = if (big) (if (random.nextFloat() < 0.45f) 1 else 0) else 2
        val tint = when (style) {
            TouchFx.TARGET -> Color(0xFF7CFF9E)
            TouchFx.SLASH -> Color(0xFFFF2E4D)
            TouchFx.SPELL -> SpellColors[random.nextInt(SpellColors.size)]
            TouchFx.WAND -> PastelColors[random.nextInt(PastelColors.size)]
            TouchFx.SPRAY -> SprayColors[((clock * 0.5f).toInt()).mod(SprayColors.size)]
            TouchFx.BAT_SWARM -> Color(0xFFB04DFF)
            TouchFx.PUMPKIN -> Color(0xFFFF7A1A)
            TouchFx.GULAL -> HoliColors[random.nextInt(HoliColors.size)]
            TouchFx.KISS -> Color(0xFFFF2E6A)
            TouchFx.RANGOLI -> MarigoldColors[random.nextInt(MarigoldColors.size)]
            TouchFx.DREIDEL -> HanukkahColors[random.nextInt(HanukkahColors.size)]
            TouchFx.DRUM -> KenteColors[random.nextInt(KenteColors.size)]
            TouchFx.FIRECRACKER -> LunarColors[random.nextInt(LunarColors.size)]
            TouchFx.SNACKS -> TreatColors[random.nextInt(TreatColors.size)]
            TouchFx.PAPER_PLANES -> Color.White
            TouchFx.NITRO -> Color(0xFFFFB020)
            TouchFx.PAWS -> Color(0xFFFFB347)
            TouchFx.SAND, TouchFx.STOMP -> SandColors[random.nextInt(SandColors.size)]
            TouchFx.PIN_DROP -> Color(0xFFFF7A5A)
            TouchFx.CIRCUIT -> Color(0xFF2EFFB0)
            TouchFx.LEAVES -> LeafColors[random.nextInt(LeafColors.size)]
            TouchFx.FISH -> Color(0xFF5FFFE0)
            else -> color
        }
        repeat(count) {
            val a = random.nextFloat() * TAU
            val speed = (10f + random.nextFloat() * 40f) * d
            particles += Particle(
                at.x, at.y, cos(a) * speed, sin(a) * speed,
                life = 0.5f + random.nextFloat() * 0.3f + (if (big) 0.4f else 0f),
                size = (1.6f + random.nextFloat() * 2.2f) * d * (if (big) 3.2f else 1f),
                color = if (random.nextFloat() < 0.35f && style != TouchFx.SPRAY) Color.White else tint,
                kind = kind,
                rot = 0f, spin = 0f,
                gravity = when (style) {
                    TouchFx.CONFETTI -> 200f * d
                    TouchFx.CHROME -> 400f * d
                    TouchFx.EMBERS -> -120f * d
                    TouchFx.BUBBLES -> -60f * d
                    TouchFx.SPRAY -> 500f * d
                    TouchFx.SPELL, TouchFx.BAT_SWARM -> -60f * d
                    else -> -15f * d
                },
                drag = 1.5f, phase = random.nextFloat() * TAU,
            )
        }
        trim()
        running = true
    }

    /**
     * Adds the finger's new position to the ribbon, filling in points every few dp so a fast
     * flick (or a phone that samples touches slowly) still gets a smooth line and an even
     * scatter of themed particles along the whole path.
     */
    private fun ribbonTrail(at: Offset, accent: Color) {
        ribbonColor = accent
        val last = ribbon.lastOrNull()
        // A new stroke after a pause starts on its own instead of joining the old one, which fades as it was.
        if (last != null && clock - last.t > 0.12f && (Offset(last.x, last.y) - at).getDistance() > 40f * density) ribbonBroken = true
        val prev = if (ribbonBroken) null else last
        val fresh = prev == null
        ribbonBroken = false
        val from = if (prev != null) Offset(prev.x, prev.y) else at
        val steps = if (prev == null) 1 else ((at - from).getDistance() / (6f * density)).toInt().coerceIn(1, 32)
        for (step in 1..steps) {
            val f = step / steps.toFloat()
            val p = Offset(from.x + (at.x - from.x) * f, from.y + (at.y - from.y) * f)
            ribbonCalls++
            ribbon += RibbonPt(p.x, p.y, clock, ribbonCalls, start = fresh && step == 1)
            ribbonSpawn(p, accent, ribbonCalls)
        }
        while (ribbon.size > MAX_RIBBON) ribbon.removeAt(0)
    }

    /** The themed particles thrown off the ribbon, one call per few dp of path. */
    private fun ribbonSpawn(at: Offset, accent: Color, n: Int) {
        when (trailFx) {
            TrailFx.COMET -> if (n % 3 == 0) spray(at, 1, KIND_STAR, listOf(Color.White, accent), 10f, 40f, 0.5f, 2f, 3f, 0f, 2f)
            TrailFx.NEON -> Unit
            TrailFx.RAINBOW -> if (n % 3 == 0) spray(at, 1, KIND_STAR, rainbow(), 10f, 40f, 0.5f, 2f, 3f, 0f, 2f)
            TrailFx.FIRE -> spray(at, 1, KIND_EMBER, EmberColors, 20f, 60f, 0.6f, 1.5f, 3f, -160f, 1.5f)
            TrailFx.LIGHTNING -> if (n % 6 == 0 && ribbon.size >= 9) {
                val from = ribbon[ribbon.size - 9]
                bolt(Offset(from.x, from.y), at, Color(0xFF7DF9FF), 1.4f * density, 0.22f)
            }
            TrailFx.MAGIC -> if (n % 2 == 0) spray(at, 1, KIND_TWINKLE, PastelColors, 20f, 70f, 0.8f, 3f, 5f, -30f, 1.8f, spin = 120f)
            TrailFx.RUNES -> if (n % 6 == 0) spray(at, 1, KIND_RUNE, SpellColors, 10f, 40f, 1f, 10f, 13f, -40f, 1.6f, spin = 40f)
            TrailFx.TRACERS -> if (n % 3 == 0) spray(at, 2, KIND_SPARK, listOf(Color(0xFF7CFF9E), Color(0xFFFFE08A)), 150f, 300f, 0.25f, 1.2f, 2f, 0f, 2f)
            TrailFx.CHALK -> if (n % 2 == 0) spray(at, 2, KIND_DOT, listOf(Color.White, Color(0xFFE8F0FF)), 5f, 25f, 0.9f, 0.8f, 1.5f, 140f, 2f)
            TrailFx.SPRAY -> if (n % 5 == 0) spray(at, 1, KIND_PAINT, listOf(sprayColor()), 0f, 20f, 1.2f, 1.5f, 2.2f, 260f, 2f)
            TrailFx.INK -> if (n % 9 == 0) spray(at, 1, KIND_DOT, listOf(Color.Black), 20f, 60f, 0.6f, 1.5f, 2.5f, 300f, 1.5f)
            TrailFx.BATS -> if (n % 7 == 0) spray(at, 1, KIND_BAT, listOf(Color(0xFFB04DFF)), 40f, 120f, 1.2f, 4f, 6f, -60f, 1f, spread = 3f)
            TrailFx.HEARTS -> if (n % 5 == 0) spray(at, 1, KIND_HEART, listOf(Color(0xFFFF6FA8), Color(0xFFFFB3D1)), 10f, 40f, 1f, 3.5f, 5f, -40f, 1.5f, spin = 60f)
            TrailFx.SLASH -> if (n % 3 == 0) spray(at, 1, KIND_SPARK, listOf(Color.White, Color(0xFFFF2E4D)), 120f, 260f, 0.25f, 1.2f, 2f, 300f, 2f)
            TrailFx.ECTO -> {
                if (n % 4 == 0) spray(at, 1, KIND_DOT, listOf(Color(0xFF7CFF6B), Color(0xFFB8FFE8)), 5f, 30f, 0.9f, 1.5f, 3f, 220f, 1.5f)
                if (n % 40 == 0) spray(at, 1, KIND_GHOST, listOf(Color.White), 20f, 50f, 1.4f, 7f, 9f, -60f, 1.2f, spin = 20f)
            }
            TrailFx.SPLASH -> if (n % 3 == 0) spray(at, 1, KIND_POWDER, HoliColors, 20f, 80f, 1.1f, 5f, 8f, 30f, 2f)
            TrailFx.CUPID -> if (n % 8 == 0) spray(at, 1, KIND_HEART, listOf(Color(0xFFFF2E6A), Color(0xFFFF8FB8)), 10f, 40f, 1f, 3.5f, 5f, -40f, 1.5f, spin = 60f)
            TrailFx.CANDY_CANE -> if (n % 10 == 0) spray(at, 1, KIND_SNOW, listOf(Color.White), 10f, 30f, 1f, 2.5f, 4f, 40f, 2f, spin = 90f)
            TrailFx.SPARKLER -> spray(at, 2, KIND_SPARK, listOf(Color.White, Color(0xFFFFE08A), Color(0xFFFFB020)), 120f, 320f, 0.28f, 1f, 1.8f, 250f, 2.2f)
            TrailFx.STARLIGHT -> {
                if (n % 3 == 0) spray(at, 1, KIND_TWINKLE, HanukkahColors, 10f, 50f, 0.8f, 3f, 5f, -20f, 1.8f, spin = 90f)
                if (n % 30 == 0) spray(at, 1, KIND_GELT, Gold, 40f, 90f, 1f, 4f, 5f, 400f, 1.2f, spin = 400f)
            }
            TrailFx.KENTE -> if (n % 12 == 0) spray(at, 1, KIND_STAR, listOf(Color(0xFFFFB830)), 10f, 40f, 0.6f, 2.5f, 3.5f, 0f, 2f)
            TrailFx.DRAGON -> if (n % 4 == 0) spray(at, 1, KIND_EMBER, LunarColors, 10f, 60f, 0.7f, 1.5f, 2.6f, -80f, 1.5f)
            TrailFx.SPRINKLE -> if (n % 3 == 0) spray(at, 1, KIND_SPRINKLE, TreatColors, 20f, 60f, 0.8f, 2.5f, 3.5f, 300f, 1.5f, spin = 600f)
            TrailFx.CONTRAIL -> if (n % 8 == 0) spray(at, 1, KIND_PUFF, listOf(Color.White), 5f, 20f, 0.9f, 4f, 6f, -10f, 2f)
            TrailFx.SKID -> if (n % 6 == 0) spray(at, 1, KIND_PUFF, listOf(Color(0xFF8A8F99)), 10f, 40f, 0.6f, 4f, 7f, -30f, 2f)
            TrailFx.MOONS -> if (n % 10 == 0) spray(at, 1, KIND_PLANET, PlanetColors, 10f, 30f, 1f, 3f, 4f, 0f, 2f)
            TrailFx.SAND -> spray(at, 1, KIND_DOT, SandColors, 10f, 60f, 0.7f, 0.8f, 1.6f, 400f, 1.5f)
            TrailFx.TRACE -> if (n % 14 == 0) spray(at, 1, KIND_BIT, listOf(Color(0xFF2EFFB0)), 10f, 40f, 0.8f, 7f, 9f, -40f, 1.6f)
            TrailFx.VINE -> if (n % 7 == 0) spray(at, 1, KIND_LEAF, LeafColors, 10f, 40f, 1f, 3f, 5f, 60f, 2f, spin = 200f)
            TrailFx.BUBBLE_STREAM -> if (n % 3 == 0) spray(at, 1, KIND_BUBBLE, listOf(Color.White, Color(0xFF5FFFE0)), 10f, 40f, 1f, 2f, 4.5f, -160f, 1.5f)
            TrailFx.PAWS, TrailFx.STAR_LINE, TrailFx.ROUTE, TrailFx.TRACKS -> Unit
            TrailFx.MATCH, TrailFx.OFF -> Unit
        }
    }

    private fun sprayColor() = SprayColors[((clock * 0.6f).toInt()).mod(SprayColors.size)]

    /** How long a ribbon point lasts, in seconds. Paint and chalk linger; a blade is a flash. */
    private fun ribbonLife() = linger * when (trailFx) {
        TrailFx.COMET -> 0.35f
        TrailFx.NEON -> 0.5f
        TrailFx.RAINBOW -> 0.6f
        TrailFx.FIRE -> 0.32f
        TrailFx.LIGHTNING -> 0.2f
        TrailFx.MAGIC -> 0.45f
        TrailFx.RUNES -> 0.5f
        TrailFx.TRACERS -> 0.25f
        TrailFx.CHALK -> 1.4f
        TrailFx.SPRAY -> 1.6f
        TrailFx.INK -> 0.9f
        TrailFx.BATS -> 0.55f
        TrailFx.HEARTS -> 0.6f
        TrailFx.SLASH -> 0.18f
        TrailFx.ECTO -> 0.65f
        TrailFx.SPLASH -> 1.3f
        TrailFx.CUPID -> 0.4f
        TrailFx.CANDY_CANE -> 0.75f
        TrailFx.SPARKLER -> 0.3f
        TrailFx.STARLIGHT -> 0.6f
        TrailFx.KENTE -> 0.85f
        TrailFx.DRAGON -> 0.9f
        TrailFx.SPRINKLE -> 0.5f
        TrailFx.CONTRAIL -> 1.1f
        TrailFx.SKID -> 1.4f
        TrailFx.PAWS -> 1.6f
        TrailFx.MOONS -> 0.6f
        TrailFx.STAR_LINE -> 1f
        TrailFx.SAND -> 0.8f
        TrailFx.ROUTE -> 1.6f
        TrailFx.TRACE -> 0.9f
        TrailFx.VINE -> 1.2f
        TrailFx.BUBBLE_STREAM -> 0.5f
        TrailFx.TRACKS -> 1.8f
        TrailFx.MATCH, TrailFx.OFF -> 0.3f
    }

    /** A stable pseudo-random number in 0..1 for jitter that must not flicker. */
    private fun hash(i: Float, j: Int): Float {
        val v = sin(i * 12.9898f + j * 78.233f) * 43758.547f
        return v - kotlin.math.floor(v)
    }

    private fun DrawScope.drawRibbon() {
        if (ribbon.size < 2) return
        val life = ribbonLife()
        val d = density
        val accent = ribbonColor
        if (shadow) {
            for (i in 1 until ribbon.size) {
                val b = ribbon[i]
                if (b.start) continue
                val k = (1f - (clock - b.t) / life).coerceIn(0f, 1f)
                if (k <= 0f) continue
                val a = ribbon[i - 1]
                drawLine(Color.Black, Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 11f * d * k, cap = StrokeCap.Round, alpha = 0.16f * k)
            }
        }
        for (i in 1 until ribbon.size) {
            val a = ribbon[i - 1]
            val b = ribbon[i]
            if (b.start) continue
            val k = (1f - (clock - b.t) / life).coerceIn(0f, 1f)
            if (k <= 0f) continue
            val p0 = Offset(a.x, a.y)
            val p1 = Offset(b.x, b.y)
            fun seg(c: Color, width: Float, alpha: Float) =
                drawLine(c, p0, p1, strokeWidth = width.coerceAtLeast(0.5f), cap = StrokeCap.Round, alpha = alpha.coerceIn(0f, 1f))
            when (trailFx) {
                TrailFx.COMET -> {
                    seg(accent, 12f * d * k, 0.22f * k)
                    seg(Color.White, 4f * d * k, k)
                }
                TrailFx.NEON -> {
                    seg(accent, 16f * d * k, 0.16f * k)
                    seg(accent, 6f * d * k, 0.6f * k)
                    seg(Color.White, 2f * d * k, k)
                }
                TrailFx.RAINBOW -> {
                    val c = hsv((i * 12f + clock * 200f) % 360f, 0.85f, 1f)
                    seg(c, 14f * d * k, 0.2f * k)
                    seg(c, 7f * d * k, 0.9f * k)
                }
                TrailFx.FIRE -> {
                    seg(Color(0xFFFF3D12), 16f * d * k, 0.3f * k)
                    seg(Color(0xFFFF9A3D), 9f * d * k, 0.75f * k)
                    seg(Color(0xFFFFF1B0), 3f * d * k, k)
                }
                TrailFx.LIGHTNING -> {
                    val mid = (p0 + p1) / 2f + Offset((random.nextFloat() - 0.5f) * 14f * d, (random.nextFloat() - 0.5f) * 14f * d)
                    for ((s0, s1) in listOf(p0 to mid, mid to p1)) {
                        drawLine(Color(0xFF7DF9FF), s0, s1, strokeWidth = 6f * d * k, cap = StrokeCap.Round, alpha = 0.35f * k)
                        drawLine(Color.White, s0, s1, strokeWidth = 1.8f * d, cap = StrokeCap.Round, alpha = k)
                    }
                }
                TrailFx.MAGIC -> {
                    val c = androidx.compose.ui.graphics.lerp(Color(0xFFFF8AD8), Color(0xFF9AE6FF), 0.5f + 0.5f * sin(i * 0.3f + clock * 3f))
                    seg(c, 10f * d * k, 0.22f * k)
                    seg(c, 4f * d * k, 0.8f * k)
                    seg(Color.White, 1.4f * d, k)
                }
                TrailFx.RUNES -> {
                    seg(Color(0xFFB794FF), 10f * d * k, 0.22f * k)
                    seg(Color(0xFFFFD27A), 3f * d * k, 0.85f * k)
                }
                TrailFx.TRACERS -> if (i % 2 == 0) {
                    seg(Color(0xFF7CFF9E), 4f * d * k, 0.5f * k)
                    seg(Color.White, 1.2f * d, k)
                }
                TrailFx.CHALK -> for (j in 0 until 3) {
                    val o0 = Offset((hash(a.t, j) - 0.5f) * 5f * d, (hash(a.t, j + 7) - 0.5f) * 5f * d)
                    val o1 = Offset((hash(b.t, j) - 0.5f) * 5f * d, (hash(b.t, j + 7) - 0.5f) * 5f * d)
                    drawLine(Color.White, p0 + o0, p1 + o1, strokeWidth = 1.8f * d, cap = StrokeCap.Round, alpha = 0.45f * k)
                }
                TrailFx.SPRAY -> {
                    val c = SprayColors[((b.t * 0.6f).toInt()).mod(SprayColors.size)]
                    seg(c, 7f * d, 0.55f * k)
                    for (j in 0 until 5) {
                        val o = Offset((hash(b.t, j) - 0.5f) * 22f * d, (hash(b.t, j + 11) - 0.5f) * 22f * d)
                        drawCircle(c, radius = (0.6f + hash(b.t, j + 3) * 1.4f) * d, center = p1 + o, alpha = 0.6f * k)
                    }
                }
                TrailFx.INK -> {
                    val w = (2f + 10f * k) * d
                    seg(Color.Black, w + 4f * d, 0.85f)
                    seg(Color.White, w, 0.95f)
                }
                TrailFx.BATS -> {
                    seg(Color(0xFF5A1F6E), 18f * d * k, 0.14f * k)
                    seg(Color(0xFFB04DFF), 5f * d * k, 0.35f * k)
                }
                TrailFx.HEARTS -> {
                    seg(Color(0xFFFF6FA8), 6f * d * k, 0.2f * k)
                    seg(Color(0xFFFFB3D1), 2f * d, 0.9f * k)
                    if (i % 6 == 0) drawPath(heartShape(p1, 4.5f * d * (0.6f + 0.4f * k)), Color(0xFFFF6FA8), alpha = k)
                }
                TrailFx.SLASH -> {
                    seg(Color(0xFFFF2E4D), 8f * d * k * k, 0.4f * k)
                    seg(Color.White, 2.4f * d * k, k)
                }
                TrailFx.ECTO -> {
                    // Ectoplasm: a gooey green stream that wobbles and drips.
                    val wob = Offset(0f, sin(b.n * 0.5f + clock * 6f) * 3f * d * (1f - k))
                    drawLine(Color(0xFF3DFF6B), p0 + wob, p1 + wob, strokeWidth = 18f * d * k, cap = StrokeCap.Round, alpha = 0.16f * k)
                    drawLine(Color(0xFF7CFF6B), p0 + wob, p1 + wob, strokeWidth = 8f * d * k, cap = StrokeCap.Round, alpha = 0.55f * k)
                    drawLine(Color(0xFFE0FFE8), p0 + wob, p1 + wob, strokeWidth = 2f * d, cap = StrokeCap.Round, alpha = 0.8f * k)
                    if (b.n % 11 == 0) {
                        val drip = (1f - k) * 22f * d
                        drawLine(Color(0xFF7CFF6B), p1, p1 + Offset(0f, drip), strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = 0.6f * k)
                        drawCircle(Color(0xFF7CFF6B), radius = 2.6f * d, center = p1 + Offset(0f, drip), alpha = 0.7f * k)
                    }
                }
                TrailFx.SPLASH -> {
                    val c = HoliColors[(b.n / 10).mod(HoliColors.size)]
                    seg(c, 26f * d * (0.4f + 0.6f * k), 0.12f * k)
                    seg(c, 12f * d * (0.5f + 0.5f * k), 0.45f * k)
                    for (j in 0 until 2) {
                        val o = Offset((hash(b.t + b.n, j) - 0.5f) * 26f * d, (hash(b.t + b.n, j + 5) - 0.5f) * 26f * d)
                        drawCircle(c, radius = (0.8f + hash(b.t, j + 2) * 1.6f) * d, center = p1 + o, alpha = 0.6f * k)
                    }
                }
                TrailFx.CUPID -> {
                    seg(Color(0xFFFF4F8B), 10f * d * k, 0.15f * k)
                    seg(Color(0xFFFFE08A), 2.2f * d, 0.95f * k)
                    // The arrowhead rides the newest point; the fletching trails behind it.
                    if (i == ribbon.size - 1) {
                        val dir = (p1 - p0).let { v -> val l = v.getDistance().coerceAtLeast(0.01f); v / l }
                        val nrm = Offset(-dir.y, dir.x)
                        val tip = p1 + dir * 9f * d
                        drawPath(Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(p1.x + nrm.x * 5f * d, p1.y + nrm.y * 5f * d)
                            lineTo(p1.x - nrm.x * 5f * d, p1.y - nrm.y * 5f * d)
                            close()
                        }, Color(0xFFFFE08A), alpha = k)
                        val tail = ribbon[maxOf(0, i - 9)]
                        val tp = Offset(tail.x, tail.y)
                        for (s in listOf(-1f, 1f)) drawLine(Color(0xFFFF4F8B), tp, tp - dir * 9f * d + nrm * s * 6f * d, strokeWidth = 3f * d, cap = StrokeCap.Round, alpha = k)
                    }
                }
                TrailFx.CANDY_CANE -> {
                    val red = (b.n / 4) % 2 == 0
                    seg(Color.White, 11f * d * (0.5f + 0.5f * k), 0.95f * k)
                    if (red) seg(Color(0xFFE0102C), 11f * d * (0.5f + 0.5f * k), 0.95f * k)
                    seg(Color.White, 2.5f * d * k, 0.45f * k)
                }
                TrailFx.SPARKLER -> {
                    seg(Color(0xFFFFB020), 14f * d * k, 0.2f * k)
                    seg(Color(0xFFFFE08A), 5f * d * k, 0.7f * k)
                    seg(Color.White, 2f * d * k, k)
                }
                TrailFx.STARLIGHT -> {
                    seg(Color(0xFF3D7BFF), 14f * d * k, 0.15f * k)
                    seg(Color(0xFFBFD8FF), 3f * d * k, 0.75f * k)
                    if (b.n % 9 == 0) drawPath(starPath(p1, 4f * d * (0.6f + 0.4f * k)), Color.White, alpha = k)
                }
                TrailFx.KENTE -> {
                    val c = KenteColors[(b.n / 3).mod(KenteColors.size)]
                    seg(Color.Black, 12f * d * (0.6f + 0.4f * k), 0.5f * k)
                    seg(c, 9f * d * (0.6f + 0.4f * k), 0.95f * k)
                    if ((b.n / 3) % 2 == 0) seg(KenteColors[(b.n / 3 + 1).mod(KenteColors.size)], 2.5f * d, 0.9f * k)
                }
                TrailFx.DRAGON -> if (b.n % 3 == 0 || i == ribbon.size - 1) {
                    val r = 8f * d * (0.35f + 0.65f * k)
                    if (i == ribbon.size - 1) {
                        val ang = kotlin.math.atan2(p1.y - p0.y, p1.x - p0.x)
                        dragonHead(p1, 11f * d, ang, clock, 1f)
                    } else {
                        dragonScale(p1, r, b.n / 3, k)
                        if (b.n % 18 == 0) for (s in listOf(-1f, 1f)) drawLine(Color(0xFFFFC23D), p1, p1 + Offset(-(p1.y - p0.y), p1.x - p0.x).let { v -> val l = v.getDistance().coerceAtLeast(0.01f); v / l } * s * 14f * d, strokeWidth = 2.5f * d, cap = StrokeCap.Round, alpha = k)
                    }
                }
                TrailFx.SPRINKLE, TrailFx.CONTRAIL, TrailFx.SKID, TrailFx.PAWS, TrailFx.MOONS, TrailFx.STAR_LINE, TrailFx.SAND,
                TrailFx.ROUTE, TrailFx.TRACE, TrailFx.VINE, TrailFx.BUBBLE_STREAM, TrailFx.TRACKS,
                -> tourRibbon(i, a, b, p0, p1, k)
                TrailFx.MATCH, TrailFx.OFF -> Unit
            }
        }
    }

    /** Speed lines streak across the screen when you flick between pages. */
    fun swoosh(direction: Float, color: Color) {
        val d = density
        repeat(16) {
            val y = random.nextFloat() * screen.height
            val x = if (direction > 0f) -20f * d else screen.width + 20f * d
            particles += Particle(
                x, y, direction * (1600f + random.nextFloat() * 900f) * d, 0f,
                life = 0.32f + random.nextFloat() * 0.2f, size = (1f + random.nextFloat() * 1.6f) * d,
                color = if (random.nextFloat() < 0.4f) Color.White else color,
                kind = KIND_SPARK, rot = 0f, spin = 0f, gravity = 0f, drag = 0.4f, phase = 0f,
            )
        }
        running = true
    }

    /** The big ring that rolls up the screen when Home is pressed on the home screen. */
    fun wave(at: Offset, color: Color) {
        rings += Ring(at.x, at.y, 900f * density, 1.1f, color, 4f * density, 0f)
        rings += Ring(at.x, at.y, 700f * density, 1.1f, Color.White.copy(alpha = 0.6f), 2f * density, -0.12f)
        running = true
    }

    fun step(dt: Float) {
        clock += dt
        fever = (fever - dt).coerceAtLeast(0f)
        for (pop in popups) pop.age += dt
        popups.removeAll { it.age >= it.life }
        for (p in particles) {
            p.age += dt
            val drag = exp(-p.drag * dt)
            p.vx *= drag
            p.vy = p.vy * drag + p.gravity * dt
            if (p.kind == KIND_CONFETTI || p.kind == KIND_KENTE) p.vx += sin(p.age * 7f + p.phase) * 60f * density * dt
            if (p.kind == KIND_GHOST || p.kind == KIND_LANTERN || p.kind == KIND_POWDER) p.vx += sin(p.age * 2.5f + p.phase) * 40f * density * dt
            if (p.kind == KIND_BUBBLE || p.kind == KIND_SNOW) p.vx += sin(p.age * 4f + p.phase) * 30f * density * dt
            if (p.kind == KIND_LEAF) p.vx += sin(p.age * 5f + p.phase) * 90f * density * dt
            if (p.kind == KIND_PLANE) {
                // Paper planes swoop: their heading turns one way, then the other.
                val turn = sin(p.age * 2.6f + p.phase) * 2.2f * dt
                val vx = p.vx * cos(turn) - p.vy * sin(turn)
                p.vy = p.vx * sin(turn) + p.vy * cos(turn)
                p.vx = vx
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.spin * dt
        }
        // Bouncy balls bounce off the bottom of the screen.
        val floor = screen.height - 56f * density
        for (p in particles) {
            if (p.kind == KIND_BALL && p.y > floor && p.vy > 0f) {
                p.y = floor
                p.vy = -p.vy * 0.72f
            }
        }
        particles.removeAll { it.age >= it.life }
        for (r in rings) r.age += dt
        rings.removeAll { it.age >= it.life }
        for (b in bolts) b.age += dt
        bolts.removeAll { it.age >= it.life }
        for (st in stamps) {
            st.age += dt
            if (st.kind == STAMP_FIREWORK && !st.fired && st.age > st.life * 0.3f) {
                st.fired = true
                val at = Offset(st.x, st.y)
                val cols = listOf(st.color, Color.White, st.color.copy(alpha = 0.8f))
                spray(at, 46, KIND_SPARK, cols, 200f, 520f, 1.2f, 1.6f, 2.6f, 260f, 1.6f)
                spray(at, 10, KIND_STAR, cols, 60f, 220f, 1.4f, 3f, 5f, 60f, 1.4f)
                rings += Ring(st.x, st.y, 120f * density, 0.6f, st.color, 3f * density, 0f)
            }
            // The present bursts open once it has landed.
            if (st.kind == STAMP_GIFT && !st.fired && st.age > st.life * 0.42f) {
                st.fired = true
                val top = Offset(st.x, st.y - st.size)
                spray(top, 18, KIND_CONFETTI, GiftColors + Color(0xFFFFD36B), 200f, 440f, 1.2f, 3f, 5f, 900f, 1.6f)
                spray(top, 3, KIND_ORNAMENT, XmasLights, 160f, 300f, 1.2f, 5f, 7f, 900f, 1.3f, spread = 1.8f)
                spray(top, 6, KIND_STAR, listOf(Color.White, Color(0xFFFFE08A)), 60f, 200f, 0.8f, 3f, 5f, 0f, 1.5f)
                rings += Ring(top.x, top.y, st.size * 3f, 0.45f, Color(0xFFFFE08A), 2.5f * density, 0f)
            }
            // Each firecracker on the string goes bang in turn.
            if (st.kind == STAMP_CRACKERS) {
                val popped = crackersPopped(st.age / st.life)
                while (st.fireCount < popped) {
                    val c = crackerAt(st, st.fireCount)
                    spray(c, 9, KIND_SPARK, LunarColors + Color.White, 160f, 360f, 0.35f, 1.2f, 2.2f, 300f, 2.2f)
                    spray(c, 2, KIND_CONFETTI, listOf(Color(0xFFFF2E2E), Color(0xFFB00A10)), 100f, 220f, 1f, 2.5f, 3.5f, 700f, 1.6f)
                    rings += Ring(c.x, c.y, st.size * 2.6f, 0.2f, Color(0xFFFFE08A), 2f * density, 0f)
                    st.fireCount++
                }
            }
            // The gum bubble pops at the end of its stretch.
            if (st.kind == STAMP_GUM && !st.fired && st.age > st.life * 0.72f) {
                st.fired = true
                val at = Offset(st.x, st.y)
                spray(at, 14, KIND_CONFETTI, GumColors, 200f, 420f, 0.8f, 3f, 5f, 900f, 1.8f)
                rings += Ring(st.x, st.y, st.size * 1.8f, 0.3f, Color(0xFFFF8FD0), 3f * density, 0f)
            }
        }
        stamps.removeAll { it.age >= it.life }
        if (ribbon.isNotEmpty()) {
            val life = ribbonLife()
            ribbon.removeAll { clock - it.t > life }
        }
        if (chargeAt.isSpecified) {
            val before = chargeLevel
            chargeLevel = ((clock - chargeStart - 0.28f) / 1.05f).coerceIn(0f, 1f)
            // A tick every quarter so you can feel it fill.
            if ((before * 4f).toInt() != (chargeLevel * 4f).toInt()) onPack?.invoke(pack, SLOT_CHARGE, false)
        }
        // While charging, motes are pulled in toward the finger.
        if (chargeAt.isSpecified && chargeLevel > 0.05f && random.nextFloat() < 0.6f) {
            val a = random.nextFloat() * TAU
            val r = (70f + random.nextFloat() * 40f) * density
            val c = packColor(pack, clock)
            particles += Particle(
                chargeAt.x + cos(a) * r, chargeAt.y + sin(a) * r, -cos(a) * r * 3f, -sin(a) * r * 3f,
                life = 0.3f, size = (1.5f + random.nextFloat() * 2f) * density, color = if (random.nextBoolean()) Color.White else c,
                kind = KIND_SPARK, rot = 0f, spin = 0f, gravity = 0f, drag = 0f, phase = 0f,
            )
        }
        frame++
        if (particles.isEmpty() && rings.isEmpty() && popups.isEmpty() && bolts.isEmpty() && stamps.isEmpty() && ribbon.isEmpty() &&
            fever <= 0f && clock - lastComboTap > 1f && !chargeAt.isSpecified && !cursor.isSpecified
        ) running = false
    }

    fun DrawScope.drawFx() {
        @Suppress("UNUSED_VARIABLE")
        val invalidateOn = frame
        screen = size
        if (fever > 0f) drawFever()
        drawRibbon()
        for (st in stamps) drawStamp(st)
        for (b in bolts) {
            val k = b.age / b.life
            // Lightning flickers as it fades.
            val flick = if (((b.age * 40f).toInt() % 3) == 0) 0.45f else 1f
            val a = (1f - k) * flick
            drawPath(b.path, b.color, alpha = a * 0.35f, style = Stroke(b.width * 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(b.path, b.color, alpha = a * 0.8f, style = Stroke(b.width * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(b.path, Color.White, alpha = a, style = Stroke(b.width * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (chargeAt.isSpecified && chargeLevel > 0f) drawCharge()
        if (cursor.isSpecified && pack != ClickPack.NONE) drawCursor()
        for (r in rings) {
            if (r.age < 0f) continue
            val k = (r.age / r.life).coerceIn(0f, 1f)
            val fade = (1f - k) * (1f - k)
            drawCircle(
                r.color,
                radius = r.maxRadius * easeOutCubic(k),
                center = Offset(r.x, r.y),
                alpha = fade,
                style = Stroke(width = r.width * (1f - k * 0.6f)),
            )
        }
        for (p in particles) {
            val k = p.age / p.life
            val alpha = (1f - k).coerceIn(0f, 1f)
            val at = Offset(p.x, p.y)
            when (p.kind) {
                KIND_SPARK -> drawLine(
                    p.color,
                    start = Offset(p.x - p.vx * 0.035f, p.y - p.vy * 0.035f),
                    end = at,
                    strokeWidth = p.size,
                    cap = StrokeCap.Round,
                    alpha = alpha,
                )
                KIND_DOT -> drawCircle(p.color, radius = p.size * (1f - k * 0.7f), center = at, alpha = alpha * 0.9f)
                KIND_CONFETTI -> rotate(p.rot, pivot = at) {
                    val flip = abs(cos(p.age * 9f + p.phase)).coerceAtLeast(0.15f)
                    drawRect(
                        p.color,
                        topLeft = Offset(p.x - p.size, p.y - p.size * 0.5f * flip),
                        size = Size(p.size * 2f, p.size * flip),
                        alpha = alpha,
                    )
                }
                KIND_BEAD -> {
                    // A tiny chrome sphere: highlight up-left, shadow down-right, colored rim light.
                    val r = p.size * (1f - k * 0.4f)
                    drawCircle(
                        radialBrush(
                            listOf(metal.first, metal.second, metal.third),
                            center = Offset(p.x - r * 0.35f, p.y - r * 0.4f),
                            radius = r * 1.5f,
                        ),
                        radius = r,
                        center = at,
                        alpha = alpha,
                    )
                    drawCircle(p.color, radius = r, center = at, alpha = alpha * 0.5f, style = Stroke(r * 0.25f))
                }
                KIND_BUBBLE -> {
                    val r = p.size * (0.8f + 0.2f * k)
                    // Pops at the end of its life.
                    if (k < 0.92f) {
                        drawCircle(p.color.copy(alpha = 0.12f), radius = r, center = at, alpha = alpha)
                        drawCircle(Color.White, radius = r, center = at, alpha = alpha * 0.7f, style = Stroke(1.dp.toPx()))
                        drawCircle(Color.White, radius = r * 0.22f, center = Offset(p.x - r * 0.4f, p.y - r * 0.4f), alpha = alpha * 0.9f)
                    } else {
                        drawCircle(Color.White, radius = r * 1.4f, center = at, alpha = 0.6f, style = Stroke(0.8f.dp.toPx()))
                    }
                }
                KIND_SNOW -> rotate(p.rot, pivot = at) {
                    val r = p.size * (1f - k * 0.3f)
                    for (i in 0 until 3) {
                        val a = i * PI.toFloat() / 3f
                        val dx = cos(a) * r
                        val dy = sin(a) * r
                        drawLine(p.color, Offset(p.x - dx, p.y - dy), Offset(p.x + dx, p.y + dy), strokeWidth = r * 0.22f, cap = StrokeCap.Round, alpha = alpha)
                    }
                    drawCircle(Color.White, radius = r * 0.25f, center = at, alpha = alpha)
                }
                KIND_EMBER -> {
                    val flicker = 0.6f + 0.4f * sin(p.age * 30f + p.phase)
                    val r = p.size * (1f - k * 0.5f)
                    drawCircle(
                        radialBrush(listOf(p.color.copy(alpha = 0.6f), p.color.copy(alpha = 0f)), center = at, radius = r * 4f),
                        radius = r * 4f,
                        center = at,
                        alpha = alpha * flicker,
                    )
                    drawCircle(Color(0xFFFFF3C4), radius = r, center = at, alpha = alpha * flicker)
                }
                KIND_HEART -> rotate(p.rot, pivot = at) {
                    val r = p.size * (1f - k * 0.3f) * (1f + 0.12f * sin(p.age * 14f))
                    drawPath(heartPath(at, r), p.color, alpha = alpha)
                    drawCircle(Color.White, radius = r * 0.16f, center = Offset(p.x - r * 0.35f, p.y - r * 0.25f), alpha = alpha * 0.8f)
                }
                KIND_COIN -> {
                    val r = p.size
                    val flip = abs(cos(p.rot * 0.02f)).coerceAtLeast(0.12f)
                    drawOval(
                        Brush.linearGradient(listOf(Gold[0], Gold[1], Gold[2]), start = Offset(p.x - r, p.y - r), end = Offset(p.x + r, p.y + r)),
                        topLeft = Offset(p.x - r * flip, p.y - r), size = Size(r * 2f * flip, r * 2f), alpha = alpha,
                    )
                    drawOval(Color(0xFFB07A10), topLeft = Offset(p.x - r * flip * 0.7f, p.y - r * 0.7f), size = Size(r * 1.4f * flip, r * 1.4f), alpha = alpha, style = Stroke(r * 0.18f))
                }
                KIND_PETAL -> rotate(p.rot, pivot = at) {
                    val r = p.size
                    val petal = Path().apply {
                        moveTo(p.x, p.y - r)
                        cubicTo(p.x + r * 0.9f, p.y - r * 0.6f, p.x + r * 0.7f, p.y + r * 0.7f, p.x, p.y + r)
                        cubicTo(p.x - r * 0.7f, p.y + r * 0.7f, p.x - r * 0.9f, p.y - r * 0.6f, p.x, p.y - r)
                        close()
                    }
                    val flip = abs(cos(p.age * 5f + p.phase)).coerceAtLeast(0.3f)
                    scale(flip, 1f, pivot = at) {
                        drawPath(petal, Brush.verticalGradient(listOf(p.color, p.color.copy(alpha = 0.6f)), startY = p.y - r, endY = p.y + r), alpha = alpha)
                    }
                }
                KIND_PIXEL -> {
                    val grid = 3f * density
                    val s = p.size * (1f - k * 0.3f)
                    val px = (p.x / grid).toInt() * grid
                    val py = (p.y / grid).toInt() * grid
                    drawRect(p.color, topLeft = Offset(px - s / 2f, py - s / 2f), size = Size(s, s), alpha = alpha)
                }
                KIND_DIAMOND -> rotate(p.rot, pivot = at) {
                    val r = p.size
                    val gem = Path().apply {
                        moveTo(p.x, p.y - r)
                        lineTo(p.x + r * 0.62f, p.y - r * 0.25f)
                        lineTo(p.x, p.y + r)
                        lineTo(p.x - r * 0.62f, p.y - r * 0.25f)
                        close()
                    }
                    drawPath(gem, Brush.linearGradient(listOf(Color.White, p.color, Color(0xFF7FB8FF)), start = Offset(p.x - r, p.y - r), end = Offset(p.x + r, p.y + r)), alpha = alpha)
                    drawLine(Color.White, Offset(p.x - r * 0.62f, p.y - r * 0.25f), Offset(p.x + r * 0.62f, p.y - r * 0.25f), strokeWidth = r * 0.1f, alpha = alpha)
                    val glint = sin(p.age * 12f + p.phase).coerceAtLeast(0f)
                    if (glint > 0.6f) drawPath(starPath(Offset(p.x + r * 0.3f, p.y - r * 0.4f), r * 0.7f * glint), Color.White, alpha = alpha)
                }
                KIND_NOTE -> rotate(p.rot, pivot = at) {
                    val r = p.size * 0.42f
                    val sway = sin(p.age * 6f + p.phase) * r * 0.6f
                    val head = Offset(p.x + sway, p.y)
                    drawOval(p.color, topLeft = Offset(head.x - r * 1.2f, head.y - r * 0.85f), size = Size(r * 2.4f, r * 1.7f), alpha = alpha)
                    drawLine(p.color, Offset(head.x + r * 1.05f, head.y), Offset(head.x + r * 1.05f, head.y - r * 4f), strokeWidth = r * 0.35f, alpha = alpha)
                    drawLine(p.color, Offset(head.x + r * 1.05f, head.y - r * 4f), Offset(head.x + r * 2.4f, head.y - r * 2.8f), strokeWidth = r * 0.4f, cap = StrokeCap.Round, alpha = alpha)
                }
                KIND_SHARD -> rotate(p.rot, pivot = at) {
                    val r = p.size
                    val shard = Path().apply {
                        moveTo(p.x, p.y - r * 1.3f)
                        lineTo(p.x + r * 0.5f, p.y + r * 0.6f)
                        lineTo(p.x - r * 0.4f, p.y + r * 0.4f)
                        close()
                    }
                    drawPath(shard, p.color.copy(alpha = 0.55f), alpha = alpha)
                    drawPath(shard, Color.White, alpha = alpha, style = Stroke(r * 0.12f))
                }
                KIND_BAT -> {
                    val r = p.size
                    val flap = sin(p.age * 26f + p.phase)
                    val wing = Path().apply {
                        moveTo(p.x, p.y)
                        quadraticTo(p.x - r * 0.9f, p.y - r * (0.2f + 0.8f * flap), p.x - r * 2f, p.y - r * 0.3f * flap)
                        quadraticTo(p.x - r * 1.3f, p.y + r * 0.2f, p.x - r * 1.1f, p.y + r * 0.45f)
                        quadraticTo(p.x - r * 0.5f, p.y + r * 0.1f, p.x, p.y + r * 0.35f)
                        quadraticTo(p.x + r * 0.5f, p.y + r * 0.1f, p.x + r * 1.1f, p.y + r * 0.45f)
                        quadraticTo(p.x + r * 1.3f, p.y + r * 0.2f, p.x + r * 2f, p.y - r * 0.3f * flap)
                        quadraticTo(p.x + r * 0.9f, p.y - r * (0.2f + 0.8f * flap), p.x, p.y)
                        close()
                    }
                    // Night Bunny bats are pink-rimmed; others take their own color.
                    val rim = if (p.color == Color.Black) Color(0xFFFF5FA8) else p.color
                    drawPath(wing, Color(0xFF2A1240), alpha = alpha)
                    drawPath(wing, rim, alpha = alpha * 0.8f, style = Stroke(r * 0.12f))
                    drawCircle(Color(0xFF2A1240), radius = r * 0.42f, center = Offset(p.x, p.y + r * 0.1f), alpha = alpha)
                    drawCircle(rim, radius = r * 0.09f, center = Offset(p.x - r * 0.15f, p.y + r * 0.05f), alpha = alpha)
                    drawCircle(rim, radius = r * 0.09f, center = Offset(p.x + r * 0.15f, p.y + r * 0.05f), alpha = alpha)
                }
                KIND_PUFF -> {
                    val r = p.size * (0.6f + 1.4f * k)
                    drawCircle(p.color, radius = r, center = at, alpha = alpha * 0.55f)
                    drawCircle(Color.White, radius = r * 0.5f, center = Offset(p.x - r * 0.25f, p.y - r * 0.25f), alpha = alpha * 0.3f)
                }
                KIND_SKULL -> rotate(p.rot, pivot = at) { drawSkullBow(at, p.size, alpha) }
                KIND_BALL -> {
                    val r = p.size
                    drawCircle(radialBrush(listOf(Color.White, p.color, p.color.copy(alpha = 0.8f)), center = Offset(p.x - r * 0.35f, p.y - r * 0.4f), radius = r * 1.6f), radius = r, center = at, alpha = alpha)
                }
                KIND_COMET -> {
                    val tail = Offset(p.x - p.vx * 0.16f, p.y - p.vy * 0.16f)
                    drawLine(Brush.linearGradient(listOf(Color.Transparent, p.color), start = tail, end = at), tail, at, strokeWidth = p.size, cap = StrokeCap.Round, alpha = alpha)
                    drawCircle(Color.White, radius = p.size * 0.8f, center = at, alpha = alpha)
                }
                KIND_RUNE -> rotate(p.rot * 0.2f, pivot = at) {
                    val glow = 0.6f + 0.4f * sin(p.age * 10f + p.phase)
                    val idx = (p.phase * 10f).toInt()
                    drawRune(idx, at, p.size, p.color, alpha * 0.35f * glow, p.size * 0.32f)
                    drawRune(idx, at, p.size, Color.White, alpha * glow, p.size * 0.1f)
                }
                KIND_SYMBOL -> rotate(p.rot * 0.3f, pivot = at) {
                    MathPaint.textAlign = android.graphics.Paint.Align.CENTER
                    drawLabel(MathGlyphs[((p.phase * 10f).toInt()).mod(MathGlyphs.size)], p.x, p.y + p.size * 0.5f, p.size * 1.5f, p.color, alpha, MathPaint)
                }
                KIND_TWINKLE -> {
                    val tw = 0.6f + 0.4f * sin(p.age * 16f + p.phase)
                    val r = p.size * tw * (1f - k * 0.4f)
                    rotate(p.rot * 0.2f, pivot = at) { drawPath(twinklePath(at, r, into = scratch), p.color, alpha = alpha) }
                    drawCircle(Color.White, radius = r * 0.22f, center = at, alpha = alpha)
                }
                KIND_BOW -> rotate(p.rot * 0.3f, pivot = at) { drawBow(at, p.size, p.color, alpha) }
                KIND_CASING -> rotate(p.rot, pivot = at) {
                    val cw = p.size * 0.8f
                    val ch = p.size * 2.2f
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF8A5A10), Color(0xFFFFE08A), Color(0xFFB07A20)), startX = p.x - cw / 2f, endX = p.x + cw / 2f),
                        topLeft = Offset(p.x - cw / 2f, p.y - ch / 2f), size = Size(cw, ch),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cw * 0.3f), alpha = alpha,
                    )
                    drawRect(Color(0xFF5A3A08), topLeft = Offset(p.x - cw / 2f, p.y + ch / 2f - cw * 0.35f), size = Size(cw, cw * 0.35f), alpha = alpha)
                }
                KIND_PAINT -> {
                    val tail = Offset(p.x - p.vx * 0.025f, p.y - p.vy * 0.025f)
                    drawLine(p.color, tail, at, strokeWidth = p.size * 1.7f, cap = StrokeCap.Round, alpha = alpha)
                    drawCircle(Color.White, radius = p.size * 0.3f, center = Offset(p.x - p.size * 0.3f, p.y - p.size * 0.3f), alpha = alpha * 0.5f)
                }
                KIND_PUMPKIN -> rotate(p.rot * 0.2f, pivot = at) { pumpkin(at, p.size, 0.6f + 0.4f * sin(p.age * 20f + p.phase), alpha, (p.phase * 3f).toInt() % 3) }
                KIND_GHOST -> rotate(sin(p.age * 3f + p.phase) * 12f, pivot = at) { ghost(at, p.size, p.age + p.phase, alpha * 0.9f, p.color) }
                KIND_POWDER -> {
                    val r = p.size * (0.7f + 2.2f * k)
                    glow(at, r, p.color, 0.5f * alpha)
                    drawCircle(p.color, radius = p.size * 0.3f * (1f - k), center = at, alpha = alpha * 0.8f)
                }
                KIND_KISS -> rotate(p.rot * 0.2f, pivot = at) { kiss(at, p.size, p.color, alpha) }
                KIND_CANDY -> rotate(p.rot * 0.2f, pivot = at) { candyHeart(at, p.size, p.color, CandyHeartWords[((p.phase * 10f).toInt()).mod(CandyHeartWords.size)], alpha, scratch) }
                KIND_ORNAMENT -> rotate(p.rot * 0.15f, pivot = at) { ornament(at, p.size, p.color, alpha) }
                KIND_DREIDEL -> dreidel(at, p.size, p.age * 14f + p.phase, p.rot * 0.1f, (p.phase * 10f).toInt(), alpha)
                KIND_GELT -> gelt(at, p.size, p.rot * 0.03f, alpha)
                KIND_KENTE -> rotate(p.rot, pivot = at) {
                    val flip = abs(cos(p.age * 8f + p.phase)).coerceAtLeast(0.25f)
                    kenteBand(Offset(p.x - p.size, p.y), Offset(p.x + p.size, p.y), p.size * 0.7f * flip, p.phase, alpha)
                }
                KIND_LANTERN -> skyLantern(at, p.size, p.age + p.phase, alpha)
                KIND_CRACKER -> rotate(p.rot, pivot = at) { firecracker(at, p.size, p.age, alpha) }
                KIND_STAR -> {
                    val twinkle = 0.55f + 0.45f * sin(p.age * 18f + p.phase)
                    val s = p.size * twinkle * (1f - k * 0.5f)
                    drawLine(p.color, Offset(p.x - s, p.y), Offset(p.x + s, p.y), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawLine(p.color, Offset(p.x, p.y - s), Offset(p.x, p.y + s), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawCircle(Color.White, radius = s * 0.22f, center = at, alpha = alpha)
                }
                else -> if (p.kind >= KIND_TOUR) drawTourParticle(p, at, alpha)
            }
        }
        for (pop in popups) {
            val k = pop.age / pop.life
            val pop0 = easeOutBack((k * 4f).coerceAtMost(1f))
            drawIntoCanvas { canvas ->
                textPaint.textSize = pop.size * pop0
                textPaint.color = pop.color.copy(alpha = (1f - k * k).coerceIn(0f, 1f)).toArgb()
                textPaint.setShadowLayer(8f * density, 0f, 2f * density, android.graphics.Color.argb(160, 0, 0, 0))
                canvas.nativeCanvas.drawText(pop.text, pop.x, pop.y - k * 30f * density, textPaint)
            }
        }
    }

    private val scratch = Path()

    private val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD_ITALIC)
    }

    /** Fever: a rainbow glow breathes around the edges of the screen. */
    private fun DrawScope.drawFever() {
        val k = (fever / 6f).coerceIn(0f, 1f)
        val fade = (fever.coerceAtMost(1f)) * (if (k > 0.95f) (1f - k) * 20f else 1f).coerceIn(0f, 1f)
        val hue = (clock * 120f) % 360f
        val edge = 46f * density
        val c1 = hsv(hue, 0.8f, 1f)
        val c2 = hsv((hue + 120f) % 360f, 0.8f, 1f)
        val pulse = 0.55f + 0.45f * sin(clock * 9f)
        val a = 0.45f * fade * pulse
        drawRect(Brush.verticalGradient(listOf(c1.copy(alpha = a), Color.Transparent), endY = edge * 2f))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, c2.copy(alpha = a)), startY = size.height - edge * 2f))
        drawRect(Brush.horizontalGradient(listOf(c2.copy(alpha = a), Color.Transparent), endX = edge))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, c1.copy(alpha = a)), startX = size.width - edge))
    }

    // ------------------------------------------------------------------------------
    // Whole-screen moments, for phone events and notifications
    // ------------------------------------------------------------------------------

    /** [what] falls from the top of the screen (or rises from the bottom for embers and bubbles). */
    fun rain(what: Rain, color: Color, count: Int = 40) {
        val d = density
        val up = what == Rain.EMBERS || what == Rain.BUBBLES
        repeat(count) {
            val x = random.nextFloat() * screen.width
            val y = if (up) screen.height + random.nextFloat() * 200f * d else -random.nextFloat() * 260f * d - 10f * d
            val (kind, cols, g) = when (what) {
                Rain.HEARTS -> Triple(KIND_HEART, listOf(color, Color(0xFFFF6FAE), Color.White), 160f)
                Rain.COINS -> Triple(KIND_COIN, Gold, 700f)
                Rain.CONFETTI -> Triple(KIND_CONFETTI, ConfettiColors + color, 260f)
                Rain.STARS -> Triple(KIND_STAR, listOf(color, Color.White), 90f)
                Rain.PETALS -> Triple(KIND_PETAL, PetalColors, 90f)
                Rain.NOTES -> Triple(KIND_NOTE, listOf(color, Color.White, Color(0xFF7DF9FF)), 120f)
                Rain.SNOW -> Triple(KIND_SNOW, FrostColors, 80f)
                Rain.EMBERS -> Triple(KIND_EMBER, EmberColors, -220f)
                Rain.BUBBLES -> Triple(KIND_BUBBLE, listOf(color, Color.White), -200f)
            }
            particles += Particle(
                x, y, (random.nextFloat() - 0.5f) * 60f * d, (if (up) -1f else 1f) * (60f + random.nextFloat() * 120f) * d,
                life = 3.2f + random.nextFloat(), size = (4f + random.nextFloat() * 4f) * d * (if (kind == KIND_EMBER) 0.5f else 1f),
                color = cols[random.nextInt(cols.size)], kind = kind, rot = random.nextFloat() * 360f,
                spin = (random.nextFloat() - 0.5f) * 400f, gravity = g * d, drag = 0.9f, phase = random.nextFloat() * TAU,
            )
        }
        trim()
        running = true
    }

    /** The edges of the screen glow in [color], [pulses] times. */
    fun edgeGlow(color: Color, pulses: Int = 2) {
        stamps += Stamp(STAMP_EDGE, 0f, 0f, pulses.toFloat(), color, 0.7f * pulses)
        running = true
    }

    /** A short line of text in a glass pill near the top. */
    fun banner(text: String, color: Color, seconds: Float = 2.4f) {
        stamps.removeAll { it.kind == STAMP_BANNER }
        stamps += Stamp(STAMP_BANNER, screen.width / 2f, 96f * density, 14f * density, color, seconds, text = text)
        running = true
    }

    /** Rockets that climb and burst, one after another. */
    fun fireworks(count: Int = 6) {
        repeat(count) { i ->
            val x = screen.width * (0.15f + 0.7f * random.nextFloat())
            val y = screen.height * (0.12f + 0.3f * random.nextFloat())
            stamps += Stamp(STAMP_FIREWORK, x, y, 0f, FeverColors[i.mod(FeverColors.size)], 1.8f, delay = i * 0.35f)
        }
        running = true
    }

    /** A bolt runs up from the charging port. */
    fun chargeBolt(color: Color) {
        val bottom = Offset(screen.width / 2f, screen.height)
        val top = Offset(screen.width / 2f + (random.nextFloat() - 0.5f) * 60f * density, screen.height * 0.6f)
        bolt(bottom, top, color, 3f * density, 0.8f, branches = true)
        spray(top, 24, KIND_SPARK, listOf(Color.White, color), 160f, 420f, 0.6f, 1.6f, 2.6f, 500f, 1.6f)
        rings += Ring(top.x, top.y, 80f * density, 0.5f, color, 3f * density, 0f)
        running = true
    }

    /** Chrome curtains part from the middle. */
    fun curtain(color: Color) {
        stamps += Stamp(STAMP_CURTAIN, 0f, 0f, 0f, color, 0.95f)
        running = true
    }

    /** A comet streaks across carrying [label]. */
    fun comet(label: String, color: Color) {
        val d = density
        particles += Particle(-20f * d, screen.height * 0.2f, 1100f * d, 420f * d, 1.4f, 4f * d, color, KIND_COMET, 0f, 0f, 0f, 0.2f, 0f)
        spray(Offset(screen.width / 2f, screen.height * 0.35f), 20, KIND_STAR, listOf(color, Color.White), 40f, 200f, 1.6f, 3f, 5f, 0f, 1.2f)
        banner("New: $label", color)
        running = true
    }

    /** A little tombstone rises for an app that's gone. */
    fun tombstone(label: String) {
        stamps += Stamp(STAMP_TOMB, screen.width / 2f, screen.height * 0.6f, 40f * density, Color(0xFF9AA3AE), 3f, text = label)
        running = true
    }

    /** A paper plane glides across, trailing a contrail. */
    fun plane(color: Color, text: String) {
        stamps += Stamp(STAMP_PLANE, 0f, screen.height * 0.24f, 16f * density, color, 2.6f)
        banner(text, color)
        running = true
    }

    /** It's very late: a sleepy moon. */
    fun moon(text: String) {
        stamps += Stamp(STAMP_MOON, screen.width * 0.78f, 150f * density, 26f * density, Color(0xFFFFF1B8), 4.5f)
        banner(text, Color(0xFFB9C4FF), 3.5f)
        running = true
    }

    /** A comic word at [at]. */
    fun comic(at: Offset, text: String, color: Color = Color(0xFFFFD84F)) {
        stamps += Stamp(STAMP_COMIC, at.x, at.y, 30f * density, color, 1f, (random.nextFloat() - 0.5f) * 20f, text)
        running = true
    }

    /** A burst of the current style somewhere along the edges of the screen. */
    fun edgeBursts(color: Color, style: TouchFx, count: Int = 4) {
        repeat(count) {
            val side = random.nextInt(4)
            val at = when (side) {
                0 -> Offset(random.nextFloat() * screen.width, 40f * density)
                1 -> Offset(screen.width - 30f * density, random.nextFloat() * screen.height)
                2 -> Offset(random.nextFloat() * screen.width, screen.height - 60f * density)
                else -> Offset(30f * density, random.nextFloat() * screen.height)
            }
            burstInternal(at, color, 1.2f, style, poke = false, critRoll = false)
        }
    }

    val screenSize: Size get() = screen

    // ------------------------------------------------------------------------------
    // Click packs
    // ------------------------------------------------------------------------------

    /**
     * A tap on empty space. Two quick taps close together are a double-tap, which plays the
     * pack's double effect instead.
     */
    fun emptyTap(at: Offset, color: Color) {
        val double = pack != ClickPack.NONE && clock - lastTapClock < 0.32f && lastTapAt.isSpecified &&
            (at - lastTapAt).getDistance() < 70f * density
        lastTapClock = if (double) -10f else clock
        lastTapAt = at
        if (double) {
            lastPoke = at
            pokes++
            onPack?.invoke(pack, SLOT_DOUBLE, false)
            packEffect(at, color, 1.2f, SLOT_DOUBLE)
            trim()
            running = true
        } else {
            burst(at, color)
        }
    }

    /**
     * A finger went down on empty space with a pack on: after a short grace it starts to
     * charge, filling over about a second. [step] fills it, so it grows without touch events.
     */
    fun startCharge(at: Offset) {
        if (pack == ClickPack.NONE) return
        chargeAt = at
        chargeStart = clock
        chargeLevel = 0f
        running = true
    }

    private var chargeStart = 0f

    /** Let go of a charge: the bigger the charge, the bigger the blast. */
    fun release(at: Offset) {
        val level = chargeLevel
        chargeAt = Offset.Unspecified
        chargeLevel = 0f
        if (pack == ClickPack.NONE || level < 0.15f) return
        lastPoke = at
        pokes++
        onPack?.invoke(pack, SLOT_RELEASE, level > 0.9f)
        packEffect(at, packColor(pack, clock), 0.8f + level * 1.6f, SLOT_RELEASE)
        trim()
        running = true
    }

    fun cancelCharge() {
        chargeAt = Offset.Unspecified
        chargeLevel = 0f
    }

    /** The finger left the screen. */
    fun lift() {
        cursor = Offset.Unspecified
        ribbonBroken = true
    }

    private fun packEffect(at: Offset, accent: Color, power: Float, slot: Int) {
        val d = density
        val p = power * energy.coerceIn(0.5f, 1.6f)
        val c = packColor(pack, clock)
        fun n(base: Int) = (base * p).toInt().coerceAtLeast(base / 2 + 1)
        when (pack) {
            ClickPack.NONE -> Unit
            ClickPack.CROWN_RIG -> when (slot) {
                SLOT_TAP -> {
                    stamps += Stamp(STAMP_CROWN, at.x, at.y, 16f * d * p, c, 0.9f)
                    spray(at, n(8), KIND_SPARK, Gold, 120f, 300f, 0.45f, 1.5f, 2.5f, 500f, 2f)
                }
                SLOT_DOUBLE -> {
                    spray(at, n(16), KIND_COIN, Gold, 260f, 560f, 1.3f, 4f, 6.5f, 1200f, 1.1f, spread = 1.8f, spin = 1000f)
                    rings += Ring(at.x, at.y, 50f * d, 0.4f, c, 3f * d, 0f)
                }
                else -> {
                    stamps += Stamp(STAMP_CROWN, at.x, at.y, 30f * d * p, c, 1.3f)
                    coinRain(n(26))
                    goldRings(at, p)
                }
            }
            ClickPack.NIGHT_BUNNY -> when (slot) {
                SLOT_TAP -> {
                    spray(at, 1, KIND_SKULL, listOf(Color.White), 40f, 90f, 1f, 9f, 11f, -60f, 2f, spin = 60f)
                    spray(at, n(5), KIND_HEART, BunnyColors, 90f, 220f, 1f, 4f, 7f, -40f, 2f, spread = 2.6f, spin = 90f)
                }
                SLOT_DOUBLE -> {
                    spray(at, n(5), KIND_BAT, listOf(Color.Black), 140f, 300f, 1.6f, 6f, 9f, -60f, 0.9f, spread = 3f)
                    rings += Ring(at.x, at.y, 46f * d, 0.45f, c, 2f * d, 0f)
                }
                else -> {
                    spray(at, n(26), KIND_HEART, BunnyColors, 160f, 520f, 1.4f, 5f, 10f, -20f, 1.8f, spread = TAU, spin = 120f)
                    spray(at, n(4), KIND_BAT, listOf(Color.Black), 160f, 340f, 1.8f, 7f, 10f, -60f, 0.9f, spread = 3f)
                    spray(at, 3, KIND_SKULL, listOf(Color.White), 80f, 200f, 1.4f, 9f, 13f, -60f, 1.5f, spread = 3f, spin = 100f)
                    rings += Ring(at.x, at.y, 140f * d * p, 0.6f, c, 4f * d, 0f)
                    rings += Ring(at.x, at.y, 110f * d * p, 0.6f, Color(0xFF2A1240), 6f * d, -0.05f)
                }
            }
            ClickPack.LIQUID_CHROME -> when (slot) {
                SLOT_TAP -> burstInternal(at, accent, p, TouchFx.CHROME, poke = false, critRoll = false)
                SLOT_DOUBLE -> {
                    // A crown splash: beads thrown up in a ring.
                    repeat(n(18)) { i ->
                        val a = (-PI / 2).toFloat() + (i / 18f - 0.5f) * 2.8f
                        val speed = (300f + random.nextFloat() * 160f) * d
                        particles += Particle(at.x, at.y, cos(a) * speed, sin(a) * speed, 0.9f, (2.5f + random.nextFloat() * 2f) * d, accent, KIND_BEAD, 0f, 0f, 1300f * d, 1f, 0f)
                    }
                    repeat(3) { i -> rings += Ring(at.x, at.y, (50f + i * 24f) * d, 0.7f, metal.first, (2.5f - i * 0.6f) * d, -i * 0.1f) }
                }
                else -> {
                    burstInternal(at, accent, p * 1.6f, TouchFx.CHROME, poke = false, critRoll = false)
                    repeat(4) { i -> rings += Ring(at.x, at.y, (90f + i * 40f) * d * p, 0.9f, if (i % 2 == 0) metal.first else accent, (4f - i * 0.7f) * d, -i * 0.09f) }
                }
            }
            ClickPack.VOLT -> when (slot) {
                SLOT_TAP -> {
                    repeat(3) {
                        val a = random.nextFloat() * TAU
                        val len = (40f + random.nextFloat() * 50f) * d * p
                        bolt(at, at + Offset(cos(a) * len, sin(a) * len), c, 1.8f * d, 0.3f)
                    }
                    spray(at, n(8), KIND_SPARK, listOf(Color.White, c), 160f, 360f, 0.4f, 1.4f, 2.2f, 400f, 2.2f)
                }
                SLOT_DOUBLE -> {
                    repeat(6) { i ->
                        val a = i * TAU / 6f + random.nextFloat() * 0.4f
                        val len = (70f + random.nextFloat() * 40f) * d
                        bolt(at, at + Offset(cos(a) * len, sin(a) * len), c, 2f * d, 0.4f, branches = true)
                    }
                    rings += Ring(at.x, at.y, 80f * d, 0.3f, Color.White, 3f * d, 0f)
                }
                else -> {
                    // A lightning strike from the top of the screen down to the finger.
                    val top = Offset(at.x + (random.nextFloat() - 0.5f) * 160f * d, 0f)
                    bolt(top, at, c, 3.2f * d * p.coerceAtMost(2f), 0.7f, branches = true)
                    bolt(top + Offset(20f * d, 0f), at, Color.White, 1.6f * d, 0.5f, branches = true)
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, c, 0.35f)
                    spray(at, n(30), KIND_SPARK, listOf(Color.White, c, Color(0xFFB0F4FF)), 200f, 620f, 0.6f, 1.6f, 2.8f, 700f, 1.8f)
                    rings += Ring(at.x, at.y, 120f * d * p, 0.45f, c, 4f * d, 0f)
                }
            }
            ClickPack.BUBBLEGUM -> when (slot) {
                SLOT_TAP -> burstInternal(at, c, p, TouchFx.BUBBLES, poke = false, critRoll = false)
                SLOT_DOUBLE -> stamps += Stamp(STAMP_GUM, at.x, at.y, 26f * d, c, 0.8f)
                else -> {
                    stamps += Stamp(STAMP_GUM, at.x, at.y, 34f * d * p, c, 1.2f)
                    spray(at, n(12), KIND_BUBBLE, GumColors, 60f, 200f, 1.8f, 5f, 12f, -80f, 1.6f)
                }
            }
            ClickPack.FROST -> when (slot) {
                SLOT_TAP -> {
                    burstInternal(at, c, p * 0.8f, TouchFx.SNOWFLAKES, poke = false, critRoll = false)
                    stamps += Stamp(STAMP_CRACK, at.x, at.y, 26f * d, Color.White, 0.8f, path = crackPath(at, 26f * d, 5))
                }
                SLOT_DOUBLE -> {
                    spray(at, n(14), KIND_SHARD, FrostColors, 160f, 420f, 1f, 4f, 7f, 900f, 1.3f, spin = 400f)
                    rings += Ring(at.x, at.y, 50f * d, 0.4f, Color.White, 2f * d, 0f)
                }
                else -> {
                    stamps += Stamp(STAMP_CRACK, at.x, at.y, 90f * d * p, Color.White, 1.3f, path = crackPath(at, 90f * d * p, 9))
                    spray(at, n(28), KIND_SHARD, FrostColors, 200f, 640f, 1.3f, 5f, 10f, 1100f, 1.2f, spin = 500f)
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, Color(0xFFDDF6FF), 0.3f)
                }
            }
            ClickPack.MOLTEN -> when (slot) {
                SLOT_TAP -> burstInternal(at, c, p, TouchFx.EMBERS, poke = false, critRoll = false)
                SLOT_DOUBLE -> {
                    spray(at, n(12), KIND_BALL, listOf(Color(0xFFFF8A1A), Color(0xFFFF4A12)), 260f, 520f, 1.2f, 3f, 5f, 1400f, 0.8f, spread = 1.6f)
                    burstInternal(at, c, p, TouchFx.EMBERS, poke = false, critRoll = false)
                }
                else -> {
                    // An eruption: a fountain of embers and lava.
                    spray(at, n(40), KIND_EMBER, EmberColors, 400f, 900f, 1.6f, 1.6f, 3.4f, 500f, 1.1f, spread = 0.9f)
                    spray(at, n(14), KIND_BALL, listOf(Color(0xFFFF8A1A), Color(0xFFFF4A12), Color(0xFFFFD06A)), 400f, 800f, 1.6f, 3f, 6f, 1400f, 0.6f, spread = 1.2f)
                    rings += Ring(at.x, at.y, 110f * d * p, 0.5f, Color(0xFFFF5A1F), 5f * d, 0f)
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, Color(0xFFFF7A1A), 0.3f)
                }
            }
            ClickPack.HOLO_Y2K -> when (slot) {
                SLOT_TAP -> spray(at, n(12), KIND_STAR, rainbow(), 40f, 160f, 1f, 3f, 6f, -20f, 1.2f)
                SLOT_DOUBLE -> burstInternal(at, c, p, TouchFx.CONFETTI, poke = false, critRoll = false)
                else -> {
                    stamps += Stamp(STAMP_BEAM, at.x, at.y, 60f * d * p, c, 0.9f)
                    spray(at, n(30), KIND_STAR, rainbow(), 100f, 420f, 1.3f, 3f, 7f, -20f, 1.1f)
                    rainbow().take(4).forEachIndexed { i, col -> rings += Ring(at.x, at.y, (80f + i * 30f) * d * p, 0.8f, col, 3f * d, -i * 0.06f) }
                }
            }
            ClickPack.CARTOON -> when (slot) {
                SLOT_TAP -> {
                    stamps += Stamp(STAMP_COMIC, at.x, at.y, 24f * d * p, Color(0xFFFFD84F), 0.7f, (random.nextFloat() - 0.5f) * 30f, ComicWords[random.nextInt(ComicWords.size)])
                    spray(at, n(4), KIND_PUFF, listOf(Color.White, Color(0xFFEDEDED)), 60f, 160f, 0.6f, 6f, 10f, 0f, 3f)
                }
                SLOT_DOUBLE -> {
                    stamps += Stamp(STAMP_DIZZY, at.x, at.y, 26f * d, Color(0xFFFFD84F), 1.4f)
                    spray(at, n(5), KIND_PUFF, listOf(Color.White), 60f, 160f, 0.7f, 7f, 11f, 0f, 3f)
                }
                else -> {
                    stamps += Stamp(STAMP_COMIC, at.x, at.y, 46f * d * p, Color(0xFFFF4A3D), 1.1f, (random.nextFloat() - 0.5f) * 16f, "KABOOM!")
                    spray(at, n(14), KIND_PUFF, listOf(Color.White, Color(0xFFDADADA)), 120f, 360f, 0.9f, 8f, 14f, 0f, 2.5f)
                    stamps += Stamp(STAMP_DIZZY, at.x, at.y - 30f * d, 30f * d, Color(0xFFFFD84F), 1.4f)
                }
            }
            ClickPack.MEME -> when (slot) {
                SLOT_TAP -> {
                    stamps += Stamp(STAMP_COMIC, at.x, at.y, 22f * d * p, Color.White, 0.7f, (random.nextFloat() - 0.5f) * 20f, MemeWords[random.nextInt(MemeWords.size)])
                    rings += Ring(at.x, at.y, 30f * d, 0.3f, Color.White, 2f * d, 0f)
                }
                SLOT_DOUBLE -> {
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, Color(0xFF808080), 0.5f)
                    stamps += Stamp(STAMP_COMIC, at.x, at.y, 30f * d, Color(0xFFB0B0B0), 1f, 0f, "bruh.")
                }
                else -> {
                    // Bass boom: rings that shake the screen.
                    stamps += Stamp(STAMP_COMIC, at.x, at.y, 52f * d * p, Color(0xFFFFE066), 1f, (random.nextFloat() - 0.5f) * 10f, "BOOM")
                    repeat(5) { i -> rings += Ring(at.x, at.y, (160f + i * 70f) * d * p, 0.8f, Color.White, (6f - i) * d, -i * 0.05f) }
                    spray(at, n(24), KIND_PIXEL, listOf(Color.White, Color(0xFFFFE066), Color(0xFF7DF9FF)), 200f, 600f, 0.8f, 3f, 5f, 600f, 1.5f)
                }
            }
            ClickPack.JOB_SITE -> when (slot) {
                SLOT_TAP -> {
                    spray(at, n(10), KIND_SPARK, CopperColors, 180f, 420f, 0.5f, 1.4f, 2.4f, 900f, 1.6f, spread = 2.4f)
                    rings += Ring(at.x, at.y, 14f * d, 0.2f, Color(0xFFFFB067), 3f * d, 0f)
                }
                SLOT_DOUBLE -> {
                    stamps += Stamp(STAMP_BREAKER, at.x, at.y, 22f * d, Color(0xFF5CFF8A), 1.2f)
                    spray(at, n(6), KIND_SPARK, CopperColors, 120f, 260f, 0.4f, 1.4f, 2f, 700f, 1.6f)
                }
                else -> {
                    // Arc flash.
                    val a = random.nextFloat() * TAU
                    val r = 60f * d * p
                    bolt(at + Offset(cos(a) * r, sin(a) * r), at - Offset(cos(a) * r, sin(a) * r), Color(0xFF9FE8FF), 2.6f * d, 0.6f, branches = true)
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, Color(0xFFCFF3FF), 0.4f)
                    spray(at, n(34), KIND_SPARK, CopperColors, 240f, 700f, 0.8f, 1.6f, 3f, 900f, 1.3f)
                    stamps += Stamp(STAMP_BREAKER, at.x, at.y - 70f * d, 26f * d, Color(0xFFFF4A3D), 1.4f, text = "TRIP")
                }
            }
            ClickPack.COSMIC -> when (slot) {
                SLOT_TAP -> {
                    stamps += Stamp(STAMP_PORTAL, at.x, at.y, 26f * d * p, c, 0.8f)
                    spray(at, n(6), KIND_STAR, CosmicColors, 30f, 120f, 0.9f, 2.5f, 4f, -10f, 1.2f)
                }
                SLOT_DOUBLE -> {
                    // A comet streaks away from the finger.
                    val a = -PI.toFloat() / 4f - random.nextFloat() * PI.toFloat() / 2f
                    particles += Particle(at.x, at.y, cos(a) * 900f * d, sin(a) * 900f * d, 1.2f, 3f * d, Color(0xFF7DF9FF), KIND_COMET, 0f, 0f, 0f, 0.3f, 0f)
                    spray(at, n(10), KIND_STAR, CosmicColors, 40f, 200f, 1f, 2.5f, 4.5f, 0f, 1.2f)
                }
                else -> {
                    // Supernova.
                    stamps += Stamp(STAMP_FLASH, at.x, at.y, 0f, Color.White, 0.5f)
                    stamps += Stamp(STAMP_PORTAL, at.x, at.y, 60f * d * p, c, 1.4f)
                    spray(at, n(40), KIND_STAR, CosmicColors, 120f, 600f, 1.6f, 3f, 7f, 0f, 1f)
                    repeat(3) { i -> rings += Ring(at.x, at.y, (180f + i * 80f) * d * p, 1f, CosmicColors[i], (5f - i) * d, -i * 0.08f) }
                }
            }
            ClickPack.LUXURY -> when (slot) {
                SLOT_TAP -> {
                    spray(at, n(5), KIND_DIAMOND, listOf(Color.White, Color(0xFFBFEFFF), Color(0xFFF5E6B0)), 140f, 300f, 1f, 4f, 6.5f, 700f, 1.5f, spread = 2.4f, spin = 200f)
                    rings += Ring(at.x, at.y, 28f * d, 0.35f, Color(0xFFF5E6B0), 1.5f * d, 0f)
                }
                SLOT_DOUBLE -> {
                    // Champagne pop: golden bubbles fizz up.
                    spray(at, n(22), KIND_BUBBLE, listOf(Color(0xFFFFE9A8), Color(0xFFF5E6B0)), 120f, 420f, 1.6f, 2f, 5f, -240f, 1.4f, spread = 0.9f)
                    rings += Ring(at.x, at.y, 36f * d, 0.3f, Color(0xFFFFE9A8), 3f * d, 0f)
                }
                else -> {
                    spray(at, n(24), KIND_DIAMOND, listOf(Color.White, Color(0xFFBFEFFF), Color(0xFFFFD6F5), Color(0xFFF5E6B0)), 200f, 560f, 1.6f, 5f, 9f, 900f, 1.1f, spin = 260f)
                    goldRings(at, p)
                }
            }
            ClickPack.PHYSICS -> when (slot) {
                SLOT_TAP -> {
                    repeat(2) { i -> rings += Ring(at.x, at.y, (40f + i * 20f) * d * p, 0.6f, c, (2.4f - i) * d, -i * 0.08f) }
                    spray(at, 2, KIND_BALL, listOf(c, Color(0xFFFF6EC7), Color(0xFFFFD84F)), 200f, 380f, 2f, 4f, 6f, 1400f, 0.2f, spread = 1.4f)
                }
                SLOT_DOUBLE -> spray(at, n(7), KIND_BALL, listOf(c, Color(0xFFFF6EC7), Color(0xFFFFD84F), Color(0xFF7DF9FF)), 300f, 600f, 2.6f, 5f, 8f, 1500f, 0.2f, spread = 1.8f)
                else -> {
                    spray(at, n(16), KIND_BALL, listOf(c, Color(0xFFFF6EC7), Color(0xFFFFD84F), Color(0xFF7DF9FF)), 400f, 900f, 3f, 5f, 10f, 1500f, 0.15f, spread = 2.2f)
                    repeat(4) { i -> rings += Ring(at.x, at.y, (100f + i * 60f) * d * p, 0.9f, c, (5f - i) * d, -i * 0.07f) }
                }
            }
        }
    }

    private fun packTrail(at: Offset, accent: Color) {
        val c = packColor(pack, clock)
        val (kind, colors, gravity) = when (pack) {
            ClickPack.CROWN_RIG -> Triple(KIND_STAR, Gold, -10f)
            ClickPack.NIGHT_BUNNY -> Triple(KIND_HEART, BunnyColors, -30f)
            ClickPack.LIQUID_CHROME -> Triple(KIND_BEAD, listOf(accent), 400f)
            ClickPack.VOLT -> Triple(KIND_SPARK, listOf(Color.White, c), 200f)
            ClickPack.BUBBLEGUM -> Triple(KIND_BUBBLE, GumColors, -60f)
            ClickPack.FROST -> Triple(KIND_SNOW, FrostColors, 40f)
            ClickPack.MOLTEN -> Triple(KIND_EMBER, EmberColors, -120f)
            ClickPack.HOLO_Y2K -> Triple(KIND_STAR, rainbow(), -10f)
            ClickPack.CARTOON -> Triple(KIND_PUFF, listOf(Color.White), 0f)
            ClickPack.MEME -> Triple(KIND_PIXEL, listOf(Color.White, Color(0xFFFFE066)), 100f)
            ClickPack.JOB_SITE -> Triple(KIND_SPARK, CopperColors, 600f)
            ClickPack.COSMIC -> Triple(KIND_STAR, CosmicColors, 0f)
            ClickPack.LUXURY -> Triple(KIND_DIAMOND, listOf(Color.White, Color(0xFFF5E6B0)), 200f)
            ClickPack.PHYSICS -> Triple(KIND_DOT, listOf(c), 0f)
            ClickPack.NONE -> return
        }
        val size = when (kind) {
            KIND_PUFF -> 5f
            KIND_DIAMOND, KIND_HEART -> 3.5f
            else -> 2.2f
        }
        spray(at, 2, kind, colors, 10f, 50f, 0.6f, size * 0.7f, size * 1.2f, gravity, 1.5f, spin = 120f)
    }

    private fun rainbow(): List<Color> = List(6) { hsv((clock * 90f + it * 60f) % 360f, 0.65f, 1f) }

    private fun goldRings(at: Offset, p: Float) {
        repeat(3) { i -> rings += Ring(at.x, at.y, (100f + i * 50f) * density * p, 0.8f, Gold[i], (4f - i) * density, -i * 0.08f) }
    }

    /** Coins fall from the top of the screen. */
    private fun coinRain(count: Int) {
        repeat(count) {
            val x = random.nextFloat() * screen.width
            particles += Particle(
                x, -20f * density - random.nextFloat() * 200f * density, (random.nextFloat() - 0.5f) * 60f * density, (200f + random.nextFloat() * 200f) * density,
                life = 2.2f, size = (5f + random.nextFloat() * 3f) * density, color = Gold[1], kind = KIND_COIN,
                rot = random.nextFloat() * 360f, spin = 700f + random.nextFloat() * 500f, gravity = 900f * density, drag = 0.4f, phase = 0f,
            )
        }
    }

    /** Sprinkles [count] particles of [kind] from [at]. Speeds and sizes are in dp. */
    private fun spray(
        at: Offset, count: Int, kind: Int, colors: List<Color>, speedMin: Float, speedMax: Float, life: Float,
        sizeMin: Float, sizeMax: Float, gravity: Float, drag: Float,
        angle: Float = (-PI / 2).toFloat(), spread: Float = TAU, spin: Float = 0f,
    ) {
        val d = density
        repeat(count) {
            val a = angle + (random.nextFloat() - 0.5f) * spread
            val speed = (speedMin + random.nextFloat() * (speedMax - speedMin)) * d
            particles += Particle(
                at.x, at.y, cos(a) * speed, sin(a) * speed,
                life = life * (0.75f + random.nextFloat() * 0.5f),
                size = (sizeMin + random.nextFloat() * (sizeMax - sizeMin)) * d,
                color = colors[random.nextInt(colors.size)], kind = kind,
                rot = random.nextFloat() * 360f, spin = (random.nextFloat() - 0.5f) * 2f * spin,
                gravity = gravity * d, drag = drag, phase = random.nextFloat() * TAU,
            )
        }
    }

    /** A jagged lightning bolt from [a] to [b], with optional side branches. */
    private fun bolt(a: Offset, b: Offset, color: Color, width: Float, life: Float, branches: Boolean = false) {
        val pts = ArrayList<Offset>()
        pts += a
        pts += b
        var jag = (b - a).getDistance() * 0.22f
        repeat(5) {
            var i = 0
            while (i < pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val mid = (p0 + p1) / 2f
                val dir = p1 - p0
                val len = dir.getDistance().coerceAtLeast(1f)
                val normal = Offset(-dir.y / len, dir.x / len)
                pts.add(i + 1, mid + normal * ((random.nextFloat() - 0.5f) * 2f * jag))
                i += 2
            }
            jag *= 0.55f
        }
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (k in 1 until pts.size) lineTo(pts[k].x, pts[k].y)
        }
        if (branches) {
            repeat(3) {
                val from = pts[random.nextInt(pts.size / 4, pts.size * 3 / 4)]
                val dir = b - a
                val len = dir.getDistance() * (0.15f + random.nextFloat() * 0.2f)
                val turn = (random.nextFloat() - 0.5f) * 1.8f
                val base = kotlin.math.atan2(dir.y, dir.x) + turn
                var cur = from
                path.moveTo(cur.x, cur.y)
                repeat(4) {
                    val ang = base + (random.nextFloat() - 0.5f) * 0.9f
                    cur += Offset(cos(ang), sin(ang)) * (len / 4f)
                    path.lineTo(cur.x, cur.y)
                }
            }
        }
        bolts += Bolt(path, color, width, life)
    }

    private fun crackPath(at: Offset, radius: Float, arms: Int): Path = Path().apply {
        repeat(arms) { i ->
            var p = at
            val a0 = i * TAU / arms + random.nextFloat() * 0.5f
            moveTo(p.x, p.y)
            repeat(4) { s ->
                val a = a0 + (random.nextFloat() - 0.5f) * 0.7f
                p += Offset(cos(a), sin(a)) * (radius / 4f * (0.7f + random.nextFloat() * 0.6f))
                lineTo(p.x, p.y)
                if (s == 1 && random.nextBoolean()) {
                    val side = p + Offset(cos(a + 0.9f), sin(a + 0.9f)) * (radius * 0.25f)
                    lineTo(side.x, side.y)
                    moveTo(p.x, p.y)
                }
            }
        }
    }

    private fun DrawScope.drawStamp(st: Stamp) {
        if (st.age < 0f) return
        val k = (st.age / st.life).coerceIn(0f, 1f)
        val fade = if (k > 0.7f) (1f - k) / 0.3f else 1f
        val at = Offset(st.x, st.y)
        when (st.kind) {
            STAMP_FLASH -> drawRect(st.color, alpha = 0.55f * (1f - k) * (1f - k))
            STAMP_CROWN -> {
                // Drops in from above and bounces once.
                val fall = (k / 0.3f).coerceAtMost(1f)
                val y = st.y - st.size * 1.4f - (1f - easeOutBounce(fall)) * st.size * 4f
                drawCrownAt(Offset(st.x, y), st.size, fade)
            }
            STAMP_COMIC -> {
                val pop = easeOutBack((k * 5f).coerceAtMost(1f))
                val r = st.size * pop
                rotate(st.rot, pivot = at) {
                    val burst = Path().apply {
                        val spikes = 12
                        for (i in 0 until spikes * 2) {
                            val a = i * PI.toFloat() / spikes
                            val rr = if (i % 2 == 0) r * 1.6f else r * 1.05f
                            val pt = at + Offset(cos(a) * rr, sin(a) * rr * 0.8f)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(burst, st.color, alpha = fade)
                    drawPath(burst, Color.Black, alpha = fade, style = Stroke(r * 0.09f, join = StrokeJoin.Round))
                    drawIntoCanvas { canvas ->
                        comicPaint.textSize = r * 0.72f
                        comicPaint.style = android.graphics.Paint.Style.STROKE
                        comicPaint.strokeWidth = r * 0.12f
                        comicPaint.color = android.graphics.Color.argb((255 * fade).toInt(), 0, 0, 0)
                        canvas.nativeCanvas.drawText(st.text, st.x, st.y + r * 0.25f, comicPaint)
                        comicPaint.style = android.graphics.Paint.Style.FILL
                        val fill = if (st.color.red + st.color.green > 1.6f && st.color.blue < 0.6f) Color(0xFFE8202A) else Color.White
                        comicPaint.color = fill.copy(alpha = fade).toArgb()
                        canvas.nativeCanvas.drawText(st.text, st.x, st.y + r * 0.25f, comicPaint)
                    }
                }
            }
            STAMP_PORTAL -> {
                val open = sin(k * PI.toFloat()).coerceAtLeast(0f)
                val r = st.size * open
                drawOval(radialBrush(listOf(Color(0xFF05010F), st.color.copy(alpha = 0.8f), Color.Transparent), center = at, radius = r * 1.3f), topLeft = at - Offset(r * 1.3f, r * 0.9f), size = Size(r * 2.6f, r * 1.8f))
                for (i in 0 until 3) {
                    rotate(st.age * (300f + i * 90f) + i * 120f, pivot = at) {
                        drawArc(
                            if (i == 1) Color(0xFF4DE1FF) else st.color, 0f, 220f, false,
                            topLeft = at - Offset(r * (1f - i * 0.18f), r * (1f - i * 0.18f)),
                            size = Size(r * 2f * (1f - i * 0.18f), r * 2f * (1f - i * 0.18f)),
                            style = Stroke(r * 0.12f, cap = StrokeCap.Round), alpha = 0.9f,
                        )
                    }
                }
            }
            STAMP_GUM -> {
                if (!st.fired) {
                    val grow = (k / 0.72f)
                    val r = st.size * (0.3f + 0.9f * grow) * (1f + 0.05f * sin(st.age * 30f))
                    val c = at + Offset(0f, -r * 0.6f)
                    drawCircle(st.color.copy(alpha = 0.75f), radius = r, center = c)
                    drawCircle(Color.White, radius = r * 0.2f, center = c + Offset(-r * 0.4f, -r * 0.4f), alpha = 0.8f)
                    drawCircle(Color(0xFFFF5FB8), radius = r, center = c, style = Stroke(r * 0.06f))
                }
            }
            STAMP_CRACK -> {
                val path = st.path ?: return
                drawPath(path, Color.Black, alpha = 0.4f * fade, style = Stroke(3.5f * density, join = StrokeJoin.Round))
                drawPath(path, st.color, alpha = 0.9f * fade, style = Stroke(1.4f * density, join = StrokeJoin.Round))
                drawCircle(radialBrush(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent), center = at, radius = st.size * 0.5f), radius = st.size * 0.5f, center = at, alpha = fade)
            }
            STAMP_BEAM -> {
                val wgt = sin(k * PI.toFloat()).coerceAtLeast(0f) * st.size
                val hues = List(7) { hsv((it * 55f + st.age * 200f) % 360f, 0.7f, 1f) }
                drawRect(
                    Brush.horizontalGradient(hues.map { it.copy(alpha = 0.55f) }, startX = st.x - wgt, endX = st.x + wgt),
                    topLeft = Offset(st.x - wgt, 0f), size = Size(wgt * 2f, size.height),
                )
                drawRect(Color.White, topLeft = Offset(st.x - wgt * 0.12f, 0f), size = Size(wgt * 0.24f, size.height), alpha = 0.7f * fade)
            }
            STAMP_BREAKER -> {
                // A little breaker switch that flips on.
                val s = st.size
                val flip = easeOutBack((k / 0.2f).coerceAtMost(1f))
                drawRoundRect(Color(0xFF2B2F36), topLeft = at - Offset(s * 0.6f, s), size = Size(s * 1.2f, s * 2f), cornerRadius = CornerRadius(s * 0.15f), alpha = fade)
                drawRoundRect(Color(0xFF9AA3AE), topLeft = at - Offset(s * 0.6f, s), size = Size(s * 1.2f, s * 2f), cornerRadius = CornerRadius(s * 0.15f), alpha = fade, style = Stroke(s * 0.08f))
                val handleY = st.y + s * 0.4f - flip * s * 0.8f
                drawRoundRect(Color(0xFFDDE2E9), topLeft = Offset(st.x - s * 0.28f, handleY - s * 0.3f), size = Size(s * 0.56f, s * 0.6f), cornerRadius = CornerRadius(s * 0.1f), alpha = fade)
                drawCircle(st.color, radius = s * 0.16f, center = Offset(st.x, st.y + s * 0.75f), alpha = fade * flip)
                drawCircle(st.color, radius = s * 0.5f, center = Offset(st.x, st.y + s * 0.75f), alpha = 0.25f * fade * flip)
                drawIntoCanvas { canvas ->
                    textPaint.textSize = s * 0.55f
                    textPaint.color = st.color.copy(alpha = fade).toArgb()
                    textPaint.clearShadowLayer()
                    canvas.nativeCanvas.drawText(st.text.ifEmpty { "ON" }, st.x, st.y - s * 1.2f, textPaint)
                }
            }
            STAMP_EDGE -> {
                val pulses = st.size
                val wave = sin(k * pulses * PI.toFloat()).coerceAtLeast(0f)
                val e = 40f * density
                val c = st.color.copy(alpha = 0.7f * wave)
                drawRect(Brush.verticalGradient(listOf(c, Color.Transparent), endY = e * 2f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, c), startY = size.height - e * 2f))
                drawRect(Brush.horizontalGradient(listOf(c, Color.Transparent), endX = e))
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, c), startX = size.width - e))
            }
            STAMP_BANNER -> {
                val slide = easeOutBack((st.age / 0.35f).coerceAtMost(1f))
                val a = if (k > 0.8f) (1f - k) / 0.2f else 1f
                textPaint.textSize = st.size
                textPaint.clearShadowLayer()
                val tw = textPaint.measureText(st.text)
                val bw = tw + 36f * density
                val bh = st.size * 2.4f
                val y = st.y - (1f - slide) * 60f * density
                drawRoundRect(Color(0xCC0B0C10), topLeft = Offset(st.x - bw / 2f, y - bh / 2f), size = Size(bw, bh), cornerRadius = CornerRadius(bh / 2f), alpha = a)
                drawRoundRect(st.color, topLeft = Offset(st.x - bw / 2f, y - bh / 2f), size = Size(bw, bh), cornerRadius = CornerRadius(bh / 2f), alpha = a * 0.9f, style = Stroke(1.5f * density))
                drawIntoCanvas { canvas ->
                    textPaint.color = Color.White.copy(alpha = a).toArgb()
                    canvas.nativeCanvas.drawText(st.text, st.x, y + st.size * 0.36f, textPaint)
                }
            }
            STAMP_FIREWORK -> if (!st.fired) {
                // The rocket climbing.
                val q = (k / 0.3f).coerceIn(0f, 1f)
                val y = size.height - (size.height - st.y) * easeOutCubic(q)
                drawCircle(st.color, radius = 3f * density, center = Offset(st.x, y))
                drawLine(Brush.verticalGradient(listOf(st.color, Color.Transparent), startY = y, endY = y + 50f * density), Offset(st.x, y), Offset(st.x, y + 50f * density), strokeWidth = 2f * density)
            }
            STAMP_CURTAIN -> {
                val open = easeInOutCubic(k)
                val half = size.width / 2f * (1f - open)
                val chrome = listOf(Color(0xFF3A4048), Color(0xFFE8ECF2), Color(0xFF8A929C), Color(0xFFF6F8FB), Color(0xFF4A5059))
                drawRect(Brush.horizontalGradient(chrome, startX = -half * 0.2f, endX = half, tileMode = TileMode.Mirror), topLeft = Offset.Zero, size = Size(half, size.height))
                drawRect(Brush.horizontalGradient(chrome.reversed(), startX = size.width - half, endX = size.width + half * 0.2f, tileMode = TileMode.Mirror), topLeft = Offset(size.width - half, 0f), size = Size(half, size.height))
                drawRect(st.color, topLeft = Offset(half - 2f * density, 0f), size = Size(2f * density, size.height), alpha = 1f - open)
                drawRect(st.color, topLeft = Offset(size.width - half, 0f), size = Size(2f * density, size.height), alpha = 1f - open)
            }
            STAMP_TOMB -> {
                val rise = easeOutBack((st.age / 0.6f).coerceAtMost(1f))
                val s = st.size
                val base = Offset(st.x, st.y + (1f - rise) * s * 2f)
                rotate(sin(st.age * 2f) * 3f, pivot = base) {
                    val stone = Path().apply {
                        moveTo(base.x - s * 0.7f, base.y)
                        lineTo(base.x - s * 0.7f, base.y - s * 1.1f)
                        arcTo(androidx.compose.ui.geometry.Rect(base.x - s * 0.7f, base.y - s * 1.8f, base.x + s * 0.7f, base.y - s * 0.4f), 180f, 180f, false)
                        lineTo(base.x + s * 0.7f, base.y)
                        close()
                    }
                    drawPath(stone, Brush.verticalGradient(listOf(Color(0xFFC7CDD4), Color(0xFF6B737D)), startY = base.y - s * 1.8f, endY = base.y), alpha = fade)
                    drawPath(stone, Color(0xFF2B2F36), alpha = fade, style = Stroke(2f * density))
                    drawIntoCanvas { canvas ->
                        textPaint.clearShadowLayer()
                        textPaint.textSize = s * 0.42f
                        textPaint.color = Color(0xFF2B2F36).copy(alpha = fade).toArgb()
                        canvas.nativeCanvas.drawText("RIP", base.x, base.y - s * 0.95f, textPaint)
                        textPaint.textSize = s * 0.22f
                        canvas.nativeCanvas.drawText(st.text.take(12), base.x, base.y - s * 0.5f, textPaint)
                    }
                    drawOval(Color(0xFF3E7A3A), topLeft = Offset(base.x - s, base.y - s * 0.12f), size = Size(s * 2f, s * 0.24f), alpha = fade)
                }
            }
            STAMP_PLANE -> {
                val x = -40f * density + (size.width + 80f * density) * k
                val y = st.y + sin(k * 6f) * 16f * density - k * 40f * density
                val s = st.size
                drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.6f)), startX = x - size.width * 0.5f, endX = x), Offset(x - size.width * 0.5f, y + s * 0.3f), Offset(x - s, y + s * 0.3f), strokeWidth = 2f * density)
                val plane = Path().apply {
                    moveTo(x + s, y)
                    lineTo(x - s, y - s * 0.55f)
                    lineTo(x - s * 0.45f, y + s * 0.05f)
                    lineTo(x - s * 0.7f, y + s * 0.65f)
                    close()
                }
                drawPath(plane, Color.White)
                drawPath(plane, st.color, style = Stroke(1.4f * density, join = StrokeJoin.Round))
            }
            STAMP_MOON -> {
                val a = if (k < 0.15f) k / 0.15f else fade
                val r = st.size
                drawCircle(radialBrush(listOf(st.color.copy(alpha = 0.35f), Color.Transparent), center = at, radius = r * 2.4f), radius = r * 2.4f, center = at, alpha = a)
                val moon = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(at, r))
                }
                val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at + Offset(r * 0.45f, -r * 0.25f), r * 0.9f)) }
                val crescent = Path().apply { op(moon, bite, androidx.compose.ui.graphics.PathOperation.Difference) }
                drawPath(crescent, st.color, alpha = a)
                repeat(3) { i ->
                    val q = ((st.age * 0.5f + i / 3f) % 1f)
                    drawIntoCanvas { canvas ->
                        textPaint.clearShadowLayer()
                        textPaint.textSize = (10f + q * 8f) * density
                        textPaint.color = Color.White.copy(alpha = a * sin(q * PI.toFloat())).toArgb()
                        canvas.nativeCanvas.drawText("z", at.x - r * 1.2f - q * 20f * density, at.y - q * 40f * density, textPaint)
                    }
                }
            }
            STAMP_DIZZY -> {
                for (i in 0 until 4) {
                    val a = st.age * 6f + i * TAU / 4f
                    val pos = at + Offset(cos(a) * st.size, sin(a) * st.size * 0.35f)
                    drawPath(starPath(pos, st.size * 0.28f), st.color, alpha = fade)
                }
            }
            STAMP_SPELL -> drawSpellStamp(st, k, fade)
            STAMP_LOCK -> drawLockStamp(st, k, fade)
            STAMP_AXES -> drawAxesStamp(st, k, fade)
            STAMP_TWINKLE -> {
                val pop = easeOutBack((k * 4f).coerceAtMost(1f))
                val r = st.size * pop * (1f - k * 0.3f)
                drawCircle(radialBrush(listOf(st.color.copy(alpha = 0.5f * fade), Color.Transparent), center = at, radius = r * 2.4f), radius = r * 2.4f, center = at)
                rotate(st.age * 90f, pivot = at) {
                    drawPath(twinklePath(at, r * 1.7f, 0.1f, scratch), Color.White, alpha = fade)
                }
                rotate(45f + st.age * 90f, pivot = at) {
                    drawPath(twinklePath(at, r * 0.9f, 0.12f, scratch), Color(0xFF9AE6FF), alpha = fade * 0.85f)
                }
                drawPath(twinklePath(at, r * 0.7f, 0.22f, scratch), st.color, alpha = fade)
            }
            STAMP_SLASH -> rotate(st.rot, pivot = at) {
                drawClaw(at, st.size * 1.6f, (k / 0.18f).coerceAtMost(1f), st.color, fade, density)
            }
            STAMP_BOING -> {
                val spring = exp(-k * 5f) * sin(k * 32f)
                val grow = 0.6f + 0.6f * easeOutCubic(k)
                val rx = st.size * (1f + 0.4f * spring) * grow
                val ry = st.size * (1f - 0.4f * spring) * grow
                drawOval(Color.Black, topLeft = at - Offset(rx, ry), size = Size(rx * 2f, ry * 2f), alpha = fade, style = Stroke(6f * density))
                drawOval(st.color, topLeft = at - Offset(rx, ry), size = Size(rx * 2f, ry * 2f), alpha = fade, style = Stroke(3.5f * density))
                drawIntoCanvas { canvas ->
                    val ts = st.size * 0.62f * easeOutBack((k * 5f).coerceAtMost(1f))
                    val ty = at.y - ry - 8f * density
                    comicPaint.textSize = ts
                    comicPaint.style = android.graphics.Paint.Style.STROKE
                    comicPaint.strokeWidth = ts * 0.18f
                    comicPaint.color = android.graphics.Color.argb((255 * fade).toInt(), 0, 0, 0)
                    canvas.nativeCanvas.drawText(st.text, at.x, ty, comicPaint)
                    comicPaint.style = android.graphics.Paint.Style.FILL
                    comicPaint.color = st.color.copy(alpha = fade).toArgb()
                    canvas.nativeCanvas.drawText(st.text, at.x, ty, comicPaint)
                }
            }
            STAMP_SPLAT -> {
                val grow = easeOutBack((k * 9f).coerceAtMost(1f))
                val seed = st.rot.toInt()
                drawPath(splatShape(at, st.size * grow, seed), st.color, alpha = fade * 0.92f)
                drawDrips(at, st.size, seed, st.size * 2.6f * easeOutCubic((k * 1.6f).coerceAtMost(1f)), st.color, fade * 0.92f)
                drawCircle(Color.White, radius = st.size * 0.18f, center = at - Offset(st.size * 0.3f, st.size * 0.3f), alpha = 0.4f * fade)
            }
            STAMP_HEART -> {
                val pop = easeOutBack((k * 3f).coerceAtMost(1f))
                val r = st.size * (0.5f + pop * 0.6f + k * 0.7f)
                drawPath(heartShape(at, r), st.color, alpha = fade * 0.28f)
                drawPath(heartShape(at, r), st.color, alpha = fade, style = Stroke(2.5f * density))
                drawPath(heartShape(at, r * 1.35f), Color.White, alpha = fade * 0.5f, style = Stroke(1f * density))
            }
            else -> drawSeasonStamp(st, k, fade)
        }
    }

    /** The seasonal stamps: a pumpkin, color powder, a kiss, a present, a rangoli, a dreidel, a drum and firecrackers. */
    private fun DrawScope.drawSeasonStamp(st: Stamp, k: Float, fade: Float) {
        val at = Offset(st.x, st.y)
        val d = density
        when (st.kind) {
            STAMP_PUMPKIN -> {
                // Pops up out of the ground with a wobble, candle flickering inside.
                val pop = easeOutBack((k * 4f).coerceAtMost(1f))
                val wobble = exp(-k * 6f) * sin(k * 30f) * 12f
                val light = (0.65f + 0.35f * sin(st.age * 23f) * sin(st.age * 7f)).coerceIn(0.2f, 1f)
                rotate(wobble, pivot = at + Offset(0f, st.size)) {
                    scale(pop, pop, pivot = at + Offset(0f, st.size)) { pumpkin(at, st.size, light, fade, st.rot.toInt()) }
                }
            }
            STAMP_POWDER -> {
                val grow = easeOutCubic((k * 2.2f).coerceAtMost(1f))
                val seed = st.rot.toInt()
                for (j in 0 until 6) {
                    val a = j * TAU / 6f + seed * 0.37f
                    val c = HoliColors[(seed + j).mod(HoliColors.size)]
                    val o = Offset(cos(a), sin(a) * 0.8f) * st.size * 0.7f * grow
                    glow(at + o + Offset(0f, -k * 14f * d), st.size * (0.5f + 0.9f * grow), c, 0.55f * fade)
                }
                glow(at, st.size * 0.6f * (1f - k), Color.White, 0.5f * fade)
            }
            STAMP_KISS -> rotate(st.rot, pivot = at) {
                // Pressed onto the glass: big and soft first, then a crisp print that fades.
                val press = (k / 0.14f).coerceAtMost(1f)
                val r = st.size * (1.7f - 0.7f * easeOutCubic(press))
                if (press < 1f) glow(at, r * 1.6f, st.color, 0.35f * (1f - press))
                kiss(at, r, st.color, fade * (0.3f + 0.7f * press))
                if (k > 0.14f && k < 0.5f) {
                    val q = (k - 0.14f) / 0.36f
                    drawIntoCanvas { canvas ->
                        textPaint.textSize = 13f * d
                        textPaint.color = Color.White.copy(alpha = (1f - q) * fade).toArgb()
                        canvas.nativeCanvas.drawText("mwah", at.x + st.size * 1.6f, at.y - st.size - q * 18f * d, textPaint)
                    }
                }
            }
            STAMP_GIFT -> {
                val drop = (k / 0.3f).coerceAtMost(1f)
                val y = st.y - (1f - easeOutBounce(drop)) * st.size * 4f
                val open = if (k < 0.42f) 0f else easeOutBack(((k - 0.42f) / 0.2f).coerceAtMost(1f))
                // A wiggle of anticipation right before it opens.
                val wiggle = if (k in 0.3f..0.42f) sin(st.age * 60f) * 6f else 0f
                rotate(wiggle, pivot = Offset(st.x, y + st.size)) {
                    gift(Offset(st.x, y), st.size, open, st.color, Color(0xFFFFD36B), fade)
                }
                if (open > 0f) glow(Offset(st.x, y - st.size), st.size * 2.5f * open, Color(0xFFFFE08A), 0.45f * fade * (1f - k))
            }
            STAMP_RANGOLI -> {
                val open = easeOutBack((k * 2.6f).coerceAtMost(1f))
                val cols = listOf(Color(0xFFFF3D7F), Color(0xFFFFB020), Color(0xFF7A3BFF), Color(0xFF16C5B0), Color(0xFFFFE08A))
                rangoli(at, st.size, st.rot + st.age * 50f, open, cols, fade)
                glow(at, st.size * 1.4f * open, Color(0xFFFFB020), 0.25f * fade)
            }
            STAMP_DREIDEL -> {
                // Spins fast, slows, wobbles and falls on a letter.
                val slow = 1f - (1f - k).let { it * it * it }
                val spin = st.rot + slow * 46f
                val settle = ((k - 0.72f) / 0.18f).coerceIn(0f, 1f)
                val tilt = sin(st.age * 16f) * 14f * k * (1f - settle) + settle * (if (st.rot.toInt() % 2 == 0) 62f else -62f)
                val letter = (spin / PI.toFloat()).toInt()
                drawOval(Color.Black, topLeft = Offset(at.x - st.size, at.y + st.size * 1.05f), size = Size(st.size * 2f, st.size * 0.35f), alpha = 0.25f * fade)
                dreidel(at, st.size, spin, tilt, letter, fade, st.color)
            }
            STAMP_DRUM -> {
                // A djembe from the front, its skin thumping.
                val thump = exp(-k * 7f) * sin(k * 38f)
                val r = st.size
                val top = Offset(at.x, at.y - r * 0.9f)
                val body = Path().apply {
                    moveTo(top.x - r, top.y)
                    cubicTo(top.x - r, top.y + r * 0.9f, top.x - r * 0.35f, top.y + r * 1.1f, top.x - r * 0.32f, top.y + r * 1.5f)
                    lineTo(top.x - r * 0.6f, top.y + r * 2.4f)
                    lineTo(top.x + r * 0.6f, top.y + r * 2.4f)
                    lineTo(top.x + r * 0.32f, top.y + r * 1.5f)
                    cubicTo(top.x + r * 0.35f, top.y + r * 1.1f, top.x + r, top.y + r * 0.9f, top.x + r, top.y)
                    close()
                }
                scale(1f + 0.06f * thump, 1f - 0.06f * thump, pivot = Offset(at.x, top.y + r * 2.4f)) {
                    drawPath(body, Brush.horizontalGradient(listOf(Color(0xFF4A2810), Color(0xFFA86A34), Color(0xFF4A2810)), startX = top.x - r, endX = top.x + r), alpha = fade)
                    kenteBand(Offset(top.x - r * 0.9f, top.y + r * 0.42f), Offset(top.x + r * 0.9f, top.y + r * 0.42f), r * 0.28f, 0f, fade)
                    for (i in -3..3) drawLine(Color(0xFFE8D2A0), Offset(top.x + i * r * 0.26f, top.y + r * 0.1f), Offset(top.x + i * r * 0.1f, top.y + r * 1.3f), strokeWidth = r * 0.04f, alpha = fade * 0.7f)
                    drawOval(Color(0xFFF2DDB0), topLeft = Offset(top.x - r, top.y - r * 0.22f * (1f - 0.5f * thump)), size = Size(r * 2f, r * 0.44f * (1f - 0.5f * thump)), alpha = fade)
                }
                // Beat lines.
                val beat = (1f - k * 3f).coerceIn(0f, 1f)
                for (s in listOf(-1f, 1f)) for (j in 0..2) {
                    val a = (-PI / 2).toFloat() + s * (0.5f + j * 0.35f)
                    val from = top + Offset(cos(a), sin(a)) * r * (1.25f + k)
                    drawLine(Color(0xFFFFB830), from, from + Offset(cos(a), sin(a)) * r * 0.5f, strokeWidth = 2.5f * d, cap = StrokeCap.Round, alpha = beat)
                }
            }
            STAMP_CRACKERS -> {
                val popped = crackersPopped(k)
                val first = crackerAt(st, 0)
                val last = crackerAt(st, CRACKERS - 1)
                drawLine(Color(0xFFFFC23D), Offset(first.x, first.y - st.size * 2f), last, strokeWidth = 1.2f * d, alpha = fade)
                for (i in 0 until CRACKERS) {
                    val c = crackerAt(st, i)
                    if (i < popped) {
                        val since = k - crackerTime(i)
                        if (since < 0.12f) {
                            val q = since / 0.12f
                            glow(c, st.size * 4f * (0.5f + q), Color(0xFFFFE08A), 0.9f * (1f - q))
                            drawCircle(Color.White, radius = st.size * 1.2f * (1f - q), center = c, alpha = 1f - q)
                        }
                    } else {
                        rotate(if (i % 2 == 0) 50f else -50f, pivot = c) { firecracker(c, st.size, st.age + i, fade) }
                    }
                }
            }
            else -> drawTourStamp(st, k, fade)
        }
    }

    // ---- The world tour ----

    /** The world tour's particles: treats, sprinkles, paper planes, paws, planets, bits, leaves, fish and pebbles. */
    private fun DrawScope.drawTourParticle(p: Particle, at: Offset, alpha: Float) {
        when (p.kind) {
            KIND_TREAT -> rotate(p.rot * 0.3f, pivot = at) { treat((p.phase * 10f).toInt(), at, p.size, p.color, alpha) }
            KIND_SPRINKLE -> {
                val ang = p.rot * (PI.toFloat() / 180f)
                val dir = Offset(cos(ang), sin(ang)) * p.size
                drawLine(p.color, at - dir, at + dir, strokeWidth = p.size * 0.7f, cap = StrokeCap.Round, alpha = alpha)
            }
            KIND_PLANE -> paperPlane(at, p.size, atan2(p.vy, p.vx), p.color, alpha)
            KIND_PAW -> rotate(p.rot * 0.2f, pivot = at) { pawPrint(at, p.size, p.color, alpha * 0.9f) }
            KIND_PLANET -> planet(at, p.size, p.color, lerpC(p.color, Color.Black, 0.55f), alpha, ring = p.phase > PI.toFloat(), tilt = -18f + p.rot * 0.05f)
            KIND_BIT -> artText(if (p.phase > PI.toFloat()) "1" else "0", at, p.size * 1.4f, p.color, alpha)
            KIND_LEAF -> rotate(p.rot, pivot = at) { leaf(at, p.size, p.color, alpha) }
            KIND_FISH -> {
                // Turned to swim the way it's going, never upside down.
                val right = p.vx >= 0f
                val deg = atan2(p.vy, p.vx) * (180f / PI.toFloat()) - (if (right) 0f else 180f)
                rotate(deg, pivot = at) { fish(at, p.size, if (right) 1f else -1f, p.age * 3f + p.phase, p.color, alpha) }
            }
            KIND_PEBBLE -> {
                drawCircle(p.color, radius = p.size, center = at, alpha = alpha)
                drawCircle(Color.White, radius = p.size * 0.3f, center = at - Offset(p.size * 0.3f, p.size * 0.3f), alpha = alpha * 0.3f)
            }
        }
    }

    /** One segment of a world-tour ribbon trail, from [p0] (point [a]) to [p1] (point [b]); [k] fades it. */
    private fun DrawScope.tourRibbon(i: Int, a: RibbonPt, b: RibbonPt, p0: Offset, p1: Offset, k: Float) {
        val d = density
        val dir = (p1 - p0).let { v -> val l = v.getDistance(); if (l < 0.01f) Offset(1f, 0f) else v / l }
        val nrm = Offset(-dir.y, dir.x)
        val deg = atan2(dir.y, dir.x) * (180f / PI.toFloat())
        fun seg(c: Color, width: Float, alpha: Float, off: Offset = Offset.Zero) =
            drawLine(c, p0 + off, p1 + off, strokeWidth = width.coerceAtLeast(0.5f), cap = StrokeCap.Round, alpha = alpha.coerceIn(0f, 1f))
        when (trailFx) {
            TrailFx.SPRINKLE -> {
                seg(Color(0xFFFF9EC8), 8f * d * k, 0.25f * k)
                seg(Color.White, 2.5f * d, 0.9f * k)
                if (b.n % 4 == 0) {
                    val c = TreatColors[(b.n / 4).mod(TreatColors.size)]
                    val tilt = Offset(cos(b.n * 1.3f), sin(b.n * 1.3f)) * (3.5f * d)
                    drawLine(c, p1 - tilt + nrm * (6f * d), p1 + tilt + nrm * (6f * d), strokeWidth = 2.4f * d, cap = StrokeCap.Round, alpha = k)
                }
            }
            TrailFx.CONTRAIL -> {
                // Two white lines that spread and soften as they age.
                val spread = (3f + (1f - k) * 6f) * d
                for (s in listOf(-1f, 1f)) seg(Color.White, (2f + (1f - k) * 7f) * d, 0.55f * k, nrm * (s * spread))
            }
            TrailFx.SKID -> {
                for (s in listOf(-1f, 1f)) seg(Color(0xFF15161B), 4f * d, 0.75f * k, nrm * (s * 5f * d))
                if (b.n % 3 == 0) for (s in listOf(-1f, 1f)) {
                    val c = p1 + nrm * (s * 5f * d)
                    drawLine(Color(0xFF3A3F4A), c - nrm * (2f * d), c + nrm * (2f * d), strokeWidth = 1.2f * d, alpha = k)
                }
            }
            TrailFx.PAWS -> if (b.n % 10 == 0) {
                val side = if ((b.n / 10) % 2 == 0) -1f else 1f
                val c = p1 + nrm * (side * 7f * d)
                rotate(deg + 90f, pivot = c) { pawPrint(c, 6f * d, Color(0xFF8A5A2A), 0.85f * k) }
            }
            TrailFx.MOONS -> {
                seg(Color(0xFF6F8CFF), 10f * d * k, 0.15f * k)
                seg(Color.White, 1.5f * d, 0.7f * k)
                if (b.n % 12 == 0) {
                    drawCircle(Color(0xFFE8E8F2), radius = 4.5f * d, center = p1 + nrm * (8f * d), alpha = k)
                    drawCircle(Color(0xFF6F8CFF), radius = 3.6f * d, center = p1 + nrm * (8f * d) + Offset(1.8f * d, -1.2f * d), alpha = 0.6f * k)
                }
            }
            TrailFx.STAR_LINE -> {
                seg(Color(0xFFB0C8FF), 1.4f * d, 0.7f * k)
                if (b.n % 12 == 0) {
                    glow(p1, 10f * d, Color(0xFFCFE0FF), 0.6f * k)
                    drawPath(star5(p1, 4.5f * d, into = scratch), Color.White, alpha = k)
                }
            }
            TrailFx.SAND -> {
                seg(Color(0xFFE8A85A), 10f * d * k, 0.3f * k)
                for (j in 0 until 3) {
                    val o = Offset((hash(b.t, j) - 0.5f) * 12f * d, (hash(b.t, j + 4) - 0.5f) * 12f * d)
                    drawCircle(SandColors[j.mod(SandColors.size)], radius = 1.1f * d, center = p1 + o, alpha = 0.8f * k)
                }
            }
            TrailFx.ROUTE -> {
                if ((b.n / 3) % 2 == 0) seg(Color(0xFFFF7A5A), 3f * d, 0.9f * k)
                if (i == ribbon.size - 1) mapPin(p1, 6f * d, Color(0xFFFF5A4E), 1f)
            }
            TrailFx.TRACE -> {
                // Board traces only run straight and at right angles.
                val corner = Offset(p1.x, p0.y)
                for ((s0, s1) in listOf(p0 to corner, corner to p1)) {
                    drawLine(Color(0xFF2EFFB0), s0, s1, strokeWidth = 9f * d * k, cap = StrokeCap.Square, alpha = 0.26f * k)
                    drawLine(Color(0xFF2EFFB0), s0, s1, strokeWidth = 2.6f * d, cap = StrokeCap.Square, alpha = 0.95f * k)
                    drawLine(Color.White, s0, s1, strokeWidth = 0.9f * d, cap = StrokeCap.Square, alpha = 0.8f * k)
                }
                if (b.n % 15 == 0) drawCircle(Color(0xFF2EFFB0), radius = 4f * d, center = p1, alpha = k, style = Stroke(1.8f * d))
            }
            TrailFx.VINE -> {
                val wob = nrm * (sin(b.n * 0.35f) * 4f * d)
                drawLine(Color(0xFF3F8A3A), p0 + wob, p1 + nrm * (sin((b.n + 1) * 0.35f) * 4f * d), strokeWidth = 3f * d * (0.5f + 0.5f * k), cap = StrokeCap.Round, alpha = k)
                if (b.n % 6 == 0) {
                    val side = if ((b.n / 6) % 2 == 0) 1f else -1f
                    val c = p1 + wob + nrm * (side * 6f * d)
                    rotate(deg + side * 50f, pivot = c) { leaf(c, 5f * d * (0.6f + 0.4f * k), Color(0xFF6FCF4A), k) }
                }
            }
            TrailFx.BUBBLE_STREAM -> if (b.n % 2 == 0) {
                val r = (2f + hash(b.t, 3) * 3f) * d * (0.6f + 0.4f * k)
                val c = p1 + Offset(0f, -(1f - k) * 14f * d)
                drawCircle(Color.White, radius = r, center = c, alpha = 0.7f * k, style = Stroke(1.2f * d))
                drawCircle(Color.White, radius = r * 0.3f, center = c - Offset(r * 0.35f, r * 0.35f), alpha = 0.6f * k)
            }
            TrailFx.TRACKS -> if (b.n % 14 == 0) {
                val side = if ((b.n / 14) % 2 == 0) -1f else 1f
                val c = p1 + nrm * (side * 9f * d)
                rotate(deg + 90f, pivot = c) { dinoPrint(c, 8f * d, Color(0xFF5A3A1A), 0.85f * k) }
            }
            else -> Unit
        }
    }

    /** The world tour's stamps: nitro, paw steps, an orbit, a constellation, a pyramid, a pin, traces, a sprout and a stomp. */
    private fun DrawScope.drawTourStamp(st: Stamp, k: Float, fade: Float) {
        val at = Offset(st.x, st.y)
        val d = density
        when (st.kind) {
            STAMP_NITRO -> {
                val q = 1f - (1f - k) * (1f - k)
                glow(at, st.size * (0.6f + q), st.color, 0.6f * (1f - k))
                for (i in 0 until 14) {
                    val ang = st.rot * (PI.toFloat() / 180f) + i * TAU / 14f
                    val dir = Offset(cos(ang), sin(ang))
                    val r0 = st.size * (0.3f + q * 0.9f)
                    val r1 = r0 + st.size * (0.25f + 0.35f * hash(st.rot, i))
                    drawLine(if (i % 2 == 0) Color.White else Color(0xFFFFB020), at + dir * r0, at + dir * r1, strokeWidth = 2.5f * d, cap = StrokeCap.Round, alpha = fade * (1f - k))
                }
                drawCircle(Color.White, radius = st.size * 0.25f * (1f - k), center = at, alpha = fade)
            }
            STAMP_PAWS -> {
                // Prints walk away from the tap, one after another.
                val ang = st.rot * (PI.toFloat() / 180f)
                val dir = Offset(cos(ang), sin(ang))
                val nrm = Offset(-dir.y, dir.x)
                for (i in 0 until 5) {
                    val appear = i * 0.12f
                    if (k < appear) continue
                    val local = ((k - appear) / 0.12f).coerceAtMost(1f)
                    val c = at + dir * (i * st.size * 2.6f) + nrm * ((if (i % 2 == 0) -1f else 1f) * st.size * 0.9f)
                    rotate(st.rot + 90f, pivot = c) { pawPrint(c, st.size * (0.6f + 0.4f * local), st.color, fade * local) }
                }
            }
            STAMP_ORBIT -> {
                val open = easeOutBack((k * 3f).coerceAtMost(1f))
                val rx = st.size * open
                rotate(st.rot, pivot = at) {
                    drawOval(st.color, topLeft = Offset(at.x - rx, at.y - rx * 0.4f), size = Size((rx * 2f).coerceAtLeast(0f), (rx * 0.8f).coerceAtLeast(0f)), alpha = 0.7f * fade, style = Stroke(1.5f * d))
                    val ma = st.age * 5f
                    drawCircle(Color.White, radius = 3.5f * d, center = at + Offset(cos(ma) * rx, sin(ma) * rx * 0.4f), alpha = fade)
                }
                planet(at, (st.size * 0.3f * open).coerceAtLeast(0.5f), Color(0xFFFFD8A0), Color(0xFFB0602A), fade, bands = true)
            }
            STAMP_CONSTELLATION -> {
                // Stars appear around the tap and join up, dot to dot.
                val n = 6
                val pts = List(n) { i ->
                    val ang = (i + hash(st.rot, i) * 0.8f) / n * TAU
                    at + Offset(cos(ang), sin(ang)) * (st.size * (0.4f + 0.6f * hash(st.rot, i + 9)))
                }
                val draw = (k / 0.5f).coerceAtMost(1f) * (n - 1)
                for (i in 0 until n - 1) {
                    val local = (draw - i).coerceIn(0f, 1f)
                    if (local <= 0f) continue
                    drawLine(st.color, pts[i], pts[i] + (pts[i + 1] - pts[i]) * local, strokeWidth = 1.4f * d, cap = StrokeCap.Round, alpha = 0.8f * fade)
                }
                for ((i, c) in pts.withIndex()) {
                    if (draw < i - 0.99f) continue
                    val tw = 0.7f + 0.3f * sin(st.age * 9f + i)
                    glow(c, 12f * d, st.color, 0.6f * fade * tw)
                    drawPath(star5(c, 5f * d * tw, into = scratch), Color.White, alpha = fade)
                }
            }
            STAMP_PYRAMID -> {
                val rise = easeOutBack((k * 3f).coerceAtMost(1f)).coerceAtLeast(0f)
                val base = Offset(at.x, at.y + st.size * 0.5f)
                pyramid(base, st.size * 2.2f * rise, st.size * 1.5f * rise, Color(0xFFF7CF7A), Color(0xFFC08A3E), fade)
                val tip = Offset(base.x + st.size * 2.2f * rise * 0.08f, base.y - st.size * 1.5f * rise)
                val gl = (1f - abs(k - 0.35f) / 0.2f).coerceIn(0f, 1f)
                if (gl > 0f) {
                    glow(tip, st.size * 1.2f, Color.White, 0.8f * gl)
                    drawLine(Color.White, tip - Offset(st.size * 0.6f * gl, 0f), tip + Offset(st.size * 0.6f * gl, 0f), strokeWidth = 1.5f * d, cap = StrokeCap.Round, alpha = gl)
                    drawLine(Color.White, tip - Offset(0f, st.size * 0.6f * gl), tip + Offset(0f, st.size * 0.6f * gl), strokeWidth = 1.5f * d, cap = StrokeCap.Round, alpha = gl)
                }
            }
            STAMP_PIN -> {
                // Drops in from above, bounces, and stands.
                val fall = (k / 0.2f).coerceAtMost(1f)
                val y = st.y - (1f - easeOutBounce(fall)) * st.size * 10f
                drawOval(Color.Black, topLeft = Offset(st.x - st.size * 0.8f, st.y - st.size * 0.25f), size = Size(st.size * 1.6f, st.size * 0.5f), alpha = 0.3f * fade * fall)
                mapPin(Offset(st.x, y), st.size, st.color, fade)
            }
            STAMP_CIRCUIT -> {
                // Traces race out from the tap at right angles, each ending in a glowing via.
                val grow = (k / 0.45f).coerceAtMost(1f)
                for (i in 0 until 6) {
                    var dir = i % 4
                    var p = at
                    var left = st.size * grow * (0.6f + 0.4f * hash(st.rot, i + 20))
                    var seg = 0
                    while (left > 0.5f && seg < 3) {
                        val len = minOf(left, st.size * (0.25f + 0.25f * hash(st.rot, i * 5 + seg)))
                        val v = when (dir) {
                            0 -> Offset(len, 0f)
                            1 -> Offset(0f, len)
                            2 -> Offset(-len, 0f)
                            else -> Offset(0f, -len)
                        }
                        drawLine(st.color, p, p + v, strokeWidth = 5f * d, cap = StrokeCap.Square, alpha = 0.22f * fade)
                        drawLine(st.color, p, p + v, strokeWidth = 1.6f * d, cap = StrokeCap.Square, alpha = fade)
                        p += v
                        left -= len
                        seg++
                        dir = (dir + if (hash(st.rot, i * 7 + seg) > 0.5f) 1 else 3) % 4
                    }
                    glow(p, 9f * d, st.color, 0.8f * fade)
                    drawCircle(Color.White, radius = 2f * d, center = p, alpha = fade)
                    if (grow >= 1f) drawCircle(st.color, radius = 4f * d, center = p, alpha = fade, style = Stroke(1.4f * d))
                }
                chip(at, st.size * 0.3f, st.age, fade)
            }
            STAMP_SPROUT -> {
                // A seedling pushes up out of a little mound and unfolds two leaves.
                val grow = easeOutBack((k * 2.5f).coerceAtMost(1f)).coerceAtLeast(0f)
                val h = st.size * 2f * grow
                val base = Offset(st.x, st.y + st.size)
                val top = Offset(base.x + sin(st.age * 3f) * st.size * 0.1f, base.y - h)
                drawPath(Path().apply { moveTo(base.x, base.y); quadraticTo(base.x - st.size * 0.2f, base.y - h * 0.5f, top.x, top.y) }, Color(0xFF3F8A3A), alpha = fade, style = Stroke(2.5f * d, cap = StrokeCap.Round))
                for (side in listOf(-1f, 1f)) {
                    val c = top + Offset(side * st.size * 0.45f * grow, 0f)
                    rotate(side * -25f, pivot = top) { leaf(c, (st.size * 0.45f * grow).coerceAtLeast(0.5f), st.color, fade) }
                }
                drawOval(Color(0xFF6B4A2A), topLeft = Offset(base.x - st.size * 0.6f, base.y - st.size * 0.2f), size = Size(st.size * 1.2f, st.size * 0.4f), alpha = fade)
            }
            STAMP_STOMP -> {
                // The foot comes down, the print presses in and the ground cracks.
                val press = (k / 0.12f).coerceAtMost(1f)
                val s = st.size * (1.6f - 0.6f * press)
                rotate(st.rot, pivot = at) { dinoPrint(at, s, st.color, fade * 0.9f * press) }
                for (i in 0 until 5) {
                    val ang = i * TAU / 5f + st.rot * 0.05f
                    val dir = Offset(cos(ang), sin(ang))
                    val len = st.size * (1.2f + 0.8f * hash(st.rot, i)) * press
                    val start = at + dir * (st.size * 0.9f)
                    val mid = start + dir * (len * 0.5f) + Offset(-dir.y, dir.x) * (len * 0.15f)
                    drawLine(Color(0xFF3A2410), start, mid, strokeWidth = 1.5f * d, cap = StrokeCap.Round, alpha = fade * 0.8f)
                    drawLine(Color(0xFF3A2410), mid, start + dir * len, strokeWidth = 1.2f * d, cap = StrokeCap.Round, alpha = fade * 0.8f)
                }
            }
        }
    }

    private fun crackerTime(i: Int) = 0.15f + i * 0.08f
    private fun crackersPopped(k: Float) = (0 until CRACKERS).count { k >= crackerTime(it) }
    private fun crackerAt(st: Stamp, i: Int) = Offset(st.x + (if (i % 2 == 0) -1f else 1f) * st.size * 0.6f, st.y - st.size * 4f + i * st.size * 1.5f)

    /** A magic circle that blooms open, spins its runes and fades. */
    private fun DrawScope.drawSpellStamp(st: Stamp, k: Float, fade: Float) {
        val at = Offset(st.x, st.y)
        val open = easeOutBack((k * 3f).coerceAtMost(1f))
        val r = st.size * open
        val gold = st.color
        val violet = Color(0xFFB794FF)
        val spin = st.rot + st.age * 140f
        val d = density
        drawCircle(radialBrush(listOf(violet.copy(alpha = 0.4f * fade), Color.Transparent), center = at, radius = r * 1.5f), radius = r * 1.5f, center = at)
        drawCircle(gold, r, at, alpha = fade * 0.4f, style = Stroke(5f * d))
        drawCircle(gold, r, at, alpha = fade, style = Stroke(1.6f * d))
        drawCircle(gold, r * 0.78f, at, alpha = fade * 0.8f, style = Stroke(1f * d))
        rotate(spin, pivot = at) {
            for (i in 0 until 8) {
                val a = i * TAU / 8f
                val pos = at + Offset(cos(a), sin(a)) * (r * 0.89f)
                rotate(a * 180f / PI.toFloat() + 90f, pivot = pos) { drawRune(i * 3 + st.rot.toInt(), pos, r * 0.15f, Color.White, fade, 1.3f * d) }
            }
        }
        rotate(-spin * 1.5f, pivot = at) {
            for (flip in 0..1) {
                val tri = Path()
                for (j in 0..2) {
                    val a = -PI.toFloat() / 2f + flip * PI.toFloat() + j * TAU / 3f
                    val pt = at + Offset(cos(a), sin(a)) * (r * 0.66f)
                    if (j == 0) tri.moveTo(pt.x, pt.y) else tri.lineTo(pt.x, pt.y)
                }
                tri.close()
                drawPath(tri, violet, alpha = fade, style = Stroke(1.4f * d, join = StrokeJoin.Round))
            }
        }
        if (k < 0.15f) drawCircle(Color.White, radius = r * 0.5f, center = at, alpha = 1f - k / 0.15f)
    }

    /** Brackets snap in around the tap, then it turns red and reads LOCK. */
    private fun DrawScope.drawLockStamp(st: Stamp, k: Float, fade: Float) {
        val at = Offset(st.x, st.y)
        val d = density
        val close = easeOutCubic((k / 0.35f).coerceAtMost(1f))
        val half = st.size * (2.4f - 1.4f * close)
        val arm = st.size * 0.42f
        val locked = k >= 0.35f
        val col = if (locked) Color(0xFFFF4D4D) else st.color
        val blink = if (locked && (st.age * 14f).toInt() % 2 == 0) 0.45f else 1f
        val a = fade * blink
        for ((sx, sy) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
            val corner = at + Offset(sx * half, sy * half)
            drawLine(col, corner, corner - Offset(sx * arm, 0f), strokeWidth = 2.2f * d, cap = StrokeCap.Square, alpha = a)
            drawLine(col, corner, corner - Offset(0f, sy * arm), strokeWidth = 2.2f * d, cap = StrokeCap.Square, alpha = a)
        }
        val gap = st.size * 0.22f
        val reach = st.size * 0.7f
        for ((dx, dy) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
            drawLine(col, at + Offset(dx * gap, dy * gap), at + Offset(dx * reach, dy * reach), strokeWidth = 1.4f * d, alpha = fade)
        }
        drawCircle(col, radius = 2f * d, center = at, alpha = fade)
        if (locked) {
            HudPaint.textAlign = android.graphics.Paint.Align.CENTER
            drawLabel("LOCK", at.x, at.y - half - 6f * d, 10f * d, col, a, HudPaint)
        }
    }

    /** Tiny axes with a parabola and a sine wave drawing themselves. */
    private fun DrawScope.drawAxesStamp(st: Stamp, k: Float, fade: Float) {
        val at = Offset(st.x, st.y)
        val s = st.size * easeOutBack((k * 4f).coerceAtMost(1f))
        val d = density
        drawLine(Color.White, at - Offset(s, 0f), at + Offset(s, 0f), strokeWidth = 1.2f * d, alpha = fade)
        drawLine(Color.White, at + Offset(0f, s), at - Offset(0f, s), strokeWidth = 1.2f * d, alpha = fade)
        drawLine(Color.White, at + Offset(s, 0f), at + Offset(s - 5f * d, -4f * d), strokeWidth = 1.2f * d, alpha = fade)
        drawLine(Color.White, at - Offset(0f, s), at - Offset(4f * d, s - 5f * d), strokeWidth = 1.2f * d, alpha = fade)
        val drawn = (k / 0.55f).coerceAtMost(1f)
        val parabola = Path()
        val sine = Path()
        val steps = 30
        for (i in 0..(steps * drawn).toInt()) {
            val u = -0.9f + 1.8f * i / steps
            val px = at.x + u * s
            if (i == 0) {
                parabola.moveTo(px, at.y - (u * u * 1.1f - 0.2f) * s)
                sine.moveTo(px, at.y - sin(u * 5f) * s * 0.35f)
            } else {
                parabola.lineTo(px, at.y - (u * u * 1.1f - 0.2f) * s)
                sine.lineTo(px, at.y - sin(u * 5f) * s * 0.35f)
            }
        }
        drawPath(parabola, st.color, alpha = fade, style = Stroke(2f * d, cap = StrokeCap.Round))
        drawPath(sine, Color(0xFFFFD166), alpha = fade, style = Stroke(1.6f * d, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawCrownAt(c: Offset, s: Float, alpha: Float) {
        val crown = Path().apply {
            moveTo(c.x - s, c.y + s * 0.5f)
            lineTo(c.x - s * 1.1f, c.y - s * 0.6f)
            lineTo(c.x - s * 0.5f, c.y - s * 0.05f)
            lineTo(c.x, c.y - s * 0.9f)
            lineTo(c.x + s * 0.5f, c.y - s * 0.05f)
            lineTo(c.x + s * 1.1f, c.y - s * 0.6f)
            lineTo(c.x + s, c.y + s * 0.5f)
            close()
        }
        drawPath(crown, Brush.verticalGradient(listOf(Gold[0], Gold[1], Gold[2]), startY = c.y - s, endY = c.y + s * 0.5f), alpha = alpha)
        drawPath(crown, Color(0xFF7A4E12), alpha = alpha, style = Stroke(s * 0.08f, join = StrokeJoin.Round))
        drawCircle(Color(0xFFFF3D6E), radius = s * 0.14f, center = Offset(c.x, c.y + s * 0.18f), alpha = alpha)
        drawCircle(Color(0xFF3DD9FF), radius = s * 0.1f, center = Offset(c.x - s * 0.55f, c.y + s * 0.22f), alpha = alpha)
        drawCircle(Color(0xFF3DD9FF), radius = s * 0.1f, center = Offset(c.x + s * 0.55f, c.y + s * 0.22f), alpha = alpha)
    }

    /** Night Bunny's mark: a little round skull wearing a pink bow. */
    private fun DrawScope.drawSkullBow(c: Offset, s: Float, alpha: Float) {
        drawCircle(Color.White, radius = s, center = c, alpha = alpha)
        drawRoundRect(Color.White, topLeft = Offset(c.x - s * 0.55f, c.y + s * 0.5f), size = Size(s * 1.1f, s * 0.6f), cornerRadius = CornerRadius(s * 0.2f), alpha = alpha)
        drawCircle(Color(0xFF1A0A14), radius = s * 0.28f, center = Offset(c.x - s * 0.38f, c.y + s * 0.05f), alpha = alpha)
        drawCircle(Color(0xFF1A0A14), radius = s * 0.28f, center = Offset(c.x + s * 0.38f, c.y + s * 0.05f), alpha = alpha)
        drawCircle(Color(0xFFFF5FA8), radius = s * 0.08f, center = Offset(c.x - s * 0.32f, c.y - s * 0.02f), alpha = alpha)
        drawCircle(Color(0xFFFF5FA8), radius = s * 0.08f, center = Offset(c.x + s * 0.44f, c.y - s * 0.02f), alpha = alpha)
        for (i in -1..1) drawLine(Color(0xFF1A0A14), Offset(c.x + i * s * 0.22f, c.y + s * 0.62f), Offset(c.x + i * s * 0.22f, c.y + s * 1f), strokeWidth = s * 0.08f, alpha = alpha)
        // Bow
        val bow = c + Offset(s * 0.55f, -s * 0.8f)
        val left = Path().apply { moveTo(bow.x, bow.y); lineTo(bow.x - s * 0.6f, bow.y - s * 0.35f); lineTo(bow.x - s * 0.6f, bow.y + s * 0.35f); close() }
        val right = Path().apply { moveTo(bow.x, bow.y); lineTo(bow.x + s * 0.6f, bow.y - s * 0.35f); lineTo(bow.x + s * 0.6f, bow.y + s * 0.35f); close() }
        drawPath(left, Color(0xFFFF5FA8), alpha = alpha)
        drawPath(right, Color(0xFFFF5FA8), alpha = alpha)
        drawCircle(Color(0xFFFF8FC4), radius = s * 0.16f, center = bow, alpha = alpha)
    }

    private fun DrawScope.drawCharge() {
        val c = packColor(pack, clock)
        val r = 34f * density
        val full = chargeLevel >= 0.99f
        val pulse = if (full) 0.7f + 0.3f * sin(clock * 20f) else 1f
        drawCircle(radialBrush(listOf(c.copy(alpha = 0.45f * chargeLevel * pulse), Color.Transparent), center = chargeAt, radius = r * 1.6f), radius = r * 1.6f, center = chargeAt)
        drawCircle(Color.White, radius = r, center = chargeAt, alpha = 0.15f, style = Stroke(3f * density))
        drawArc(
            c, -90f, 360f * chargeLevel, false,
            topLeft = chargeAt - Offset(r, r), size = Size(r * 2f, r * 2f),
            style = Stroke(4f * density, cap = StrokeCap.Round), alpha = pulse,
        )
    }

    private fun DrawScope.drawCursor() {
        val c = packColor(pack, clock)
        val r = 22f * density
        drawCircle(radialBrush(listOf(c.copy(alpha = 0.35f), Color.Transparent), center = cursor, radius = r), radius = r, center = cursor)
        rotate(clock * 160f, pivot = cursor) {
            drawPath(starPath(cursor + Offset(r * 0.7f, 0f), 4f * density), Color.White, alpha = 0.8f)
        }
    }

    private val comicPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT_BOLD, android.graphics.Typeface.BOLD_ITALIC)
        strokeJoin = android.graphics.Paint.Join.ROUND
    }

    private fun trim() {
        val excess = particles.size - MAX_PARTICLES
        if (excess > 0) particles.subList(0, excess).clear()
    }
}

val LocalTouchFx = staticCompositionLocalOf { TouchFxState(1f) }

/** Full-screen overlay that draws [state]. Never takes touches. */
@Composable
fun TouchFxLayer(state: TouchFxState, modifier: Modifier = Modifier) {
    LaunchedEffect(state, state.running) {
        if (!state.running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (state.running) {
            withFrameNanos { now ->
                state.step(((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f))
                last = now
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        with(state) { drawFx() }
    }
}

/**
 * Root-level touch observer. Runs in the Final pass and never consumes, so it sees every
 * touch after the UI has handled it:
 * - a touch nothing else claimed (empty space) gets a burst and a small shockwave,
 * - any drag leaves a trail,
 * - holding still on empty space calls [onEmptyLongPress],
 * - two quick taps on the same empty spot call [onEmptyDoubleTap].
 * App icons consume their own down events and play their own, icon-colored burst.
 */
fun Modifier.ambientTouch(
    fx: TouchFxState,
    shockwaves: ShockwaveField,
    time: State<Float>,
    accent: () -> Color,
    trails: () -> Boolean,
    onEmptyLongPress: () -> Unit,
    onTwoFingerTap: (Offset) -> Unit = {},
    /** Two fingers pinched together (true) or spread apart (false) on empty space. */
    onPinch: (pinchIn: Boolean) -> Unit = {},
    /** Two quick taps on the same empty spot. */
    onEmptyDoubleTap: (Offset) -> Unit = {},
): Modifier = pointerInput(fx, shockwaves) {
    var lastTapAt = 0L
    var lastTapPos = Offset.Zero
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        fx.finger = down.position
        val onEmptySpace = !down.isConsumed
        val charging = onEmptySpace && fx.pack != ClickPack.NONE
        if (onEmptySpace) {
            fx.emptyTap(down.position, accent())
            fx.comboTap(down.position)
            if (fx.style != TouchFx.NONE || fx.pack != ClickPack.NONE) shockwaves.emit(down.position, time.value, 0.6f)
            if (charging) fx.startCharge(down.position)
        }
        var twoFingers = false
        var pinchFrom = 0f
        var pinched = false

        val slop = viewConfiguration.touchSlop
        val trailGap = 12.dp.toPx()
        val ribbonGap = 4.dp.toPx()
        var last = down.position
        var moved = false
        fun track(change: PointerInputChange) {
            fx.finger = change.position
            if ((change.position - down.position).getDistance() > slop) {
                if (!moved) fx.cancelCharge()
                moved = true
            }
            if (trails() && (change.position - last).getDistance() > (if (fx.ribbonOn) ribbonGap else trailGap)) {
                fx.trail(change.position, accent())
                last = change.position
            }
        }
        fun twoFingerCheck(event: androidx.compose.ui.input.pointer.PointerEvent) {
            val pts = event.changes.filter { it.pressed }.map { it.position }
            if (!onEmptySpace || pts.size < 2) return
            val spread = (pts[0] - pts[1]).getDistance()
            if (!twoFingers) {
                // A second finger on empty space: summon the buddy to the middle of the two.
                twoFingers = true
                pinchFrom = spread
                fx.cancelCharge()
                onTwoFingerTap(Offset(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat()))
            } else if (!pinched && pinchFrom > 0f) {
                val ratio = spread / pinchFrom
                if (ratio < 0.62f || ratio > 1.55f) {
                    pinched = true
                    onPinch(ratio < 1f)
                }
            }
        }

        // With a click pack, holding still charges a blast; held long enough it still opens settings.
        val holdMillis = if (charging) 1700L else viewConfiguration.longPressTimeoutMillis
        // null = still holding when the long-press timeout hit; true = lifted; false = moved
        var outcome: Boolean? = null
        var liftedAt = down.position
        withTimeoutOrNull(holdMillis) {
            while (outcome == null) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                twoFingerCheck(event)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    outcome = true
                    change?.let { liftedAt = it.position }
                } else {
                    track(change)
                    if (moved) outcome = false
                }
            }
        }
        if (outcome == true && charging && !twoFingers) fx.release(liftedAt)
        if (outcome == true && onEmptySpace && !twoFingers) {
            val now = down.uptimeMillis
            if (now - lastTapAt < viewConfiguration.doubleTapTimeoutMillis && (down.position - lastTapPos).getDistance() < 48.dp.toPx()) {
                lastTapAt = 0L
                onEmptyDoubleTap(down.position)
            } else {
                lastTapAt = now
                lastTapPos = down.position
            }
        }
        if (outcome == null) {
            fx.cancelCharge()
            if (onEmptySpace && !twoFingers) onEmptyLongPress()
        }

        if (outcome != true) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                twoFingerCheck(event)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                track(change)
            }
        }
        fx.cancelCharge()
        fx.lift()
        fx.finger = Offset.Unspecified
    }
}

private fun heartPath(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
    cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}

private fun starPath(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r)
    quadraticTo(c.x, c.y, c.x + r, c.y)
    quadraticTo(c.x, c.y, c.x, c.y + r)
    quadraticTo(c.x, c.y, c.x - r, c.y)
    quadraticTo(c.x, c.y, c.x, c.y - r)
    close()
}

private fun easeOutBounce(x: Float): Float {
    val n1 = 7.5625f
    val d1 = 2.75f
    return when {
        x < 1f / d1 -> n1 * x * x
        x < 2f / d1 -> { val y = x - 1.5f / d1; n1 * y * y + 0.75f }
        x < 2.5f / d1 -> { val y = x - 2.25f / d1; n1 * y * y + 0.9375f }
        else -> { val y = x - 2.625f / d1; n1 * y * y + 0.984375f }
    }
}

private fun easeInOutCubic(x: Float): Float = if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f
