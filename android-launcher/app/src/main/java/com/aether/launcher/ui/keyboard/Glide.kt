package com.aether.launcher.ui.keyboard

import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

/** Where the letter keys are, in pixels, and how wide one key is. */
class KeyCenters(val keyWidth: Float) {
    private val x = FloatArray(26) { Float.NaN }
    private val y = FloatArray(26) { Float.NaN }

    fun put(c: Char, cx: Float, cy: Float) {
        val l = c.lowercaseChar()
        if (l !in 'a'..'z') return
        x[l - 'a'] = cx
        y[l - 'a'] = cy
    }

    fun has(c: Char) = c in 'a'..'z' && !x[c - 'a'].isNaN()

    fun x(c: Char) = x[c - 'a']

    fun y(c: Char) = y[c - 'a']

    /** The letters whose keys are closest to ([px], [py]), nearest first, no farther than [radius] key widths (always at least one). */
    fun nearest(px: Float, py: Float, count: Int, radius: Float): List<Char> {
        val all = ('a'..'z').filter { has(it) }.sortedBy { hypot(x(it) - px, y(it) - py) }
        val inside = all.filter { hypot(x(it) - px, y(it) - py) <= radius * keyWidth }.take(count)
        return inside.ifEmpty { all.take(1) }
    }

    companion object {
        /** A plain QWERTY phone layout, for tests and previews. */
        fun qwerty(keyWidth: Float, rowHeight: Float): KeyCenters {
            val k = KeyCenters(keyWidth)
            listOf("qwertyuiop" to 0.5f, "asdfghjkl" to 1f, "zxcvbnm" to 2f).forEachIndexed { r, (row, start) ->
                row.forEachIndexed { i, c -> k.put(c, (start + i) * keyWidth, (r + 0.5f) * rowHeight) }
            }
            return k
        }
    }
}

/**
 * Glide typing: slide through the letters of a word without lifting and get the word.
 *
 * The swipe is evened out into points along its length, then compared with the path a word
 * would draw from key to key (doubled letters drawn once). Only words that start and end near
 * where the swipe does, and whose every letter the swipe passes close to, in order, are
 * scored: how far, on average, the swipe strays from the word's path (matched up by dynamic
 * time warping, so speed and corner-cutting don't matter) and how far its ends miss the first
 * and last keys, weighed against how common the word is.
 */
class GlideTyping(private val lexicon: Lexicon) {
    var blockRude = true

    /** Your own words, from the spell checker. */
    var mine: Collection<String> = emptyList()

    /** Words the swipe through ([xs], [ys]) could be, best first. Empty for a swipe too short to be one. */
    fun decode(xs: FloatArray, ys: FloatArray, keys: KeyCenters, limit: Int = 5): List<String> {
        val n = min(xs.size, ys.size)
        if (n < 2) return emptyList()
        val w = keys.keyWidth
        val gx = FloatArray(n) { xs[it] / w }
        val gy = FloatArray(n) { ys[it] / w }
        if (length(gx, gy) < 0.6f) return emptyList()
        val px = FloatArray(POINTS)
        val py = FloatArray(POINTS)
        resample(gx, gy, POINTS, px, py)
        val starts = keys.nearest(xs[0], ys[0], 3, END_RADIUS)
        val ends = keys.nearest(xs[n - 1], ys[n - 1], 3, END_RADIUS).toSet()
        val tx = FloatArray(POINTS)
        val ty = FloatArray(POINTS)
        val dtw = FloatArray(POINTS * POINTS)
        val scored = HashMap<String, Float>()

        fun consider(word: String, folded: String, zipf: Float) {
            if (folded.length < 2 || folded.last() !in ends || folded.any { !keys.has(it) }) return
            val seq = collapse(folded)
            if (seq.length < 2) return
            if (!passes(seq, keys, px, py)) return
            template(seq, keys, tx, ty)
            val loc = warp(px, py, tx, ty, dtw)
            // You start on the first key and let go on the last, so ends that miss count extra.
            val miss = slack(hypot(gx[0] - tx[0], gy[0] - ty[0])) + slack(hypot(gx[n - 1] - tx[POINTS - 1], gy[n - 1] - ty[POINTS - 1]))
            val score = loc * LOCATION_WEIGHT + miss * END_WEIGHT - zipf
            val had = scored[word]
            if (had == null || score < had) scored[word] = score
        }

        for (s in starts) {
            for (len in 2..Lexicon.LONGEST) {
                for (i in lexicon.bucket(s, len)) {
                    if (blockRude && lexicon.rude(i)) continue
                    consider(lexicon.word(i), lexicon.folded(i), lexicon.zipf(i))
                }
            }
        }
        for (m in mine) {
            val f = Lexicon.fold(m)
            if (f.firstOrNull() in starts) consider(m, f, MINE_ZIPF)
        }
        return scored.entries.sortedBy { it.value }.take(limit).map { it.key }
    }

