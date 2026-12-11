package com.aether.launcher

import androidx.compose.ui.geometry.Offset
import com.aether.launcher.system.ScrollStroke
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The swipe trail over other apps, drawn from scroll reports alone. */
class ScrollStrokeTest {
    private val d = 2.75f

    // A full-screen list, like a chat or a feed.
    private val left = 0f
    private val top = 200f
    private val right = 1080f
    private val bottom = 2200f

    /** Runs a scroll that reports [deltas] every 100 ms, drawing a frame every 16 ms; returns the points drawn. */
    private fun run(stroke: ScrollStroke, deltas: List<Pair<Int, Int>>, from: Long = 0L): List<Offset> {
        val points = mutableListOf<Offset>()
        var t = from
        deltas.forEach { (dx, dy) ->
            stroke.scrolled(left, top, right, bottom, dx, dy, t)
            repeat(6) {
                stroke.step(t)?.let { points += it }
                t += 16
            }
            t += 4
        }
        while (true) {
            val p = stroke.step(t) ?: break
            points += p
            t += 16
            if (t - from > 10_000) break
        }
        return points
    }

    @Test
    fun scrollingDownDrawsAThumbGoingUp() {
        val pts = run(ScrollStroke(d), List(6) { 0 to 120 })
        assertTrue(pts.size > 20)
        val first = pts.first()
        val last = pts.last()
        // Content went down the page, so the finger went up it.
        assertTrue(last.y < first.y - 300f)
        // In the thumb's half of the screen, and on the screen.
        assertTrue(pts.all { it.x > right * 0.5f && it.x < right && it.y > top && it.y < bottom })
        // Smooth: no jumps between frames.
        assertTrue(pts.zipWithNext().all { (a, b) -> (b - a).getDistance() < 140f * d })
        // A thumb arcs: the middle bows out to the side.
        val mid = pts[pts.size / 2]
        assertTrue(mid.x > first.x + 4f)
    }

    @Test
    fun scrollingBackUpDrawsItDown() {
        val pts = run(ScrollStroke(d), List(4) { 0 to -90 })
        assertTrue(pts.last().y > pts.first().y + 150f)
    }

    @Test
    fun sidewaysScrollsGoSideways() {
        val pts = run(ScrollStroke(d), List(4) { 200 to 0 })
        assertTrue(pts.last().x < pts.first().x - 300f)
    }

    @Test
    fun aFlingNeverRunsOffItsList() {
        // A hard fling reports huge jumps for a long time.
        val pts = run(ScrollStroke(d), List(40) { 0 to 900 })
        assertTrue(pts.all { it.y > top && it.y < bottom })
        assertTrue(pts.first().y - pts.last().y < (bottom - top) * 0.86f)
    }

    @Test
    fun itEndsWhenTheScrollStops() {
        val s = ScrollStroke(d)
        assertTrue(s.scrolled(left, top, right, bottom, 0, 50, 0L))
        assertTrue(s.active)
        // Reports close together keep the same stroke going.
        assertFalse(s.scrolled(left, top, right, bottom, 0, 50, 100L))
        var t = 100L
        while (s.step(t) != null) t += 16
        assertFalse(s.active)
        assertTrue(t - 100L >= ScrollStroke.END_MS)
        assertNull(s.step(t + 16))
        // The next scroll is a new swipe.
        assertTrue(s.scrolled(left, top, right, bottom, 0, 50, t + 1000))
    }

    @Test
    fun turningAroundStartsANewSwipe() {
        val s = ScrollStroke(d)
        assertTrue(s.scrolled(left, top, right, bottom, 0, 80, 0L))
        assertTrue(s.scrolled(left, top, right, bottom, 0, -80, 100L))
    }

    @Test
    fun appsThatDontSayHowFarStillGetATrail() {
        val pts = run(ScrollStroke(d), List(3) { -1 to -1 })
        assertTrue(pts.isNotEmpty())
        assertTrue(pts.last().y < pts.first().y)
    }

    @Test
    fun nothingForANothingSizedView() {
        val s = ScrollStroke(d)
        assertFalse(s.scrolled(10f, 10f, 10f, 10f, 0, 50, 0L))
        assertNull(s.step(0L))
    }
}
