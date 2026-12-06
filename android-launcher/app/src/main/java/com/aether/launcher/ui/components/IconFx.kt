package com.aether.launcher.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconShape
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.MaterialFill
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import com.aether.launcher.ui.theme.hsv

private const val TAU = (PI * 2).toFloat()

/** A stable pseudo-random number in 0..1 for ([seed], [i]): same inputs, same answer, every frame. */
internal fun hash01(seed: Int, i: Int): Float {
    var x = seed * 374761393 + i * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

private val shapeCache = HashMap<Long, Path>()

/**
 * The outline of an icon tile of [shape] in a [w] x [h] box, or null for [IconShape.NONE].
 * Static shapes are cached; the blob wobbles with [t].
 */
fun tilePath(shape: IconShape, w: Float, h: Float, t: Float): Path? {
    if (shape == IconShape.NONE) return null
    if (shape == IconShape.BLOB) return blobPath(w, h, t)
    val key = (shape.ordinal.toLong() shl 40) or (w.roundSafe().toLong() shl 20) or h.roundSafe().toLong()
    shapeCache[key]?.let { return it }
    val p = Path()
    when (shape) {
        IconShape.SQUIRCLE -> superellipse(p, w, h, 4.6f)
        IconShape.CIRCLE -> p.addOval(Rect(0f, 0f, w, h))
        IconShape.SOFT -> p.addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(w * 0.2f)))
        IconShape.SHARP -> p.addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(w * 0.06f)))
        IconShape.PILL -> p.addRoundRect(RoundRect(Rect(w * 0.09f, 0f, w * 0.91f, h), CornerRadius(w * 0.41f)))
        IconShape.HEXAGON -> roundedPolygon(
            p, List(6) { k -> val a = (-90f + 60f * k) * PI.toFloat() / 180f; Offset(w / 2f + cos(a) * w * 0.53f, h / 2f + sin(a) * h * 0.53f) }, 0.2f,
        )
        IconShape.DIAMOND -> roundedPolygon(
            p, listOf(Offset(w / 2f, -h * 0.04f), Offset(w * 1.04f, h / 2f), Offset(w / 2f, h * 1.04f), Offset(-w * 0.04f, h / 2f)), 0.22f,
        )
        IconShape.DROP -> {
            p.moveTo(w * 0.5f, 0f)
            p.cubicTo(w * 0.62f, h * 0.14f, w * 0.92f, h * 0.36f, w * 0.92f, h * 0.6f)
            p.cubicTo(w * 0.92f, h * 0.83f, w * 0.73f, h, w * 0.5f, h)
            p.cubicTo(w * 0.27f, h, w * 0.08f, h * 0.83f, w * 0.08f, h * 0.6f)
            p.cubicTo(w * 0.08f, h * 0.36f, w * 0.38f, h * 0.14f, w * 0.5f, 0f)
            p.close()
        }
        IconShape.HEART -> {
            p.moveTo(w * 0.5f, h * 0.98f)
            p.cubicTo(w * 0.2f, h * 0.78f, -w * 0.04f, h * 0.56f, w * 0.02f, h * 0.32f)
            p.cubicTo(w * 0.08f, h * 0.06f, w * 0.40f, -h * 0.02f, w * 0.5f, h * 0.2f)
            p.cubicTo(w * 0.60f, -h * 0.02f, w * 0.92f, h * 0.06f, w * 0.98f, h * 0.32f)
            p.cubicTo(w * 1.04f, h * 0.56f, w * 0.8f, h * 0.78f, w * 0.5f, h * 0.98f)
            p.close()
        }
        IconShape.STAR -> roundedPolygon(
            p,
            List(10) { k ->
                val a = (-90f + 36f * k) * PI.toFloat() / 180f
                val r = if (k % 2 == 0) 0.6f else 0.36f
                Offset(w / 2f + cos(a) * w * r, h * 0.54f + sin(a) * h * r)
            },
            0.28f,
        )
        // A round pumpkin with lobes and a little stem notch.
        IconShape.PUMPKIN -> {
            val steps = 96
            for (i in 0..steps) {
                val a = i * TAU / steps
                val lobe = 1f - 0.07f * abs(sin(a * 3f))
                val x = w / 2f + cos(a) * w * 0.52f * lobe
                val y = h * 0.54f + sin(a) * h * 0.46f * lobe - (if (sin(a) < -0.96f) h * 0.04f else 0f)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
        // A paper lantern: round body with a cap and a base.
        IconShape.LANTERN -> {
            p.addRoundRect(RoundRect(Rect(w * 0.3f, 0f, w * 0.7f, h * 0.12f), CornerRadius(w * 0.04f)))
            p.addOval(Rect(-w * 0.02f, h * 0.06f, w * 1.02f, h * 0.94f))
            p.addRoundRect(RoundRect(Rect(w * 0.3f, h * 0.88f, w * 0.7f, h), CornerRadius(w * 0.04f)))
        }
        else -> p.addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(w * 0.27f)))
    }
    if (shapeCache.size > 64) shapeCache.clear()
    shapeCache[key] = p
    return p
}

