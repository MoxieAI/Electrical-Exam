package com.aether.launcher.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.graphics.scale
import java.io.File

/**
 * The photo behind your keys. A copy is kept in the app's own files, made small enough for a
 * keyboard (no side over [MAX_SIDE]), so it still shows after the original is moved or deleted
 * and the photo picker's one-time access has run out.
 */
object KeyPhoto {
    const val MAX_SIDE = 1440
    private const val FILE = "keyboard_photo.jpg"

    fun file(context: Context) = File(context.filesDir, FILE)

    fun exists(context: Context) = file(context).exists()

    /** Copies the photo at [uri]. False if it couldn't be read as a picture. Off the main thread. */
    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val bitmap = decode(context, uri) ?: return false
        val small = shrink(bitmap)
        val tmp = File(context.filesDir, "$FILE.tmp")
        tmp.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        if (small !== bitmap) small.recycle()
        bitmap.recycle()
        val out = file(context)
        out.delete()
        tmp.renameTo(out)
    }.getOrDefault(false)

    /** The saved photo, or null when there's none (or it can't be read). Off the main thread. */
    fun load(context: Context): Bitmap? {
        val f = file(context)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull()
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    /** Decodes [uri] already shrunk near [MAX_SIDE]; on Android 9 and up it's turned the way the camera held it. */
    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) {
            runCatching {
                return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val big = maxOf(w, h)
                    if (big > MAX_SIDE) decoder.setTargetSize((w.toLong() * MAX_SIDE / big).toInt().coerceAtLeast(1), (h.toLong() * MAX_SIDE / big).toInt().coerceAtLeast(1))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }
        }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }

    private fun shrink(b: Bitmap): Bitmap {
        val big = maxOf(b.width, b.height)
        if (big <= MAX_SIDE) return b
        val w = (b.width.toLong() * MAX_SIDE / big).toInt().coerceAtLeast(1)
        val h = (b.height.toLong() * MAX_SIDE / big).toInt().coerceAtLeast(1)
        return b.scale(w, h)
    }

    private const val QUALITY = 88
}
