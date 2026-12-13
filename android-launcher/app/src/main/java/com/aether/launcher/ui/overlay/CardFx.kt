package com.aether.launcher.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aether.launcher.data.CardExit
import com.aether.launcher.ui.fx.twinklePath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A card going away: a picture of it at [rect] (in the screen's coordinates) shattering, burning,
 * bursting into confetti and so on, drawn over the panel once the card itself has gone. Without
 * a [picture] the pieces are drawn in [color].
 */
internal class CardBurst(val kind: CardExit, val rect: Rect, val picture: ImageBitmap?, val color: Color, val seed: Int) {
    /** Seconds since it started; drawing reads it, so each new frame draws it again. */
    var age by mutableFloatStateOf(0f)

    /** How long this kind plays, seconds. */
    val life: Float = lifeOf(kind)
}

/** How long each way of going plays, seconds. */
internal fun lifeOf(kind: CardExit): Float = when (kind) {
    CardExit.SHATTER -> 1.0f
    CardExit.BURN -> 1.1f
    CardExit.POOF -> 0.75f
    CardExit.CONFETTI -> 1.2f
    CardExit.SPARKS -> 1.0f
    CardExit.FOLD -> 0.6f
    CardExit.FLING, CardExit.AUTO -> 0f
}

/** The cards going away over the notification center, each until its effect has played. */
internal class CardBursts {
    val playing = mutableStateListOf<CardBurst>()

    fun add(burst: CardBurst) {
        if (burst.life > 0f && !burst.rect.isEmpty) playing += burst
    }
}

/** Draws [bursts] over whatever it covers, moving them on each frame while any are playing. Takes no touches. */
@Composable
internal fun CardBurstLayer(bursts: CardBursts, modifier: Modifier = Modifier) {
    val busy = bursts.playing.isNotEmpty()
    LaunchedEffect(busy) {
        if (!busy) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (bursts.playing.isNotEmpty()) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                bursts.playing.forEach { it.age += dt }
                bursts.playing.removeAll { it.age >= it.life }
            }
        }
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
        for (b in bursts.playing) drawBurst(b, b.rect.translate(-origin), (b.age / b.life).coerceIn(0f, 1f))
    }
}

/** One frame of [b] at [r], [p] of the way through, 0 to 1. */
internal fun DrawScope.drawBurst(b: CardBurst, r: Rect, p: Float) {
    when (b.kind) {
        CardExit.SHATTER -> shatter(b, r, p)
        CardExit.BURN -> burn(b, r, p)
        CardExit.POOF -> poof(b, r, p)
        CardExit.CONFETTI -> confetti(b, r, p)
        CardExit.SPARKS -> sparkle(b, r, p)
        CardExit.FOLD -> fold(b, r, p)
        CardExit.FLING, CardExit.AUTO -> Unit
    }
}

/** The card's picture where it was, or a plain card in its color if there's no picture. */
private fun DrawScope.card(b: CardBurst, r: Rect, alpha: Float) {
    if (alpha <= 0f || r.width < 1f || r.height < 1f) return
    val pic = b.picture
    if (pic != null) {
        drawImage(
            pic,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(pic.width, pic.height),
            dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()),
            dstSize = IntSize(r.width.roundToInt().coerceAtLeast(1), r.height.roundToInt().coerceAtLeast(1)),
            alpha = alpha.coerceIn(0f, 1f),
        )
    } else {
        drawRoundRect(b.color.copy(alpha = 0.35f * alpha.coerceIn(0f, 1f)), r.topLeft, r.size, CornerRadius(18f * density))
    }
}

/** The card breaks into glass triangles that fly apart and fall, each carrying its piece of the card. */
private fun DrawScope.shatter(b: CardBurst, r: Rect, p: Float) {
    val d = density
    val cols = (r.width / (r.height / 2f).coerceAtLeast(1f)).roundToInt().coerceIn(3, 8)
    val rows = 3
    val cw = r.width / cols
    val ch = r.height / rows
    val rnd = Random(b.seed)
    val t = p * b.life
    val fade = (1f - p * p).coerceIn(0f, 1f)
    val center = r.center
    val piece = Path()
    for (row in 0 until rows) for (col in 0 until cols) {
        val x0 = r.left + col * cw
        val y0 = r.top + row * ch
        // Each cell splits on a diagonal, one way or the other.
        val flip = (row + col) % 2 == 0
        for (half in 0..1) {
            piece.reset()
            if (flip) {
                if (half == 0) { piece.moveTo(x0, y0); piece.lineTo(x0 + cw, y0); piece.lineTo(x0, y0 + ch) } else { piece.moveTo(x0 + cw, y0); piece.lineTo(x0 + cw, y0 + ch); piece.lineTo(x0, y0 + ch) }
            } else {
                if (half == 0) { piece.moveTo(x0, y0); piece.lineTo(x0 + cw, y0); piece.lineTo(x0 + cw, y0 + ch) } else { piece.moveTo(x0, y0); piece.lineTo(x0 + cw, y0 + ch); piece.lineTo(x0, y0 + ch) }
            }
            piece.close()
            val mid = Offset(x0 + cw * (if (half == 0) 0.35f else 0.65f), y0 + ch * (if (half == 0) 0.35f else 0.65f))
            val away = mid - center
            val len = sqrt(away.x * away.x + away.y * away.y).coerceAtLeast(1f)
            val speed = (180f + rnd.nextFloat() * 320f) * d
            val vx = away.x / len * speed + (rnd.nextFloat() - 0.5f) * 80f * d
            val vy = away.y / len * speed - (120f + rnd.nextFloat() * 160f) * d
            val spin = (rnd.nextFloat() - 0.5f) * 540f
            val dx = vx * t
            val dy = vy * t + 0.5f * 1500f * d * t * t
            withTransform({
                translate(dx, dy)
                rotate(spin * t, mid)
            }) {
                clipPath(piece) { card(b, r, fade) }
                drawPath(piece, Color.White.copy(alpha = 0.55f * fade), style = Stroke(0.8f * d))
            }
        }
    }
    // The crack of light at the start.
    if (p < 0.25f) drawRoundRect(Color.White.copy(alpha = (1f - p * 4f) * 0.8f), r.topLeft, r.size, CornerRadius(18f * d), style = Stroke(2f * d))
}

