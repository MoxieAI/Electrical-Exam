package com.aether.launcher

import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.Faces
import com.aether.launcher.data.FontTheme
import com.aether.launcher.data.GoogleFonts
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Season
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.googleName
import com.aether.launcher.data.withClockFace
import com.aether.launcher.data.withTextFace
import com.aether.launcher.ui.theme.FontCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FontLibraryTest {
    @Before
    fun loadIndex() {
        GoogleFonts.load(java.io.File("src/main/assets/fonts/google_families.txt").readText())
    }

    @Test
    fun everyBundledAndBuiltInFontIsAGoogleFamily() {
        for (b in FontCatalog.bundled) assertNotNull(b.name, GoogleFonts[b.name])
        for (f in ClockFont.entries) f.googleName?.let { assertNotNull(it, GoogleFonts[it]) }
        for (f in TextFont.entries) f.googleName?.let { assertNotNull(it, GoogleFonts[it]) }
    }

    @Test
    fun theWholeHalloweenCollectionShipsInTheApp() {
        val halloween = GoogleFonts.season(Season.HALLOWEEN).map { it.name }
        assertEquals(44, halloween.size)
        val inApp = FontCatalog.bundled.map { it.name } + ClockFont.entries.mapNotNull { it.googleName } + TextFont.entries.mapNotNull { it.googleName }
        assertEquals(emptyList<String>(), halloween.filter { it !in inApp })
    }

    @Test
    fun everySeasonHasFontsInTheApp() {
        for (season in Season.entries) {
            val bundled = FontCatalog.bundled.count { GoogleFonts[it.name]!!.inSeason(season) }
            assertTrue("${season.label}: $bundled", bundled >= 6)
        }
    }

    @Test
    fun searchFindsByWordsAndFilters() {
        assertEquals("Mountains of Christmas", GoogleFonts.search("christmas mountains").first().name)
        assertTrue(GoogleFonts.search("", theme = FontTheme.BLACKLETTER).any { it.name == "UnifrakturMaguntia" })
        assertTrue(GoogleFonts.search("nos", season = Season.HALLOWEEN).first().name == "Nosifer")
        assertTrue(GoogleFonts.families.size > 1900)
    }

    @Test
    fun pickingABuiltInFamilyUsesTheBuiltInFont() {
        val s = LauncherSettings(clockFace = "Nosifer").withClockFace("Creepster")
        assertEquals(ClockFont.CREEPSTER, s.clockFont)
        assertEquals("", s.clockFace)
        assertEquals("Kablammo", LauncherSettings().withClockFace("Kablammo").clockFace)
        assertEquals(TextFont.CHEWY, LauncherSettings().withTextFace("chewy").textFont)
    }

    @Test
    fun importedFileNamesAreSafe() {
        assertEquals("My Font.ttf", Faces.importName("My Font!!.TTF"))
        assertEquals("evil.otf", Faces.importName("../../evil.otf"))
        assertEquals("font.ttf", Faces.importName("???.exe"))
        assertEquals("My Font", Faces.label(Faces.FILE + "My Font.ttf"))
    }
}