private fun superellipse(p: Path, w: Float, h: Float, n: Float) {
    val steps = 72
    for (i in 0..steps) {
        val a = i * TAU / steps
        val c = cos(a)
        val s = sin(a)
        val x = w / 2f + w / 2f * sign(c) * abs(c).pow(2f / n)
        val y = h / 2f + h / 2f * sign(s) * abs(s).pow(2f / n)
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
}

private fun roundedPolygon(p: Path, pts: List<Offset>, round: Float) {
    val n = pts.size
    for (k in 0 until n) {
        val v = pts[k]
        val prev = pts[(k + n - 1) % n]
        val next = pts[(k + 1) % n]
        val start = v + (prev - v) * round
        val end = v + (next - v) * round
        if (k == 0) p.moveTo(start.x, start.y) else p.lineTo(start.x, start.y)
        p.quadraticTo(v.x, v.y, end.x, end.y)
    }
    p.close()
}

private fun blobPath(w: Float, h: Float, t: Float): Path {
    val p = Path()
    val steps = 40
    val pts = List(steps) { i ->
        val a = i * TAU / steps
        val r = 0.48f * (1f + 0.055f * sin(3f * a + t * 1.3f) + 0.035f * sin(5f * a - t * 1.7f))
        Offset(w / 2f + cos(a) * w * r, h / 2f + sin(a) * h * r)
    }
    // Smooth through the midpoints so the outline stays round.
    val first = (pts[steps - 1] + pts[0]) / 2f
    p.moveTo(first.x, first.y)
    for (i in 0 until steps) {
        val c = pts[i]
        val next = (pts[i] + pts[(i + 1) % steps]) / 2f
        p.quadraticTo(c.x, c.y, next.x, next.y)
    }
    p.close()
    return p
}

// ---------------------------------------------------------------------------------------
// Glyph fills
// ---------------------------------------------------------------------------------------

/**
 * Draws [glyph] (an alpha mask the size of the tile) filled with [material]. Call inside a
 * saved layer: everything after the mask is drawn with SrcIn/SrcAtop so it stays in the glyph.
 */
fun DrawScope.drawGlyphFill(glyph: ImageBitmap, material: ChromeMaterial, rim: Color, t: Float, tilt: Offset, phase: Float, seed: Int) {
    val w = size.width
    val h = size.height
    val dst = IntSize(w.roundSafe(), h.roundSafe())
    if (material.fill == MaterialFill.LASER) {
        drawLaserGlyph(glyph, dst, rim, t, phase)
        return
    }
    drawImage(glyph, dstSize = dst, filterQuality = FilterQuality.Medium)
    when (material.fill) {
        MaterialFill.CHROME, MaterialFill.CARBON, MaterialFill.LASER -> drawRect(chromeBrush(material, w, h, t, tilt, phase), blendMode = BlendMode.SrcIn)
        MaterialFill.GLITTER -> {
            drawRect(chromeBrush(material, w, h, t, tilt, phase), blendMode = BlendMode.SrcIn)
            for (i in 0 until 34) {
                val x = hash01(seed, i) * w
                val y = hash01(seed, i + 100) * h
                val k = sin(t * (2f + hash01(seed, i + 200) * 4f) + i * 1.7f).coerceAtLeast(0f).pow(4)
                val c = if (i % 3 == 0) rim else Color.White
                drawCircle(c, radius = w * (0.008f + 0.02f * k), center = Offset(x, y), alpha = 0.35f + 0.65f * k, blendMode = BlendMode.SrcAtop)
            }
        }
        MaterialFill.GALAXY -> {
            val swirl = t * 0.25f + phase
            drawRect(
                radialBrush(
                    listOf(Color(0xFFFFC2F0), Color(0xFFB04DFF), Color(0xFF3A1A9C), Color(0xFF0B0626)),
                    center = Offset(w * (0.5f + 0.18f * cos(swirl)), h * (0.45f + 0.18f * sin(swirl))),
                    radius = w * 0.75f,
                ),
                blendMode = BlendMode.SrcIn,
            )
            drawCircle(
                radialBrush(listOf(Color(0xAA4DE1FF), Color.Transparent), center = Offset(w * (0.5f - 0.2f * sin(swirl * 1.3f)), h * 0.7f), radius = w * 0.4f),
                radius = w * 0.4f, center = Offset(w * (0.5f - 0.2f * sin(swirl * 1.3f)), h * 0.7f), blendMode = BlendMode.SrcAtop,
            )
            for (i in 0 until 28) {
                val x = hash01(seed, i) * w
                val y = hash01(seed, i + 50) * h
                val k = 0.5f + 0.5f * sin(t * (1.5f + hash01(seed, i + 9) * 3f) + i)
                drawCircle(Color.White, radius = w * (0.006f + 0.012f * k * hash01(seed, i + 3)), center = Offset(x, y), alpha = 0.4f + 0.6f * k, blendMode = BlendMode.SrcAtop)
            }
            // One bright star with a cross flare.
            val star = Offset(w * (0.3f + 0.4f * hash01(seed, 77)), h * (0.3f + 0.3f * hash01(seed, 78)))
            val f = w * 0.08f * (0.7f + 0.3f * sin(t * 3f))
            drawLine(Color.White, star - Offset(f, 0f), star + Offset(f, 0f), strokeWidth = w * 0.012f, cap = StrokeCap.Round, blendMode = BlendMode.SrcAtop)
            drawLine(Color.White, star - Offset(0f, f), star + Offset(0f, f), strokeWidth = w * 0.012f, cap = StrokeCap.Round, blendMode = BlendMode.SrcAtop)
        }
        MaterialFill.RGB -> {
            val shift = ((t * 0.35f + phase * 0.1f) % 1f) * w
            val hues = List(7) { hsv((it * 60f) % 360f, 0.85f, 1f) }
            drawRect(
                Brush.linearGradient(hues, start = Offset(-shift, 0f), end = Offset(w - shift, h), tileMode = TileMode.Repeated),
                blendMode = BlendMode.SrcIn,
            )
            // A white sheen so it still reads as metal.
            drawRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.25f))),
                blendMode = BlendMode.SrcAtop,
            )
        }
        MaterialFill.PLASMA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0B5E), Color(0xFF12042E))), blendMode = BlendMode.SrcIn)
            val blobs = listOf(Color(0xFF7DF9FF), Color(0xFFFF3DA8), Color(0xFFB04DFF), Color(0xFFFFFFFF))
            blobs.forEachIndexed { i, c ->
                val a = t * (0.7f + i * 0.23f) + i * 1.9f + phase
                val center = Offset(w * (0.5f + 0.3f * cos(a)), h * (0.5f + 0.3f * sin(a * 1.3f)))
                val r = w * (if (i == 3) 0.18f else 0.42f)
                drawCircle(radialBrush(listOf(c.copy(alpha = 0.95f), c.copy(alpha = 0f)), center = center, radius = r), radius = r, center = center, blendMode = BlendMode.SrcAtop)
            }
        }
        MaterialFill.LAVA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8C1C04), Color(0xFF3A0802))), blendMode = BlendMode.SrcIn)
            for (i in 0 until 5) {
                val period = 4f + hash01(seed, i) * 3f
                val k = ((t + hash01(seed, i + 10) * period) % period) / period
                val center = Offset(w * (0.2f + 0.6f * hash01(seed, i + 20)) + sin(t + i) * w * 0.05f, h * (1.1f - 1.3f * k))
                val r = w * (0.16f + 0.12f * hash01(seed, i + 30))
                drawCircle(
                    radialBrush(listOf(Color(0xFFFFF0A0), Color(0xFFFF8A1A), Color(0x00FF3A08)), center = center, radius = r),
                    radius = r, center = center, blendMode = BlendMode.SrcAtop,
                )
            }
            // Dark crust cracks drifting over the glow.
            for (i in 0 until 3) {
                val y = ((hash01(seed, i + 40) + t * 0.05f) % 1f) * h
                drawLine(Color(0xFF1A0401), Offset(0f, y), Offset(w, y + h * 0.15f * (hash01(seed, i + 41) - 0.5f)), strokeWidth = w * 0.025f, alpha = 0.6f, blendMode = BlendMode.SrcAtop)
            }
        }
    }
}

