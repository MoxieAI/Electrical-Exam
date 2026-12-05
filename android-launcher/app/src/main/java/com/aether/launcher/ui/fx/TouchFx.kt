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
import com.aether.launcher.data.TouchFx
import com.aether.launcher.ui.motion.ShockwaveField
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.motion.easeOutCubic
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val TAU = (PI * 2).toFloat()
private const val KIND_SPARK = 0
private const val KIND_DOT = 1
private const val KIND_CONFETTI = 2
private const val KIND_STAR = 3
private const val KIND_BEAD = 4
private const val KIND_BUBBLE = 5
private const val KIND_SNOW = 6
private const val KIND_EMBER = 7
private const val KIND_HEART = 8
private const val MAX_PARTICLES = 700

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

    private val particles = ArrayList<Particle>(256)
    private val rings = ArrayList<Ring>(16)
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
        if (poke) onBurst?.invoke(style, crit)
        when (style) {
            TouchFx.NONE -> return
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
        if (style == TouchFx.NONE) return
        val d = density
        repeat(2) {
            val a = random.nextFloat() * TAU
            val speed = (10f + random.nextFloat() * 40f) * d
            particles += Particle(
                at.x, at.y, cos(a) * speed, sin(a) * speed,
                life = 0.5f + random.nextFloat() * 0.3f,
                size = (1.6f + random.nextFloat() * 2.2f) * d,
                color = if (random.nextFloat() < 0.35f) Color.White else color,
                kind = when (style) {
                    TouchFx.STARDUST -> KIND_STAR
                    TouchFx.CHROME -> KIND_BEAD
                    TouchFx.BUBBLES -> KIND_BUBBLE
                    TouchFx.SNOWFLAKES -> KIND_SNOW
                    TouchFx.EMBERS -> KIND_EMBER
                    TouchFx.HEARTS -> KIND_HEART
                    else -> KIND_DOT
                },
                rot = 0f, spin = 0f,
                gravity = when (style) {
                    TouchFx.CONFETTI -> 200f * d
                    TouchFx.CHROME -> 400f * d
                    TouchFx.EMBERS -> -120f * d
                    TouchFx.BUBBLES -> -60f * d
                    else -> -15f * d
                },
                drag = 1.5f, phase = random.nextFloat() * TAU,
            )
        }
        trim()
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
            if (p.kind == KIND_CONFETTI) p.vx += sin(p.age * 7f + p.phase) * 60f * density * dt
            if (p.kind == KIND_BUBBLE || p.kind == KIND_SNOW) p.vx += sin(p.age * 4f + p.phase) * 30f * density * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.spin * dt
        }
        particles.removeAll { it.age >= it.life }
        for (r in rings) r.age += dt
        rings.removeAll { it.age >= it.life }
        frame++
        if (particles.isEmpty() && rings.isEmpty() && popups.isEmpty() && fever <= 0f && clock - lastComboTap > 1f) running = false
    }

    fun DrawScope.drawFx() {
        @Suppress("UNUSED_VARIABLE")
        val invalidateOn = frame
        if (fever > 0f) drawFever()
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
                        Brush.radialGradient(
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
                        Brush.radialGradient(listOf(p.color.copy(alpha = 0.6f), p.color.copy(alpha = 0f)), center = at, radius = r * 4f),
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
                KIND_STAR -> {
                    val twinkle = 0.55f + 0.45f * sin(p.age * 18f + p.phase)
                    val s = p.size * twinkle * (1f - k * 0.5f)
                    drawLine(p.color, Offset(p.x - s, p.y), Offset(p.x + s, p.y), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawLine(p.color, Offset(p.x, p.y - s), Offset(p.x, p.y + s), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawCircle(Color.White, radius = s * 0.22f, center = at, alpha = alpha)
                }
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
        val c1 = Color.hsv(hue, 0.8f, 1f)
        val c2 = Color.hsv((hue + 120f) % 360f, 0.8f, 1f)
        val pulse = 0.55f + 0.45f * sin(clock * 9f)
        val a = 0.45f * fade * pulse
        drawRect(Brush.verticalGradient(listOf(c1.copy(alpha = a), Color.Transparent), endY = edge * 2f))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, c2.copy(alpha = a)), startY = size.height - edge * 2f))
        drawRect(Brush.horizontalGradient(listOf(c2.copy(alpha = a), Color.Transparent), endX = edge))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, c1.copy(alpha = a)), startX = size.width - edge))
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
 * - holding still on empty space calls [onEmptyLongPress].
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
): Modifier = pointerInput(fx, shockwaves) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        val onEmptySpace = !down.isConsumed
        if (onEmptySpace) {
            fx.burst(down.position, accent())
            fx.comboTap(down.position)
            if (fx.style != TouchFx.NONE) shockwaves.emit(down.position, time.value, 0.6f)
        }
        var twoFingers = false

        val slop = viewConfiguration.touchSlop
        val trailGap = 12.dp.toPx()
        var last = down.position
        var moved = false
        fun track(change: PointerInputChange) {
            if ((change.position - down.position).getDistance() > slop) moved = true
            if (trails() && (change.position - last).getDistance() > trailGap) {
                fx.trail(change.position, accent())
                last = change.position
            }
        }

        // null = still holding when the long-press timeout hit; true = lifted; false = moved
        var outcome: Boolean? = null
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (outcome == null) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                if (!twoFingers && onEmptySpace && event.changes.count { it.pressed } >= 2) {
                    // A second finger on empty space: summon the buddy to the middle of the two.
                    twoFingers = true
                    val pts = event.changes.filter { it.pressed }.map { it.position }
                    onTwoFingerTap(Offset(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat()))
                }
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    outcome = true
                } else {
                    track(change)
                    if (moved) outcome = false
                }
            }
        }
        if (outcome == null && onEmptySpace && !twoFingers) onEmptyLongPress()

        if (outcome != true) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                track(change)
            }
        }
    }
}

private fun heartPath(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
    cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}