/** The card burns from the bottom up: a glowing ragged edge eats it, embers and smoke rise. */
private fun DrawScope.burn(b: CardBurst, r: Rect, p: Float) {
    val d = density
    val eased = p * p * (3f - 2f * p)
    val edge = r.bottom - (r.height + 14f * d) * eased
    val rnd = Random(b.seed)
    val phase = rnd.nextFloat() * 10f
    fun ragged(x: Float) = edge + sin(x / (9f * d) + phase) * 3.5f * d + sin(x / (4f * d) + phase * 2f) * 1.8f * d
    val left = Path().apply {
        moveTo(r.left, r.top)
        lineTo(r.right, r.top)
        var x = r.right
        while (x > r.left) {
            lineTo(x, ragged(x).coerceAtLeast(r.top))
            x -= 4f * d
        }
        lineTo(r.left, ragged(r.left).coerceAtLeast(r.top))
        close()
    }
    clipPath(left) {
        card(b, r, 1f)
        // Charring just above the flame.
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF2A1405).copy(alpha = 0.85f)), startY = edge - 18f * d, endY = edge + 4f * d),
            topLeft = Offset(r.left, edge - 18f * d),
            size = Size(r.width, 22f * d),
        )
    }
    if (edge > r.top - 6f * d) {
        val line = Path().apply {
            var x = r.left
            moveTo(x, ragged(x))
            while (x < r.right) {
                x += 4f * d
                lineTo(x.coerceAtMost(r.right), ragged(x.coerceAtMost(r.right)))
            }
        }
        val glow = (1f - p).coerceIn(0.3f, 1f)
        drawPath(line, Color(0xFFFF6A00).copy(alpha = 0.45f * glow), style = Stroke(7f * d, cap = StrokeCap.Round))
        drawPath(line, Color(0xFFFFD27A).copy(alpha = glow), style = Stroke(2f * d, cap = StrokeCap.Round))
    }
    // Embers float up from where the flame passed, then go out.
    val t = p * b.life
    repeat(28) { i ->
        val born = i / 28f * b.life * 0.8f
        val life = 0.5f + rnd.nextFloat() * 0.4f
        val x0 = r.left + rnd.nextFloat() * r.width
        val k = (t - born) / life
        if (k !in 0f..1f) return@repeat
        val y0 = r.bottom - (r.height + 14f * d) * (born / b.life).let { it * it * (3f - 2f * it) }
        val x = x0 + sin(k * 6f + i) * 6f * d
        val y = y0 - k * (50f + rnd.nextFloat() * 40f) * d
        val c = lerp(Color(0xFFFFE08A), Color(0xFFFF3D00), k)
        drawCircle(c.copy(alpha = 1f - k), radius = (1.2f + rnd.nextFloat() * 1.8f) * d * (1f - k * 0.5f), center = Offset(x, y))
    }
    // Smoke.
    repeat(6) { i ->
        val k = ((t - i * 0.12f) / 0.8f)
        if (k !in 0f..1f) return@repeat
        val c = Offset(r.left + r.width * (0.15f + 0.7f * rnd.nextFloat()), edge - k * 40f * d)
        drawCircle(Color(0xFF6A6A70).copy(alpha = 0.22f * (1f - k)), radius = (8f + k * 18f) * d, center = c)
    }
}

