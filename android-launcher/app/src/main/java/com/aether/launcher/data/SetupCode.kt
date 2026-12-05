package com.aether.launcher.data

/**
 * Share codes: the whole look in a short string like `DRIP-4G0M-81ZX-K8QP`, small enough to
 * paste in a chat or a video caption.
 *
 * Version 2 packs every choice into fixed-width bit fields (material, background, motion,
 * taps, clock font, text font, clock style, overlay, then on/off flags) followed by an
 * 8-bit checksum, all written in Crockford base32 (no I, L, O or U, so it survives being
 * typed by hand). Version 1 codes from the first build still decode. Values a newer
 * version adds fall back to the defaults.
 */
object SetupCode {
    private const val PREFIX = "DRIP"
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    // Bit widths of the version 2 fields, in order. Never change these; add a version 3 instead.
    private const val W_VERSION = 4
    private val FIELD_WIDTHS = intArrayOf(5, 4, 4, 5, 5, 4, 4, 4) // material..screenFx
    private const val W_FLAGS = 12

    fun encode(s: LauncherSettings): String {
        var bits = 0L
        var count = 0
        fun put(value: Int, width: Int) {
            require(value in 0 until (1 shl width)) { "value $value doesn't fit in $width bits" }
            bits = (bits shl width) or value.toLong()
            count += width
        }
        put(2, W_VERSION)
        val fields = intArrayOf(
            s.material.ordinal, s.theme.ordinal, s.iconMotion.ordinal, s.touchFx.ordinal,
            s.clockFont.ordinal, s.textFont.ordinal, s.clockStyle.ordinal, s.screenFx.ordinal,
        )
        fields.forEachIndexed { i, v -> put(v, FIELD_WIDTHS[i]) }
        put(flagsOf(s), W_FLAGS)
        val check = checksum(bits, count)
        put(check, 8)
        return PREFIX + "-" + toBase32(bits, count).chunked(4).joinToString("-")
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
        if (cleaned.length != 12) return null
        val first = ALPHABET.indexOf(cleaned[0])
        return when (first shr 1) {
            0 -> decodeV1(cleaned)
            2 -> decodeV2(cleaned)
            else -> null
        }
    }

    private fun decodeV2(text: String): LauncherSettings? {
        val total = W_VERSION + FIELD_WIDTHS.sum() + W_FLAGS + 8
        var bits = 0L
        for (c in text) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) return null
            bits = (bits shl 5) or v.toLong()
        }
        val pad = text.length * 5 - total
        // Padding bits are always zero; anything else is a typo the checksum can't see.
        if (bits and ((1L shl pad) - 1) != 0L) return null
        bits = bits shr pad
        var remaining = total
        fun take(width: Int): Int {
            remaining -= width
            return ((bits shr remaining) and ((1L shl width) - 1)).toInt()
        }
        val payloadBits = bits shr 8
        if ((bits and 0xFF).toInt() != checksum(payloadBits, total - 8)) return null
        if (take(W_VERSION) != 2) return null
        val f = IntArray(FIELD_WIDTHS.size) { take(FIELD_WIDTHS[it]) }
        val flags = take(W_FLAGS)
        val d = LauncherSettings()
        return withFlags(
            LauncherSettings(
                material = IconMaterial.entries.getOrNull(f[0]) ?: d.material,
                theme = ThemeMode.entries.getOrNull(f[1]) ?: d.theme,
                iconMotion = IconMotion.entries.getOrNull(f[2]) ?: d.iconMotion,
                touchFx = TouchFx.entries.getOrNull(f[3]) ?: d.touchFx,
                clockFont = ClockFont.entries.getOrNull(f[4]) ?: d.clockFont,
                textFont = TextFont.entries.getOrNull(f[5]) ?: d.textFont,
                clockStyle = ClockStyle.entries.getOrNull(f[6]) ?: d.clockStyle,
                screenFx = ScreenFx.entries.getOrNull(f[7]) ?: d.screenFx,
            ),
            flags,
        )
    }

    private fun flagList(s: LauncherSettings) = listOf(
        s.drips, s.sparkles, s.glowRings, s.buddy, s.parallax, s.trails, s.showLabels,
        s.crits, s.notificationFx, s.richHaptics,
    )

    private fun flagsOf(s: LauncherSettings) =
        flagList(s).foldIndexed(0) { i, acc, on -> if (on) acc or (1 shl i) else acc }

    private fun withFlags(s: LauncherSettings, flags: Int): LauncherSettings {
        fun flag(i: Int) = flags and (1 shl i) != 0
        return s.copy(
            drips = flag(0), sparkles = flag(1), glowRings = flag(2), buddy = flag(3), parallax = flag(4),
            trails = flag(5), showLabels = flag(6), crits = flag(7), notificationFx = flag(8), richHaptics = flag(9),
        )
    }

    private fun checksum(bits: Long, count: Int): Int {
        var acc = 0x5A
        var i = 0
        var remaining = count
        while (remaining > 0) {
            val width = minOf(8, remaining)
            remaining -= width
            val chunk = ((bits shr remaining) and ((1L shl width) - 1)).toInt()
            acc = (acc * 31 + chunk * (i + 7)) and 0xFF
            i++
        }
        return acc
    }

    private fun toBase32(bits: Long, count: Int): String {
        val padded = (count + 4) / 5 * 5
        val value = bits shl (padded - count)
        val out = StringBuilder()
        var remaining = padded
        while (remaining > 0) {
            remaining -= 5
            out.append(ALPHABET[((value shr remaining) and 31).toInt()])
        }
        return out.toString()
    }

    // ---- Version 1 (first build): seven whole bytes. ----

    private fun decodeV1(text: String): LauncherSettings? {
        val bytes = ArrayList<Int>()
        var buffer = 0
        var bits = 0
        for (c in text) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) return null
            buffer = (buffer shl 5) or v
            bits += 5
            if (bits >= 8) {
                bits -= 8
                bytes += (buffer shr bits) and 0xFF
            }
        }
        if (bytes.size < 7) return null
        val body = bytes.subList(0, 6).toIntArray()
        val check = body.foldIndexed(0x5A) { i, acc, b -> (acc * 31 + b * (i + 7)) and 0xFF }
        if (bytes[6] != check || body[0] != 1) return null
        val d = LauncherSettings()
        return withFlags(
            d.copy(
                material = IconMaterial.entries.getOrNull(body[1]) ?: d.material,
                theme = ThemeMode.entries.getOrNull(body[2]) ?: d.theme,
                iconMotion = IconMotion.entries.getOrNull(body[3]) ?: d.iconMotion,
                touchFx = TouchFx.entries.getOrNull(body[4]) ?: d.touchFx,
            ),
            // Version 1 had no crit, notification or haptic flags: keep their defaults on.
            body[5] or (0b111 shl 7),
        )
    }
}
