package com.aether.launcher.data

/**
 * Share codes: the whole look in a short string like `DRIP-4G0M-81ZX-K8`, small enough to
 * paste in a chat or a video caption.
 *
 * Layout: version, material, theme, icon motion, touch effect, a flags byte, then a
 * checksum, written in Crockford base32 (no I, L, O or U, so it survives being typed by
 * hand). Unknown values from a newer version fall back to the defaults.
 */
object SetupCode {
    private const val PREFIX = "DRIP"
    private const val VERSION = 1
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    fun encode(s: LauncherSettings): String {
        val flags = listOf(s.drips, s.sparkles, s.glowRings, s.buddy, s.parallax, s.trails, s.showLabels)
            .foldIndexed(0) { i, acc, on -> if (on) acc or (1 shl i) else acc }
        val body = intArrayOf(VERSION, s.material.ordinal, s.theme.ordinal, s.iconMotion.ordinal, s.touchFx.ordinal, flags)
        val bytes = body + checksum(body)
        val text = toBase32(bytes)
        return PREFIX + "-" + text.chunked(4).joinToString("-")
    }

    /** The settings in [code], or null if it isn't a valid code. */
    fun decode(code: String): LauncherSettings? {
        val cleaned = code.trim().uppercase()
            .removePrefix(PREFIX)
            .filter { it.isLetterOrDigit() }
            .map { c ->
                when (c) {
                    'O' -> '0'
                    'I', 'L' -> '1'
                    else -> c
                }
            }
            .joinToString("")
        if (cleaned.isEmpty()) return null
        val bytes = fromBase32(cleaned) ?: return null
        if (bytes.size < 7) return null
        val body = bytes.copyOfRange(0, 6)
        if (bytes[6] != checksum(body) || body[0] != VERSION) return null
        val flags = body[5]
        fun flag(i: Int) = flags and (1 shl i) != 0
        val defaults = LauncherSettings()
        return LauncherSettings(
            material = IconMaterial.entries.getOrNull(body[1]) ?: defaults.material,
            theme = ThemeMode.entries.getOrNull(body[2]) ?: defaults.theme,
            iconMotion = IconMotion.entries.getOrNull(body[3]) ?: defaults.iconMotion,
            touchFx = TouchFx.entries.getOrNull(body[4]) ?: defaults.touchFx,
            drips = flag(0),
            sparkles = flag(1),
            glowRings = flag(2),
            buddy = flag(3),
            parallax = flag(4),
            trails = flag(5),
            showLabels = flag(6),
        )
    }

    private fun checksum(body: IntArray): Int =
        body.foldIndexed(0x5A) { i, acc, b -> (acc * 31 + b * (i + 7)) and 0xFF }

    private fun toBase32(bytes: IntArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bits = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                out.append(ALPHABET[(buffer shr bits) and 31])
            }
        }
        if (bits > 0) out.append(ALPHABET[(buffer shl (5 - bits)) and 31])
        return out.toString()
    }

    private fun fromBase32(text: String): IntArray? {
        val out = ArrayList<Int>()
        var buffer = 0
        var bits = 0
        for (c in text) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) return null
            buffer = (buffer shl 5) or v
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out += (buffer shr bits) and 0xFF
            }
        }
        return out.toIntArray()
    }
}