/** Laser: the glyph as a glowing outline with a hot core, hollow in the middle. */
private fun DrawScope.drawLaserGlyph(glyph: ImageBitmap, dst: IntSize, rim: Color, t: Float, phase: Float) {
    val pulse = 0.75f + 0.25f * sin(t * 4f + phase)
    val glowR = size.width * 0.035f
    val tintGlow = ColorFilter.tint(rim.copy(alpha = 0.35f * pulse))
    for (i in 0 until 8) {
        val a = i * TAU / 8f
        drawImage(glyph, dstOffset = IntOffset((cos(a) * glowR).roundSafe(), (sin(a) * glowR).roundSafe()), dstSize = dst, colorFilter = tintGlow, filterQuality = FilterQuality.Low)
    }
    val core = size.width * 0.014f
    val tintCore = ColorFilter.tint(Color.White)
    for (i in 0 until 8) {
        val a = i * TAU / 8f
        drawImage(glyph, dstOffset = IntOffset((cos(a) * core).roundSafe(), (sin(a) * core).roundSafe()), dstSize = dst, colorFilter = tintCore, filterQuality = FilterQuality.Low)
    }
    // Hollow it out, leaving only the bright edge.
    drawImage(glyph, dstSize = dst, colorFilter = ColorFilter.tint(Color(0xFF07020A)), filterQuality = FilterQuality.Medium)
    drawImage(glyph, dstSize = dst, colorFilter = ColorFilter.tint(rim.copy(alpha = 0.18f * pulse)), filterQuality = FilterQuality.Medium)
}

