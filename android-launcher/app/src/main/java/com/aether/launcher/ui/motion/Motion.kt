package com.aether.launcher.ui.motion

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.exp

/**
 * One shared clock, in seconds, that every ambient animation reads from inside draw or
 * graphicsLayer blocks. Reading it there invalidates only drawing, never composition, so
 * dozens of animated icons cost one frame callback. Compose pauses it while the launcher
 * is in the background.
 */
val LocalAnimTime = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

/** Wraps so float precision stays fine on a launcher that runs for days. */
private const val TIME_WRAP_SECONDS = 14_400f

@Composable
fun rememberAnimationTime(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = now
                time.floatValue = (time.floatValue + dt) % TIME_WRAP_SECONDS
            }
        }
    }
    return time
}

fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

fun easeOutBack(x: Float, overshoot: Float = 1.70158f): Float {
    val c3 = overshoot + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + overshoot * t * t
}

fun easeOutCubic(x: Float): Float {
    val t = 1f - x.coerceIn(0f, 1f)
    return 1f - t * t * t
}

fun smoothstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Local 0..1 progress for item [index] of a staggered entrance driven by one global
 * [progress]. With the defaults every item reaches 1 exactly when progress reaches 1.
 */
fun stagger(progress: Float, index: Int, step: Float = 0.045f, maxDelay: Float = 0.45f): Float {
    val delay = (index * step).coerceAtMost(maxDelay)
    return ((progress - delay) / (1f - maxDelay)).coerceIn(0f, 1f)
}

/** Current device tilt, for anything that wants to catch the light (chrome reflections, parallax). */
val LocalTilt = staticCompositionLocalOf<State<Offset>> { mutableStateOf(Offset.Zero) }

/**
 * Device tilt from the gravity sensor, smoothed, in -1..1 on each axis. Used for parallax:
 * background layers drift one way, icons the other. Only listens while resumed.
 */
@Composable
fun rememberTilt(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tilt = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, lifecycleOwner) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!enabled || sensors == null || sensor == null) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose { }
        }

        var fx = 0f
        var fy = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val tx = (-event.values[0] / 4.5f).coerceIn(-1f, 1f)
                val ty = ((event.values[1] - 6.5f) / 4.5f).coerceIn(-1f, 1f)
                fx += (tx - fx) * 0.12f
                fy += (ty - fy) * 0.12f
                tilt.value = Offset(fx, fy)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        var registered = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!registered) {
                    sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                    registered = true
                }
                Lifecycle.Event.ON_PAUSE -> if (registered) {
                    sensors.unregisterListener(listener)
                    registered = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (registered) sensors.unregisterListener(listener)
        }
    }
    return tilt
}

/**
 * Expanding rings of force. Tapping empty space or pressing Home emits one; every icon
 * asks how much it is displaced right now and hops as the wavefront passes under it.
 */
class ShockwaveField {
    private class Wave(val origin: Offset, val start: Float, val strength: Float)

    private val waves = ArrayList<Wave>(4)

    fun emit(origin: Offset, now: Float, strength: Float) {
        waves.removeAll { now - it.start > LIFE || now < it.start }
        if (waves.size >= 4) waves.removeAt(0)
        waves.add(Wave(origin, now, strength))
    }

    /** Roughly 0..1: how hard the wavefronts are pushing at [point] right now. */
    fun displacement(point: Offset, now: Float, density: Float): Float {
        if (waves.isEmpty()) return 0f
        val speed = 1100f * density
        val width = 56f * density
        var sum = 0f
        for (i in waves.indices) {
            val w = waves[i]
            val age = now - w.start
            if (age < 0f || age > LIFE) continue
            val x = ((point - w.origin).getDistance() - age * speed) / width
            sum += exp(-x * x) * exp(-age * 1.8f) * w.strength
        }
        return sum
    }

    private companion object {
        const val LIFE = 2.2f
    }
}

val LocalShockwaves = staticCompositionLocalOf { ShockwaveField() }
