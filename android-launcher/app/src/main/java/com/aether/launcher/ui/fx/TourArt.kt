package com.aether.launcher.ui.fx

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The world tour's little pictures: treats, planes, cars, animals, planets, stars, pyramids,
 * maps, chips, leaves, fish and dinosaurs. Each is drawn around a center (or standing on a
 * base) at a size, with an alpha, so the skies, the overlays and the tap effects share them.
 * All of it is plain shapes made for Aether.
 */

private const val TAU = (PI * 2).toFloat()

private fun a01(a: Float) = a.coerceIn(0f, 1f)

// ---------------- Food ----------------

/** The colors treats are iced and sprinkled in. */
internal val TreatColors = listOf(Color(0xFFFF5FA2), Color(0xFF5FD3FF), Color(0xFFFFD84F), Color(0xFF8AFF7A), Color(0xFFB57BFF), Color.White)

/** A ring donut with icing and sprinkles. */
internal fun DrawScope.donut(c: Offset, r: Float, icing: Color, alpha: Float) {
    val a = a01(alpha)
    val ring = Path().apply {
        addOval(Rect(c, r))
        addOval(Rect(c, r * 0.36f))
        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    }
    drawPath(ring, Color(0xFFD99A52), alpha = a)
    val ice = Path().apply {
        moveTo(c.x + r * 0.86f, c.y)
        for (i in 1..16) {
            val ang = i / 16f * TAU
            val rr = r * (0.84f + if (i % 2 == 0) 0.06f else -0.03f)
            lineTo(c.x + cos(ang) * rr, c.y + sin(ang) * rr)
        }
        close()
        addOval(Rect(c, r * 0.42f))
        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    }
    drawPath(ice, icing, alpha = a)
    for (i in 0 until 10) {
        val ang = i * 0.63f + 0.3f
        val rr = r * (0.55f + (i % 3) * 0.1f)
        val p = Offset(c.x + cos(ang) * rr, c.y + sin(ang) * rr)
        val dir = Offset(cos(ang * 3f), sin(ang * 3f)) * (r * 0.09f)
        drawLine(TreatColors[(i + 1).mod(TreatColors.size)], p - dir, p + dir, strokeWidth = r * 0.07f, cap = StrokeCap.Round, alpha = a)
    }
    drawCircle(Color.White, radius = r * 0.12f, center = c + Offset(-r * 0.5f, -r * 0.5f), alpha = 0.5f * a)
}

/** A slice of pizza pointing down, crust on top. */
internal fun DrawScope.pizzaSlice(c: Offset, r: Float, alpha: Float) {
    val a = a01(alpha)
    val slice = Path().apply {
        moveTo(c.x, c.y + r)
        lineTo(c.x - r * 0.8f, c.y - r * 0.6f)
        quadraticTo(c.x, c.y - r * 0.95f, c.x + r * 0.8f, c.y - r * 0.6f)
        close()
    }
    drawPath(slice, Color(0xFFFFC94A), alpha = a)
    drawPath(slice, Color(0xFFFF9A2E), alpha = a, style = Stroke(r * 0.06f))
    val crust = Path().apply {
        moveTo(c.x - r * 0.85f, c.y - r * 0.58f)
        quadraticTo(c.x, c.y - r * 1.05f, c.x + r * 0.85f, c.y - r * 0.58f)
    }
    drawPath(crust, Color(0xFFC98236), alpha = a, style = Stroke(r * 0.22f, cap = StrokeCap.Round))
    for ((x, y) in listOf(-0.3f to -0.35f, 0.25f to -0.3f, 0f to 0.15f, -0.05f to -0.6f)) {
        drawCircle(Color(0xFFD8343A), radius = r * 0.14f, center = Offset(c.x + x * r, c.y + y * r), alpha = a)
    }
}

/** Two cherries on a shared stem. */
internal fun DrawScope.cherries(c: Offset, r: Float, alpha: Float) {
    val a = a01(alpha)
    val top = Offset(c.x + r * 0.1f, c.y - r * 0.9f)
    for (side in listOf(-1f, 1f)) {
        val b = Offset(c.x + side * r * 0.42f, c.y + r * 0.35f)
        drawPath(Path().apply { moveTo(top.x, top.y); quadraticTo(b.x + side * r * 0.1f, c.y - r * 0.5f, b.x, b.y - r * 0.4f) }, Color(0xFF3F7A2A), alpha = a, style = Stroke(r * 0.08f, cap = StrokeCap.Round))
        drawCircle(Color(0xFFE0203C), radius = r * 0.45f, center = b, alpha = a)
        drawCircle(Color.White, radius = r * 0.12f, center = b + Offset(-r * 0.15f, -r * 0.15f), alpha = 0.6f * a)
    }
    drawOval(Color(0xFF5FBF3A), topLeft = Offset(top.x, top.y - r * 0.15f), size = Size(r * 0.5f, r * 0.25f), alpha = a)
}

/** A cupcake with a swirl of frosting and a cherry. */
internal fun DrawScope.cupcake(c: Offset, r: Float, frosting: Color, alpha: Float) {
    val a = a01(alpha)
    val cup = Path().apply {
        moveTo(c.x - r * 0.7f, c.y)
        lineTo(c.x + r * 0.7f, c.y)
        lineTo(c.x + r * 0.5f, c.y + r)
        lineTo(c.x - r * 0.5f, c.y + r)
        close()
    }
    drawPath(cup, Color(0xFF7FD0FF), alpha = a)
    for (i in -2..2) drawLine(Color.White, Offset(c.x + i * r * 0.24f, c.y), Offset(c.x + i * r * 0.18f, c.y + r), strokeWidth = r * 0.05f, alpha = 0.6f * a)
    drawOval(frosting, topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.45f), size = Size(r * 1.6f, r * 0.7f), alpha = a)
    drawOval(frosting, topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.8f), size = Size(r * 1.1f, r * 0.55f), alpha = a)
    drawOval(frosting, topLeft = Offset(c.x - r * 0.3f, c.y - r * 1.08f), size = Size(r * 0.6f, r * 0.4f), alpha = a)
    drawCircle(Color(0xFFE0203C), radius = r * 0.17f, center = Offset(c.x, c.y - r * 1.15f), alpha = a)
}

