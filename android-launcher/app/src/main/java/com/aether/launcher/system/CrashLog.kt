package com.aether.launcher.system

import android.content.Context
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the last crash on the phone so Aether can show it next time, with a button to copy
 * it. Nothing is sent anywhere. The phone's own "keeps stopping" dialog still appears.
 */
object CrashLog {
    private const val DIR = "crash"
    private const val LAST = "last.txt"
    private const val STREAK = "streak"

    /** A crash this soon after starting counts toward a crash loop. */
    private const val EARLY_MS = 20_000L

    @Volatile
    private var startedAt = 0L

    fun install(context: Context) {
        val app = context.applicationContext
        startedAt = SystemClock.uptimeMillis()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { save(app, thread, error) }
            if (previous != null) previous.uncaughtException(thread, error) else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    private fun dir(context: Context) = File(context.filesDir, DIR).apply { mkdirs() }

    private fun save(context: Context, thread: Thread, error: Throwable) {
        val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
        val text = buildString {
            appendLine("Aether $version crashed")
            appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thread: ${thread.name}, ${(SystemClock.uptimeMillis() - startedAt) / 1000}s after start")
            appendLine()
            append(trace.take(24_000))
        }
        val d = dir(context)
        File(d, LAST).writeText(text)
        val early = SystemClock.uptimeMillis() - startedAt < EARLY_MS
        val streak = if (early) (readStreak(d) + 1) else 0
        File(d, STREAK).writeText(streak.toString())
    }

    private fun readStreak(d: File) = runCatching { File(d, STREAK).readText().trim().toInt() }.getOrDefault(0)

    /** The last crash report, if one hasn't been dismissed yet. Call off the main thread. */
    fun last(context: Context): String? = runCatching { File(dir(context), LAST).takeIf { it.isFile }?.readText() }.getOrNull()

    /** How many times in a row Aether crashed right after starting. */
    fun earlyStreak(context: Context): Int = readStreak(dir(context))

    /** Forget the report (and the streak) once it has been seen. */
    fun dismiss(context: Context) {
        runCatching {
            val d = dir(context)
            File(d, LAST).delete()
            File(d, STREAK).delete()
        }
    }

    /** A run that lasted past the early window breaks a crash loop. */
    fun survived(context: Context) {
        runCatching { File(dir(context), STREAK).takeIf { it.isFile }?.delete() }
    }
}
