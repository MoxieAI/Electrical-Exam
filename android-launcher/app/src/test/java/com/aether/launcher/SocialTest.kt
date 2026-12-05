package com.aether.launcher

import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Fit
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.LookLayer
import com.aether.launcher.data.Personality
import com.aether.launcher.data.Preset
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.Social
import com.aether.launcher.data.ThemeMode
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialTest {
    @Test
    fun visitCodesRoundTripForEveryBuddyAndStyle() {
        val r = Random(4)
        for (sp in BuddySpecies.entries) {
            val v = Social.Visit(sp, BuddyArt.entries.random(r), Personality.entries.random(r), r.nextInt(4), Fit.entries.random(r).takeIf { r.nextBoolean() }, r.nextInt(64))
            val code = Social.visitCode(v)
            assertTrue(code, code.startsWith("VISIT-"))
            val found = Social.find("hey come visit ${Social.link(code)} :)") as Social.Found.BuddyVisit
            assertEquals(v, found.visit)
        }
    }

    @Test
    fun giftCodesRoundTripAndCatchTypos() {
        val g = Social.newGift(Fit.CROWN, 40, Random(9))
        val code = Social.giftCode(g)
        val found = Social.find(code.lowercase()) as Social.Found.BuddyGift
        assertEquals(g, found.gift)
        assertEquals(code, found.code)
        // Change one character: the checksum notices.
        val body = code.removePrefix("GIFT-")
        val i = body.indexOfFirst { it != '-' } + 3
        val typo = body.substring(0, i) + (if (body[i] == 'A') 'B' else 'A') + body.substring(i + 1)
        assertNull(Social.find("GIFT-$typo"))
        // Hand-typed look-alikes (O for 0, I/L for 1) still work.
        val sloppy = code.replace('0', 'O').replace('1', 'l')
        assertEquals(g, (Social.find(sloppy) as Social.Found.BuddyGift).gift)
    }

    @Test
    fun emptyGiftsAreRejected() {
        assertNull(Social.find(Social.giftCode(Social.Gift(null, 0, 5))))
    }

    @Test
    fun lookCodesAreFoundInsideText() {
        val s = Preset.MOLTEN.applyTo(LauncherSettings()).copy(buddySpecies = BuddySpecies.AXO)
        val code = SetupCode.encode(s)
        val found = Social.find("try my setup!! ${Social.link(code)}") as Social.Found.Look
        assertEquals(s.material, found.settings.material)
        assertEquals(BuddySpecies.AXO, found.settings.buddySpecies)
        assertNull(Social.find("no code here, just DRIP-ping wet"))
    }

    @Test
    fun takingOneLayerLeavesTheRest() {
        val mine = LauncherSettings(material = IconMaterial.PEARL, theme = ThemeMode.OCEAN, buddySpecies = BuddySpecies.DRIP)
        val theirs = LauncherSettings(material = IconMaterial.TOXIC, theme = ThemeMode.MATRIX, buddySpecies = BuddySpecies.KIT, buddyArt = BuddyArt.PIXEL)
        val icons = LookLayer.ICONS.apply(mine, theirs)
        assertEquals(IconMaterial.TOXIC, icons.material)
        assertEquals(ThemeMode.OCEAN, icons.theme)
        assertEquals(BuddySpecies.DRIP, icons.buddySpecies)
        val world = LookLayer.WORLD.apply(mine, theirs)
        assertEquals(IconMaterial.PEARL, world.material)
        assertEquals(ThemeMode.MATRIX, world.theme)
        val buddy = LookLayer.BUDDY.apply(mine, theirs)
        assertEquals(BuddySpecies.KIT, buddy.buddySpecies)
        assertEquals(BuddyArt.PIXEL, buddy.buddyArt)
        assertEquals(IconMaterial.PEARL, buddy.material)
        val all = LookLayer.ALL.apply(mine.copy(layers = 1), theirs)
        assertEquals(IconMaterial.TOXIC, all.material)
        assertEquals(BuddySpecies.KIT, all.buddySpecies)
        assertEquals(1, all.layers)
    }
}
