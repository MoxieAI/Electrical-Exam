package com.aether.launcher

import com.aether.launcher.ui.keyboard.GlideTyping
import com.aether.launcher.ui.keyboard.KeyCenters
import com.aether.launcher.ui.keyboard.Lexicon
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

/** Glide typing with drawn swipes: steady, wobbly, and cutting corners. */
class GlideTest {
    companion object {
        lateinit var lexicon: Lexicon
        val keys = KeyCenters.qwerty(keyWidth = 108f, rowHeight = 150f)

        @BeforeClass
        @JvmStatic
        fun load() {
            lexicon = Lexicon.read(File("src/main/assets/words/en.txt").inputStream())
        }

        /**
         * A finger sliding through [word]'s keys at a steady speed: a point every 12 pixels, corners
         * rounded off over [round] points either side, and a slow wobble of [wobble] key widths.
         */
        fun swipe(word: String, wobble: Float = 0f, round: Int = 0, phase: Float = 0f): Pair<FloatArray, FloatArray> {
            val seq = GlideTyping.collapse(Lexicon.fold(word))
            val xs = ArrayList<Float>()
            val ys = ArrayList<Float>()
            for (k in 0 until seq.length - 1) {
                val a = seq[k]
                val b = seq[k + 1]
                val steps = maxOf(1, (hypot(keys.x(b) - keys.x(a), keys.y(b) - keys.y(a)) / 12f).toInt())
                for (s in 0 until steps) {
                    val t = s / steps.toFloat()
                    xs += keys.x(a) + (keys.x(b) - keys.x(a)) * t
                    ys += keys.y(a) + (keys.y(b) - keys.y(a)) * t
                }
            }
            xs += keys.x(seq.last())
            ys += keys.y(seq.last())
            fun smooth(v: List<Float>) = v.indices.map { i ->
                (maxOf(0, i - round)..minOf(v.lastIndex, i + round)).map { v[it] }.average().toFloat()
            }
            val sx = smooth(xs)
            val sy = smooth(ys)
            val amp = wobble * keys.keyWidth
            return FloatArray(sx.size) { sx[it] + amp * sin(phase + it * 0.05f) } to
                FloatArray(sy.size) { sy[it] + amp * cos(phase * 1.3f + it * 0.045f) }
        }

        val words = (
            "to of in is it on be at me my we he so no up do go hi ok yes now how why who where hello the keyboard " +
                "glide quick brown jumps world phone love you thanks good morning what are doing tonight awesome see " +
                "dinner later because people just think going really little"
            ).split(" ")
    }

    private val glide get() = GlideTyping(lexicon)

    @Test
    fun cleanSwipesSpellTheWord() {
        val g = glide
        words.forEach { w ->
            val (x, y) = swipe(w)
            assertEquals(w, g.decode(x, y, keys).firstOrNull())
        }
    }

    @Test
    fun wobblyCornerCuttingSwipesStillWork() {
        val g = glide
        var right = 0
        var close = 0
        words.forEachIndexed { i, w ->
            val (x, y) = swipe(w, wobble = 0.2f, round = 4, phase = i * 0.7f)
            val got = g.decode(x, y, keys)
            if (got.firstOrNull() == w) right++
            if (w in got.take(3)) close++
        }
        assertTrue("$right of ${words.size} first", right >= words.size * 0.9)
        assertTrue("$close of ${words.size} in the strip", close >= words.size - 1)
    }

    @Test
    fun doubleLettersAndApostrophesComeBack() {
        val g = glide
        val (x, y) = swipe("hello")
        assertEquals("hello", g.decode(x, y, keys).first())
        val (dx, dy) = swipe("dont")
        assertEquals("don't", g.decode(dx, dy, keys).first())
    }

    @Test
    fun yourOwnWordsGlideToo() {
        val g = glide
        val (x, y) = swipe("zorblax")
        assertTrue("zorblax" !in g.decode(x, y, keys))
        g.mine = listOf("zorblax")
        assertEquals("zorblax", g.decode(x, y, keys).first())
    }

    @Test
    fun aTapOrNothingIsNotAWord() {
        val g = glide
        assertTrue(g.decode(floatArrayOf(10f), floatArrayOf(10f), keys).isEmpty())
        assertTrue(g.decode(floatArrayOf(100f, 104f, 108f), floatArrayOf(75f, 76f, 75f), keys).isEmpty())
        assertTrue(g.decode(FloatArray(0), FloatArray(0), keys).isEmpty())
    }

    @Test
    fun resamplingEvensOutThePath() {
        val ox = FloatArray(5)
        val oy = FloatArray(5)
        GlideTyping.resample(floatArrayOf(0f, 1f, 4f), floatArrayOf(0f, 0f, 0f), 5, ox, oy)
        assertArrayEquals(floatArrayOf(0f, 1f, 2f, 3f, 4f), ox, 1e-4f)
        GlideTyping.resample(floatArrayOf(3f), floatArrayOf(2f), 5, ox, oy)
        assertTrue(ox.all { it == 3f } && oy.all { it == 2f })
        assertEquals("helo", GlideTyping.collapse("hello"))
    }

    @Test
    fun itIsQuick() {
        val g = glide
        val (x, y) = swipe("keyboard", wobble = 0.15f, round = 3)
        repeat(3) { g.decode(x, y, keys) }
        val start = System.nanoTime()
        repeat(10) { g.decode(x, y, keys) }
        val ms = (System.nanoTime() - start) / 10 / 1_000_000.0
        assertTrue("took $ms ms", ms < 80.0)
    }
}
