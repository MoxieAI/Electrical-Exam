package com.aether.launcher.ui.buddy

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.sin
import com.aether.launcher.ui.theme.hsv

/**
 * Every buddy part is drawn through a [Pen], and the pen decides what "fill this shape in
 * orange" means for the chosen art style: mirror chrome, felt with stitches, crochet loops,
 * a neon stroke, ASCII characters, stained glass, a black silhouette. That's how 88 buddies
 * get 21 styles without drawing 1,848 versions: the styles are render filters, not redraws.
 */
internal class Pen(
    val scope: DrawScope,
    val art: BuddyArt,
    val t: Float,
    val tilt: Offset,
    val rim: Color,
    /** The rare rainbow variant: every color slowly cycles through the hues. */
    val shiny: Boolean = false,
) {
    val d: Float get() = scope.density
    private val scratch = Path()

    /** What [c] becomes in this style. */
    fun ink(c: Color): Color {
        val base = if (shiny) hueShift(c, (t * 50f) % 360f) else c
        return when (art) {
            BuddyArt.SHADOW -> Shadow
            BuddyArt.ASCII -> Terminal
            BuddyArt.RUBBER_HOSE -> {
                val l = base.luminance()
                when {
                    l > 0.55f -> Color(0xFFF4F0E4)
                    l > 0.22f -> Color(0xFF9C9A94)
                    else -> Color(0xFF151515)
                }
            }
            BuddyArt.TATTOO -> tattoo(base)
            BuddyArt.FELT -> desaturate(base, 0.25f)
            BuddyArt.INFLATED -> lerp(base, Color.White, 0.22f)
            BuddyArt.CHIBI -> lerp(base, Color.White, 0.1f)
            BuddyArt.LOW_POLY -> lerp(base, if (base.luminance() > 0.45f) Color(0xFFFF71CE) else Color(0xFF01CDFE), 0.3f)
            BuddyArt.STAINED_GLASS -> saturate(base)
            BuddyArt.GRAFFITI -> spray(base)
            else -> base.copy(alpha = c.alpha)
        }
    }

    /** The outline color for this style. */
    private fun outline(k: Color): Color = when (art) {
        BuddyArt.FLAT, BuddyArt.PIXEL, BuddyArt.RUBBER_HOSE, BuddyArt.TATTOO, BuddyArt.HALFTONE, BuddyArt.GRAFFITI,
        BuddyArt.STAINED_GLASS -> Ink
        BuddyArt.SHADOW -> Shadow
        else -> darken(k, 0.5f)
    }

    /** The main body: the full treatment, with reflections placed around [c] and [r]. */
    fun body(path: Path, color: Color, metal: ChromeMaterial?, c: Offset, r: Float, alpha: Float = 1f, translucent: Boolean = false) {
        fill(path, color, true, metal, alpha, translucent, c, r)
    }

    /** Any other solid part: ears, props, hats. [metal] gives it chrome shading in the chrome styles. */
    fun part(path: Path, color: Color, alpha: Float = 1f, metal: Boolean = false) {
        val b = path.getBounds()
        fill(path, color, false, null, alpha, false, b.center, b.minDimension / 2f, metalPart = metal)
    }

    private fun fill(
        path: Path, color: Color, body: Boolean, metal: ChromeMaterial?, alpha: Float, translucent: Boolean,
        c: Offset, r: Float, metalPart: Boolean = false,
    ) = with(scope) {
        val k = ink(color)
        val b = path.getBounds()
        if (b.width <= 0f || b.height <= 0f) return@with
        val ow = (if (body) 1.1f else 0.8f) * d
        val a = alpha * if (translucent) 0.55f else 1f
        when (art) {
            BuddyArt.CHROME -> {
                if (body) drawPath(path, rim.copy(alpha = 0.22f), style = Stroke(7f * d))
                val ramp = metal?.ramp ?: tintRamp(k, metalPart || body)
                val roll = 0.08f * sin(t * 0.6f) + tilt.y * 0.12f
                drawPath(
                    path,
                    Brush.linearGradient(
                        *ramp.toTypedArray(),
                        start = Offset(b.center.x - b.width * (0.2f + tilt.x * 0.2f), b.top + b.height * roll),
                        end = Offset(b.center.x + b.width * (0.2f + tilt.x * 0.2f), b.bottom + b.height * roll),
                        tileMode = TileMode.Mirror,
                    ),
                    alpha = a,
                )
                if (body) {
                    drawOval(
                        radialBrush(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0f)), center = Offset(c.x - r * 0.42f, c.y - r * 0.55f), radius = r * 0.55f),
                        topLeft = Offset(c.x - r * 0.85f, c.y - r * 1.0f), size = Size(r * 0.85f, r * 0.9f), alpha = alpha,
                    )
                    drawCircle(Color.White, radius = r * 0.09f, center = Offset(c.x - r * 0.5f, c.y - r * 0.62f), alpha = alpha)
                    drawArc(
                        rim.copy(alpha = 0.75f), startAngle = 25f, sweepAngle = 130f, useCenter = false,
                        topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f), size = Size(r * 1.72f, r * 1.72f),
                        style = Stroke(1.6f * d, cap = StrokeCap.Round), alpha = alpha,
                    )
                } else {
                    clipPath(path) {
                        drawOval(Color.White.copy(alpha = 0.45f), topLeft = Offset(b.left + b.width * 0.12f, b.top + b.height * 0.1f), size = Size(b.width * 0.4f, b.height * 0.3f))
                    }
                }
                drawPath(path, darken(k, 0.6f).copy(alpha = 0.55f), style = Stroke(ow))
            }
            BuddyArt.FLAT -> {
                drawPath(path, k, alpha = a)
                if (body) {
                    clipPath(path) { drawOval(Color.Black.copy(alpha = 0.14f), topLeft = Offset(c.x - r * 0.2f, c.y - r * 0.2f), size = Size(r * 2.4f, r * 2.4f)) }
                    drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(c.x - r * 0.7f, c.y - r * 0.85f), size = Size(r * 0.45f, r * 0.3f), alpha = alpha)
                }
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.2f else 1.4f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.PIXEL -> {
                drawPath(path, k, alpha = a)
                if (body) clipPath(path) {
                    val cell = 3.2f * d
                    val dark = Path()
                    val light = Path()
                    var y = b.top
                    var row = 0
                    while (y < b.bottom) {
                        var x = b.left
                        var col = 0
                        while (x < b.right) {
                            val shade = ((x - b.left) / b.width + (y - b.top) / b.height) / 2f
                            if ((row + col) % 2 == 0 && shade > 0.62f) dark.addRect(Rect(x, y, x + cell, y + cell))
                            if ((row + col) % 2 == 0 && shade < 0.22f) light.addRect(Rect(x, y, x + cell, y + cell))
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                    drawPath(dark, Color.Black.copy(alpha = 0.22f))
                    drawPath(light, Color.White.copy(alpha = 0.35f))
                }
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.6f else 1.6f) * d, join = StrokeJoin.Miter))
            }
            BuddyArt.NEON -> {
                val glow = if (k.luminance() < 0.08f) rim else k
                drawPath(path, glow.copy(alpha = 0.08f * alpha))
                val w = if (body) 1f else 0.6f
                drawPath(path, glow, alpha = 0.12f * alpha, style = Stroke(10f * d * w))
                drawPath(path, glow, alpha = 0.3f * alpha, style = Stroke(5f * d * w))
                drawPath(path, glow, alpha = alpha, style = Stroke(2f * d * w.coerceAtLeast(0.75f)))
                drawPath(path, Color.White, alpha = 0.8f * alpha, style = Stroke(0.8f * d))
            }
            BuddyArt.SKETCH -> {
                if (body) {
                    drawPath(path, Color.Black.copy(alpha = 0.18f * alpha), style = Stroke(9f * d, join = StrokeJoin.Round))
                    drawPath(path, Color.White, alpha = alpha, style = Stroke(7f * d, join = StrokeJoin.Round))
                }
                drawPath(path, lerp(k, Color.White, 0.08f), alpha = a)
                clipPath(path) {
                    scratch.reset()
                    var q = -b.height
                    while (q < b.width) {
                        scratch.moveTo(b.left + q, b.bottom)
                        scratch.lineTo(b.left + q + b.height * 0.6f, b.top)
                        q += 4f * d
                    }
                    drawPath(scratch, darken(k, 0.25f).copy(alpha = 0.3f), style = Stroke(0.8f * d))
                }
                // A boiling outline: redrawn a little differently a few times a second.
                val tick = (t * 6f).toInt()
                for (pass in 0 until 2) {
                    val jx = hash(tick * 31 + pass * 7) - 0.5f
                    val jy = hash(tick * 17 + pass * 13) - 0.5f
                    translate(jx * 1.6f * d, jy * 1.6f * d) { drawPath(path, Color(0xFF242424), alpha = alpha, style = Stroke(1.3f * d, join = StrokeJoin.Round)) }
                }
            }
            BuddyArt.CLAY -> {
                drawPath(path, radialBrush(listOf(lighten(k, 0.35f), k, darken(k, 0.35f)), center = Offset(b.left + b.width * 0.3f, b.top + b.height * 0.25f), radius = b.maxDimension * 1.1f), alpha = a)
                if (body) for (i in 0 until 3) {
                    val p = Offset(c.x + r * (0.35f - i * 0.3f), c.y + r * (0.5f - (i % 2) * 0.25f))
                    drawCircle(darken(k, 0.18f), radius = r * 0.12f, center = p, alpha = 0.35f * alpha, style = Stroke(0.8f * d))
                }
                drawPath(path, darken(k, 0.4f), alpha = 0.4f * alpha, style = Stroke(1f * d))
            }
            BuddyArt.HOLO -> {
                val shift = (t * 0.4f % 1f) * b.height + tilt.x * b.width
                drawPath(
                    path,
                    Brush.linearGradient(
                        listOf(Color(0xFF7DF9FF), Color(0xFFB04DFF), Color(0xFFFF6EC7), lerp(k, Color(0xFF7DF9FF), 0.4f), Color(0xFF7DF9FF)),
                        start = Offset(b.left, b.top - b.height + shift), end = Offset(b.right, b.bottom + shift), tileMode = TileMode.Repeated,
                    ),
                    alpha = (0.55f + 0.1f * sin(t * 13f)) * alpha,
                )
                clipPath(path) {
                    scratch.reset()
                    var y = b.top + (t * 20f * d) % (3f * d)
                    while (y < b.bottom) {
                        scratch.moveTo(b.left, y)
                        scratch.lineTo(b.right, y)
                        y += 3f * d
                    }
                    drawPath(scratch, Color.White.copy(alpha = 0.18f), style = Stroke(0.8f * d))
                }
                drawPath(path, Color(0xFF7DF9FF), alpha = alpha, style = Stroke((if (body) 1.4f else 1f) * d))
            }
            BuddyArt.INFLATED -> {
                // Puffed: a fat round stroke rounds every corner, then a soft balloon shine.
                drawPath(path, darken(k, 0.12f), alpha = a, style = Stroke((if (body) 4f else 2.4f) * d, join = StrokeJoin.Round))
                drawPath(path, radialBrush(listOf(lighten(k, 0.6f), k, darken(k, 0.18f)), center = Offset(b.left + b.width * 0.32f, b.top + b.height * 0.28f), radius = b.maxDimension * 0.85f), alpha = a)
                drawOval(Color.White.copy(alpha = 0.7f * alpha), topLeft = Offset(b.left + b.width * 0.16f, b.top + b.height * 0.12f), size = Size(b.width * 0.32f, b.height * 0.2f))
                drawCircle(Color.White, radius = b.minDimension * 0.05f, center = Offset(b.left + b.width * 0.66f, b.top + b.height * 0.2f), alpha = 0.8f * alpha)
            }
            BuddyArt.FELT -> {
                drawPath(path, k, alpha = a)
                clipPath(path) {
                    val dots = Path()
                    val lights = Path()
                    val n = (b.width * b.height / (d * d * 7f)).toInt().coerceIn(6, 160)
                    for (i in 0 until n) {
                        val p = Offset(b.left + hash(i * 3 + 1) * b.width, b.top + hash(i * 7 + 2) * b.height)
                        val rr = (0.35f + hash(i * 11) * 0.45f) * d
                        if (i % 2 == 0) dots.addOval(Rect(p, rr)) else lights.addOval(Rect(p, rr))
                    }
                    drawPath(dots, darken(k, 0.2f).copy(alpha = 0.45f))
                    drawPath(lights, lighten(k, 0.3f).copy(alpha = 0.45f))
                }
                drawPath(path, darken(k, 0.3f), alpha = alpha, style = Stroke(1.6f * d))
                drawPath(path, lighten(k, 0.45f), alpha = alpha, style = Stroke(0.8f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * d, 1.6f * d))))
            }
            BuddyArt.CROCHET -> {
                drawPath(path, k, alpha = a)
                clipPath(path) {
                    scratch.reset()
                    val step = 2.8f * d
                    var y = b.top
                    var row = 0
                    while (y < b.bottom + step) {
                        var x = b.left + if (row % 2 == 0) 0f else step / 2f
                        while (x < b.right + step) {
                            scratch.moveTo(x - step * 0.4f, y - step * 0.3f)
                            scratch.lineTo(x, y + step * 0.3f)
                            scratch.lineTo(x + step * 0.4f, y - step * 0.3f)
                            x += step
                        }
                        y += step * 0.8f
                        row++
                    }
                    drawPath(scratch, darken(k, 0.22f).copy(alpha = 0.7f), style = Stroke(0.7f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                drawPath(path, darken(k, 0.35f), alpha = alpha, style = Stroke(1.3f * d))
            }
            BuddyArt.RUBBER_HOSE -> {
                drawPath(path, k, alpha = a)
                if (body) drawOval(Color.White, topLeft = Offset(b.left + b.width * 0.2f, b.top + b.height * 0.15f), size = Size(b.width * 0.16f, b.height * 0.12f), alpha = alpha)
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.4f else 1.6f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.CHIBI -> {
                drawPath(path, Brush.verticalGradient(listOf(lighten(k, 0.3f), k), startY = b.top, endY = b.bottom), alpha = a)
                drawOval(Color.White.copy(alpha = 0.5f * alpha), topLeft = Offset(b.left + b.width * 0.18f, b.top + b.height * 0.12f), size = Size(b.width * 0.22f, b.height * 0.12f))
                drawPath(path, darken(k, 0.45f), alpha = alpha, style = Stroke(1.5f * d, join = StrokeJoin.Round))
            }
            BuddyArt.LOW_POLY -> {
                clipPath(path) {
                    val cell = 7f * d
                    var y = b.top
                    var row = 0
                    while (y < b.bottom) {
                        var x = b.left
                        var col = 0
                        while (x < b.right) {
                            for (tri in 0 until 2) {
                                val g = ((x - b.left) / b.width + (y - b.top) / b.height) / 2f
                                val v = (0.75f - g * 0.6f + (hash(row * 97 + col * 13 + tri) - 0.5f) * 0.35f).coerceIn(0f, 1f)
                                scratch.reset()
                                if (tri == 0) {
                                    scratch.moveTo(x, y); scratch.lineTo(x + cell, y); scratch.lineTo(x, y + cell)
                                } else {
                                    scratch.moveTo(x + cell, y); scratch.lineTo(x + cell, y + cell); scratch.lineTo(x, y + cell)
                                }
                                scratch.close()
                                drawPath(scratch, lerp(darken(k, 0.35f), lighten(k, 0.35f), v), alpha = a)
                            }
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                }
                drawPath(path, darken(k, 0.4f), alpha = alpha, style = Stroke(0.8f * d))
            }
            BuddyArt.GUMMY -> {
                drawPath(path, k, alpha = 0.55f * alpha)
                clipPath(path) {
                    drawPath(path, k, alpha = 0.9f * alpha, style = Stroke(3.5f * d))
                    drawOval(radialBrush(listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent), center = Offset(b.center.x, b.bottom), radius = b.width * 0.6f), topLeft = Offset(b.left, b.center.y), size = Size(b.width, b.height / 2f))
                }
                drawOval(Color.White.copy(alpha = 0.55f * alpha), topLeft = Offset(b.left + b.width * 0.2f, b.top + b.height * 0.12f), size = Size(b.width * 0.26f, b.height * 0.16f))
                drawCircle(Color.White, radius = b.minDimension * 0.04f, center = Offset(b.left + b.width * 0.7f, b.top + b.height * 0.28f), alpha = 0.9f * alpha)
                drawPath(path, darken(k, 0.25f), alpha = 0.6f * alpha, style = Stroke(1f * d))
            }
            BuddyArt.GRAFFITI -> {
                drawPath(path, Brush.linearGradient(listOf(k, hueShift(k, 45f), lighten(k, 0.35f), hueShift(k, -40f)), start = b.topLeft, end = b.bottomRight), alpha = a)
                clipPath(path) {
                    val dots = Path()
                    val n = (b.width * b.height / (d * d * 10f)).toInt().coerceIn(6, 120)
                    for (i in 0 until n) dots.addOval(Rect(Offset(b.left + hash(i * 5 + 3) * b.width, b.top + hash(i * 9 + 4) * b.height), (0.3f + hash(i) * 0.5f) * d))
                    drawPath(dots, darken(k, 0.35f).copy(alpha = 0.6f))
                }
                if (body) {
                    for (i in 0 until 3) {
                        val x = b.left + b.width * (0.25f + i * 0.27f)
                        val len = (3f + 4f * hash(i * 41) + 1.5f * sin(t * 0.7f + i)) * d
                        drawRoundRect(k, topLeft = Offset(x - 1.2f * d, b.bottom - 2f * d), size = Size(2.4f * d, len), cornerRadius = CornerRadius(1.2f * d), alpha = alpha)
                        drawCircle(k, radius = 1.7f * d, center = Offset(x, b.bottom - 2f * d + len), alpha = alpha)
                    }
                }
                translate(-0.8f * d, -0.8f * d) { drawPath(path, Color.White, alpha = 0.6f * alpha, style = Stroke(0.8f * d)) }
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.4f else 1.6f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.ORIGAMI -> {
                clipPath(path) {
                    drawRect(k, topLeft = b.topLeft, size = b.size, alpha = a)
                    val mid = Offset(b.center.x + b.width * 0.08f, b.center.y + b.height * 0.05f)
                    tri(b.topLeft, mid, b.bottomLeft, darken(k, 0.18f), a)
                    tri(b.topRight, mid, b.bottomRight, lighten(k, 0.12f), a)
                    tri(b.topLeft, b.topRight, mid, lighten(k, 0.25f), a)
                    scratch.reset()
                    scratch.moveTo(b.left, b.top); scratch.lineTo(mid.x, mid.y); scratch.lineTo(b.right, b.top)
                    scratch.moveTo(b.left, b.bottom); scratch.lineTo(mid.x, mid.y); scratch.lineTo(b.right, b.bottom)
                    drawPath(scratch, lighten(k, 0.55f).copy(alpha = 0.7f), style = Stroke(0.7f * d))
                }
                drawPath(path, darken(k, 0.35f), alpha = alpha, style = Stroke(1f * d, join = StrokeJoin.Miter))
            }
            BuddyArt.ASCII -> {
                drawPath(path, Color.Black.copy(alpha = 0.82f * alpha))
                clipPath(path) {
                    val cell = 4.4f * d
                    val lum = color.luminance()
                    paint.textSize = cell * 1.25f
                    paint.color = Terminal.copy(alpha = 0.92f * alpha).toArgb()
                    val tick = (t * 2f).toInt()
                    var y = b.top + cell
                    var row = 0
                    while (y < b.bottom + cell) {
                        var x = b.left
                        var col = 0
                        while (x < b.right) {
                            val idx = (lum * 6f + hash(row * 31 + col * 7 + (if (hash(row * 5 + col) > 0.92f) tick else 0)) * 3f).toInt().coerceIn(1, Ramp.length - 1)
                            drawContext.canvas.nativeCanvas.drawText(Ramp, idx, idx + 1, x, y, paint)
                            x += cell * 0.8f
                            col++
                        }
                        y += cell
                        row++
                    }
                }
                drawPath(path, Terminal.copy(alpha = 0.45f * alpha), style = Stroke(0.8f * d))
            }
            BuddyArt.STAINED_GLASS -> {
                drawPath(path, radialBrush(listOf(lighten(k, 0.55f), k, darken(k, 0.25f)), center = b.center, radius = b.maxDimension * 0.7f), alpha = 0.9f * alpha)
                clipPath(path) {
                    scratch.reset()
                    for (i in 0 until 4) {
                        val y0 = b.top + b.height * hash(i * 13 + 1)
                        val y1 = b.top + b.height * hash(i * 19 + 5)
                        if (i % 2 == 0) { scratch.moveTo(b.left, y0); scratch.lineTo(b.right, y1) } else {
                            val x0 = b.left + b.width * hash(i * 23 + 3)
                            val x1 = b.left + b.width * hash(i * 29 + 7)
                            scratch.moveTo(x0, b.top); scratch.lineTo(x1, b.bottom)
                        }
                    }
                    drawPath(scratch, Ink, style = Stroke(1.3f * d))
                    drawCircle(Color.White.copy(alpha = 0.35f), radius = b.minDimension * 0.08f, center = Offset(b.left + b.width * 0.3f, b.top + b.height * 0.25f))
                }
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.4f else 1.6f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.TATTOO -> {
                drawPath(path, k, alpha = a)
                clipPath(path) {
                    clipRect(b.center.x, b.center.y - b.height * 0.1f, b.right, b.bottom) {
                        scratch.reset()
                        var q = 0f
                        while (q < b.width + b.height) {
                            scratch.moveTo(b.left + q, b.bottom)
                            scratch.lineTo(b.left + q + b.height, b.top)
                            q += 2.6f * d
                        }
                        drawPath(scratch, Ink.copy(alpha = 0.7f), style = Stroke(0.8f * d))
                    }
                }
                drawArc(Color.White, 200f, 50f, false, topLeft = Offset(b.left + b.width * 0.15f, b.top + b.height * 0.12f), size = Size(b.width * 0.5f, b.height * 0.5f), style = Stroke(1.2f * d, cap = StrokeCap.Round), alpha = alpha)
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2.6f else 1.8f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.HALFTONE -> {
                drawPath(path, k, alpha = a)
                clipPath(path) {
                    val cell = 3.2f * d
                    val dots = Path()
                    var y = b.top
                    var row = 0
                    while (y < b.bottom + cell) {
                        var x = b.left + if (row % 2 == 0) 0f else cell / 2f
                        while (x < b.right + cell) {
                            val f = ((x - b.left) / b.width + (y - b.top) / b.height) / 2f
                            if (f > 0.35f) dots.addOval(Rect(Offset(x, y), cell * 0.5f * ((f - 0.35f) * 1.6f).coerceIn(0.12f, 0.95f)))
                            x += cell
                        }
                        y += cell
                        row++
                    }
                    drawPath(dots, darken(k, 0.5f).copy(alpha = 0.75f))
                }
                drawPath(path, Ink, alpha = alpha, style = Stroke((if (body) 2f else 1.4f) * d, join = StrokeJoin.Round))
            }
            BuddyArt.SHADOW -> {
                drawPath(path, Shadow, alpha = alpha)
                if (body) drawPath(path, rim, alpha = 0.35f * alpha, style = Stroke(1f * d))
            }
        }
    }

    private fun DrawScope.tri(a: Offset, b: Offset, c: Offset, color: Color, alpha: Float) {
        scratch.reset()
        scratch.moveTo(a.x, a.y); scratch.lineTo(b.x, b.y); scratch.lineTo(c.x, c.y); scratch.close()
        drawPath(scratch, color, alpha = alpha)
    }

    /** A stroked line [width] pixels wide. */
    fun line(a: Offset, b: Offset, color: Color, width: Float, alpha: Float = 1f) = with(scope) {
        when (art) {
            BuddyArt.NEON -> {
                val k = ink(color).let { if (it.luminance() < 0.08f) rim else it }
                drawLine(k, a, b, strokeWidth = width * 3f, cap = StrokeCap.Round, alpha = 0.25f * alpha)
                drawLine(k, a, b, strokeWidth = width, cap = StrokeCap.Round, alpha = alpha)
            }
            else -> drawLine(lineInk(color), a, b, strokeWidth = width, cap = StrokeCap.Round, alpha = alpha)
        }
    }

    /** A stroked path [width] pixels wide. */
    fun stroke(path: Path, color: Color, width: Float, alpha: Float = 1f) = with(scope) {
        when (art) {
            BuddyArt.NEON -> {
                val k = ink(color).let { if (it.luminance() < 0.08f) rim else it }
                drawPath(path, k, alpha = 0.25f * alpha, style = Stroke(width * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, k, alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            else -> drawPath(path, lineInk(color), alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    private fun lineInk(color: Color) = when (art) {
        BuddyArt.TATTOO, BuddyArt.RUBBER_HOSE -> if (color.luminance() > 0.6f) Color.White else Ink
        else -> ink(color)
    }

    /** Something that gives off light: an LED, a spark, a flame tip. Silhouettes hide it. */
    fun light(c: Offset, radius: Float, color: Color, alpha: Float = 1f) = with(scope) {
        when (art) {
            BuddyArt.SHADOW -> Unit
            BuddyArt.ASCII -> text("*", c, radius * 3f, Terminal, alpha)
            BuddyArt.RUBBER_HOSE -> {
                drawCircle(Color.White, radius, c, alpha = alpha)
                drawCircle(Ink, radius, c, alpha = alpha, style = Stroke(0.8f * d))
            }
            else -> {
                val k = if (shiny) hueShift(color, (t * 50f) % 360f) else color
                drawCircle(radialBrush(listOf(k.copy(alpha = 0.55f * alpha), Color.Transparent), center = c, radius = radius * 2.6f), radius = radius * 2.6f, center = c)
                drawCircle(lerp(k, Color.White, 0.45f), radius, c, alpha = alpha)
            }
        }
    }

    /** Short text centered on [at], [size] pixels tall: a pager's count, a sign. */
    fun text(s: String, at: Offset, size: Float, color: Color, alpha: Float = 1f) = with(scope) {
        if (art == BuddyArt.SHADOW) return@with
        label.textSize = size
        label.color = ink(color).copy(alpha = alpha).toArgb()
        label.typeface = if (art == BuddyArt.ASCII || art == BuddyArt.PIXEL) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
        drawContext.canvas.nativeCanvas.drawText(s, at.x, at.y + size * 0.36f, label)
    }

    companion object {
        val Ink = Color(0xFF15161A)
        val Shadow = Color(0xFF07070B)
        val Terminal = Color(0xFF39FF6A)
        private const val Ramp = " .:-=+*#%@"
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE; isFakeBoldText = true }
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    }
}

internal fun lighten(c: Color, f: Float) = Color(c.red + (1f - c.red) * f, c.green + (1f - c.green) * f, c.blue + (1f - c.blue) * f, c.alpha)
internal fun darken(c: Color, f: Float) = Color(c.red * (1f - f), c.green * (1f - f), c.blue * (1f - f), c.alpha)

/** A cheap, stable 0..1 hash so textures don't shimmer frame to frame. */
internal fun hash(i: Int): Float {
    var x = i * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65535f
}

/** A chrome ramp tinted to [k], for parts and buddies that aren't one of the icon materials. */
private fun tintRamp(k: Color, strong: Boolean): List<Pair<Float, Color>> = if (strong) listOf(
    0f to lighten(k, 0.78f), 0.3f to lighten(k, 0.15f), 0.52f to darken(k, 0.4f), 0.72f to lighten(k, 0.5f), 1f to darken(k, 0.55f),
) else listOf(0f to lighten(k, 0.45f), 0.55f to k, 1f to darken(k, 0.35f))

private fun hsv(c: Color): FloatArray {
    val out = FloatArray(3)
    android.graphics.Color.RGBToHSV((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt(), out)
    return out
}

internal fun hueShift(c: Color, deg: Float): Color {
    val h = hsv(c)
    if (h[1] < 0.08f) return hsv((deg) % 360f, 0.45f, h[2].coerceAtLeast(0.6f), c.alpha)
    return hsv((h[0] + deg) % 360f, h[1], h[2], c.alpha)
}

private fun desaturate(c: Color, f: Float): Color {
    val g = c.luminance()
    return lerp(c, Color(g, g, g, c.alpha), f)
}

/** Spray-can colors: greys become hot cyan or magenta, everything else gets louder. */
private fun spray(c: Color): Color {
    val h = hsv(c)
    if (h[1] < 0.15f) return if (h[2] > 0.5f) Color(0xFF22E3F5) else Color(0xFFE5249B)
    return hsv(h[0], (h[1] * 1.5f).coerceAtMost(1f), h[2].coerceAtLeast(0.7f), c.alpha)
}

private fun saturate(c: Color): Color {
    val h = hsv(c)
    return hsv(h[0], (h[1] * 1.3f).coerceAtMost(1f), h[2].coerceAtLeast(0.55f), c.alpha)
}

/** Old-school flash colors: red, green, yellow, teal, black and skin. */
private fun tattoo(c: Color): Color {
    val h = hsv(c)
    if (h[2] < 0.25f) return Pen.Ink
    if (h[1] < 0.18f) return if (h[2] > 0.6f) Color(0xFFF7F1E1) else Color(0xFF6B6B6B)
    return when (h[0]) {
        in 0f..18f, in 330f..360f -> Color(0xFFC8102E)
        in 18f..45f -> Color(0xFFF3A65A)
        in 45f..70f -> Color(0xFFF2C12E)
        in 70f..165f -> Color(0xFF1E8C45)
        in 165f..250f -> Color(0xFF00848F)
        else -> Color(0xFF7A2E8C)
    }
}
