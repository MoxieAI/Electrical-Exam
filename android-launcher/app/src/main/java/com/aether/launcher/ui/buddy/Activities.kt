package com.aether.launcher.ui.buddy

import androidx.compose.ui.graphics.Color
import com.aether.launcher.data.Activity
import com.aether.launcher.data.Motion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.aether.launcher.ui.theme.hsv

/*
 * Props for every activity, drawn in body units (center 0,0, radius 1, floor at y = 1) on
 * the buddy's own pen, so a juggling ball is chrome on a chrome buddy, felt on a plushie and
 * green text on the terminal. Right hand is about (1.05, 0.2), the head top about (0, -1.1).
 */

private val Red = Color(0xFFFF4D5E)
private val Yellow = Color(0xFFFFD23F)
private val Blue = Color(0xFF3FA7FF)
private val Green = Color(0xFF4CD97B)
private val Pink = Color(0xFFFF8AC8)
private val Wood = Color(0xFF9A6A3C)
private val Paper = Color(0xFFF6F1E4)
private val Steel = Color(0xFFB9C2CC)
private val Dark = Color(0xFF2B2E35)
private val Tan = Color(0xFFD9B27C)
private val Purple = Color(0xFF9B6BFF)
private val Water = Color(0xFF7FD8FF)

/** Where the body is posed for an activity: offsets in body radii, a tilt and a stretch. */
internal class Pose(val dx: Float = 0f, val dy: Float = 0f, val rot: Float = 0f, val sx: Float = 1f, val sy: Float = 1f)

private val Rest = Pose()

internal fun poseFor(m: Motion, t: Float): Pose = when (m) {
    Motion.STILL, Motion.PACE -> Rest
    Motion.BOB -> Pose(dy = -0.08f * abs(sin(t * 4f)))
    Motion.SWAY -> Pose(rot = 8f * sin(t * 2f))
    Motion.BOUNCE -> Pose(dy = -0.35f * abs(sin(t * 5f)))
    Motion.SPIN -> Pose(rot = (t * 360f) % 360f)
    Motion.LIE -> Pose(sx = 1.12f, sy = 0.82f)
    Motion.FLOAT -> Pose(dy = -0.35f - 0.08f * sin(t * 2f))
    Motion.SHAKE -> Pose(dx = 0.05f * sin(t * 32f))
    Motion.NOD -> Pose(rot = 5f * sin(t * 6f), dy = -0.03f * abs(sin(t * 6f)))
    Motion.STRETCH -> Pose(sy = 1f + 0.16f * sin(t * 1.6f).let { it * it }, sx = 1f - 0.06f * sin(t * 1.6f).let { it * it })
}

