package com.aether.launcher.system

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Power mode's shell. Shizuku starts this class in a process of its own with the phone's shell
 * rights (root's, when Shizuku itself runs as root) and Aether sends it commands over binder.
 * It touches nothing else of Aether's: it runs a command and hands back what it printed.
 */
class ShellService : IAetherShell.Stub() {
    override fun destroy() {
        exitProcess(0)
    }

    override fun run(command: String): String = Proc.run(listOf("sh", "-c", command)).encode()
}

/** What a shell command gave back: its exit code and what it printed. */
data class ShellResult(val code: Int, val out: String) {
    val ok: Boolean get() = code == 0

    /** The first line of the output, for a short message. */
    val line: String get() = out.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()

    /** Code, a new line, then the output: how [ShellService] sends a result over binder. */
    fun encode(): String = "$code\n$out"

    companion object {
        fun decode(text: String?): ShellResult {
            if (text == null) return ShellResult(Proc.FAILED, "No answer from the shell")
            val cut = text.indexOf('\n')
            val code = (if (cut < 0) text else text.substring(0, cut)).trim().toIntOrNull() ?: return ShellResult(Proc.FAILED, text)
            return ShellResult(code, if (cut < 0) "" else text.substring(cut + 1))
        }
    }
}

/** Runs a program for a bounded time and keeps a bounded amount of what it printed. */
internal object Proc {
    /** The exit code when a command ran out of time, as `timeout` reports it. */
    const val TIMED_OUT = 124

    /** The exit code when a command couldn't be started, as shells report it. */
    const val FAILED = 127

    private const val MAX_OUT = 64 * 1024

    fun run(argv: List<String>, timeoutMillis: Long = 20_000L): ShellResult {
        val process = try {
            ProcessBuilder(argv).redirectErrorStream(true).start()
        } catch (e: IOException) {
            return ShellResult(FAILED, e.message ?: "Couldn't start ${argv.firstOrNull()}")
        } catch (e: SecurityException) {
            return ShellResult(FAILED, e.message ?: "Not allowed to start ${argv.firstOrNull()}")
        }
        val out = StringBuilder()
        // Read on the side, so a chatty command can't fill its pipe and stall before it ends.
        val reader = Thread {
            runCatching {
                process.inputStream.bufferedReader().use { r ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val n = r.read(buffer)
                        if (n < 0) break
                        synchronized(out) {
                            val room = MAX_OUT - out.length
                            if (room > 0) out.append(buffer, 0, minOf(n, room))
                        }
                    }
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
        runCatching { process.outputStream.close() }
        val done = try {
            process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        if (!done) process.destroyForcibly()
        runCatching { reader.join(1_000) }
        val text = synchronized(out) { out.toString() }.trimEnd()
        return ShellResult(if (done) process.exitValue() else TIMED_OUT, text)
    }
}
