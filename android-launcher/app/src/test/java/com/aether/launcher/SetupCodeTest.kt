package com.aether.launcher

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
        // Change one character: the checksum catches it.
        val last = code.last()
        val broken = code.dropLast(1) + (if (last == 'A') 'B' else 'A')
        assertNull(SetupCode.decode(broken))
    }
}
