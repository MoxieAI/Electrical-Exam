package com.aether.launcher.system

import com.aether.launcher.data.BuddyVoice
import com.aether.launcher.data.ClickPack
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Every sound in Aether is made here, in code: short synth tones for taps, launches and the
 * drawer, a notification chime, and three buddy voices. Nothing is sampled or downloaded;
 * the samples are rendered once to small WAV files in the cache.
 */
object Synth {
    const val RATE = 22050

    enum class Tone {
        DRIP, GLASS, POP, COIN, LASER, BIT, THUD, SPARK, CRACK, BUBBLE, BONK, PORTAL, GLINT, BOING, SWOOSH, LAUNCH, CRIT, TICK, CHIME,

        // Key sounds for Chrome Keys: a typewriter's strike, a mechanical key, a wood block and an arcade blip.
        TYPE, CLACK, WOOD, BLIP,
    }

    /** The tap sound for each click pack. */
    fun tapTone(pack: ClickPack): Tone = when (pack) {
        ClickPack.NONE -> Tone.TICK
        ClickPack.CROWN_RIG -> Tone.COIN
        ClickPack.NIGHT_BUNNY -> Tone.BUBBLE
        ClickPack.LIQUID_CHROME -> Tone.DRIP
        ClickPack.VOLT -> Tone.SPARK
        ClickPack.BUBBLEGUM -> Tone.POP
        ClickPack.FROST -> Tone.GLASS
        ClickPack.MOLTEN -> Tone.THUD
        ClickPack.HOLO_Y2K -> Tone.BIT
        ClickPack.CARTOON -> Tone.BOING
        ClickPack.MEME -> Tone.BONK
        ClickPack.JOB_SITE -> Tone.CRACK
        ClickPack.COSMIC -> Tone.PORTAL
        ClickPack.LUXURY -> Tone.GLINT
        ClickPack.PHYSICS -> Tone.BOING
    }

    /** A running oscillator; frequency can change every sample without clicks. */
    private class Osc {
        var phase = 0.0
        fun next(freq: Double): Double {
            phase += freq / RATE
            if (phase > 1.0) phase -= 1.0
            return phase
        }
        fun sine(freq: Double) = sin(2.0 * PI * next(freq))
        fun square(freq: Double) = if (next(freq) < 0.5) 1.0 else -1.0
        fun saw(freq: Double) = 2.0 * next(freq) - 1.0
        fun tri(freq: Double) = next(freq).let { if (it < 0.5) 4.0 * it - 1.0 else 3.0 - 4.0 * it }
    }

    /** RBJ band-pass biquad, for vowels. */
    private class BandPass(f0: Double, q: Double) {
        private val b0: Double
        private val b2: Double
        private val a1: Double
        private val a2: Double
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        init {
            val w0 = 2.0 * PI * f0 / RATE
            val alpha = sin(w0) / (2.0 * q)
            val a0 = 1.0 + alpha
            b0 = alpha / a0
            b2 = -alpha / a0
            a1 = -2.0 * cos(w0) / a0
            a2 = (1.0 - alpha) / a0
        }

        fun run(x: Double): Double {
            val y = b0 * x + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x
            y2 = y1
            y1 = y
            return y
        }
    }

    private fun buffer(seconds: Double, block: (i: Int, t: Double) -> Double): DoubleArray {
        val n = (seconds * RATE).toInt()
        return DoubleArray(n) { block(it, it.toDouble() / RATE) }
    }

    private fun sweep(from: Double, to: Double, t: Double, dur: Double) = from * (to / from).pow((t / dur).coerceIn(0.0, 1.0))

    /** Attack in a couple of milliseconds so nothing clicks. */
    private fun attack(t: Double, a: Double = 0.003) = (t / a).coerceAtMost(1.0)

