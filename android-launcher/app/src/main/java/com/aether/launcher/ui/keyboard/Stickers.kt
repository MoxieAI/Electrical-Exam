package com.aether.launcher.ui.keyboard

import android.content.Context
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.aether.launcher.R
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.theme.ChromeMaterial
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * What a GIF or sticker says, and how the buddy acts it out. All drawn here, from your own buddy
 * and the others in the cast: nothing is fetched, so they work with no connection and no account.
 */
enum class Moment(val caption: String, val label: String, val words: String, val top: Long, val bottom: Long) {
    HI("Hi!", "Hi", "hi hello hey wave yo", 0xFF64B5FF, 0xFFBDEBFF),
    LOVE("Love you", "Love", "love heart kiss cute babe", 0xFFFF6FA8, 0xFFFFD0E4),
    LOL("LOL", "LOL", "lol haha laugh funny lmao", 0xFFFFC53D, 0xFFFFF1B8),
    WOW("Wow", "Wow", "wow omg shock surprised what", 0xFF8C6BFF, 0xFFD9CCFF),
    YAY("Yay!", "Yay", "yay happy excited celebrate dance", 0xFFFF9A3D, 0xFFFFE0B8),
    CONGRATS("Congrats!", "Congrats", "congrats congratulations party win proud", 0xFF33C48D, 0xFFC4F5DF),
    THANKS("Thank you", "Thanks", "thanks thank you grateful appreciate ty", 0xFF4FC3C9, 0xFFCDF3F4),
    SORRY("Sorry", "Sorry", "sorry oops apology my bad", 0xFF8E9BB0, 0xFFDCE2EC),
    MISS_YOU("Miss you", "Miss you", "miss sad lonely", 0xFF6F86D6, 0xFFD3DCF7),
    MORNING("Good morning", "Morning", "good morning sun wake gm", 0xFFFFB347, 0xFFFFF3C4),
    NIGHT("Good night", "Night", "good night sleep tired bed gn", 0xFF1D2357, 0xFF4B4F9A),
    OMW("On my way", "On my way", "omw on my way coming walk late", 0xFF57B0E8, 0xFFE2F4FF),
    CALL_ME("Call me!", "Call me", "call phone ring", 0xFF3DD6A8, 0xFFD2FBEF),
    HUNGRY("Hungry", "Hungry", "hungry food eat lunch dinner snack", 0xFFFF7A59, 0xFFFFDCCF),
    BIRTHDAY("Happy birthday", "Birthday", "happy birthday bday cake party", 0xFFFF6FB1, 0xFFFFE3B3),
    NO_WAY("No way", "No way", "no nope never no way", 0xFFE5484D, 0xFFFFD3D3),
    LETS_GO("Let's go!", "Let's go", "lets go hype fire lit", 0xFFFF5A36, 0xFFFFC13D),
    BUSY("Busy", "Busy", "busy work hurry brb", 0xFF607D8B, 0xFFCFD8DC),
    ;

    fun matches(query: String): Boolean {
        val q = query.lowercase().trim()
        return q.isEmpty() || words.split(' ').any { it.startsWith(q) } || caption.lowercase().contains(q)
    }
}

/** A buddy in a GIF or a sticker pack. */
data class Actor(val species: BuddySpecies, val art: BuddyArt)

/** The cast the GIFs and stickers come in, after your own buddy. */
val GUESTS = listOf(BuddySpecies.MERC, BuddySpecies.BUBBS, BuddySpecies.LUNA, BuddySpecies.KIT, BuddySpecies.BOBA, BuddySpecies.NIGHT_BUNNY)

/** How long a GIF runs before it loops, seconds. */
const val GIF_LOOP = 2f

/** A GIF's picture, wide like the ones you're used to; stickers are square. */
const val GIF_W = 320
const val GIF_H = 240
const val STICKER = 320

/** The bold caption font, loaded once. */
object CaptionFont {
    @Volatile
    private var face: Typeface? = null

    fun get(context: Context): Typeface = face ?: (runCatching { ResourcesCompat.getFont(context, R.font.clock_luckiest_guy) }.getOrNull() ?: Typeface.DEFAULT_BOLD).also { face = it }
}

/**
 * Draws [moment] at [t] seconds with [actor]: a GIF (a little scene behind it) or a sticker (a
 * round badge, see-through around it). Everything is sized from the space it's drawn in, so the
 * same art fills a tile in the keyboard and a picture sent in a chat.
 */
