package com.aether.launcher.ui.keyboard

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import org.json.JSONObject

/**
 * A GIF service the keyboard can search, with a key of your own. Tenor is the one the phone's
 * keyboard uses; GIPHY works the same way. Neither key ships with Aether: you get one free and
 * paste it in, and it stays on your phone.
 */
enum class GifService(val label: String, val signup: String) {
    TENOR("Tenor", "developers.google.com/tenor"),
    GIPHY("GIPHY", "developers.giphy.com"),
    ;

    /** What the panel says under the GIFs, as each service asks. */
    val credit: String get() = "Powered by $label"

    companion object {
        /** Which service a key is for, by its shape: Google keys (Tenor) start "AIza"; GIPHY's are letters and digits. */
        fun of(key: String): GifService? {
            val k = key.trim()
            return when {
                k.startsWith("AIza") && k.length in 30..60 && k.all { it.isLetterOrDigit() || it == '-' || it == '_' } -> TENOR
                k.length in 20..64 && k.all { it.isLetterOrDigit() } -> GIPHY
                else -> null
            }
        }
    }
}

/** One GIF from the internet: a small moving [preview] to show, [width] by [height], and a bigger [full] one to send. */
data class WebGif(val id: String, val title: String, val preview: String, val width: Int, val height: Int, val full: String)

/** A page of GIFs, and where the next one starts (null at the end). */
data class GifBatch(val gifs: List<WebGif>, val next: String?)

/** Something went wrong asking for GIFs, said plainly for the panel. */
class GifTrouble(message: String) : Exception(message)

/** The service answered with an error. */
private class HttpError(val code: Int, val body: ByteArray) : IOException("HTTP $code")

/** Searching and fetching GIFs from Tenor or GIPHY, and keeping recent previews in memory. */
object WebGifs {
    /** GIFs asked for at a time. */
    const val PAGE = 24

    /** Biggest file fetched: previews are far smaller, and big GIFs are left for a smaller size. */
    private const val MAX_BYTES = 8 * 1024 * 1024

    /** Fetches an address; tests answer in its place. */
    @Volatile
    var get: (String) -> ByteArray = ::download

    /** Searches for [query], or the popular ones when it's empty, from where [next] says. */
    fun address(service: GifService, key: String, query: String?, next: String?): String {
        val q = query?.trim().orEmpty()
        return when (service) {
            GifService.TENOR -> buildString {
                append("https://tenor.googleapis.com/v2/").append(if (q.isEmpty()) "featured" else "search")
                append("?key=").append(enc(key)).append("&client_key=aether_keys&limit=").append(PAGE)
                append("&media_filter=tinygif,mediumgif,gif&contentfilter=medium")
                if (q.isNotEmpty()) append("&q=").append(enc(q))
                if (!next.isNullOrEmpty()) append("&pos=").append(enc(next))
            }
            GifService.GIPHY -> buildString {
                append("https://api.giphy.com/v1/gifs/").append(if (q.isEmpty()) "trending" else "search")
                append("?api_key=").append(enc(key)).append("&limit=").append(PAGE).append("&rating=pg-13&bundle=messaging_non_clips")
                if (q.isNotEmpty()) append("&q=").append(enc(q))
                if (!next.isNullOrEmpty()) append("&offset=").append(enc(next))
            }
        }
    }

    /** A page of GIFs for [query] (popular ones when empty), or [GifTrouble] saying what went wrong. */
    fun page(service: GifService, key: String, query: String?, next: String?): GifBatch {
        val bytes = try {
            get(address(service, key, query, next))
        } catch (e: HttpError) {
            val said = trouble(service, String(e.body, Charsets.UTF_8))
            throw GifTrouble(
                when {
                    said != null -> "${service.label} said: $said"
                    e.code == 401 || e.code == 403 -> "${service.label} didn't take your key"
                    else -> "${service.label} isn't answering right now (${e.code})"
                },
            )
        } catch (_: IOException) {
            throw GifTrouble("Couldn't reach ${service.label}: check your connection")
        }
        val json = String(bytes, Charsets.UTF_8)
        trouble(service, json)?.let { throw GifTrouble("${service.label} said: $it") }
        return runCatching { parse(service, json) }.getOrElse { throw GifTrouble("${service.label} sent something unexpected") }
    }