/** A cone with a scoop of ice cream. */
internal fun DrawScope.iceCream(c: Offset, r: Float, scoop: Color, alpha: Float) {
    val a = a01(alpha)
    val cone = Path().apply {
        moveTo(c.x - r * 0.5f, c.y)
        lineTo(c.x + r * 0.5f, c.y)
        lineTo(c.x, c.y + r * 1.2f)
        close()
    }
    drawPath(cone, Color(0xFFE6A552), alpha = a)
    clipPath(cone) {
        for (i in -3..3) {
            drawLine(Color(0xFFB87A30), Offset(c.x + i * r * 0.25f - r, c.y), Offset(c.x + i * r * 0.25f + r, c.y + r * 1.2f), strokeWidth = r * 0.05f, alpha = a)
            drawLine(Color(0xFFB87A30), Offset(c.x + i * r * 0.25f + r, c.y), Offset(c.x + i * r * 0.25f - r, c.y + r * 1.2f), strokeWidth = r * 0.05f, alpha = a)
        }
    }
    drawCircle(scoop, radius = r * 0.58f, center = Offset(c.x, c.y - r * 0.3f), alpha = a)
    for (i in -1..1) drawCircle(scoop, radius = r * 0.2f, center = Offset(c.x + i * r * 0.36f, c.y - r * 0.02f), alpha = a)
    drawCircle(Color.White, radius = r * 0.13f, center = Offset(c.x - r * 0.22f, c.y - r * 0.5f), alpha = 0.55f * a)
}

/** One of five treats by [kind]: donut, pizza, cherries, cupcake, ice cream. */
internal fun DrawScope.treat(kind: Int, c: Offset, r: Float, tint: Color, alpha: Float) {
    when (((kind % 5) + 5) % 5) {
        0 -> donut(c, r, tint, alpha)
        1 -> pizzaSlice(c, r, alpha)
        2 -> cherries(c, r, alpha)
        3 -> cupcake(c, r, tint, alpha)
        else -> iceCream(c, r, tint, alpha)
    }
}

// ---------------- Flight ----------------

/** A puffy cloud, [r] about half its width. */
internal fun DrawScope.cloud(c: Offset, r: Float, alpha: Float, color: Color = Color.White) {
    val a = a01(alpha)
    drawOval(color, topLeft = Offset(c.x - r, c.y - r * 0.2f), size = Size(r * 2f, r * 0.7f), alpha = a)
    drawCircle(color, radius = r * 0.45f, center = Offset(c.x - r * 0.4f, c.y), alpha = a)
    drawCircle(color, radius = r * 0.6f, center = Offset(c.x + r * 0.05f, c.y - r * 0.2f), alpha = a)
    drawCircle(color, radius = r * 0.42f, center = Offset(c.x + r * 0.55f, c.y + r * 0.02f), alpha = a)
}

/** A folded paper plane pointing along [angle] (radians). */
internal fun DrawScope.paperPlane(c: Offset, r: Float, angle: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    rotate(angle * 57.2958f, pivot = c) {
        val wing = Path().apply {
            moveTo(c.x + r, c.y)
            lineTo(c.x - r, c.y - r * 0.7f)
            lineTo(c.x - r * 0.55f, c.y)
            close()
        }
        val under = Path().apply {
            moveTo(c.x + r, c.y)
            lineTo(c.x - r * 0.55f, c.y)
            lineTo(c.x - r * 0.8f, c.y + r * 0.45f)
            close()
        }
        drawPath(wing, color, alpha = a)
        drawPath(under, lerpC(color, Color(0xFF8FA6C8), 0.45f), alpha = a)
        drawLine(Color(0xFF8FA6C8), Offset(c.x + r, c.y), Offset(c.x - r * 0.55f, c.y), strokeWidth = r * 0.06f, alpha = a)
    }
}

/** A little propeller plane flying right, its prop a blur. */
internal fun DrawScope.propPlane(c: Offset, r: Float, t: Float, body: Color, alpha: Float) {
    val a = a01(alpha)
    drawRoundRect(body, topLeft = Offset(c.x - r, c.y - r * 0.22f), size = Size(r * 1.9f, r * 0.44f), cornerRadius = CornerRadius(r * 0.22f), alpha = a)
    drawPath(Path().apply { moveTo(c.x - r * 0.9f, c.y - r * 0.1f); lineTo(c.x - r * 1.15f, c.y - r * 0.6f); lineTo(c.x - r * 0.65f, c.y - r * 0.15f); close() }, body, alpha = a)
    drawRoundRect(lerpC(body, Color.Black, 0.25f), topLeft = Offset(c.x - r * 0.35f, c.y - r * 0.05f), size = Size(r * 0.75f, r * 0.2f), cornerRadius = CornerRadius(r * 0.1f), alpha = a)
    drawCircle(Color(0xFFBFE6FF), radius = r * 0.13f, center = Offset(c.x + r * 0.45f, c.y - r * 0.08f), alpha = a)
    val spin = abs(sin(t * 40f))
    drawOval(Color.White, topLeft = Offset(c.x + r * 0.92f, c.y - r * 0.45f * spin - r * 0.04f), size = Size(r * 0.1f, r * 0.9f * spin + r * 0.08f), alpha = 0.6f * a)
}