internal fun drawActivityProp(a: Activity, x: Ctx, at: Float) = with(x) {
    val tt = t
    when (a) {
        Activity.NAP, Activity.NAP_PILE -> {
            slab(-1.1f, 0.38f, 1.1f, 1.02f, Blue, corner = 0.3f)
            for (i in 0 until 4) line(-0.9f + i * 0.55f, 0.42f, -0.75f + i * 0.55f, 0.98f, Color.White, 1.4f, 0.6f)
        }
        Activity.MEDITATE -> {
            egg(0f, 1.05f, 1.7f, 0.34f, Purple)
            pen.stroke(oval(-0.55f, -1.62f, 0.55f, -1.42f), Yellow, 1.6f * d, 0.6f + 0.4f * sin(tt * 2f))
            light(0f, -1.5f, 0.7f, Yellow, 0.35f)
        }
        Activity.STARGAZE -> {
            for (i in 0 until 4) {
                val tw = 0.5f + 0.5f * sin(tt * 3f + i * 1.7f)
                dot(-1.2f + i * 0.8f, -1.9f - 0.3f * (i % 2), 0.07f + 0.05f * tw, Yellow, tw)
            }
            slab(-1.1f, 0.5f, 1.1f, 1.02f, Purple, corner = 0.3f, alpha = 0.9f)
        }
        Activity.DAYDREAM -> {
            dot(0.85f, -1.25f, 0.1f, Color.White, 0.85f)
            dot(1.15f, -1.6f, 0.15f, Color.White, 0.85f)
            egg(1.6f, -2.2f, 1.2f, 0.85f, Color.White, 0.9f)
            heart(1.6f, -2.2f, 0.22f + 0.03f * sin(tt * 4f), Pink)
        }
        Activity.STRETCH, Activity.WANDER, Activity.CLIMB, Activity.TAG -> Unit
        Activity.SUNBATHE -> {
            slab(-1.5f, 0.88f, 1.5f, 1.06f, Red, corner = 0.08f)
            for (i in 0 until 5) slab(-1.5f + i * 0.6f, 0.88f, -1.2f + i * 0.6f, 1.06f, Color.White, alpha = 0.8f)
            light(1.9f, -2f, 0.9f, Yellow, 0.5f)
            dot(1.9f, -2f, 0.28f, Yellow)
        }
        Activity.CHARGE_UP -> {
            curve(0.85f, 0.4f, 1.6f, 0.2f, 1.7f, 0.95f, Dark, 2.2f)
            slab(1.55f, 0.8f, 1.95f, 1.02f, Steel, corner = 0.05f)
            if (sin(tt * 9f) > 0.3f) poly(Yellow, 0.4f, -0.6f, 0.15f, -0.2f, 0.32f, -0.2f, 0.1f, 0.2f, 0.5f, -0.35f, 0.3f, -0.35f)
        }
        Activity.JUGGLE -> for (i in 0 until 3) {
            val q = (tt * 0.9f + i / 3f) % 1f
            val px = cos(q * 2f * PI.toFloat()) * 0.9f
            val py = -1.6f - sin(q * 2f * PI.toFloat()) * 0.55f
            dot(px, py, 0.17f, listOf(Red, Yellow, Blue)[i])
        }
        Activity.YOYO -> {
            val drop = 0.15f + 0.75f * abs(sin(tt * 3f))
            line(1.05f, 0.15f, 1.15f, 0.15f + drop, Paper, 1f)
            dot(1.15f, 0.25f + drop, 0.16f, Red)
            dot(1.15f, 0.25f + drop, 0.06f, Color.White)
        }
        Activity.KICKUPS -> {
            val h = abs(sin(tt * 4f))
            val by = -1.35f - 1.1f * h
            dot(0f, by, 0.24f, Color.White)
            dot(0f, by, 0.09f, Dark)
            dot(0.14f, by - 0.12f, 0.05f, Dark)
            dot(-0.14f, by + 0.1f, 0.05f, Dark)
        }
        Activity.BUBBLES -> {
            line(0.95f, 0.2f, 1.3f, -0.2f, Pink, 1.4f)
            pen.stroke(circlePath(1.4f, -0.32f, 0.16f), Pink, 1.2f * d)
            for (i in 0 until 4) {
                val q = (tt * 0.35f + i / 4f) % 1f
                pen.stroke(circlePath(1.5f + 0.4f * sin(q * 6f + i), -0.5f - q * 2.4f, 0.12f + 0.08f * i % 3), Water, 1f * d, 1f - q)
            }
        }
        Activity.KITE -> {
            val kx = 2.3f + 0.15f * sin(tt * 1.3f)
            val ky = -3.1f + 0.2f * sin(tt * 1.7f)
            curve(1.0f, 0.15f, 1.9f, -0.6f, kx, ky + 0.4f, Paper, 0.8f)
            poly(Red, kx, ky - 0.45f, kx + 0.32f, ky, kx, ky + 0.45f, kx - 0.32f, ky)
            line(kx, ky - 0.45f, kx, ky + 0.45f, Yellow, 1f)
            curve(kx, ky + 0.45f, kx - 0.3f, ky + 0.8f, kx + 0.1f, ky + 1.1f + 0.1f * sin(tt * 4f), Yellow, 1f)
        }
        Activity.SKATE -> {
            slab(-1.15f, 1.0f, 1.15f, 1.12f, Purple, corner = 0.06f)
            dot(-0.75f, 1.18f, 0.1f, Yellow)
            dot(0.75f, 1.18f, 0.1f, Yellow)
        }
        Activity.JUMP_ROPE -> {
            val swing = cos(tt * 7f)
            curve(-1.05f, 0.2f, 0f, 0.2f - 2.4f * swing, 1.05f, 0.2f, Red, 1.3f)
        }
        Activity.PAPER_PLANE -> {
            val q = (tt * 0.45f) % 1f
            val px = 1.1f + q * 2.2f
            val py = -0.4f - sin(q * PI.toFloat()) * 1.4f
            poly(Paper, px + 0.35f, py, px - 0.25f, py - 0.14f, px - 0.1f, py, px - 0.25f, py + 0.14f, alpha = 1f - q * 0.5f)
        }
        Activity.HULA -> {
            val k = sin(tt * 8f) * 0.12f
            pen.stroke(oval(-1.3f + k, 0.12f, 1.3f + k, 0.5f), Pink, 2.2f * d)
        }
        Activity.PUDDLE_JUMP -> {
            egg(0f, 1.05f, 2.6f, 0.3f, Water, 0.6f)
            val splash = (1f - abs(sin(tt * 5f))).let { it * it }
            if (splash > 0.4f) for (i in -2..2) dot(i * 0.45f, 0.85f - splash * 0.4f * (2 - abs(i)), 0.07f, Water, splash)
        }
        Activity.SNOWMAN -> {
            val grow = (at / 12f).coerceIn(0.3f, 1f)
            dot(1.9f, 1f - 0.38f * grow, 0.38f * grow, Color.White)
            if (grow > 0.5f) dot(1.9f, 1f - 0.95f * grow, 0.27f * grow, Color.White)
            if (grow > 0.8f) {
                dot(1.9f, 1f - 1.38f * grow, 0.2f * grow, Color.White)
                dot(1.83f, 1f - 1.42f * grow, 0.03f, Dark)
                dot(1.97f, 1f - 1.42f * grow, 0.03f, Dark)
                poly(Color(0xFFFF8A2B), 1.9f, 1f - 1.36f * grow, 2.15f, 1f - 1.33f * grow, 1.9f, 1f - 1.3f * grow)
            }
        }
        Activity.DANCE, Activity.DANCE_OFF -> {
            egg(0f, 1.06f, 2.4f, 0.26f, hsv((tt * 90f) % 360f, 0.7f, 1f), 0.55f)
            notes(1.3f, -1.2f)
        }
        Activity.DJ -> {
            slab(-1.4f, 0.4f, 1.4f, 1.0f, Dark, corner = 0.1f)
            for (side in listOf(-0.7f, 0.7f)) {
                dot(side, 0.55f, 0.3f, Color(0xFF15161A))
                val a = tt * 6f * side
                line(side, 0.55f, side + cos(a) * 0.26f, 0.55f + sin(a) * 0.1f, Steel, 1f)
            }
            notes(1.2f, -1.3f)
        }
        Activity.AIR_GUITAR -> {
            egg(0.35f, 0.5f, 0.75f, 0.6f, Red, 0.45f)
            line(0.1f, 0.4f, -1.2f, -0.45f, Wood, 2f, 0.5f)
            slab(-1.45f, -0.62f, -1.1f, -0.38f, Wood, alpha = 0.5f)
        }
        Activity.SING -> {
            line(1.0f, 0.35f, 1.0f, -0.15f, Dark, 2.2f)
            dot(1.0f, -0.25f, 0.16f, Steel)
            notes(1.4f, -1.1f)
        }
        Activity.DRUMS -> {
            slab(-0.75f, 0.5f, 0.75f, 1.05f, Red, corner = 0.08f)
            egg(0f, 0.5f, 1.5f, 0.3f, Paper)
            val hit = sin(tt * 10f)
            line(-1.0f, 0.2f, -0.35f, 0.42f - 0.25f * hit.coerceAtLeast(0f), Wood, 1.6f)
            line(1.0f, 0.2f, 0.35f, 0.42f - 0.25f * (-hit).coerceAtLeast(0f), Wood, 1.6f)
        }
        Activity.VIBING -> notes(1.2f, -1.2f)
        Activity.READ -> {
            poly(Blue, -0.75f, 0.2f, 0f, 0.35f, 0.75f, 0.2f, 0.75f, 0.85f, 0f, 1.0f, -0.75f, 0.85f)
            poly(Paper, -0.68f, 0.26f, -0.02f, 0.38f, -0.02f, 0.92f, -0.68f, 0.8f)
            poly(Paper, 0.68f, 0.26f, 0.02f, 0.38f, 0.02f, 0.92f, 0.68f, 0.8f)
            for (i in 0 until 3) line(0.12f, 0.5f + i * 0.13f, 0.55f, 0.45f + i * 0.13f, Dark, 0.7f, 0.5f)
        }
        Activity.MAGNIFY -> {
            val k = 0.15f * sin(tt * 2f)
            line(1.0f, 0.3f, 1.35f + k, -0.1f, Wood, 2f)
            pen.stroke(circlePath(1.55f + k, -0.35f, 0.3f), Steel, 2f * d)
            dot(1.55f + k, -0.35f, 0.27f, Water, 0.35f)
        }
        Activity.TELESCOPE -> {
            line(0.9f, 1.0f, 1.3f, 0.2f, Dark, 1.2f)
            line(1.7f, 1.0f, 1.3f, 0.2f, Dark, 1.2f)
            rot(-40f, 1.3f, 0.05f) { slab(0.95f, -0.08f, 2.1f, 0.18f, Steel, corner = 0.08f) }
            dot(1.85f + 0.3f, -0.85f, 0.04f, Yellow, 0.5f + 0.5f * sin(tt * 4f))
        }
        Activity.MAP -> {
            slab(-0.9f, 0.2f, 0.9f, 0.95f, Tan, corner = 0.05f)
            for (i in 0 until 5) dot(-0.6f + i * 0.25f, 0.75f - 0.1f * sin(i * 1.3f) - i * 0.06f, 0.035f, Dark)
            line(0.45f, 0.38f, 0.65f, 0.58f, Red, 1.6f)
            line(0.65f, 0.38f, 0.45f, 0.58f, Red, 1.6f)
        }
        Activity.FISHING -> {
            line(0.95f, 0.25f, 2.3f, -1.5f, Wood, 1.8f)
            val bob = 0.08f * sin(tt * 2.5f) + if (sin(tt * 0.7f) > 0.95f) 0.2f else 0f
            line(2.3f, -1.5f, 2.5f, 0.95f + bob, Paper, 0.7f)
            dot(2.5f, 0.98f + bob, 0.1f, Red)
            egg(2.5f, 1.08f, 1f, 0.16f, Water, 0.5f)
        }
        Activity.DIG -> {
            val k = 0.2f * sin(tt * 6f)
            line(0.9f, -0.2f + k, 1.4f, 0.8f + k, Wood, 2f)
            poly(Steel, 1.25f, 0.75f + k, 1.6f, 0.7f + k, 1.55f, 1.0f + k, 1.35f, 1.02f + k)
            egg(2.0f, 1.0f, 1f, 0.45f, Wood)
            for (i in 0 until 3) {
                val q = (tt * 1.4f + i / 3f) % 1f
                dot(1.6f + q * 0.8f, 0.6f - sin(q * PI.toFloat()) * 0.8f, 0.06f, Wood, 1f - q)
            }
        }
        Activity.SCIENCE -> {
            poly(Paper, 1.0f, -0.3f, 1.2f, -0.3f, 1.2f, 0.05f, 1.45f, 0.55f, 0.75f, 0.55f, 1.0f, 0.05f, alpha = 0.7f)
            poly(Green, 0.9f, 0.25f, 1.3f, 0.25f, 1.45f, 0.55f, 0.75f, 0.55f)
            for (i in 0 until 3) {
                val q = (tt * 0.8f + i / 3f) % 1f
                dot(1.1f + 0.1f * sin(q * 9f), -0.35f - q * 1.1f, 0.06f + 0.05f * q, Green, 1f - q)
            }
        }
        Activity.BINOCULARS -> {
            dot(-0.2f, 0.25f, 0.2f, Dark)
            dot(0.2f, 0.25f, 0.2f, Dark)
            dot(-0.2f, 0.25f, 0.11f, Water, 0.6f)
            dot(0.2f, 0.25f, 0.11f, Water, 0.6f)
        }
        Activity.SWEEP -> {
            val sw = 14f * sin(tt * 3f)
            rot(sw, 0.95f, -0.2f) {
                line(0.95f, -0.3f, 1.25f, 0.85f, Wood, 1.8f)
                poly(Yellow, 1.05f, 0.8f, 1.5f, 0.75f, 1.6f, 1.05f, 0.95f, 1.08f)
            }
            for (i in 0 until 3) dot(1.7f + i * 0.15f, 1.0f - 0.06f * i, 0.05f, Tan, 0.6f)
        }
        Activity.POLISH -> {
            egg(1.15f + 0.2f * sin(tt * 7f), 0.85f, 0.45f, 0.25f, Yellow)
            sparkles(1.5f, 0.5f)
        }
        Activity.DUST -> {
            val k = 0.25f * sin(tt * 5f)
            line(1.0f, 0.2f, 1.4f + k, -0.5f, Wood, 1.4f)
            for (i in 0 until 5) dot(1.4f + k + 0.15f * cos(i * 1.3f), -0.65f + 0.12f * sin(i * 1.9f), 0.12f, Pink)
        }
        Activity.WATER -> {
            rot(-25f, 1.3f, 0.3f) {
                slab(1.05f, 0.1f, 1.55f, 0.55f, Green, corner = 0.08f)
                line(1.55f, 0.2f, 1.85f, 0.0f, Green, 1.6f)
            }
            for (i in 0 until 3) {
                val q = (tt * 1.5f + i / 3f) % 1f
                dot(1.9f + 0.05f * i, 0.15f + q * 0.7f, 0.04f, Water, 1f - q * 0.5f)
            }
            line(2.0f, 1.0f, 2.0f, 0.75f, Green, 1.2f)
            egg(1.88f, 0.72f, 0.22f, 0.12f, Green)
            egg(2.12f, 0.7f, 0.22f, 0.12f, Green)
        }
        Activity.STACK -> {
            val n = (at / 2f).toInt().coerceIn(1, 4)
            for (i in 0 until n) slab(1.45f + 0.04f * (i % 2), 0.72f - i * 0.3f, 1.95f + 0.04f * (i % 2), 1.0f - i * 0.3f, listOf(Red, Yellow, Blue, Green)[i], corner = 0.04f)
        }
        Activity.SNACK -> {
            dot(1.1f, 0.15f, 0.28f, Tan)
            for (i in 0 until 4) dot(1.0f + 0.12f * (i % 2) + 0.05f * i, 0.05f + 0.08f * (i / 2) * 2f, 0.045f, Wood)
            if (sin(tt * 5f) > 0.6f) for (i in 0 until 2) dot(0.75f + i * 0.1f, 0.5f + i * 0.15f, 0.035f, Tan, 0.8f)
        }
        Activity.TEA, Activity.SERVE -> {
            if (a == Activity.SERVE) {
                line(0.6f, -0.15f, 1.9f, -0.15f, Steel, 2.4f)
                egg(1.5f, -0.4f, 0.5f, 0.42f, Paper)
                line(1.75f, -0.42f, 1.95f, -0.6f, Paper, 1.6f)
            } else {
                slab(0.85f, 0.0f, 1.3f, 0.38f, Paper, corner = 0.1f)
                pen.stroke(circlePath(1.38f, 0.18f, 0.1f), Paper, 1.2f * d)
            }
            steam(if (a == Activity.SERVE) 1.5f else 1.07f, if (a == Activity.SERVE) -0.75f else -0.1f)
        }
        Activity.ICE_CREAM -> {
            poly(Tan, 0.85f, -0.05f, 1.35f, -0.05f, 1.1f, 0.6f)
            dot(1.1f, -0.15f, 0.24f, Pink)
            dot(1.1f, -0.38f, 0.18f, Color(0xFFFFF4D6))
        }
        Activity.PIZZA -> {
            poly(Yellow, 0.75f, -0.15f, 1.55f, -0.25f, 1.1f, 0.6f)
            poly(Color(0xFFE09A4A), 0.72f, -0.2f, 1.58f, -0.3f, 1.55f, -0.18f, 0.75f, -0.08f)
            dot(1.05f, 0.05f, 0.07f, Red)
            dot(1.25f, -0.08f, 0.07f, Red)
            dot(1.12f, 0.3f, 0.06f, Red)
        }
        Activity.COCOA -> {
            slab(0.85f, -0.05f, 1.35f, 0.42f, Red, corner = 0.1f)
            dot(1.0f, -0.08f, 0.07f, Color.White)
            dot(1.18f, -0.1f, 0.07f, Color.White)
            steam(1.1f, -0.2f)
        }
        Activity.PANCAKES -> {
            line(0.9f, 0.3f, 1.3f, 0.25f, Dark, 2f)
            egg(1.65f, 0.25f, 0.75f, 0.18f, Dark)
            val flip = abs(sin(tt * 3f))
            rot(flip * 180f, 1.65f, 0.1f - flip * 0.9f) { egg(1.65f, 0.12f - flip * 0.9f, 0.55f, 0.14f, Tan) }
        }
        Activity.WAVE -> {
            val k = 0.25f * sin(tt * 9f)
            dot(1.15f + k * 0.4f, -0.75f, 0.2f, Color.White, 0.95f)
            curve(1.45f, -1.05f, 1.6f, -0.85f, 1.5f, -0.6f, Color.White, 1f, 0.6f)
        }
        Activity.SELFIE -> {
            slab(1.05f, -1.35f, 1.45f, -0.65f, Dark, corner = 0.08f)
            slab(1.1f, -1.28f, 1.4f, -0.72f, Blue, alpha = 0.6f)
            if ((tt % 2.5f) < 0.1f) light(1.25f, -1f, 0.55f, Color.White, 0.7f)
        }
        Activity.LETTER -> {
            slab(-0.8f, 0.35f, 0.7f, 1.0f, Paper, corner = 0.03f)
            val lines = (at / 3f).toInt().coerceIn(1, 4)
            for (i in 0 until lines) line(-0.6f, 0.5f + i * 0.12f, 0.45f, 0.5f + i * 0.12f, Dark, 0.7f, 0.6f)
            line(0.9f + 0.1f * sin(tt * 8f), 0.1f, 0.6f, 0.5f + 0.12f * lines, Yellow, 1.8f)
            heart(0.5f, 0.9f, 0.1f, Red)
        }
        Activity.PHONE -> {
            slab(0.78f, -0.55f, 1.0f, 0.05f, Dark, corner = 0.06f)
            for (i in 0 until 3) dot(1.3f + i * 0.22f, -1.2f, 0.06f, Color.White, if (((tt * 3f).toInt() % 4) > i) 1f else 0.2f)
        }
        Activity.HIGH_FIVE -> {
            dot(1.1f, -0.85f, 0.2f, Color.White, 0.9f)
            if (at > 1.2f && at < 1.8f) sparkles(1.4f, -1.0f)
        }
        Activity.GOSSIP -> {
            egg(1.2f, -1.7f, 1.0f, 0.6f, Color.White, 0.9f)
            for (i in 0 until 3) dot(0.95f + i * 0.25f, -1.7f, 0.06f, Dark, if (((tt * 3f).toInt() % 4) > i) 1f else 0.25f)
        }
        Activity.MAGIC -> {
            line(0.95f, 0.15f, 1.5f, -0.5f, Dark, 2f)
            line(1.4f, -0.38f, 1.5f, -0.5f, Color.White, 2f)
            star(1.55f, -0.6f, 0.14f + 0.04f * sin(tt * 6f), Yellow)
            sparkles(1.8f, -0.9f)
        }
        Activity.PAINT -> {
            line(1.5f, 1.0f, 1.8f, -0.4f, Wood, 1.2f)
            line(2.3f, 1.0f, 2.0f, -0.4f, Wood, 1.2f)
            slab(1.4f, -0.75f, 2.4f, 0.4f, Paper, corner = 0.03f)
            val p = (at / 14f).coerceIn(0.15f, 1f)
            egg(1.75f, -0.35f, 0.5f * p, 0.4f * p, Blue)
            egg(2.05f, 0.05f, 0.45f * p, 0.35f * p, Yellow)
            dot(1.95f, -0.45f, 0.14f * p, Red)
            line(1.0f, 0.2f, 1.35f + 0.08f * sin(tt * 5f), -0.15f, Wood, 1.4f)
        }
        Activity.FLEX -> {
            val up = -1.0f - 0.35f * abs(sin(tt * 3f))
            line(-1.1f, up, 1.1f, up, Steel, 2.2f)
            for (side in listOf(-1f, 1f)) slab(side * 1.0f - 0.13f, up - 0.25f, side * 1.0f + 0.13f, up + 0.25f, Dark, corner = 0.05f)
        }
        Activity.CHEER -> for (side in listOf(-1f, 1f)) {
            val k = 0.15f * sin(tt * 10f + side)
            for (i in 0 until 6) dot(side * (1.2f + 0.14f * cos(i * 1.05f)) + k, -0.5f + 0.14f * sin(i * 1.05f), 0.13f, if (i % 2 == 0) Red else Yellow)
        }
        Activity.ROAST -> {
            line(1.0f, 0.35f, 1.0f, -0.15f, Dark, 2.2f)
            dot(1.0f, -0.25f, 0.16f, Steel)
            val f = 0.8f + 0.2f * sin(tt * 12f)
            poly(Color(0xFFFF7A2B), 1.4f, -0.4f, 1.6f, -1.0f * f, 1.75f, -0.65f, 1.9f, -1.15f * f, 2.05f, -0.4f)
            poly(Yellow, 1.55f, -0.4f, 1.72f, -0.75f * f, 1.9f, -0.4f)
        }
        Activity.FAINT -> for (i in 0 until 3) {
            val q = tt * 2.5f + i * 2.09f
            star(cos(q) * 0.7f, -1.3f + sin(q) * 0.2f, 0.11f, Yellow)
        }
        Activity.WHISTLE -> {
            curve(-0.45f, -0.3f, 0f, 0.35f, 0.45f, -0.3f, Red, 1.2f)
            slab(-0.1f, 0.12f, 0.16f, 0.26f, Yellow, corner = 0.04f)
            if (sin(tt * 4f) > 0.2f) text("TWEET", 1.6f, -1.3f, 0.42f, Color.White)
        }
        Activity.CORKBOARD -> {
            slab(1.3f, -1.1f, 2.6f, 0.3f, Wood, corner = 0.04f)
            val pins = listOf(1.55f to -0.8f, 2.35f to -0.75f, 1.75f to 0.05f, 2.3f to -0.05f)
            for ((i, p) in pins.withIndex()) {
                val (px, py) = p
                val nx = pins[(i + 1).mod(pins.size)]
                line(px, py, nx.first, nx.second, Red, 0.9f)
            }
            for ((px, py) in pins) {
                slab(px - 0.14f, py - 0.1f, px + 0.14f, py + 0.12f, Paper)
                dot(px, py - 0.08f, 0.04f, Red)
            }
        }
        Activity.KNOCK_OVER -> {
            val tip = ((at - 1.5f) * 120f).coerceIn(0f, 95f)
            val fall = ((at - 2.3f) * 1.5f).coerceAtLeast(0f)
            rot(tip, 1.75f, 1.0f) { slab(1.55f, 0.55f + fall, 1.95f, 1.0f + fall, Blue, corner = 0.06f) }
            if (at > 2.2f && at < 3.2f) text("CLINK", 2.2f, 0.2f, 0.4f, Color.White)
        }
        Activity.PRANK -> {
            val squish = abs(sin(tt * 5f))
            egg(0f, 1.0f, 1.6f, 0.3f - 0.12f * squish, Pink)
            if (squish < 0.25f) text("PFFT", 1.5f, 0.6f, 0.45f, Color.White)
        }
        Activity.PEEK -> {
            val up = 0.4f * (0.5f + 0.5f * sin(tt * 0.8f))
            slab(-1.2f, -0.05f + up, 1.2f, 1.05f, Tan, corner = 0.03f)
            poly(Color(0xFFC49A62), -1.2f, -0.05f + up, -0.6f, -0.35f + up, 0f, -0.05f + up)
            line(-1.2f, 0.45f + up * 0.5f, 1.2f, 0.45f + up * 0.5f, Wood, 0.8f, 0.5f)
        }
        Activity.ROCKING -> {
            curve(-1.4f, 0.95f, 0f, 1.35f, 1.4f, 0.95f, Wood, 2.4f)
            line(-1.25f, 0.95f, -1.35f, -0.9f, Wood, 2.4f)
            line(-1.35f, -0.9f, -1.0f, -1.05f, Wood, 2.4f)
        }
        Activity.KNIT -> {
            dot(1.5f, 0.78f, 0.24f, Pink)
            curve(1.3f, 0.75f, 1.6f, 0.6f, 1.55f, 0.95f, Color.White, 0.6f, 0.6f)
            val k = 6f * sin(tt * 7f)
            rot(k, 0.2f, 0.4f) { line(-0.4f, 0.2f, 0.7f, 0.6f, Steel, 1.2f) }
            rot(-k, 0.2f, 0.4f) { line(0.8f, 0.2f, -0.3f, 0.6f, Steel, 1.2f) }
            curve(0.2f, 0.4f, 0.8f, 0.9f, 1.3f, 0.75f, Pink, 0.8f)
        }
        Activity.PARADE -> {
            line(1.05f, 0.25f, 1.2f, -1.8f, Wood, 1.4f)
            val w = 0.08f * sin(tt * 6f)
            poly(Red, 1.2f, -1.8f, 1.85f, -1.65f + w, 1.2f, -1.4f)
        }
    }
}

