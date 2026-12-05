package com.aether.launcher.ui.buddy

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.TouchFx
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val BoxW = 56.dp
private val BoxH = 64.dp
private val HitW = 46.dp
private val HitH = 42.dp

internal enum class Mode { IDLE, HOP, MELT, AIR, HELD }

/**
 * Drip, a little blob of liquid chrome that lives on top of the dock.
 *
 * It idles and blinks, hops or melts its way somewhere new, glances at your taps and
 * scoots out of the way if you tap right next to it. Tap it and it jumps; tap it a few
 * times quickly and it does a flip. Pick it up and throw it: it bounces off the screen
 * edges and splashes when it lands. At night or on low battery it naps (with Zzz), and
 * while the phone charges, chrome drips run down its side.
 *
 * Positions are in the coordinates of the layer this composable fills, which must share
 * its parent with the dock so tilt and drawer transforms apply to both alike.
 */
@Stable
class BuddyState {
    // Feet position (bottom center), in layer pixels.
    internal var x = Float.NaN
    internal var y = 0f
    internal var vx = 0f
    internal var vy = 0f
    internal var mode = Mode.IDLE

    // Squash spring: positive = flattened, negative = stretched.
    internal var squash = 0f
    internal var squashV = 0f
    internal var melt = 0f
    internal var spin = 0f
    internal var spinV = 0f
    internal var facing = 1f
    internal var look = 0f

    internal var idleLeft = 2f
    internal var blinkIn = 2.5f
    internal var blink = 0f
    internal var happy = 0f
    internal var awake = 0f
    internal var taps = 0
    internal var tapWindow = 0f
    internal var lookAt = Offset.Unspecified
    internal var lookFor = 0f
    internal var seenPokes = -1

    // Hop and melt travel.
    internal var fromX = 0f
    internal var toX = 0f
    internal var legTo = 0f
    internal var hopT = 0f
    internal var ground = 0f
    internal var hopsLeft = 0
    internal var meltT = 0f

    internal val random = Random(System.nanoTime())

    /** A shockwave or the Home button: a startled little hop. */
    fun startle() {
        if (mode == Mode.IDLE || mode == Mode.HOP || mode == Mode.MELT) {
            mode = Mode.AIR
            melt = 0f
            vy = -520f * densityHint
            vx = 0f
            squashV -= 4f
            awake = 6f
        }
    }

    internal var densityHint = 1f

    /** Where a two-finger tap asked Drip to leap to, in root coordinates. */
    internal var summonAt = Offset.Unspecified
    internal var cheerPending = false

    /** Two fingers on empty space: Drip leaps toward that spot and falls back to the dock. */
    fun summon(rootPoint: Offset) {
        if (mode != Mode.HELD) summonAt = rootPoint
    }

    /** The phone was just plugged in: a happy flip. */
    fun cheer() {
        cheerPending = true
    }

    internal fun reset() {
        x = Float.NaN
        mode = Mode.IDLE
        melt = 0f
        spin = 0f
        spinV = 0f
    }
}

@Composable
fun rememberBuddyState() = remember { BuddyState() }

@Composable
fun DripBuddy(
    state: BuddyState,
    dock: () -> LayoutCoordinates?,
    sleepy: () -> Boolean,
    charging: () -> Boolean,
    accent: () -> Color,
    modifier: Modifier = Modifier,
    species: () -> BuddySpecies = { BuddySpecies.DRIP },
    art: () -> BuddyArt = { BuddyArt.CHROME },
    /** Unread notifications (Kit grows a tail for each). */
    unread: () -> Int = { 0 },
    /** Battery percent (Boba holds a pearl per 10%). */
    batteryPercent: () -> Int = { 100 },
    /** Music is playing: the buddy bobs and sways to the beat, with notes floating up. */
    dancing: () -> Boolean = { false },
) {
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val fx = LocalTouchFx.current
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val currentMaterial by rememberUpdatedState(material)
    val currentSleepy by rememberUpdatedState(sleepy)
    val reducedMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val layer = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val d = density.density
    state.densityHint = d
    val boxW = with(density) { BoxW.toPx() }
    val boxH = with(density) { BoxH.toPx() }
    val hitW = with(density) { HitW.toPx() }
    val hitH = with(density) { HitH.toPx() }

    DisposableEffect(state) { onDispose { state.reset() } }

    fun toRoot(p: Offset): Offset? = layer[0]?.takeIf { it.isAttached }?.localToRoot(p)

    fun splash(power: Float) {
        val at = toRoot(Offset(state.x, state.y)) ?: return
        val m = currentMaterial
        val saved = fx.metal
        fx.metal = Triple(m.light, m.mid, m.dark)
        fx.burst(at, m.rim ?: accent(), power, style = TouchFx.CHROME, poke = false)
        fx.metal = saved
    }

    // The brain and the physics: one step per frame.
    LaunchedEffect(state) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                val layerCoords = layer[0]
                val dockCoords = dock()
                if (dt > 0f && layerCoords != null && layerCoords.isAttached && dockCoords != null && dockCoords.isAttached) {
                    val bounds = layerCoords.localBoundingBoxOf(dockCoords, clipBounds = false)
                    step(
                        s = state,
                        dt = dt,
                        d = d,
                        ground = bounds.top + 3f * d,
                        minX = bounds.left + 34f * d,
                        maxX = bounds.right - 34f * d,
                        width = layerCoords.size.width.toFloat(),
                        sleepy = currentSleepy(),
                        reducedMotion = reducedMotion,
                        pokes = fx.pokes,
                        lastPoke = fx.lastPoke.takeIf { it.isSpecified }?.let { layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it) },
                        summon = state.summonAt.takeIf { it.isSpecified }?.let {
                            state.summonAt = Offset.Unspecified
                            layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it)
                        },
                        onLand = { impact ->
                            if (impact > 650f * d) splash((impact / (1500f * d)).coerceIn(0.5f, 1.3f))
                            if (impact > 1100f * d) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                    )
                }
            }
        }
    }

    Box(modifier.fillMaxSize().onPlaced { layer[0] = it }) {
        // What you see: the whole droplet, which never takes touches.
        Spacer(
            Modifier
                .offset {
                    // Read the clock so placement follows the physics every frame.
                    time.value
                    if (state.x.isNaN()) IntOffset(-10_000, -10_000)
                    else IntOffset((state.x - boxW / 2f).roundToInt(), (state.y - boxH).roundToInt())
                }
                .size(BoxW, BoxH)
                .graphicsLayer {
                    // Dance: a bounce on every beat (about 118 bpm) and a sway every two.
                    val t = time.value
                    if (dancing() && state.mode == Mode.IDLE && !reducedMotion) {
                        val beat = (t * 1.97f) % 1f
                        translationY = -abs(sin(beat * PI.toFloat())) * 7f * d
                        rotationZ = sin(t * 1.97f * PI.toFloat()) * 9f
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    } else {
                        translationY = 0f
                        rotationZ = 0f
                    }
                }
                .drawBehind {
                    val t = time.value
                    if (state.x.isNaN()) return@drawBehind
                    if (dancing() && !reducedMotion) drawNotes(t, Offset(size.width * 0.72f, size.height * 0.3f), d)
                    drawBuddy(
                        state, currentMaterial, t, tilt.value, accent(), currentSleepy() && state.awake <= 0f, charging(),
                        BuddyLook(species(), art(), unread(), batteryPercent()),
                    )
                },
        )
        // What you can grab: just the round body, so the droplet's tip never covers an app.
        Box(
            Modifier
                .offset {
                    time.value
                    if (state.x.isNaN()) IntOffset(-10_000, -10_000)
                    else IntOffset((state.x - hitW / 2f).roundToInt(), (state.y - hitH).roundToInt())
                }
                .size(HitW, HitH)
                .semantics { contentDescription = "${species().label}, your buddy" }
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val tracker = VelocityTracker()
                        var travelled = Offset.Zero
                        tracker.addPosition(down.uptimeMillis, travelled)
                        var held = false
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.positionChange()
                            change.consume()
                            travelled += delta
                            tracker.addPosition(change.uptimeMillis, travelled)
                            if (!held && (travelled.getDistance() > slop || change.uptimeMillis - down.uptimeMillis > 450L)) {
                                held = true
                                state.mode = Mode.HELD
                                state.melt = 0f
                                state.awake = 10f
                                state.squashV -= 5f
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                            if (held) {
                                state.x += delta.x
                                state.y += delta.y
                                state.vx = 0f
                                state.vy = 0f
                                if (abs(delta.x) > 0.5f) state.facing = sign(delta.x)
                            }
                            if (!change.pressed) {
                                if (held) {
                                    val v = tracker.calculateVelocity()
                                    val max = 5200f * d
                                    state.vx = v.x.coerceIn(-max, max)
                                    state.vy = v.y.coerceIn(-max, max)
                                    state.mode = Mode.AIR
                                    state.spinV = state.vx * 0.12f / d
                                } else {
                                    tap(state, d)
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                }
                                break
                            }
                        }
                    }
                },
        )
    }
}