/** A hot-air balloon with stripes in [colors]. */
internal fun DrawScope.balloon(c: Offset, r: Float, colors: List<Color>, alpha: Float) {
    val a = a01(alpha)
    val env = Path().apply {
        moveTo(c.x, c.y + r * 1.1f)
        cubicTo(c.x - r * 1.4f, c.y + r * 0.2f, c.x - r * 1.1f, c.y - r * 1.2f, c.x, c.y - r * 1.2f)
        cubicTo(c.x + r * 1.1f, c.y - r * 1.2f, c.x + r * 1.4f, c.y + r * 0.2f, c.x, c.y + r * 1.1f)
        close()
    }
    drawPath(env, colors[0], alpha = a)
    clipPath(env) {
        for (i in -2..2 step 2) drawRect(colors[1.mod(colors.size)], topLeft = Offset(c.x + i * r * 0.35f - r * 0.17f, c.y - r * 1.3f), size = Size(r * 0.34f, r * 2.6f), alpha = a)
    }
    drawCircle(Color.White, radius = r * 0.25f, center = Offset(c.x - r * 0.4f, c.y - r * 0.5f), alpha = 0.25f * a)
    for (side in listOf(-1f, 1f)) drawLine(Color(0xFF6B4A2A), Offset(c.x + side * r * 0.3f, c.y + r * 1.02f), Offset(c.x + side * r * 0.22f, c.y + r * 1.45f), strokeWidth = r * 0.05f, alpha = a)
    drawRoundRect(Color(0xFF8A5A2A), topLeft = Offset(c.x - r * 0.25f, c.y + r * 1.42f), size = Size(r * 0.5f, r * 0.35f), cornerRadius = CornerRadius(r * 0.06f), alpha = a)
}

// ---------------- Cars ----------------

/** A side-on car driving right ([dir] 1) or left (-1), lights on. */
internal fun DrawScope.car(base: Offset, len: Float, color: Color, dir: Float, t: Float, alpha: Float) {
    val a = a01(alpha)
    val h = len * 0.32f
    val l = base.x - len / 2f
    drawRoundRect(color, topLeft = Offset(l, base.y - h * 0.95f), size = Size(len, h * 0.6f), cornerRadius = CornerRadius(h * 0.25f), alpha = a)
    val cab = Path().apply {
        moveTo(base.x - len * 0.28f, base.y - h * 0.9f)
        lineTo(base.x - len * 0.16f, base.y - h * 1.45f)
        lineTo(base.x + len * 0.16f, base.y - h * 1.45f)
        lineTo(base.x + len * 0.3f, base.y - h * 0.9f)
        close()
    }
    drawPath(cab, color, alpha = a)
    drawPath(Path().apply {
        moveTo(base.x - len * 0.22f, base.y - h * 0.95f)
        lineTo(base.x - len * 0.13f, base.y - h * 1.35f)
        lineTo(base.x + len * 0.13f, base.y - h * 1.35f)
        lineTo(base.x + len * 0.23f, base.y - h * 0.95f)
        close()
    }, Color(0xFF9FD8FF), alpha = 0.7f * a)
    for (wx in listOf(-0.3f, 0.3f)) {
        val wc = Offset(base.x + wx * len, base.y - h * 0.32f)
        drawCircle(Color(0xFF15161B), radius = h * 0.32f, center = wc, alpha = a)
        drawCircle(Color(0xFFB8BEC7), radius = h * 0.14f, center = wc, alpha = a)
        val spoke = t * 18f * dir
        drawLine(Color(0xFF4A5059), wc + Offset(cos(spoke), sin(spoke)) * (h * 0.13f), wc - Offset(cos(spoke), sin(spoke)) * (h * 0.13f), strokeWidth = h * 0.04f, alpha = a)
    }
    val front = Offset(base.x + dir * len * 0.5f, base.y - h * 0.72f)
    val back = Offset(base.x - dir * len * 0.5f, base.y - h * 0.72f)
    glow(front + Offset(dir * len * 0.3f, 0f), len * 0.45f, Color(0xFFFFF1B8), 0.35f * a)
    drawCircle(Color(0xFFFFF1B8), radius = h * 0.1f, center = front, alpha = a)
    glow(back, len * 0.18f, Color(0xFFFF2E3A), 0.5f * a)
    drawCircle(Color(0xFFFF2E3A), radius = h * 0.09f, center = back, alpha = a)
}

/** A checkered flag on a pole, waving. */
internal fun DrawScope.checkerFlag(pole: Offset, s: Float, t: Float, alpha: Float) {
    val a = a01(alpha)
    drawLine(Color(0xFFD0D4DA), pole, pole - Offset(0f, s * 2f), strokeWidth = s * 0.1f, cap = StrokeCap.Round, alpha = a)
    val cols = 4
    val rows = 3
    val cw = s * 1.4f / cols
    val ch = s * 0.9f / rows
    for (i in 0 until cols) for (j in 0 until rows) {
        val wave = sin(t * 8f - i * 0.9f) * s * 0.08f
        drawRect(
            if ((i + j) % 2 == 0) Color.White else Color(0xFF15161B),
            topLeft = Offset(pole.x + i * cw, pole.y - s * 2f + j * ch + wave),
            size = Size(cw + 0.5f, ch + 0.5f), alpha = a,
        )
    }
}

// ---------------- Animals ----------------

/** A paw print: a main pad and four toes. */
internal fun DrawScope.pawPrint(c: Offset, r: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawOval(color, topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.15f), size = Size(r * 1.1f, r * 0.85f), alpha = a)
    for ((x, y) in listOf(-0.62f to -0.42f, -0.22f to -0.78f, 0.22f to -0.78f, 0.62f to -0.42f)) {
        drawOval(color, topLeft = Offset(c.x + x * r - r * 0.2f, c.y + y * r - r * 0.26f), size = Size(r * 0.4f, r * 0.52f), alpha = a)
    }
}

/** A butterfly; [flap] -1..1 opens and closes the wings. */
internal fun DrawScope.butterfly(c: Offset, r: Float, flap: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val open = 0.25f + 0.75f * abs(flap)
    for (side in listOf(-1f, 1f)) {
        drawOval(color, topLeft = Offset(c.x + (if (side < 0) -r * open else 0f), c.y - r * 0.9f), size = Size(r * open, r * 0.95f), alpha = a)
        drawOval(lerpC(color, Color.White, 0.3f), topLeft = Offset(c.x + (if (side < 0) -r * 0.75f * open else 0f), c.y - r * 0.05f), size = Size(r * 0.75f * open, r * 0.7f), alpha = a)
        drawCircle(Color.White, radius = r * 0.12f * open, center = Offset(c.x + side * r * 0.5f * open, c.y - r * 0.45f), alpha = 0.7f * a)
    }
    drawLine(Color(0xFF2A1A10), Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y + r * 0.55f), strokeWidth = r * 0.14f, cap = StrokeCap.Round, alpha = a)
}

