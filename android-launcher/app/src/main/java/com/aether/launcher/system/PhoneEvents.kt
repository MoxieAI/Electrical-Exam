package com.aether.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Calendar
import kotlin.math.sqrt

/** Things the phone does that the home screen reacts to. */
enum class PhoneEventKind {
    /** Charger in: a bolt runs up from the port. */
    PLUGGED,
    UNPLUGGED,

    /** Charged to 100%: fireworks. */
    FULL,

    /** Battery at 15% or less: the metal dulls. */
    LOW,

    /** Screen unlocked: chrome curtains open. */
    UNLOCK,

    /** A new app: a comet carries it in. */
    INSTALL,

    /** An app removed: a little tombstone. */
    UNINSTALL,
    AIRPLANE_ON,
    AIRPLANE_OFF,
    HEADPHONES_IN,
    HEADPHONES_OUT,

    /** A hard shake: everything tumbles. */
    SHAKE,

    /** Unlocked between 1 and 4 am: the moon tells you to sleep. */
    LATE_NIGHT,
}

data class PhoneEvent(val kind: PhoneEventKind, val label: String? = null)

/**
 * Listens for charger, battery, unlock, airplane mode, headphones and shakes while the
 * launcher is on screen, and calls [onEvent] for each. Sticky broadcasts that replay the
 * current state on registration are ignored, so only real changes fire.
 */
@Composable
fun PhoneEventsEffect(enabled: Boolean, onEvent: (PhoneEvent) -> Unit) {
    val context = LocalContext.current
    val emit by rememberUpdatedState(onEvent)
    DisposableEffect(context, enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        var lastPercent = -1
        var wasFull = false
        var wasLow = false
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                if (isInitialStickyBroadcast) {
                    if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                        val pct = percent(intent)
                        lastPercent = pct
                        wasFull = pct >= 100
                        wasLow = pct in 0..15
                    }
                    return
                }
                when (intent.action) {
                    Intent.ACTION_POWER_CONNECTED -> emit(PhoneEvent(PhoneEventKind.PLUGGED))
                    Intent.ACTION_POWER_DISCONNECTED -> emit(PhoneEvent(PhoneEventKind.UNPLUGGED))
                    Intent.ACTION_USER_PRESENT -> {
                        emit(PhoneEvent(PhoneEventKind.UNLOCK))
                        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        if (hour in 1..3) emit(PhoneEvent(PhoneEventKind.LATE_NIGHT))
                    }
                    Intent.ACTION_AIRPLANE_MODE_CHANGED -> emit(
                        PhoneEvent(if (intent.getBooleanExtra("state", false)) PhoneEventKind.AIRPLANE_ON else PhoneEventKind.AIRPLANE_OFF),
                    )
                    AudioManager.ACTION_HEADSET_PLUG -> emit(
                        PhoneEvent(if (intent.getIntExtra("state", 0) == 1) PhoneEventKind.HEADPHONES_IN else PhoneEventKind.HEADPHONES_OUT),
                    )
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val pct = percent(intent)
                        val charging = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1).let {
                            it == BatteryManager.BATTERY_STATUS_CHARGING || it == BatteryManager.BATTERY_STATUS_FULL
                        }
                        if (pct >= 100 && !wasFull && charging) emit(PhoneEvent(PhoneEventKind.FULL))
                        if (pct in 0..15 && !wasLow && !charging && lastPercent > pct) emit(PhoneEvent(PhoneEventKind.LOW))
                        wasFull = pct >= 100
                        wasLow = pct in 0..15
                        lastPercent = pct
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        // All of these are protected broadcasts that only the system can send.
        runCatching { ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED) }

        // Shake: a jolt well above gravity, twice within half a second.
        val sensors = context.getSystemService(SensorManager::class.java)
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastJolt = 0L
        var lastShake = 0L
        val shake = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = Triple(event.values[0], event.values[1], event.values[2])
                val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                if (g < 2.6f) return
                val now = event.timestamp / 1_000_000L
                if (now - lastJolt in 80..500 && now - lastShake > 2500) {
                    lastShake = now
                    emit(PhoneEvent(PhoneEventKind.SHAKE))
                }
                lastJolt = now
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accel != null) sensors.registerListener(shake, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            sensors?.unregisterListener(shake)
        }
    }
}

private fun percent(intent: Intent): Int {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    return if (level >= 0 && scale > 0) level * 100 / scale else -1
}

/** True when airplane mode is on right now. */
fun isAirplaneMode(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