/**
 * A buddy standing still, for pickers and previews: it breathes on the shared clock in the
 * given species and art style, in the current material.
 */
@Composable
fun BuddyPortrait(
    species: BuddySpecies,
    art: BuddyArt,
    modifier: Modifier = Modifier,
    unread: Int = 3,
    batteryPercent: Int = 70,
) {
    val time = LocalAnimTime.current
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val state = remember { BuddyState().apply { x = 0f } }
    androidx.compose.foundation.Canvas(modifier.size(BoxW, BoxH)) {
        drawBuddy(
            state, material, time.value, Offset.Zero, material.rim ?: Color(0xFF5CFFD0), napping = false, charging = false,
            look = BuddyLook(species, art, unread, batteryPercent),
        )
    }
}

private fun tap(s: BuddyState, d: Float) {
    s.taps = if (s.tapWindow > 0f) s.taps + 1 else 1
    s.tapWindow = 1.1f
    s.awake = 10f
    s.happy = 1.4f
    s.melt = 0f
    s.mode = Mode.AIR
    s.vx = 0f
    s.vy = -(780f + 60f * (s.taps - 1).coerceAtMost(4)) * d
    s.squashV += 6f
    // Three quick taps: a flip.
    if (s.taps >= 3) {
        s.spinV = 720f * s.facing
        s.taps = 0
    }
}

