package com.aether.launcher.ui.buddy

import android.os.Build
import android.os.SystemClock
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.aether.launcher.data.Activity
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Freedom
import com.aether.launcher.data.Motion
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.TouchFx
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import com.aether.launcher.ui.theme.clampTo

private val BoxW = 56.dp
private val BoxH = 64.dp
private val HitW = 46.dp
/** How far the finger slides after the ring opens before letting go gives a command. */
internal const val SLIDE_DP = 14f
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

    internal val random = Dice.roll()

    // Buddy life.
    /** What it's doing by choice, how long it's been at it and how long it has left. */
    internal var activity: Activity? = null
    internal var activityT = 0f
    internal var activityLeft = 0f
    /** Something the house panel or a moment asked for; used at the next decision. */
    internal var forced: Activity? = null
    internal var partner: BuddyState? = null
    internal var arrived = false
    internal var jumped = false
    internal var anchorX = 0f
    /** The platform it's standing on, or null for the dock. */
    internal var perch: String? = null
    internal var say: String? = null
    internal var sayLeft = 0f
    internal var backpack = 0f
    internal var napping = false
    internal var grabbed = false

    // Alive: gaze, faces, emotes, fidgets, petting, moods.
    /** Up/down gaze, -1 (up) to 1 (down). [look] is left/right. */
    internal var lookY = 0f
    internal var face: Face? = null
    internal var faceLeft = 0f
    internal var emote: Emote? = null
    internal var emoteLeft = 0f
    internal var emoteTotal = 1f
    internal var fidget: Fidget? = null
    internal var fidgetT = 0f
    internal var fidgetIn = 3f + random.nextFloat() * 3f
    internal var petting = false
    internal var petLean = 0f
    internal var pets = 0
    internal var giggle = 0f
    internal var pokeStreak = 0
    internal var pokeWindow = 0f
    internal var curious = 0f
    /** Its own offset into the sway, so a crew never sways in lockstep. */
    internal val phase = random.nextFloat() * 6.28f
    internal var noticeAt = Offset.Unspecified
    internal var greetPending = false

    // Commands, from the ring or the Buddy House. See Orders.kt.
    internal var order: Order? = null
    internal var orderT = 0f
    internal var orderLeft = 0f
    /** Told, not started yet: it starts once it's standing. */
    internal var orderFresh = false
    internal var trick: Trick? = null
    internal var trickStep = 0
    /** How far it has turned rolling, in degrees, and where the roll ends. */
    internal var roll = 0f
    internal var rollTo = 0f
    /** How far a spin in the air goes before it stops: one turn, or two for a double flip. */
    internal var spinGoal = 360f
    /** The command ring while it's up: where it hangs (over the head, in layer pixels). */
    internal var ring by mutableStateOf<Offset?>(null)
    /** The ring bubble under the finger while it's still down, or -1. */
    internal var ringPick by mutableIntStateOf(-1)

    /** Something happened at [rootPoint] (a notification came in, say): it looks over with a start. */
    fun notice(rootPoint: Offset) {
        noticeAt = rootPoint
    }

    /** You came back after a while: a wave hello. */
    fun greet() {
        greetPending = true
    }

    /** One stroke of a pet. */
    internal fun petStroke() {
        pets++
        squashV += 2.5f
        awake = 10f
        if (pets >= 2) pop(Emote.HEARTS, 1.6f)
    }
    /** The shared animation clock as last seen, for moments started from a decision. */
    internal var clock = 0f

    /**
     * A finger just landed on it: it stops where it is, so whatever the touch turns out to be
     * (a tap, a pet, a hold for the ring) happens to the buddy under the finger. A hop in
     * progress lands on the spot, a puddle stops sliding, a jump falls straight down.
     */
    internal fun touched() {
        stopActivity()
        when (mode) {
            Mode.HOP -> {
                fromX = x
                legTo = x
                toX = x
                hopsLeft = 1
            }
            Mode.MELT -> {
                fromX = x
                toX = x
            }
            Mode.AIR -> vx = 0f
            Mode.IDLE, Mode.HELD -> Unit
        }
    }

    /** Held, or waiting with the command ring up: commands and free will hold off meanwhile. */
    internal val waiting: Boolean get() = grabbed || ring != null

    internal fun stopActivity() {
        activity = null
        partner?.let { p -> if (p.partner === this) { p.partner = null; p.activity = null } }
        partner = null
    }

    /** A shockwave or the Home button: a startled little hop. */
    fun startle() {
        if (mode == Mode.IDLE || mode == Mode.HOP || mode == Mode.MELT) {
            stopActivity()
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
        perch = null
        ring = null
        ringPick = -1
        dismissOrder()
        stopActivity()
        mode = Mode.IDLE
        melt = 0f
        spin = 0f
        spinV = 0f
    }
}

@Composable
fun rememberBuddyState() = remember { BuddyState() }

