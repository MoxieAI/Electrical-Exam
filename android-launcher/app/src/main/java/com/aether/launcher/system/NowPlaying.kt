package com.aether.launcher.system

import android.app.PendingIntent
import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.get
import androidx.core.graphics.scale

/** The song playing right now, and the most vivid color in its album art. */
data class NowPlaying(
    val title: String,
    val artist: String?,
    val color: Color?,
    val playing: Boolean,
    val open: PendingIntent? = null,
)

/**
 * Watches media sessions for a song that's playing. Needs notification access (the same
 * switch as the notification weather); without it this stays null. Only the title, artist
 * and a color from the art are kept, in memory, while the home screen is up.
 */
@Composable
fun rememberNowPlaying(enabled: Boolean): State<NowPlaying?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<NowPlaying?>(null) }
    DisposableEffect(context, enabled) {
        if (!enabled) {
            state.value = null
            return@DisposableEffect onDispose { }
        }
        val manager = context.getSystemService(MediaSessionManager::class.java)
        val listener = ComponentName(context, NotificationListener::class.java)
        val handler = Handler(Looper.getMainLooper())
        val watched = mutableListOf<Pair<MediaController, MediaController.Callback>>()
        var colorCache: Pair<String, Color?>? = null

        fun refreshNow() {
            val playing = watched.map { it.first }.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            val c = playing ?: run {
                state.value = state.value?.copy(playing = false)
                return
            }
            val meta = c.metadata ?: return
            val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE) ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            if (title.isNullOrBlank()) return
            val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            val key = "$title|$artist"
            val color = colorCache?.takeIf { it.first == key }?.second ?: run {
                val art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                art?.let(::vividColor).also { colorCache = key to it }
            }
            state.value = NowPlaying(title, artist, color, true, c.sessionActivity)
        }

        // Media apps send whatever they like (recycled or locked art, odd metadata), and these
        // callbacks run on the main thread: a bad update is ignored, never a crash.
        fun refresh() {
            runCatching { refreshNow() }
        }

        fun watch(controllers: List<MediaController>?) {
            watched.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
            watched.clear()
            controllers.orEmpty().forEach { c ->
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(s: PlaybackState?) {
                        refresh()
                    }

                    override fun onMetadataChanged(m: MediaMetadata?) {
                        refresh()
                    }
                }
                if (runCatching { c.registerCallback(cb, handler) }.isSuccess) watched += c to cb
            }
            refresh()
        }

        val sessions = MediaSessionManager.OnActiveSessionsChangedListener { runCatching { watch(it) } }
        // Throws SecurityException until notification access is granted.
        val ok = runCatching {
            manager?.addOnActiveSessionsChangedListener(sessions, listener, handler)
            watch(manager?.getActiveSessions(listener))
        }.isSuccess
        onDispose {
            if (ok) runCatching { manager?.removeOnActiveSessionsChangedListener(sessions) }
            watched.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
            watched.clear()
        }
    }
    return state
}

/**
 * The most vivid color in [art]: samples a small copy, scores each pixel by saturation
 * and brightness, and averages the best ones. Null for gray or very dark art.
 */
fun vividColor(art: Bitmap): Color? = runCatching { vividColorOf(art) }.getOrNull()

private fun vividColorOf(art: Bitmap): Color? {
    if (art.isRecycled || art.width <= 0 || art.height <= 0) return null
    // Pixels of a hardware bitmap can't be read; copy it into memory first.
    val readable = if (art.config == Bitmap.Config.HARDWARE) art.copy(Bitmap.Config.ARGB_8888, false) ?: return null else art
    val small = runCatching { readable.scale(24, 24) }.getOrNull() ?: return null
    val hsv = FloatArray(3)
    var r = 0f
    var g = 0f
    var b = 0f
    var weight = 0f
    for (y in 0 until small.height) {
        for (x in 0 until small.width) {
            val p = small[x, y]
            android.graphics.Color.colorToHSV(p, hsv)
            val w = hsv[1] * hsv[1] * hsv[2]
            if (w < 0.08f) continue
            r += android.graphics.Color.red(p) * w
            g += android.graphics.Color.green(p) * w
            b += android.graphics.Color.blue(p) * w
            weight += w
        }
    }
    if (small != art && small != readable) small.recycle()
    if (readable != art) readable.recycle()
    if (weight < 1f) return null
    val avg = android.graphics.Color.rgb((r / weight).toInt(), (g / weight).toInt(), (b / weight).toInt())
    android.graphics.Color.colorToHSV(avg, hsv)
    // Push it bright and saturated so it reads as a glow on a dark sky.
    hsv[1] = (hsv[1] * 1.3f).coerceIn(0.45f, 1f)
    hsv[2] = hsv[2].coerceAtLeast(0.85f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** Opens the app that's playing. */
fun NowPlaying.openPlayer() {
    runCatching { open?.send() }
}
