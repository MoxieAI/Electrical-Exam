package com.aether.launcher.system

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.Social
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.buddy.label
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.radialBrush
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File

/** QR codes, share cards and reading codes back out of pictures. */
object Share {
    fun qr(text: String): BitMatrix = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0),
    )

    /** Reads the QR code in a picture, if there is one. */
    fun readQr(bitmap: Bitmap): String? {
        val scaled = bitmap.maxSide(1400)
        val px = IntArray(scaled.width * scaled.height)
        scaled.getPixels(px, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = RGBLuminanceSource(scaled.width, scaled.height, px)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE))
        return runCatching { MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text }.getOrNull()
            ?: runCatching { MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source.invert())), hints).text }.getOrNull()
    }

    /** Loads a picture the user picked, small enough to scan. */
    fun loadPicture(context: Context, uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }.getOrNull()

    private fun Bitmap.maxSide(max: Int): Bitmap {
        val m = maxOf(width, height)
        if (m <= max) return this
        val k = max / m.toFloat()
        // Never 0 wide or tall, which Android refuses (a very long, thin picture).
        return scale((width * k).toInt().coerceAtLeast(1), (height * k).toInt().coerceAtLeast(1))
    }

    // ---- cards ---------------------------------------------------------------------------------

    private const val W = 360f
    private const val H = 450f

    /** A 4:5 card for the current look: the buddy, the look's name, a QR and the code. */
    fun lookCard(s: LauncherSettings, code: String, scale: Float = 3f): Bitmap {
        val p = paletteFor(s.theme, 20f)
        val name = Preset.entries.firstOrNull { it.matches(s) }?.label ?: "${s.material.label} · ${s.theme.label}"
        return card(scale, p) {
            val d = density
            label("MY AETHER LOOK", 24f * d, 40f * d, 12f, p.accent)
            label(name, 24f * d, 66f * d, 24f, Color.White)
            label("${s.clockFont.label} clock · ${s.iconShape.label.lowercase()} icons · ${s.screenFx.label.lowercase()}", 24f * d, 86f * d, 10.5f, Color.White.copy(alpha = 0.7f), bold = false)
            drawBuddyAt(s.buddySpecies, s.buddyArt, IconLook.from(s).material ?: Materials.LiquidChrome, 92f * d, 300f * d, 2f, p.accent, scale = 1.9f)
            qrBlock(Social.link(code), 176f * d, 150f * d, 160f * d)
            label(code, size.width / 2f, 392f * d, if (code.length > 30) 10.5f else 13f, Color.White, center = true)
            label("Open Aether › Settings › Share › Scan a picture", size.width / 2f, 418f * d, 9.5f, Color.White.copy(alpha = 0.6f), center = true, bold = false)
        }
    }

    /** A card inviting a friend's phone to host your buddy. */
    fun visitCard(v: Social.Visit, code: String, theme: com.aether.launcher.data.ThemeMode, scale: Float = 3f): Bitmap {
        val p = paletteFor(theme, 20f)
        return card(scale, p) {
            val d = density
            label("BUDDY VISIT", 24f * d, 40f * d, 12f, p.accent)
            label("${v.name} the ${v.species.label}", 24f * d, 66f * d, 24f, Color.White)
            label("wants to hang out on your home screen for ${Social.VISIT_HOURS} hours", 24f * d, 86f * d, 10.5f, Color.White.copy(alpha = 0.7f), bold = false)
            drawBuddyAt(v.species, v.art, Materials.LiquidChrome, 92f * d, 300f * d, 2f, p.accent, scale = 1.9f, stage = v.stage, fit = v.fit)
            qrBlock(Social.link(code), 176f * d, 150f * d, 160f * d)
            label(code, size.width / 2f, 392f * d, if (code.length > 30) 10.5f else 13f, Color.White, center = true)
            label("Open Aether › Settings › Share › Scan a picture", size.width / 2f, 418f * d, 9.5f, Color.White.copy(alpha = 0.6f), center = true, bold = false)
        }
    }

    private fun card(scale: Float, p: Palette, block: DrawScope.() -> Unit): Bitmap {
        val bmp = createBitmap((W * scale).toInt(), (H * scale).toInt())
        OffScreen.draw(bmp, scale) {
            drawRect(Brush.verticalGradient(listOf(p.skyTop, p.skyBottom)))
            drawRect(radialBrush(listOf(p.glow1.copy(alpha = 0.5f), Color.Transparent), center = Offset(size.width * 0.15f, size.height * 0.2f), radius = size.maxDimension * 0.7f))
            drawRect(radialBrush(listOf(p.glow3.copy(alpha = 0.4f), Color.Transparent), center = Offset(size.width, size.height), radius = size.maxDimension * 0.7f))
            block()
        }
        return bmp
    }

    private fun DrawScope.qrBlock(text: String, left: Float, top: Float, side: Float) {
        val m = qr(text)
        val pad = side * 0.07f
        drawRoundRect(Color.White, Offset(left, top), Size(side, side), CornerRadius(side * 0.08f))
        val cell = (side - pad * 2) / m.width
        for (y in 0 until m.height) for (x in 0 until m.width) {
            if (m[x, y]) drawRect(Color(0xFF111318), Offset(left + pad + x * cell, top + pad + y * cell), Size(cell + 0.6f, cell + 0.6f))
        }
    }

    // ---- sending ---------------------------------------------------------------------------------

    /** Shares [card] with [text] through the system share sheet. */
    fun send(context: Context, card: Bitmap, fileName: String, text: String, title: String) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Shares just text, for codes without a card (gifts). */
    fun sendText(context: Context, text: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** This install's buddy name, picked once. */
    fun myNameIndex(context: Context): Int {
        val prefs = context.getSharedPreferences("social", Context.MODE_PRIVATE)
        if (!prefs.contains("name")) prefs.edit { putInt("name", (0 until Social.names.size).random()) }
        return prefs.getInt("name", 0)
    }
}

/**
 * Where codes from outside land: links (`aether://…`), text shared to Aether, and QR pictures.
 * MainActivity drops the text here and the launcher screen picks it up.
 */
object Inbox {
    val incoming = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    fun from(intent: Intent?): String? {
        intent ?: return null
        intent.data?.takeIf { it.scheme == "aether" }?.let { return it.toString() }
        if (intent.action == Intent.ACTION_SEND) return intent.getStringExtra(Intent.EXTRA_TEXT)
        return intent.getStringExtra(EXTRA)
    }

    const val EXTRA = "com.aether.launcher.IMPORT"
}