/** A carbon-fiber weave inside [path]. */
fun DrawScope.drawCarbonWeave(path: Path) {
    val cell = size.width / 9f
    if (cell < 1f || size.height <= 0f) return
    clipPath(path) {
        var row = 0
        var y = 0f
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else -cell / 2f
            var col = 0
            while (x < size.width) {
                val horizontal = (row + col) % 2 == 0
                val brush = if (horizontal) {
                    Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x05FFFFFF)), startY = y, endY = y + cell)
                } else {
                    Brush.horizontalGradient(listOf(Color(0x05FFFFFF), Color(0x26FFFFFF)), startX = x, endX = x + cell)
                }
                drawRect(brush, topLeft = Offset(x + cell * 0.06f, y + cell * 0.06f), size = Size(cell * 0.88f, cell * 0.88f))
                x += cell
                col++
            }
            y += cell
            row++
        }
    }
}

// ---------------------------------------------------------------------------------------
// Stackable icon effects
// ---------------------------------------------------------------------------------------

/** Effects that sit behind the tile: auras, depth, the far half of a ring. */
fun DrawScope.drawIconFxBehind(fx: Set<IconFx>, path: Path?, seed: Int, t: Float, rim: Color, material: ChromeMaterial?) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    if (IconFx.GALAXY in fx) {
        val arms = listOf(Color(0xFFB04DFF), Color(0xFFFF6EC7), Color(0xFF4DE1FF))
        arms.forEachIndexed { i, col ->
            val r = w * (0.6f + i * 0.09f)
            val rot = (t * (40f - i * 9f) + i * 120f) % 360f
            rotate(rot, c) {
                drawCircle(
                    Brush.sweepGradient(listOf(Color.Transparent, col.copy(alpha = 0.55f), Color.Transparent, Color.Transparent, col.copy(alpha = 0.35f), Color.Transparent), center = c),
                    radius = r, center = c, style = Stroke(w * 0.07f),
                )
            }
        }
        for (i in 0 until 10) {
            val a = hash01(seed, i) * TAU + t * (0.4f + hash01(seed, i + 5) * 0.4f)
            val r = w * (0.58f + 0.24f * hash01(seed, i + 9))
            drawCircle(Color.White, radius = w * 0.012f, center = c + Offset(cos(a) * r, sin(a) * r), alpha = 0.5f + 0.5f * sin(t * 3f + i))
        }
    }
    if (IconFx.PULSE in fx) {
        for (i in 0 until 2) {
            val k = ((t * 0.55f + i * 0.5f) % 1f)
            drawCircle(rim, radius = w * (0.5f + 0.45f * k), center = c, alpha = 0.55f * (1f - k), style = Stroke(w * 0.03f * (1f - k) + 1f))
        }
    }
    if (IconFx.EXTRUDE in fx && path != null) {
        val depth = w * 0.09f
        val steps = 6
        val dark = (material?.dark ?: rim).copy(alpha = 1f)
        for (i in steps downTo 1) {
            val k = i / steps.toFloat()
            val off = Offset(depth * k * 0.5f, depth * k)
            val p = Path().apply { addPath(path, off) }
            drawPath(p, lerpColor(rim, dark, 0.4f + 0.6f * k), alpha = 0.9f)
        }
    }
    if (IconFx.SATURN in fx) drawSaturn(c, w, t, rim, front = false)
    if (IconFx.FIRE in fx) drawFlames(seed, t, w, h)
}

