package com.aether.launcher

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.Bedtime
import com.aether.launcher.system.BedtimePlan
import com.aether.launcher.system.BedtimeReceiver
import com.aether.launcher.system.Power
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.util.Calendar

/** Bedtime: the window math, what it turns on, and that the morning puts back exactly what was there. */
@RunWith(RobolectricTestRunner::class)
class BedtimeTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val context: Context get() = app
    private val cr get() = app.contentResolver
    private val nm get() = app.getSystemService(NotificationManager::class.java)

    @Before
    fun fresh() {
        Prefs.shared(app).edit().clear().commit()
        shadowOf(app).denyPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        Power.testShell = null
    }

    @After
    fun clear() {
        Power.testShell = null
    }

    /** A moment on a fixed day, in the phone's own time zone. */
    private fun at(day: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.MARCH, day, hour, minute, 0)
    }.timeInMillis

    private fun unlockEverything() {
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_SECURE_SETTINGS)
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
    }

    private fun night(plan: BedtimePlan = BedtimePlan(enabled = true, quiet = true)) =
        Prefs.shared(app).edit().putString("bedtime_plan", plan.encode()).commit()

    private fun secure(key: String, usual: Int) = Settings.Secure.getInt(cr, key, usual)
    private fun global(key: String, usual: Int) = Settings.Global.getInt(cr, key, usual)

    @Test
    fun windowsWorkAcrossMidnight() {
        val start = 22 * 60 + 30
        val end = 7 * 60
        assertTrue(Bedtime.inWindow(start, start, end))
        assertTrue(Bedtime.inWindow(23 * 60 + 59, start, end))
        assertTrue(Bedtime.inWindow(0, start, end))
        assertTrue(Bedtime.inWindow(6 * 60 + 59, start, end))
        assertFalse("the end minute is morning", Bedtime.inWindow(end, start, end))
        assertFalse(Bedtime.inWindow(12 * 60, start, end))
        assertFalse(Bedtime.inWindow(22 * 60 + 29, start, end))
        // A window inside one day, and an empty one.
        assertTrue(Bedtime.inWindow(13 * 60 + 30, 13 * 60, 14 * 60))
        assertFalse(Bedtime.inWindow(14 * 60, 13 * 60, 14 * 60))
        assertFalse(Bedtime.inWindow(9 * 60, 9 * 60, 9 * 60))
    }

    @Test
    fun nextTimesAreAlwaysAhead() {
        val now = at(10, 21)
        assertEquals(at(10, 22, 30), Bedtime.nextAt(now, 22 * 60 + 30))
        assertEquals(at(11, 7), Bedtime.nextAt(now, 7 * 60))
        assertEquals("a time that's now is tomorrow's", at(11, 21), Bedtime.nextAt(now, 21 * 60))
        assertEquals(21 * 60 + 15, Bedtime.minuteOf(at(10, 21, 15)))
    }

    @Test
    fun plansSaveAndReadBack() {
        val plan = BedtimePlan(enabled = true, start = 23 * 60, end = 6 * 60 + 30, grayscale = false, nightLight = true, doNotDisturb = false, quiet = true)
        assertEquals(plan, BedtimePlan.decode(plan.encode()))
        assertEquals(BedtimePlan(), BedtimePlan.decode(null))
        assertEquals(BedtimePlan(), BedtimePlan.decode("junk"))
        // A time past the end of the day falls back to the usual one.
        assertEquals(BedtimePlan().start, BedtimePlan.decode("1|9999|420|1|1|1|0").start)
        val before = mapOf("GRAYSCALE" to "0/11", "DND" to "1")
        assertEquals(before, Bedtime.decodeBefore(Bedtime.encodeBefore(before)))
        assertEquals(emptyMap<String, String>(), Bedtime.decodeBefore("=x;;junk"))
    }

    @Test
    fun nightTurnsItAllOnAndMorningPutsBackExactlyWhatWasThere() {
        unlockEverything()
        // Color correction was set up for red-green but switched off; the rest are usual.
        Settings.Secure.putInt(cr, "accessibility_display_daltonizer", 11)
        Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", 0)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        night()

        Bedtime.sync(context, at(10, 21))
        assertFalse("not yet", Bedtime.active(context))

        Bedtime.sync(context, at(10, 23))
        assertTrue(Bedtime.active(context))
        assertEquals(1, secure("accessibility_display_daltonizer_enabled", 0))
        assertEquals(0, secure("accessibility_display_daltonizer", -1))
        assertEquals(1, secure("night_display_activated", 0))
        assertEquals(0, global("heads_up_notifications_enabled", 1))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
        assertEquals("Until " + Bedtime.timeText(context, 7 * 60), Bedtime.note(context))

        Bedtime.sync(context, at(11, 3))
        assertTrue("still night", Bedtime.active(context))

        Bedtime.sync(context, at(11, 7, 5))
        assertFalse("morning", Bedtime.active(context))
        assertEquals(0, secure("accessibility_display_daltonizer_enabled", -1))
        assertEquals(11, secure("accessibility_display_daltonizer", -1))
        assertEquals(0, secure("night_display_activated", -1))
        assertEquals(1, global("heads_up_notifications_enabled", -1))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertEquals("At " + Bedtime.timeText(context, 22 * 60 + 30), Bedtime.note(context))
    }

    @Test
    fun endingEarlyKeepsItOffTonightOnly() {
        unlockEverything()
        night()
        Bedtime.sync(context, at(10, 23))
        assertTrue(Bedtime.active(context))

        Bedtime.toggleNow(context, at(10, 23, 30))
        assertFalse(Bedtime.active(context))
        assertEquals(0, secure("night_display_activated", -1))
        Bedtime.sync(context, at(10, 23, 45))
        assertFalse("it stays off for the rest of tonight", Bedtime.active(context))
        Bedtime.sync(context, at(11, 2))
        assertFalse(Bedtime.active(context))

        Bedtime.sync(context, at(11, 22, 45))
        assertTrue("and comes back tomorrow night", Bedtime.active(context))
    }

    @Test
    fun startedByHandItRunsUntilTheMorning() {
        unlockEverything()
        Bedtime.toggleNow(context, at(10, 15))
        assertTrue(Bedtime.active(context))
        assertEquals(1, secure("night_display_activated", 0))
        Bedtime.sync(context, at(10, 20))
        assertTrue("the plan is off, but a hand start lasts till the end time", Bedtime.active(context))
        Bedtime.sync(context, at(11, 7, 1))
        assertFalse(Bedtime.active(context))
        assertEquals(0, secure("night_display_activated", -1))
    }

    @Test
    fun morningUndoesWhatNightDidEvenIfThePlanChanged() {
        unlockEverything()
        night()
        Bedtime.sync(context, at(10, 23))
        assertEquals(1, secure("accessibility_display_daltonizer_enabled", 0))
        // Gray taken off the list in the middle of the night: the morning still undoes it.
        Bedtime.setPlan(context, BedtimePlan(enabled = true, grayscale = false), at(10, 23, 30))
        assertTrue(Bedtime.active(context))
        Bedtime.sync(context, at(11, 7, 1))
        assertEquals(0, secure("accessibility_display_daltonizer_enabled", -1))
    }

    @Test
    fun withoutAccessNothingIsTouched() {
        night()
        Bedtime.sync(context, at(10, 23))
        assertTrue("bedtime runs", Bedtime.active(context))
        assertEquals(-1, secure("night_display_activated", -1))
        assertEquals(-1, secure("accessibility_display_daltonizer_enabled", -1))
        assertEquals(-1, global("heads_up_notifications_enabled", -1))
        Bedtime.sync(context, at(11, 7, 1))
        assertFalse(Bedtime.active(context))
        assertEquals(-1, secure("night_display_activated", -1))
    }

    @Test
    fun theAlarmIsSetForTheNextChangeAndClearedWhenOff() {
        val am = shadowOf(app.getSystemService(AlarmManager::class.java))
        night()
        Bedtime.sync(context, at(10, 21))
        assertEquals(at(10, 22, 30), am.peekNextScheduledAlarm()?.triggerAtTime)
        Bedtime.sync(context, at(10, 23))
        assertEquals(at(11, 7), am.peekNextScheduledAlarm()?.triggerAtTime)

        Bedtime.setPlan(context, BedtimePlan(enabled = false), at(11, 8))
        assertNull(Bedtime.nextChange(context, at(11, 8)))
        assertNull(am.peekNextScheduledAlarm())
    }

    @Test
    fun theReceiverSyncsOnRestartAndIgnoresStrangers() {
        val am = shadowOf(app.getSystemService(AlarmManager::class.java))
        night()
        BedtimeReceiver().onReceive(context, Intent("com.zorblax.SOMETHING"))
        assertNull(am.peekNextScheduledAlarm())
        BedtimeReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(am.peekNextScheduledAlarm() != null)
    }
}
