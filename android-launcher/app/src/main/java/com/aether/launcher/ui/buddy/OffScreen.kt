package com.aether.launcher.ui.buddy

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Fit
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.sin

/**
 * Drawing buddies and skies outside of Compose layouts: into bitmaps for home-screen widgets
 * and onto the live wallpaper's surface. Same code, same art styles.
 */
object OffScreen {
    private val scope = CanvasDrawScope()

    /** Runs [block] with a DrawScope over [bitmap]. */
    fun draw(bitmap: Bitmap, density: Float, block: DrawScope.() -> Unit) {
        draw(android.graphics.Canvas(bitmap), bitmap.width, bitmap.height, density, block)
    }

    fun draw(canvas: android.graphics.Canvas, width: Int, height: Int, density: Float, block: DrawScope.() -> Unit) {
        scope.draw(Density(density), LayoutDirection.Ltr, Canvas(canvas), Size(width.toFloat(), height.toFloat()), block)
    }
}

/** A buddy standing with its feet at ([x], [floor]) in this scope, at [scale] times normal size. */
fun DrawScope.drawBuddyAt(
    species: BuddySpecies,
    art: BuddyArt,
    material: ChromeMaterial,
    x: Float,
    floor: Float,
    t: Float,
    accent: Color,
    scale: Float = 1f,
    walking: Boolean = false,
    facing: Float = 1f,
    napping: Boolean = false,
    charging: Boolean = false,
    battery: Int = 100,
    stage: Int = 1,
    fit: Fit? = null,
    /** Above zero, the happy face. */
    happy: Float = 0f,
) {
    val d = density
    val bw = 56f * d
    val bh = 64f * d
    val state = BuddyState().apply {
        this.x = 0f
        this.facing = facing
        this.happy = happy
        mode = if (walking) Mode.HOP else Mode.IDLE
        blink = if ((t % 4.3f) < 0.15f) 0.1f else 0f
    }
    // drawBuddy fills a 56 x 64 dp box with its feet on the bottom edge; place and scale that box.
    withTransform({
        translate(x - bw / 2f, floor - bh)
        scale(scale, scale, pivot = Offset(bw / 2f, bh))
    }) {
        inset(0f, 0f, size.width - bw, size.height - bh) {
            drawBuddy(state, material, t, Offset.Zero, accent, napping, charging, BuddyLook(species, art, battery = battery, stage = stage, fit = fit))
        }
    }
}

private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }

/** Plain text for widgets: [size] in dp, left-aligned at ([x], [y]) baseline. */
fun DrawScope.label(text: String, x: Float, y: Float, size: Float, color: Color, center: Boolean = false, bold: Boolean = true) {
    labelPaint.textSize = size * density
    labelPaint.color = android.graphics.Color.argb((color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
    labelPaint.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
    labelPaint.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    drawContext.canvas.nativeCanvas.drawText(text, x, y, labelPaint)
}

/** The widget card: a rounded glass panel in the theme's sky colors. */
fun DrawScope.widgetCard(p: Palette) {
    val r = CornerRadius(22f * density)
    drawRoundRect(Brush.verticalGradient(listOf(p.skyTop, p.skyBottom)), cornerRadius = r)
    drawRoundRect(radialBrush(listOf(p.glow1.copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width * 0.2f, size.height * 0.2f), radius = size.maxDimension), cornerRadius = r)
    drawRoundRect(radialBrush(listOf(p.glow3.copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width * 0.9f, size.height), radius = size.maxDimension * 0.8f), cornerRadius = r)
    drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f * density))
}

/** A lava lamp whose wax fills to [level] (0..1), with blobs rising at [t]. */
fun DrawScope.drawLavaLamp(cx: Float, top: Float, bottom: Float, width: Float, level: Float, t: Float, wax: Color, glass: Color) {
    val d = density
    val capH = (bottom - top) * 0.14f
    val bodyTop = top + capH
    val bodyBottom = bottom - capH * 1.2f
    val wTop = width * 0.32f
    val wBottom = width * 0.5f
    val body = Path().apply {
        moveTo(cx - wTop, bodyTop)
        lineTo(cx + wTop, bodyTop)
        lineTo(cx + wBottom, bodyBottom)
        lineTo(cx - wBottom, bodyBottom)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(glass.copy(alpha = 0.55f), glass.copy(alpha = 0.85f)), startY = bodyTop, endY = bodyBottom))
    clipPath(body) {
        val fillTop = bodyBottom - (bodyBottom - bodyTop) * level.coerceIn(0.03f, 1f)
        drawRect(wax.copy(alpha = 0.85f), topLeft = Offset(cx - wBottom, fillTop), size = Size(wBottom * 2f, bodyBottom - fillTop))
        val n = 2 + (level * 4f).toInt()
        for (i in 0 until n) {
            val q = ((t * (0.05f + 0.02f * i) + i * 0.37f) % 1f)
            val y = bodyBottom - (bodyBottom - bodyTop) * q
            val x = cx + sin(t * 0.7f + i * 2f) * wTop * 0.5f
            drawCircle(wax, radius = (5f + 4f * ((i * 37) % 5) / 5f) * d * (0.8f + 0.4f * sin(t + i)), center = Offset(x, y))
        }
    }
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE6E9F0), Color(0xFF6B7385))), topLeft = Offset(cx - wTop - 3f * d, top), size = Size((wTop + 3f * d) * 2f, capH), cornerRadius = CornerRadius(4f * d))
    val base = Path().apply {
        moveTo(cx - wBottom - 2f * d, bodyBottom)
        lineTo(cx + wBottom + 2f * d, bodyBottom)
        lineTo(cx + wBottom * 0.75f, bottom)
        lineTo(cx - wBottom * 0.75f, bottom)
        close()
    }
    drawPath(base, Brush.verticalGradient(listOf(Color(0xFFE6E9F0), Color(0xFF5B6375)), startY = bodyBottom, endY = bottom))
    drawPath(body, Color.White.copy(alpha = 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(1f * d))
}
