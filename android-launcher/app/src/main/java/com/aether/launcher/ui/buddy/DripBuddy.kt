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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
                .drawBehind {
                    val t = time.value
                    if (state.x.isNaN()) return@drawBehind
                    drawBuddy(state, currentMaterial, t, tilt.value, accent(), currentSleepy() && state.awake <= 0f, charging())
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
                .semantics { contentDescription = "Drip, your buddy" }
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

private fun DrawScope.drawBuddy(
    s: BuddyState,
    m: ChromeMaterial,
    t: Float,
    tilt: Offset,
    accent: Color,
    napping: Boolean,
    charging: Boolean,
) {
    val d = density
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val r = 17f * d
    val breathe = if (napping) 0.035f * sin(t * 1.6f) else 0.02f * sin(t * 2.6f)
    val sq = s.squash + breathe
    val sx = 1f + sq * 0.55f + s.melt * 1.05f
    val sy = (1f - sq * 0.6f - s.melt * 0.74f).coerceAtLeast(0.2f)
    // Ground shadow on the dock: smaller and fainter the higher Drip is.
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

    rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
        scale(sx, sy, pivot = Offset(cx, h)) {
            val c = Offset(cx, h - r)
            val sway = sin(t * 1.7f) * r * 0.16f - s.facing * (if (s.mode == Mode.HOP) r * 0.12f else 0f)
            val tip = Offset(cx + sway, h - r * 3.05f)
            val body = Path().apply {
                moveTo(tip.x, tip.y)
                cubicTo(tip.x + r * 0.22f, tip.y + r * 0.95f, c.x + r, c.y - r * 0.95f, c.x + r, c.y)
                cubicTo(c.x + r, c.y + r * 0.6f, c.x + r * 0.6f, c.y + r, c.x, c.y + r)
                cubicTo(c.x - r * 0.6f, c.y + r, c.x - r, c.y + r * 0.6f, c.x - r, c.y)
                cubicTo(c.x - r, c.y - r * 0.95f, tip.x - r * 0.22f, tip.y + r * 0.95f, tip.x, tip.y)
                close()
            }
            // A soft halo in the rim color, then the chrome itself.
            val rim = m.rim ?: accent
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
                    tileMode = androidx.compose.ui.graphics.TileMode.Mirror,
                ),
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
    }

    // The face rides on the squashed body but keeps its own proportions.
    val faceY = h - (r * 1.08f) * sy
    val faceX = cx + s.look * r * 0.22f
    val fs = sqrt(sx * sy).coerceIn(0.7f, 1.15f)
    rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
        translate(faceX, faceY) {
            drawFace(s, d * fs, r * fs, t, napping)
        }
    }

    if (napping) drawZzz(t, Offset(cx + r * 0.8f, h - r * 2.6f * sy), d)
    if (charging && !napping) drawChargeDrip(t, Offset(cx, h), r * sx, r * sy, m, d)
}

private fun DrawScope.drawFace(s: BuddyState, d: Float, r: Float, t: Float, napping: Boolean) {
    val eyeDx = r * 0.4f
    val eyeY = -r * 0.08f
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

private fun DrawScope.drawZzz(t: Float, from: Offset, d: Float) {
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