/** A flat-topped savanna tree in silhouette. */
internal fun DrawScope.acacia(base: Offset, h: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawPath(Path().apply {
        moveTo(base.x - h * 0.04f, base.y)
        quadraticTo(base.x - h * 0.02f, base.y - h * 0.5f, base.x - h * 0.25f, base.y - h * 0.85f)
        lineTo(base.x - h * 0.2f, base.y - h * 0.87f)
        quadraticTo(base.x + h * 0.02f, base.y - h * 0.6f, base.x + h * 0.04f, base.y - h * 0.62f)
        quadraticTo(base.x + h * 0.1f, base.y - h * 0.75f, base.x + h * 0.28f, base.y - h * 0.86f)
        lineTo(base.x + h * 0.3f, base.y - h * 0.83f)
        quadraticTo(base.x + h * 0.08f, base.y - h * 0.5f, base.x + h * 0.05f, base.y)
        close()
    }, color, alpha = a)
    drawOval(color, topLeft = Offset(base.x - h * 0.6f, base.y - h * 1.02f), size = Size(h * 1.2f, h * 0.22f), alpha = a)
    drawOval(color, topLeft = Offset(base.x - h * 0.42f, base.y - h * 1.1f), size = Size(h * 0.8f, h * 0.16f), alpha = a)
}

/** An elephant walking right in silhouette, [s] about its height. */
internal fun DrawScope.elephant(base: Offset, s: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val step = sin(t * 3f)
    for ((i, x) in listOf(-0.35f, -0.18f, 0.2f, 0.36f).withIndex()) {
        val swing = (if (i % 2 == 0) step else -step) * s * 0.06f
        drawRoundRect(color, topLeft = Offset(base.x + x * s - s * 0.08f + swing, base.y - s * 0.45f), size = Size(s * 0.16f, s * 0.45f), cornerRadius = CornerRadius(s * 0.05f), alpha = a)
    }
    drawOval(color, topLeft = Offset(base.x - s * 0.5f, base.y - s * 0.95f), size = Size(s * 1f, s * 0.62f), alpha = a)
    drawCircle(color, radius = s * 0.24f, center = Offset(base.x + s * 0.52f, base.y - s * 0.8f), alpha = a)
    drawOval(color, topLeft = Offset(base.x + s * 0.3f, base.y - s * 0.98f), size = Size(s * 0.25f, s * 0.38f), alpha = a)
    drawPath(Path().apply {
        moveTo(base.x + s * 0.68f, base.y - s * 0.78f)
        quadraticTo(base.x + s * 0.82f + sin(t * 1.5f) * s * 0.04f, base.y - s * 0.4f, base.x + s * 0.74f, base.y - s * 0.22f)
    }, color, alpha = a, style = Stroke(s * 0.1f, cap = StrokeCap.Round))
    drawLine(color, Offset(base.x - s * 0.48f, base.y - s * 0.75f), Offset(base.x - s * 0.58f, base.y - s * 0.5f), strokeWidth = s * 0.03f, alpha = a)
}

/** A giraffe walking right in silhouette, [s] about its height. */
internal fun DrawScope.giraffe(base: Offset, s: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val step = sin(t * 2.6f)
    for ((i, x) in listOf(-0.2f, -0.1f, 0.12f, 0.22f).withIndex()) {
        val swing = (if (i % 2 == 0) step else -step) * s * 0.04f
        drawLine(color, Offset(base.x + x * s, base.y - s * 0.42f), Offset(base.x + x * s + swing, base.y), strokeWidth = s * 0.045f, cap = StrokeCap.Round, alpha = a)
    }
    drawOval(color, topLeft = Offset(base.x - s * 0.27f, base.y - s * 0.6f), size = Size(s * 0.56f, s * 0.24f), alpha = a)
    val nod = sin(t * 1.3f) * s * 0.02f
    drawLine(color, Offset(base.x + s * 0.2f, base.y - s * 0.52f), Offset(base.x + s * 0.38f, base.y - s * 0.95f + nod), strokeWidth = s * 0.08f, cap = StrokeCap.Round, alpha = a)
    drawOval(color, topLeft = Offset(base.x + s * 0.33f, base.y - s * 1.02f + nod), size = Size(s * 0.2f, s * 0.09f), alpha = a)
    drawLine(color, Offset(base.x + s * 0.36f, base.y - s * 0.98f + nod), Offset(base.x + s * 0.35f, base.y - s * 1.06f + nod), strokeWidth = s * 0.02f, alpha = a)
    drawLine(color, Offset(base.x - s * 0.26f, base.y - s * 0.52f), Offset(base.x - s * 0.33f, base.y - s * 0.32f), strokeWidth = s * 0.02f, alpha = a)
}

// ---------------- Space ----------------

