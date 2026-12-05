package com.aether.launcher.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlin.math.exp

/**
 * Hears the beat of whatever the phone is playing. Android only lets an app look at the
 * sound going out of the speakers (never the microphone) if it holds the audio permission,
 * so this only runs when Beat sync is on and you've allowed it. It works on loudness
 * alone, in memory: a beat is a jump in energy well above the last second's average.
 */
@Stable
class BeatDetector {
    private var visualizer: Visualizer? = null
    private val history = FloatArray(40)
    private var filled = 0
    private var at = 0

    @Volatile private var lastBeat = 0L
    @Volatile private var lastEnergy = 0f
    private val gaps = ArrayDeque<Long>()

    /** Beats per minute, from the last few gaps; 0 until it has heard enough. */
    @Volatile var bpm = 0
        private set

    val running: Boolean get() = visualizer != null

    /** 1 right on a beat, easing to 0 over about a fifth of a second. */
    fun level(now: Long = System.nanoTime()): Float {
        if (lastBeat == 0L) return 0f
        val ms = (now - lastBeat) / 1e6f
        return if (ms > 600f) 0f else exp(-ms / 140f)
    }

    /** Whether music is loud enough right now to call it playing. */
    val hearing: Boolean get() = lastEnergy > 4f && System.nanoTime() - lastBeat < 3_000_000_000L

    fun start(context: Context): Boolean {
        if (visualizer != null) return true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return false
        return runCatching {
            val v = Visualizer(0)
            v.captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtLeast(256)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(vis: Visualizer?, waveform: ByteArray?, samplingRate: Int) {
                        if (waveform != null) feed(waveform)
                    }
                    override fun onFftDataCapture(vis: Visualizer?, fft: ByteArray?, samplingRate: Int) = Unit
                },
                Visualizer.getMaxCaptureRate(),
                true,
                false,
            )
            v.enabled = true
            visualizer = v
            true
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching { visualizer?.enabled = false }
        visualizer?.release()
        visualizer = null
        filled = 0
        lastBeat = 0L
    }

    /** One capture of 8-bit unsigned samples. Public so it can be fed in tests. */
    fun feed(samples: ByteArray, now: Long = System.nanoTime()) {
        var e = 0f
        for (b in samples) {
            val v = (b.toInt() and 0xFF) - 128
            e += v * v
        }
        e /= samples.size.coerceAtLeast(1)
        lastEnergy = e
        val avg = if (filled == 0) e else history.take(filled).average().toFloat()
        history[at] = e
        at = (at + 1) % history.size
        if (filled < history.size) filled++
        if (filled > 8 && e > avg * 1.45f && e > 6f && now - lastBeat > 280_000_000L) {
            if (lastBeat != 0L) {
                gaps.addLast(now - lastBeat)
                while (gaps.size > 8) gaps.removeFirst()
                val median = gaps.sorted()[gaps.size / 2]
                if (median in 300_000_000L..1_500_000_000L) bpm = (60_000_000_000L / median).toInt()
            }
            lastBeat = now
        }
    }
}

val LocalBeat = staticCompositionLocalOf<BeatDetector?> { null }

/** A detector that runs while [enabled] and the permission is granted. */
@Composable
fun rememberBeat(enabled: Boolean): BeatDetector? {
    val context = LocalContext.current
    val detector = remember { BeatDetector() }
    DisposableEffect(enabled) {
        if (enabled) detector.start(context)
        onDispose { detector.stop() }
    }
    return if (enabled) detector else null
}