private fun Ctx.heart(x0: Float, y0: Float, s: Float, color: Color) {
    dot(x0 - s * 0.5f, y0 - s * 0.2f, s * 0.55f, color)
    dot(x0 + s * 0.5f, y0 - s * 0.2f, s * 0.55f, color)
    poly(color, x0 - s * 1.02f, y0 - s * 0.05f, x0 + s * 1.02f, y0 - s * 0.05f, x0, y0 + s * 1.1f)
}

private fun Ctx.star(x0: Float, y0: Float, s: Float, color: Color) {
    val pts = FloatArray(20)
    for (i in 0 until 10) {
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        val rad = if (i % 2 == 0) s else s * 0.45f
        pts[i * 2] = x0 + cos(a) * rad
        pts[i * 2 + 1] = y0 + sin(a) * rad
    }
    poly(color, *pts)
}

private fun Ctx.notes(x0: Float, y0: Float) {
    for (i in 0 until 2) {
        val q = (t * 0.5f + i * 0.5f) % 1f
        val nx = x0 + i * 0.4f + 0.15f * sin(q * 7f)
        val ny = y0 - q * 1.2f
        dot(nx, ny, 0.1f, Color.White, 1f - q)
        line(nx + 0.09f, ny, nx + 0.09f, ny - 0.38f, Color.White, 1.1f, 1f - q)
    }
}

private fun Ctx.steam(x0: Float, y0: Float) {
    for (i in 0 until 2) {
        val q = (t * 0.6f + i * 0.5f) % 1f
        curve(x0 + 0.1f * i, y0 - q * 0.6f, x0 + 0.18f + 0.1f * i, y0 - 0.2f - q * 0.6f, x0 + 0.1f * i, y0 - 0.4f - q * 0.6f, Color.White, 1f, 0.6f * (1f - q))
    }
}

private fun Ctx.sparkles(x0: Float, y0: Float) {
    for (i in 0 until 3) {
        val q = (t * 1.2f + i / 3f) % 1f
        star(x0 + 0.3f * cos(i * 2.1f), y0 - q * 0.5f + 0.2f * sin(i * 1.7f), 0.1f * sin(q * PI.toFloat()), Color.White)
    }
}