/** A planet lit from the upper left, with an optional ring tilted by [tilt] degrees. */
internal fun DrawScope.planet(c: Offset, r: Float, light: Color, dark: Color, alpha: Float, ring: Boolean = false, tilt: Float = -18f, bands: Boolean = false) {
    val a = a01(alpha)
    if (ring) rotate(tilt, pivot = c) {
        drawArc(lerpC(light, Color.White, 0.3f), 180f, 180f, false, topLeft = Offset(c.x - r * 1.8f, c.y - r * 0.45f), size = Size(r * 3.6f, r * 0.9f), style = Stroke(r * 0.16f), alpha = 0.8f * a)
    }
    drawCircle(radialBrush(listOf(light, dark), center = c - Offset(r * 0.4f, r * 0.4f), radius = r * 1.8f), radius = r, center = c, alpha = a)
    if (bands) {
        clipPath(Path().apply { addOval(Rect(c, r)) }) {
            for (i in -2..2) drawRect(dark, topLeft = Offset(c.x - r, c.y + i * r * 0.36f - r * 0.06f), size = Size(r * 2f, r * 0.12f), alpha = 0.3f * a)
        }
    }
    if (ring) rotate(tilt, pivot = c) {
        drawArc(lerpC(light, Color.White, 0.3f), 0f, 180f, false, topLeft = Offset(c.x - r * 1.8f, c.y - r * 0.45f), size = Size(r * 3.6f, r * 0.9f), style = Stroke(r * 0.16f), alpha = 0.9f * a)
    }
}

/** A five-pointed star path; [inner] is the inner radius as a share of [r]. */
internal fun star5(c: Offset, r: Float, inner: Float = 0.45f, rot: Float = 0f, into: Path = Path()): Path = into.apply {
    reset()
    for (i in 0 until 10) {
        val ang = -PI.toFloat() / 2f + rot + i * PI.toFloat() / 5f
        val rr = if (i % 2 == 0) r else r * inner
        val p = Offset(c.x + cos(ang) * rr, c.y + sin(ang) * rr)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** A telescope on a tripod, pointed up and right, in silhouette. */
internal fun DrawScope.telescope(base: Offset, s: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val head = Offset(base.x, base.y - s * 0.55f)
    for (dx in listOf(-0.3f, 0f, 0.28f)) drawLine(color, head, Offset(base.x + dx * s, base.y), strokeWidth = s * 0.04f, cap = StrokeCap.Round, alpha = a)
    rotate(-35f, pivot = head) {
        drawRoundRect(color, topLeft = Offset(head.x - s * 0.25f, head.y - s * 0.08f), size = Size(s * 0.8f, s * 0.16f), cornerRadius = CornerRadius(s * 0.04f), alpha = a)
        drawRect(color, topLeft = Offset(head.x + s * 0.5f, head.y - s * 0.1f), size = Size(s * 0.1f, s * 0.2f), alpha = a)
    }
}

// ---------------- Desert ----------------

/** A pyramid standing on [base], lit on the left face and shaded on the right. */
internal fun DrawScope.pyramid(base: Offset, w: Float, h: Float, light: Color, shade: Color, alpha: Float) {
    val a = a01(alpha)
    val apex = Offset(base.x + w * 0.08f, base.y - h)
    drawPath(Path().apply { moveTo(base.x - w / 2f, base.y); lineTo(apex.x, apex.y); lineTo(base.x + w * 0.12f, base.y); close() }, light, alpha = a)
    drawPath(Path().apply { moveTo(base.x + w * 0.12f, base.y); lineTo(apex.x, apex.y); lineTo(base.x + w / 2f, base.y); close() }, shade, alpha = a)
    val rows = 6
    for (i in 1 until rows) {
        val f = i / rows.toFloat()
        val y = base.y - h * f
        val lx = base.x - w / 2f + (apex.x - (base.x - w / 2f)) * f
        val rx = base.x + w / 2f + (apex.x - (base.x + w / 2f)) * f
        drawLine(Color.Black, Offset(lx, y), Offset(rx, y), strokeWidth = h * 0.012f, alpha = 0.12f * a)
    }
}

/** A camel walking right in silhouette, [s] about its height. */
internal fun DrawScope.camel(base: Offset, s: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val step = sin(t * 2.4f)
    for ((i, x) in listOf(-0.28f, -0.16f, 0.16f, 0.28f).withIndex()) {
        val swing = (if (i % 2 == 0) step else -step) * s * 0.06f
        drawLine(color, Offset(base.x + x * s, base.y - s * 0.5f), Offset(base.x + x * s + swing, base.y), strokeWidth = s * 0.05f, cap = StrokeCap.Round, alpha = a)
    }
    drawOval(color, topLeft = Offset(base.x - s * 0.36f, base.y - s * 0.72f), size = Size(s * 0.72f, s * 0.3f), alpha = a)
    drawCircle(color, radius = s * 0.16f, center = Offset(base.x - s * 0.05f, base.y - s * 0.74f), alpha = a)
    drawPath(Path().apply {
        moveTo(base.x + s * 0.3f, base.y - s * 0.6f)
        quadraticTo(base.x + s * 0.48f, base.y - s * 0.62f, base.x + s * 0.48f, base.y - s * 0.9f)
    }, color, alpha = a, style = Stroke(s * 0.09f, cap = StrokeCap.Round))
    drawOval(color, topLeft = Offset(base.x + s * 0.44f, base.y - s * 0.97f), size = Size(s * 0.2f, s * 0.1f), alpha = a)
}

/** A palm tree whose fronds sway with [t]. */
internal fun DrawScope.palm(base: Offset, h: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val top = Offset(base.x + h * 0.12f, base.y - h)
    drawPath(Path().apply { moveTo(base.x, base.y); quadraticTo(base.x + h * 0.02f, base.y - h * 0.6f, top.x, top.y) }, color, alpha = a, style = Stroke(h * 0.06f, cap = StrokeCap.Round))
    for (i in 0 until 6) {
        val ang = -PI.toFloat() + i * PI.toFloat() / 5f + sin(t * 1.2f + i) * 0.08f
        val tip = top + Offset(cos(ang), sin(ang) * 0.6f + 0.35f) * (h * 0.42f)
        drawPath(Path().apply {
            moveTo(top.x, top.y)
            quadraticTo((top.x + tip.x) / 2f, top.y - h * 0.12f, tip.x, tip.y)
        }, color, alpha = a, style = Stroke(h * 0.05f, cap = StrokeCap.Round))
    }
}

// ---------------- Maps ----------------

/** A globe with drifting land and a grid; [spin] slides the land around. */
internal fun DrawScope.globe(c: Offset, r: Float, spin: Float, alpha: Float) {
    val a = a01(alpha)
    val ball = Path().apply { addOval(Rect(c, r)) }
    drawCircle(radialBrush(listOf(Color(0xFF4FC3FF), Color(0xFF0B4A8A)), center = c - Offset(r * 0.35f, r * 0.35f), radius = r * 1.6f), radius = r, center = c, alpha = a)
    clipPath(ball) {
        val land = Color(0xFF5FCF7A)
        val blobs = listOf(Triple(0.1f, -0.35f, 0.42f), Triple(0.45f, 0.25f, 0.3f), Triple(0.75f, -0.1f, 0.36f), Triple(0.3f, 0.6f, 0.2f))
        for ((bx, by, br) in blobs) {
            for (k in 0..1) {
                val x = c.x + ((((bx + spin + k) % 2f) + 2f) % 2f - 1f) * r * 2f
                drawOval(land, topLeft = Offset(x - br * r, c.y + by * r - br * r * 0.7f), size = Size(br * r * 2f, br * r * 1.4f), alpha = a)
                drawOval(land, topLeft = Offset(x - br * r * 0.4f, c.y + by * r - br * r * 1.1f), size = Size(br * r * 1.1f, br * r), alpha = a)
            }
        }
        for (i in -2..2) drawOval(Color.White, topLeft = Offset(c.x - r * abs(cos(i * 0.5f)), c.y + i * r * 0.36f - r * 0.02f), size = Size(r * 2f * abs(cos(i * 0.5f)), r * 0.04f), alpha = 0.18f * a)
        for (i in 0 until 4) {
            val k = (((spin * 0.5f + i / 4f) % 1f) + 1f) % 1f
            val wv = r * abs(cos(k * PI.toFloat()))
            drawOval(Color.White, topLeft = Offset(c.x - wv, c.y - r), size = Size(wv * 2f, r * 2f), alpha = 0.12f * a, style = Stroke(r * 0.02f))
        }
        drawCircle(Color.Black, radius = r * 1.1f, center = c + Offset(r * 0.6f, r * 0.5f), alpha = 0.18f * a)
    }
    drawCircle(Color.White, radius = r, center = c, alpha = 0.3f * a, style = Stroke(r * 0.03f))
}

/** A map pin standing on [tip]. */
internal fun DrawScope.mapPin(tip: Offset, r: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val head = Offset(tip.x, tip.y - r * 1.6f)
    drawPath(Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x - r * 0.4f, tip.y - r * 0.6f, head.x - r, head.y + r * 0.4f, head.x - r, head.y)
        cubicTo(head.x - r, head.y - r * 1.35f, head.x + r, head.y - r * 1.35f, head.x + r, head.y)
        cubicTo(head.x + r, head.y + r * 0.4f, tip.x + r * 0.4f, tip.y - r * 0.6f, tip.x, tip.y)
        close()
    }, color, alpha = a)
    drawCircle(Color.White, radius = r * 0.38f, center = head, alpha = a)
}

