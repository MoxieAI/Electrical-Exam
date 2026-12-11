package com.aether.launcher.system

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/**
 * The swipe trail over other apps. Android never tells another app where a finger is, only that
 * something scrolled, by how much and where it sits on screen, so this draws the swipe that
 * would have made that scroll: it starts where a thumb would be, runs against the content as
 * far as the content moved (bowing a little, the way a thumb arcs), keeps going while the
 * scroll keeps reporting, and ends when it stops.
 */
internal class ScrollStroke(private val density: Float) {
    private var start = Offset.Zero
    private var head = Offset.Zero
    private var target = Offset.Zero
    private var dir = Offset.Zero
    private var travelled = 0f
    private var room = 0f
    private var last = 0L

    /** A stroke is being drawn. */
    var active = false
        private set

    /**
     * The content in [left]..[right] × [top]..[bottom] (screen pixels) scrolled by [dx], [dy]
     * at [now] (ms). Returns true when this starts a new stroke.
     */
    fun scrolled(left: Float, top: Float, right: Float, bottom: Float, dx: Int, dy: Int, now: Long): Boolean {
        val w = right - left
        val h = bottom - top
        if (w <= 0f || h <= 0f) return false
        // Apps that don't say how far count as a short push the way the stroke already goes (or up).
        val unknown = (dx == 0 && dy == 0) || (dx == -1 && dy == -1)
        // The finger moves against the content.
        val mx = if (unknown) 0f else -dx.toFloat()
        val my = if (unknown) (if (active) dir.y.takeIf { it != 0f } ?: -1f else -1f) * 24f * density else -dy.toFloat()
        val vertical = abs(my) >= abs(mx)
        val way = if (vertical) Offset(0f, sign(my)) else Offset(sign(mx), 0f)
        val moved = if (vertical) abs(my) else abs(mx)
        val fresh = !active || now - last > GAP_MS || way != dir
        if (fresh) {
            dir = way
            val span = if (vertical) h else w
            room = min((span * 0.6f).coerceIn(90f * density, 440f * density), span * 0.85f)
            start = if (vertical) {
                // A thumb works right of center.
                Offset(left + w * 0.64f, top + h * 0.5f - way.y * room / 2f)
            } else {
                Offset(left + w * 0.5f - way.x * room / 2f, top + h * 0.56f)
            }
            head = start
            target = start
            travelled = 0f
            active = true
        }
        last = now
        val left2 = room - travelled
        if (left2 > 0f) {
            // A fling's big first report is capped; the stroke never runs past its room.
            val step = min(moved.coerceIn(4f * density, MAX_STEP_DP * density), left2)
            target += dir * step
            travelled += step
        }
        return fresh
    }

    /**
     * The next point to draw, a frame on from the last: the head eases toward where the scroll
     * has got to. Null once the scroll has stopped and the head has caught up: lift then.
     */
    fun step(now: Long): Offset? {
        if (!active) return null
        val gap = target - head
        if (gap.getDistance() < 1f) {
            if (now - last > END_MS) {
                active = false
                return null
            }
            head = target
        } else {
            head += gap * EASE
        }
        val p = ((head - start).getDistance() / room).coerceIn(0f, 1f)
        // Bow to the thumb's side, most in the middle of the stroke.
        val side = Offset(-dir.y, dir.x).let { if (it.x < 0f || it.y < 0f) -it else it }
        return head + side * (sin(p * PI.toFloat()) * BOW_DP * density)
    }

    companion object {
        /** A pause longer than this (ms) between scroll reports starts a new stroke. */
        const val GAP_MS = 260L

        /** The stroke ends this long (ms) after the last report. */
        const val END_MS = 140L

        private const val MAX_STEP_DP = 120f
        private const val BOW_DP = 14f
        private const val EASE = 0.3f
    }
}
