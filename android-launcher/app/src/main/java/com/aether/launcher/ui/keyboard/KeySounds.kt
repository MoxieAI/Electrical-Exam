package com.aether.launcher.ui.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.aether.launcher.data.KeySound
import com.aether.launcher.system.Synth
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * The keyboard's own key sounds, made in code by [Synth] like every Aether sound. Each one is
 * rendered once to the cache and loaded when it's picked. They play at the phone's touch-sound
 * volume and never when the phone is on silent or vibrate. Space, delete and enter sound a little
 * lower or higher than the letters, the way real keys do.
 */
internal class KeySounds(context: Context) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val ids = ConcurrentHashMap<Synth.Tone, Int>()
    private val random = Random(System.nanoTime())

    @Volatile
    private var released = false

    @Volatile
    var pack: KeySound = KeySound.PHONE
        set(value) {
            field = value
            toneFor(value)?.let(::load)
        }

    private fun load(tone: Synth.Tone) {
        if (ids.containsKey(tone)) return
        IO.execute {
            if (released || ids.containsKey(tone)) return@execute
            runCatching {
                val dir = File(app.cacheDir, DIR).apply { mkdirs() }
                val f = File(dir, "${tone.name}.wav")
                if (!f.exists()) f.writeBytes(Synth.wav(Synth.render(tone)))
                if (!released) ids[tone] = pool.load(f.path, 1)
            }
        }
    }

    /** The key's sound, if the phone isn't silenced; a touch of pitch wobble so fast typing doesn't sound like a machine. */
    fun play(kind: Kind) {
        if (released) return
        if ((audio?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL) != AudioManager.RINGER_MODE_NORMAL) return
        val tone = toneFor(pack) ?: return
        val id = ids[tone] ?: return
        val rate = when (kind) {
            Kind.SPACE -> 0.82f
            Kind.BACK -> 1.12f
            Kind.ENTER -> 0.74f
            Kind.CHAR -> 0.96f + random.nextFloat() * 0.08f
            else -> 1.05f
        }
        pool.play(id, VOLUME, VOLUME, 1, 0, rate)
    }

    fun release() {
        released = true
        ids.clear()
        pool.release()
    }

    companion object {
        private const val DIR = "keysounds-v1"
        private const val VOLUME = 0.5f

        /** One quiet thread for rendering and loading, shared by every keyboard. */
        private val IO = Executors.newSingleThreadExecutor { r -> Thread(r, "key-sounds").apply { isDaemon = true } }

        /** The tone each sound is made of; the phone's own click has none. */
        fun toneFor(sound: KeySound): Synth.Tone? = when (sound) {
            KeySound.PHONE -> null
            KeySound.TICK -> Synth.Tone.TICK
            KeySound.TYPEWRITER -> Synth.Tone.TYPE
            KeySound.CLACKY -> Synth.Tone.CLACK
            KeySound.WOOD -> Synth.Tone.WOOD
            KeySound.BUBBLE -> Synth.Tone.BUBBLE
            KeySound.POP -> Synth.Tone.POP
            KeySound.DRIP -> Synth.Tone.DRIP
            KeySound.ARCADE -> Synth.Tone.BLIP
        }
    }
}

/** Key sounds while sound is on and a made sound is picked; null for the phone's own click. */
@Composable
internal fun rememberKeySounds(on: Boolean, pack: KeySound): KeySounds? {
    val context = LocalContext.current
    val wanted = on && pack != KeySound.PHONE
    val sounds = remember(wanted) { if (wanted) KeySounds(context) else null }
    DisposableEffect(sounds) { onDispose { sounds?.release() } }
    SideEffect { if (sounds != null && sounds.pack != pack) sounds.pack = pack }
    return sounds
}