/** A compass rose turned [rot] degrees. */
internal fun DrawScope.compassRose(c: Offset, r: Float, rot: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    rotate(rot, pivot = c) {
        for (i in 0 until 8) {
            val long = i % 2 == 0
            val ang = i * TAU / 8f - PI.toFloat() / 2f
            val tip = c + Offset(cos(ang), sin(ang)) * (if (long) r else r * 0.55f)
            val side = Offset(-sin(ang), cos(ang)) * (r * 0.14f)
            drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(c.x + side.x, c.y + side.y); lineTo(c.x - side.x, c.y - side.y); close() }, if (i == 0) Color(0xFFFF5A4E) else color, alpha = a)
        }
        drawCircle(color, radius = r * 0.75f, center = c, alpha = 0.6f * a, style = Stroke(r * 0.03f))
    }
}

// ---------------- Tech ----------------

/** A chip with pins on every side and a little glowing light. */
internal fun DrawScope.chip(c: Offset, w: Float, t: Float, alpha: Float) {
    val a = a01(alpha)
    val pins = 5
    for (i in 0 until pins) {
        val f = (i + 0.5f) / pins - 0.5f
        for (side in listOf(-1f, 1f)) {
            drawRect(Color(0xFFD8C27A), topLeft = Offset(c.x + f * w - w * 0.04f, c.y + side * w * 0.5f - (if (side < 0) w * 0.14f else 0f)), size = Size(w * 0.08f, w * 0.14f), alpha = a)
            drawRect(Color(0xFFD8C27A), topLeft = Offset(c.x + side * w * 0.5f - (if (side < 0) w * 0.14f else 0f), c.y + f * w - w * 0.04f), size = Size(w * 0.14f, w * 0.08f), alpha = a)
        }
    }
    drawRoundRect(Color(0xFF15161B), topLeft = Offset(c.x - w / 2f, c.y - w / 2f), size = Size(w, w), cornerRadius = CornerRadius(w * 0.08f), alpha = a)
    drawRoundRect(Color(0xFF2EFFB0), topLeft = Offset(c.x - w / 2f, c.y - w / 2f), size = Size(w, w), cornerRadius = CornerRadius(w * 0.08f), alpha = 0.35f * a, style = Stroke(w * 0.03f))
    val blink = 0.5f + 0.5f * sin(t * 4f + c.x)
    glow(Offset(c.x + w * 0.28f, c.y - w * 0.28f), w * 0.3f, Color(0xFF2EFFB0), 0.6f * a * blink)
    drawCircle(Color(0xFF2EFFB0), radius = w * 0.06f, center = Offset(c.x + w * 0.28f, c.y - w * 0.28f), alpha = a * (0.4f + 0.6f * blink))
}

// ---------------- Nature ----------------

/** A leaf with a vein, pointing along +x. */
internal fun DrawScope.leaf(c: Offset, r: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawPath(Path().apply {
        moveTo(c.x - r, c.y)
        quadraticTo(c.x, c.y - r * 0.75f, c.x + r, c.y)
        quadraticTo(c.x, c.y + r * 0.75f, c.x - r, c.y)
        close()
    }, color, alpha = a)
    drawLine(lerpC(color, Color.Black, 0.35f), Offset(c.x - r * 1.2f, c.y), Offset(c.x + r * 0.8f, c.y), strokeWidth = r * 0.08f, cap = StrokeCap.Round, alpha = a)
}

