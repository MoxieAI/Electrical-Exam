package com.aether.launcher.ui.keyboard

import android.content.Context
import android.provider.Settings
import com.aether.launcher.data.KeyMotion
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.motion.easeOutCubic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Row heights at Normal size, dp, the same as the phone's own keyboard: 54dp rows with 44dp keys
 * in them and 10dp between. The number row, when you turn it on, is a little shorter.
 */
internal const val LETTER_ROW = 54f
internal const val NUMBER_ROW = 46f
internal const val SPACE_ROW = 54f

/** The width of the phone screen the sizes here are for, dp: the usual phone at its usual display size. */
internal const val PHONE_WIDTH = 411f

/**
 * How much bigger everything on the keyboard is drawn on a screen [screenW] by [screenH] dp,
 * like the phone keyboard: in step with the screen's shorter side, so the keys take the same
 * share of it. A phone set to a smaller display size (say 480dp across) gets keys 17% bigger;
 * a small phone, a little smaller; never past [FIT_MIN] to [FIT_MAX].
 */
internal fun screenFit(screenW: Float, screenH: Float): Float {
    val side = minOf(screenW, screenH)
    if (side <= 0f) return 1f
    return (side / PHONE_WIDTH).coerceIn(FIT_MIN, FIT_MAX)
}

internal const val FIT_MIN = 0.85f
internal const val FIT_MAX = 1.3f

/** The strip of suggestions and tools over the keys, dp; a little slimmer sideways. */
internal const val STRIP = 44f
internal const val STRIP_SIDEWAYS = 38f

/** Room above and below the keys, dp. */
internal const val PAD_TOP = 0f
internal const val PAD_BOTTOM = 8f

/** The keys' edges, dp: in from the sides of the screen, and the half gaps around each key, across and up. */
internal const val KEY_PAD = 1.5f
internal const val KEY_GAP_X = 2.3f
internal const val KEY_GAP_Y = 5f

/**
 * How much bigger (or smaller) than base the keys come out, for your size choice ([size], percent)
 * on this screen ([screenW] by [screenH], dp), for keys that are [keysDp] tall at base.
 *
 * Held upright, Normal is the phone keyboard's own size on any phone, as long as the keys leave
 * half the screen for the app. Sideways, the keys and strip never take more than
 * [SIDEWAYS_SHARE] of the screen, so the app stays in view.
 */
internal fun keyScale(size: Int, screenW: Float, screenH: Float, keysDp: Float, stripDp: Float = STRIP): Float {
    if (screenH <= 0f || keysDp <= 0f) return size / 100f
    val sideways = screenW > screenH
    val room = screenH * (if (sideways) SIDEWAYS_SHARE else 0.52f) - stripDp
    return (size / 100f).coerceAtMost(room / keysDp).coerceAtLeast(0.5f)
}

/** How much of a sideways screen the keyboard may take: enough for keys you can hit, with the app still in view. */
internal const val SIDEWAYS_SHARE = 0.58f

/** How much taller than the keys the emoji, GIF, sticker and emoticon panels stand, dp, like the phone keyboard's. */
internal const val PANEL_LIFT = 106f

/** The most of an upright screen those panels take, so the message you're writing stays in view. */
internal const val PANEL_SHARE = 0.6f

/**
 * How much the emoji, GIF, sticker and emoticon panels rise above a keyboard [keyboardDp] tall
 * on this screen ([screenW] by [screenH], dp): [PANEL_LIFT] at [scale], held upright, never past
 * [PANEL_SHARE] of the screen; nothing sideways, where there's no room to spare.
 */
internal fun panelLift(keyboardDp: Float, screenW: Float, screenH: Float, scale: Float = 1f): Float {
    if (screenW > screenH || screenH <= 0f) return 0f
    return (PANEL_LIFT * scale).coerceAtMost(screenH * PANEL_SHARE - keyboardDp).coerceAtLeast(0f)
}

/** The phone's animations are turned off (Settings > Accessibility > Remove animations). */
internal fun reducedMotion(context: Context): Boolean =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)

/** How long a key keeps moving after it's let go, seconds. */
internal const val SETTLE = 0.7f

