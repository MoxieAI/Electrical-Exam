package com.aether.launcher.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.content.edit
import com.aether.launcher.data.Prefs
import java.util.Calendar
import java.util.Date

/**
 * Bedtime: what the phone does every night and undoes every morning. Times are minutes after
 * midnight; a plan whose start is later than its end runs through midnight.
 */
data class BedtimePlan(
    val enabled: Boolean = false,
    val start: Int = 22 * 60 + 30,
    val end: Int = 7 * 60,
    val grayscale: Boolean = true,
    val nightLight: Boolean = true,
    val doNotDisturb: Boolean = true,
    val quiet: Boolean = false,
) {
    fun encode(): String = listOf(flag(enabled), start, end, flag(grayscale), flag(nightLight), flag(doNotDisturb), flag(quiet)).joinToString("|")

    companion object {
        const val DAY = 24 * 60

        private fun flag(on: Boolean) = if (on) 1 else 0

        fun decode(text: String?): BedtimePlan {
            val p = text?.split('|').orEmpty()
            if (p.size < 7) return BedtimePlan()
            val usual = BedtimePlan()
            fun minute(s: String, fallback: Int) = s.toIntOrNull()?.takeIf { it in 0 until DAY } ?: fallback
            return BedtimePlan(
                enabled = p[0] == "1",
                start = minute(p[1], usual.start),
                end = minute(p[2], usual.end),
                grayscale = p[3] == "1",
                nightLight = p[4] == "1",
                doNotDisturb = p[5] == "1",
                quiet = p[6] == "1",
            )
        }
    }
}

/**
 * Starts and ends bedtime, on schedule or by hand, and puts back exactly what the phone had
 * before. Grayscale, night light and quiet pop-ups need Power mode's secure settings; Do Not
 * Disturb needs its own access. Whatever isn't allowed is skipped, never forced, and nothing
 * here ever opens a screen: it runs from an alarm while the phone sleeps.
 */
object Bedtime {
    const val ACTION = "com.aether.launcher.action.BEDTIME"

    private const val KEY_PLAN = "bedtime_plan"
    private const val KEY_ACTIVE = "bedtime_active"
    private const val KEY_BEFORE = "bedtime_before"
    private const val KEY_UNTIL = "bedtime_until"
    private const val KEY_SKIP_UNTIL = "bedtime_skip_until"

    /** The key Do Not Disturb's old filter is kept under, next to the screens' snapshots. */
    private const val DND = "DND"

    private fun prefs(context: Context) = Prefs.shared(context)

    fun plan(context: Context): BedtimePlan = BedtimePlan.decode(prefs(context).getString(KEY_PLAN, null))

    /** Saves [plan] and brings the phone in line with it. */
    fun setPlan(context: Context, plan: BedtimePlan, now: Long = System.currentTimeMillis()) {
        prefs(context).edit { putString(KEY_PLAN, plan.encode()) }
        sync(context, now)
    }

    fun active(context: Context): Boolean = prefs(context).getBoolean(KEY_ACTIVE, false)

    // ---- Time ----

    /** Whether [minute] (after midnight) falls inside a window from [start] to [end]. */
    fun inWindow(minute: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> minute in start until end
        else -> minute >= start || minute < end
    }