fun DrawScope.drawMoment(
    moment: Moment,
    actor: Actor,
    material: ChromeMaterial,
    accent: Color,
    t: Float,
    gif: Boolean,
    face: Typeface,
) {
    val w = size.width
    val h = size.height
    val u = size.minDimension / 160f
    val top = Color(moment.top)
    val bottom = Color(moment.bottom)
    val loop = (t % GIF_LOOP) / GIF_LOOP
    val wave = (2f * PI * loop).toFloat()
    if (gif) {
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        // Soft light in the corner.
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), center = Offset(w * 0.85f, h * 0.15f), radius = w * 0.5f), radius = w * 0.5f, center = Offset(w * 0.85f, h * 0.15f))
    } else {
        val r = size.minDimension * 0.47f
        val c = center
        drawCircle(Color.Black.copy(alpha = 0.18f), radius = r, center = c + Offset(0f, 3f * u))
        drawCircle(Color.White, radius = r, center = c)
        drawCircle(Brush.verticalGradient(listOf(lerp(top, Color.White, 0.35f), bottom), startY = c.y - r, endY = c.y + r), radius = r - 5f * u, center = c)
    }

    val floor = h * (if (gif) 0.9f else 0.86f)
    var x = w / 2f
    var lift = 0f
    var sx = 1f
    var sy = 1f
    var tilt = 0f
    var facing = 1f
    var walking = false
    var napping = false
    var buddySize = 1f
    when (moment) {
        Moment.HI -> tilt = sin(wave * 2f) * 10f
        Moment.LOVE -> sy = 1f + 0.04f * sin(wave * 2f)
        Moment.LOL -> {
            x += sin(wave * 6f) * 3f * u
            tilt = sin(wave * 3f) * 8f
        }
        Moment.WOW -> {
            val k = 1f + 0.08f * abs(sin(wave * 2f))
            sx = k
            sy = k
        }
        Moment.YAY, Moment.LETS_GO -> lift = abs(sin(wave * (if (moment == Moment.LETS_GO) 3f else 2f))) * 18f * u
        Moment.CONGRATS, Moment.BIRTHDAY -> lift = abs(sin(wave * 2f)) * 10f * u
        Moment.THANKS -> {
            val bow = (sin(wave * 2f) + 1f) / 2f
            sy = 1f - 0.12f * bow
            tilt = 12f * bow
        }
        Moment.SORRY -> {
            buddySize = 0.88f
            tilt = -6f + sin(wave) * 2f
        }
        Moment.MISS_YOU -> tilt = sin(wave) * 4f
        Moment.MORNING -> sy = 1f + 0.08f * ((sin(wave * 2f) + 1f) / 2f)
        Moment.NIGHT -> napping = true
        Moment.OMW, Moment.BUSY -> {
            walking = true
            val span = w * 0.8f
            x = w * 0.1f + span * loop
            if (moment == Moment.BUSY) x = w * 0.1f + span * ((loop * 2f) % 1f)
        }
        Moment.CALL_ME -> tilt = sin(wave * 4f) * 4f
        Moment.HUNGRY -> {
            x = w * 0.38f
            sy = 1f + 0.05f * sin(wave * 4f)
        }
        Moment.NO_WAY -> facing = if (sin(wave * 4f) > 0f) 1f else -1f
    }

    // Behind the buddy.
    when (moment) {
        Moment.MORNING -> drawSun(Offset(w * 0.5f, floor - 70f * u), 26f * u, wave)
        Moment.NIGHT -> drawNight(w, h, u, wave)
        Moment.WOW -> drawBurst(Offset(x, floor - 40f * u), 70f * u, wave, Color.White.copy(alpha = 0.55f))
        Moment.LETS_GO -> drawFlames(w, floor, u, wave)
        Moment.OMW, Moment.BUSY -> {
            drawLine(Color.White.copy(alpha = 0.6f), Offset(0f, floor + 2f * u), Offset(w, floor + 2f * u), strokeWidth = 2f * u)
            for (i in 0 until 3) {
                val y = floor - (14f + i * 12f) * u
                drawLine(Color.White.copy(alpha = 0.7f), Offset(x - 50f * u - i * 6f * u, y), Offset(x - 30f * u, y), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            }
        }
        else -> Unit
    }

    // The buddy.
    val scale = (size.minDimension * 0.5f * buddySize) / (56f * density)
    val feet = Offset(x, floor - lift)
    drawOval(Color.Black.copy(alpha = 0.18f), topLeft = Offset(x - 24f * u, floor - 3f * u), size = Size(48f * u, 7f * u))
    withTransform({
        scale(sx, sy, pivot = feet)
        rotate(tilt, pivot = feet - Offset(0f, 30f * u))
    }) {
        drawBuddyAt(
            actor.species, actor.art, material, feet.x, feet.y, t, accent,
            scale = scale, walking = walking, facing = facing, napping = napping,
            happy = if (moment == Moment.SORRY || moment == Moment.MISS_YOU || napping) 0f else 1f,
        )
    }
    val head = Offset(x, floor - lift - 70f * u * buddySize)

    // In front of the buddy.
    when (moment) {
        Moment.HI -> for (i in 0 until 3) {
            // Wave lines beside its raised side.
            val r = (34f + 4f * sin(wave * 2f)) * u * (1f + i * 0.25f)
            drawArc(Color.White, -60f + i * 20f, 30f, false, topLeft = head + Offset(20f * u, -10f * u) - Offset(r, r), size = Size(r * 2f, r * 2f), style = Stroke(2.5f * u, cap = StrokeCap.Round))
        }
        Moment.LOVE -> for (i in 0 until 6) {
            val k = (loop + i / 6f) % 1f
            val p = Offset(w * (0.15f + 0.7f * ((i * 37) % 10) / 10f) + sin(k * 6f + i) * 8f * u, h * (0.95f - k * 0.85f))
            drawHeart(p, (7f + 4f * (i % 3)) * u, Color(0xFFFF2E63).copy(alpha = 1f - k * 0.6f))
        }
        Moment.LOL -> for (i in 0 until 4) {
            val k = (loop * 2f + i / 4f) % 1f
            val side = if (i % 2 == 0) -1f else 1f
            val p = head + Offset(side * (16f + k * 40f) * u, -6f * u + k * k * 60f * u)
            drawCircle(Color(0xFF5AC8FA), radius = 3.5f * u, center = p, alpha = 1f - k)
        }
        Moment.WOW -> for (i in 0 until 3) {
            val p = head + Offset((-40f + i * 40f) * u, (-22f - 6f * sin(wave * 2f + i)) * u)
            drawBang(p, 9f * u, Color(0xFFFFE14D))
        }
        Moment.YAY, Moment.THANKS -> for (i in 0 until 5) {
            val a = wave + i * 2f * PI.toFloat() / 5f
            val p = head + Offset(cos(a) * 50f * u, sin(a) * 22f * u - 10f * u)
            drawSparkle(p, (4f + 2.5f * sin(wave * 3f + i)) * u, if (moment == Moment.YAY) Color(0xFFFFF176) else Color.White)
        }
        Moment.CONGRATS, Moment.BIRTHDAY -> drawConfetti(w, h, u, loop)
        Moment.SORRY -> {
            val k = loop
            drawDrop(head + Offset(22f * u, -4f * u + k * 18f * u), 5f * u, Color(0xFF8FD3FF).copy(alpha = 1f - k * 0.5f))
        }
        Moment.MISS_YOU -> {
            val beat = 1f + 0.15f * abs(sin(wave * 2f))
            drawHeart(head + Offset(36f * u, -18f * u), 12f * u * beat, Color(0xFFFF6F91))
            for (i in 0 until 8) {
                val k = (loop * 2f + i / 8f) % 1f
                val p = Offset(w * ((i * 0.13f + 0.05f) % 1f), h * k)
                drawLine(Color.White.copy(alpha = 0.5f), p, p + Offset(-2f * u, 8f * u), strokeWidth = 1.4f * u)
            }
        }
        Moment.NIGHT -> for (i in 0 until 3) {
            val k = (loop + i / 3f) % 1f
            drawZ(head + Offset((18f + k * 30f) * u, (-4f - k * 40f) * u), (5f + 5f * k) * u, Color.White.copy(alpha = 1f - k))
        }
        Moment.CALL_ME -> {
            val p = head + Offset(42f * u, -6f * u)
            rotate(sin(wave * 8f) * 12f, pivot = p) { drawPhone(p, 13f * u) }
            for (i in 0 until 2) {
                val r = (18f + i * 8f + 4f * ((loop * 4f) % 1f)) * u
                drawArc(Color.White, -50f, 100f, false, topLeft = p - Offset(r, r), size = Size(r * 2f, r * 2f), style = Stroke(2f * u, cap = StrokeCap.Round))
            }
        }
        Moment.HUNGRY -> drawBowl(Offset(w * 0.72f, floor), u, wave)
        Moment.NO_WAY -> {
            val k = (sin(wave * 2f) + 1f) / 2f
            drawCross(head + Offset(-44f * u, -10f * u), (8f + 3f * k) * u, Color(0xFFE5484D))
            drawCross(head + Offset(44f * u, -10f * u), (11f - 3f * k) * u, Color(0xFFE5484D))
        }
        Moment.BUSY -> drawBolt(head + Offset(30f * u, -20f * u), 12f * u, Color(0xFFFFD54F))
        else -> Unit
    }
    if (moment == Moment.BIRTHDAY) drawCake(Offset(w * 0.8f, floor), u, wave)

    // The caption, bold with a dark edge, bouncing a little.
    val bounce = 1f + 0.05f * sin(wave * 2f)
    val big = if (moment.caption.length > 10) 22f else 28f
    caption(moment.caption, Offset(w / 2f, (if (gif) 34f else 42f) * u), big * u * bounce, face, if (moment == Moment.NIGHT) Color(0xFFFFF59D) else Color.White)
}