/** Effects drawn over the tile. [path] is the tile outline (null when icons have no tile). */
fun DrawScope.drawIconFxFront(fx: Set<IconFx>, path: Path?, seed: Int, t: Float, rim: Color, accent: Color) {
    if (fx.isEmpty()) return
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    val outline = path ?: Path().apply { addOval(Rect(w * 0.08f, h * 0.08f, w * 0.92f, h * 0.92f)) }

    fun clipped(block: DrawScope.() -> Unit) = clipPath(outline) { block() }

    if (IconFx.SHINE in fx) clipped {
        val k = ((t * 0.3f + hash01(seed, 1)) % 1f) * 2.2f - 0.6f
        val x = w * k
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                start = Offset(x - w * 0.25f, 0f), end = Offset(x + w * 0.25f, h * 0.5f),
            ),
        )
    }
    if (IconFx.HOLOGRAM in fx) clipped {
        val flicker = if (hash01(seed + floor(t * 9f).toInt(), 3) < 0.12f) 0.4f else 1f
        for (i in 0 until 5) {
            val y = (((t * 0.4f) + i / 5f) % 1f) * h
            drawRect(Color(0xFF6FF9FF), topLeft = Offset(0f, y), size = Size(w, h * 0.035f), alpha = 0.22f * flicker)
        }
        drawRect(Brush.verticalGradient(listOf(Color(0x334DE1FF), Color(0x11FF4DD8))), alpha = flicker)
    }
    if (IconFx.SCANLINES in fx) clipped {
        val gap = (w * 0.055f).coerceAtLeast(1f)
        var y = 0f
        while (y < h) {
            drawLine(Color.Black, Offset(0f, y), Offset(w, y), strokeWidth = gap * 0.35f, alpha = 0.28f)
            y += gap
        }
        val band = ((t * 0.5f) % 1f) * h
        drawRect(Color.White, topLeft = Offset(0f, band), size = Size(w, h * 0.06f), alpha = 0.1f)
    }
    if (IconFx.FROST in fx) clipped {
        drawRect(radialBrush(listOf(Color.Transparent, Color(0x99DDF6FF)), center = c, radius = w * 0.75f))
        for (corner in 0 until 2) {
            val o = if (corner == 0) Offset(0f, 0f) else Offset(w, h)
            val dir = if (corner == 0) 1f else -1f
            for (b in 0 until 5) {
                val a = (b / 4f) * (PI.toFloat() / 2f)
                val len = w * (0.22f + 0.12f * hash01(seed, b + corner * 9))
                val end = o + Offset(cos(a) * len * dir, sin(a) * len * dir)
                drawLine(Color.White, o, end, strokeWidth = w * 0.012f, alpha = 0.8f)
                val mid = o + (end - o) * 0.6f
                drawLine(Color.White, mid, mid + Offset(cos(a + 0.6f) * len * 0.3f * dir, sin(a + 0.6f) * len * 0.3f * dir), strokeWidth = w * 0.008f, alpha = 0.7f)
            }
        }
    }
    if (IconFx.RAIN in fx) clipped {
        for (i in 0 until 6) {
            val period = 2.5f + hash01(seed, i) * 2f
            val k = ((t + hash01(seed, i + 7) * period) % period) / period
            val x = w * (0.1f + 0.8f * hash01(seed, i + 13))
            val y = -h * 0.1f + k * h * 1.2f
            drawLine(Color.White, Offset(x, y - h * 0.12f), Offset(x, y), strokeWidth = w * 0.01f, alpha = 0.25f)
            drawCircle(Color.White, radius = w * 0.025f, center = Offset(x, y), alpha = 0.55f)
            drawCircle(Color.White, radius = w * 0.008f, center = Offset(x - w * 0.008f, y - w * 0.008f), alpha = 0.95f)
        }
    }
    if (IconFx.CRACKED in fx) clipped {
        val o = Offset(w * (0.15f + 0.2f * hash01(seed, 2)), h * (0.15f + 0.2f * hash01(seed, 3)))
        for (b in 0 until 6) {
            var p = o
            val a0 = b * TAU / 6f + hash01(seed, b) * 0.6f
            val crack = Path().apply { moveTo(p.x, p.y) }
            for (s in 0 until 4) {
                val a = a0 + (hash01(seed, b * 10 + s) - 0.5f) * 0.8f
                p += Offset(cos(a), sin(a)) * (w * 0.12f)
                crack.lineTo(p.x, p.y)
            }
            drawPath(crack, Color.Black, alpha = 0.5f, style = Stroke(w * 0.02f))
            drawPath(crack, Color.White, alpha = 0.8f, style = Stroke(w * 0.007f))
        }
        drawCircle(Color.White, radius = w * 0.03f, center = o, alpha = 0.6f, style = Stroke(w * 0.01f))
    }
    if (IconFx.LASER_SCAN in fx) clipped {
        val period = 2.6f
        val k = ((t + hash01(seed, 4) * period) % period) / period
        if (k < 0.7f) {
            val y = (k / 0.7f) * h
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, rim.copy(alpha = 0.45f)), startY = y - h * 0.25f, endY = y), topLeft = Offset(0f, y - h * 0.25f), size = Size(w, h * 0.25f))
            drawLine(rim, Offset(0f, y), Offset(w, y), strokeWidth = w * 0.035f, alpha = 0.6f)
            drawLine(Color.White, Offset(0f, y), Offset(w, y), strokeWidth = w * 0.012f)
        }
    }
    if (IconFx.GLITTER in fx) {
        for (i in 0 until 12) {
            val x = w * (-0.05f + 1.1f * hash01(seed, i + 300))
            val y = h * (-0.05f + 1.1f * hash01(seed, i + 400))
            val k = sin(t * (2.5f + hash01(seed, i + 500) * 3f) + i * 2.3f).coerceAtLeast(0f).pow(3)
            if (k < 0.05f) continue
            val r = w * (0.025f + 0.04f * k)
            drawPath(sparklePath(Offset(x, y), r), if (i % 2 == 0) Color.White else rim, alpha = k)
        }
    }
    if (IconFx.RGB_RIM in fx) {
        val hue0 = (t * 120f) % 360f
        val colors = List(7) { hsv((hue0 + it * 60f) % 360f, 0.9f, 1f) }
        val brush = Brush.sweepGradient(colors, center = c)
        drawPath(outline, brush, style = Stroke(w * 0.09f), alpha = 0.3f)
        drawPath(outline, brush, style = Stroke(w * 0.045f))
    }
    if (IconFx.LASER_TRACE in fx) {
        val measure = PathMeasure()
        measure.setPath(outline, false)
        val len = measure.length
        if (len > 0f) {
            val head = ((t * 0.45f + hash01(seed, 6)) % 1f) * len
            for (i in 0 until 14) {
                val d = (head - i * len * 0.012f + len) % len
                val pos = measure.getPosition(d)
                val k = 1f - i / 14f
                drawCircle(rim, radius = w * 0.05f * k, center = pos, alpha = 0.35f * k)
                drawCircle(Color.White, radius = w * 0.02f * k, center = pos, alpha = k)
            }
        }
    }
    if (IconFx.LIGHTNING in fx) {
        val tick = floor(t * 9f).toInt()
        val on = hash01(seed + tick, 1) > 0.45f
        if (on) {
            val measure = PathMeasure()
            measure.setPath(outline, false)
            val len = measure.length
            for (bolt in 0 until 2) {
                if (len <= 0f) break
                val s0 = hash01(seed + tick, 10 + bolt) * len
                val s1 = (s0 + len * (0.12f + 0.15f * hash01(seed + tick, 20 + bolt))) % len
                val a = measure.getPosition(s0)
                val b = measure.getPosition(s1)
                val p = Path().apply { moveTo(a.x, a.y) }
                val segs = 6
                for (sIdx in 1 until segs) {
                    val f = sIdx / segs.toFloat()
                    val base = a + (b - a) * f
                    val out = (base - c)
                    val n = out / (out.getDistance().coerceAtLeast(1f))
                    val jitter = (hash01(seed + tick, sIdx * 7 + bolt) - 0.3f) * w * 0.16f
                    val q = base + n * jitter
                    p.lineTo(q.x, q.y)
                }
                p.lineTo(b.x, b.y)
                drawPath(p, rim, alpha = 0.45f, style = Stroke(w * 0.06f, cap = StrokeCap.Round))
                drawPath(p, Color.White, style = Stroke(w * 0.018f, cap = StrokeCap.Round))
            }
        }
    }
    if (IconFx.STARDUST in fx) {
        for (i in 0 until 16) {
            val speed = 0.5f + hash01(seed, i + 600) * 0.6f
            val a0 = hash01(seed, i + 700) * TAU
            val rx = w * (0.56f + 0.12f * hash01(seed, i + 800))
            val ry = rx * 0.42f
            for (tr in 0 until 4) {
                val a = a0 + (t - tr * 0.05f) * speed
                val pos = c + Offset(cos(a) * rx, sin(a) * ry - h * 0.05f)
                val k = 1f - tr / 4f
                // Dust passing behind the icon fades out.
                val front = if (sin(a) > 0f) 1f else 0.35f
                drawCircle(if (i % 3 == 0) rim else Color.White, radius = w * 0.016f * k, center = pos, alpha = 0.9f * k * front)
            }
        }
    }
    if (IconFx.SATURN in fx) drawSaturn(c, w, t, rim, front = true)
    if (IconFx.BUBBLES in fx) {
        for (i in 0 until 5) {
            val period = 3f + hash01(seed, i + 30) * 2f
            val k = ((t + hash01(seed, i + 31) * period) % period) / period
            val x = w * (0.15f + 0.7f * hash01(seed, i + 32)) + sin(t * 2f + i) * w * 0.05f
            val y = h * (1.05f - 1.4f * k)
            val r = w * (0.04f + 0.04f * hash01(seed, i + 33)) * (0.6f + 0.6f * k)
            val a = (if (k > 0.85f) (1f - k) / 0.15f else 1f) * 0.9f
            drawCircle(accent.copy(alpha = 0.12f), radius = r, center = Offset(x, y), alpha = a)
            drawCircle(Color.White, radius = r, center = Offset(x, y), alpha = a * 0.75f, style = Stroke(w * 0.01f))
            drawCircle(Color.White, radius = r * 0.25f, center = Offset(x - r * 0.4f, y - r * 0.4f), alpha = a)
        }
    }
    if (IconFx.EMBERS in fx) {
        for (i in 0 until 7) {
            val period = 1.8f + hash01(seed, i + 40) * 1.5f
            val k = ((t + hash01(seed, i + 41) * period) % period) / period
            val x = w * (0.1f + 0.8f * hash01(seed, i + 42)) + sin(t * 3f + i) * w * 0.06f
            val y = h * (0.95f - 1.25f * k)
            val flick = 0.6f + 0.4f * sin(t * 25f + i)
            val col = if (i % 2 == 0) Color(0xFFFFA43B) else Color(0xFFFF5A1F)
            drawCircle(radialBrush(listOf(col.copy(alpha = 0.6f), Color.Transparent), center = Offset(x, y), radius = w * 0.07f), radius = w * 0.07f, center = Offset(x, y), alpha = (1f - k) * flick)
            drawCircle(Color(0xFFFFF3C4), radius = w * 0.014f, center = Offset(x, y), alpha = (1f - k) * flick)
        }
    }
    if (IconFx.SMOKE in fx) {
        for (i in 0 until 4) {
            val period = 3.2f
            val k = ((t + i * period / 4f) % period) / period
            val x = w * (0.5f + 0.18f * sin(k * 5f + i * 1.3f + hash01(seed, i)))
            val y = h * (0.05f - 0.55f * k)
            val r = w * (0.08f + 0.16f * k)
            drawCircle(Color(0xFFB9BEC6), radius = r, center = Offset(x, y), alpha = 0.32f * (1f - k) * (k * 4f).coerceAtMost(1f))
        }
    }
    if (IconFx.HEARTS in fx) {
        for (i in 0 until 3) {
            val period = 2.6f
            val k = ((t + i * period / 3f + hash01(seed, i + 70)) % period) / period
            val x = w * (0.8f + 0.12f * sin(k * 7f + i))
            val y = h * (0.15f - 0.5f * k)
            val r = w * (0.05f + 0.04f * k)
            drawPath(heartShape(Offset(x, y), r), Color(0xFFFF6FAE), alpha = (1f - k))
        }
    }
    if (IconFx.SNOWCAP in fx) drawSnowCap(w, h, t, seed)
    if (IconFx.CROWN in fx) drawCrown(w, h, t, seed)
    if (IconFx.HALO in fx) {
        val bob = sin(t * 2f + hash01(seed, 9) * 6f) * h * 0.03f
        val hc = Offset(w / 2f, -h * 0.13f + bob)
        val rect = Rect(hc.x - w * 0.3f, hc.y - h * 0.07f, hc.x + w * 0.3f, hc.y + h * 0.07f)
        val gold = Color(0xFFFFE27A)
        drawOval(gold, topLeft = rect.topLeft, size = rect.size, style = Stroke(w * 0.11f), alpha = 0.18f)
        drawOval(gold, topLeft = rect.topLeft, size = rect.size, style = Stroke(w * 0.055f), alpha = 0.45f)
        drawOval(Brush.horizontalGradient(listOf(Color(0xFFFFF6D0), gold, Color.White, gold), startX = rect.left, endX = rect.right), topLeft = rect.topLeft, size = rect.size, style = Stroke(w * 0.028f))
    }
}

