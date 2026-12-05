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
private const val MAX_PARTICLES = 700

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

    /** Where the last tap landed (root coordinates) and a counter, so the buddy can react. */
    var lastPoke: Offset = Offset.Unspecified
        private set
    var pokes = 0
        private set

    /** The main click effect, in the current [style] unless one is given. */
    fun burst(at: Offset, color: Color, power: Float = 1f, style: TouchFx = this.style, poke: Boolean = true) {
        val d = density
        if (poke) {
            lastPoke = at
            pokes++
        }
        when (style) {
            TouchFx.NONE -> return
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
                    else -> KIND_DOT
                },
                rot = 0f, spin = 0f,
                gravity = when (style) {
                    TouchFx.CONFETTI -> 200f * d
                    TouchFx.CHROME -> 400f * d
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
        for (p in particles) {
            p.age += dt
            val drag = exp(-p.drag * dt)
            p.vx *= drag
            p.vy = p.vy * drag + p.gravity * dt
            if (p.kind == KIND_CONFETTI) p.vx += sin(p.age * 7f + p.phase) * 60f * density * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.spin * dt
        }
        particles.removeAll { it.age >= it.life }
        for (r in rings) r.age += dt
        rings.removeAll { it.age >= it.life }
        frame++
        if (particles.isEmpty() && rings.isEmpty()) running = false
    }

    fun DrawScope.drawFx() {
        @Suppress("UNUSED_VARIABLE")
        val invalidateOn = frame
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
                KIND_STAR -> {
                    val twinkle = 0.55f + 0.45f * sin(p.age * 18f + p.phase)
                    val s = p.size * twinkle * (1f - k * 0.5f)
                    drawLine(p.color, Offset(p.x - s, p.y), Offset(p.x + s, p.y), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawLine(p.color, Offset(p.x, p.y - s), Offset(p.x, p.y + s), strokeWidth = s * 0.3f, cap = StrokeCap.Round, alpha = alpha)
                    drawCircle(Color.White, radius = s * 0.22f, center = at, alpha = alpha)
                }
            }
        }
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
): Modifier = pointerInput(fx, shockwaves) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        val onEmptySpace = !down.isConsumed
        if (onEmptySpace) {
            fx.burst(down.position, accent())
            if (fx.style != TouchFx.NONE) shockwaves.emit(down.position, time.value, 0.6f)
        }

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
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    outcome = true
                } else {
                    track(change)
                    if (moved) outcome = false
                }
            }
        }
        if (outcome == null && onEmptySpace) onEmptyLongPress()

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
