package com.aether.launcher.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppKind
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconShape
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalShine
import com.aether.launcher.ui.theme.MaterialFill
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import com.aether.launcher.ui.theme.hsv

/** The app drawn in the current material, filling its parent. Animates from the shared clock. */
@Composable
fun ChromeTile(app: AppInfo, material: ChromeMaterial, phase: Float, modifier: Modifier = Modifier) {
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val look = LocalIconLook.current
    val shine = if (look.useShine) LocalShine.current[app.key] ?: 0f else 0f
    val seed = remember(app.key) { app.key.hashCode() }
    Spacer(
        modifier.drawBehind {
            val t = time.value
            val tl = tilt.value
            drawChromeTile(app, material, t, tl, phase, glow = look.glow, living = look.living, shape = look.shape, fx = look.fx, shine = shine)
            if (look.sparkles) drawSparkles(seed, t, phase, material, app.accent)
            if (look.drips) drawDrips(seed, t, material)
        },
    )
}

/** Rim color for an app in [material]; Holo cycles the hue over time. */
fun rimColor(material: ChromeMaterial, accent: Color, t: Float, phase: Float): Color {
    if (material.iridescent) {
        val hue = ((t * 40f + phase * 50f) % 360f + 360f) % 360f
        return hsv(hue, 0.55f, 1f)
    }
    return material.rim ?: accent
}

/** Linear chrome brush over [height] px whose horizon band rolls with time and tilt. */
fun chromeBrush(material: ChromeMaterial, width: Float, height: Float, t: Float, tilt: Offset, phase: Float): Brush {
    val roll = 0.09f * sin(t * 0.55f + phase) + tilt.y * 0.12f
    val skew = 0.18f + tilt.x * 0.25f
    return Brush.linearGradient(
        *material.ramp.toTypedArray(),
        start = Offset(width * (0.5f - skew), height * roll),
        end = Offset(width * (0.5f + skew), height * (1f + roll)),
        tileMode = TileMode.Mirror,
    )
}

fun DrawScope.drawChromeTile(
    app: AppInfo,
    material: ChromeMaterial,
    t: Float,
    tilt: Offset,
    phase: Float,
    glow: Boolean,
    living: Boolean = false,
    shape: IconShape = IconShape.SQUIRCLE,
    fx: Set<IconFx> = emptySet(),
    /** Use-shine: above 0 a well-loved app glints, below 0 a forgotten one dulls. */
    shine: Float = 0f,
) {
    val w = size.width
    val h = size.height
    val seed = app.key.hashCode()
    val path = tilePath(shape, w, h, t)
    val rim = rimColor(material, app.accent, t, phase)
    val pulse = 0.75f + 0.25f * sin(t * 1.9f + phase)

    if (fx.isNotEmpty()) drawIconFxBehind(fx, path, seed, t, rim, material)

    // Neon bloom: soft strokes stacked outward from the edge, or a soft aura with no tile.
    if (glow) {
        if (path != null) {
            val widths = floatArrayOf(16f, 9f, 4.5f)
            val alphas = floatArrayOf(0.07f, 0.15f, 0.32f)
            for (i in widths.indices) drawPath(path, rim, style = Stroke(width = widths[i].dp.toPx()), alpha = alphas[i] * pulse)
        } else {
            drawCircle(
                radialBrush(listOf(rim.copy(alpha = 0.32f * pulse), Color.Transparent), center = center, radius = w * 0.62f),
                radius = w * 0.62f,
            )
        }
    }

    // Dark glass tile with a faint top sheen.
    if (path != null) {
        drawPath(path, Brush.verticalGradient(listOf(material.tileTop, material.tileBottom)))
        if (material.fill == MaterialFill.CARBON) drawCarbonWeave(path)
        drawPath(path, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), endY = h * 0.5f))
    }

    val glyph = app.glyph
    // Living icons: an animation of what the app does replaces its glyph.
    var scene = false
    if (living && app.kind != AppKind.OTHER) {
        // Kept inside the tile, so a dropping pin or a floating heart never spills out.
        val clip = path ?: Path().apply { addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(w * 0.27f))) }
        clipPath(clip) {
            inset(w * 0.16f) { scene = drawAppScene(app.kind, t + phase, material, rim) }
        }
    }
    // With no tile the glyph floats a little larger.
    val grow = if (path == null) -w * 0.1f else 0f
    if (!scene && glyph != null) {
        inset(grow) {
            val gw = size.width
            val gh = size.height
            val dstSize = IntSize(gw.roundSafe(), gh.roundSafe())
            if (material.fill != MaterialFill.LASER) {
                // Drop shadow gives the metal some thickness.
                drawImage(
                    glyph,
                    dstOffset = IntOffset(0, (if (path == null) 3f else 1.5f).dp.toPx().roundSafe()),
                    dstSize = dstSize,
                    colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.6f)),
                    filterQuality = FilterQuality.Medium,
                )
            }
            // Pour the material into the glyph: draw the mask, then the fill through it.
            drawIntoCanvas { it.saveLayer(Rect(-gw * 0.1f, -gh * 0.1f, gw * 1.1f, gh * 1.1f), Paint()) }
            drawGlyphFill(glyph, material, rim, t, tilt, phase, seed)
            drawIntoCanvas { it.restore() }
        }
    } else if (!scene) {
        // No separable glyph: frame the real icon inside the tile.
        val inset = w * 0.17f + grow
        drawImage(
            app.icon,
            dstOffset = IntOffset(inset.roundSafe(), inset.roundSafe()),
            dstSize = IntSize((w - inset * 2).roundSafe(), (h - inset * 2).roundSafe()),
            filterQuality = FilterQuality.Medium,
        )
    }

    // Neon tube: colored line with a hot white core.
    if (path != null) {
        drawPath(path, rim, style = Stroke(width = 1.8.dp.toPx()), alpha = 0.9f * pulse + 0.1f)
        drawPath(path, Color.White, style = Stroke(width = 0.6.dp.toPx()), alpha = 0.45f * pulse)
    }
    drawShine(path, shine, t, seed)
    if (fx.isNotEmpty()) drawIconFxFront(fx, path, seed, t, rim, app.accent)
}