    fun render(tone: Tone): ShortArray {
        val rnd = Random(tone.ordinal + 7)
        val o = Osc()
        val o2 = Osc()
        val o3 = Osc()
        val out: DoubleArray = when (tone) {
            Tone.DRIP -> buffer(0.12) { _, t -> attack(t) * exp(-t * 32) * (o.sine(sweep(1500.0, 620.0, t, 0.07)) + 0.25 * o2.sine(2600.0) * exp(-t * 60)) }
            Tone.GLASS -> buffer(0.45) { _, t -> attack(t) * exp(-t * 12) * (o.sine(2093.0) + 0.6 * o2.sine(3160.0) + 0.35 * o3.sine(4420.0) * exp(-t * 20)) / 1.6 }
            Tone.POP -> buffer(0.08) { _, t -> attack(t, 0.001) * exp(-t * 55) * o.sine(sweep(950.0, 240.0, t, 0.05)) + (if (t < 0.004) (rnd.nextDouble() - 0.5) * 0.5 else 0.0) }
            Tone.COIN -> buffer(0.34) { _, t -> 0.35 * attack(t) * (if (t < 0.07) o.square(988.0) else o.square(1319.0) * exp(-(t - 0.07) * 11)) }
            Tone.LASER -> buffer(0.2) { _, t -> 0.45 * attack(t) * exp(-t * 9) * o.saw(sweep(2400.0, 180.0, t, 0.18)) }
            Tone.BIT -> buffer(0.15) { _, t ->
                val f = when { t < 0.04 -> 660.0; t < 0.08 -> 880.0; else -> 1320.0 }
                0.3 * attack(t) * o.square(f) * (if (t > 0.08) exp(-(t - 0.08) * 30) else 1.0)
            }
            Tone.THUD -> buffer(0.18) { _, t -> attack(t) * exp(-t * 22) * o.sine(sweep(150.0, 55.0, t, 0.12)) + (if (t < 0.005) (rnd.nextDouble() - 0.5) * 0.6 else 0.0) }
            Tone.SPARK -> {
                var gate = 0.0
                buffer(0.16) { i, t ->
                    if (i % 90 == 0) gate = if (rnd.nextDouble() < 0.55) 1.0 else 0.0
                    gate * exp(-t * 18) * (rnd.nextDouble() - 0.5) * 1.2 + 0.2 * o.sine(3300.0) * exp(-t * 40)
                }
            }
            Tone.CRACK -> buffer(0.07) { _, t -> (if (t < 0.008) (rnd.nextDouble() - 0.5) * 1.4 else 0.0) + 0.5 * exp(-t * 70) * o.sine(2500.0) }
            Tone.BUBBLE -> buffer(0.11) { _, t -> attack(t) * exp(-t * 26) * o.sine(sweep(380.0, 1250.0, t, 0.08)) }
            Tone.BONK -> buffer(0.22) { _, t -> attack(t, 0.001) * (0.8 * exp(-t * 18) * o.sine(sweep(140.0, 70.0, t, 0.2)) + 0.45 * exp(-t * 60) * o.square(sweep(620.0, 300.0, t, 0.05))) }
            Tone.PORTAL -> buffer(0.32) { _, t -> 0.6 * attack(t) * sin(PI * t / 0.32) * o.sine(sweep(220.0, 1250.0, t, 0.3) + 40.0 * sin(2 * PI * 28 * t)) }
            Tone.GLINT -> buffer(0.35) { _, t -> attack(t) * exp(-t * 11) * (o.sine(3520.0) + 0.6 * o2.sine(5280.0)) * (0.75 + 0.25 * sin(2 * PI * 22 * t)) / 1.6 }
            Tone.BOING -> buffer(0.36) { _, t -> 0.7 * attack(t) * exp(-t * 7) * o.sine(sweep(200.0, 480.0, t, 0.3) + 90.0 * exp(-t * 9) * sin(2 * PI * 13 * t)) }
            Tone.SWOOSH -> {
                var lp = 0.0
                buffer(0.24) { _, t ->
                    val k = 0.02 + 0.25 * sin(PI * t / 0.24)
                    lp += k * ((rnd.nextDouble() - 0.5) * 2.0 - lp)
                    lp * sin(PI * t / 0.24) * 1.4
                }
            }
            Tone.LAUNCH -> {
                var lp = 0.0
                buffer(0.26) { _, t ->
                    lp += 0.12 * ((rnd.nextDouble() - 0.5) * 2.0 - lp)
                    val env = sin(PI * t / 0.26)
                    env * (0.7 * lp + 0.35 * o.sine(sweep(300.0, 950.0, t, 0.24)))
                }
            }
            Tone.CRIT -> buffer(0.42) { _, t ->
                val notes = doubleArrayOf(1047.0, 1319.0, 1568.0, 2093.0)
                val i = (t / 0.06).toInt().coerceAtMost(3)
                val local = t - i * 0.06
                0.4 * attack(local) * o.tri(notes[i]) * (if (i == 3) exp(-local * 8) else 1.0)
            }
            Tone.TICK -> buffer(0.035) { _, t -> attack(t, 0.0008) * exp(-t * 150) * (0.7 * o.sine(1800.0) + 0.3 * (rnd.nextDouble() - 0.5)) }
            Tone.CHIME -> buffer(1.4) { _, t ->
                // Three bell notes, each with a slightly sharp overtone, ringing into each other.
                var v = 0.0
                val notes = doubleArrayOf(784.0, 988.0, 1175.0)
                for (k in notes.indices) {
                    val local = t - k * 0.16
                    if (local > 0) v += attack(local) * exp(-local * 3.2) * (sin(2 * PI * notes[k] * local) + 0.35 * sin(2 * PI * notes[k] * 2.76 * local) * exp(-local * 6))
                }
                v / 2.2
            }
            Tone.TYPE -> buffer(0.16) { _, t ->
                // The slug hits the platen: a sharp crack of noise, a woody thunk and a short metal ring.
                val hit = if (t < 0.006) (rnd.nextDouble() - 0.5) * (1.0 - t / 0.006) * 1.6 else 0.0
                val body = attack(t, 0.0008) * exp(-t * 45) * o.sine(sweep(320.0, 180.0, t, 0.03))
                val ring = 0.22 * exp(-t * 28) * o2.sine(2350.0) + 0.12 * exp(-t * 34) * o3.sine(3480.0)
                hit + body + ring * attack(t, 0.002)
            }
            Tone.CLACK -> buffer(0.09) { _, t ->
                // A key bottoming out, then springing back up a beat later.
                fun click(local: Double, pitch: Double, gain: Double): Double {
                    if (local < 0) return 0.0
                    val noise = if (local < 0.004) (rnd.nextDouble() - 0.5) * 1.2 else 0.0
                    return gain * (noise + attack(local, 0.0005) * exp(-local * 120) * sin(2 * PI * pitch * local))
                }
                click(t, 2600.0, 1.0) + click(t - 0.045, 3400.0, 0.45) + 0.35 * attack(t) * exp(-t * 70) * o.sine(210.0)
            }
            Tone.WOOD -> buffer(0.12) { _, t ->
                // A wood block: a bright knock with a hollow overtone that dies fast.
                attack(t, 0.0006) * (exp(-t * 48) * o.sine(sweep(980.0, 900.0, t, 0.05)) + 0.5 * exp(-t * 90) * o2.sine(2650.0) + 0.25 * exp(-t * 30) * o3.sine(470.0))
            }
            Tone.BLIP -> buffer(0.06) { _, t -> 0.3 * attack(t) * exp(-t * 42) * o.square(if (t < 0.018) 990.0 else 1480.0) }
        }
        return toPcm(out)
    }