private fun DrawScope.caption(text: String, at: Offset, px: Float, face: Typeface, fill: Color) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = px
        textAlign = Paint.Align.CENTER
    }
    // Shrink to fit the width.
    val room = size.width * 0.9f
    val width = paint.measureText(text)
    if (width > room) paint.textSize = px * room / width
    val y = at.y + paint.textSize * 0.35f
    val native = drawContext.canvas.nativeCanvas
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = paint.textSize * 0.16f
    paint.strokeJoin = Paint.Join.ROUND
    paint.color = Color(0xFF1B1D2A).toArgb()
    native.drawText(text, at.x, y, paint)
    paint.style = Paint.Style.FILL
    paint.color = fill.toArgb()
    native.drawText(text, at.x, y, paint)
}

private fun DrawScope.drawHeart(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.7f, c.y - r * 1.4f, c.x, c.y - r * 0.45f)
        cubicTo(c.x + r * 0.7f, c.y - r * 1.4f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r * 2f)
        quadraticTo(c.x, c.y, c.x + r * 2f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r * 2f)
        quadraticTo(c.x, c.y, c.x - r * 2f, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r * 2f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawBang(c: Offset, r: Float, color: Color) {
    drawLine(Color(0xFF1B1D2A), c - Offset(0f, r * 1.6f), c + Offset(0f, r * 0.4f), strokeWidth = r * 0.9f, cap = StrokeCap.Round)
    drawLine(color, c - Offset(0f, r * 1.6f), c + Offset(0f, r * 0.4f), strokeWidth = r * 0.55f, cap = StrokeCap.Round)
    drawCircle(Color(0xFF1B1D2A), radius = r * 0.45f, center = c + Offset(0f, r * 1.3f))
    drawCircle(color, radius = r * 0.28f, center = c + Offset(0f, r * 1.3f))
}

private fun DrawScope.drawDrop(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r * 1.8f)
        cubicTo(c.x + r * 1.2f, c.y - r * 0.2f, c.x + r, c.y + r, c.x, c.y + r)
        cubicTo(c.x - r, c.y + r, c.x - r * 1.2f, c.y - r * 0.2f, c.x, c.y - r * 1.8f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawZ(c: Offset, s: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x - s, c.y - s)
        lineTo(c.x + s, c.y - s)
        lineTo(c.x - s, c.y + s)
        lineTo(c.x + s, c.y + s)
    }
    drawPath(p, color, style = Stroke(s * 0.35f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCross(c: Offset, s: Float, color: Color) {
    drawLine(color, c - Offset(s, s), c + Offset(s, s), strokeWidth = s * 0.45f, cap = StrokeCap.Round)
    drawLine(color, c + Offset(s, -s), c + Offset(-s, s), strokeWidth = s * 0.45f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBolt(c: Offset, s: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x + s * 0.2f, c.y - s * 1.4f)
        lineTo(c.x - s * 0.7f, c.y + s * 0.15f)
        lineTo(c.x, c.y + s * 0.15f)
        lineTo(c.x - s * 0.2f, c.y + s * 1.4f)
        lineTo(c.x + s * 0.7f, c.y - s * 0.15f)
        lineTo(c.x, c.y - s * 0.15f)
        close()
    }
    drawPath(p, color)
    drawPath(p, Color(0xFF1B1D2A), style = Stroke(s * 0.12f))
}

private fun DrawScope.drawPhone(c: Offset, s: Float) {
    drawRoundRect(Color(0xFF1B1D2A), c - Offset(s * 0.6f, s), Size(s * 1.2f, s * 2f), CornerRadius(s * 0.25f))
    drawRoundRect(Color(0xFF9EE7FF), c - Offset(s * 0.45f, s * 0.8f), Size(s * 0.9f, s * 1.4f), CornerRadius(s * 0.12f))
}

private fun DrawScope.drawSun(c: Offset, r: Float, wave: Float) {
    rotate(wave * 180f / PI.toFloat() / 4f, pivot = c) {
        for (i in 0 until 12) {
            val a = i * PI.toFloat() / 6f
            drawLine(Color(0xFFFFE082), c + Offset(cos(a), sin(a)) * (r * 1.3f), c + Offset(cos(a), sin(a)) * (r * 1.8f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
        }
    }
    drawCircle(Color(0xFFFFD54F), radius = r, center = c)
    drawCircle(Color(0xFFFFF59D), radius = r * 0.7f, center = c)
}

private fun DrawScope.drawNight(w: Float, h: Float, u: Float, wave: Float) {
    val moon = Offset(w * 0.8f, h * 0.24f)
    drawCircle(Color(0xFFFFF59D), radius = 16f * u, center = moon)
    drawCircle(Color(0xFF262C66), radius = 14f * u, center = moon + Offset(-7f * u, -4f * u))
    for (i in 0 until 9) {
        val p = Offset(w * ((i * 0.37f + 0.07f) % 1f), h * ((i * 0.23f + 0.05f) % 0.6f))
        val k = (sin(wave * 2f + i * 1.7f) + 1f) / 2f
        drawCircle(Color.White.copy(alpha = 0.3f + 0.7f * k), radius = (1f + 1.2f * k) * u, center = p)
    }
}

private fun DrawScope.drawBurst(c: Offset, r: Float, wave: Float, color: Color) {
    rotate(wave * 180f / PI.toFloat() / 2f, pivot = c) {
        for (i in 0 until 16) {
            val a = i * PI.toFloat() / 8f
            drawLine(color, c + Offset(cos(a), sin(a)) * (r * 0.55f), c + Offset(cos(a), sin(a)) * r, strokeWidth = r * 0.06f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawFlames(w: Float, floor: Float, u: Float, wave: Float) {
    for (i in 0 until 7) {
        val x = w * (i + 0.5f) / 7f
        val hgt = (26f + 12f * sin(wave * 3f + i * 1.3f)) * u
        val p = Path().apply {
            moveTo(x - 14f * u, floor + 6f * u)
            quadraticTo(x - 12f * u, floor - hgt * 0.5f, x, floor - hgt)
            quadraticTo(x + 12f * u, floor - hgt * 0.5f, x + 14f * u, floor + 6f * u)
            close()
        }
        drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFE14D), Color(0xFFFF5A36)), startY = floor - hgt, endY = floor), alpha = 0.85f)
    }
}

private val CONFETTI = listOf(Color(0xFFFF4D6D), Color(0xFFFFD23F), Color(0xFF3FA7FF), Color(0xFF4CD97B), Color(0xFFB66DFF))

private fun DrawScope.drawConfetti(w: Float, h: Float, u: Float, loop: Float) {
    for (i in 0 until 18) {
        val k = (loop + (i * 0.37f) % 1f) % 1f
        val p = Offset(w * ((i * 0.29f + 0.03f) % 1f) + sin(k * 9f + i) * 6f * u, h * k)
        rotate(k * 720f + i * 40f, pivot = p) {
            drawRect(CONFETTI[i % CONFETTI.size], topLeft = p - Offset(3f * u, 1.5f * u), size = Size(6f * u, 3f * u))
        }
    }
}

private fun DrawScope.drawBowl(c: Offset, u: Float, wave: Float) {
    for (i in 0 until 3) {
        val x = c.x + (i - 1) * 9f * u
        val p = Path().apply {
            moveTo(x, c.y - 26f * u)
            cubicTo(x - 6f * u, c.y - 34f * u, x + 6f * u, c.y - 40f * u + sin(wave * 2f + i) * 3f * u, x, c.y - 50f * u)
        }
        drawPath(p, Color.White.copy(alpha = 0.7f), style = Stroke(2.2f * u, cap = StrokeCap.Round))
    }
    drawArc(Color(0xFFFFFFFF), 0f, 180f, true, topLeft = c - Offset(22f * u, 36f * u), size = Size(44f * u, 36f * u))
    drawArc(Color(0xFFE57373), 0f, 180f, true, topLeft = c - Offset(19f * u, 33f * u), size = Size(38f * u, 30f * u))
    drawLine(Color(0xFFFFFFFF), c - Offset(22f * u, 18f * u), c + Offset(22f * u, -18f * u), strokeWidth = 3f * u)
}

private fun DrawScope.drawCake(c: Offset, u: Float, wave: Float) {
    drawRoundRect(Color(0xFFFFF3E0), c - Offset(20f * u, 26f * u), Size(40f * u, 26f * u), CornerRadius(4f * u))
    drawRect(Color(0xFFFF80AB), c - Offset(20f * u, 16f * u), Size(40f * u, 5f * u))
    for (i in 0 until 3) {
        val x = c.x + (i - 1) * 11f * u
        drawRect(Color(0xFF90CAF9), Offset(x - 1.5f * u, c.y - 36f * u), Size(3f * u, 10f * u))
        val f = 1f + 0.25f * sin(wave * 6f + i * 2f)
        drawDrop(Offset(x, c.y - 39f * u), 2.6f * u * f, Color(0xFFFFB300))
    }
}

/** Makes GIFs and stickers into files the keyboard can send. */
object StickerMaker {
    /** Frames a second in a GIF. */
    private const val FPS = 12

    private fun folder(context: Context): File = File(context.cacheDir, "share/stickers").apply { mkdirs() }

    private fun render(width: Int, height: Int, draw: DrawScope.() -> Unit): IntArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        // Its own scope: frames can be drawn away from the screen's thread.
        CanvasDrawScope().draw(Density(width / 160f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bitmap)), Size(width.toFloat(), height.toFloat())) { draw() }
        val px = IntArray(width * height)
        bitmap.getPixels(px, 0, width, 0, 0, width, height)
        bitmap.recycle()
        return px
    }

    /** An animated GIF of [moment] with [actor], looping. */
    fun gif(context: Context, moment: Moment, actor: Actor, material: ChromeMaterial, accent: Color): File {
        val face = CaptionFont.get(context)
        val count = (GIF_LOOP * FPS).toInt()
        val frames = List(count) { i ->
            val t = i * GIF_LOOP / count
            render(GIF_W, GIF_H) { drawMoment(moment, actor, material, accent, t, gif = true, face = face) }
        }
        val file = File(folder(context), "${moment.name.lowercase()}-${actor.species.name.lowercase()}.gif")
        file.outputStream().buffered().use { GifWriter.write(it, frames, GIF_W, GIF_H, 1000 / FPS) }
        tidy(context)
        return file
    }

    /** A sticker of [moment] with [actor]: a still PNG, see-through around the badge. */
    fun sticker(context: Context, moment: Moment, actor: Actor, material: ChromeMaterial, accent: Color): File {
        val face = CaptionFont.get(context)
        val bitmap = Bitmap.createBitmap(STICKER, STICKER, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(STICKER / 160f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bitmap)), Size(STICKER.toFloat(), STICKER.toFloat())) {
            drawMoment(moment, actor, material, accent, STILL, gif = false, face = face)
        }
        val file = File(folder(context), "sticker-${moment.name.lowercase()}-${actor.species.name.lowercase()}.png")
        file.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        tidy(context)
        return file
    }

    /** The moment in a loop a sticker is drawn at: mid-bounce, eyes open. */
    const val STILL = 0.3f

    /** Keeps the last few, so the cache doesn't grow. */
    private fun tidy(context: Context) {
        val files = folder(context).listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(24).forEach { it.delete() }
    }
}
