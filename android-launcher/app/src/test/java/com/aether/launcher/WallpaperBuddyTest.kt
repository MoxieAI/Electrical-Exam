package com.aether.launcher

import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.system.WallpaperBuddy
import com.aether.launcher.system.lockOverlays
import com.aether.launcher.system.wallpaperSky
import com.aether.launcher.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The live wallpaper's buddy behind the phone's real lock screen: its rules, no phone needed. */
class WallpaperBuddyTest {
    /** Runs the buddy frame by frame from [from] to [to] seconds and returns the last pose. */
    private fun WallpaperBuddy.run(from: Float, to: Float, hour: Float = 14f, charging: Boolean = false): WallpaperBuddy.Pose {
        var t = from
        var pose = frame(t, hour, charging)
        while (t < to) {
            t += 1f / 30f
            pose = frame(t, hour, charging)
        }
        return pose
    }

    @Test
    fun unlockingMakesItCheer() {
        val b = WallpaperBuddy()
        b.observe(0f, locked = true, notifications = 0)
        assertTrue(b.locked)
        b.run(0f, 3f)
        assertFalse("no cheer while the lock is still up", b.cheering(3f))
        b.observe(3f, locked = false, notifications = 0)
        assertFalse(b.locked)
        assertTrue(b.cheering(3.1f))
        val up = b.frame(3.15f, 14f, false)
        assertTrue("it jumps for joy", up.hop > 0f)
        assertEquals(1f, up.happy)
        assertFalse(b.cheering(3f + WallpaperBuddy.CHEER + 0.1f))
        // Unlocked to unlocked is not an unlock.
        val calm = WallpaperBuddy()
        calm.observe(0f, locked = false, notifications = 0)
        calm.observe(1f, locked = false, notifications = 0)
        assertFalse(calm.cheering(1.1f))
    }

    @Test
    fun aNewNotificationMakesItHopButOldOnesDont() {
        val b = WallpaperBuddy()
        b.observe(0f, locked = true, notifications = 4)
        assertEquals("the ones already waiting don't count", 0f, b.frame(0.3f, 14f, false).hop)
        b.observe(1f, locked = true, notifications = 5)
        assertTrue(b.frame(1.3f, 14f, false).hop > 0.5f)
        assertEquals(0f, b.frame(2f, 14f, false).hop)
        b.observe(3f, locked = true, notifications = 2)
        assertEquals("clearing them isn't news", 0f, b.frame(3.3f, 14f, false).hop)
        b.tap(4f)
        assertTrue(b.frame(4.3f, 14f, false).hop > 0.5f)
    }

    @Test
    fun itNapsAtNightAndSitsByItsChargerUntilYouUnlock() {
        val b = WallpaperBuddy()
        b.observe(0f, locked = true, notifications = 0)
        val night = b.run(0f, 2f, hour = 3f)
        assertTrue(night.napping)
        assertFalse(night.walking)
        val charging = b.run(2f, 4f, hour = 15f, charging = true)
        assertTrue(charging.charging)
        assertFalse(charging.walking)
        assertFalse(charging.napping)
        // Woken by the unlock, even at three in the morning.
        b.observe(4f, locked = false, notifications = 0)
        assertFalse(b.frame(4.1f, 3f, false).napping)
    }

    @Test
    fun onTheLockScreenItKeepsToTheMiddleAndNeverJumpsAcross() {
        val b = WallpaperBuddy()
        b.observe(0f, locked = false, notifications = 0)
        var widest = 0f
        var last = b.frame(0f, 14f, false).x
        var t = 0f
        while (t < 120f) {
            t += 1f / 30f
            if (t > 60f && b.locked.not()) b.observe(t, locked = true, notifications = 0)
            val p = b.frame(t, 14f, false)
            assertTrue("no teleporting: ${p.x} after $last", kotlin.math.abs(p.x - last) < 0.02f)
            assertTrue(p.x in 0.1f..0.9f)
            if (t > 70f) widest = maxOf(widest, kotlin.math.abs(p.x - 0.5f))
            last = p.x
        }
        assertTrue("locked, it stays clear of the corner shortcuts: $widest", widest <= WallpaperBuddy.LOCKED_ROAM + 0.01f)
    }

    @Test
    fun yourWallpaperThemeStillGetsASkyAndOverlaysAreYourPicks() {
        // "Your wallpaper" lets the phone's picture through, but this is the picture: it paints the day's sky.
        assertEquals(paletteFor(ThemeMode.AUTO, 21f), wallpaperSky(ThemeMode.WALLPAPER, 21f))
        assertEquals(paletteFor(ThemeMode.NEON, 21f), wallpaperSky(ThemeMode.NEON, 21f))
        assertEquals(0f, wallpaperSky(ThemeMode.WALLPAPER, 9f).wallpaper)

        val s = LauncherSettings()
        assertEquals(listOf(ScreenFx.SNOW, ScreenFx.METEORS), lockOverlays(s.copy(screenFx = ScreenFx.SNOW, screenFx2 = ScreenFx.METEORS)))
        assertEquals(listOf(ScreenFx.SNOW), lockOverlays(s.copy(screenFx = ScreenFx.SNOW, screenFx2 = ScreenFx.SNOW)))
        assertEquals(listOf(ScreenFx.HEARTS), lockOverlays(s.copy(screenFx = ScreenFx.NONE, screenFx2 = ScreenFx.HEARTS)))
        assertTrue(lockOverlays(s.copy(screenFx = ScreenFx.NONE, screenFx2 = ScreenFx.NONE)).isEmpty())
    }
}