/** A pine tree in silhouette. */
internal fun DrawScope.pine(base: Offset, h: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawRect(color, topLeft = Offset(base.x - h * 0.03f, base.y - h * 0.15f), size = Size(h * 0.06f, h * 0.15f), alpha = a)
    for (i in 0 until 3) {
        val top = base.y - h * (0.45f + i * 0.25f)
        val half = h * (0.3f - i * 0.07f)
        drawPath(Path().apply {
            moveTo(base.x, top - h * 0.18f)
            lineTo(base.x + half, base.y - h * (0.12f + i * 0.25f))
            lineTo(base.x - half, base.y - h * (0.12f + i * 0.25f))
            close()
        }, color, alpha = a)
    }
}

/** A round leafy tree. */
internal fun DrawScope.leafyTree(base: Offset, h: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawRect(lerpC(color, Color(0xFF3A2410), 0.5f), topLeft = Offset(base.x - h * 0.05f, base.y - h * 0.45f), size = Size(h * 0.1f, h * 0.45f), alpha = a)
    drawCircle(color, radius = h * 0.3f, center = Offset(base.x, base.y - h * 0.65f), alpha = a)
    drawCircle(color, radius = h * 0.22f, center = Offset(base.x - h * 0.22f, base.y - h * 0.52f), alpha = a)
    drawCircle(color, radius = h * 0.22f, center = Offset(base.x + h * 0.22f, base.y - h * 0.5f), alpha = a)
}

/** A fern frond curling up from [base]; [t] sways it. */
internal fun DrawScope.fern(base: Offset, h: Float, t: Float, color: Color, alpha: Float, lean: Float = 1f) {
    val a = a01(alpha)
    val sway = sin(t * 1.1f + base.x) * 0.06f
    var prev = base
    for (i in 1..9) {
        val f = i / 9f
        val p = Offset(base.x + (lean * 0.35f + sway) * h * f * f, base.y - h * f)
        drawLine(color, prev, p, strokeWidth = h * 0.025f, cap = StrokeCap.Round, alpha = a)
        val len = h * 0.22f * (1f - f * 0.8f)
        drawLine(color, p, p + Offset(-len, -len * 0.3f), strokeWidth = h * 0.02f, cap = StrokeCap.Round, alpha = a)
        drawLine(color, p, p + Offset(len, -len * 0.3f), strokeWidth = h * 0.02f, cap = StrokeCap.Round, alpha = a)
        prev = p
    }
}

// ---------------- Sea ----------------

/** A fish swimming right ([facing] 1) or left (-1), tail wagging with [t]. */
internal fun DrawScope.fish(c: Offset, r: Float, facing: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val f = if (facing < 0f) -1f else 1f
    val wag = sin(t * 9f) * r * 0.25f
    drawPath(Path().apply {
        moveTo(c.x - f * r * 0.8f, c.y)
        lineTo(c.x - f * r * 1.35f, c.y - r * 0.5f + wag)
        lineTo(c.x - f * r * 1.35f, c.y + r * 0.5f + wag)
        close()
    }, lerpC(color, Color.Black, 0.15f), alpha = a)
    drawOval(color, topLeft = Offset(c.x - r, c.y - r * 0.55f), size = Size(r * 2f, r * 1.1f), alpha = a)
    drawLine(Color.White, Offset(c.x - f * r * 0.1f, c.y - r * 0.5f), Offset(c.x - f * r * 0.1f, c.y + r * 0.5f), strokeWidth = r * 0.22f, alpha = 0.7f * a)
    drawCircle(Color.White, radius = r * 0.18f, center = Offset(c.x + f * r * 0.55f, c.y - r * 0.12f), alpha = a)
    drawCircle(Color(0xFF15161B), radius = r * 0.09f, center = Offset(c.x + f * r * 0.58f, c.y - r * 0.12f), alpha = a)
}

/** A branching coral, [h] tall. */
internal fun DrawScope.coral(base: Offset, h: Float, color: Color, t: Float, alpha: Float) {
    val a = a01(alpha)
    fun branch(from: Offset, ang: Float, len: Float, depth: Int) {
        val sway = sin(t * 0.9f + from.x * 0.01f) * 0.05f
        val to = from + Offset(cos(ang + sway), sin(ang + sway)) * len
        drawLine(color, from, to, strokeWidth = len * 0.28f, cap = StrokeCap.Round, alpha = a)
        if (depth > 0) {
            branch(to, ang - 0.45f, len * 0.72f, depth - 1)
            branch(to, ang + 0.4f, len * 0.7f, depth - 1)
        } else {
            drawCircle(lerpC(color, Color.White, 0.35f), radius = len * 0.2f, center = to, alpha = a)
        }
    }
    branch(base, -PI.toFloat() / 2f, h * 0.38f, 2)
}

/** A ribbon of kelp swaying with [t]. */
internal fun DrawScope.kelp(base: Offset, h: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    var prev = base
    for (i in 1..10) {
        val f = i / 10f
        val p = Offset(base.x + sin(t * 0.8f + f * 3f + base.x * 0.02f) * h * 0.08f * f, base.y - h * f)
        drawLine(color, prev, p, strokeWidth = h * 0.05f * (1.2f - f * 0.5f), cap = StrokeCap.Round, alpha = a)
        if (i % 2 == 0) drawOval(color, topLeft = Offset(p.x, p.y - h * 0.02f), size = Size(h * 0.1f, h * 0.04f), alpha = a)
        prev = p
    }
}

// ---------------- Dinosaurs ----------------

