package com.aether.launcher.ui.buddy

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.clampTo
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import com.aether.launcher.ui.theme.themed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Commands: hold the buddy still and a ring of them fans out above it. Slide onto one and let
 * go, or let go first and tap one. The Buddy House has the same commands. A command takes
 * over from free will until it's done, and a tap on the buddy calls it off.
 */

/** What you can tell a buddy to do, and the longest each one lasts. */
internal enum class Order(val label: String, val seconds: Float, val ack: List<String>) {
    SIT("Sit", 90f, listOf("sitting!", "ok ok", "like this?")),
    DANCE("Dance", 12f, listOf("let's gooo", "drop the beat", "watch me")),
    TRICK("Trick", 7f, listOf("watch this!", "ready?", "hold my juice")),
    ROLL("Roll", 7f, listOf("wheee", "rolling!", "weeee")),
    FOLLOW("Follow", 40f, listOf("lead the way!", "right behind you", "where to?")),
    SPEAK("Speak", 2.6f, emptyList()),
    NAP("Nap", 60f, listOf("zzz... ok", "5 more minutes", "*yawn*")),
    HOUSE("House", 0f, emptyList()),
}

/** The tricks it picks from when told to do one. */
internal enum class Trick { FLIP, BACKFLIP, DOUBLE_FLIP, BIG_BOUNCE, PLAY_DEAD, TWIRL }

private val Chatter = listOf(
    "hi hi!", "I like it here", "boop!", "you're doing great", "snack?", "*happy noises*",
    "let's go somewhere", "is it nap time", "I saw a bug", "best day", "hehe", "brb, vibing",
)

/** Tells the buddy to [order]. It starts as soon as it's standing on something. */
internal fun BuddyState.command(order: Order) {
    if (order == Order.HOUSE) return
    stopActivity()
    fidget = null
    petting = false
    this.order = order
    orderT = 0f
    orderLeft = order.seconds
    orderFresh = true
    trickStep = 0
    roll = 0f
    awake = if (order == Order.NAP) 0f else 10f
}

/** Calls off whatever it was told to do. */
internal fun BuddyState.dismissOrder() {
    order = null
    trick = null
    orderFresh = false
}

/** Ends a command with a little flourish. */
private fun BuddyState.finishOrder(say: String?) {
    val o = order
    dismissOrder()
    if (o != Order.NAP) {
        pop(Emote.SPARKLE, 1.2f)
        happy = 1.4f
    }
    if (say != null) {
        this.say = say
        sayLeft = 1.4f
    }
    idleLeft = 2f + random.nextFloat() * 2f
}

/** A jump from the ground, with an optional spin of [turns] full turns. */
private fun BuddyState.jump(up: Float, spin: Float, turns: Int, d: Float) {
    mode = Mode.AIR
    melt = 0f
    vx = 0f
    vy = -up * d
    spinV = spin
    spinGoal = 360f * turns.coerceAtLeast(1)
    squashV += 6f
    awake = maxOf(awake, 6f)
}

/**
 * One frame of the current command: starting it, timing it and the moves that need the
 * physics (jumps, rolling along the dock). Poses are in [orderPose].
 */