/** A puff of cloud and the card's gone, with a few stars. */
private fun DrawScope.poof(b: CardBurst, r: Rect, p: Float) {
    val d = density
    val grow = 1f + 0.12f * p
    val sized = Rect(r.center - Offset(r.width * grow / 2f, r.height * grow / 2f), Size(r.width * grow, r.height * grow))
    card(b, sized, 1f - p * 2.4f)
    val rnd = Random(b.seed)
    val out = 1f - (1f - p) * (1f - p)
    val cloud = lerp(Color.White, b.color, 0.18f)
    repeat(9) { i ->
        val c = Offset(r.left + r.width * (0.08f + 0.84f * i / 8f) + (rnd.nextFloat() - 0.5f) * 16f * d, r.center.y + (rnd.nextFloat() - 0.5f) * r.height * 0.6f)
        val drift = Offset((c.x - r.center.x) * 0.18f * out, -10f * d * out)
        val radius = (8f + (16f + rnd.nextFloat() * 18f) * out) * d
        val a = 0.8f * (1f - p)
        drawCircle(cloud.copy(alpha = a), radius, c + drift)
        drawCircle(cloud.copy(alpha = a * 0.8f), radius * 0.7f, c + drift + Offset(radius * 0.6f, -radius * 0.25f))
        drawCircle(cloud.copy(alpha = a * 0.8f), radius * 0.6f, c + drift + Offset(-radius * 0.55f, radius * 0.1f))
    }
    if (p < 0.6f) {
        val tw = Path()
        repeat(5) { i ->
            val k = p / 0.6f
            val c = r.center + Offset(cos(i * 1.26f) * r.width * 0.45f * k, sin(i * 1.26f) * r.height * 0.7f * k)
            drawPath(twinklePath(c, 5f * d * sin(k * PI.toFloat()), into = tw), Color.White, alpha = 1f - k)
        }
    }
}

/** The card bursts into confetti that flutters down. */
private fun DrawScope.confetti(b: CardBurst, r: Rect, p: Float) {
    val d = density
    val shrink = 1f - 0.15f * p
    card(b, Rect(r.center - Offset(r.width * shrink / 2f, r.height * shrink / 2f), Size(r.width * shrink, r.height * shrink)), 1f - p * 4f)
    val rnd = Random(b.seed)
    val colors = listOf(b.color, Color(0xFFFF5C8A), Color(0xFFFFD84F), Color(0xFF4FD8FF), Color(0xFF8CFF6B), Color(0xFFB78CFF))
    val t = p * b.life
    val fade = if (p > 0.7f) (1f - p) / 0.3f else 1f
    repeat(44) { i ->
        val from = Offset(r.left + rnd.nextFloat() * r.width, r.top + rnd.nextFloat() * r.height)
        val vx = (from.x - r.center.x) / (r.width / 2f).coerceAtLeast(1f) * (160f + rnd.nextFloat() * 220f) * d
        val vy = -(220f + rnd.nextFloat() * 380f) * d
        val drag = 1f / (1f + t * 1.5f)
        val pos = from + Offset(vx * t * drag, vy * t * drag + 0.5f * 900f * d * t * t)
        val spin = rnd.nextFloat() * 10f + t * (6f + rnd.nextFloat() * 8f)
        val w = 7f * d * abs(cos(spin)).coerceAtLeast(0.15f)
        withTransform({ rotate(Math.toDegrees(spin.toDouble()).toFloat() % 360f, pos) }) {
            drawRect(colors[i.mod(colors.size)].copy(alpha = fade), topLeft = pos - Offset(w / 2f, 1.75f * d), size = Size(w, 3.5f * d))
        }
    }
}

/** The card melts into sparkles that twinkle and drift up. */
private fun DrawScope.sparkle(b: CardBurst, r: Rect, p: Float) {
    val d = density
    card(b, r, 1f - p * 1.8f)
    val rnd = Random(b.seed)
    val tw = Path()
    repeat(32) { i ->
        val start = rnd.nextFloat() * 0.45f
        val k = ((p - start) / 0.55f)
        val c = Offset(r.left + rnd.nextFloat() * r.width, r.top + rnd.nextFloat() * r.height)
        val radius = (3f + rnd.nextFloat() * 5f) * d
        if (k !in 0f..1f) return@repeat
        val size = radius * sin(k * PI.toFloat())
        val color = if (i % 3 == 0) b.color else Color.White
        drawPath(twinklePath(c - Offset(0f, k * 26f * d), size, into = tw), color, alpha = (1f - k * 0.6f).coerceIn(0f, 1f))
    }
}

/** The card folds shut from the bottom and is gone. */
private fun DrawScope.fold(b: CardBurst, r: Rect, p: Float) {
    val d = density
    val eased = p * p
    val h = r.height * (1f - eased)
    val w = r.width * (1f - 0.08f * eased)
    val folded = Rect(Offset(r.center.x - w / 2f, r.top), Size(w, h.coerceAtLeast(1f)))
    card(b, folded, 1f - eased * 0.6f)
    drawRect(Color.Black.copy(alpha = 0.45f * eased), folded.topLeft, folded.size)
    if (h > 1f) drawLine(Color.White.copy(alpha = 0.5f * (1f - p)), Offset(folded.left, folded.bottom), Offset(folded.right, folded.bottom), strokeWidth = 1.2f * d)
}
