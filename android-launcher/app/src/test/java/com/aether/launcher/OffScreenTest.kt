package com.aether.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Sky
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.WeatherNow
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.buddy.drawLavaLamp
import com.aether.launcher.ui.buddy.label
import com.aether.launcher.ui.buddy.widgetCard
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.drawWeather
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.paletteFor
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The live wallpaper and Aether's own widgets, drawn the same way the services draw them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OffScreenTest {
    private val d = 2f
    private val seeds = Random(23).let { r -> List(90) { FloatArray(4) { r.nextFloat() } } }

    private fun wallpaper(theme: ThemeMode, hour: Float, weather: WeatherNow?, species: BuddySpecies, art: BuddyArt, t: Float): Bitmap {
        val w = (300 * d).toInt()
        val h = (620 * d).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val p = paletteFor(theme, hour)
        OffScreen.draw(bmp, d) {
            drawSky(SkyAssets(), t, p, Offset.Zero)
            weather?.let { drawWeather(it, t, seeds) }
            drawBuddyAt(species, art, Materials.LiquidChrome, size.width * 0.4f, size.height - 64f * d, t, p.accent, scale = 1.3f, walking = true, stage = 2)
        }
        return bmp
    }

    private fun buddyWidget(theme: ThemeMode): Bitmap {
        val bmp = Bitmap.createBitmap((160 * d).toInt(), (160 * d).toInt(), Bitmap.Config.ARGB_8888)
        val p = paletteFor(theme, 20f)
        OffScreen.draw(bmp, d) {
            widgetCard(p)
            drawBuddyAt(BuddySpecies.KIT, BuddyArt.CHROME, Materials.LiquidChrome, size.width / 2f, size.height - 34f * d, 3f, p.accent, scale = 1.2f, stage = 2, fit = Fit.BEANIE)
            label("Kit", 12f * d, 20f * d, 13f, Color.White)
            label("Kid · feels great", 12f * d, 34f * d, 9.5f, Color.White.copy(alpha = 0.7f), bold = false)
            label("6 day streak · 47 beads", size.width / 2f, size.height - 12f * d, 9.5f, p.accent, center = true)
        }
        return bmp
    }

    private fun lavaWidget(level: Int, charging: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap((160 * d).toInt(), (160 * d).toInt(), Bitmap.Config.ARGB_8888)
        val p = paletteFor(ThemeMode.AUTO, 21f)
        OffScreen.draw(bmp, d) {
            widgetCard(p)
            val wax = if (level <= 15) Color(0xFFFF4A3D) else if (charging) Color(0xFF5CFF8A) else Color(0xFFFF7A2B)
            drawLavaLamp(size.width * 0.34f, 14f * d, size.height - 14f * d, size.width * 0.36f, level / 100f, 12f, wax, Color(0xFF2A1F45))
            label("$level%", size.width * 0.62f, size.height * 0.5f, 26f, Color.White)
            label(if (charging) "charging" else "battery", size.width * 0.62f, size.height * 0.5f + 16f * d, 10f, Color.White.copy(alpha = 0.7f), bold = false)
        }
        return bmp
    }

    /** Draw a share card, read its QR back like a friend's phone would, and get the same look. */
    @Test
    fun shareCardsScanBack() {
        val s = com.aether.launcher.data.Preset.HOLO_Y2K.applyTo(com.aether.launcher.data.LauncherSettings()).copy(buddySpecies = BuddySpecies.AXO, buddyArt = BuddyArt.HOLO)
        val code = com.aether.launcher.data.SetupCode.encode(s)
        val look = com.aether.launcher.system.Share.lookCard(s, code)
        val text = com.aether.launcher.system.Share.readQr(look)
        org.junit.Assert.assertEquals(com.aether.launcher.data.Social.link(code), text)
        val found = com.aether.launcher.data.Social.find(text!!) as com.aether.launcher.data.Social.Found.Look
        org.junit.Assert.assertEquals(s.material, found.settings.material)

        val v = com.aether.launcher.data.Social.Visit(BuddySpecies.KIT, BuddyArt.CLAY, com.aether.launcher.data.Personality.entries[2], 2, Fit.CROWN, 5)
        val vcode = com.aether.launcher.data.Social.visitCode(v)
        val visit = com.aether.launcher.system.Share.visitCard(v, vcode, ThemeMode.SUNSET)
        val vfound = com.aether.launcher.data.Social.find(com.aether.launcher.system.Share.readQr(visit)!!) as com.aether.launcher.data.Social.Found.BuddyVisit
        org.junit.Assert.assertEquals(v, vfound.visit)

        val gap = 24
        val sheet = Bitmap.createBitmap(look.width * 2 + gap * 3, look.height + gap * 2, Bitmap.Config.ARGB_8888)
        Canvas(sheet).apply {
            drawColor(0xFF0B0B12.toInt())
            drawBitmap(look, gap.toFloat(), gap.toFloat(), null)
            drawBitmap(visit, (look.width + gap * 2).toFloat(), gap.toFloat(), null)
        }
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        File(dir, "61-share-cards.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun wallpaperAndWidgets() {
        val shots = listOf(
            wallpaper(ThemeMode.AUTO, 21f, WeatherNow(Sky.RAIN, 11f, false), BuddySpecies.DRIP, BuddyArt.CHROME, 4f),
            wallpaper(ThemeMode.AUTO, 13f, WeatherNow(Sky.SNOW, -3f, true), BuddySpecies.AXO, BuddyArt.PIXEL, 7f),
            wallpaper(ThemeMode.AUTO, 6.5f, null, BuddySpecies.TOASTY, BuddyArt.CLAY, 2f),
        )
        val widgets = listOf(buddyWidget(ThemeMode.AUTO), lavaWidget(72, false), lavaWidget(12, false), lavaWidget(45, true))
        // A buddy really got drawn: the bottom middle differs from the plain sky above it.
        assertNotEquals(shots[2].getPixel(shots[2].width * 4 / 10, shots[2].height - (80 * d).toInt()), shots[2].getPixel(shots[2].width * 4 / 10, shots[2].height / 2))

        val gap = (12 * d).toInt()
        val wpW = shots[0].width
        val sheet = Bitmap.createBitmap(wpW * 3 + gap * 4, shots[0].height + widgets[0].height + gap * 3, Bitmap.Config.ARGB_8888)
        Canvas(sheet).apply {
            drawColor(0xFF0B0B12.toInt())
            shots.forEachIndexed { i, b -> drawBitmap(b, (gap + i * (wpW + gap)).toFloat(), gap.toFloat(), null) }
            widgets.forEachIndexed { i, b -> drawBitmap(b, (gap + i * (b.width + gap)).toFloat(), (shots[0].height + gap * 2).toFloat(), null) }
        }
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        File(dir, "60-wallpaper-widgets.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
