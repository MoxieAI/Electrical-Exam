package com.aether.launcher.ui.buddy

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import com.aether.launcher.data.Activity
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Sky
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import com.aether.launcher.ui.theme.hsv

/** Which buddy, how it's drawn, and the phone signals some of them show. */
internal data class BuddyLook(
    val species: BuddySpecies = BuddySpecies.DRIP,
    val art: BuddyArt = BuddyArt.CHROME,
    val unread: Int = 0,
    val battery: Int = 100,
    val night: Boolean = false,
    val playing: Boolean = false,
    val sky: Sky? = null,
    val tempC: Float? = null,
    val hour: Int = 12,
    val streak: Int = 0,
    val idleMin: Int = 0,
    /** Evolution stage, 0 (baby) to 3 (legendary). */
    val stage: Int = 1,
    /** The rare rainbow variant. */
    val shiny: Boolean = false,
    val fit: Fit? = null,
    /** What the buddy is doing right now, and how far into it (seconds). */
    val activity: Activity? = null,
    val activityT: Float = 0f,
)

internal val PenInk = Pen.Ink

/** Draws one buddy standing on the bottom edge of this scope, centered. */
internal fun DrawScope.drawBuddy(
    s: BuddyState,
    m0: ChromeMaterial,
    t0: Float,
    tilt: Offset,
    accent: Color,
    napping: Boolean,
    charging: Boolean,
    look: BuddyLook = BuddyLook(),
) {
    val d = density
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val art = look.art
    // Claymation runs at 12 frames a second, like stop motion.
    val t = if (art == BuddyArt.CLAY) floor(t0 * 12f) / 12f else t0
    val spec = specOf(look.species)
    val stageScale = when (look.stage) { 0 -> 0.86f; 1 -> 1f; 2 -> 1.08f; else -> 1.16f }
    val r = 17f * d * stageScale
    val metal = if (look.species == BuddySpecies.DRIP) m0 else spec.metal
    val breathe = if (napping) 0.035f * sin(t * 1.6f) else 0.02f * sin(t * 2.6f)
    val sq = s.squash + breathe
    val wob = if (look.species == BuddySpecies.MERC || look.species == BuddySpecies.GUMMY || art == BuddyArt.GUMMY) 0.04f * sin(t * 5f) else 0f
    val melt = if (spec.melts) s.melt else 0f
    val sx = 1f + sq * 0.55f + melt * 1.05f + wob
    val sy = (1f - sq * 0.6f - melt * 0.74f - wob).coerceAtLeast(0.2f)
    val hover = if (spec.hover > 0f) (spec.hover + 0.12f * sin(t * 2.2f)) * r else 0f
    val mirror = if (spec.mirror && s.facing < 0f) -1f else 1f

    // Ground shadow: smaller and fainter the higher the buddy is.
    val height = (s.ground - s.y).coerceAtLeast(0f) + hover
    val far = 1f / (1f + height / (110f * d))
    val shadowW = r * 2.6f * sx * far
    drawOval(
        radialBrush(listOf(Color.Black.copy(alpha = 0.5f * far), Color.Transparent), center = Offset(cx, h + (s.ground - s.y).coerceAtLeast(0f)), radius = shadowW / 2f),
        topLeft = Offset(cx - shadowW / 2f, h + (s.ground - s.y).coerceAtLeast(0f) - 4f * d),
        size = Size(shadowW, 8f * d),
    )

    val rim = spec.rim ?: if (spec.rainbowRim) hsv((t * 60f) % 360f, 0.6f, 1f) else (metal?.rim ?: accent)
    val pen = Pen(this, art, t, tilt, rim, look.shiny)
    val c = Offset(cx, h - r)
    val sway = sin(t * 1.7f) * r * 0.16f - s.facing * (if (s.mode == Mode.HOP) r * 0.12f else 0f)
    val tip = Offset(cx + sway, h - r * 3.05f)
    val ctx = Ctx(pen, c, r, t, look, s, charging, napping, tip)

    // A jittery coffee after 3pm.
    val jitter = if (look.species == BuddySpecies.BEAN && look.hour >= 15 && !napping) (hash((t * 30f).toInt()) - 0.5f) * 1.6f * d else 0f

    if (art == BuddyArt.HOLO) drawHoloCard(cx, h - hover, r, t, tilt)
    if (look.stage >= 3 && art != BuddyArt.SHADOW) {
        drawCircle(radialBrush(listOf(rim.copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, h - r - hover), radius = r * 2.2f), radius = r * 2.2f, center = Offset(cx, h - r - hover))
    }

    val roll = if (spec.rolls && !s.x.isNaN()) (s.x / r) * 57.3f else 0f
    translate(jitter, -hover) {
        rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
            scale(sx * mirror, sy, pivot = Offset(cx, h)) {
                rotate(roll, pivot = c) {
                    ctx.body = spec.body(ctx)
                    ctx.limbsBehind(spec)
                    spec.behind?.invoke(ctx)
                    pen.body(ctx.body, spec.color, metal, c, r, translucent = spec.translucent)
                    ctx.limbsFront(spec)
                    spec.front?.invoke(ctx)
                    look.activity?.let { drawActivityProp(it, ctx, look.activityT) }
                }
            }
        }

        // The face rides on the squashed body but keeps its own proportions.
        val fo = spec.faceAt?.invoke(ctx) ?: spec.face
        if (!spec.noFace) {
            val faceX = cx + fo.x * mirror * r * sx + s.look * r * 0.22f
            // Eyes follow what it's watching, up and down as well as side to side.
            val faceY = h - (1f - fo.y) * r * sy + s.lookY * r * 0.13f
            val fs = sqrt(sx * sy).coerceIn(0.7f, 1.15f) * spec.faceScale
            val bodyInk = pen.ink(spec.color)
            val ink = when (art) {
                BuddyArt.NEON -> Color(0xFFF4F0FF)
                BuddyArt.SHADOW -> rim
                BuddyArt.ASCII -> Pen.Terminal
                BuddyArt.RUBBER_HOSE, BuddyArt.TATTOO -> PenInk
                else -> spec.ink ?: if (bodyInk.luminance() < 0.3f) Color(0xFFF4F0FF) else PenInk
            }
            rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
                translate(faceX, faceY) {
                    val eyesShut = napping || look.activity == Activity.MEDITATE || look.activity == Activity.SUNBATHE || look.activity == Activity.FAINT
                    drawFace(s, d * fs, r * fs, t, eyesShut, ink, art, spec.lazyBlink)
                    if (look.fit == Fit.SHADES || (look.fit == null && ctx.hot && look.sky != null)) drawShades(r * fs, d * fs, art)
                }
            }
        }
        rotate(s.spin, pivot = Offset(cx, h - r * sy)) {
            scale(sx * mirror, sy, pivot = Offset(cx, h)) {
                spec.over?.invoke(ctx)
                val hat = spec.hatAt?.invoke(ctx) ?: spec.hat
                val weatherFit = when {
                    look.sky == null -> null
                    ctx.raining && look.species != BuddySpecies.NIMBUS -> Fit.UMBRELLA
                    ctx.cold && look.fit == null -> Fit.BEANIE
                    else -> null
                }
                val fit = look.fit?.takeIf { it != Fit.SHADES }
                if (fit != null) ctx.drawFit(fit, hat, fo)
                if (weatherFit != null && weatherFit != fit) ctx.drawFit(weatherFit, hat, fo)
            }
        }

        // Style extras.
        if (art == BuddyArt.CHIBI && !napping) for (i in 0 until 3) {
            val q = ((t * 0.6f + i / 3f) % 1f)
            val a = sin(q * PI.toFloat())
            drawSparkle(Offset(cx + (if (i % 2 == 0) -1f else 1f) * r * (1.2f + 0.3f * i), h - r * (1.6f + q)), 3f * d * a, Color(0xFFFFF2A8), a)
        }
        if (art == BuddyArt.HALFTONE && s.happy > 0f) drawPow(Offset(cx + r * 1.5f, h - r * 2.6f), r * 0.75f, t)
        if (look.stage >= 2 && art != BuddyArt.SHADOW && !napping) {
            val n = if (look.stage >= 3) 4 else 2
            for (i in 0 until n) {
                val a = t * 1.4f + i * 2f * PI.toFloat() / n
                drawSparkle(Offset(cx + cos(a) * r * 1.5f, h - r - sin(a) * r * 0.5f - r * 0.4f), 2.4f * d, rim, 0.85f)
            }
        }
        if (look.shiny && art != BuddyArt.SHADOW) {
            val q = (t * 0.5f) % 1f
            drawSparkle(Offset(cx - r * 1.1f + q * r * 2.2f, h - r * 2.4f), 3.4f * d, hsv((t * 90f) % 360f, 0.5f, 1f), sin(q * PI.toFloat()))
        }
    }

    if (napping) drawZzz(t, Offset(cx + r * 0.8f, h - r * 2.6f * sy - hover), d)
    if (charging && !napping) {
        if (spec.melts) drawChargeDrip(t, Offset(cx, h), r * sx, r * sy, metal ?: m0, d)
        else if (art != BuddyArt.SHADOW) drawBolt(Offset(cx + r * 1.15f, h - r * 1.9f - hover), r * 0.32f, t)
    }
}

