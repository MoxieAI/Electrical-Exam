package com.aether.launcher.system

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.googlefonts.isAvailableOnDevice
import com.aether.launcher.data.Faces
import com.aether.launcher.data.GoogleFonts
import com.aether.launcher.ui.theme.GoogleFontsProvider
import com.aether.launcher.ui.theme.faceFilesDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fonts beyond the bundled ones: the Google Fonts index, and font files you import (a .ttf or
 * .otf you downloaded anywhere, including fonts you have a license for elsewhere). Imported
 * files stay in the app's private storage, on this phone only.
 */
object FontFiles {
    private const val MAX_BYTES = 30L * 1024 * 1024

    /** Loads the index of every Google family (once). Safe to call from any thread. */
    fun loadIndex(context: Context) = GoogleFonts.ensureLoaded { context.assets.open("fonts/google_families.txt") }

    /** True when Play services can serve Google fonts on this phone. */
    suspend fun googleAvailable(context: Context): Boolean = withContext(Dispatchers.IO) {
        runCatching { GoogleFontsProvider.isAvailableOnDevice(context) }.getOrDefault(false)
    }

    /** The faces you imported, newest first. */
    fun imported(context: Context): List<String> =
        faceFilesDir(context.filesDir).listFiles { f -> f.isFile && (f.name.endsWith(".ttf") || f.name.endsWith(".otf")) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { Faces.FILE + it.name }

    fun delete(context: Context, face: String) {
        if (Faces.isFile(face)) File(faceFilesDir(context.filesDir), Faces.fileName(face)).delete()
    }

    /**
     * Copies the font at [uri] into the app and returns its face, or null when the file isn't a
     * font Android can read (or is over 30 MB).
     */
    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "font.ttf"
        val fileName = Faces.importName(name)
        val dir = faceFilesDir(context.filesDir).apply { mkdirs() }
        val part = File(dir, "$fileName.part")
        val ok = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) error("too big")
                        out.write(buf, 0, n)
                    }
                }
            } ?: error("no stream")
            Typeface.Builder(part).build() != null
        }.getOrDefault(false)
        if (!ok) {
            part.delete()
            return@withContext null
        }
        val dst = File(dir, fileName)
        dst.delete()
        if (!part.renameTo(dst)) return@withContext null
        dst.setLastModified(System.currentTimeMillis())
        Faces.FILE + fileName
    }
}
