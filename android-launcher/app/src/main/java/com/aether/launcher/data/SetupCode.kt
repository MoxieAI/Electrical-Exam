package com.aether.launcher.data

import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.roundToInt

/**
 * Share codes: the whole look in a short string starting with `DRIP-`, small enough to
 * paste in a chat or a video caption.
 *
 * Every version packs its choices into fixed-width bit fields followed by an 8-bit
 * checksum, written in Crockford base32 (no I, L, O or U, so it survives being typed by
 * hand). Version 3 added the icon shape, the stack of icon effects, labels, the mood dial,
 * the click pack, the dock and the buddy. Version 4 widened the buddy fields for the whole
 * cast and added the buddy's personality, freedom, crew and voice. Version 5
 * added the second overlay, the finger trail, the page turn and the notification card skin.
 * Version 6 (the current one) widens the look fields for the seasonal worlds and adds the
 * clock and text faces as positions in the frozen Google Fonts index ([GoogleFonts]).
 * Codes from earlier builds still decode; values a newer version adds fall back to the defaults.
 */
object SetupCode {
    private const val PREFIX = "DRIP"
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    // Bit widths of the version 2 fields, in order. Never change these; add a version 3 instead.
    private const val W_VERSION = 4
    private val FIELD_WIDTHS = intArrayOf(5, 4, 4, 5, 5, 4, 4, 4) // material..screenFx
    private const val W_FLAGS = 12

    // Version 3: wide fields, so enums can keep growing without a new version.
    private val V3_WIDTHS = intArrayOf(
        6, 5, 5, 5, 6, 5, 5, 5, // material, theme, motion, touchFx, clockFont, textFont, clockStyle, screenFx
        4, 3, 2, 4, 5, 3, // shape, label style, label size, mood, click pack, dock
        6, 4, // buddy species, buddy art
    )
    private const val W_FLAGS3 = 16

    // Version 4: the buddy fields grow and the buddy life settings join; 32 flags.
    private val V4_WIDTHS = intArrayOf(
        6, 5, 5, 5, 6, 5, 5, 5,
        4, 3, 2, 4, 5, 3,
        8, 5, // buddy species, buddy art
        4, 2, 8, 8, 2, // personality, freedom, crew 2 and 3 (0 = none), voice
    )
    private const val W_FLAGS4 = 32

    // Version 5: the second overlay, trail, page turn and card skin join.
    private val V5_WIDTHS = V4_WIDTHS + intArrayOf(5, 5, 4, 4)

    // Version 6: wider look fields, plus the clock and text faces (Google index position + 1, 0 = none).
    private val V6_WIDTHS = intArrayOf(
        7, 7, 6, 7, 7, 7, 5, 7, // material, theme, motion, touchFx, clockFont, textFont, clockStyle, screenFx
        5, 3, 2, 4, 6, 4, // shape, label style, label size, mood, click pack, dock
        8, 6, // buddy species, buddy art
        4, 2, 8, 8, 2, // personality, freedom, crew 2 and 3, voice
        7, 6, 6, 6, // second overlay, trail, page turn, card skin
        12, 12, // clock face, text face
    )

    /** The mood dial is shared in 14 steps, so the middle (0.5) comes back exactly. */
    const val MOOD_STEPS = 14
    private const val W_ICON_FX = 32

    fun encode(s: LauncherSettings): String {
        var bits = java.math.BigInteger.ZERO
        var count = 0
        fun put(value: Long, width: Int) {
            require(value in 0 until (1L shl width)) { "value $value doesn't fit in $width bits" }
            bits = bits.shiftLeft(width).or(java.math.BigInteger.valueOf(value))
            count += width
        }
        put(6, W_VERSION)
        val fields = v5Fields(s) + intArrayOf(faceIndex(s.clockFace), faceIndex(s.textFace))
        fields.forEachIndexed { i, v -> put(v.toLong(), V6_WIDTHS[i]) }
        put(flagsOf(s).toLong() and 0xFFFFFFFFL, W_FLAGS4)
        put(s.iconFx.fold(0L) { acc, fx -> acc or (1L shl fx.ordinal) }, W_ICON_FX)
        put(crc8(bits, count).toLong(), 8)
        return PREFIX + "-" + toBase32(bits, count).chunked(4).joinToString("-")
    }

    /** A face's position in the Google index + 1; 0 for none, an imported file or an unknown family. */
    private fun faceIndex(face: String): Int =
        if (face.isEmpty() || Faces.isFile(face)) 0 else (GoogleFonts.indexOf(face) + 1).coerceIn(0, (1 shl 12) - 1)

    private fun faceAt(v: Int): String = if (v == 0) "" else GoogleFonts.at(v - 1)?.name.orEmpty()