/** Y2K four-point stars twinkling around the tile corners. */
fun DrawScope.drawSparkles(seed: Int, t: Float, phase: Float, material: ChromeMaterial, accent: Color) {
    val w = size.width
    val h = size.height
    val spots = arrayOf(Offset(-0.06f, 0.1f), Offset(1.05f, 0.02f), Offset(0.98f, 0.96f))
    val tint = material.rim ?: accent
    for (i in spots.indices) {
        if ((seed shr i) and 3 == 0) continue // not every icon gets every star
        val k = sin(t * (1.3f + i * 0.4f) + i * 2.1f + phase).coerceAtLeast(0f).pow(3)
        if (k < 0.02f) continue
        val c = Offset(spots[i].x * w, spots[i].y * h)
        val r = (3f + 3.5f * k) * density
        drawCircle(tint, radius = r * 1.6f, center = c, alpha = 0.25f * k)
        drawPath(sparklePath(c, r), Color.White, alpha = k)
    }
}

internal fun sparklePath(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r)
    cubicTo(c.x + r * 0.12f, c.y - r * 0.12f, c.x + r * 0.12f, c.y - r * 0.12f, c.x + r, c.y)
    cubicTo(c.x + r * 0.12f, c.y + r * 0.12f, c.x + r * 0.12f, c.y + r * 0.12f, c.x, c.y + r)
    cubicTo(c.x - r * 0.12f, c.y + r * 0.12f, c.x - r * 0.12f, c.y + r * 0.12f, c.x - r, c.y)
    cubicTo(c.x - r * 0.12f, c.y - r * 0.12f, c.x - r * 0.12f, c.y - r * 0.12f, c.x, c.y - r)
    close()
}

/**
 * Liquid metal melting off the bottom edge. Each drip slowly stretches and swells, lets go of
 * a droplet that falls and fades, snaps back, and starts again. Position, timing and whether
 * an icon drips at all come from [seed], so every icon drips differently but consistently.
 */
fun DrawScope.drawDrips(seed: Int, t: Float, material: ChromeMaterial) {
    val count = when (abs(seed) % 5) {
        0 -> 0
        1 -> 2
        else -> 1
    }
    for (i in 0 until count) {
        val s = abs(seed * (i + 7) * 2654435761L.toInt())
        val x0 = size.width * (0.3f + 0.4f * ((s % 1000) / 1000f))
        val period = 5f + 3f * ((s / 1000 % 1000) / 1000f)
        val offset = (s % 977) / 977f * period
        val cycle = ((t + offset) % period) / period
        val scale = if (i == 0) 1f else 0.7f
        drawDrip(x0, cycle, scale, material)
    }
}