    /** What the service said went wrong, if it did. */
    fun trouble(service: GifService, json: String): String? = runCatching {
        val root = JSONObject(json)
        when (service) {
            GifService.TENOR -> root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            GifService.GIPHY -> root.optJSONObject("meta")?.takeIf { it.optInt("status", 200) !in 200..299 }?.optString("msg")?.takeIf { it.isNotBlank() }
                ?: root.optString("message").takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    /** The GIFs in a service's answer, and where the next page starts. */
    fun parse(service: GifService, json: String): GifBatch {
        val root = JSONObject(json)
        return when (service) {
            GifService.TENOR -> {
                val results = root.optJSONArray("results")
                val gifs = (0 until (results?.length() ?: 0)).mapNotNull { i ->
                    val r = results?.optJSONObject(i) ?: return@mapNotNull null
                    val media = r.optJSONObject("media_formats") ?: return@mapNotNull null
                    val small = media.optJSONObject("tinygif") ?: media.optJSONObject("gif") ?: return@mapNotNull null
                    val big = media.optJSONObject("mediumgif") ?: media.optJSONObject("gif") ?: small
                    val dims = small.optJSONArray("dims")
                    val w = dims?.optInt(0) ?: 0
                    val h = dims?.optInt(1) ?: 0
                    val url = small.optString("url")
                    if (url.isBlank() || w <= 0 || h <= 0) return@mapNotNull null
                    WebGif(r.optString("id"), r.optString("content_description").ifBlank { r.optString("title") }, url, w, h, big.optString("url").ifBlank { url })
                }
                GifBatch(gifs, root.optString("next").takeIf { it.isNotBlank() && it != "0" && gifs.isNotEmpty() })
            }
            GifService.GIPHY -> {
                val data = root.optJSONArray("data")
                val gifs = (0 until (data?.length() ?: 0)).mapNotNull { i ->
                    val r = data?.optJSONObject(i) ?: return@mapNotNull null
                    val images = r.optJSONObject("images") ?: return@mapNotNull null
                    val small = images.optJSONObject("fixed_width_downsampled") ?: images.optJSONObject("fixed_width") ?: return@mapNotNull null
                    val big = images.optJSONObject("downsized") ?: images.optJSONObject("original") ?: small
                    val w = small.optString("width").toIntOrNull() ?: 0
                    val h = small.optString("height").toIntOrNull() ?: 0
                    val url = small.optString("url")
                    if (url.isBlank() || w <= 0 || h <= 0) return@mapNotNull null
                    WebGif(r.optString("id"), r.optString("title"), url, w, h, big.optString("url").ifBlank { url })
                }
                val pages = root.optJSONObject("pagination")
                val end = (pages?.optInt("offset") ?: 0) + (pages?.optInt("count") ?: gifs.size)
                val total = pages?.optInt("total_count") ?: 0
                GifBatch(gifs, end.toString().takeIf { gifs.isNotEmpty() && end < total })
            }
        }
    }

    /** Previews seen lately, by address, so scrolling back doesn't fetch them again. */
    private val previews = object : LruCache<String, ByteArray>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray) = value.size
    }

    /** A GIF's preview, from memory if it was just seen. */
    fun preview(url: String): ByteArray = previews.get(url) ?: get(url).also { previews.put(url, it) }

    /**
     * Fetches the GIF to send and keeps it where apps can be given it; returns the file and what
     * kind of picture it is. Only the last few are kept.
     */
    fun save(context: Context, gif: WebGif): Pair<File, String> {
        val bytes = get(gif.full)
        val mime = mimeOf(bytes) ?: throw GifTrouble("That one isn't a picture")
        val dir = File(context.cacheDir, "share/gifs").apply { mkdirs() }
        dir.listFiles()?.sortedBy { it.lastModified() }?.dropLast(KEEP - 1)?.forEach { it.delete() }
        val name = gif.id.filter { it.isLetterOrDigit() }.take(40).ifEmpty { "gif" }
        val file = File(dir, "$name.${if (mime == "image/gif") "gif" else "webp"}")
        file.writeBytes(bytes)
        return file to mime
    }

    /** GIFs kept for sending. */
    private const val KEEP = 8

    /** A GIF or WebP picture, by its first bytes; null for anything else. */
    fun mimeOf(bytes: ByteArray): String? = when {
        bytes.size > 6 && String(bytes, 0, 4, Charsets.US_ASCII) == "GIF8" -> "image/gif"
        bytes.size > 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" && String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
        else -> null
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun download(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "AetherKeys/1")
        try {
            val code = c.responseCode
            if (code !in 200..299) throw HttpError(code, c.errorStream?.use { read(it) } ?: ByteArray(0))
            return c.inputStream.use { read(it) }
        } finally {
            c.disconnect()
        }
    }

    private fun read(input: InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > MAX_BYTES) throw IOException("too big")
        }
        return out.toByteArray()
    }
}

/**
 * A GIF to draw: moving where the phone can (Android 9 on), its first frame before that or
 * when animations are off. Whatever draws a moving one draws it again each frame: on a
 * hardware screen the picture moves by itself, and drawing it again keeps it moving on others.
 */
internal class MovingImage private constructor(private val moving: Drawable?, private val still: ImageBitmap?) {
    /** Whether it moves, so it wants drawing every frame. */
    val moves: Boolean get() = moving != null

    fun draw(scope: DrawScope) = with(scope) {
        val w = size.width.toInt()
        val h = size.height.toInt()
        if (w <= 0 || h <= 0) return@with
        val d = moving
        if (d != null) {
            d.setBounds(0, 0, w, h)
            drawIntoCanvas { d.draw(it.nativeCanvas) }
        } else if (still != null) {
            drawImage(still, IntOffset.Zero, IntSize(still.width, still.height), IntOffset.Zero, IntSize(w, h), filterQuality = FilterQuality.Low)
        }
    }

    /** Sets it moving, round and round; on the main thread. */
    fun start() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (moving as? AnimatedImageDrawable)?.apply {
                repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                start()
            }
        }
    }

    fun stop() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) (moving as? AnimatedImageDrawable)?.stop()
    }

    companion object {
        /** Reads [bytes], off the main thread; moving unless [still]. Null if it isn't a picture. */
        fun of(bytes: ByteArray, still: Boolean): MovingImage? {
            if (!still && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val d = runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) }.getOrNull()
                if (d is AnimatedImageDrawable) return MovingImage(d, null)
            }
            return runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()?.let { MovingImage(null, it.asImageBitmap()) }
        }
    }
}