    /** The first moment after [now] that the clock reads [minute] past midnight. */
    fun nextAt(now: Long, minute: Int): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= now) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    fun minuteOf(now: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    /** "10:30 PM" or "22:30", the way the phone writes times. */
    fun timeText(context: Context, minute: Int): String {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
        }
        return DateFormat.getTimeFormat(context).format(Date(c.timeInMillis))
    }

    /** What the bedtime tile says under its name. */
    fun note(context: Context): String {
        val plan = plan(context)
        return when {
            active(context) -> "Until " + timeText(context, plan.end)
            plan.enabled -> "At " + timeText(context, plan.start)
            else -> "Off"
        }
    }

    // ---- Starting and ending ----

    /** Brings the phone in line with the plan now, and sets the alarm for the next change. */
    fun sync(context: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        val plan = plan(context)
        val inside = plan.enabled && inWindow(minuteOf(now), plan.start, plan.end)
        val skipped = now < p.getLong(KEY_SKIP_UNTIL, 0L)
        val until = p.getLong(KEY_UNTIL, 0L)
        when {
            !active(context) && inside && !skipped -> begin(context, now)
            // Morning: the window has closed and tonight's end time has come.
            active(context) && !inside && until <= now -> finish(context, now, early = false)
        }
        schedule(context, now)
    }

    /** Starts bedtime by hand, or ends it early (and keeps it off for the rest of tonight). */
    fun toggleNow(context: Context, now: Long = System.currentTimeMillis()) {
        if (active(context)) finish(context, now, early = true) else begin(context, now)
        schedule(context, now)
    }

    private fun begin(context: Context, now: Long) {
        val plan = plan(context)
        val before = mutableMapOf<String, String>()
        if (Power.canWriteSecure(context)) {
            fun apply(which: PhoneLook.Screen, on: Boolean) {
                val was = PhoneLook.snapshot(context, which)
                if (PhoneLook.setScreen(context, which, on)) before[which.name] = was
            }
            if (plan.grayscale) apply(PhoneLook.Screen.GRAYSCALE, true)
            if (plan.nightLight) apply(PhoneLook.Screen.NIGHT_LIGHT, true)
            if (plan.quiet) apply(PhoneLook.Screen.POP_UPS, false)
        }
        val nm = notifications(context)
        if (plan.doNotDisturb && nm != null) {
            val was = runCatching { nm.currentInterruptionFilter }.getOrNull()
            val set = runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }.isSuccess
            if (was != null && set) before[DND] = was.toString()
        }
        prefs(context).edit {
            putBoolean(KEY_ACTIVE, true)
            putString(KEY_BEFORE, encodeBefore(before))
            putLong(KEY_UNTIL, nextAt(now, plan.end))
            remove(KEY_SKIP_UNTIL)
        }
    }

    private fun finish(context: Context, now: Long, early: Boolean) {
        val plan = plan(context)
        val p = prefs(context)
        // Put back only what bedtime changed, even if the plan has changed since.
        decodeBefore(p.getString(KEY_BEFORE, null)).forEach { (key, value) ->
            if (key == DND) {
                val filter = value.toIntOrNull()
                val nm = notifications(context)
                if (filter != null && nm != null) runCatching { nm.setInterruptionFilter(filter) }
            } else {
                PhoneLook.Screen.entries.firstOrNull { it.name == key }?.let { PhoneLook.restore(context, it, value) }
            }
        }
        p.edit {
            putBoolean(KEY_ACTIVE, false)
            remove(KEY_BEFORE)
            remove(KEY_UNTIL)
            // Ended early inside tonight's window: stay off until the window closes.
            if (early && plan.enabled && inWindow(minuteOf(now), plan.start, plan.end)) putLong(KEY_SKIP_UNTIL, nextAt(now, plan.end))
        }
    }

    /** The notification manager, only when Aether may change Do Not Disturb. */
    private fun notifications(context: Context): NotificationManager? {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return null
        return nm.takeIf { runCatching { it.isNotificationPolicyAccessGranted }.getOrDefault(false) }
    }

    internal fun encodeBefore(before: Map<String, String>): String = before.entries.joinToString(";") { "${it.key}=${it.value}" }

    internal fun decodeBefore(text: String?): Map<String, String> = text.orEmpty().split(';')
        .mapNotNull { part -> part.split('=', limit = 2).takeIf { it.size == 2 && it[0].isNotEmpty() }?.let { it[0] to it[1] } }
        .toMap()

    // ---- The alarm ----

    /** When the next start or end is due, or null when nothing is planned. */
    fun nextChange(context: Context, now: Long): Long? {
        val plan = plan(context)
        val until = prefs(context).getLong(KEY_UNTIL, 0L)
        val times = buildList {
            if (active(context) && until > now) add(until)
            if (plan.enabled) {
                add(nextAt(now, plan.start))
                add(nextAt(now, plan.end))
            }
        }
        return times.minOrNull()
    }

    private fun schedule(context: Context, now: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, BedtimeReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val at = nextChange(context, now)
        runCatching {
            // Not an exact alarm, so no special access is needed: Android may run it a few minutes late.
            if (at == null) am.cancel(intent) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}

/** Wakes for bedtime's start and end, and sets the next alarm again after a restart, an update or a clock change. */
class BedtimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Bedtime.ACTION,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> runCatching { Bedtime.sync(context) }
        }
    }
}