@Composable
internal fun DripBuddy(
    state: BuddyState,
    dock: () -> LayoutCoordinates?,
    sleepy: () -> Boolean,
    charging: () -> Boolean,
    accent: () -> Color,
    modifier: Modifier = Modifier,
    /** Species, style and the phone signals it shows; activity is filled in from the state. */
    look: () -> BuddyLook = { BuddyLook() },
    /** Music is playing: the buddy bobs and sways to the beat, with notes floating up. */
    dancing: () -> Boolean = { false },
    /** 0..1, jumps to 1 on each real beat when beat sync is on; null dances at a steady tempo. */
    beat: (() -> Float)? = null,
    life: BuddyLife? = null,
    index: Int = 0,
    platforms: BuddyPlatforms? = null,
    freedom: () -> Freedom = { Freedom.FREE_ROAM },
    /** Press and hold, then let go without moving: open the Buddy House. */
    onOpenHouse: () -> Unit = {},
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
    val currentLook by rememberUpdatedState(look)
    val currentFreedom by rememberUpdatedState(freedom)
    val currentHouse by rememberUpdatedState(onOpenHouse)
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

    /** A command from the ring: the house opens, anything else the buddy does. */
    fun give(order: Order) {
        // CONFIRM is Android 11+; before that, a key tap.
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
        if (order == Order.HOUSE) {
            currentHouse()
        } else {
            state.command(order)
            life?.takeIf { it.enabled }?.commanded(index)
        }
    }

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
        val plats = ArrayList<Pair<String, Rect>>()
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                state.clock = time.value
                val layerCoords = layer[0]
                val dockCoords = dock()
                if (dt > 0f && layerCoords != null && layerCoords.isAttached && dockCoords != null && dockCoords.isAttached) {
                    val bounds = layerCoords.localBoundingBoxOf(dockCoords, clipBounds = false)
                    plats.clear()
                    platforms?.coords?.forEach { (key, c) ->
                        if (c.isAttached) {
                            val r = layerCoords.localBoundingBoxOf(c, clipBounds = false)
                            // Only wide things on screen, well above the dock and below the status bar.
                            if (r.width > 90f * d && r.top > 80f * d && r.top < bounds.top - 90f * d && r.left > -10f * d && r.right < layerCoords.size.width + 10f * d) plats.add(key to r)
                        }
                    }
                    val sp = specOf(currentLook().species)
                    step(
                        s = state,
                        dt = dt,
                        d = d,
                        dockGround = bounds.top + 3f * d,
                        dockMin = bounds.left + 34f * d,
                        dockMax = bounds.right - 34f * d,
                        width = layerCoords.size.width.toFloat(),
                        sleepy = currentSleepy() || currentFreedom() == Freedom.ASLEEP,
                        reducedMotion = reducedMotion,
                        pokes = fx.pokes,
                        lastPoke = fx.lastPoke.takeIf { it.isSpecified }?.let { layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it) },
                        summon = state.summonAt.takeIf { it.isSpecified }?.let {
                            state.summonAt = Offset.Unspecified
                            layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it)
                        },
                        finger = fx.finger.takeIf { it.isSpecified }?.let { layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it) },
                        notice = state.noticeAt.takeIf { it.isSpecified }?.let {
                            state.noticeAt = Offset.Unspecified
                            layerCoords.localPositionOf(layerCoords.findRootCoordinates(), it)
                        },
                        onLand = { impact ->
                            if (impact > 650f * d) splash((impact / (1500f * d)).coerceIn(0.5f, 1.3f))
                            if (impact > 1100f * d) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        plats = plats,
                        spec = sp,
                        life = life?.takeIf { it.enabled },
                        index = index,
                        freedom = currentFreedom(),
                    )
                }
            }
        }
    }

    Box(modifier.fillMaxSize().onPlaced { layer[0] = it }) {
        // What you see: the whole buddy, which never takes touches.
        Spacer(
            Modifier
                .offset {
                    // Read the clock so placement follows the physics every frame.
                    time.value
                    if (state.x.isNaN()) IntOffset(-10_000, -10_000)
                    else IntOffset((state.x - boxW / 2f).roundSafe(), (state.y - boxH).roundSafe())
                }
                .size(BoxW, BoxH)
                .graphicsLayer {
                    val t = time.value
                    val a = state.activity
                    transformOrigin = if (pivotsAtMiddle(state)) TransformOrigin(0.5f, 0.7f) else TransformOrigin(0.5f, 1f)
                    val ordered = if (reducedMotion || state.mode != Mode.IDLE) null else orderPose(state, t, tilt.value.x)
                    if (reducedMotion || state.mode != Mode.IDLE) {
                        translationX = 0f; translationY = 0f; rotationZ = 0f; scaleX = 1f; scaleY = 1f
                    } else if (ordered != null) {
                        val r = 17f * d
                        translationX = ordered.dx * r
                        translationY = ordered.dy * r
                        rotationZ = ordered.rot
                        scaleX = ordered.sx
                        scaleY = ordered.sy
                    } else if (dancing() && (a == null || a.vibe == com.aether.launcher.data.Vibe.MUSIC)) {
                        // Dance: on the real beat when beat sync hears one, else about 118 bpm.
                        val pulse = beat?.invoke()
                        val bounce = pulse ?: abs(sin(((t * 1.97f) % 1f) * PI.toFloat()))
                        translationY = -bounce * 7f * d
                        rotationZ = sin(t * 1.97f * PI.toFloat()) * 9f
                        translationX = 0f; scaleX = 1f; scaleY = 1f
                    } else if (a != null) {
                        val pose = poseFor(a.motion, t)
                        val r = 17f * d
                        translationX = pose.dx * r
                        translationY = pose.dy * r
                        rotationZ = pose.rot
                        scaleX = pose.sx
                        scaleY = pose.sy
                    } else {
                        // Alive at rest: breathing, swaying, leaning with the phone, fidgeting, being petted.
                        val pose = alivePose(state, t, tilt.value.x)
                        val r = 17f * d
                        translationX = pose.dx * r
                        translationY = pose.dy * r
                        rotationZ = pose.rot
                        scaleX = pose.sx
                        scaleY = pose.sy
                    }
                }
                .drawBehind {
                    val t = time.value
                    if (state.x.isNaN()) return@drawBehind
                    if ((dancing() || state.order == Order.DANCE || state.fidget == Fidget.HUM) && !reducedMotion) drawNotes(t, Offset(size.width * 0.72f, size.height * 0.3f), d)
                    val base = currentLook()
                    val a = state.activity
                    val napping = (currentSleepy() || currentFreedom() == Freedom.ASLEEP) && state.awake <= 0f && state.order == null ||
                        (state.mode == Mode.IDLE && (a == Activity.NAP || a == Activity.NAP_PILE) && state.arrived) ||
                        (state.order == Order.NAP && state.mode == Mode.IDLE && !state.orderFresh)
                    state.napping = napping
                    if (state.backpack > 0f) drawBackpack(Offset(size.width / 2f, size.height - 17f * d), 17f * d, state.facing)
                    drawBuddy(
                        state, currentMaterial, t, tilt.value, accent(), napping, charging(),
                        if (a != null && state.arrived) base.copy(activity = a, activityT = state.activityT) else base,
                    )
                },
        )
        // What you can grab: just the round body, so a tall buddy never covers an app.
        Box(
            Modifier
                .offset {
                    time.value
                    if (state.x.isNaN()) IntOffset(-10_000, -10_000)
                    else IntOffset((state.x - hitW / 2f).roundSafe(), (state.y - hitH).roundSafe())
                }
                .size(HitW, HitH)
                .semantics { contentDescription = "${currentLook().species.label}, your buddy. Hold for commands and the Buddy House" }
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        state.touched()
                        state.grabbed = true
                        val tracker = VelocityTracker()
                        var travelled = Offset.Zero
                        tracker.addPosition(down.uptimeMillis, travelled)
                        var held = false
                        var lifted = false
                        // Rubbing back and forth (instead of dragging away) is petting.
                        var petting = false
                        var rubDir = 0f
                        var rubFrom = 0f
                        var strokes = 0
                        val rubMax = 56f * d
                        val slop = viewConfiguration.touchSlop
                        // How far the finger has swung side to side, so a rub never reads as holding still.
                        var swingMin = 0f
                        var swingMax = 0f
                        // Where the hit box sat when the ring opened, to turn touches into layer pixels.
                        var origin = Offset.Zero
                        var spots: List<Offset> = emptyList()
                        // Where the finger was when the ring opened. Near a screen edge a bubble can open
                        // right under it, so letting go only gives a command after a real slide.
                        var liftedAt = Offset.Zero
                        var slid = false
                        // The finger in layer pixels, which stays put while the buddy may still be landing under it.
                        fun inLayer(p: Offset) = Offset(state.x - hitW / 2f, state.y - hitH) + p
                        var finger = inLayer(down.position)
                        val pressedAt = SystemClock.uptimeMillis()
                        fun still() = travelled.getDistance() <= slop && swingMax - swingMin < 6f * d
                        fun lift() {
                            // Held still: it lifts a little and the command ring fans out over it.
                            lifted = true
                            state.stopActivity()
                            state.dismissOrder()
                            state.mode = Mode.HELD
                            state.grabbed = true
                            state.melt = 0f
                            state.awake = 10f
                            state.squashV -= 5f
                            val anchor = Offset(state.x, state.y - 40f * d)
                            origin = Offset(state.x - hitW / 2f, state.y - hitH)
                            spots = ringSpots(anchor, layer[0]?.size?.width?.toFloat() ?: 0f, d)
                            liftedAt = finger
                            slid = false
                            state.ringPick = -1
                            state.ring = anchor
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        try {
                            while (true) {
                                // A finger held perfectly still may send nothing at all, so the hold is timed
                                // too, not only noticed on the next move.
                                val waiting = !held && !lifted && !petting && still()
                                val left = 450L - (SystemClock.uptimeMillis() - pressedAt)
                                val event = if (waiting && left > 0L) withTimeoutOrNull(left + 10L) { awaitPointerEvent() } else awaitPointerEvent()
                                if (event == null) {
                                    if (still()) lift()
                                    continue
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed && change.isConsumed) {
                                    // The system took the touch away (a navigation swipe, a call coming in):
                                    // Compose ends it with a release that is already consumed. That's no tap,
                                    // throw or command, so nothing is given; the ring closes and it's let go.
                                    if (lifted) state.ring = null
                                    break
                                }
                                val delta = change.positionChange()
                                if (!lifted) finger = inLayer(change.position)
                                change.consume()
                                travelled += delta
                                tracker.addPosition(change.uptimeMillis, travelled)
                                swingMin = minOf(swingMin, travelled.x)
                                swingMax = maxOf(swingMax, travelled.x)
                                if (!held && !lifted && !petting && still() && change.uptimeMillis - down.uptimeMillis > 450L) lift()
                                if (lifted) {
                                    // Sliding onto a command picks it; let go to give it.
                                    val at = origin + change.position
                                    if ((at - liftedAt).getDistance() > SLIDE_DP * d) slid = true
                                    val pick = if (slid) ringPickAt(at, spots, d) else -1
                                    if (pick != state.ringPick) {
                                        state.ringPick = pick
                                        if (pick >= 0) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    if (!change.pressed) {
                                        state.grabbed = false
                                        state.mode = Mode.AIR
                                        state.vx = 0f
                                        state.vy = 0f
                                        val pick2 = state.ringPick
                                        state.ringPick = -1
                                        if (pick2 >= 0) {
                                            state.ring = null
                                            give(RingOrders[pick2])
                                        } else if (travelled.getDistance() > 40f * d) {
                                            // Let go somewhere else: never mind.
                                            state.ring = null
                                        }
                                        // Let go in place: the ring stays up for a tap.
                                        break
                                    }
                                    continue
                                }
                                // Sideways and short so far: maybe the start of a pet. A rub swings back and forth
                                // around where the finger landed, so it can stay inside the touch slop the whole time.
                                val rubbing = abs(travelled.x) < rubMax && abs(travelled.y) < 28f * d &&
                                    (travelled.getDistance() <= slop || abs(travelled.x) > abs(travelled.y) * 1.3f)
                                if (!held && !petting && !lifted && rubbing) {
                                    val dir = if (abs(delta.x) > 0.5f) sign(delta.x) else 0f
                                    if (dir != 0f && dir != rubDir) {
                                        // Where the finger turned around, and how far it went since the last turn.
                                        val turn = travelled.x - delta.x
                                        if (rubDir != 0f && abs(turn - rubFrom) > 6f * d) {
                                            petting = true
                                            state.stopActivity()
                                            state.petting = true
                                            state.fidget = null
                                            state.pets = 0
                                            state.petStroke()
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        rubDir = dir
                                        rubFrom = turn
                                    }
                                } else if (petting) {
                                    val dir = if (abs(delta.x) > 0.5f) sign(delta.x) else 0f
                                    state.petLean = (travelled.x / (40f * d)).coerceIn(-1f, 1f)
                                    val turn = travelled.x - delta.x
                                    if (dir != 0f && dir != rubDir && abs(turn - rubFrom) > 10f * d) {
                                        rubDir = dir
                                        rubFrom = turn
                                        strokes++
                                        state.petStroke()
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (strokes % 3 == 0) life?.petted(index)
                                    }
                                } else if (!held && travelled.getDistance() > slop) {
                                    // Moved: picked up.
                                    held = true
                                    state.pull(Face.SURPRISED, 0.6f)
                                    state.stopActivity()
                                    state.mode = Mode.HELD
                                    state.grabbed = true
                                    state.perch = null
                                    state.melt = 0f
                                    state.awake = 10f
                                    if (!lifted) {
                                        state.squashV -= 5f
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    }
                                }
                                if (held) {
                                    state.x += delta.x
                                    state.y += delta.y
                                    state.vx = 0f
                                    state.vy = 0f
                                    if (abs(delta.x) > 0.5f) state.facing = sign(delta.x)
                                }
                                if (!change.pressed) {
                                    state.grabbed = false
                                    if (petting) {
                                        state.petting = false
                                        state.petLean = 0f
                                        state.happy = 1.2f
                                        if (state.pets >= 4) {
                                            state.pop(Emote.HEARTS, 1.8f)
                                            state.say = listOf("purr~", "hehe~", "more pets pls", "best human")[state.random.nextInt(4)]
                                            state.sayLeft = 1.8f
                                        }
                                    } else if (held) {
                                        val v = tracker.calculateVelocity()
                                        val max = 5200f * d
                                        state.vx = v.x.coerceIn(-max, max)
                                        state.vy = v.y.coerceIn(-max, max)
                                        state.mode = Mode.AIR
                                        state.spinV = state.vx * 0.12f / d
                                        if (hypot(state.vx, state.vy) > 2600f * d) state.pop(Emote.SWEAT, 1.2f)
                                    } else {
                                        tap(state, d, (down.position.y / hitH).coerceIn(0f, 1f))
                                        life?.tapped(index)
                                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
                                    break
                                }
                            }
                        } finally {
                            // However the touch ended (let go, taken away by the system, or the handler
                            // reset mid-touch), let go: a buddy is never left hanging in the air, and a
                            // command it was given still starts once it lands.
                            state.grabbed = false
                            state.petting = false
                            state.petLean = 0f
                            state.ringPick = -1
                            if (state.mode == Mode.HELD) {
                                state.mode = Mode.AIR
                                state.vx = 0f
                                state.vy = 0f
                            }
                        }
                    }
                },
        )
        // The command ring, over everything else in the layer while it's up.
        state.ring?.let { anchor ->
            CommandRing(
                anchor = anchor,
                width = layer[0]?.size?.width?.toFloat() ?: 0f,
                pick = state.ringPick,
                accent = accent(),
                onPick = { o ->
                    state.ring = null
                    give(o)
                },
                onDismiss = { state.ring = null },
            )
        }
        // Speech bubbles ride above everything else in the layer.
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                time.value
                val text = state.say
                if (text != null && state.sayLeft > 0f && !state.x.isNaN()) drawSpeech(text, Offset(state.x, state.y - 58f * d), state.sayLeft)
                val e = state.emote
                if (e != null && state.emoteLeft > 0f && !state.x.isNaN() && !reducedMotion) {
                    drawEmote(e, state.emoteLeft, state.emoteTotal, time.value, Offset(state.x, state.y - 50f * d), d)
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
    stage: Int = 1,
    fit: Fit? = null,
    shiny: Boolean = false,
    activity: Activity? = null,
) {
    val time = LocalAnimTime.current
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val state = remember { BuddyState().apply { x = 0f } }
    androidx.compose.foundation.Canvas(modifier.size(BoxW, BoxH)) {
        drawBuddy(
            state, material, time.value, Offset.Zero, material.rim ?: Color(0xFF5CFFD0), napping = false, charging = false,
            look = BuddyLook(species, art, unread, batteryPercent, stage = stage, fit = fit, shiny = shiny, activity = activity, activityT = time.value % 20f),
        )
    }
}

internal fun tap(s: BuddyState, d: Float, hitY: Float = 0.6f) {
    s.stopActivity()
    s.fidget = null
    s.ring = null
    if (s.order != null) {
        // A tap calls off a command: up it gets.
        val was = s.order
        s.dismissOrder()
        if (was == Order.NAP) s.pull(Face.SURPRISED, 0.7f)
    }
    s.pokeStreak++
    s.pokeWindow = 3.5f
    s.awake = 10f
    if (s.pokeStreak >= 8) {
        // Enough already: a huff, and it turns its back on you for a moment.
        s.pull(Face.GRUMPY, 2.8f)
        s.pop(Emote.ANGER, 2.2f)
        s.facing = -s.facing
        s.squashV += 5f
        if (s.pokeStreak == 8) {
            s.say = listOf("hey!", "hmph.", "rude", "stop it >:(")[s.random.nextInt(4)]
            s.sayLeft = 1.6f
        }
        return
    }
    if (hitY < 0.3f && s.mode == Mode.IDLE) {
        // A bonk on the head: squished flat, eyes wide.
        s.squashV += 11f
        s.pull(Face.SURPRISED, 0.7f)
        s.pop(Emote.STARS, 0.8f)
        return
    }
    if (s.pokeStreak >= 4) {
        // Tickles.
        s.giggle = 1.2f
        s.pull(Face.GIGGLE, 1.3f)
    }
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

/** A leap whose arc comes down on ([tx], [ty]). */
private fun leap(s: BuddyState, tx: Float, ty: Float, d: Float) {
    val g = 2600f * d
    val apex = minOf(s.y, ty) - 46f * d
    val up = sqrt(2f * g * (s.y - apex))
    val total = up / g + sqrt(2f * (ty - apex) / g)
    s.stopActivity()
    s.mode = Mode.AIR
    s.melt = 0f
    s.vy = -up
    // A little extra to make up for air drag.
    s.vx = (tx - s.x) / total * 1.1f
    s.facing = if (tx >= s.x) 1f else -1f
    s.squashV += 5f
}

private fun step(
    s: BuddyState,
    dt: Float,
    d: Float,
    dockGround: Float,
    dockMin: Float,
    dockMax: Float,
    width: Float,
    sleepy: Boolean,
    reducedMotion: Boolean,
    pokes: Int,
    lastPoke: Offset?,
    summon: Offset?,
    onLand: (impact: Float) -> Unit,
    finger: Offset? = null,
    notice: Offset? = null,
    plats: List<Pair<String, Rect>> = emptyList(),
    spec: Spec? = null,
    life: BuddyLife? = null,
    index: Int = 0,
    freedom: Freedom = Freedom.FREE_ROAM,
) {
    val r = s.random
    if (dockMax <= dockMin) return
    // Where it stands: a platform it climbed onto, or the dock.
    var perchRect = s.perch?.let { k -> plats.firstOrNull { it.first == k }?.second }
    if (s.perch != null && perchRect == null && s.mode != Mode.AIR && s.mode != Mode.HELD) {
        // The floor slid away: fall.
        s.perch = null
        s.stopActivity()
        s.mode = Mode.AIR
        s.vy = 0f
    }
    if (s.perch == null) perchRect = null
    val ground = perchRect?.top?.plus(2f * d) ?: dockGround
    val minX = perchRect?.let { it.left + 24f * d } ?: dockMin
    val maxX = perchRect?.let { it.right - 24f * d } ?: dockMax
    s.ground = ground
    if (s.x.isNaN()) {
        // First appearance: drop in from above and splash onto the dock.
        s.x = dockMin + (dockMax - dockMin) * (0.15f + 0.7f * r.nextFloat())
        s.y = dockGround - 260f * d - index * 60f * d
        s.vy = 0f
        s.vx = 0f
        s.mode = Mode.AIR
        s.seenPokes = pokes
    }

    s.tapWindow -= dt
    s.happy -= dt
    s.awake -= dt
    s.lookFor -= dt
    val napping = (sleepy && s.awake <= 0f && s.order == null) || (s.order == Order.NAP && !s.orderFresh)
    val speed = spec?.speed ?: 1f

    // Blinks.
    s.blinkIn -= dt
    if (s.blinkIn <= 0f) {
        s.blink = 0.16f
        s.blinkIn = 2.2f + r.nextFloat() * 3.5f
    }
    s.blink = (s.blink - dt).coerceAtLeast(0f)

    // The alive layer: faces and emotes wear off, fidgets come and go.
    stepAlive(s, dt, idle = s.mode == Mode.IDLE && s.activity == null && s.order == null && !s.petting && !s.grabbed, napping = napping, sleepyHour = sleepy)
    if (s.greetPending) {
        s.greetPending = false
        if (s.mode == Mode.IDLE || s.mode == Mode.HOP) {
            if (napping) s.pull(Face.SURPRISED, 0.8f)
            s.awake = 8f
            s.stopActivity()
            s.mode = Mode.IDLE
            s.happy = 1.8f
            s.fidget = Fidget.WAVE
            s.fidgetT = 0f
            s.squashV -= 5f
        }
    }
    if (notice != null && s.mode != Mode.HELD && !napping) {
        s.lookAt = notice
        s.lookFor = 1.8f
        s.pop(Emote.EXCLAIM, 1.1f)
        if (s.mode == Mode.IDLE) s.squashV -= 5f
    }
    // Your finger: it watches it, gets curious when it lingers close, and follows it along the dock.
    if (finger != null && !s.grabbed) {
        val dist = hypot(finger.x - s.x, finger.y - (s.y - 20f * d))
        val near = dist < 130f * d && dist > 30f * d
        if (napping) {
            if (near) {
                s.curious += dt
                if (s.curious > 1.4f) {
                    s.awake = 6f
                    s.curious = 0f
                    s.pull(Face.SURPRISED, 0.9f)
                    s.pop(Emote.EXCLAIM, 1f)
                }
            }
        } else if (s.order == Order.FOLLOW && !s.orderFresh) {
            // Told to follow: it hops along under your finger, eyes on it the whole way.
            s.lookAt = finger
            s.lookFor = maxOf(s.lookFor, 0.5f)
            val target = finger.x.clampTo(minX, maxX)
            if (s.mode == Mode.IDLE && abs(target - s.x) > 22f * d) startHops(s, target, d)
            s.curious = 0f
        } else {
            s.lookAt = finger
            s.lookFor = maxOf(s.lookFor, 0.5f)
            if (near && s.mode == Mode.IDLE && s.activity == null && s.order == null && !s.petting) {
                s.curious += dt
                if (s.curious > 0.7f && s.emote == null) s.pop(Emote.QUESTION, 1.3f)
                if (s.curious > 1.6f && abs(finger.x - s.x) > 34f * d && freedom != Freedom.STAY_HOME && !reducedMotion) {
                    startHops(s, (finger.x + (if (finger.x > s.x) -26f else 26f) * d).clampTo(minX, maxX), d)
                    s.curious = 0.9f
                }
            } else {
                s.curious = (s.curious - dt).coerceAtLeast(0f)
            }
        }
    } else {
        s.curious = (s.curious - dt * 2f).coerceAtLeast(0f)
    }

    // Taps elsewhere: look at them, and hop out of the way of ones that land right next to it.
    if (s.seenPokes != pokes) {
        s.seenPokes = pokes
        if (lastPoke != null) {
            s.lookAt = lastPoke
            s.lookFor = 2.2f
            val dx = lastPoke.x - s.x
            val dy = lastPoke.y - (s.y - 26f * d)
            if (!napping && !reducedMotion && s.mode == Mode.IDLE && s.order == null && hypot(dx, dy) < 78f * d && freedom != Freedom.STAY_HOME) {
                val away = if (dx > 0f) -1f else 1f
                s.stopActivity()
                startHops(s, (s.x + away * (70f + r.nextFloat() * 40f) * d).clampTo(minX, maxX), d)
                s.awake = 4f
            }
        }
    }
    // Summoned: a leap whose peak passes through the spot that was tapped.
    if (summon != null && s.mode != Mode.HELD) {
        val g = 2600f * d
        val rise = (s.y - 26f * d - summon.y).coerceIn(60f * d, 900f * d)
        val up = sqrt(2f * g * rise)
        val tApex = up / g
        s.stopActivity()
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
            s.stopActivity()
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

    val partner = s.partner
    val fidgetEyes = fidgetLook(s)
    val watching = s.lookFor > 0f && s.lookAt.isSpecified
    val lookTarget = when {
        s.mode == Mode.HELD -> 0f
        watching -> ((s.lookAt.x - s.x) / (120f * d)).coerceIn(-1f, 1f)
        partner != null && s.arrived -> if (partner.x > s.x) 0.8f else -0.8f
        s.mode == Mode.HOP || s.mode == Mode.MELT -> s.facing
        fidgetEyes != null -> fidgetEyes.x
        else -> sin(s.blinkIn * 0.9f) * 0.35f
    }
    val lookTargetY = when {
        s.mode == Mode.HELD -> 0.5f
        watching -> ((s.lookAt.y - (s.y - 24f * d)) / (160f * d)).coerceIn(-1f, 1f)
        fidgetEyes != null -> fidgetEyes.y
        else -> 0f
    }
    s.look += (lookTarget - s.look) * (1f - kotlin.math.exp(-dt * 9f))
    s.lookY += (lookTargetY - s.lookY) * (1f - kotlin.math.exp(-dt * 9f))

    // A command takes over from free will until it's done.
    if (s.order != null && !reducedMotion) {
        if (!s.waiting) tickOrder(s, dt, d, minX, maxX)
    } else if (s.order != null) {
        s.dismissOrder()
    }

    when (s.mode) {
        Mode.HELD -> {
            s.squash += (-0.12f - s.squash) * (1f - kotlin.math.exp(-dt * 6f))
        }
        Mode.AIR -> {
            val prevY = s.y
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
            // Coming down: land on whatever is underneath, a platform or the dock.
            var landG = dockGround
            var landKey: String? = null
            if (s.vy > 0f) for ((k, rect) in plats) {
                val gy = rect.top + 2f * d
                if (prevY <= gy + 1f && s.y >= gy && s.x in (rect.left + 10f * d)..(rect.right - 10f * d) && gy < landG) {
                    landG = gy
                    landKey = k
                }
            }
            if (s.y >= landG && s.vy > 0f) {
                val impact = s.vy
                if (impact > 1700f * d) {
                    // Thrown hard: seeing stars for a second.
                    s.pull(Face.DIZZY, 1.9f)
                    s.pop(Emote.STARS, 1.9f)
                }
                s.y = landG
                s.perch = landKey
                s.ground = landG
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
                    s.idleLeft = 0.8f + r.nextFloat() * 1.5f
                    // Landed off the dock's ends: walk back on.
                    if (landKey == null && (s.x < dockMin || s.x > dockMax)) startHops(s, s.x.clampTo(dockMin, dockMax), d)
                }
            }
        }
        Mode.HOP -> {
            val dur = 0.42f / speed.coerceIn(0.3f, 2f)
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
                    if (s.activity == null) s.idleLeft = 2f + r.nextFloat() * 4f
                } else {
                    nextHop(s)
                }
            }
        }
        Mode.MELT -> {
            val dist = abs(s.toX - s.fromX).coerceAtLeast(1f)
            val travel = dist / (95f * d * speed)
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
            val act = s.activity
            if (s.x < minX - 1f || s.x > maxX + 1f) {
                if (freedom != Freedom.STAY_HOME || s.perch != null) startHops(s, s.x.clampTo(minX, maxX), d)
            } else if (s.order != null) {
                // Doing as it was told (see tickOrder).
            } else if (act != null) {
                doActivity(s, act, dt, d, minX, maxX, life)
            } else if (s.petting || s.fidget != null || s.waiting) {
                // Busy being petted, fidgeting, held or waiting for a command; decide what's next after.
            } else {
                s.idleLeft -= dt
                if (s.idleLeft <= 0f) {
                    s.idleLeft = 3f + r.nextFloat() * 5f
                    if (!napping && !reducedMotion) {
                        if (life != null) decideAndGo(s, life, index, d, minX, maxX, dockGround, dockMin, dockMax, plats, spec, freedom)
                        else if (freedom != Freedom.STAY_HOME) roam(s, d, minX, maxX, spec)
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
        if (abs(s.spinV) > 0f && abs(s.spin) >= s.spinGoal) {
            s.spin = 0f
            s.spinV = 0f
            s.spinGoal = 360f
        }
    } else {
        s.spin *= 1f - (12f * dt).coerceAtMost(1f)
        s.spinV = 0f
    }
}

/** Without buddy life: the old wandering, hops mostly, a melt for melters, now and then a flip. */
private fun roam(s: BuddyState, d: Float, minX: Float, maxX: Float, spec: Spec?) {
    val r = s.random
    var target = minX + r.nextFloat() * (maxX - minX)
    if (abs(target - s.x) < 50f * d) target = if (s.x - minX > maxX - s.x) s.x - 90f * d else s.x + 90f * d
    target = target.clampTo(minX, maxX)
    when (r.nextInt(10)) {
        in 0..5 -> startHops(s, target, d)
        in 6..8 -> if (spec?.melts != false) startMelt(s, target) else startHops(s, target, d)
        else -> {
            s.mode = Mode.AIR
            s.vy = -560f * d
            s.spinV = 720f * s.facing
        }
    }
}

/** Free will: ask the brain, then go do it. */
private fun decideAndGo(
    s: BuddyState,
    life: BuddyLife,
    index: Int,
    d: Float,
    minX: Float,
    maxX: Float,
    dockGround: Float,
    dockMin: Float,
    dockMax: Float,
    plats: List<Pair<String, Rect>>,
    spec: Spec?,
    freedom: Freedom,
) {
    val r = s.random
    // Up on a platform, it often just hops back down after a while.
    if (s.perch != null && r.nextFloat() < 0.45f && s.forced == null) {
        leap(s, dockMin + r.nextFloat() * (dockMax - dockMin), dockGround, d)
        return
    }
    val mates = life.states.filterIndexed { i, b -> i != index && !b.x.isNaN() && b.mode == Mode.IDLE && b.activity == null && b.perch == null && !b.napping }
    val a = life.decide(index, onPlatform = s.perch != null, partnerFree = s.perch == null && mates.isNotEmpty())
    when {
        a == Activity.WANDER -> {
            var target = minX + r.nextFloat() * (maxX - minX)
            if (abs(target - s.x) < 50f * d) target = if (s.x - minX > maxX - s.x) s.x - 90f * d else s.x + 90f * d
            target = target.clampTo(minX, maxX)
            if (spec?.melts == true && r.nextInt(3) == 0) startMelt(s, target) else startHops(s, target, d)
            life.finished(a)
        }
        a == Activity.CLIMB && plats.isNotEmpty() -> {
            val (_, rect) = plats[r.nextInt(plats.size)]
            leap(s, rect.left + 30f * d + r.nextFloat() * (rect.width - 60f * d).coerceAtLeast(1f), rect.top + 2f * d, d)
            life.finished(a)
        }
        a.pair && mates.isNotEmpty() -> {
            val p = mates[r.nextInt(mates.size)]
            val mid = ((s.x + p.x) / 2f).clampTo(minX + 26f * d, maxX - 26f * d)
            val gap = if (a == Activity.NAP_PILE) 16f * d else 26f * d
            val left = s.x <= p.x
            start(s, a, if (left) mid - gap else mid + gap)
            start(p, a, if (left) mid + gap else mid - gap)
            s.partner = p
            p.partner = s
        }
        a.travels || a.pair -> life.finished(a)
        else -> start(s, a, s.x)
    }
    if (freedom == Freedom.STAY_HOME && s.activity?.motion == Motion.PACE) s.anchorX = s.x
}

private fun start(s: BuddyState, a: Activity, at: Float) {
    s.activity = a
    s.activityT = 0f
    s.activityLeft = a.seconds * (0.8f + 0.4f * s.random.nextFloat())
    s.anchorX = at
    s.arrived = abs(at - s.x) < 2f
    s.jumped = false
}

/** One frame of doing [a]: walk to the spot first, then play it out. */
private fun doActivity(s: BuddyState, a: Activity, dt: Float, d: Float, minX: Float, maxX: Float, life: BuddyLife?) {
    if (!s.arrived) {
        if (abs(s.anchorX - s.x) < 2f) {
            s.arrived = true
        } else {
            startHops(s, s.anchorX.clampTo(minX, maxX), d)
            if (abs(s.anchorX.clampTo(minX, maxX) - s.x) < 2f) s.arrived = true
            return
        }
    }
    val p = s.partner
    // Pair play waits until both are there.
    if (a.pair && p != null && !p.arrived) return
    s.activityT += dt
    s.activityLeft -= dt
    if (p != null) s.facing = if (p.x > s.x) 1f else -1f
    when {
        a.motion == Motion.PACE -> {
            val reach = minOf(70f * d, (s.anchorX - minX), (maxX - s.anchorX)).coerceAtLeast(0f)
            val nx = s.anchorX + sin(s.activityT * 0.9f) * reach
            if (abs(nx - s.x) > 0.01f) s.facing = if (nx > s.x) 1f else -1f
            s.x = nx
        }
        a == Activity.HIGH_FIVE && !s.jumped && s.activityT > 0.5f -> {
            s.jumped = true
            s.mode = Mode.AIR
            s.vy = -720f * d
            s.vx = 0f
            s.squashV += 4f
            s.happy = 1.5f
        }
        a == Activity.TAG && p != null && s.activityT > 0.6f -> {
            // The one who started it chases; the other runs. Then they swap.
            val it = ((s.activityT / 2.5f).toInt() % 2 == 0) == (s.hashCode() < p.hashCode())
            if (s.mode == Mode.IDLE) {
                val target = if (it) p.x else s.x + (if (s.x > p.x) 1f else -1f) * 60f * d
                if (abs(target - s.x) > 20f * d) startHops(s, target.clampTo(minX, maxX), d)
            }
        }
    }
    if (s.activityLeft <= 0f) {
        s.activity = null
        s.partner = null
        s.idleLeft = 1.5f + s.random.nextFloat() * 3f
        life?.finished(a)
    }
}

private fun startHops(s: BuddyState, target: Float, d: Float) {
    s.mode = Mode.HOP
    s.melt = 0f
    s.toX = target
    val dist = abs(target - s.x)
    s.hopsLeft = (dist / (30f * d)).roundSafe().coerceIn(1, 12)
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