private fun step(
    s: BuddyState,
    dt: Float,
    d: Float,
    ground: Float,
    minX: Float,
    maxX: Float,
    width: Float,
    sleepy: Boolean,
    reducedMotion: Boolean,
    pokes: Int,
    lastPoke: Offset?,
    summon: Offset?,
    onLand: (impact: Float) -> Unit,
) {
    val r = s.random
    if (maxX <= minX) return
    s.ground = ground
    if (s.x.isNaN()) {
        // First appearance: drop in from above and splash onto the dock.
        s.x = minX + (maxX - minX) * (0.25f + 0.5f * r.nextFloat())
        s.y = ground - 260f * d
        s.vy = 0f
        s.vx = 0f
        s.mode = Mode.AIR
        s.seenPokes = pokes
    }

    s.tapWindow -= dt
    s.happy -= dt
    s.awake -= dt
    s.lookFor -= dt
    val napping = sleepy && s.awake <= 0f

    // Blinks.
    s.blinkIn -= dt
    if (s.blinkIn <= 0f) {
        s.blink = 0.16f
        s.blinkIn = 2.2f + r.nextFloat() * 3.5f
    }
    s.blink = (s.blink - dt).coerceAtLeast(0f)

    // Taps elsewhere: look at them, and hop out of the way of ones that land right next to it.
    if (s.seenPokes != pokes) {
        s.seenPokes = pokes
        if (lastPoke != null) {
            s.lookAt = lastPoke
            s.lookFor = 2.2f
            val dx = lastPoke.x - s.x
            val dy = lastPoke.y - (s.y - 26f * d)
            if (!napping && !reducedMotion && s.mode == Mode.IDLE && hypot(dx, dy) < 78f * d) {
                val away = if (dx > 0f) -1f else 1f
                startHops(s, (s.x + away * (70f + r.nextFloat() * 40f) * d).coerceIn(minX, maxX), d)
                s.awake = 4f
            }
        }
    }
    // Summoned: a leap whose peak passes through the spot that was tapped.
    if (summon != null && s.mode != Mode.HELD) {
        val g = 2600f * d
        val rise = (s.y - 26f * d - summon.y).coerceIn(60f * d, 900f * d)
        val up = kotlin.math.sqrt(2f * g * rise)
        val tApex = up / g
        s.mode = Mode.AIR
        s.melt = 0f
        s.vy = -up
        s.vx = ((summon.x - s.x) / tApex).coerceIn(-3200f * d, 3200f * d)
        s.facing = if (s.vx >= 0f) 1f else -1f
        s.spinV = 540f * s.facing
        s.squashV += 7f
        s.happy = tApex + 0.8f
        s.awake = 10f
        s.lookAt = summon
        s.lookFor = 1.5f
    }
    if (s.cheerPending) {
        s.cheerPending = false
        if (s.mode != Mode.HELD) {
            s.mode = Mode.AIR
            s.melt = 0f
            s.vx = 0f
            s.vy = -1050f * d
            s.spinV = 720f * s.facing
            s.squashV += 8f
            s.happy = 2.2f
            s.awake = 12f
        }
    }

    val lookTarget = when {
        s.mode == Mode.HELD -> 0f
        s.lookFor > 0f && s.lookAt.isSpecified -> ((s.lookAt.x - s.x) / (120f * d)).coerceIn(-1f, 1f)
        s.mode == Mode.HOP || s.mode == Mode.MELT -> s.facing
        else -> sin(s.blinkIn * 0.9f) * 0.35f
    }
    s.look += (lookTarget - s.look) * (1f - kotlin.math.exp(-dt * 9f))

    when (s.mode) {
        Mode.HELD -> {
            s.squash += (-0.12f - s.squash) * (1f - kotlin.math.exp(-dt * 6f))
        }
        Mode.AIR -> {
            s.vy += 2600f * d * dt
            s.vx *= 1f - 0.25f * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            val half = 18f * d
            if (s.x < half) {
                s.x = half
                s.vx = abs(s.vx) * 0.55f
                s.squashV += 3f
            } else if (s.x > width - half) {
                s.x = width - half
                s.vx = -abs(s.vx) * 0.55f
                s.squashV += 3f
            }
            if (s.y < 70f * d) {
                s.y = 70f * d
                s.vy = abs(s.vy) * 0.4f
            }
            // Stretch along the fall.
            val stretch = (abs(s.vy) / (2600f * d)).coerceAtMost(0.3f)
            s.squash += (-stretch - s.squash) * (1f - kotlin.math.exp(-dt * 14f))
            if (s.y >= ground && s.vy > 0f) {
                val impact = s.vy
                s.y = ground
                onLand(impact)
                s.squashV += (impact / (220f * d)).coerceAtMost(14f)
                if (impact > 1000f * d) {
                    s.vy = -impact * 0.32f
                    s.vx *= 0.6f
                } else {
                    s.vy = 0f
                    s.vx = 0f
                    s.spin = 0f
                    s.spinV = 0f
                    s.mode = Mode.IDLE
                    s.idleLeft = 1.2f + r.nextFloat() * 2f
                    // Landed off the dock's ends: walk back on.
                    if (s.x < minX || s.x > maxX) startHops(s, s.x.coerceIn(minX, maxX), d)
                }
            }
        }
        Mode.HOP -> {
            val dur = 0.42f
            s.hopT += dt / dur
            val progress = s.hopT.coerceIn(0f, 1f)
            s.x = s.fromX + (s.legTo - s.fromX) * progress
            s.y = ground - sin(progress * PI.toFloat()) * 15f * d
            if (s.hopT >= 1f) {
                s.squashV += 4.5f
                s.hopsLeft--
                if (s.hopsLeft <= 0 || abs(s.toX - s.x) < 1f) {
                    s.x = s.toX
                    s.y = ground
                    s.mode = Mode.IDLE
                    s.idleLeft = 2f + r.nextFloat() * 4f
                } else {
                    nextHop(s)
                }
            }
        }
        Mode.MELT -> {
            val dist = abs(s.toX - s.fromX).coerceAtLeast(1f)
            val travel = dist / (95f * d)
            val total = 0.35f + travel + 0.45f
            s.meltT += dt
            s.y = ground
            when {
                s.meltT < 0.35f -> s.melt = smooth(s.meltT / 0.35f)
                s.meltT < 0.35f + travel -> {
                    s.melt = 1f
                    val k = smooth((s.meltT - 0.35f) / travel)
                    s.x = s.fromX + (s.toX - s.fromX) * k
                }
                s.meltT < total -> {
                    s.x = s.toX
                    s.melt = 1f - smooth((s.meltT - 0.35f - travel) / 0.45f)
                }
                else -> {
                    s.melt = 0f
                    s.squashV -= 7f
                    s.mode = Mode.IDLE
                    s.idleLeft = 2.5f + r.nextFloat() * 4f
                }
            }
        }
        Mode.IDLE -> {
            s.y = ground
            s.idleLeft -= dt
            if (s.x < minX - 1f || s.x > maxX + 1f) {
                startHops(s, s.x.coerceIn(minX, maxX), d)
            } else if (s.idleLeft <= 0f) {
                s.idleLeft = 3f + r.nextFloat() * 5f
                if (!napping && !reducedMotion) {
                    var target = minX + r.nextFloat() * (maxX - minX)
                    if (abs(target - s.x) < 50f * d) target = if (s.x - minX > maxX - s.x) s.x - 90f * d else s.x + 90f * d
                    target = target.coerceIn(minX, maxX)
                    when (r.nextInt(10)) {
                        in 0..5 -> startHops(s, target, d)
                        in 6..8 -> startMelt(s, target)
                        else -> {
                            s.mode = Mode.AIR
                            s.vy = -560f * d
                            s.spinV = 720f * s.facing
                        }
                    }
                }
            }
        }
    }

    // The jelly spring that gives every move its wobble.
    if (s.mode != Mode.AIR && s.mode != Mode.HELD) {
        val k = 260f
        val c = 9f
        s.squashV += (-k * s.squash - c * s.squashV) * dt
        s.squash = (s.squash + s.squashV * dt).coerceIn(-0.45f, 0.6f)
    } else {
        s.squash += s.squashV * dt * 0.2f
        s.squashV *= 1f - (8f * dt).coerceAtMost(1f)
    }
    // Spin: free while airborne, eased back to upright on the ground.
    if (s.mode == Mode.AIR) {
        s.spin += s.spinV * dt
        if (abs(s.spinV) > 0f && abs(s.spin) >= 360f) {
            s.spin = 0f
            s.spinV = 0f
        }
    } else {
        s.spin *= 1f - (12f * dt).coerceAtMost(1f)
        s.spinV = 0f
    }
}

private fun startHops(s: BuddyState, target: Float, d: Float) {
    s.mode = Mode.HOP
    s.melt = 0f
    s.toX = target
    val dist = abs(target - s.x)
    s.hopsLeft = (dist / (30f * d)).roundToInt().coerceIn(1, 12)
    s.facing = if (target >= s.x) 1f else -1f
    nextHop(s)
}

/** Hops keep [BuddyState.toX] as the final target; each hop covers an even share of what's left. */
private fun nextHop(s: BuddyState) {
    s.fromX = s.x
    s.legTo = s.x + (s.toX - s.x) / s.hopsLeft.coerceAtLeast(1)
    s.hopT = 0f
}

private fun startMelt(s: BuddyState, target: Float) {
    s.mode = Mode.MELT
    s.fromX = s.x
    s.toX = target
    s.meltT = 0f
    s.facing = if (target >= s.x) 1f else -1f
}

private fun smooth(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// ---------------------------------------------------------------------------------------
// Drawing

private val Ink = Color(0xFF15161A)
private val InkDefault = Ink

private fun DrawScope.drawBuddy(
    s: BuddyState,
    m0: ChromeMaterial,
    t: Float,
    tilt: Offset,
    accent: Color,
    napping: Boolean,
    charging: Boolean,
    look: BuddyLook = BuddyLook(),
) {
    val d = density
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val r = 17f * d
    val species = look.species
    val m = speciesMaterial(species, m0)
    val breathe = if (napping) 0.035f * sin(t * 1.6f) else 0.02f * sin(t * 2.6f)
    val sq = s.squash + breathe
    // Merc is extra wobbly.
    val wob = if (species == BuddySpecies.MERC) 0.04f * sin(t * 5f) else 0f
    val sx = 1f + sq * 0.55f + s.melt * 1.05f + wob
    val sy = (1f - sq * 0.6f - s.melt * 0.74f - wob).coerceAtLeast(0.2f)
    // Ground shadow on the dock: smaller and fainter the higher the buddy is.
    val height = (s.ground - s.y).coerceAtLeast(0f)
    val far = 1f / (1f + height / (110f * d))
    val shadowW = r * 2.6f * sx * far
    drawOval(
        Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.5f * far), Color.Transparent),
            center = Offset(cx, h + height),
            radius = shadowW / 2f,
        ),
        topLeft = Offset(cx - shadowW / 2f, h + height - 4f * d),
        size = Size(shadowW, 8f * d),
    )

    val rim = speciesRim(species, m, accent, t)
    rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
        scale(sx, sy, pivot = Offset(cx, h)) {
            val c = Offset(cx, h - r)
            val sway = sin(t * 1.7f) * r * 0.16f - s.facing * (if (s.mode == Mode.HOP) r * 0.12f else 0f)
            val tip = Offset(cx + sway, h - r * 3.05f)
            val body = speciesBody(species, c, r, tip)
            drawBehindBody(species, c, r, t, rim, look, s)
            fillBody(body, look.art, species, m, c, r, tip, h, cx, t, tilt, rim)
            drawAccessories(species, body, c, r, t, rim, look, s, charging, m)
        }
    }

    // The face rides on the squashed body but keeps its own proportions.
    val faceY = h - (r * (if (species == BuddySpecies.BENNY || species == BuddySpecies.BOBA) 1.35f else 1.08f)) * sy
    val faceX = cx + s.look * r * 0.22f
    val fs = sqrt(sx * sy).coerceIn(0.7f, 1.15f)
    val ink = if (species == BuddySpecies.LUNA || species == BuddySpecies.NIGHT_BUNNY || look.art == BuddyArt.NEON) Color(0xFFF4F0FF) else Ink
    rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
        translate(faceX, faceY) {
            drawFace(s, d * fs, r * fs, t, napping, ink, pixel = look.art == BuddyArt.PIXEL)
        }
    }

    if (napping) drawZzz(t, Offset(cx + r * 0.8f, h - r * 2.6f * sy), d)
    if (charging && !napping) drawChargeDrip(t, Offset(cx, h), r * sx, r * sy, m, d)
}

