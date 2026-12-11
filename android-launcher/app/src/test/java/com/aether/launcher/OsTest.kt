package com.aether.launcher

import android.content.ComponentName
import android.os.Process
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppUsage
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.system.Net
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.Ringer
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.os.OsTile
import com.aether.launcher.ui.os.tileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The OS layer's pure parts: tiles read the phone's state right, and the switcher's list. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OsTest {
    private fun app(label: String, pkg: String = "com.example.${label.lowercase()}", activity: String = "Main") = AppInfo(
        key = "$pkg/$pkg.$activity#0",
        label = label,
        packageName = pkg,
        component = ComponentName(pkg, "$pkg.$activity"),
        user = Process.myUserHandle(),
        icon = ImageBitmap(1, 1),
        glyph = null,
        accent = Color.Red,
        canUninstall = true,
    )

    @Test
    fun tilesFollowTheStatus() {
        val off = DeviceStatus()
        val on = DeviceStatus(net = Net.WIFI, bluetooth = true, torch = true, hasTorch = true, dnd = true, dndAccess = true, location = true, airplane = true)
        for (tile in listOf(OsTile.WIFI, OsTile.BLUETOOTH, OsTile.TORCH, OsTile.DND, OsTile.LOCATION, OsTile.AIRPLANE, OsTile.INTERNET)) {
            assertFalse("$tile off", tileState(tile, off, false).on)
            assertTrue("$tile on", tileState(tile, on, false).on)
        }
        assertEquals("No torch", tileState(OsTile.TORCH, off, false).detail)
        assertEquals("Needs access", tileState(OsTile.DND, off, false).detail)
        assertEquals("Tap to open", tileState(OsTile.BLUETOOTH, DeviceStatus(bluetooth = null), false).detail)
        assertEquals("Mobile data", tileState(OsTile.INTERNET, DeviceStatus(net = Net.CELL), false).detail)
    }

    @Test
    fun soundTileShowsTheRinger() {
        assertEquals(GlyphType.VOLUME, tileState(OsTile.SOUND, DeviceStatus(ringer = Ringer.RING), false).glyph)
        assertEquals(GlyphType.VIBRATE, tileState(OsTile.SOUND, DeviceStatus(ringer = Ringer.VIBRATE), false).glyph)
        val silent = tileState(OsTile.SOUND, DeviceStatus(ringer = Ringer.SILENT), false)
        assertEquals(GlyphType.MUTE, silent.glyph)
        assertFalse(silent.on)
    }

    @Test
    fun systemActionTilesSayWhenTheyNeedAccess() {
        for (tile in listOf(OsTile.LOCK, OsTile.SCREENSHOT, OsTile.POWER)) {
            assertEquals("Needs access", tileState(tile, DeviceStatus(), false).detail)
            assertEquals("Tap", tileState(tile, DeviceStatus(), true).detail)
        }
        assertEquals("Needs access", tileState(OsTile.ROTATE, DeviceStatus(canWriteSettings = false), false).detail)
        assertEquals("Locked", tileState(OsTile.ROTATE, DeviceStatus(canWriteSettings = true, autoRotate = false), false).detail)
    }

    @Test
    fun wifiBarsFollowSignal() {
        assertEquals(4, OsControls.wifiBars(-50))
        assertEquals(3, OsControls.wifiBars(-60))
        assertEquals(2, OsControls.wifiBars(-70))
        assertEquals(1, OsControls.wifiBars(-85))
        assertEquals(0, OsControls.wifiBars(-95))
    }

    @Test
    fun recentsAreNewestFirstAndForgettable() {
        val mail = app("Mail")
        val maps = app("Maps")
        val music = app("Music")
        val notes = app("Notes")
        val apps = listOf(mail, maps, music, notes)
        val usage = mapOf(
            mail.key to AppUsage(3, 1_000L),
            maps.key to AppUsage(1, 3_000L),
            music.key to AppUsage(9, 2_000L),
        )
        val list = LauncherViewModel.recentApps(apps, usage, emptyMap(), emptyMap())
        assertEquals(listOf("Maps", "Music", "Mail"), list.map { it.app.label })

        // Swiped away: gone, until it's opened again after that.
        val hidden = mapOf(maps.key to 3_500L)
        assertEquals(listOf("Music", "Mail"), LauncherViewModel.recentApps(apps, usage, emptyMap(), hidden).map { it.app.label })
        val reopened = usage + (maps.key to AppUsage(2, 4_000L))
        assertEquals("Maps", LauncherViewModel.recentApps(apps, reopened, emptyMap(), hidden).first().app.label)

        // Clear all hides everything opened before it.
        val cleared = mapOf(LauncherViewModel.ALL_RECENTS to 5_000L)
        assertTrue(LauncherViewModel.recentApps(apps, reopened, emptyMap(), cleared).isEmpty())
    }

    @Test
    fun usageAccessAddsAppsOpenedElsewhere() {
        val mail = app("Mail")
        val notes = app("Notes")
        val notes2 = app("Notes", activity = "Widgets")
        val apps = listOf(mail, notes, notes2)
        val usage = mapOf(mail.key to AppUsage(1, 1_000L))
        val system = mapOf(notes.packageName to 2_000L, "com.example.unknown" to 9_000L, mail.packageName to 500L)
        val list = LauncherViewModel.recentApps(apps, usage, system, emptyMap())
        // Notes once (its first entry), unknown packages skipped, Mail keeps its newer Aether time.
        assertEquals(listOf(notes.key, mail.key), list.map { it.app.key })
        assertEquals(1_000L, list.last().lastMillis)
    }

    @Test
    fun effectsOverOtherAppsFollowTheSwitch() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.aether.launcher.data.Prefs(app)
        prefs.saveSettings(com.aether.launcher.data.LauncherSettings(fxOverApps = true))
        val service = org.robolectric.Robolectric.buildService(com.aether.launcher.system.AetherAccessService::class.java).create().get()
        service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
        assertTrue("the effects layer goes up with the switch on", service.effectsShowing)
        // Events it can't place (no source) are ignored without a fuss.
        val e = android.view.accessibility.AccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED).apply { packageName = "com.example.app" }
        service.onAccessibilityEvent(e)
        service.onAccessibilityEvent(null)
        // Turning it off in Aether takes it down live.
        prefs.saveSettings(prefs.loadSettings().copy(fxOverApps = false))
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300))
        assertFalse("and comes down when it's turned off", service.effectsShowing)
        service.onDestroy()
    }
}
