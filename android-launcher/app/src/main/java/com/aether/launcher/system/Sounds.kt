package com.aether.launcher.system

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.edit
import com.aether.launcher.data.BuddyVoice
import com.aether.launcher.data.ClickPack
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * Plays Aether's synth sounds. Off unless Sounds is on; silent when the phone is on silent
 * or vibrate, during quiet hours, and always at the system's touch-sound volume.
 */
class SoundBoard(context: Context) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)
    private val prefs = app.getSharedPreferences("sounds", Context.MODE_PRIVATE)
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    private val io = Executors.newSingleThreadExecutor()
    private val random = Random(System.nanoTime())

    var enabled = false
    var quiet = false
    var voice = BuddyVoice.GIBBERISH
    var pack = ClickPack.NONE

    val customTap: File get() = File(app.filesDir, "custom_tap")
    val hasCustomTap: Boolean get() = prefs.getBoolean("custom_on", false) && customTap.exists()

    private fun audible(): Boolean = enabled && !quiet && (audio?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL) == AudioManager.RINGER_MODE_NORMAL

    /** Renders the sounds (first run only) and loads them. Cheap to call again. */
    fun start() {
        if (pool != null) return
        val p = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        pool = p
        io.execute {
            val dir = File(app.cacheDir, "sounds-v1").apply { mkdirs() }
            fun load(name: String, render: () -> ShortArray) {
                val f = File(dir, "$name.wav")
                if (!f.exists()) f.writeBytes(Synth.wav(render()))
                ids[name] = p.load(f.path, 1)
            }
            for (t in Synth.Tone.entries) load(t.name) { Synth.render(t) }
            for (v in BuddyVoice.entries) if (v != BuddyVoice.SILENT) {
                for (i in 0 until VARIANTS) {
                    load("${v.name}_$i") { Synth.voice(v, i, false) }
                    load("${v.name}_x$i") { Synth.voice(v, i, true) }
                }
            }
            if (hasCustomTap) ids["custom"] = p.load(customTap.path, 1)
        }
    }

    fun release() {
        pool?.release()
        pool = null
        ids.clear()
    }

    private fun play(name: String, volume: Float = 0.8f, rate: Float = 1f) {
        if (!audible()) return
        val id = ids[name] ?: return
        pool?.play(id, volume, volume, 1, 0, rate)
    }

    fun tap(crit: Boolean) {
        if (crit) return play(Synth.Tone.CRIT.name, 0.8f)
        if (hasCustomTap && ids.containsKey("custom")) return play("custom", 0.9f)
        // A touch of pitch wobble so rapid taps don't sound like a machine gun.
        play(Synth.tapTone(pack).name, 0.55f, 0.94f + random.nextFloat() * 0.12f)
    }

    fun launch() = play(Synth.Tone.LAUNCH.name, 0.5f)
    fun drawer() = play(Synth.Tone.SWOOSH.name, 0.4f)
    fun boing() = play(Synth.Tone.BOING.name, 0.45f, 0.9f + random.nextFloat() * 0.25f)

    /** A buddy says something. Crewmates (index 1, 2) sound a little lower. */
    fun speak(index: Int, excited: Boolean) {
        if (voice == BuddyVoice.SILENT) return
        val v = random.nextInt(VARIANTS)
        play("${voice.name}_${if (excited) "x" else ""}$v", 0.6f, (1f - index * 0.12f).coerceAtLeast(0.7f))
    }

    /** Uses a sound you picked as the tap sound. Returns a message on failure. */
    fun setCustomTap(uri: Uri): String? = runCatching {
        val size = app.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        if (size > 1_500_000L) return "That sound is too long. Pick a short clip (under a few seconds)"
        app.contentResolver.openInputStream(uri)?.use { input -> customTap.outputStream().use { input.copyTo(it) } } ?: return "Couldn't read that file"
        prefs.edit { putBoolean("custom_on", true) }
        pool?.let { p -> io.execute { ids["custom"] = p.load(customTap.path, 1) } }
        null
    }.getOrElse { "Couldn't use that sound" }

    fun clearCustomTap() {
        prefs.edit { putBoolean("custom_on", false) }
        customTap.delete()
        ids.remove("custom")?.let { pool?.unload(it) }
    }

    /**
     * Saves the Aether chime to the phone's Notifications folder so it shows up in the
     * system's notification sound picker. Android 10 and up need no permission for this.
     */
    fun saveChime(): Uri? {
        if (Build.VERSION.SDK_INT < 29) return null
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "Aether chime.wav")
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Notifications/")
            put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val resolver = app.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return runCatching {
            resolver.openOutputStream(uri)?.use { it.write(Synth.wav(Synth.render(Synth.Tone.CHIME))) }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        }.getOrElse {
            resolver.delete(uri, null, null)
            null
        }
    }

    /** Plays the chime once, as a preview, even if Sounds is off. */
    fun previewChime() {
        val id = ids[Synth.Tone.CHIME.name] ?: return
        pool?.play(id, 0.8f, 0.8f, 1, 0, 1f)
    }

    companion object {
        const val VARIANTS = 6
    }
}