/** Which buddy and how it's drawn, plus the phone numbers some species show. */
internal data class BuddyLook(
    val species: BuddySpecies = BuddySpecies.DRIP,
    val art: BuddyArt = BuddyArt.CHROME,
    val unread: Int = 0,
    val battery: Int = 100,
)

private fun speciesMaterial(species: BuddySpecies, m: ChromeMaterial): ChromeMaterial = when (species) {
    BuddySpecies.DRIP, BuddySpecies.MERC, BuddySpecies.BENNY -> if (species == BuddySpecies.DRIP) m else Materials.LiquidChrome
    BuddySpecies.VOLT -> Materials.Volt
    BuddySpecies.GLITCHY, BuddySpecies.BUBBS -> Materials.Holo
    BuddySpecies.LIL_CROWN -> Materials.DripGold
    BuddySpecies.LUNA -> Materials.Galaxy
    BuddySpecies.ROCK -> Materials.Obsidian
    BuddySpecies.KIT -> Materials.Molten
    BuddySpecies.BOBA -> Materials.RoseGold
    BuddySpecies.NIGHT_BUNNY -> Materials.Obsidian
}

/** The flat color each species is painted in for the cartoon, clay and pixel styles. */
private fun speciesColor(species: BuddySpecies): Color = when (species) {
    BuddySpecies.DRIP -> Color(0xFFC8D0DA)
    BuddySpecies.VOLT -> Color(0xFFFFE14D)
    BuddySpecies.MERC -> Color(0xFFB8C2CC)
    BuddySpecies.GLITCHY -> Color(0xFF7DF9FF)
    BuddySpecies.LIL_CROWN -> Color(0xFFFFD54A)
    BuddySpecies.BUBBS -> Color(0xFF9EE7FF)
    BuddySpecies.LUNA -> Color(0xFF2B2F6B)
    BuddySpecies.ROCK -> Color(0xFF8A8F98)
    BuddySpecies.KIT -> Color(0xFFFF8A3D)
    BuddySpecies.BOBA -> Color(0xFFD9B38C)
    BuddySpecies.BENNY -> Color(0xFF9AA3AE)
    BuddySpecies.NIGHT_BUNNY -> Color(0xFF3A1F3D)
}

private fun speciesRim(species: BuddySpecies, m: ChromeMaterial, accent: Color, t: Float): Color = when (species) {
    BuddySpecies.NIGHT_BUNNY -> Color(0xFFFF5FA8)
    BuddySpecies.LUNA -> Color(0xFFB9C4FF)
    BuddySpecies.BUBBS, BuddySpecies.GLITCHY -> Color.hsv((t * 60f) % 360f, 0.6f, 1f)
    BuddySpecies.BENNY -> Color(0xFF5CFF8A)
    else -> m.rim ?: accent
}

/** Every body sits on the same floor (the bottom of the box) so the physics fits them all. */
private fun speciesBody(species: BuddySpecies, c: Offset, r: Float, tip: Offset): Path = when (species) {
    BuddySpecies.DRIP, BuddySpecies.MERC -> Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x + r * 0.22f, tip.y + r * 0.95f, c.x + r, c.y - r * 0.95f, c.x + r, c.y)
        cubicTo(c.x + r, c.y + r * 0.6f, c.x + r * 0.6f, c.y + r, c.x, c.y + r)
        cubicTo(c.x - r * 0.6f, c.y + r, c.x - r, c.y + r * 0.6f, c.x - r, c.y)
        cubicTo(c.x - r, c.y - r * 0.95f, tip.x - r * 0.22f, tip.y + r * 0.95f, tip.x, tip.y)
        close()
    }
    BuddySpecies.ROCK -> Path().apply {
        val pts = listOf(-1f to 0.95f, -1.05f to 0.1f, -0.75f to -0.55f, -0.2f to -0.85f, 0.35f to -0.8f, 0.85f to -0.45f, 1.08f to 0.15f, 0.95f to 0.95f)
        pts.forEachIndexed { i, (x, y) ->
            val p = Offset(c.x + x * r, c.y + y * r)
            if (i == 0) moveTo(p.x, c.y + r) else lineTo(p.x, p.y)
        }
        lineTo(c.x + 0.95f * r, c.y + r)
        close()
    }
    BuddySpecies.BOBA -> Path().apply {
        moveTo(c.x - r * 0.9f, c.y - r * 1.25f)
        lineTo(c.x + r * 0.9f, c.y - r * 1.25f)
        lineTo(c.x + r * 0.68f, c.y + r * 0.8f)
        quadraticTo(c.x + r * 0.65f, c.y + r, c.x + r * 0.45f, c.y + r)
        lineTo(c.x - r * 0.45f, c.y + r)
        quadraticTo(c.x - r * 0.65f, c.y + r, c.x - r * 0.68f, c.y + r * 0.8f)
        close()
    }
    BuddySpecies.BENNY -> Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(c.x - r * 0.95f, c.y - r * 1.55f, c.x + r * 0.95f, c.y + r, androidx.compose.ui.geometry.CornerRadius(r * 0.3f)))
    }
    BuddySpecies.GLITCHY -> Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(c.x - r, c.y - r * 1.25f, c.x + r, c.y + r, androidx.compose.ui.geometry.CornerRadius(r * 0.5f)))
    }
    else -> Path().apply { addOval(androidx.compose.ui.geometry.Rect(c.x - r * 1.02f, c.y - r * 1.18f, c.x + r * 1.02f, c.y + r)) }
}