private fun Ctx.limbsBehind(spec: Spec) {
    when (spec.skeleton) {
        Skeleton.FLYER -> spec.wings?.let { col ->
            val flap = sin(t * 16f) * 28f
            for (side in listOf(-1f, 1f)) rot(side * flap, side * 0.5f, -0.4f) {
                egg(side * 1.05f, -0.75f, 1.05f, 0.62f, col, alpha = 0.75f)
            }
        }
        Skeleton.CRITTER -> {
            val step = if (walking) sin(t * 14f) * 0.08f else 0f
            for (side in listOf(-1f, 1f)) egg(side * 0.72f, 0.95f - (if (side > 0) step else -step), 0.42f, 0.24f, darken(spec.feet ?: spec.color, 0.3f))
        }
        else -> Unit
    }
}

private fun Ctx.limbsFront(spec: Spec) {
    val feet = spec.feet ?: darken(spec.color, 0.25f)
    val step = if (walking) sin(t * 14f) * 0.12f else 0f
    when (spec.skeleton) {
        Skeleton.BIPED -> {
            for (side in listOf(-1f, 1f)) egg(side * 0.42f, 0.96f - (if (side > 0) step else -step).coerceAtLeast(0f), 0.5f, 0.26f, feet)
            val swing = if (walking) sin(t * 14f) * 0.15f else sin(t * 1.8f) * 0.04f
            for (side in listOf(-1f, 1f)) dot(side * 1.02f, 0.22f + side * swing, 0.2f, spec.color)
        }
        Skeleton.CRITTER -> for (side in listOf(-1f, 1f)) egg(side * 0.35f, 0.96f - (if (side > 0) -step else step).coerceAtLeast(0f), 0.42f, 0.24f, feet)
        Skeleton.OBJECT -> {
            for (side in listOf(-1f, 1f)) {
                val lift = (if (side > 0) step else -step).coerceAtLeast(0f)
                line(side * 0.32f, 0.55f, side * 0.36f, 0.92f - lift, PenInk, 1.8f)
                egg(side * 0.44f, 0.94f - lift, 0.42f, 0.22f, Color(0xFF2B2E35))
            }
            val swing = if (walking) sin(t * 14f) * 0.2f else sin(t * 1.8f) * 0.05f
            for (side in listOf(-1f, 1f)) {
                val bx = side * 0.95f
                line(bx, -0.15f, bx + side * 0.35f, 0.25f + side * swing, PenInk, 1.4f)
                dot(bx + side * 0.38f, 0.28f + side * swing, 0.12f, Color.White)
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------------------------------
// Fits

private fun Ctx.drawFit(fit: Fit, at: Offset, face: Offset) {
    val x = at.x
    val y = at.y
    when (fit) {
        Fit.PARTY_HAT -> {
            poly(Color(0xFF5CC8FF), x - 0.38f, y + 0.08f, x, y - 0.85f, x + 0.38f, y + 0.08f)
            for (i in 0 until 3) line(x - 0.28f + i * 0.12f, y - 0.05f - i * 0.25f, x + 0.28f - i * 0.12f, y - 0.05f - i * 0.25f, Color(0xFFFF6EC7), 1.2f)
            dot(x, y - 0.88f, 0.12f, Color(0xFFFFE14D))
        }
        Fit.BEANIE -> {
            fill(path { m(x - 0.78f, y + 0.25f); q(x - 0.8f, y - 0.6f, x, y - 0.62f); q(x + 0.8f, y - 0.6f, x + 0.78f, y + 0.25f); z() }, Color(0xFFE53935))
            slab(x - 0.82f, y + 0.12f, x + 0.82f, y + 0.36f, Color(0xFFB71C1C), 0.1f)
            dot(x, y - 0.68f, 0.16f, Color(0xFFF7F7F2))
        }
        Fit.HARD_HAT -> {
            fill(path { m(x - 0.75f, y + 0.18f); q(x - 0.75f, y - 0.65f, x, y - 0.65f); q(x + 0.75f, y - 0.65f, x + 0.75f, y + 0.18f); z() }, Color(0xFFFFD000))
            slab(x - 0.95f, y + 0.1f, x + 0.95f, y + 0.24f, Color(0xFFFFD000), 0.06f)
            line(x, y - 0.6f, x, y + 0.1f, Color(0xFFE0B800), 1.4f)
        }
        Fit.CROWN -> poly(Color(0xFFFFC94A), x - 0.42f, y + 0.12f, x - 0.5f, y - 0.42f, x - 0.2f, y - 0.18f, x, y - 0.55f, x + 0.2f, y - 0.18f, x + 0.5f, y - 0.42f, x + 0.42f, y + 0.12f, metal = true)
        Fit.HEADPHONES -> {
            pen.stroke(path { m(x - 0.95f, y + 0.75f); q(x - 0.95f, y - 0.55f, x, y - 0.55f); q(x + 0.95f, y - 0.55f, x + 0.95f, y + 0.75f) }, Color(0xFF2B2E35), 2.4f * d)
            for (side in listOf(-1f, 1f)) slab(x + side * 0.95f - 0.17f, y + 0.55f, x + side * 0.95f + 0.17f, y + 1.0f, Color(0xFFFF4D6D), 0.08f)
        }
        Fit.BOW -> {
            poly(Color(0xFFFF5FA8), x + 0.35f, y + 0.1f, x + 0.05f, y - 0.12f, x + 0.05f, y + 0.32f)
            poly(Color(0xFFFF5FA8), x + 0.35f, y + 0.1f, x + 0.65f, y - 0.12f, x + 0.65f, y + 0.32f)
            dot(x + 0.35f, y + 0.1f, 0.09f, Color(0xFFFF8FC4))
        }
        Fit.HALO -> {
            pen.stroke(oval(x - 0.55f, y - 0.62f, x + 0.55f, y - 0.38f), Color(0xFFFFE14D), 1.8f * d)
            light(x, y - 0.5f, 0.08f, Color(0xFFFFE14D), 0.5f)
        }
        Fit.COWBOY -> {
            egg(x, y + 0.08f, 2.1f, 0.32f, Color(0xFF8D5A3B))
            fill(path { m(x - 0.55f, y + 0.08f); l(x - 0.45f, y - 0.6f); q(x, y - 0.42f, x + 0.45f, y - 0.6f); l(x + 0.55f, y + 0.08f); z() }, Color(0xFF8D5A3B))
            slab(x - 0.55f, y - 0.12f, x + 0.55f, y + 0.02f, Color(0xFF3B2416))
        }
        Fit.FLOWERS -> for (i in 0 until 5) {
            val fx = x - 0.7f + i * 0.35f
            val fy = y + 0.05f - sin(i / 4f * PI.toFloat()) * 0.2f
            dot(fx, fy, 0.15f, listOf(Color(0xFFFF8FC4), Color(0xFFFFE14D), Color(0xFFB48CFF))[i % 3])
            dot(fx, fy, 0.06f, Color(0xFFFFF4C2))
        }
        Fit.CAP -> {
            fill(path { m(x - 0.72f, y + 0.2f); q(x - 0.72f, y - 0.55f, x, y - 0.55f); q(x + 0.72f, y - 0.55f, x + 0.72f, y + 0.2f); z() }, Color(0xFF1E5BD8))
            egg(x + 0.75f, y + 0.18f, 0.9f, 0.2f, Color(0xFF1E5BD8))
        }
        Fit.SANTA -> {
            fill(path { m(x - 0.7f, y + 0.15f); q(x - 0.2f, y - 1.0f, x + 0.85f, y - 0.4f); q(x + 0.3f, y - 0.3f, x + 0.7f, y + 0.15f); z() }, Color(0xFFE53935))
            slab(x - 0.78f, y + 0.05f, x + 0.78f, y + 0.3f, Color(0xFFF7F7F2), 0.12f)
            dot(x + 0.88f, y - 0.4f, 0.14f, Color(0xFFF7F7F2))
        }
        Fit.WITCH -> {
            egg(x, y + 0.1f, 1.9f, 0.3f, Color(0xFF2A1F38))
            fill(path { m(x - 0.5f, y + 0.1f); l(x + 0.1f, y - 1.2f); l(x + 0.5f, y - 1.05f); l(x + 0.3f, y - 0.9f); l(x + 0.5f, y + 0.1f); z() }, Color(0xFF2A1F38))
            slab(x - 0.48f, y - 0.1f, x + 0.48f, y + 0.02f, Color(0xFFB04DFF))
        }
        Fit.SCARF -> {
            val ny = face.y + 0.45f
            slab(face.x - 0.8f, ny - 0.1f, face.x + 0.8f, ny + 0.12f, Color(0xFFE53935), 0.1f)
            slab(face.x + 0.35f, ny, face.x + 0.58f, ny + 0.55f, Color(0xFFE53935), 0.06f)
        }
        Fit.TOP_HAT -> {
            egg(x, y + 0.1f, 1.5f, 0.24f, Color(0xFF1C1C22))
            slab(x - 0.45f, y - 0.85f, x + 0.45f, y + 0.1f, Color(0xFF1C1C22), 0.05f)
            slab(x - 0.45f, y - 0.15f, x + 0.45f, y - 0.02f, Color(0xFFE53935))
        }
        Fit.PROPELLER -> {
            fill(path { m(x - 0.65f, y + 0.18f); q(x - 0.65f, y - 0.5f, x, y - 0.5f); q(x + 0.65f, y - 0.5f, x + 0.65f, y + 0.18f); z() }, Color(0xFFFFE14D))
            line(x, y - 0.5f, x, y - 0.75f, Color(0xFF2B2E35), 1.2f)
            val wv = abs(cos(t * 18f)) * 0.55f + 0.1f
            egg(x, y - 0.78f, wv * 2f, 0.14f, Color(0xFFE53935))
        }
        Fit.UMBRELLA -> {
            val hx = 1.05f
            line(hx, 0.3f, hx - 0.2f, -1.7f, Color(0xFF2B2E35), 1.4f)
            fill(path { m(hx - 1.35f, -1.55f); q(hx - 1.2f, -2.45f, hx - 0.2f, -2.45f); q(hx + 0.8f, -2.45f, hx + 0.95f, -1.55f); z() }, Color(0xFFFF5FA8))
            for (i in 0 until 3) line(hx - 0.2f, -2.42f, hx - 1.1f + i * 0.9f, -1.58f, Color(0xFFC2185B), 0.8f)
        }
        Fit.SHADES -> Unit
    }
}

private fun DrawScope.drawShades(r: Float, d: Float, art: BuddyArt) {
    val c = if (art == BuddyArt.SHADOW) Color(0xFF15161A) else Color(0xFF111114)
    for (side in listOf(-1f, 1f)) drawRoundRect(c, topLeft = Offset(side * r * 0.4f - r * 0.27f, -r * 0.28f), size = Size(r * 0.54f, r * 0.34f), cornerRadius = CornerRadius(r * 0.12f))
    drawLine(c, Offset(-r * 0.15f, -r * 0.18f), Offset(r * 0.15f, -r * 0.18f), strokeWidth = 1.4f * d)
    drawLine(Color.White.copy(alpha = 0.5f), Offset(-r * 0.6f, -r * 0.22f), Offset(-r * 0.45f, -r * 0.08f), strokeWidth = 1f * d)
}

// ---------------------------------------------------------------------------------------
// Faces

private fun DrawScope.drawFace(s: BuddyState, d: Float, r: Float, t: Float, napping: Boolean, ink: Color, art: BuddyArt, lazyBlink: Boolean) {
    val eyeDx = r * 0.4f
    val eyeY = -r * 0.08f
    val blinking = if (lazyBlink) (t % 180f) < 0.18f else s.blink > 0f
    if (art == BuddyArt.PIXEL && !napping) {
        val px = r * 0.16f
        for (side in listOf(-1f, 1f)) {
            val open = if (blinking) 0.3f else 1f
            drawRect(ink, topLeft = Offset(side * eyeDx - px / 2f, eyeY - px * open), size = Size(px, px * 2f * open))
        }
        drawRect(ink, topLeft = Offset(-px * 1.5f, r * 0.2f), size = Size(px, px * 0.8f))
        drawRect(ink, topLeft = Offset(-px * 0.5f, r * 0.28f), size = Size(px, px * 0.8f))
        drawRect(ink, topLeft = Offset(px * 0.5f, r * 0.2f), size = Size(px, px * 0.8f))
        return
    }
    // A face it's pulling right now (love, dizzy, grumpy, giggling...) wins over the usual one.
    val mood = s.currentFace()
    if (mood != null && !napping && art != BuddyArt.ASCII) {
        drawMoodFace(mood, d, r, t, if (art == BuddyArt.SHADOW) Color.White else ink)
        return
    }
    if (art == BuddyArt.SHADOW) {
        // A silhouette: only the eyes glow.
        if (!napping) for (side in listOf(-1f, 1f)) {
            val ec = Offset(side * eyeDx, eyeY)
            drawCircle(radialBrush(listOf(ink.copy(alpha = 0.6f), Color.Transparent), center = ec, radius = r * 0.4f), radius = r * 0.4f, center = ec)
            drawOval(Color.White, topLeft = Offset(ec.x - r * 0.12f, ec.y - r * 0.16f * (if (blinking) 0.15f else 1f)), size = Size(r * 0.24f, r * 0.32f * (if (blinking) 0.15f else 1f)))
        }
        return
    }
    when {
        napping -> for (side in listOf(-1f, 1f)) drawArc(
            ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.16f), size = Size(r * 0.3f, r * 0.24f),
            style = Stroke(1.8f * d, cap = StrokeCap.Round),
        )
        s.happy > 0f && s.mode != Mode.HELD -> for (side in listOf(-1f, 1f)) drawArc(
            ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.08f), size = Size(r * 0.3f, r * 0.26f),
            style = Stroke(2f * d, cap = StrokeCap.Round),
        )
        art == BuddyArt.CHIBI -> {
            val open = if (blinking) 0.12f else 1f
            for (side in listOf(-1f, 1f)) {
                val ec = Offset(side * eyeDx * 1.05f, eyeY + r * 0.02f)
                val rx = r * 0.22f
                val ry = r * 0.3f * open
                drawOval(ink, topLeft = Offset(ec.x - rx, ec.y - ry), size = Size(rx * 2f, ry * 2f))
                if (open > 0.5f) {
                    drawOval(Color(0xFF6E5BFF).copy(alpha = 0.7f), topLeft = Offset(ec.x - rx * 0.8f, ec.y), size = Size(rx * 1.6f, ry * 0.9f))
                    drawCircle(Color.White, radius = rx * 0.45f, center = Offset(ec.x + rx * 0.25f, ec.y - ry * 0.4f))
                    drawCircle(Color.White, radius = rx * 0.2f, center = Offset(ec.x - rx * 0.35f, ec.y + ry * 0.35f))
                }
            }
        }
        art == BuddyArt.RUBBER_HOSE -> {
            val open = if (blinking) 0.12f else 1f
            for (side in listOf(-1f, 1f)) {
                val ec = Offset(side * eyeDx, eyeY)
                val rx = r * 0.16f
                val ry = r * 0.26f * open
                drawOval(Color(0xFFF4F0E4), topLeft = Offset(ec.x - rx, ec.y - ry), size = Size(rx * 2f, ry * 2f))
                drawOval(ink, topLeft = Offset(ec.x - rx, ec.y - ry), size = Size(rx * 2f, ry * 2f), style = Stroke(1.2f * d))
                if (open > 0.5f) {
                    drawOval(ink, topLeft = Offset(ec.x - rx * 0.55f, ec.y - ry * 0.3f), size = Size(rx * 1.1f, ry * 1.2f))
                    // The pie-cut.
                    drawArc(Color(0xFFF4F0E4), startAngle = 300f, sweepAngle = 50f, useCenter = true, topLeft = Offset(ec.x - rx * 0.55f, ec.y - ry * 0.3f), size = Size(rx * 1.1f, ry * 1.2f))
                }
            }
        }
        else -> {
            val wide = if (s.mode == Mode.HELD || s.mode == Mode.AIR) 1.25f else 1f
            val open = if (blinking) 0.12f else 1f
            for (side in listOf(-1f, 1f)) {
                val ec = Offset(side * eyeDx, eyeY)
                val rx = r * 0.15f * wide
                val ry = r * 0.22f * wide * open
                drawOval(ink, topLeft = Offset(ec.x - rx, ec.y - ry), size = Size(rx * 2f, ry * 2f))
                if (open > 0.5f) drawCircle(if (ink.luminance() > 0.5f) Color(0xFF15161A) else Color.White, radius = rx * 0.42f, center = Offset(ec.x + rx * 0.3f, ec.y - ry * 0.4f))
            }
        }
    }
    if (art != BuddyArt.NEON && art != BuddyArt.ASCII) for (side in listOf(-1f, 1f)) {
        drawOval(Color(0xFFFF7AB6).copy(alpha = 0.32f), topLeft = Offset(side * r * 0.62f - r * 0.13f, r * 0.12f), size = Size(r * 0.26f, r * 0.13f))
    }
    if (s.mode == Mode.HELD || (s.mode == Mode.AIR && s.happy <= 0f)) {
        drawOval(ink, topLeft = Offset(-r * 0.09f, r * 0.14f), size = Size(r * 0.18f, r * 0.2f + 0.02f * r * sin(t * 20f)))
    } else if (!napping) {
        drawArc(ink, startAngle = 20f, sweepAngle = 140f, useCenter = false, topLeft = Offset(-r * 0.15f, r * 0.02f), size = Size(r * 0.3f, r * 0.22f), style = Stroke(1.7f * d, cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------------------------------
// Little extras

private fun DrawScope.drawHoloCard(cx: Float, bottom: Float, r: Float, t: Float, tilt: Offset) {
    val d = density
    val rect = Rect(cx - r * 1.55f, bottom - r * 3.3f, cx + r * 1.55f, bottom + r * 0.25f)
    val shift = (t * 0.25f % 1f) * rect.height + tilt.x * rect.width * 0.6f
    drawRoundRect(Color(0xFF14102A), topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(r * 0.25f))
    drawRoundRect(
        Brush.linearGradient(
            listOf(Color(0x557DF9FF), Color(0x55B04DFF), Color(0x55FF6EC7), Color(0x55FFE14D), Color(0x557DF9FF)),
            start = Offset(rect.left, rect.top + shift - rect.height), end = Offset(rect.right, rect.bottom + shift), tileMode = TileMode.Repeated,
        ),
        topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(r * 0.25f),
    )
    drawRoundRect(Color(0xFFE8ECF2), topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(r * 0.25f), style = Stroke(1.6f * d))
}

private fun DrawScope.drawSparkle(c: Offset, size: Float, color: Color, alpha: Float) {
    if (size <= 0f || alpha <= 0f) return
    val p = Path().apply {
        moveTo(c.x, c.y - size); lineTo(c.x + size * 0.25f, c.y - size * 0.25f); lineTo(c.x + size, c.y); lineTo(c.x + size * 0.25f, c.y + size * 0.25f)
        lineTo(c.x, c.y + size); lineTo(c.x - size * 0.25f, c.y + size * 0.25f); lineTo(c.x - size, c.y); lineTo(c.x - size * 0.25f, c.y - size * 0.25f); close()
    }
    drawPath(p, color, alpha = alpha.coerceIn(0f, 1f))
}

/** Comic halftone: a POW! burst when the buddy is happy. */
private fun DrawScope.drawPow(c: Offset, r: Float, t: Float) {
    val p = Path()
    val n = 12
    for (i in 0 until n * 2) {
        val a = i / (n * 2f) * 2f * PI.toFloat() + t * 0.5f
        val rr = if (i % 2 == 0) r else r * 0.62f
        val x = c.x + cos(a) * rr
        val y = c.y + sin(a) * rr * 0.75f
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, Color(0xFFFFE14D))
    drawPath(p, Color(0xFF15161A), style = Stroke(1.6f * density))
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = r * 0.55f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        color = android.graphics.Color.rgb(229, 57, 53)
    }
    drawContext.canvas.nativeCanvas.drawText("POW!", c.x, c.y + r * 0.2f, paint)
}

private fun DrawScope.drawBolt(c: Offset, r: Float, t: Float) {
    val a = 0.6f + 0.4f * sin(t * 6f)
    val p = Path().apply {
        moveTo(c.x + r * 0.15f, c.y - r); lineTo(c.x - r * 0.45f, c.y + r * 0.1f); lineTo(c.x - r * 0.02f, c.y + r * 0.1f)
        lineTo(c.x - r * 0.2f, c.y + r); lineTo(c.x + r * 0.45f, c.y - r * 0.15f); lineTo(c.x + r * 0.02f, c.y - r * 0.15f); close()
    }
    drawCircle(radialBrush(listOf(Color(0xFF5CFF8A).copy(alpha = 0.4f * a), Color.Transparent), center = c, radius = r * 2f), radius = r * 2f, center = c)
    drawPath(p, Color(0xFF5CFF8A), alpha = a)
}

/** Little music notes floating up and drifting while the buddy dances. */
internal fun DrawScope.drawNotes(t: Float, from: Offset, d: Float) {
    repeat(2) { i ->
        val q = ((t * 0.5f + i * 0.5f) % 1f)
        val at = Offset(from.x + sin(q * 7f + i * 2f) * 8f * d + i * 6f * d, from.y - q * 34f * d)
        val alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
        val c = Color.White.copy(alpha = alpha)
        drawOval(c, topLeft = Offset(at.x - 3.2f * d, at.y - 2.2f * d), size = Size(4.4f * d, 3.4f * d))
        drawLine(c, Offset(at.x + 1f * d, at.y - 1f * d), Offset(at.x + 1f * d, at.y - 9f * d), strokeWidth = 1.3f * d)
        drawLine(c, Offset(at.x + 1f * d, at.y - 9f * d), Offset(at.x + 4.5f * d, at.y - 6.5f * d), strokeWidth = 1.3f * d)
    }
}

internal fun DrawScope.drawZzz(t: Float, from: Offset, d: Float) {
    repeat(3) { i ->
        val q = ((t * 0.4f + i / 3f) % 1f)
        val sizePx = (4.5f + q * 5f) * d
        val at = Offset(from.x + q * 22f * d + sin(q * 6f + i) * 3f * d, from.y - q * 40f * d)
        val alpha = sin(q * PI.toFloat()).coerceIn(0f, 1f) * 0.9f
        val z = Path().apply {
            moveTo(at.x, at.y)
            lineTo(at.x + sizePx, at.y)
            lineTo(at.x, at.y + sizePx)
            lineTo(at.x + sizePx, at.y + sizePx)
        }
        drawPath(z, Color.White.copy(alpha = alpha), style = Stroke(1.6f * d, cap = StrokeCap.Round))
    }
}

/** Charging: a bead of chrome runs down the side and splats on the dock. */
private fun DrawScope.drawChargeDrip(t: Float, feet: Offset, rx: Float, ry: Float, m: ChromeMaterial, d: Float) {
    val q = (t % 1.9f) / 1.9f
    val side = if (((t / 1.9f).toInt() % 2) == 0) 1f else -1f
    if (q < 0.75f) {
        val k = q / 0.75f
        val angle = (-0.35f + k * 1.9f)
        val x = feet.x + side * (rx * 1.04f) * cos(angle * 0.8f).coerceAtLeast(0.25f)
        val y = feet.y - ry + ry * sin(angle.coerceAtMost(PI.toFloat() / 2f))
        val rr = 2.3f * d * (0.7f + k * 0.5f)
        drawCircle(radialBrush(listOf(m.light, m.mid, m.dark), center = Offset(x - rr * 0.3f, y - rr * 0.3f), radius = rr * 1.4f), radius = rr, center = Offset(x, y))
    } else {
        val k = (q - 0.75f) / 0.25f
        val x = feet.x + side * rx * 1.05f
        drawOval(m.mid.copy(alpha = 1f - k), topLeft = Offset(x - (3f + 6f * k) * d, feet.y - 1.5f * d), size = Size((6f + 12f * k) * d, 3f * d))
    }
}

/** 0 = new moon, 0.5 = full, from the mean synodic month since a known new moon. */
internal fun moonPhase(now: Long = System.currentTimeMillis()): Float {
    val knownNewMoon = 947_182_440_000L // 2000-01-06 18:14 UTC
    val days = (now - knownNewMoon) / 86_400_000.0
    val synodic = 29.530588853
    return (((days % synodic) + synodic) % synodic / synodic).toFloat()
}

internal fun DrawScope.drawMoonPhase(c: Offset, r: Float, phase: Float) {
    drawCircle(Color(0xFF14163A), radius = r, center = c)
    val k = cos(phase * 2f * PI.toFloat())
    val waxing = phase < 0.5f
    val lit = Path().apply {
        val circle = Rect(c, r)
        val ex = r * abs(k)
        val ellipse = Rect(c.x - ex, c.y - r, c.x + ex, c.y + r)
        moveTo(c.x, c.y - r)
        arcTo(circle, -90f, 180f, false)
        arcTo(ellipse, 90f, if (k > 0f) -180f else 180f, false)
        close()
    }
    scale(if (waxing) 1f else -1f, 1f, pivot = c) { drawPath(lit, Color(0xFFFFF4D6)) }
    drawCircle(Color(0xFFB9C4FF), radius = r, center = c, style = Stroke(0.8f * density))
}
