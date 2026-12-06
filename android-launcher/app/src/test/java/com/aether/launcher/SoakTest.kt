package com.aether.launcher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.CardSkin
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.Sky
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.WeatherNow
import com.aether.launcher.ui.buddy.BuddyLook
import com.aether.launcher.ui.buddy.BuddyState
import com.aether.launcher.ui.buddy.drawBuddy
import com.aether.launcher.ui.components.drawIconFxBehind
import com.aether.launcher.ui.components.drawIconFxFront
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.drawScreenFx
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.drawWeather
import com.aether.launcher.ui.fx.overlaySeeds
import com.aether.launcher.ui.overlay.drawSkin
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.hsl
import com.aether.launcher.ui.theme.hsv
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws every sky, overlay, card skin, icon effect, weather and buddy at sizes a real phone
 * can hand over for a frame (nothing, a sliver, a single pixel, a full screen) and at times
 * from the first frame to a day in, so a bad number (a gradient of radius 0, a loop that
 * never ends at width 0, a color out of range, NaN) fails here instead of crashing the app.
 * Native graphics, so Android's own checks run, as on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SoakTest {
    private val sizes = listOf(
        Size(0f, 0f), Size(0f, 900f), Size(900f, 0f), Size(1f, 1f),
        Size(2f, 1800f), Size(1800f, 2f), Size(822f, 1782f),
    )
    private val times = floatArrayOf(0f, 0.016f, 0.5f, 1f, 2.37f, 9.99f, 61.3f, 333.3f, 3600.1f, 86_399.9f)
    private val tilts = listOf(Offset.Zero, Offset(1f, -1f), Offset(-0.4f, 0.8f))
    private val canvas = Canvas(ImageBitmap(8, 8))
    private val scope = CanvasDrawScope()
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "soak").apply { isDaemon = true } }

    @After
    fun stop() {
        worker.shutdownNow()
    }

    /** Draws [block] at [size], failing with [what] if it throws or never finishes. */
    private fun draw(what: String, size: Size, block: DrawScope.() -> Unit) {
        val job = worker.submit { scope.draw(Density(2f), LayoutDirection.Ltr, canvas, size) { block() } }
        try {
            job.get(10, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            job.cancel(true)
            fail("$what at $size never finished: an endless loop?")
        } catch (e: ExecutionException) {
            throw AssertionError("$what at $size threw ${e.cause}", e.cause)
        }
    }

    @Test
    fun everySkyAtEverySizeAndTime() {
        val sky = SkyAssets()
        for (theme in ThemeMode.entries) {
            for (hour in floatArrayOf(3f, 13.5f)) {
                val p = paletteFor(theme, hour)
                for (size in sizes) for ((i, t) in times.withIndex()) {
                    draw("${theme.name} sky at $hour h, t=$t", size) { drawSky(sky, t, p, tilts[i % tilts.size]) }
                }
            }
        }
    }

    @Test
    fun everyOverlayAtEverySizeAndTime() {
        val seeds = overlaySeeds()
        val p = paletteFor(ThemeMode.AUTO, 21f)
        val materials = listOf(Materials.LiquidChrome, Materials.Galaxy, Materials.Glitter, Materials.Rgb)
        for (fx in ScreenFx.entries) for (size in sizes) for ((i, t) in times.withIndex()) {
            draw("${fx.name} overlay, t=$t", size) { drawScreenFx(fx, seeds, t, p, materials[i % materials.size]) }
        }
    }

    @Test
    fun everyCardSkinAndWeather() {
        for (skin in CardSkin.entries) for (size in sizes) for (seed in listOf(0, 7, 1_000_003)) {
            draw("${skin.name} card skin", size) { drawSkin(skin, Color(0xFF5CFFD0), seed) }
        }
        val seeds = Random(23).let { r -> List(90) { FloatArray(4) { r.nextFloat() } } }
        for (sky in Sky.entries) for (day in listOf(true, false)) for (size in sizes) for (t in times) {
            draw("${sky.name} weather", size) { drawWeather(WeatherNow(sky, -12.5f, day), t, seeds) }
        }
    }

    @Test
    fun everyIconEffectAtOddSizes() {
        val all = IconFx.entries.toSet()
        for (size in sizes) for ((i, t) in times.withIndex()) {
            val outline = Path().apply { addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size)) }
            val path = if (i % 2 == 0) outline else null
            draw("icon effects behind, t=$t", size) { drawIconFxBehind(all, path, i * 31, t, Color(0xFFFF4DD8), Materials.Holo) }
            draw("icon effects in front, t=$t", size) { drawIconFxFront(all, path, i * 31, t, Color(0xFFFF4DD8), Color(0xFF5CFFD0)) }
        }
    }

    @Test
    fun everyBuddyInEveryStyle() {
        val buddySizes = listOf(Size(0f, 0f), Size(1f, 1f), Size(112f, 128f), Size(400f, 60f))
        fun soak(species: BuddySpecies, art: BuddyArt, k: Int) {
            val s = BuddyState()
            for (size in buddySizes) for (t in floatArrayOf(0f, 1.3f, 7777.7f)) {
                val look = BuddyLook(species, art, unread = k % 5, battery = (k * 17) % 101, night = k % 2 == 0, stage = k % 4)
                draw("${species.name} in ${art.name}", size) {
                    drawBuddy(s, Materials.LiquidChrome, t, Offset(0.3f, -0.2f), Color(0xFF5CFFD0), napping = k % 3 == 0, charging = k % 4 == 1, look = look)
                }
            }
        }
        BuddySpecies.entries.forEachIndexed { k, sp -> soak(sp, BuddyArt.entries[k % BuddyArt.entries.size], k) }
        BuddyArt.entries.forEachIndexed { k, art -> soak(BuddySpecies.entries[(k * 7) % BuddySpecies.entries.size], art, k + 1) }
    }

    @Test
    fun safeHelpersNeverThrow() {
        val odd = floatArrayOf(Float.NaN, Float.NEGATIVE_INFINITY, -1e9f, -720.5f, -0.0001f, 0f, 0.5f, 1f, 1.0001f, 359.99f, 360f, 1e9f, Float.POSITIVE_INFINITY)
        for (a in odd) for (b in odd) {
            hsv(a, b, a, b)
            hsl(b, a, b, a)
        }
        for (r in odd) draw("radial brush of radius $r", Size(50f, 50f)) {
            drawCircle(radialBrush(listOf(Color.White, Color.Transparent), center = Offset(25f, 25f), radius = r), radius = 20f)
            drawRect(radialBrush(listOf(Color.Red)))
        }
        assertEquals(0, Float.NaN.roundSafe())
        assertEquals(3, 2.6f.roundSafe())
    }
}
