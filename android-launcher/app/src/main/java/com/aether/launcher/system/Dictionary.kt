package com.aether.launcher.system

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.aether.launcher.ui.keyboard.Lexicon
import kotlin.concurrent.thread

/**
 * Chrome Keys' word list, read from the app's assets once, off the main thread, and shared by
 * the keyboard and its settings preview.
 */
object Dictionary {
    private const val ASSET = "words/en.txt"

    @Volatile
    private var cached: Lexicon? = null
    private val lock = Any()
    private val waiting = mutableListOf<(Lexicon) -> Unit>()
    private var reading = false

    /** The word list once it's read; null before (tests wait on this). */
    val loaded: Lexicon? get() = cached

    /** Calls [ready] on the main thread with the word list: right away if it's read, or once it is. */
    fun get(context: Context, ready: (Lexicon) -> Unit) {
        cached?.let {
            ready(it)
            return
        }
        val app = context.applicationContext
        synchronized(lock) {
            waiting += ready
            if (reading) return
            reading = true
        }
        thread(name = "chrome-keys-words", priority = Thread.NORM_PRIORITY - 1) {
            val lexicon = runCatching { app.assets.open(ASSET).use { Lexicon.read(it) } }.getOrNull()
            val calls = synchronized(lock) {
                cached = lexicon
                reading = false
                waiting.toList().also { waiting.clear() }
            }
            if (lexicon != null) Handler(Looper.getMainLooper()).post { calls.forEach { it(lexicon) } }
        }
    }
}