    /** A short utterance in [voice]; [variant] picks one of several, [excited] raises the pitch. */
    fun voice(voice: BuddyVoice, variant: Int, excited: Boolean): ShortArray {
        val rnd = Random(voice.ordinal * 101 + variant * 7 + if (excited) 3 else 0)
        val lift = if (excited) 1.35 else 1.0
        val out: DoubleArray = when (voice) {
            BuddyVoice.BEEPS -> {
                val o = Osc()
                val n = 3 + rnd.nextInt(3)
                val pitches = DoubleArray(n) { (650.0 + rnd.nextDouble() * 700.0) * lift }
                buffer(n * 0.06) { _, t ->
                    val i = (t / 0.06).toInt().coerceAtMost(n - 1)
                    val local = t - i * 0.06
                    if (local > 0.045) 0.0 else 0.28 * attack(local) * o.square(pitches[i]) * (1.0 - local / 0.05)
                }
            }
            BuddyVoice.GIBBERISH -> {
                // Syllables: a buzzy pulse at a sing-song pitch through two vowel formants.
                val vowels = arrayOf(doubleArrayOf(800.0, 1200.0), doubleArrayOf(400.0, 2000.0), doubleArrayOf(300.0, 2300.0), doubleArrayOf(500.0, 900.0), doubleArrayOf(350.0, 800.0))
                val n = 3 + rnd.nextInt(3)
                val lens = DoubleArray(n) { 0.07 + rnd.nextDouble() * 0.05 }
                val pitch = DoubleArray(n) { (230.0 + rnd.nextDouble() * 160.0) * lift }
                val parts = ArrayList<Double>()
                val o = Osc()
                for (k in 0 until n) {
                    val v = vowels[rnd.nextInt(vowels.size)]
                    val f1 = BandPass(v[0] * lift.coerceAtMost(1.15), 4.0)
                    val f2 = BandPass(v[1] * lift.coerceAtMost(1.15), 6.0)
                    val len = lens[k]
                    val next = pitch[(k + 1) % n]
                    buffer(len) { _, t ->
                        val f0 = pitch[k] + (next - pitch[k]) * (t / len) * 0.4
                        val src = o.saw(f0)
                        val env = sin(PI * (t / len).coerceIn(0.0, 1.0)).pow(0.6)
                        env * (f1.run(src) * 1.8 + f2.run(src) * 1.2)
                    }.forEach { parts.add(it) }
                    repeat((0.018 * RATE).toInt()) { parts.add(0.0) }
                }
                parts.toDoubleArray()
            }
            BuddyVoice.WHISTLES -> {
                val o = Osc()
                val a = (1100.0 + rnd.nextDouble() * 300.0) * lift
                val b = a * (1.2 + rnd.nextDouble() * 0.4)
                val c = a * (0.9 + rnd.nextDouble() * 0.3)
                buffer(0.38) { _, t ->
                    val f = if (t < 0.18) a + (b - a) * (t / 0.18) else b + (c - b) * ((t - 0.18) / 0.2)
                    0.45 * attack(t, 0.01) * sin(PI * t / 0.38).pow(0.5) * o.sine(f + 25.0 * sin(2 * PI * 7 * t))
                }
            }
            BuddyVoice.SILENT -> DoubleArray(1)
        }
        return toPcm(out)
    }

    /** Normalizes to a comfortable peak and converts to 16-bit samples. */
    private fun toPcm(x: DoubleArray): ShortArray {
        var peak = 1e-6
        for (v in x) peak = maxOf(peak, kotlin.math.abs(v))
        val gain = 0.7 / peak
        return ShortArray(x.size) { (x[it] * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort() }
    }

    /** A plain 16-bit mono WAV file. */
    fun wav(pcm: ShortArray): ByteArray {
        val data = pcm.size * 2
        val out = ByteArrayOutputStream(44 + data)
        fun int(v: Int) = repeat(4) { out.write((v shr (8 * it)) and 0xFF) }
        fun short(v: Int) = repeat(2) { out.write((v shr (8 * it)) and 0xFF) }
        out.write("RIFF".toByteArray())
        int(36 + data)
        out.write("WAVEfmt ".toByteArray())
        int(16)
        short(1)
        short(1)
        int(RATE)
        int(RATE * 2)
        short(2)
        short(16)
        out.write("data".toByteArray())
        int(data)
        for (s in pcm) short(s.toInt())
        return out.toByteArray()
    }
}