/** Fills [body] in the chosen art style. */
private fun DrawScope.fillBody(
    body: Path, art: BuddyArt, species: BuddySpecies, m: ChromeMaterial, c: Offset, r: Float, tip: Offset,
    h: Float, cx: Float, t: Float, tilt: Offset, rim: Color,
) {
    val d = density
    val base = speciesColor(species)
    val bubble = species == BuddySpecies.BUBBS
    if (species == BuddySpecies.GLITCHY || art == BuddyArt.HOLO) {
        // RGB ghosts; every so often the glitch tears wider.
        val tick = (t * 8f).toInt()
        val tear = if ((tick * 2654435761L).toInt() ushr 28 == 0) 3.5f else 1f
        translate(-2f * d * tear, 0f) { drawPath(body, Color(0xFFFF2BD6).copy(alpha = 0.5f)) }
        translate(2f * d * tear, 0f) { drawPath(body, Color(0xFF2BF0FF).copy(alpha = 0.5f)) }
    }
    when (art) {
        BuddyArt.CHROME -> {
            drawPath(body, rim.copy(alpha = 0.22f), style = Stroke(7f * d))
            val roll = 0.08f * sin(t * 0.6f) + tilt.y * 0.12f
            val top = tip.y
            val span = h - top
            drawPath(
                body,
                Brush.linearGradient(
                    *m.ramp.toTypedArray(),
                    start = Offset(cx - r * (0.4f + tilt.x * 0.4f), top + span * roll),
                    end = Offset(cx + r * (0.4f + tilt.x * 0.4f), h + span * roll),
                    tileMode = TileMode.Mirror,
                ),
                alpha = if (bubble) 0.45f else 1f,
            )
            // Reflections: a big soft window on the upper left, a sharp glint, a floor bounce.
            drawOval(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0f)),
                    center = Offset(c.x - r * 0.42f, c.y - r * 0.55f),
                    radius = r * 0.55f,
                ),
                topLeft = Offset(c.x - r * 0.85f, c.y - r * 1.0f),
                size = Size(r * 0.85f, r * 0.9f),
            )
            drawCircle(Color.White, radius = r * 0.09f, center = Offset(c.x - r * 0.5f, c.y - r * 0.62f))
            drawArc(
                rim.copy(alpha = 0.75f),
                startAngle = 25f, sweepAngle = 130f, useCenter = false,
                topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(1.6f * d, cap = StrokeCap.Round),
            )
            drawPath(body, m.dark.copy(alpha = 0.6f), style = Stroke(1.1f * d))
        }
        BuddyArt.FLAT -> {
            drawPath(body, base, alpha = if (bubble) 0.55f else 1f)
            clipPath(body) {
                drawOval(Color.Black.copy(alpha = 0.14f), topLeft = Offset(c.x - r * 0.2f, c.y - r * 0.2f), size = Size(r * 2.4f, r * 2.4f))
            }
            drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(c.x - r * 0.7f, c.y - r * 0.85f), size = Size(r * 0.45f, r * 0.3f))
            drawPath(body, Ink, style = Stroke(2.2f * d, join = StrokeJoin.Round))
        }
        BuddyArt.PIXEL -> {
            drawPath(body, base, alpha = if (bubble) 0.6f else 1f)
            clipPath(body) {
                val cell = 3.2f * d
                var y = c.y - r * 3.2f
                var row = 0
                while (y < h) {
                    var x = cx - r * 1.4f
                    var col = 0
                    while (x < cx + r * 1.4f) {
                        // A light-to-dark dither from top-left to bottom-right.
                        val shade = ((x - (cx - r)) + (y - (c.y - r))) / (r * 4f)
                        if ((row + col) % 2 == 0 && shade > 0.55f) drawRect(Color.Black.copy(alpha = 0.22f), Offset(x, y), Size(cell, cell))
                        if ((row + col) % 2 == 0 && shade < 0.2f) drawRect(Color.White.copy(alpha = 0.35f), Offset(x, y), Size(cell, cell))
                        x += cell
                        col++
                    }
                    y += cell
                    row++
                }
                // Pixel grid.
                var gx = cx - r * 1.4f
                while (gx < cx + r * 1.4f) {
                    drawLine(Color.Black.copy(alpha = 0.1f), Offset(gx, c.y - r * 3.2f), Offset(gx, h), strokeWidth = 0.6f * d)
                    gx += cell
                }
            }
            drawPath(body, Ink, style = Stroke(2.6f * d, join = StrokeJoin.Miter))
        }
        BuddyArt.NEON -> {
            drawPath(body, rim.copy(alpha = 0.08f))
            drawPath(body, rim, alpha = 0.12f, style = Stroke(10f * d))
            drawPath(body, rim, alpha = 0.3f, style = Stroke(5f * d))
            drawPath(body, rim, style = Stroke(2f * d))
            drawPath(body, Color.White, alpha = 0.8f, style = Stroke(0.8f * d))
        }
        BuddyArt.SKETCH -> {
            drawPath(body, Color(0xFFF7F3EA), alpha = if (bubble) 0.6f else 0.95f)
            clipPath(body) {
                var k = -r * 3f
                while (k < r * 3f) {
                    drawLine(base.copy(alpha = 0.55f), Offset(cx + k, h), Offset(cx + k + r * 2f, h - r * 3.2f), strokeWidth = 0.9f * d)
                    k += 3.6f * d
                }
            }
            // A wobbly double outline that redraws a few times a second, like a flipbook.
            val tick = (t * 6f).toInt()
            for (pass in 0 until 2) {
                val jx = (((tick + pass * 7) * 1103515245) ushr 27).toFloat() / 32f - 0.5f
                val jy = (((tick + pass * 13) * 214013) ushr 27).toFloat() / 32f - 0.5f
                translate(jx * 2f * d, jy * 2f * d) { drawPath(body, Color(0xFF2B2B2B), style = Stroke(1.3f * d, join = StrokeJoin.Round)) }
            }
        }
        BuddyArt.CLAY -> {
            drawPath(
                body,
                Brush.radialGradient(
                    listOf(lighten(base, 0.35f), base, darken(base, 0.35f)),
                    center = Offset(c.x - r * 0.45f, c.y - r * 0.7f),
                    radius = r * 2.4f,
                ),
                alpha = if (bubble) 0.6f else 1f,
            )
            // Thumbprints.
            for (i in 0 until 3) {
                val p = Offset(c.x + r * (0.35f - i * 0.3f), c.y + r * (0.5f - (i % 2) * 0.25f))
                drawCircle(darken(base, 0.18f), radius = r * 0.12f, center = p, alpha = 0.35f, style = Stroke(0.8f * d))
            }
            drawPath(body, darken(base, 0.4f), alpha = 0.4f, style = Stroke(1f * d))
        }
        BuddyArt.HOLO -> {
            val shift = (t * 0.4f % 1f) * r * 3f
            drawPath(
                body,
                Brush.linearGradient(
                    listOf(Color(0xFF7DF9FF), Color(0xFFB04DFF), Color(0xFFFF6EC7), Color(0xFF7DF9FF)),
                    start = Offset(cx - r, c.y - r * 2f + shift), end = Offset(cx + r, c.y + r + shift), tileMode = TileMode.Repeated,
                ),
                alpha = 0.55f + 0.1f * sin(t * 13f),
            )
            clipPath(body) {
                var y = c.y - r * 3.2f + (t * 20f * d) % (3f * d)
                while (y < h) {
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(cx - r * 1.5f, y), Offset(cx + r * 1.5f, y), strokeWidth = 0.8f * d)
                    y += 3f * d
                }
            }
            drawPath(body, Color(0xFF7DF9FF), style = Stroke(1.4f * d))
        }
    }
    if (bubble) {
        // A soap film: rainbow rim and a window highlight.
        drawPath(body, Brush.sweepGradient(List(7) { Color.hsv((t * 80f + it * 60f) % 360f, 0.6f, 1f) }, center = c), style = Stroke(2f * d))
    }
}