internal fun tickOrder(s: BuddyState, dt: Float, d: Float, minX: Float, maxX: Float) {
    val o = s.order ?: return
    if (s.orderFresh) {
        // Wait to be standing before starting; it may still be landing from the hold.
        if (s.mode != Mode.IDLE) return
        s.orderFresh = false
        begin(s, o, d, minX, maxX)
    }
    s.orderT += dt
    s.orderLeft -= dt
    // Told to do something, it stays up for it, even at night.
    if (o == Order.NAP) s.awake = 0f else s.awake = maxOf(s.awake, 2f)
    when (o) {
        Order.DANCE -> if (s.mode == Mode.IDLE && s.trickStep < DanceJumps.size && s.orderT >= DanceJumps[s.trickStep]) {
            val last = s.trickStep == DanceJumps.size - 1
            s.jump(if (last) 950f else 600f, if (last) 760f * s.facing else 420f * -s.facing, 1, d)
            s.trickStep++
        }
        Order.TRICK -> trickTick(s, d)
        Order.ROLL -> if (s.mode == Mode.IDLE) {
            val step = 150f * d * dt
            val dx = s.rollTo - s.x
            if (abs(dx) <= step) {
                s.x = s.rollTo
                s.pull(Face.DIZZY, 1.4f)
                s.finishOrder("again!")
                return
            }
            val move = step * if (dx > 0f) 1f else -1f
            s.x += move
            s.facing = if (dx > 0f) 1f else -1f
            // Rolling, not sliding: it turns as far as it travels.
            s.roll += move / (15f * d) * (180f / PI.toFloat())
        }
        else -> Unit
    }
    if (s.order != null && s.orderLeft <= 0f && s.mode == Mode.IDLE) {
        s.finishOrder(
            when (o) {
                Order.DANCE -> "ty ty!"
                Order.FOLLOW -> "that was fun"
                Order.SIT -> "can I go now?"
                else -> null
            },
        )
        if (o == Order.NAP) s.awake = 6f
    }
}

private val DanceJumps = floatArrayOf(3.1f, 6.5f, 10.6f)

private fun begin(s: BuddyState, o: Order, d: Float, minX: Float, maxX: Float) {
    s.melt = 0f
    s.happy = 1.2f
    val line = if (o == Order.SPEAK) Chatter[s.random.nextInt(Chatter.size)] else o.ack.randomOrNull(s.random)
    if (line != null) {
        s.say = line
        s.sayLeft = if (o == Order.SPEAK) 2.4f else 1.3f
    }
    when (o) {
        Order.SIT -> s.squashV += 5f
        Order.DANCE -> s.pop(Emote.SPARKLE, 1f)
        Order.TRICK -> {
            s.trick = Trick.entries[s.random.nextInt(Trick.entries.size)]
            s.trickStep = 0
        }
        Order.ROLL -> {
            // Off toward the far end of wherever it stands.
            val room = maxX - minX
            s.rollTo = if (room < 40f * d) s.x else if (s.x - minX > maxX - s.x) minX + room * 0.08f else maxX - room * 0.08f
            s.squashV += 4f
        }
        Order.FOLLOW -> s.pop(Emote.EXCLAIM, 1f)
        Order.SPEAK -> {
            s.squashV -= 5f
            s.pull(Face.GIGGLE, 0.6f)
        }
        Order.NAP -> s.pull(Face.YAWN, 1.4f)
        Order.HOUSE -> Unit
    }
}

private fun trickTick(s: BuddyState, d: Float) {
    val trick = s.trick ?: return
    if (s.mode != Mode.IDLE) return
    when (trick) {
        Trick.FLIP, Trick.BACKFLIP, Trick.DOUBLE_FLIP -> when (s.trickStep) {
            0 -> {
                val dir = if (trick == Trick.BACKFLIP) -s.facing else s.facing
                if (trick == Trick.DOUBLE_FLIP) s.jump(1250f, 1150f * dir, 2, d) else s.jump(980f, 760f * dir, 1, d)
                s.trickStep = 1
            }
            else -> s.finishOrder(if (trick == Trick.DOUBLE_FLIP) "nailed it" else "ta-da!")
        }
        Trick.BIG_BOUNCE -> when {
            s.trickStep < 3 -> {
                val last = s.trickStep == 2
                s.jump(500f + 260f * s.trickStep, if (last) 760f * s.facing else 0f, 1, d)
                s.trickStep++
            }
            else -> s.finishOrder("boing!")
        }
        Trick.PLAY_DEAD -> {
            if (s.trickStep == 0 && s.orderT > 0.3f) {
                s.trickStep = 1
                s.pull(Face.DIZZY, 2.1f)
            }
            if (s.trickStep == 1 && s.orderT > 2.6f) {
                s.trickStep = 2
                s.jump(620f, 0f, 1, d)
                s.say = "just kidding!"
                s.sayLeft = 1.4f
            } else if (s.trickStep == 2) {
                s.finishOrder(null)
            }
        }
        Trick.TWIRL -> if (s.orderT > 1.7f) s.finishOrder("ta-da~")
    }
}

