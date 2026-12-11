package com.aether.launcher

import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.data.DockStyle
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconLabel
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.PageFx
import com.aether.launcher.data.CardSkin
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.GoogleFonts
import com.aether.launcher.data.Faces
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.surprise
import com.aether.launcher.system.Keyword
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SetupCodeTest {
    /** Codes carry library fonts by their place in the font index, so every test reads it first, whatever order they run in. */
    @Before
    fun loadFontIndex() {
        if (!GoogleFonts.loaded) GoogleFonts.load(java.io.File("src/main/assets/fonts/google_families.txt").readText())
    }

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
        Preset.entries.forEachIndexed { i, p -> assertTrue(p.label, p.matches(SetupCode.decode(codes[i])!!)) }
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
    fun roundTripsIconStudioPacksDocksAndBuddies() {
        for (shape in IconShape.entries) for (pack in ClickPack.entries) for (dock in DockStyle.entries) {
            val i = shape.ordinal + pack.ordinal + dock.ordinal
            val s = LauncherSettings(
                iconShape = shape, clickPack = pack, dockStyle = dock,
                iconFx = IconFx.entries.filterIndexed { j, _ -> (j + i) % 3 == 0 }.toSet(),
                labelStyle = IconLabel.entries[i % IconLabel.entries.size],
                labelSize = i % 3,
                mood = (i % (SetupCode.MOOD_STEPS + 1)) / SetupCode.MOOD_STEPS.toFloat(),
                buddySpecies = BuddySpecies.entries[i % BuddySpecies.entries.size],
                buddyArt = BuddyArt.entries[i % BuddyArt.entries.size],
                useShine = i % 2 == 0, drippingColon = i % 3 == 0, gravity = i % 4 == 0,
                phoneReactions = i % 5 == 0, messageReactions = i % 2 == 1, vibeFromSong = i % 3 == 1,
            )
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
    }

    @Test
    fun everyIconEffectSurvivesOnItsOwnAndAllTogether() {
        for (fx in IconFx.entries) {
            val s = LauncherSettings(iconFx = setOf(fx))
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
        val all = LauncherSettings(iconFx = IconFx.entries.toSet())
        assertEquals(all, SetupCode.decode(SetupCode.encode(all)))
    }

    @Test
    fun surpriseLooksAreShareable() {
        repeat(300) { seed ->
            val s = LauncherSettings().surprise(Random(seed))
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
    }

    @Test
    fun secondVersionCodesStillWork() {
        val old = LauncherSettings(
            material = IconMaterial.HOLO, theme = ThemeMode.AURORA, touchFx = TouchFx.HEARTS,
            clockFont = ClockFont.MONOTON, clockStyle = ClockStyle.NEON, screenFx = ScreenFx.SNOW,
            crits = false, trails = false,
        )
        // Version 2 had no icon studio, packs, dock or buddy choices: those come back as defaults.
        assertEquals(old, SetupCode.decode(SetupCode.encodeV2(old)))
    }

    @Test
    fun roundTripsTrailsPageTurnsOverlaysAndCards() {
        for (trail in TrailFx.entries) for (page in PageFx.entries) {
            val i = trail.ordinal + page.ordinal
            val s = LauncherSettings(
                trailFx = trail, pageFx = page,
                screenFx2 = ScreenFx.entries[i % ScreenFx.entries.size],
                cardSkin = CardSkin.entries[i % CardSkin.entries.size],
                overlayFront = i % 2 == 0, notificationCenter = i % 3 != 0,
            )
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
    }

    @Test
    fun fourthVersionCodesStillWork() {
        val old = LauncherSettings(
            material = IconMaterial.OBSIDIAN, theme = ThemeMode.GRAPHITE, touchFx = TouchFx.LIGHTNING,
            clockFont = ClockFont.MONOTON, buddySpecies = BuddySpecies.AXO, gravity = true, vibeFromSong = false,
        )
        // Version 4 had no second overlay, trails, page turns or notification center: those come back as defaults,
        // and the notification center comes back on.
        val back = SetupCode.decode(SetupCode.encodeV4(old))!!
        assertEquals(old, back)
        assertTrue(back.notificationCenter)
    }

    @Test
    fun worldsMoveInTheirBuddyAndSwipeEffects() {
        val worlds = Preset.entries.filter { it.isWorld }
        assertEquals(29, worlds.size)
        for (w in worlds) {
            val s = w.applyTo(LauncherSettings())
            assertEquals(w.buddy, s.buddySpecies)
            assertEquals(w.art, s.buddyArt)
            assertEquals(w.trail, s.trailFx)
            assertEquals(w.page, s.pageFx)
            assertEquals(w.screenFx2, s.screenFx2)
            assertEquals(w.face, s.clockFace)
            assertTrue(w.matches(s))
            assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        }
        // The nine original worlds each turn pages their own way.
        val tour = worlds.filter { it.buddy?.series == com.aether.launcher.data.BuddySeries.WORLD_TOUR || it.buddy == BuddySpecies.SPRINKLES || it.buddy == BuddySpecies.RINGO }
        val firstNine = worlds.filter { it.season == null } - tour.toSet()
        assertEquals(9, firstNine.size)
        // The world tour: twelve more, each with its own sky, taps, overlay, trail and buddy.
        assertEquals(12, tour.size)
        for (field in listOf<(Preset) -> Any?>({ it.theme }, { it.touchFx }, { it.screenFx }, { it.trail }, { it.buddy })) {
            assertEquals(tour.size, tour.map(field).toSet().size)
        }
        assertEquals(9, firstNine.map { it.page }.toSet().size)
        // Each seasonal world brings its own sky, taps, trail and clock face.
        val seasonal = worlds.filter { it.season != null }
        assertEquals(com.aether.launcher.data.Season.entries.toSet(), seasonal.map { it.season }.toSet())
        for (field in listOf<(Preset) -> Any?>({ it.theme }, { it.touchFx }, { it.trail }, { it.face })) {
            assertEquals(seasonal.size, seasonal.map(field).toSet().size)
        }
    }

    @Test
    fun fifthVersionCodesStillWork() {
        val old = LauncherSettings(
            theme = ThemeMode.GOTHIC, touchFx = TouchFx.BAT_SWARM, trailFx = TrailFx.BATS, pageFx = PageFx.ROTATE,
            screenFx2 = ScreenFx.FILM_GRAIN, cardSkin = CardSkin.GOTHIC, overlayFront = true,
        )
        assertEquals(old, SetupCode.decode(SetupCode.encodeV5(old)))
    }

    @Test
    fun libraryFontsTravelInCodes() {
        GoogleFonts.load(java.io.File("src/main/assets/fonts/google_families.txt").readText())
        val s = LauncherSettings(clockFace = "Nosifer", textFace = "Mountains of Christmas")
        assertEquals(s, SetupCode.decode(SetupCode.encode(s)))
        // A font you imported lives on your phone only, so it doesn't travel.
        val mine = LauncherSettings(clockFace = Faces.FILE + "MyFont.ttf")
        assertEquals("", SetupCode.decode(SetupCode.encode(mine))!!.clockFace)
        // Every Google family fits in the 12-bit face field.
        assertTrue(GoogleFonts.families.size < 4095)
    }

    @Test
    fun keywordsMatchWholeWordsOnly() {
        assertEquals(Keyword.PARTY, Keyword.find("Congrats!! you did it"))
        assertEquals(Keyword.LAUGH, Keyword.find("lol ok"))
        assertEquals(Keyword.LOVE, Keyword.find("love you <3"))
        assertNull(Keyword.find("we split the bill"))
        assertNull(Keyword.find("see you at noon"))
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