/** Parts that sit behind the body: Kit's tails, Night Bunny's ears. */
private fun DrawScope.drawBehindBody(species: BuddySpecies, c: Offset, r: Float, t: Float, rim: Color, look: BuddyLook, s: BuddyState) {
    val d = density
    when (species) {
        BuddySpecies.KIT -> {
            val tails = look.unread.coerceIn(1, 9)
            for (i in 0 until tails) {
                val spread = if (tails == 1) 0f else (i / (tails - 1f) - 0.5f) * 110f
                val swish = sin(t * 3f + i * 0.7f) * 8f
                rotate(-90f + 60f + spread + swish, pivot = Offset(c.x, c.y + r * 0.6f)) {
                    val base = Offset(c.x, c.y + r * 0.6f)
                    val tail = Path().apply {
                        moveTo(base.x, base.y - r * 0.18f)
                        quadraticTo(base.x + r * 1.1f, base.y - r * 0.5f, base.x + r * 1.9f, base.y)
                        quadraticTo(base.x + r * 1.1f, base.y + r * 0.5f, base.x, base.y + r * 0.18f)
                        close()
                    }
                    drawPath(tail, Color(0xFFFF8A3D))
                    drawCircle(Color.White, radius = r * 0.26f, center = base + Offset(r * 1.7f, 0f))
                    drawPath(tail, Color(0xFF7A3510), style = Stroke(1f * d))
                }
            }
        }
        BuddySpecies.NIGHT_BUNNY -> {
            // One ear up, one flopped, both lined in pink.
            for (side in listOf(-1f, 1f)) {
                val flop = if (side > 0) 38f + sin(t * 2f) * 6f else -6f + sin(t * 2.4f) * 3f
                rotate(flop * side, pivot = Offset(c.x + side * r * 0.42f, c.y - r * 0.95f)) {
                    val ear = androidx.compose.ui.geometry.Rect(c.x + side * r * 0.42f - r * 0.26f, c.y - r * 2.55f, c.x + side * r * 0.42f + r * 0.26f, c.y - r * 0.8f)
                    drawOval(Color(0xFF3A1F3D), topLeft = ear.topLeft, size = ear.size)
                    drawOval(Color(0xFFFF8FC4), topLeft = Offset(ear.left + r * 0.1f, ear.top + r * 0.2f), size = Size(ear.width - r * 0.2f, ear.height - r * 0.4f))
                }
            }
        }
        else -> Unit
    }
}