/** The command's body language, on top of breathing and blinking. Null when it has none. */
internal fun orderPose(s: BuddyState, t: Float, tiltX: Float): Pose? {
    val o = s.order ?: return null
    if (s.orderFresh) return null
    val k = s.orderT
    val tau = 2f * PI.toFloat()
    return when (o) {
        Order.SIT -> {
            val base = alivePose(s, t, tiltX)
            val e = (k / 0.3f).coerceIn(0f, 1f)
            Pose(base.dx, base.dy + 0.02f * e, base.rot * 0.6f, base.sx + 0.09f * e, base.sy - 0.15f * e)
        }
        Order.DANCE -> when (((k / 1.6f).toInt()) % 4) {
            // Side steps, two bounces a step.
            0 -> Pose(
                dx = sin(k * tau / 0.8f) * 0.32f,
                dy = -abs(sin(k * tau / 0.8f)) * 0.14f,
                rot = -sin(k * tau / 0.8f) * 11f,
            )
            // A body roll.
            1 -> Pose(
                rot = sin(k * tau / 0.53f) * 16f,
                sx = 1f - 0.07f * sin(k * tau / 0.265f),
                sy = 1f + 0.11f * sin(k * tau / 0.265f),
            )
            // Spinning on the spot.
            2 -> Pose(
                dy = -abs(sin(k * tau / 0.4f)) * 0.1f,
                sx = cos(k * tau / 0.8f),
            )
            // Hands-in-the-air pumps.
            else -> {
                val pump = abs(sin(k * tau / 0.53f))
                Pose(dy = -pump * 0.36f, sx = 1f - 0.08f * pump, sy = 1f + 0.16f * pump, rot = sin(k * tau / 1.06f) * 6f)
            }
        }
        Order.TRICK -> when (s.trick) {
            Trick.PLAY_DEAD -> {
                val fall = smoothstep(k / 0.35f) * (1f - smoothstep((k - 2.35f) / 0.25f))
                // Legs in the air give a last twitch.
                val twitch = if (k in 1.1f..1.5f) sin(k * 40f) * 3f else 0f
                Pose(dy = -1.25f * fall, rot = (88f * fall + twitch) * s.facing, sy = 1f - 0.08f * fall)
            }
            Trick.TWIRL -> {
                val e = (k / 1.6f).coerceIn(0f, 1f)
                Pose(dy = -abs(sin(e * PI.toFloat())) * 0.25f, sx = cos(e * 2f * tau), sy = 1f + 0.06f * sin(e * PI.toFloat()))
            }
            else -> alivePose(s, t, tiltX)
        }
        Order.ROLL -> Pose(rot = s.roll, sx = 1.03f, sy = 0.94f)
        Order.SPEAK -> {
            val talk = if (k < 2.2f) abs(sin(k * 14f)) else 0f
            Pose(dy = -talk * 0.13f, sx = 1f - 0.04f * talk, sy = 1f + 0.08f * talk, rot = sin(k * 7f) * 4f)
        }
        Order.FOLLOW -> {
            val base = alivePose(s, t, tiltX)
            Pose(base.dx, base.dy - abs(sin(t * 6f)) * 0.07f, base.rot, base.sx, base.sy)
        }
        Order.NAP, Order.HOUSE -> null
    }
}

/** Rolling turns around the middle of the body, not the feet. */
internal fun pivotsAtMiddle(s: BuddyState) = s.order == Order.ROLL && !s.orderFresh

private fun smoothstep(x: Float): Float {
    val v = x.coerceIn(0f, 1f)
    return v * v * (3f - 2f * v)
}

// ---------------------------------------------------------------------------------------
// The command ring

/** The commands on the ring, left to right over the top. */
internal val RingOrders = listOf(Order.SIT, Order.DANCE, Order.TRICK, Order.ROLL, Order.FOLLOW, Order.SPEAK, Order.NAP, Order.HOUSE)

