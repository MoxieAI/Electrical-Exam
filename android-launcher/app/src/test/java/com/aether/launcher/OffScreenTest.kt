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
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.WeatherNow
import com.aether.launcher.system.WallpaperBuddy
import com.aether.launcher.system.lockOverlays
import com.aether.launcher.system.wallpaperSky
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.buddy.drawLavaLamp
import com.aether.launcher.ui.buddy.label
import com.aether.launcher.ui.buddy.widgetCard
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.drawScreenFx
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.drawWeather
import com.aether.launcher.ui.fx.moteAmount
import com.aether.launcher.ui.fx.overlaySeeds
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.paletteFor
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

    /** What Aether sky paints behind the phone's own lock screen, drawn the way the wallpaper draws it. */
    private fun lockWallpaper(s: LauncherSettings, hour: Float, t: Float, buddy: WallpaperBuddy, pose: WallpaperBuddy.Pose, battery: Int): Bitmap {
        val bmp = Bitmap.createBitmap((300 * d).toInt(), (620 * d).toInt(), Bitmap.Config.ARGB_8888)
        val p = wallpaperSky(s.theme, hour)
        val material = IconLook.from(s).material ?: Materials.LiquidChrome
        val fx = overlaySeeds()
        OffScreen.draw(bmp, d) {
            drawSky(SkyAssets(), t, p, Offset.Zero, moteAmount(s.motes, p))
            if (buddy.locked) lockOverlays(s).forEach { drawScreenFx(it, fx, t, p, material) }
            drawBuddyAt(
                s.buddySpecies, s.buddyArt, material, size.width * pose.x, size.height - 64f * d - pose.hop * 60f * d, t, p.accent,
                scale = 1.3f, walking = pose.walking, facing = pose.facing, napping = pose.napping, charging = pose.charging,
                battery = battery, stage = 2, happy = pose.happy,
            )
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

    @Test
    fun lockScreenWallpaper() {
        // Stargazer at 2 a.m., locked: overlays falling, the buddy asleep.
        val night = WallpaperBuddy().apply { observe(0f, locked = true, notifications = 0) }
        val stars = Preset.STARGAZER.applyTo(LauncherSettings())
        val a = lockWallpaper(stars, 2f, 6f, night, night.frame(6f, 2f, false), 80)
        // Snack Bar on the charger in the afternoon, locked.
        val plugged = WallpaperBuddy().apply { observe(0f, locked = true, notifications = 0) }
        val snack = Preset.SNACK_BAR.applyTo(LauncherSettings())
        val b = lockWallpaper(snack, 15f, 9f, plugged, plugged.frame(9f, 15f, true), 64)
        // "Your wallpaper" theme, the moment you unlock: a real sky, and a cheer.
        val open = WallpaperBuddy().apply {
            observe(0f, locked = true, notifications = 0)
            observe(5f, locked = false, notifications = 0)
        }
        val mine = Preset.REEF.applyTo(LauncherSettings()).copy(theme = ThemeMode.WALLPAPER)
        val cheer = open.frame(5.15f, 19f, false)
        assertTrue(cheer.hop > 0f && cheer.happy > 0f)
        val c = lockWallpaper(mine, 19f, 5.15f, open, cheer, 90)
        // The "your wallpaper" theme still paints a sky rather than black.
        val sky = c.getPixel(c.width / 2, c.height / 3)
        assertTrue("sky pixel ${Integer.toHexString(sky)}", (sky and 0xFFFFFF) != 0 && (sky ushr 24) == 0xFF)

        val gap = (12 * d).toInt()
        val sheet = Bitmap.createBitmap(a.width * 3 + gap * 4, a.height + gap * 2, Bitmap.Config.ARGB_8888)
        Canvas(sheet).apply {
            drawColor(0xFF0B0B12.toInt())
            listOf(a, b, c).forEachIndexed { i, bmp -> drawBitmap(bmp, (gap + i * (a.width + gap)).toFloat(), gap.toFloat(), null) }
        }
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        File(dir, "61-lock-wallpaper.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