    private fun v5Fields(s: LauncherSettings) =
        v4Fields(s) + intArrayOf(s.screenFx2.ordinal, s.trailFx.ordinal, s.pageFx.ordinal, s.cardSkin.ordinal)

    /** The version 5 code for [s], kept so tests can check those codes still decode. */
    internal fun encodeV5(s: LauncherSettings): String {
        var bits = java.math.BigInteger.ZERO
        var count = 0
        fun put(value: Long, width: Int) {
            require(value in 0 until (1L shl width)) { "value $value doesn't fit in $width bits" }
            bits = bits.shiftLeft(width).or(java.math.BigInteger.valueOf(value))
            count += width
        }
        put(5, W_VERSION)
        v5Fields(s).forEachIndexed { i, v -> put(v.toLong(), V5_WIDTHS[i]) }
        put(flagsOf(s).toLong() and 0x7FFFFFL, W_FLAGS4)
        put(s.iconFx.fold(0L) { acc, fx -> acc or (1L shl fx.ordinal) }, W_ICON_FX)
        put(checksum(bits, count).toLong(), 8)
        return PREFIX + "-" + toBase32(bits, count).chunked(4).joinToString("-")
    }

    private fun v4Fields(s: LauncherSettings) = intArrayOf(
        s.material.ordinal, s.theme.ordinal, s.iconMotion.ordinal, s.touchFx.ordinal,
        s.clockFont.ordinal, s.textFont.ordinal, s.clockStyle.ordinal, s.screenFx.ordinal,
        s.iconShape.ordinal, s.labelStyle.ordinal, s.labelSize.coerceIn(0, 2), (s.mood.coerceIn(0f, 1f) * MOOD_STEPS).roundSafe(),
        s.clickPack.ordinal, s.dockStyle.ordinal, s.buddySpecies.ordinal, s.buddyArt.ordinal,
        s.personality.ordinal, s.freedom.ordinal, (s.crew2?.ordinal ?: -1) + 1, (s.crew3?.ordinal ?: -1) + 1, s.voice.ordinal,
    )

    /** The version 4 code for [s], kept so tests can check those codes still decode. */
    internal fun encodeV4(s: LauncherSettings): String {
        var bits = java.math.BigInteger.ZERO
        var count = 0
        fun put(value: Long, width: Int) {
            require(value in 0 until (1L shl width)) { "value $value doesn't fit in $width bits" }
            bits = bits.shiftLeft(width).or(java.math.BigInteger.valueOf(value))
            count += width
        }
        put(4, W_VERSION)
        v4Fields(s).forEachIndexed { i, v -> put(v.toLong(), V4_WIDTHS[i]) }
        put(flagsOf(s).toLong() and 0x1FFFFFL, W_FLAGS4)
        put(s.iconFx.fold(0L) { acc, fx -> acc or (1L shl fx.ordinal) }, W_ICON_FX)
        put(checksum(bits, count).toLong(), 8)
        return PREFIX + "-" + toBase32(bits, count).chunked(4).joinToString("-")
    }

    /** The version 2 code for [s], kept so tests can check old codes still decode. */
    internal fun encodeV2(s: LauncherSettings): String {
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
        put(flagsOf(s) and ((1 shl W_FLAGS) - 1), W_FLAGS)
        val check = checksum(java.math.BigInteger.valueOf(bits), count)
        put(check, 8)
        return PREFIX + "-" + toBase32(java.math.BigInteger.valueOf(bits), count).chunked(4).joinToString("-")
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
        val first = ALPHABET.indexOf(cleaned[0])
        if (first < 0) return null
        return when (first shr 1) {
            0 -> if (cleaned.length == 12) decodeV1(cleaned) else null
            2 -> if (cleaned.length == 12) decodeV2(cleaned) else null
            3 -> if (cleaned.length == wideLength(3)) decodeWide(cleaned, 3) else null
            4 -> if (cleaned.length == wideLength(4)) decodeWide(cleaned, 4) else null
            5 -> if (cleaned.length == wideLength(5)) decodeWide(cleaned, 5) else null
            6 -> if (cleaned.length == wideLength(6)) decodeWide(cleaned, 6) else null
            else -> null
        }
    }

    private fun widths(version: Int) = when (version) {
        3 -> V3_WIDTHS
        4 -> V4_WIDTHS
        5 -> V5_WIDTHS
        else -> V6_WIDTHS
    }
    private fun flagWidth(version: Int) = if (version == 3) W_FLAGS3 else W_FLAGS4
    private fun wideTotal(version: Int) = W_VERSION + widths(version).sum() + flagWidth(version) + W_ICON_FX + 8
    private fun wideLength(version: Int) = (wideTotal(version) + 4) / 5