private fun DrawScope.drawSaturn(c: Offset, w: Float, t: Float, rim: Color, front: Boolean) {
    val rect = Rect(c.x - w * 0.78f, c.y - w * 0.2f, c.x + w * 0.78f, c.y + w * 0.2f)
    rotate(-16f + sin(t * 0.8f) * 4f, c) {
        val start = if (front) 0f else 180f
        drawArc(rim, start, 180f, false, topLeft = rect.topLeft, size = rect.size, style = Stroke(w * 0.07f), alpha = 0.3f)
        drawArc(
            Brush.horizontalGradient(listOf(rim, Color.White, rim), startX = rect.left, endX = rect.right),
            start, 180f, false, topLeft = rect.topLeft, size = rect.size, style = Stroke(w * 0.03f),
        )
        // A small moon riding the ring.
        val a = (t * 0.9f) % TAU
        val onFront = sin(a) > 0f
        if (onFront == front) {
            val pos = Offset(c.x + cos(a) * rect.width / 2f, c.y + sin(a) * rect.height / 2f)
            drawCircle(Color.White, radius = w * 0.045f, center = pos)
            drawCircle(rim, radius = w * 0.045f, center = pos, style = Stroke(w * 0.01f))
        }
    }
}

private fun DrawScope.drawFlames(seed: Int, t: Float, w: Float, h: Float) {
    val count = 7
    for (i in 0 until count) {
        val f = i / (count - 1f)
        val baseX = w * (0.08f + 0.84f * f)
        val edge = 1f - abs(f - 0.5f) * 1.2f
        val flick = 0.75f + 0.25f * sin(t * (9f + i) + hash01(seed, i) * 6f)
        val height = h * (0.28f + 0.22f * edge) * flick
        val top = Offset(baseX + sin(t * 5f + i) * w * 0.04f, h * 0.2f - height)
        val half = w * 0.09f
        val flame = Path().apply {
            moveTo(baseX - half, h * 0.32f)
            cubicTo(baseX - half, h * 0.12f, top.x - half * 0.2f, top.y + height * 0.35f, top.x, top.y)
            cubicTo(top.x + half * 0.2f, top.y + height * 0.35f, baseX + half, h * 0.12f, baseX + half, h * 0.32f)
            close()
        }
        drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFF3A0), Color(0xFFFF9A1F), Color(0xFFFF3D0A)), startY = top.y, endY = h * 0.32f), alpha = 0.9f)
    }
}

