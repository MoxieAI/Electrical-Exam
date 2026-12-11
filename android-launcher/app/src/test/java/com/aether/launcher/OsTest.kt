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
    fun lockScreenComesUpWhenTheScreenGoesOff() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = com.aether.launcher.data.Prefs(app)
        prefs.saveSettings(com.aether.launcher.data.LauncherSettings(lockScreen = true))
        val service = org.robolectric.Robolectric.buildService(com.aether.launcher.system.AetherAccessService::class.java).create().get()
        service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
        assertTrue("watches for the screen going off", service.lockWatching)
        val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.clearNextStartedActivities()
        app.sendBroadcast(android.content.Intent(android.content.Intent.ACTION_SCREEN_OFF))
        looper.idle()
        assertEquals(LockActivity::class.java.name, shadowApp.nextStartedActivity?.component?.className)
        // Not over a call: the phone's call screen stays in front.
        val audio = app.getSystemService(android.media.AudioManager::class.java)
        audio.mode = android.media.AudioManager.MODE_IN_CALL
        app.sendBroadcast(android.content.Intent(android.content.Intent.ACTION_SCREEN_OFF))
        looper.idle()
        assertEquals(null, shadowApp.nextStartedActivity)
        audio.mode = android.media.AudioManager.MODE_NORMAL
        // Turned off in Aether: it stops watching.
        prefs.saveSettings(prefs.loadSettings().copy(lockScreen = false))
        looper.idleFor(java.time.Duration.ofMillis(300))
        assertFalse(service.lockWatching)
        service.onDestroy()
    }

    @Test
    fun lockScreenOnlyLetsYouInThroughThePhonesLock() {
        // The lock screen animates for as long as it is up: let frames wait for the clock,
        // so the looper can go idle between them.
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        try {
            val controller = org.robolectric.Robolectric.buildActivity(LockActivity::class.java).setup()
            val activity = controller.get()
            assertTrue("shows over the phone's lock", org.robolectric.Shadows.shadowOf(activity).showWhenLocked)
            val keyguard = org.robolectric.Shadows.shadowOf(activity.getSystemService(android.app.KeyguardManager::class.java))
            keyguard.setKeyguardLocked(true)
            // Back never skips it.
            activity.onBackPressedDispatcher.onBackPressed()
            assertFalse(activity.isFinishing)
            // Swiping up asks the phone's lock; backing out of the PIN leaves Aether's lock up.
            activity.unlock(null)
            assertFalse("waits for the phone's lock", activity.isFinishing)
            keyguard.setKeyguardLocked(true)
            assertFalse(activity.isFinishing)
            // The PIN goes in: the lock screen goes away.
            activity.unlock(null)
            keyguard.setKeyguardLocked(false)
            assertTrue(activity.isFinishing)
            controller.destroy()
        } finally {
            org.robolectric.shadows.ShadowChoreographer.setPaused(false)
        }
    }

    @Test
    fun lockScreenCameraStaysLockedAndAFingerprintClosesIt() {
        // The lock screen animates for as long as it is up: let frames wait for the clock,
        // so the looper can go idle between them.
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        try {
            val controller = org.robolectric.Robolectric.buildActivity(LockActivity::class.java).setup()
            val activity = controller.get()
            val keyguard = org.robolectric.Shadows.shadowOf(activity.getSystemService(android.app.KeyguardManager::class.java))
            keyguard.setKeyguardLocked(true)
            activity.camera()
            // Over the lock, the camera that can't see your photos.
            assertEquals(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE, org.robolectric.Shadows.shadowOf(activity).nextStartedActivity?.action)
            assertFalse(activity.isFinishing)
            // Unlocking any other way (the fingerprint sensor, a face) closes it too.
            val present = android.content.Intent(android.content.Intent.ACTION_USER_PRESENT)
            val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
            val receivers = org.robolectric.Shadows.shadowOf(app).registeredReceivers.filter { it.intentFilter.hasAction(present.action) }
            assertTrue("listens for the phone unlocking", receivers.isNotEmpty())
            receivers.forEach { it.broadcastReceiver.onReceive(activity, present) }
            assertTrue(activity.isFinishing)
            controller.destroy()
        } finally {
            org.robolectric.shadows.ShadowChoreographer.setPaused(false)
        }
    }
}
