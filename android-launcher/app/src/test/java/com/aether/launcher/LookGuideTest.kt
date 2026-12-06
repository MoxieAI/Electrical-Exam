package com.aether.launcher

import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.LookGuide
import com.aether.launcher.data.Preset
import com.aether.launcher.data.ThemeMode
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookGuideTest {
    private val base = LauncherSettings()
    private fun at(h: Int, m: Int = 0) = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m) }
    private fun ask(text: String, now: Calendar = at(14)) = LookGuide.interpret(text, base, now)

    @Test
    fun colors() {
        assertEquals(IconMaterial.DRIP_GOLD, ask("make it gold").settings!!.material)
        assertEquals(IconMaterial.ROSE_GOLD, ask("rose gold please").settings!!.material)
        ask("Make everything PINK!!").settings!!.let {
            assertEquals(IconMaterial.BUBBLEGUM, it.material)
            assertEquals(ThemeMode.CANDY, it.theme)
        }
    }

    @Test
    fun vibesAndPresets() {
        assertTrue(Preset.CYBER_PLASMA.matches(ask("cyberpunk").settings!!))
        assertTrue(Preset.DRIP_GOLD.matches(ask("drip gold").settings!!))
        assertEquals(ThemeMode.LAVA_LAMP, ask("something cozy").settings!!.theme)
        assertTrue(ask("spooky").settings!!.buddySpecies == BuddySpecies.NIGHT_BUNNY)
    }

    @Test
    fun themedWorlds() {
        assertTrue(Preset.WIZARD.matches(ask("make me a wizard").settings!!))
        assertTrue(Preset.MAGICAL_GIRL.matches(ask("magical girl vibes").settings!!))
        assertTrue(Preset.GOTH.matches(ask("goth").settings!!))
        assertTrue(Preset.MILITARY.matches(ask("something tactical").settings!!))
        assertTrue(Preset.MATH.matches(ask("nerdy math").settings!!))
        assertTrue(Preset.GIRLY.matches(ask("super girly").settings!!))
        assertTrue(Preset.EDGY.matches(ask("edgy").settings!!))
        assertTrue(Preset.CARTOON.matches(ask("cartoon").settings!!))
        assertTrue(Preset.PUNK.matches(ask("punk").settings!!))
        // The seasonal worlds, ahead of the general vibes they overlap with.
        assertTrue(Preset.HALLOWEEN.matches(ask("halloween please").settings!!))
        assertTrue(Preset.HALLOWEEN.matches(ask("trick or treat").settings!!))
        assertTrue(Preset.HOLI.matches(ask("happy holi").settings!!))
        assertTrue(Preset.VALENTINES.matches(ask("valentine's day vibes").settings!!))
        assertTrue(Preset.CHRISTMAS.matches(ask("make it christmas").settings!!))
        assertTrue(Preset.CHRISTMAS.matches(ask("xmas").settings!!))
        assertTrue(Preset.DIWALI.matches(ask("diwali").settings!!))
        assertTrue(Preset.HANUKKAH.matches(ask("chanukah").settings!!))
        assertTrue(Preset.KWANZAA.matches(ask("kwanzaa").settings!!))
        assertTrue(Preset.LUNAR_NEW_YEAR.matches(ask("chinese new year").settings!!))
        assertEquals(ThemeMode.GOTHIC, ask("vampire").settings!!.theme)
        assertEquals(BuddySpecies.VOID, ask("goth").settings!!.buddySpecies)
    }

    @Test
    fun buddies() {
        ask("pixel frog").settings!!.let {
            assertEquals(BuddySpecies.TOXIE, it.buddySpecies)
            assertEquals(BuddyArt.PIXEL, it.buddyArt)
        }
        // "neon" here is the buddy's art style, not the electric vibe.
        ask("neon axolotl").settings!!.let {
            assertEquals(BuddySpecies.AXO, it.buddySpecies)
            assertEquals(BuddyArt.NEON, it.buddyArt)
            assertEquals(base.material, it.material)
        }
        assertEquals(BuddySpecies.LIL_CROWN, ask("make lil crown my buddy").settings!!.buddySpecies)
        assertFalse(ask("hide the buddy").settings!!.buddy)
    }

    @Test
    fun togglesAndMood() {
        assertFalse(ask("no sparkles").settings!!.sparkles)
        assertFalse(ask("hide labels").settings!!.showLabels)
        assertTrue(ask("calmer").settings!!.mood < base.mood)
        assertTrue(ask("go wild").settings!!.mood > base.mood)
        ask("gold and no drips").settings!!.let {
            assertEquals(IconMaterial.DRIP_GOLD, it.material)
            assertFalse(it.drips)
        }
    }

    @Test
    fun commands() {
        assertEquals(LookGuide.Action.Focus(25), ask("focus 25").action)
        assertEquals(LookGuide.Action.Focus(120), ask("focus for 2 hours").action)
        // At 2:00 pm, "till 5" is three hours away.
        assertEquals(LookGuide.Action.Focus(180), ask("hide games till 5", at(14)).action)
        assertEquals(LookGuide.Action.Focus(30), ask("no social until 5:30pm", at(17)).action)
        assertEquals(LookGuide.Action.Focus(60), ask("focus until noon", at(11)).action)
        assertEquals(LookGuide.Action.Open("spotify"), ask("open Spotify").action)
        assertEquals(LookGuide.Action.EndFocus, ask("stop focus").action)
    }

    @Test
    fun saysWhenItDoesntKnow() {
        val r = ask("blorp the fnord")
        assertFalse(r.understood)
        assertNull(r.settings)
        assertTrue(r.reply.startsWith("Not sure"))
    }
}