/** How a key is drawn this frame: moved, stretched, lit, or lifted over the keys around it. */
internal class KeyPose {
    var dy = 0f
    var sx = 1f
    var sy = 1f

    /** How lit the key is, 0 to 1. */
    var glow = 0f

    /** Drawn over its neighbors (popped up). */
    var over = false

    fun reset() {
        dy = 0f
        sx = 1f
        sy = 1f
        glow = 0f
        over = false
    }
}

/**
 * How a key moves in [motion]: [held] down since [sincePress] seconds, or let go [sinceRelease]
 * seconds ago. [amp] is 1 when you type slowly and less when you type fast, so quick keys stay
 * crisp; [capH] is the key's height. Writes into [out].
 */
internal fun posePress(motion: KeyMotion, held: Boolean, sincePress: Float, sinceRelease: Float, amp: Float, capH: Float, out: KeyPose) {
    out.reset()
    val r = sinceRelease
    val settling = !held && r in 0f..SETTLE
    if (!held && !settling) return
    when (motion) {
        // Pushed in, then a little bounce back.
        KeyMotion.SPRING -> {
            val s = if (held) {
                1f - 0.1f * amp * easeOutCubic(sincePress / 0.05f)
            } else if (r < 0.45f) {
                1f - 0.1f * amp * exp(-r * 11f) * cos(r * 26f)
            } else {
                1f
            }
            out.sx = s
            out.sy = s
        }
        // Squashes wide and low under your finger, then wobbles back, its bottom on the board.
        KeyMotion.JELLY -> {
            val e = if (held) {
                val k = (sincePress / 0.06f).coerceIn(0f, 1f)
                k + exp(-sincePress * 9f) * sin(sincePress * 34f) * 0.4f
            } else {
                exp(-r * 6f) * cos(r * 20f)
            }
            out.sx = 1f + 0.1f * amp * e
            out.sy = 1f - 0.13f * amp * e
            out.dy = capH * (1f - out.sy) / 2f
        }
        // Jumps up toward your finger, bigger, over the keys around it; drops back with a bump.
        KeyMotion.POP -> {
            val k = if (held) {
                easeOutBack((sincePress / 0.09f).coerceIn(0f, 1f))
            } else if (r < 0.3f) {
                (1f - r / 0.3f).let { it * it }
            } else {
                0f
            }
            val bump = if (!held && r in 0.3f..0.5f) 0.04f * sin((r - 0.3f) / 0.2f * PI.toFloat()) else 0f
            val s = 1f + 0.24f * amp * k - bump * amp
            out.sx = s
            out.sy = s
            out.dy = -capH * 0.7f * amp * k
            out.over = k > 0.01f
        }
        // Lights up; the light fades after you let go.
        KeyMotion.GLOW -> {
            out.glow = if (held) easeOutCubic(sincePress / 0.06f) else exp(-r * 5f) * (1f - r / SETTLE)
            val s = 1f - 0.03f * amp * out.glow
            out.sx = s
            out.sy = s
        }
        // A soft push; the wave it sends across the keys does the rest.
        KeyMotion.WAVE -> {
            val s = if (held) 1f - 0.07f * amp else if (r < 0.45f) 1f - 0.07f * amp * exp(-r * 9f) * cos(r * 18f) else 1f
            out.sx = s
            out.sy = s
        }
        // Barely moves.
        KeyMotion.STILL -> if (held) {
            out.sx = 0.98f
            out.sy = 0.98f
        }
    }
}

/** How much the keys move for how fast you type ([keysPerSecond]): all of it when slow, a bit over half when flying. */
internal fun typingAmp(keysPerSecond: Float): Float = 1f - 0.45f * (keysPerSecond / 8f).coerceIn(0f, 1f)

/**
 * How far into rising up a key is when the keyboard opens, 0 (not yet shown) to 1 (in place):
 * row by row from the top, left to right, [since] seconds after opening.
 */
internal fun riseIn(since: Float, row: Int, across: Float): Float =
    if (since < 0f) 1f else ((since - row * 0.05f - across * 0.06f) / 0.3f).coerceIn(0f, 1f)
