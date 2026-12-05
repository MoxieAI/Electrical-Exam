package com.aether.launcher

import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.data.Preset
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupCodeTest {
    @Test
    fun roundTripsEveryCombinationOfChoices() {
        for (m in IconMaterial.entries) for (t in ThemeMode.entries) for (fx in TouchFx.entries) {
            val s = LauncherSettings(
                material = m, theme = t, touchFx = fx,
                iconMotion = IconMotion.entries[(m.ordinal + t.ordinal) % IconMotion.entries.size],
                drips = m.ordinal % 2 == 0, sparkles = t.ordinal % 2 == 0, buddy = fx.ordinal % 2 == 0,
                showLabels = false,
            )
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
    }

    @Test
    fun roundTripsFontsStylesOverlaysAndFlags() {
        for (f in ClockFont.entries) for (st in ClockStyle.entries) for (fx in ScreenFx.entries) {
            val s = LauncherSettings(
                clockFont = f, clockStyle = st, screenFx = fx,
                textFont = TextFont.entries[(f.ordinal + st.ordinal) % TextFont.entries.size],
                crits = f.ordinal % 2 == 0, notificationFx = st.ordinal % 2 == 0, richHaptics = fx.ordinal % 2 == 0,
                glowRings = f.ordinal % 3 == 0, parallax = st.ordinal % 3 == 0, trails = fx.ordinal % 3 == 0,
            )
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
    }

    @Test
    fun everyPresetHasItsOwnCode() {
        val codes = Preset.entries.map { SetupCode.encode(it.applyTo(LauncherSettings())) }
        assertEquals(codes.size, codes.toSet().size)
        Preset.entries.forEachIndexed { i, p -> assertTrue(p.matches(SetupCode.decode(codes[i])!!)) }
    }

    @Test
    fun firstVersionCodesStillWork() {
        val old = LauncherSettings(
            material = IconMaterial.TOXIC, theme = ThemeMode.NEON, iconMotion = IconMotion.JELLY, touchFx = TouchFx.SPARKS,
            drips = false, buddy = false,
        )
        // Version 1 had no crit, notification or haptic flags; they come back on.
        assertEquals(old, SetupCode.decode(encodeV1(old)))
    }

    /** The first build's format: seven bytes (version, material, theme, motion, taps, flags, checksum). */
    private fun encodeV1(s: LauncherSettings): String {
        val flags = listOf(s.drips, s.sparkles, s.glowRings, s.buddy, s.parallax, s.trails, s.showLabels)
            .foldIndexed(0) { i, acc, on -> if (on) acc or (1 shl i) else acc }
        val body = intArrayOf(1, s.material.ordinal, s.theme.ordinal, s.iconMotion.ordinal, s.touchFx.ordinal, flags)
        val check = body.foldIndexed(0x5A) { i, acc, b -> (acc * 31 + b * (i + 7)) and 0xFF }
        val bytes = body.toList() + check
        val alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        val out = StringBuilder()
        var buffer = 0L
        var bits = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or b.toLong()
            bits += 8
            while (bits >= 5) {
                bits -= 5
                out.append(alphabet[((buffer shr bits) and 31).toInt()])
            }
        }
        if (bits > 0) out.append(alphabet[((buffer shl (5 - bits)) and 31).toInt()])
        return "DRIP-" + out.chunked(4).joinToString("-")
    }

    @Test
    fun looksLikeACodeAndForgivesTyping() {
        val code = SetupCode.encode(LauncherSettings())
        assertTrue(code, Regex("DRIP(-[0-9A-Z]{1,4})+").matches(code))
        // Lower case, missing dashes, O typed for 0 and spaces all still work.
        val sloppy = " " + code.lowercase().replace("-", "").replace('0', 'o') + " "
        assertEquals(LauncherSettings(), SetupCode.decode(sloppy))
    }

    @Test
    fun rejectsJunk() {
        assertNull(SetupCode.decode(""))
        assertNull(SetupCode.decode("hello there"))
        val code = SetupCode.encode(LauncherSettings())
        // Change any one character: the checksum (or the zero padding) catches it.
        for (i in code.indices) {
            if (code[i] == '-' || i < 5) continue
            val broken = code.substring(0, i) + (if (code[i] == 'A') 'B' else 'A') + code.substring(i + 1)
            assertNull(broken, SetupCode.decode(broken))
        }
    }
}