/** Hats, sprouts, sparks, beads and the other little touches drawn over the body. */
private fun DrawScope.drawAccessories(
    species: BuddySpecies, body: Path, c: Offset, r: Float, t: Float, rim: Color, look: BuddyLook, s: BuddyState,
    charging: Boolean, m: ChromeMaterial,
) {
    val d = density
    when (species) {
        BuddySpecies.VOLT -> {
            // A lightning-bolt tuft and sparks that crackle faster on the charger.
            val tuft = Path().apply {
                moveTo(c.x + r * 0.05f, c.y - r * 1.15f)
                lineTo(c.x - r * 0.3f, c.y - r * 1.75f)
                lineTo(c.x + r * 0.02f, c.y - r * 1.62f)
                lineTo(c.x - r * 0.12f, c.y - r * 2.25f)
                lineTo(c.x + r * 0.42f, c.y - r * 1.45f)
                lineTo(c.x + r * 0.12f, c.y - r * 1.55f)
                lineTo(c.x + r * 0.3f, c.y - r * 1.12f)
                close()
            }
            drawPath(tuft, Color(0xFFFFE14D))
            drawPath(tuft, Color(0xFF8A6A00), style = Stroke(1f * d))
            val rate = if (charging) 14f else 5f
            val tick = (t * rate).toInt()
            if ((tick * 2654435761L).toInt() ushr 29 < 3) {
                val a = (tick % 12) * 0.52f
                val p0 = c + Offset(kotlin.math.cos(a) * r * 1.1f, kotlin.math.sin(a) * r * 1.1f)
                val p1 = p0 + Offset(kotlin.math.cos(a) * r * 0.5f, kotlin.math.sin(a) * r * 0.5f)
                val mid = (p0 + p1) / 2f + Offset(r * 0.15f, -r * 0.1f)
                drawLine(Color(0xFF9FF0FF), p0, mid, strokeWidth = 1.4f * d, cap = StrokeCap.Round)
                drawLine(Color(0xFF9FF0FF), mid, p1, strokeWidth = 1.4f * d, cap = StrokeCap.Round)
            }
        }
        BuddySpecies.MERC -> {
            for (i in 0 until 3) {
                val a = t * 1.6f + i * 2.1f
                val p = c + Offset(kotlin.math.cos(a) * r * 1.5f, kotlin.math.sin(a) * r * 0.5f - r * 0.3f)
                drawCircle(Brush.radialGradient(listOf(m.light, m.mid, m.dark), center = p - Offset(1.2f * d, 1.2f * d), radius = 4f * d), radius = 2.8f * d, center = p)
            }
        }
        BuddySpecies.LIL_CROWN -> {
            val top = c.y - r * 1.65f
            val crown = Path().apply {
                moveTo(c.x - r * 0.55f, c.y - r * 1.02f)
                lineTo(c.x - r * 0.65f, top)
                lineTo(c.x - r * 0.25f, top + r * 0.32f)
                lineTo(c.x, top - r * 0.12f)
                lineTo(c.x + r * 0.25f, top + r * 0.32f)
                lineTo(c.x + r * 0.65f, top)
                lineTo(c.x + r * 0.55f, c.y - r * 1.02f)
                close()
            }
            drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFFFF4C2), Color(0xFFFFC94A), Color(0xFFB98222)), startY = top, endY = c.y - r))
            drawPath(crown, Color(0xFF7A4E12), style = Stroke(1f * d))
            drawCircle(Color(0xFFFF3D6E), radius = r * 0.09f, center = Offset(c.x, c.y - r * 1.2f))
        }
        BuddySpecies.BUBBS -> {
            val q = (t * 0.45f) % 1f
            val p = Offset(c.x + r * 0.9f + sin(q * 9f) * r * 0.2f, c.y - r * 1.2f - q * r * 2.5f)
            drawCircle(Color.White, radius = r * (0.12f + 0.1f * q), center = p, alpha = 0.8f * (1f - q), style = Stroke(1f * d))
        }
        BuddySpecies.LUNA -> {
            // Tonight's real moon floats beside her head (on her belly it read as a mouth).
            val mc = Offset(c.x + r * 0.95f, c.y - r * 1.05f + sin(t * 1.3f) * r * 0.08f)
            drawCircle(Color(0xFFB9C4FF).copy(alpha = 0.25f), radius = r * 0.48f, center = mc)
            drawMoonPhase(mc, r * 0.32f, moonPhase())
            for (i in 0 until 3) {
                val k = sin(t * 2f + i * 2f).coerceAtLeast(0f)
                drawCircle(Color.White, radius = (0.8f + k) * d, center = c + Offset((i - 1) * r * 0.7f, -r * (0.6f + 0.2f * i)), alpha = 0.4f + 0.6f * k)
            }
        }
        BuddySpecies.ROCK -> {
            clipPath(body) {
                for (i in 0 until 7) {
                    val p = c + Offset(((i * 37) % 17 - 8) / 8f * r * 0.8f, ((i * 53) % 13 - 6) / 6f * r * 0.7f)
                    drawCircle(Color.Black.copy(alpha = 0.25f), radius = r * 0.05f, center = p)
                }
            }
            // A sprout.
            val stem = Offset(c.x + r * 0.1f, c.y - r * 0.8f)
            drawLine(Color(0xFF3E9A3A), stem, stem + Offset(0f, -r * 0.55f), strokeWidth = 1.6f * d, cap = StrokeCap.Round)
            for (side in listOf(-1f, 1f)) {
                rotate(side * (35f + sin(t * 2f) * 6f), pivot = stem + Offset(0f, -r * 0.5f)) {
                    drawOval(Color(0xFF5CC85A), topLeft = stem + Offset(if (side > 0) 0f else -r * 0.45f, -r * 0.62f), size = Size(r * 0.45f, r * 0.22f))
                }
            }
        }
        BuddySpecies.KIT -> {
            for (side in listOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo(c.x + side * r * 0.25f, c.y - r * 1.05f)
                    lineTo(c.x + side * r * 0.75f, c.y - r * 1.75f)
                    lineTo(c.x + side * r * 0.9f, c.y - r * 0.75f)
                    close()
                }
                drawPath(ear, Color(0xFFFF8A3D))
                drawPath(ear, Color(0xFF7A3510), style = Stroke(1f * d, join = StrokeJoin.Round))
            }
            // White muzzle.
            drawOval(Color.White.copy(alpha = 0.9f), topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.05f), size = Size(r * 1.1f, r * 0.8f))
        }
        BuddySpecies.BOBA -> {
            // Pearls: one for every 10% of battery.
            clipPath(body) {
                val pearls = (look.battery / 10).coerceIn(0, 10)
                for (i in 0 until pearls) {
                    val row = i / 4
                    val col = i % 4
                    val p = Offset(c.x - r * 0.42f + col * r * 0.28f + (row % 2) * r * 0.14f, c.y + r * 0.78f - row * r * 0.26f + sin(t * 2f + i) * r * 0.03f)
                    drawCircle(Color(0xFF2A1A12), radius = r * 0.13f, center = p)
                    drawCircle(Color.White.copy(alpha = 0.5f), radius = r * 0.04f, center = p - Offset(r * 0.04f, r * 0.04f))
                }
            }
            // Lid and straw.
            drawOval(Color.White.copy(alpha = 0.7f), topLeft = Offset(c.x - r * 0.95f, c.y - r * 1.38f), size = Size(r * 1.9f, r * 0.3f))
            drawLine(Color(0xFFFF6EC7), Offset(c.x + r * 0.25f, c.y - r * 1.25f), Offset(c.x + r * 0.55f, c.y - r * 2.3f), strokeWidth = 3.2f * d, cap = StrokeCap.Round)
        }
        BuddySpecies.BENNY -> {
            // A breaker panel: door seam, and a switch that trips when you poke him.
            drawLine(Color.Black.copy(alpha = 0.35f), Offset(c.x - r * 0.95f, c.y - r * 0.55f), Offset(c.x + r * 0.95f, c.y - r * 0.55f), strokeWidth = 0.8f * d)
            val sw = androidx.compose.ui.geometry.Rect(c.x - r * 0.22f, c.y + r * 0.05f, c.x + r * 0.22f, c.y + r * 0.75f)
            drawRoundRect(Color(0xFF2B2F36), topLeft = sw.topLeft, size = sw.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.06f))
            val tripped = s.happy > 0f
            val hy = if (tripped) sw.top + sw.height * 0.62f else sw.top + sw.height * 0.1f
            drawRoundRect(Color(0xFFDDE2E9), topLeft = Offset(sw.left + r * 0.05f, hy), size = Size(sw.width - r * 0.1f, sw.height * 0.28f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.05f))
            val led = if (charging) Color(0xFF5CFF8A) else if (tripped) Color(0xFFFF4A3D) else Color(0xFF5CFF8A).copy(alpha = 0.35f)
            drawCircle(led, radius = r * 0.08f, center = Offset(c.x + r * 0.6f, c.y + r * 0.6f))
            drawCircle(led, radius = r * 0.2f, center = Offset(c.x + r * 0.6f, c.y + r * 0.6f), alpha = 0.25f)
        }
        BuddySpecies.NIGHT_BUNNY -> {
            // A pink bow on the upright ear and a tiny skull clip.
            val bow = Offset(c.x - r * 0.42f, c.y - r * 1.05f)
            val l = Path().apply { moveTo(bow.x, bow.y); lineTo(bow.x - r * 0.35f, bow.y - r * 0.2f); lineTo(bow.x - r * 0.35f, bow.y + r * 0.2f); close() }
            val rr = Path().apply { moveTo(bow.x, bow.y); lineTo(bow.x + r * 0.35f, bow.y - r * 0.2f); lineTo(bow.x + r * 0.35f, bow.y + r * 0.2f); close() }
            drawPath(l, Color(0xFFFF5FA8))
            drawPath(rr, Color(0xFFFF5FA8))
            drawCircle(Color(0xFFFF8FC4), radius = r * 0.09f, center = bow)
            val skull = Offset(c.x + r * 0.55f, c.y - r * 0.75f)
            drawCircle(Color.White, radius = r * 0.13f, center = skull)
            drawCircle(Color(0xFF1A0A14), radius = r * 0.035f, center = skull + Offset(-r * 0.05f, 0f))
            drawCircle(Color(0xFF1A0A14), radius = r * 0.035f, center = skull + Offset(r * 0.05f, 0f))
        }
        else -> Unit
    }
}

/** 0 = new moon, 0.5 = full, from the mean synodic month since a known new moon. */
internal fun moonPhase(now: Long = System.currentTimeMillis()): Float {
    val knownNewMoon = 947_182_440_000L // 2000-01-06 18:14 UTC
    val days = (now - knownNewMoon) / 86_400_000.0
    val synodic = 29.530588853
    return (((days % synodic) + synodic) % synodic / synodic).toFloat()
}

internal fun DrawScope.drawMoonPhase(c: Offset, r: Float, phase: Float) {
    drawCircle(Color(0xFF14163A), radius = r, center = c)
    val k = kotlin.math.cos(phase * 2f * PI.toFloat())
    val waxing = phase < 0.5f
    val lit = Path().apply {
        val circle = androidx.compose.ui.geometry.Rect(c, r)
        val ex = r * abs(k)
        val ellipse = androidx.compose.ui.geometry.Rect(c.x - ex, c.y - r, c.x + ex, c.y + r)
        moveTo(c.x, c.y - r)
        arcTo(circle, -90f, 180f, false)
        // Back to the top along the terminator.
        arcTo(ellipse, 90f, if (k > 0f) -180f else 180f, false)
        close()
    }
    scale(if (waxing) 1f else -1f, 1f, pivot = c) {
        drawPath(lit, Color(0xFFFFF4D6))
    }
    drawCircle(Color(0xFFB9C4FF), radius = r, center = c, style = Stroke(0.8f * density))
}