private fun DrawScope.drawSnowCap(w: Float, h: Float, t: Float, seed: Int) {
    val cap = Path().apply {
        moveTo(w * 0.06f, h * 0.12f)
        cubicTo(w * 0.06f, -h * 0.06f, w * 0.94f, -h * 0.06f, w * 0.94f, h * 0.12f)
        // A lumpy lower edge.
        val bumps = 5
        for (i in bumps downTo 1) {
            val x0 = w * (0.06f + 0.88f * i / bumps)
            val x1 = w * (0.06f + 0.88f * (i - 1) / bumps)
            val dip = h * (0.13f + 0.05f * hash01(seed, i))
            quadraticTo((x0 + x1) / 2f, dip + h * 0.04f, x1, h * 0.12f)
        }
        close()
    }
    drawPath(cap, Brush.verticalGradient(listOf(Color.White, Color(0xFFDDF0FF))))
    drawPath(cap, Color(0xFFB8DCF5), style = Stroke(w * 0.012f), alpha = 0.7f)
    // Two icicles.
    for (i in 0 until 2) {
        val x = w * (0.3f + 0.4f * i + 0.05f * hash01(seed, i + 3))
        val len = h * (0.1f + 0.06f * sin(t * 0.5f + i).coerceAtLeast(0f))
        val ice = Path().apply {
            moveTo(x - w * 0.025f, h * 0.15f)
            lineTo(x, h * 0.15f + len)
            lineTo(x + w * 0.025f, h * 0.15f)
            close()
        }
        drawPath(ice, Color(0xFFE6F6FF), alpha = 0.9f)
    }
}