private const val RING_R = 140f

/** Where each ring bubble sits, in layer pixels, fanned over [anchor] (the buddy's head). */
internal fun ringSpots(anchor: Offset, width: Float, d: Float): List<Offset> {
    val r = RING_R * d
    val cx = anchor.x.clampTo(r + 28f * d, width - r - 28f * d)
    val n = RingOrders.size
    return List(n) { i ->
        val a = PI.toFloat() + i * PI.toFloat() / (n - 1)
        Offset(cx + cos(a) * r, anchor.y + sin(a) * r)
    }
}

/** The bubble under [p], if it's close enough to one. */
internal fun ringPickAt(p: Offset, spots: List<Offset>, d: Float): Int {
    var best = -1
    var bestD = 34f * d
    spots.forEachIndexed { i, c ->
        val dist = hypot(p.x - c.x, p.y - c.y)
        if (dist < bestD) {
            best = i
            bestD = dist
        }
    }
    return best
}

/**
 * The ring itself: the commands fan out over the buddy with a pop, the one under your finger
 * lights up. Tap one to give it, or anywhere else to put the ring away.
 */
@Composable
internal fun CommandRing(
    anchor: Offset,
    width: Float,
    pick: Int,
    accent: Color,
    onPick: (Order) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val d = LocalDensity.current.density
    val spots = remember(anchor, width, d) { ringSpots(anchor, width, d) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 320f)) }
    val time = LocalAnimTime.current
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(spots) {
                detectTapGestures { p ->
                    val i = ringPickAt(p, spots, d)
                    if (i >= 0) onPick(RingOrders[i]) else onDismiss()
                }
            },
    ) {
        // A soft halo around the buddy and a dotted arc tying the bubbles together.
        Canvas(Modifier.fillMaxSize()) {
            val a = appear.value.coerceIn(0f, 1f)
            val pulse = 0.85f + 0.15f * sin(time.value * 3f)
            drawCircle(radialBrush(listOf(accent.copy(alpha = 0.32f * a * pulse), Color.Transparent), center = anchor, radius = 70f * d), radius = 70f * d, center = anchor)
            val first = spots.first()
            val last = spots.last()
            val cx = (first.x + last.x) / 2f
            val r = (last.x - first.x) / 2f
            if (r > 1f) {
                drawArc(
                    color = accent.copy(alpha = 0.4f * a),
                    startAngle = 180f, sweepAngle = 180f * a, useCenter = false,
                    topLeft = Offset(cx - r, anchor.y - r),
                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                    style = Stroke(1.5f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * d, 6f * d), -time.value * 20f * d)),
                )
            }
        }
        RingOrders.forEachIndexed { i, order ->
            val c = spots[i]
            val chosen = i == pick
            Box(
                Modifier
                    .offset { IntOffset((c.x - 25f * d).roundSafe(), (c.y - 25f * d).roundSafe()) }
                    .size(50.dp)
                    .graphicsLayer {
                        // Each bubble pops out a beat after the one before.
                        val k = ((appear.value * 1.35f) - i * 0.045f).coerceIn(0f, 1.2f)
                        val bob = sin(time.value * 2.4f + i * 0.8f) * 2f * d
                        val grow = if (chosen) 1.18f else 1f
                        scaleX = k * grow
                        scaleY = k * grow
                        alpha = k.coerceAtMost(1f)
                        translationY = bob + (1f - k.coerceAtMost(1f)) * 40f * d
                    }
                    .background(if (chosen) accent else Color(0xE6141419), CircleShape)
                    .border(1.5.dp, if (chosen) Color.White else accent.copy(alpha = 0.7f), CircleShape)
                    .clickable { onPick(order) }
                    .semantics {
                        role = Role.Button
                        contentDescription = "${order.label} command"
                    },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    order.label,
                    style = TextStyle(
                        color = if (chosen) Color(0xFF101014) else Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    ).themed,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
