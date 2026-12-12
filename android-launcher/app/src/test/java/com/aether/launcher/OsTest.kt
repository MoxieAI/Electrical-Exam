package com.aether.launcher

import android.content.ComponentName
import android.os.Process
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppUsage
import com.aether.launcher.data.ControlBackdrop
import com.aether.launcher.data.ControlLook
import com.aether.launcher.data.TileColor
import com.aether.launcher.data.TileShape
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.system.Net
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.Ringer
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.os.OsTile
import com.aether.launcher.ui.os.moveTile
import com.aether.launcher.ui.os.shownTiles
import com.aether.launcher.ui.os.storageLow
import com.aether.launcher.ui.os.storageText
import com.aether.launcher.ui.os.tileState
import com.aether.launcher.ui.os.timeoutText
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
    fun moreTilesReadThePhone() {
        // Every tile has a line under it, whatever the phone says.
        for (tile in OsTile.entries) {
            assertTrue("$tile detail", tileState(tile, DeviceStatus(), false).detail.isNotBlank())
            assertTrue("$tile detail", tileState(tile, DeviceStatus(canWriteSettings = true, nfc = true, alarm = "Fri 7:00 AM"), true).detail.isNotBlank())
        }
        assertEquals("Needs access", tileState(OsTile.TIMEOUT, DeviceStatus(canWriteSettings = false), false).detail)
        assertEquals("30 sec", tileState(OsTile.TIMEOUT, DeviceStatus(canWriteSettings = true, screenTimeout = 30_000), false).detail)
        assertEquals("2 min", timeoutText(120_000))
        assertFalse(tileState(OsTile.TIMEOUT, DeviceStatus(screenTimeout = 60_000), false).on)
        assertTrue(tileState(OsTile.TIMEOUT, DeviceStatus(screenTimeout = 1_800_000), false).on)
        assertTrue(tileState(OsTile.SAVER, DeviceStatus(batterySaver = true), false).on)
        assertEquals("Not on this phone", tileState(OsTile.NFC, DeviceStatus(nfc = null), false).detail)
        assertTrue(tileState(OsTile.NFC, DeviceStatus(nfc = true), false).on)
        assertEquals("None set", tileState(OsTile.ALARM, DeviceStatus(), false).detail)
        val alarm = tileState(OsTile.ALARM, DeviceStatus(alarm = "Fri 7:00 AM"), false)
        assertTrue(alarm.on)
        assertEquals("Fri 7:00 AM", alarm.detail)
    }

    @Test
    fun storageTileWarnsWhenThePhoneIsNearlyFull() {
        // 5.32 GB free of 128 GB, like a phone at 96%.
        val full = DeviceStatus(storageFree = 5_320_000_000L, storageTotal = 128_000_000_000L)
        assertTrue(storageLow(full))
        assertEquals("Almost full · 5.3 GB", storageText(full))
        assertTrue(tileState(OsTile.STORAGE, full, false).on)
        val roomy = DeviceStatus(storageFree = 64_000_000_000L, storageTotal = 128_000_000_000L)
        assertFalse(storageLow(roomy))
        assertEquals("64 GB free", storageText(roomy))
        assertEquals("Tap to see", storageText(DeviceStatus()))
    }

    @Test
    fun screenTimeoutStepsAroundAndBack() {
        assertEquals(60_000, OsControls.nextTimeout(30_000))
        assertEquals(15_000, OsControls.nextTimeout(1_800_000))
        // A timeout set elsewhere, between the steps, goes to the next one up.
        assertEquals(120_000, OsControls.nextTimeout(90_000))
        var t = 15_000
        val seen = HashSet<Int>()
        repeat(OsControls.TIMEOUTS.size) { seen += t; t = OsControls.nextTimeout(t) }
        assertEquals(OsControls.TIMEOUTS.size, seen.size)
        assertEquals(15_000, t)
    }

    @Test
    fun volumeStreamsSetInPlace() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        for (stream in OsControls.Stream.entries) {
            assertTrue("$stream", OsControls.setVolume(context, stream, 1f))
            assertEquals("$stream", audio.getStreamMaxVolume(stream.stream), audio.getStreamVolume(stream.stream))
        }
        // The alarm never goes fully quiet from the slider.
        OsControls.setVolume(context, OsControls.Stream.ALARM, 0f)
        assertEquals(1, audio.getStreamVolume(android.media.AudioManager.STREAM_ALARM))
        OsControls.setVolume(context, OsControls.Stream.MEDIA, 0f)
        assertEquals(0, audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
        val read = OsControls.read(context)
        assertEquals(0f, read.mediaVolume, 0.001f)
        assertTrue(read.alarmVolume > 0f)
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

    @Test
    fun theControlCenterLookIsSavedAndReadBack() {
        val d = ControlLook()
        assertEquals("every tile until you pick", OsTile.entries, shownTiles(d))
        assertEquals(d, ControlLook.decode(d.encode()))
        assertEquals(d, ControlLook.decode(null))
        assertEquals(d, ControlLook.decode("nonsense;;=;x"))
        val mine = ControlLook(
            tiles = listOf("TORCH", "WIFI", "BEDTIME"),
            columns = 5,
            shape = TileShape.CIRCLE,
            color = TileColor.ROSE,
            backdrop = ControlBackdrop.GLOW,
            clock = false,
            labels = false,
            sliders = false,
            media = false,
            buttons = false,
        )
        val back = ControlLook.decode(mine.encode())
        assertEquals(mine, back)
        assertEquals(listOf(OsTile.TORCH, OsTile.WIFI, OsTile.BEDTIME), shownTiles(back))
        // An empty pick stays empty; unknown tiles (from a newer version) and repeats are dropped; columns stay sensible.
        assertEquals(emptyList<OsTile>(), shownTiles(ControlLook.decode(ControlLook(tiles = emptyList()).encode())))
        assertEquals(listOf(OsTile.WIFI), shownTiles(ControlLook.decode("tiles=WIFI,TELEPORT,WIFI")))
        assertEquals(ControlLook.MAX_COLUMNS, ControlLook.decode("columns=9").columns)
        assertEquals(ControlLook.MIN_COLUMNS, ControlLook.decode("columns=1").columns)
    }

    @Test
    fun tilesMoveWithinTheirRow() {
        val tiles = listOf(OsTile.WIFI, OsTile.TORCH, OsTile.LOCK)
        assertEquals(listOf(OsTile.TORCH, OsTile.WIFI, OsTile.LOCK), moveTile(tiles, OsTile.TORCH, -1))
        assertEquals(listOf(OsTile.WIFI, OsTile.LOCK, OsTile.TORCH), moveTile(tiles, OsTile.TORCH, 1))
        assertEquals("never past the ends", tiles, moveTile(tiles, OsTile.WIFI, -1))
        assertEquals(tiles, moveTile(tiles, OsTile.LOCK, 5))
        assertEquals(tiles, moveTile(tiles, OsTile.CAMERA, 1))
    }
}