private fun DrawScope.drawDrip(x0: Float, cycle: Float, scale: Float, material: ChromeMaterial) {
    val d = density * scale
    val top = size.height - 2f * density
    val minLen = 4f * d
    val maxLen = 24f * d
    val grow = 0.78f
    val length: Float
    val bulb: Float
    if (cycle < grow) {
        val k = (cycle / grow).pow(2.2f)
        length = minLen + (maxLen - minLen) * k
        bulb = (2.2f + 1.6f * k) * d
    } else {
        val k = (cycle - grow) / (1f - grow)
        length = maxLen - (maxLen - minLen) * (1f - (1f - k).pow(3))
        bulb = 2.2f * d
        // The droplet that just let go.
        val fall = 0.5f * 2600f * density * (k * 0.55f).pow(2)
        val dropY = top + maxLen + fall
        val dropR = 3.6f * d
        val shade = dripBrush(material, x0, dropR)
        drawCircle(shade, radius = dropR, center = Offset(x0, dropY), alpha = 1f - k)
        drawPath(
            Path().apply {
                moveTo(x0 - dropR * 0.8f, dropY - dropR * 0.5f)
                quadraticTo(x0, dropY - dropR * 2.6f, x0 + dropR * 0.8f, dropY - dropR * 0.5f)
                close()
            },
            shade,
            alpha = 1f - k,
        )
        drawCircle(Color.White, radius = dropR * 0.3f, center = Offset(x0 - dropR * 0.3f, dropY - dropR * 0.3f), alpha = 0.9f * (1f - k))
    }

    val neckTop = 6.5f * d
    val neck = 2.1f * d
    val tipY = top + length
    val path = Path().apply {
        moveTo(x0 - neckTop, top)
        cubicTo(x0 - neckTop * 0.35f, top, x0 - neck, top + length * 0.35f, x0 - neck, tipY - bulb)
        arcTo(Rect(Offset(x0, tipY), bulb), 180f, -180f, false)
        lineTo(x0 + neck, tipY - bulb)
        cubicTo(x0 + neck, top + length * 0.35f, x0 + neckTop * 0.35f, top, x0 + neckTop, top)
        close()
    }
    drawPath(path, dripBrush(material, x0, neckTop))
    // Specular streak down the drip.
    drawLine(
        Color.White.copy(alpha = 0.75f),
        start = Offset(x0 - neck * 0.35f, top + 2f * d),
        end = Offset(x0 - neck * 0.35f, tipY - bulb * 0.4f),
        strokeWidth = 0.9f * d,
    )
    drawCircle(Color.White, radius = bulb * 0.32f, center = Offset(x0 - bulb * 0.35f, tipY - bulb * 0.2f), alpha = 0.9f)
}

/** Cylindrical shading across a drip: shadow, bright highlight, body, shadow. */
private fun dripBrush(material: ChromeMaterial, x: Float, halfWidth: Float) = Brush.horizontalGradient(
    0f to material.dark,
    0.3f to material.light,
    0.6f to material.mid,
    1f to material.dark,
    startX = x - halfWidth,
    endX = x + halfWidth,
)

/** Static preview swatch of a material, for the settings chips. */
fun DrawScope.drawMaterialSwatch(material: ChromeMaterial) {
    val fill = when (material.fill) {
        MaterialFill.RGB -> Brush.sweepGradient(List(7) { hsv((it * 60f) % 360f, 0.85f, 1f) })
        MaterialFill.GALAXY -> radialBrush(listOf(Color(0xFFFFC2F0), Color(0xFFB04DFF), Color(0xFF0B0626)))
        MaterialFill.PLASMA -> Brush.linearGradient(listOf(Color(0xFF7DF9FF), Color(0xFFB04DFF), Color(0xFFFF3DA8)))
        MaterialFill.LAVA -> radialBrush(listOf(Color(0xFFFFF0A0), Color(0xFFFF8A1A), Color(0xFF3A0802)))
        else -> Brush.verticalGradient(material.ramp.map { it.second })
    }
    drawCircle(fill, radius = size.minDimension / 2f)
    drawCircle(material.rim ?: Color(0xFF5CFFD0), radius = size.minDimension / 2f, style = Stroke(1.2.dp.toPx()))
}