private fun lighten(c: Color, f: Float) = Color(c.red + (1f - c.red) * f, c.green + (1f - c.green) * f, c.blue + (1f - c.blue) * f, c.alpha)
private fun darken(c: Color, f: Float) = Color(c.red * (1f - f), c.green * (1f - f), c.blue * (1f - f), c.alpha)

private fun DrawScope.drawFace(s: BuddyState, d: Float, r: Float, t: Float, napping: Boolean, Ink: Color = InkDefault, pixel: Boolean = false) {
    val eyeDx = r * 0.4f
    val eyeY = -r * 0.08f
    if (pixel && !napping) {
        // Square pixel eyes and a stepped smile.
        val px = r * 0.16f
        for (side in listOf(-1f, 1f)) {
            val open = if (s.blink > 0f) 0.3f else 1f
            drawRect(Ink, topLeft = Offset(side * eyeDx - px / 2f, eyeY - px * open), size = Size(px, px * 2f * open))
        }
        drawRect(Ink, topLeft = Offset(-px * 1.5f, r * 0.2f), size = Size(px, px * 0.8f))
        drawRect(Ink, topLeft = Offset(-px * 0.5f, r * 0.28f), size = Size(px, px * 0.8f))
        drawRect(Ink, topLeft = Offset(px * 0.5f, r * 0.2f), size = Size(px, px * 0.8f))
        return
    }
    when {
        napping -> {
            // Closed, content eyes.
            for (side in listOf(-1f, 1f)) {
                drawArc(
                    Ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.16f),
                    size = Size(r * 0.3f, r * 0.24f),
                    style = Stroke(1.8f * d, cap = StrokeCap.Round),
                )
            }
        }
        s.happy > 0f && s.mode != Mode.HELD -> {
            // ^ ^
            for (side in listOf(-1f, 1f)) {
                drawArc(
                    Ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.08f),
                    size = Size(r * 0.3f, r * 0.26f),
                    style = Stroke(2f * d, cap = StrokeCap.Round),
                )
            }
        }
        else -> {
            val wide = if (s.mode == Mode.HELD || s.mode == Mode.AIR) 1.25f else 1f
            val open = if (s.blink > 0f) 0.12f else 1f
            for (side in listOf(-1f, 1f)) {
                val ec = Offset(side * eyeDx, eyeY)
                val rx = r * 0.15f * wide
                val ry = r * 0.22f * wide * open
                drawOval(Ink, topLeft = Offset(ec.x - rx, ec.y - ry), size = Size(rx * 2f, ry * 2f))
                if (open > 0.5f) {
                    drawCircle(Color.White, radius = rx * 0.42f, center = Offset(ec.x + rx * 0.3f, ec.y - ry * 0.4f))
                }
            }
        }
    }
    // Blush.
    for (side in listOf(-1f, 1f)) {
        drawOval(
            Color(0xFFFF7AB6).copy(alpha = 0.32f),
            topLeft = Offset(side * r * 0.62f - r * 0.13f, r * 0.12f),
            size = Size(r * 0.26f, r * 0.13f),
        )
    }
    // Mouth.
    if (s.mode == Mode.HELD || (s.mode == Mode.AIR && s.happy <= 0f)) {
        drawOval(Ink, topLeft = Offset(-r * 0.09f, r * 0.14f), size = Size(r * 0.18f, r * 0.2f + 0.02f * r * sin(t * 20f)))
    } else if (!napping) {
        drawArc(
            Ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(-r * 0.15f, r * 0.02f),
            size = Size(r * 0.3f, r * 0.22f),
            style = Stroke(1.7f * d, cap = StrokeCap.Round),
        )
    }
}

/** Little music notes floating up and drifting while the buddy dances. */
private fun DrawScope.drawNotes(t: Float, from: Offset, d: Float) {
    repeat(2) { i ->
        val q = ((t * 0.5f + i * 0.5f) % 1f)
        val at = Offset(from.x + sin(q * 7f + i * 2f) * 8f * d + i * 6f * d, from.y - q * 34f * d)
        val alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
        val c = Color.White.copy(alpha = alpha)
        drawOval(c, topLeft = Offset(at.x - 3.2f * d, at.y - 2.2f * d), size = Size(4.4f * d, 3.4f * d))
        drawLine(c, Offset(at.x + 1f * d, at.y - 1f * d), Offset(at.x + 1f * d, at.y - 9f * d), strokeWidth = 1.3f * d)
        drawLine(c, Offset(at.x + 1f * d, at.y - 9f * d), Offset(at.x + 4.5f * d, at.y - 6.5f * d), strokeWidth = 1.3f * d)
    }
}

internal fun DrawScope.drawZzz(t: Float, from: Offset, d: Float) {
    repeat(3) { i ->
        val q = ((t * 0.4f + i / 3f) % 1f)
        val sizePx = (4.5f + q * 5f) * d
        val at = Offset(from.x + q * 22f * d + sin(q * 6f + i) * 3f * d, from.y - q * 40f * d)
        val alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f) * 0.9f
        val z = Path().apply {
            moveTo(at.x, at.y)
            lineTo(at.x + sizePx, at.y)
            lineTo(at.x, at.y + sizePx)
            lineTo(at.x + sizePx, at.y + sizePx)
        }
        drawPath(z, Color.White.copy(alpha = alpha), style = Stroke(1.6f * d, cap = StrokeCap.Round))
    }
}

/** Charging: a bead of chrome runs down Drip's side and splats on the dock. */
private fun DrawScope.drawChargeDrip(t: Float, feet: Offset, rx: Float, ry: Float, m: ChromeMaterial, d: Float) {
    val q = (t % 1.9f) / 1.9f
    val side = if (((t / 1.9f).toInt() % 2) == 0) 1f else -1f
    if (q < 0.75f) {
        val k = q / 0.75f
        // From the shoulder, round the belly, down to the dock.
        val angle = (-0.35f + k * 1.9f) // radians below the equator
        val x = feet.x + side * (rx * 1.04f) * kotlin.math.cos(angle * 0.8f).coerceAtLeast(0.25f)
        val y = feet.y - ry + ry * sin(angle.coerceAtMost(PI.toFloat() / 2f))
        val rr = 2.3f * d * (0.7f + k * 0.5f)
        drawCircle(
            Brush.radialGradient(listOf(m.light, m.mid, m.dark), center = Offset(x - rr * 0.3f, y - rr * 0.3f), radius = rr * 1.4f),
            radius = rr,
            center = Offset(x, y),
        )
    } else {
        val k = (q - 0.75f) / 0.25f
        val x = feet.x + side * rx * 1.05f
        drawOval(
            m.mid.copy(alpha = 1f - k),
            topLeft = Offset(x - (3f + 6f * k) * d, feet.y - 1.5f * d),
            size = Size((6f + 12f * k) * d, 3f * d),
        )
    }
}