    /** Versions 3 to 6 share one layout: wide fields, flags, the icon effects and a checksum. */
    private fun decodeWide(text: String, version: Int): LauncherSettings? {
        val total = wideTotal(version)
        var bits = java.math.BigInteger.ZERO
        for (c in text) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) return null
            bits = bits.shiftLeft(5).or(java.math.BigInteger.valueOf(v.toLong()))
        }
        val pad = text.length * 5 - total
        if (bits.and(java.math.BigInteger.ONE.shiftLeft(pad).subtract(java.math.BigInteger.ONE)).signum() != 0) return null
        bits = bits.shiftRight(pad)
        var remaining = total
        fun take(width: Int): Long {
            remaining -= width
            return bits.shiftRight(remaining).and(java.math.BigInteger.ONE.shiftLeft(width).subtract(java.math.BigInteger.ONE)).toLong()
        }
        val check = if (version >= 6) crc8(bits.shiftRight(8), total - 8) else checksum(bits.shiftRight(8), total - 8)
        if (bits.and(java.math.BigInteger.valueOf(0xFF)).toInt() != check) return null
        if (take(W_VERSION) != version.toLong()) return null
        val w = widths(version)
        val f = IntArray(w.size) { take(w[it]).toInt() }
        var flags = take(flagWidth(version))
        // Version 3 carried 16 flags: newer ones keep their defaults.
        val defaults = flagsOf(LauncherSettings()).toLong() and 0xFFFFFFFFL
        if (version == 3) flags = flags or (defaults and 0xFFFF.toLong().inv())
        // Version 4 carried 21 flags.
        if (version == 4) flags = (flags and 0x1FFFFFL) or (defaults and 0x1FFFFF.toLong().inv())
        val fxBits = take(W_ICON_FX)
        val d = LauncherSettings()
        fun crew(v: Int) = if (v == 0) null else BuddySpecies.entries.getOrNull(v - 1)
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
                iconShape = IconShape.entries.getOrNull(f[8]) ?: d.iconShape,
                labelStyle = IconLabel.entries.getOrNull(f[9]) ?: d.labelStyle,
                labelSize = f[10].coerceIn(0, 2),
                mood = f[11].coerceAtMost(MOOD_STEPS) / MOOD_STEPS.toFloat(),
                clickPack = ClickPack.entries.getOrNull(f[12]) ?: d.clickPack,
                dockStyle = DockStyle.entries.getOrNull(f[13]) ?: d.dockStyle,
                buddySpecies = BuddySpecies.entries.getOrNull(f[14]) ?: d.buddySpecies,
                buddyArt = BuddyArt.entries.getOrNull(f[15]) ?: d.buddyArt,
                personality = if (version >= 4) Personality.entries.getOrNull(f[16]) ?: d.personality else d.personality,
                freedom = if (version >= 4) Freedom.entries.getOrNull(f[17]) ?: d.freedom else d.freedom,
                crew2 = if (version >= 4) crew(f[18]) else null,
                crew3 = if (version >= 4) crew(f[19]) else null,
                voice = if (version >= 4) BuddyVoice.entries.getOrNull(f[20]) ?: d.voice else d.voice,
                screenFx2 = if (version >= 5) ScreenFx.entries.getOrNull(f[21]) ?: d.screenFx2 else d.screenFx2,
                trailFx = if (version >= 5) TrailFx.entries.getOrNull(f[22]) ?: d.trailFx else d.trailFx,
                pageFx = if (version >= 5) PageFx.entries.getOrNull(f[23]) ?: d.pageFx else d.pageFx,
                cardSkin = if (version >= 5) CardSkin.entries.getOrNull(f[24]) ?: d.cardSkin else d.cardSkin,
                clockFace = if (version >= 6) faceAt(f[25]) else d.clockFace,
                textFace = if (version >= 6) faceAt(f[26]) else d.textFace,
                iconFx = IconFx.entries.filter { fxBits and (1L shl it.ordinal) != 0L }.toSet(),
            ),
            flags.toInt(),
        )
    }

    /** The version 3 code for [s], kept so tests can check those codes still decode. */
    internal fun encodeV3(s: LauncherSettings): String {
        var bits = java.math.BigInteger.ZERO
        var count = 0
        fun put(value: Long, width: Int) {
            require(value in 0 until (1L shl width)) { "value $value doesn't fit in $width bits" }
            bits = bits.shiftLeft(width).or(java.math.BigInteger.valueOf(value))
            count += width
        }
        put(3, W_VERSION)
        val fields = intArrayOf(
            s.material.ordinal, s.theme.ordinal, s.iconMotion.ordinal, s.touchFx.ordinal,
            s.clockFont.ordinal, s.textFont.ordinal, s.clockStyle.ordinal, s.screenFx.ordinal,
            s.iconShape.ordinal, s.labelStyle.ordinal, s.labelSize.coerceIn(0, 2), (s.mood.coerceIn(0f, 1f) * MOOD_STEPS).roundSafe(),
            s.clickPack.ordinal, s.dockStyle.ordinal, s.buddySpecies.ordinal.coerceAtMost(63), s.buddyArt.ordinal.coerceAtMost(15),
        )
        fields.forEachIndexed { i, v -> put(v.toLong(), V3_WIDTHS[i]) }
        put((flagsOf(s) and 0xFFFF).toLong(), W_FLAGS3)
        put(s.iconFx.fold(0L) { acc, fx -> acc or (1L shl fx.ordinal) }, W_ICON_FX)
        put(checksum(bits, count).toLong(), 8)
        return PREFIX + "-" + toBase32(bits, count).chunked(4).joinToString("-")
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
        if ((bits and 0xFF).toInt() != checksum(java.math.BigInteger.valueOf(payloadBits), total - 8)) return null
        if (take(W_VERSION) != 2) return null
        val f = IntArray(FIELD_WIDTHS.size) { take(FIELD_WIDTHS[it]) }
        // Version 2 had no flags past bit 9: keep the defaults for the newer ones.
        val flags = take(W_FLAGS) or defaultHighFlags()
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

    // Order is part of the format: only ever add flags at the end.
    private fun flagList(s: LauncherSettings) = listOf(
        s.drips, s.sparkles, s.glowRings, s.buddy, s.parallax, s.trails, s.showLabels,
        s.crits, s.notificationFx, s.richHaptics, s.useShine, s.drippingColon, s.gravity,
        s.phoneReactions, s.messageReactions, s.vibeFromSong,
        s.buddyLife, s.sounds, s.weatherFx, s.beatSync, s.quietHours,
        s.overlayFront, s.notificationCenter,
    )

    /** The default values of flags 10 and up, which version 1 and 2 codes don't carry. */
    private fun defaultHighFlags() = flagsOf(LauncherSettings()) and (0x3FFFFF shl 10)

    private fun flagsOf(s: LauncherSettings) =
        flagList(s).foldIndexed(0) { i, acc, on -> if (on) acc or (1 shl i) else acc }

    private fun withFlags(s: LauncherSettings, flags: Int): LauncherSettings {
        fun flag(i: Int) = flags and (1 shl i) != 0
        return s.copy(
            drips = flag(0), sparkles = flag(1), glowRings = flag(2), buddy = flag(3), parallax = flag(4),
            trails = flag(5), showLabels = flag(6), crits = flag(7), notificationFx = flag(8), richHaptics = flag(9),
            useShine = flag(10), drippingColon = flag(11), gravity = flag(12),
            phoneReactions = flag(13), messageReactions = flag(14), vibeFromSong = flag(15),
            buddyLife = flag(16), sounds = flag(17), weatherFx = flag(18), beatSync = flag(19), quietHours = flag(20),
            overlayFront = flag(21), notificationCenter = flag(22),
        )
    }

    private fun checksum(bits: java.math.BigInteger, count: Int): Int {
        var acc = 0x5A
        var i = 0
        var remaining = count
        while (remaining > 0) {
            val width = minOf(8, remaining)
            remaining -= width
            val chunk = bits.shiftRight(remaining).toInt() and ((1 shl width) - 1)
            acc = (acc * 31 + chunk * (i + 7)) and 0xFF
            i++
        }
        return acc
    }

    /**
     * CRC-8 (polynomial x^8 + x^2 + x + 1) over the payload bits, used from version 6. Any
     * change confined to 8 neighboring bits is caught, so one mistyped character always is.
     */
    private fun crc8(bits: java.math.BigInteger, count: Int): Int {
        var crc = 0
        for (i in count - 1 downTo 0) {
            val bit = if (bits.testBit(i)) 1 else 0
            val top = (crc shr 7) xor bit
            crc = (crc shl 1) and 0xFF
            if (top == 1) crc = crc xor 0x07
        }
        return crc
    }

    private fun toBase32(bits: java.math.BigInteger, count: Int): String {
        val padded = (count + 4) / 5 * 5
        val value = bits.shiftLeft(padded - count)
        val out = StringBuilder()
        var remaining = padded
        while (remaining > 0) {
            remaining -= 5
            out.append(ALPHABET[value.shiftRight(remaining).toInt() and 31])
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
            body[5] or (0b111 shl 7) or defaultHighFlags(),
        )
    }
}