private fun DrawScope.drawCrown(w: Float, h: Float, t: Float, seed: Int) {
    val bob = sin(t * 2.2f + hash01(seed, 5) * 6f) * h * 0.015f
    val baseY = h * 0.04f + bob
    val top = baseY - h * 0.2f
    val left = w * 0.3f
    val right = w * 0.7f
    val crown = Path().apply {
        moveTo(left, baseY)
        lineTo(left - w * 0.02f, top + h * 0.04f)
        lineTo(w * 0.4f, top + h * 0.1f)
        lineTo(w * 0.5f, top)
        lineTo(w * 0.6f, top + h * 0.1f)
        lineTo(right + w * 0.02f, top + h * 0.04f)
        lineTo(right, baseY)
        close()
    }
    drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFFFF4C2), Color(0xFFFFC94A), Color(0xFFB98222)), startY = top, endY = baseY))
    drawPath(crown, Color(0xFF7A4E12), style = Stroke(w * 0.012f))
    drawCircle(Color(0xFFFF3D6E), radius = w * 0.025f, center = Offset(w * 0.5f, baseY - h * 0.05f))
    drawCircle(Color(0xFF3DD9FF), radius = w * 0.018f, center = Offset(w * 0.39f, baseY - h * 0.045f))
    drawCircle(Color(0xFF3DD9FF), radius = w * 0.018f, center = Offset(w * 0.61f, baseY - h * 0.045f))
    val k = sin(t * 2.7f).coerceAtLeast(0f).pow(4)
    if (k > 0.05f) drawPath(sparklePath(Offset(w * 0.5f, top), w * 0.06f * k), Color.White, alpha = k)
}

internal fun heartShape(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
    cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}

internal fun lerpColor(a: Color, b: Color, f: Float) = Color(
    a.red + (b.red - a.red) * f,
    a.green + (b.green - a.green) * f,
    a.blue + (b.blue - a.blue) * f,
    a.alpha + (b.alpha - a.alpha) * f,
)

/** Use-shine: a glint that crosses well-used apps, a dull film over forgotten ones. */
fun DrawScope.drawShine(path: Path?, shine: Float, t: Float, seed: Int) {
    if (shine == 0f) return
    val w = size.width
    val h = size.height
    val outline = path ?: return
    if (shine < 0f) {
        drawPath(outline, Color(0xFF3B3226), alpha = 0.45f * -shine)
        return
    }
    val period = 4f
    val k = ((t + hash01(seed, 11) * period) % period) / period
    if (k < 0.35f) {
        val f = k / 0.35f
        val pos = Offset(w * (0.15f + 0.7f * f), h * (0.2f + 0.1f * sin(f * PI.toFloat())))
        val r = w * 0.12f * sin(f * PI.toFloat()) * shine
        drawPath(sparklePath(pos, r), Color.White, alpha = 0.9f)
    }
    clipPath(outline) {
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f * shine), Color.Transparent), endY = h * 0.6f))
    }
    @Suppress("UNUSED_VARIABLE") val unused = sqrt(1f)
}
