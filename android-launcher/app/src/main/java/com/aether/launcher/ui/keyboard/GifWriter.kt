package com.aether.launcher.ui.keyboard

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Writes an animated GIF: frames of ARGB pixels, all the same size, looping forever. One palette
 * of up to 255 colors is picked for the whole animation from the colors used most, and the last
 * entry is see-through for pixels that are mostly transparent.
 */
object GifWriter {
    /** [frames] of [width] x [height] ARGB pixels, each shown for [delayMs]. */
    fun write(out: OutputStream, frames: List<IntArray>, width: Int, height: Int, delayMs: Int) {
        require(width in 1..0xFFFF && height in 1..0xFFFF && frames.isNotEmpty())
        val palette = palette(frames)
        val transparent = palette.size
        val lookup = IntArray(BUCKETS) { -1 }
        val clear = frames.any { f -> f.any { (it ushr 24) < 128 } }

        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        short(out, width)
        short(out, height)
        out.write(0xF7) // A global table of 256 colors.
        out.write(transparent)
        out.write(0)
        for (i in 0 until 256) {
            val c = palette.getOrElse(i) { 0 }
            out.write((c shr 16) and 0xFF)
            out.write((c shr 8) and 0xFF)
            out.write(c and 0xFF)
        }
        // Loop forever.
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3, 1, 0, 0, 0))

        val delay = (delayMs / 10).coerceIn(2, 0xFFFF)
        val indices = ByteArray(width * height)
        for (frame in frames) {
            require(frame.size == width * height)
            for (i in frame.indices) {
                val c = frame[i]
                indices[i] = (if ((c ushr 24) < 128) transparent else nearest(c, palette, lookup)).toByte()
            }
            // Each frame clears to see-through before the next, so moving parts leave no trail.
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 4, (if (clear) 0x09 else 0x04).toByte()))
            short(out, delay)
            out.write(transparent)
            out.write(0)
            out.write(0x2C)
            short(out, 0)
            short(out, 0)
            short(out, width)
            short(out, height)
            out.write(0)
            lzw(indices, out)
        }
        out.write(0x3B)
    }

    fun bytes(frames: List<IntArray>, width: Int, height: Int, delayMs: Int): ByteArray =
        ByteArrayOutputStream().also { write(it, frames, width, height, delayMs) }.toByteArray()

    /** Colors are counted in 32 shades a channel. */
    private const val BUCKETS = 32 * 32 * 32

    private fun bucket(c: Int) = (((c shr 19) and 0x1F) shl 10) or (((c shr 11) and 0x1F) shl 5) or ((c shr 3) and 0x1F)

    /** The 255 most used colors (averaged in their shade), RGB. */
    internal fun palette(frames: List<IntArray>): IntArray {
        val count = IntArray(BUCKETS)
        val r = LongArray(BUCKETS)
        val g = LongArray(BUCKETS)
        val b = LongArray(BUCKETS)
        for (f in frames) for (c in f) {
            if ((c ushr 24) < 128) continue
            val k = bucket(c)
            count[k]++
            r[k] += ((c shr 16) and 0xFF).toLong()
            g[k] += ((c shr 8) and 0xFF).toLong()
            b[k] += (c and 0xFF).toLong()
        }
        val used = (0 until BUCKETS).filter { count[it] > 0 }.sortedByDescending { count[it] }.take(255)
        if (used.isEmpty()) return intArrayOf(0)
        return IntArray(used.size) { i ->
            val k = used[i]
            val n = count[k]
            ((r[k] / n).toInt() shl 16) or ((g[k] / n).toInt() shl 8) or (b[k] / n).toInt()
        }
    }

    private fun nearest(c: Int, palette: IntArray, lookup: IntArray): Int {
        val k = bucket(c)
        val known = lookup[k]
        if (known >= 0) return known
        val cr = (c shr 16) and 0xFF
        val cg = (c shr 8) and 0xFF
        val cb = c and 0xFF
        var best = 0
        var bestD = Int.MAX_VALUE
        for (i in palette.indices) {
            val p = palette[i]
            val dr = ((p shr 16) and 0xFF) - cr
            val dg = ((p shr 8) and 0xFF) - cg
            val db = (p and 0xFF) - cb
            val dist = dr * dr * 3 + dg * dg * 4 + db * db * 2
            if (dist < bestD) {
                bestD = dist
                best = i
            }
        }
        lookup[k] = best
        return best
    }

    private fun short(out: OutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    /** LZW-packs 8-bit [indices] into GIF data blocks. */
    private fun lzw(indices: ByteArray, out: OutputStream) {
        val minCode = 8
        val clear = 1 shl minCode
        val end = clear + 1
        val bits = Bits(out)
        out.write(minCode)
        var size = minCode + 1
        var next = end + 1
        val table = HashMap<Int, Int>(8192)
        bits.put(clear, size)
        var prefix = indices[0].toInt() and 0xFF
        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val code = table[key]
            if (code != null) {
                prefix = code
                continue
            }
            bits.put(prefix, size)
            if (next < 4096) {
                table[key] = next++
                if (next > (1 shl size) && size < 12) size++
            } else {
                bits.put(clear, size)
                table.clear()
                size = minCode + 1
                next = end + 1
            }
            prefix = k
        }
        bits.put(prefix, size)
        bits.put(end, size)
        bits.flush()
        out.write(0)
    }

    /** Codes, least significant bit first, in blocks of up to 255 bytes. */
    private class Bits(val out: OutputStream) {
        private var acc = 0L
        private var n = 0
        private val block = ByteArray(255)
        private var len = 0

        fun put(code: Int, size: Int) {
            acc = acc or (code.toLong() shl n)
            n += size
            while (n >= 8) {
                byte((acc and 0xFF).toInt())
                acc = acc ushr 8
                n -= 8
            }
        }

        fun flush() {
            if (n > 0) byte((acc and 0xFF).toInt())
            acc = 0
            n = 0
            if (len > 0) {
                out.write(len)
                out.write(block, 0, len)
                len = 0
            }
        }

        private fun byte(b: Int) {
            block[len++] = b.toByte()
            if (len == 255) {
                out.write(255)
                out.write(block, 0, 255)
                len = 0
            }
        }
    }
}