/** A three-toed footprint pointing up, turned by the caller. */
internal fun DrawScope.dinoPrint(c: Offset, r: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    drawOval(color, topLeft = Offset(c.x - r * 0.4f, c.y - r * 0.1f), size = Size(r * 0.8f, r * 0.75f), alpha = a)
    for (ang in listOf(-0.5f, 0f, 0.5f)) {
        val dir = Offset(sin(ang), -cos(ang))
        val tip = c + dir * (r * 1.05f)
        drawLine(color, c + dir * (r * 0.2f), tip, strokeWidth = r * 0.32f, cap = StrokeCap.Round, alpha = a)
        drawPath(Path().apply {
            moveTo(tip.x + dir.y * r * 0.14f, tip.y - dir.x * r * 0.14f)
            lineTo(tip.x + dir.x * r * 0.3f, tip.y + dir.y * r * 0.3f)
            lineTo(tip.x - dir.y * r * 0.14f, tip.y + dir.x * r * 0.14f)
            close()
        }, color, alpha = a)
    }
}

/** A long-necked dinosaur walking right in silhouette, [s] about its height. */
internal fun DrawScope.sauropod(base: Offset, s: Float, t: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val step = sin(t * 1.6f)
    for ((i, x) in listOf(-0.32f, -0.18f, 0.12f, 0.26f).withIndex()) {
        val swing = (if (i % 2 == 0) step else -step) * s * 0.05f
        drawRoundRect(color, topLeft = Offset(base.x + x * s - s * 0.06f + swing, base.y - s * 0.38f), size = Size(s * 0.12f, s * 0.38f), cornerRadius = CornerRadius(s * 0.04f), alpha = a)
    }
    drawOval(color, topLeft = Offset(base.x - s * 0.45f, base.y - s * 0.62f), size = Size(s * 0.85f, s * 0.36f), alpha = a)
    val nod = sin(t * 0.9f) * s * 0.03f
    drawPath(Path().apply {
        moveTo(base.x + s * 0.28f, base.y - s * 0.52f)
        quadraticTo(base.x + s * 0.55f, base.y - s * 0.75f, base.x + s * 0.6f, base.y - s * 1.05f + nod)
    }, color, alpha = a, style = Stroke(s * 0.1f, cap = StrokeCap.Round))
    drawOval(color, topLeft = Offset(base.x + s * 0.55f, base.y - s * 1.12f + nod), size = Size(s * 0.18f, s * 0.1f), alpha = a)
    drawPath(Path().apply {
        moveTo(base.x - s * 0.4f, base.y - s * 0.5f)
        quadraticTo(base.x - s * 0.75f, base.y - s * 0.45f + sin(t * 1.2f) * s * 0.03f, base.x - s * 0.95f, base.y - s * 0.3f)
    }, color, alpha = a, style = Stroke(s * 0.08f, cap = StrokeCap.Round))
}

/** A flying reptile gliding right; [flap] -1..1 moves the wings. */
internal fun DrawScope.ptero(c: Offset, r: Float, flap: Float, color: Color, alpha: Float) {
    val a = a01(alpha)
    val lift = flap * r * 0.5f
    drawPath(Path().apply {
        moveTo(c.x - r * 1.6f, c.y - lift)
        quadraticTo(c.x - r * 0.6f, c.y - r * 0.2f - lift * 0.5f, c.x, c.y)
        quadraticTo(c.x + r * 0.6f, c.y - r * 0.2f - lift * 0.5f, c.x + r * 1.6f, c.y - lift)
        quadraticTo(c.x + r * 0.5f, c.y + r * 0.25f, c.x, c.y + r * 0.2f)
        quadraticTo(c.x - r * 0.5f, c.y + r * 0.25f, c.x - r * 1.6f, c.y - lift)
        close()
    }, color, alpha = a)
    drawPath(Path().apply {
        moveTo(c.x + r * 0.1f, c.y - r * 0.05f)
        lineTo(c.x + r * 0.7f, c.y - r * 0.2f)
        lineTo(c.x + r * 0.15f, c.y + r * 0.12f)
        close()
    }, color, alpha = a)
    drawLine(color, Offset(c.x + r * 0.2f, c.y - r * 0.12f), Offset(c.x - r * 0.15f, c.y - r * 0.45f), strokeWidth = r * 0.12f, cap = StrokeCap.Round, alpha = a)
}

/** A volcano with a glowing crater and smoke puffs rising with [t]. */
internal fun DrawScope.volcano(base: Offset, w: Float, h: Float, t: Float, alpha: Float) {
    val a = a01(alpha)
    val crater = Offset(base.x, base.y - h)
    for (i in 0 until 5) {
        val k = (((t * 0.08f + i / 5f) % 1f) + 1f) % 1f
        val p = crater + Offset(sin(k * 4f + i) * w * 0.08f + k * w * 0.2f, -k * h * 1.1f)
        drawCircle(Color(0xFF4A3A3A), radius = w * (0.06f + k * 0.16f), center = p, alpha = 0.5f * a * (1f - k))
    }
    glow(crater, w * 0.35f, Color(0xFFFF6A1A), 0.6f * a * (0.7f + 0.3f * sin(t * 2f)))
    drawPath(Path().apply {
        moveTo(base.x - w / 2f, base.y)
        lineTo(crater.x - w * 0.1f, crater.y)
        lineTo(crater.x + w * 0.1f, crater.y)
        lineTo(base.x + w / 2f, base.y)
        close()
    }, Brush.verticalGradient(listOf(Color(0xFF5A3A2E), Color(0xFF2A1A16)), startY = crater.y, endY = base.y), alpha = a)
    for (i in 0..1) {
        val side = if (i == 0) -1f else 1f
        drawPath(Path().apply {
            moveTo(crater.x + side * w * 0.04f, crater.y)
            quadraticTo(crater.x + side * w * 0.12f, crater.y + h * 0.3f, crater.x + side * w * 0.08f, crater.y + h * (0.45f + 0.05f * sin(t + i)))
        }, Color(0xFFFF6A1A), alpha = 0.85f * a, style = Stroke(w * 0.025f, cap = StrokeCap.Round))
    }
}