    /** Whether the swipe comes close to every letter of [seq], in order. */
    private fun passes(seq: String, keys: KeyCenters, px: FloatArray, py: FloatArray): Boolean {
        val w = keys.keyWidth
        var at = 0
        for ((k, c) in seq.withIndex()) {
            val cx = keys.x(c) / w
            val cy = keys.y(c) / w
            // The last letter has to be near the end, not just passed on the way.
            val from = if (k == seq.lastIndex) maxOf(at, POINTS - POINTS / 4) else at
            var j = from
            while (j < POINTS && hypot(px[j] - cx, py[j] - cy) > PASS_RADIUS) j++
            if (j == POINTS) return false
            // Slide on to the closest point of this pass.
            while (j + 1 < POINTS && hypot(px[j + 1] - cx, py[j + 1] - cy) < hypot(px[j] - cx, py[j] - cy)) j++
            at = j
        }
        return true
    }

    /** The path a word draws on the keys, evened out into [POINTS] points. */
    private fun template(seq: String, keys: KeyCenters, tx: FloatArray, ty: FloatArray) {
        val w = keys.keyWidth
        val cx = FloatArray(seq.length) { keys.x(seq[it]) / w }
        val cy = FloatArray(seq.length) { keys.y(seq[it]) / w }
        resample(cx, cy, POINTS, tx, ty)
    }

    companion object {
        private const val POINTS = 40
        private const val END_RADIUS = 1.25f
        private const val PASS_RADIUS = 1.05f
        private const val LOCATION_WEIGHT = 9f
        private const val MINE_ZIPF = 4.6f
        private const val END_WEIGHT = 3f

        /** How far past a fifth of a key an end lands. */
        private fun slack(d: Float) = (d - 0.2f).coerceAtLeast(0f)

        /** "hello" glides as "helo": a double letter is one stop. */
        fun collapse(word: String): String {
            val b = StringBuilder(word.length)
            for (c in word) if (b.isEmpty() || b.last() != c) b.append(c)
            return b.toString()
        }

        fun length(x: FloatArray, y: FloatArray): Float {
            var total = 0f
            for (i in 1 until min(x.size, y.size)) total += hypot(x[i] - x[i - 1], y[i] - y[i - 1])
            return total
        }

        /** [count] points evenly spaced along the polyline ([x], [y]); a single point repeats. */
        fun resample(x: FloatArray, y: FloatArray, count: Int, outX: FloatArray, outY: FloatArray) {
            val n = min(x.size, y.size)
            val total = length(x, y)
            if (n == 1 || total <= 0f) {
                outX.fill(x[0])
                outY.fill(y[0])
                return
            }
            val step = total / (count - 1)
            outX[0] = x[0]
            outY[0] = y[0]
            var k = 1
            var seg = 1
            var travelled = 0f
            var ax = x[0]
            var ay = y[0]
            while (k < count - 1 && seg < n) {
                val bx = x[seg]
                val by = y[seg]
                val d = hypot(bx - ax, by - ay)
                val target = k * step
                if (travelled + d >= target && d > 0f) {
                    val t = (target - travelled) / d
                    outX[k] = ax + (bx - ax) * t
                    outY[k] = ay + (by - ay) * t
                    k++
                } else {
                    travelled += d
                    ax = bx
                    ay = by
                    seg++
                }
            }
            while (k < count) {
                outX[k] = x[n - 1]
                outY[k] = y[n - 1]
                k++
            }
        }

        /** Average distance between the swipe and a word's path, matched up by dynamic time warping. */
        internal fun warp(ax: FloatArray, ay: FloatArray, bx: FloatArray, by: FloatArray, scratch: FloatArray): Float {
            val n = ax.size
            val m = bx.size
            val inf = Float.MAX_VALUE
            for (i in 0 until n) {
                for (j in 0 until m) {
                    val dx = ax[i] - bx[j]
                    val dy = ay[i] - by[j]
                    val d = sqrt(dx * dx + dy * dy)
                    val best = when {
                        i == 0 && j == 0 -> 0f
                        i == 0 -> scratch[j - 1]
                        j == 0 -> scratch[(i - 1) * m]
                        else -> minOf(scratch[(i - 1) * m + j], scratch[i * m + j - 1], scratch[(i - 1) * m + j - 1])
                    }
                    scratch[i * m + j] = if (best == inf) inf else best + d
                }
            }
            return scratch[n * m - 1] / (n + m)
        }
    }
}
