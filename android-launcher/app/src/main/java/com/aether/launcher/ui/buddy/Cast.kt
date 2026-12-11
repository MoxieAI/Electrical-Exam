package com.aether.launcher.ui.buddy

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.BuddySpecies.*
import com.aether.launcher.data.Sky
import com.aether.launcher.ui.theme.Materials
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.aether.launcher.ui.theme.hsv

/**
 * The cast. Every buddy is one of five shared skeletons (the Blueprint's trick for making 87
 * buddies without 87 animators): a blob, a biped with feet and hands, a four-legged critter,
 * a flyer that hovers, or an object on stick legs. The skeleton gives it its limbs and the
 * way it moves; the [Spec] gives it a body shape, colors and a signature part, drawn with a
 * [Pen] so every art style applies to all of it.
 *
 * Coordinates in specs are in body units: the body's center is (0, 0), its radius is 1 and
 * the floor is at y = 1.
 */
internal enum class Skeleton { BLOB, BIPED, CRITTER, FLYER, OBJECT }

internal class Spec(
    val skeleton: Skeleton,
    val color: Color,
    val body: Ctx.() -> Path,
    val metal: com.aether.launcher.ui.theme.ChromeMaterial? = null,
    /** Where the face sits, in body units. */
    val face: Offset = Offset(0f, -0.08f),
    val faceScale: Float = 1f,
    /** Where a hat sits (the top of the head), in body units. */
    val hat: Offset = Offset(0f, -1.12f),
    /** Flyers float this many body units above the dock. */
    val hover: Float = 0f,
    val wings: Color? = null,
    val translucent: Boolean = false,
    val noFace: Boolean = false,
    /** Eye color, when the body's own brightness would pick the wrong one. */
    val ink: Color? = null,
    val feet: Color? = null,
    /** Turns to face where it's going. */
    val mirror: Boolean = false,
    /** How fast it gets around, 1 = normal. */
    val speed: Float = 1f,
    val lazyBlink: Boolean = false,
    val rim: Color? = null,
    val rainbowRim: Boolean = false,
    /** Can melt into a puddle to travel. */
    val melts: Boolean = false,
    /** Rolls instead of hopping. */
    val rolls: Boolean = false,
    /** A face that moves with the body (a candle that melts, a mushroom that grows). */
    val faceAt: (Ctx.() -> Offset)? = null,
    val hatAt: (Ctx.() -> Offset)? = null,
    val behind: (Ctx.() -> Unit)? = null,
    val front: (Ctx.() -> Unit)? = null,
    /** Drawn over the face: a face mask, a visor glare. */
    val over: (Ctx.() -> Unit)? = null,
)

/** Everything a spec needs while it draws: the pen, the body's place and the phone's signals. */
internal class Ctx(
    val pen: Pen,
    val c: Offset,
    val r: Float,
    val t: Float,
    val look: BuddyLook,
    val s: BuddyState,
    val charging: Boolean,
    val napping: Boolean,
    val tip: Offset,
) {
    var body: Path = Path()
    val d get() = pen.d
    val scope get() = pen.scope
    val art get() = pen.art
    val battery get() = look.battery
    val unread get() = look.unread
    val night get() = look.night
    val playing get() = look.playing
    val walking get() = s.mode == Mode.HOP || s.mode == Mode.MELT
    val held get() = s.mode == Mode.HELD
    val happy get() = s.happy > 0f
    val raining get() = look.sky?.wet == true
    val cold get() = look.sky == Sky.SNOW || (look.tempC ?: 15f) < 3f
    val hot get() = (look.tempC ?: 15f) > 29f
    /** Plain drawing (glitch ghosts, soap film) only where the style isn't a strict one. */
    val freeStyle get() = art != BuddyArt.SHADOW && art != BuddyArt.ASCII && art != BuddyArt.RUBBER_HOSE && art != BuddyArt.TATTOO

    fun p(x: Float, y: Float) = Offset(c.x + x * r, c.y + y * r)
    fun u(v: Float) = v * r

    // ---- Shapes, in body units.
    fun path(block: PathBuilder.() -> Unit): Path = PathBuilder(this).apply(block).path
    fun oval(l: Float, tp: Float, rt: Float, b: Float): Path = Path().apply { addOval(Rect(c.x + l * r, c.y + tp * r, c.x + rt * r, c.y + b * r)) }
    fun circlePath(x: Float, y: Float, rad: Float): Path = Path().apply { addOval(Rect(p(x, y), rad * r)) }
    fun rbox(l: Float, tp: Float, rt: Float, b: Float, corner: Float = 0f): Path = Path().apply {
        addRoundRect(RoundRect(Rect(c.x + l * r, c.y + tp * r, c.x + rt * r, c.y + b * r), CornerRadius(corner * r)))
    }
    fun polyPath(vararg xy: Float): Path = Path().apply {
        moveTo(c.x + xy[0] * r, c.y + xy[1] * r)
        var i = 2
        while (i < xy.size) { lineTo(c.x + xy[i] * r, c.y + xy[i + 1] * r); i += 2 }
        close()
    }
    fun union(vararg paths: Path): Path = paths.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }
    fun minus(a: Path, b: Path): Path = Path.combine(PathOperation.Difference, a, b)

    // ---- Drawing, in body units.
    fun fill(path: Path, color: Color, alpha: Float = 1f, metal: Boolean = false) = pen.part(path, color, alpha, metal)
    fun dot(x: Float, y: Float, rad: Float, color: Color, alpha: Float = 1f, metal: Boolean = false) = fill(circlePath(x, y, rad), color, alpha, metal)
    fun egg(x: Float, y: Float, w: Float, h: Float, color: Color, alpha: Float = 1f, metal: Boolean = false) =
        fill(oval(x - w / 2f, y - h / 2f, x + w / 2f, y + h / 2f), color, alpha, metal)
    fun slab(l: Float, tp: Float, rt: Float, b: Float, color: Color, corner: Float = 0f, alpha: Float = 1f, metal: Boolean = false) =
        fill(rbox(l, tp, rt, b, corner), color, alpha, metal)
    fun poly(color: Color, vararg xy: Float, alpha: Float = 1f, metal: Boolean = false) = fill(polyPath(*xy), color, alpha, metal)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, w: Float = 1.2f, alpha: Float = 1f) = pen.line(p(x1, y1), p(x2, y2), color, w * d, alpha)
    fun curve(x1: Float, y1: Float, cx: Float, cy: Float, x2: Float, y2: Float, color: Color, w: Float = 1.2f, alpha: Float = 1f) =
        pen.stroke(path { m(x1, y1); q(cx, cy, x2, y2) }, color, w * d, alpha)
    fun light(x: Float, y: Float, rad: Float, color: Color, alpha: Float = 1f) = pen.light(p(x, y), rad * r, color, alpha)
    fun text(s: String, x: Float, y: Float, size: Float, color: Color, alpha: Float = 1f) = pen.text(s, p(x, y), size * r, color, alpha)
    fun rot(deg: Float, x: Float, y: Float, block: () -> Unit) = scope.rotate(deg, p(x, y)) { block() }
    fun shift(dx: Float, dy: Float, block: () -> Unit) = scope.translate(dx * r, dy * r) { block() }
    fun clip(block: () -> Unit) = scope.clipPath(body) { block() }
    /** Two ears, one each side, mirrored. */
    fun ears(color: Color, inner: Color?, x: Float = 0.55f, y: Float = -0.85f, h: Float = 0.7f, w: Float = 0.45f, tilt: Float = 12f) {
        for (side in listOf(-1f, 1f)) rot(side * tilt, side * x, y) {
            poly(color, side * (x - w / 2f), y + 0.15f, side * x, y - h, side * (x + w / 2f), y + 0.15f)
            if (inner != null) poly(inner, side * (x - w / 4f), y + 0.05f, side * x, y - h * 0.62f, side * (x + w / 4f), y + 0.05f)
        }
    }
    /** Round ears (bears, hamsters). */
    fun roundEars(color: Color, inner: Color?, x: Float = 0.62f, y: Float = -0.9f, rad: Float = 0.3f) {
        for (side in listOf(-1f, 1f)) {
            dot(side * x, y, rad, color)
            if (inner != null) dot(side * x, y, rad * 0.55f, inner)
        }
    }
}

internal class PathBuilder(private val x: Ctx) {
    val path = Path()
    private fun px(v: Float) = x.c.x + v * x.r
    private fun py(v: Float) = x.c.y + v * x.r
    fun m(a: Float, b: Float) = path.moveTo(px(a), py(b))
    fun l(a: Float, b: Float) = path.lineTo(px(a), py(b))
    fun q(cx: Float, cy: Float, a: Float, b: Float) = path.quadraticTo(px(cx), py(cy), px(a), py(b))
    fun cu(c1x: Float, c1y: Float, c2x: Float, c2y: Float, a: Float, b: Float) = path.cubicTo(px(c1x), py(c1y), px(c2x), py(c2y), px(a), py(b))
    fun z() = path.close()
}

// ---------------------------------------------------------------------------------------
// Shared shapes

private val Round: Ctx.() -> Path = { oval(-1.02f, -1.18f, 1.02f, 1f) }
private val Ball: Ctx.() -> Path = { oval(-1f, -1f, 1f, 1f) }
private val Egg: Ctx.() -> Path = {
    path {
        m(0f, -1.35f); cu(0.65f, -1.35f, 0.95f, -0.1f, 0.9f, 0.35f); cu(0.85f, 0.85f, 0.45f, 1f, 0f, 1f)
        cu(-0.45f, 1f, -0.85f, 0.85f, -0.9f, 0.35f); cu(-0.95f, -0.1f, -0.65f, -1.35f, 0f, -1.35f); z()
    }
}
private val Droplet: Ctx.() -> Path = {
    path {
        val tx = (tip.x - c.x) / r
        val ty = (tip.y - c.y) / r
        m(tx, ty)
        cu(tx + 0.22f, ty + 0.95f, 1f, -0.95f, 1f, 0f)
        cu(1f, 0.6f, 0.6f, 1f, 0f, 1f)
        cu(-0.6f, 1f, -1f, 0.6f, -1f, 0f)
        cu(-1f, -0.95f, tx - 0.22f, ty + 0.95f, tx, ty)
        z()
    }
}
private fun Ctx.ghost(top: Float = -1.25f, bottom: Float = 0.85f): Path = path {
    val wave = sin(t * 4f) * 0.08f
    m(-1f, bottom); l(-1f, top + 0.9f); cu(-1f, top - 0.05f, 1f, top - 0.05f, 1f, top + 0.9f); l(1f, bottom)
    q(0.83f, bottom + 0.25f + wave, 0.66f, bottom); q(0.5f, bottom + 0.25f - wave, 0.33f, bottom)
    q(0.17f, bottom + 0.25f + wave, 0f, bottom); q(-0.17f, bottom + 0.25f - wave, -0.33f, bottom)
    q(-0.5f, bottom + 0.25f + wave, -0.66f, bottom); q(-0.83f, bottom + 0.25f - wave, -1f, bottom); z()
}
/** A row of overlapping circles along a wave: worms and snakes. */
private fun Ctx.segments(n: Int, x0: Float, y0: Float, x1: Float, y1: Float, rad: Float, amp: Float, phase: Float): List<Offset> =
    List(n) { i ->
        val k = i / (n - 1f)
        Offset(x0 + (x1 - x0) * k, y0 + (y1 - y0) * k + sin(k * 6f + phase) * amp)
    }

private fun cycle(t: Float, period: Float) = (t % period) / period

// Palette.
private val White = Color(0xFFF7F7F2)
private val Black = Color(0xFF15161A)
private val Pink = Color(0xFFFF8FC4)
private val Gold = Color(0xFFFFC94A)
private val Red = Color(0xFFE53935)
private val Silver = Color(0xFFC8CDD4)
private val Copper = Color(0xFFB87333)
private val Orange = Color(0xFFFF8A3D)

internal fun specOf(species: BuddySpecies): Spec = specs[species.ordinal]

private val specs: List<Spec> by lazy { BuddySpecies.entries.map { buildSpec(it) } }

@Suppress("LongMethod", "CyclomaticComplexMethod")
private fun buildSpec(species: BuddySpecies): Spec = when (species) {
    // ---------------- Chrome Crew
    DRIP -> Spec(Skeleton.BLOB, Color(0xFFC8D0DA), Droplet, melts = true)
    VOLT -> Spec(
        Skeleton.BLOB, Color(0xFFFFE14D), Round, metal = Materials.Volt,
        front = {
            poly(Color(0xFFFFE14D), 0.05f, -1.15f, -0.3f, -1.75f, 0.02f, -1.62f, -0.12f, -2.25f, 0.42f, -1.45f, 0.12f, -1.55f, 0.3f, -1.12f)
            val rate = when { charging -> 14f; battery < 15 -> 1.5f; else -> 5f }
            val tick = (t * rate).toInt()
            if (hash(tick) < 0.4f) {
                val a = (tick % 12) * 0.52f
                val p0 = Offset(cos(a) * 1.1f, sin(a) * 1.1f)
                val p1 = Offset(cos(a) * 1.6f, sin(a) * 1.6f)
                val mid = (p0 + p1) / 2f + Offset(0.15f, -0.1f)
                line(p0.x, p0.y, mid.x, mid.y, Color(0xFF9FF0FF), 1.4f)
                line(mid.x, mid.y, p1.x, p1.y, Color(0xFF9FF0FF), 1.4f)
            }
        },
    )
    MERC -> Spec(
        Skeleton.BLOB, Color(0xFFB8C2CC), Droplet, metal = Materials.LiquidChrome, melts = true,
        behind = { curve(0.75f, 0.75f, 1.6f, 0.6f, 1.35f, -0.35f + sin(t * 2f) * 0.15f, Color(0xFF9AA4AE), 3f) },
        front = {
            for (side in listOf(-1f, 1f)) poly(Color(0xFFB8C2CC), side * 0.95f, -0.25f, side * 0.85f, -1.0f, side * 0.4f, -0.72f, metal = true)
            for (side in listOf(-1f, 1f)) {
                line(side * 0.55f, 0.22f, side * 1.15f, 0.1f, Black, 0.7f, 0.6f)
                line(side * 0.55f, 0.3f, side * 1.15f, 0.36f, Black, 0.7f, 0.6f)
            }
            for (i in 0 until 3) {
                val a = t * 1.6f + i * 2.1f
                dot(cos(a) * 1.5f, sin(a) * 0.5f - 0.3f, 0.16f, Silver, metal = true)
            }
        },
    )
    GLITCHY -> Spec(
        Skeleton.FLYER, Color(0xFF7DF9FF), { ghost() }, metal = Materials.Holo, hover = 0.35f, rainbowRim = true,
        behind = {
            if (freeStyle) {
                val tick = (t * 8f).toInt()
                val tear = if (hash(tick) < 0.08f) 3.5f else 1f
                scope.translate(-2f * d * tear, 0f) { scope.drawPath(body, Color(0xFFFF2BD6).copy(alpha = 0.5f)) }
                scope.translate(2f * d * tear, 0f) { scope.drawPath(body, Color(0xFF2BF0FF).copy(alpha = 0.5f)) }
            }
        },
    )
    LIL_CROWN -> Spec(
        Skeleton.BIPED, Color(0xFFFFD54A), Round, metal = Materials.DripGold, hat = Offset(0f, -1.7f),
        front = {
            poly(Gold, -0.55f, -1.02f, -0.65f, -1.65f, -0.25f, -1.33f, 0f, -1.77f, 0.25f, -1.33f, 0.65f, -1.65f, 0.55f, -1.02f, metal = true)
            dot(0f, -1.2f, 0.1f, Color(0xFFFF3D6E))
            if (unread == 0 && happy) light(0f, -1.85f, 0.12f, Gold)
        },
    )
    BUBBS -> Spec(
        Skeleton.BLOB, Color(0xFF9EE7FF), {
            val k = 1f + unread.coerceAtMost(20) * 0.012f
            oval(-1.02f * k, 1f - 2.18f * k, 1.02f * k, 1f)
        },
        metal = Materials.Holo, translucent = true, rainbowRim = true,
        front = {
            if (freeStyle) scope.drawPath(
                body,
                androidx.compose.ui.graphics.Brush.sweepGradient(List(7) { hsv((t * 80f + it * 60f) % 360f, 0.6f, 1f) }, center = c),
                style = androidx.compose.ui.graphics.drawscope.Stroke(2f * d),
            )
            val q = cycle(t, 2.2f)
            pen.stroke(circlePath(0.9f + sin(q * 9f) * 0.2f, -1.2f - q * 2.5f, 0.12f + 0.1f * q), White, 1f * d, 0.8f * (1f - q))
        },
    )
    FROSTY -> Spec(
        Skeleton.BIPED, Color(0xFF1E2A3A), { oval(-0.95f, -1.25f, 0.95f, 0.95f) }, ink = Black, feet = Color(0xFFFF9A2E),
        front = {
            egg(0f, 0.25f, 1.3f, 1.35f, White)
            poly(Color(0xFFFF9A2E), -0.13f, 0.02f, 0.13f, 0.02f, 0f, 0.18f)
            if (cold) {
                slab(-0.75f, 0.35f, 0.75f, 0.55f, Red, corner = 0.1f)
                slab(0.35f, 0.4f, 0.6f, 0.95f, Red, corner = 0.08f)
                for (i in 0 until 4) light(-1.3f + i * 0.85f, -1.4f + hash(i + (t * 2f).toInt()) * 0.5f, 0.05f, Color(0xFFDDF6FF))
            }
        },
    )
    MAGMA -> Spec(
        Skeleton.BLOB, Color(0xFFFF5A1F), {
            path { m(-1.35f, 1f); q(-1.35f, 0.15f, -0.6f, -0.15f); q(0.25f, -0.95f, 0.95f, -0.6f); q(1.4f, -0.3f, 1.3f, 1f); z() }
        },
        metal = Materials.Lava, mirror = true, speed = 0.6f, face = Offset(0.3f, -0.12f), hat = Offset(0.4f, -0.85f),
        behind = { for (i in 0 until 4) light(-1.6f - i * 0.45f, 0.92f, 0.1f - i * 0.018f, Color(0xFFFF8A3D), 0.8f - i * 0.18f) },
        front = {
            line(0.55f, -0.55f, 0.45f, -1.15f, Color(0xFFFF5A1F), 2f)
            line(0.95f, -0.45f, 1.05f, -1.05f, Color(0xFFFF5A1F), 2f)
            light(0.45f, -1.2f, 0.09f, Color(0xFFFFD54A))
            light(1.05f, -1.1f, 0.09f, Color(0xFFFFD54A))
            for (i in 0 until 3) light(-0.7f + i * 0.5f, 0.35f + (i % 2) * 0.2f, 0.06f, Color(0xFFFFC14D), 0.7f)
        },
    )
    ZORP -> Spec(
        Skeleton.FLYER, Color(0xFF9AA6B2), { oval(-1.4f, -0.2f, 1.4f, 0.55f) }, metal = Materials.LiquidChrome, hover = 0.55f,
        face = Offset(0f, -0.48f), faceScale = 0.7f, hat = Offset(0f, -0.95f),
        behind = {
            if (happy || cycle(t, 9f) > 0.8f) poly(Color(0xFFB8FF6A), -0.5f, 0.4f, 0.5f, 0.4f, 1.1f, 2.1f, -1.1f, 2.1f, alpha = 0.25f)
            dot(0f, -0.3f, 0.62f, Color(0xFF7CFF4D))
            fill(circlePath(0f, -0.3f, 0.66f), Color(0xFFBFF6FF), alpha = 0.35f)
        },
        front = {
            for (i in 0 until 5) {
                val on = ((t * 4f).toInt() + i) % 5 == 0
                light(-1f + i * 0.5f, 0.22f, 0.07f, if (on) Color(0xFFFFE14D) else Color(0xFF7DF9FF), if (on) 1f else 0.5f)
            }
        },
    )
    TOXIE -> Spec(
        Skeleton.BLOB, Color(0xFF7CFF4D), { union(oval(-1.15f, -0.75f, 1.15f, 1f), circlePath(-0.42f, -0.72f, 0.36f), circlePath(0.42f, -0.72f, 0.36f)) },
        metal = Materials.Toxic, face = Offset(0f, -0.62f), hat = Offset(0f, -1.05f),
        front = {
            egg(0f, 0.45f, 1.3f, 0.8f, Color(0xFFD8FFB0))
            val q = cycle(t, 4.5f)
            val fly = Offset(1.3f + sin(t * 9f) * 0.15f, -1.3f + cos(t * 11f) * 0.12f)
            if (q < 0.12f && unread > 0) {
                val k = sin(q / 0.12f * PI.toFloat())
                line(0.1f, 0.05f, 0.1f + (fly.x - 0.1f) * k, 0.05f + (fly.y - 0.05f) * k, Color(0xFFFF6E9E), 2.2f)
            } else if (unread > 0) {
                dot(fly.x, fly.y, 0.08f, Black)
                egg(fly.x - 0.08f, fly.y - 0.1f, 0.14f, 0.08f, White, alpha = 0.7f)
            }
        },
    )
    // ---------------- After Hours
    DISCO -> Spec(
        Skeleton.BLOB, Color(0xFFC8D0DA), Ball, metal = Materials.LiquidChrome, hat = Offset(0f, -1f),
        behind = { line(0f, -1f, 0f, -2.4f, Silver, 1f, 0.6f) },
        front = {
            val spin = t * (if (playing) 1.6f else 0.3f)
            clip {
                for (row in -5..5) line(-1.2f, row * 0.2f, 1.2f, row * 0.2f, Color(0xFF5A6370), 0.6f, 0.7f)
                for (col in -7..7) {
                    val x = ((col * 0.2f + spin) % 2.8f + 2.8f) % 2.8f - 1.4f
                    line(x, -1.1f, x, 1.1f, Color(0xFF5A6370), 0.6f, 0.7f)
                }
            }
            for (i in 0 until 6) {
                val tw = sin(t * 5f + i * 1.7f)
                if (tw > 0.4f) light(-0.6f + hash(i * 7) * 1.2f, -0.7f + hash(i * 3) * 1.3f, 0.06f, hsv((i * 60f + t * 40f) % 360f, 0.5f, 1f), tw)
            }
            if (playing) for (i in 0 until 5) {
                val a = spin * 2f + i * 1.25f
                light(cos(a) * 2.2f, sin(a) * 0.6f - 0.6f, 0.1f, hsv((i * 72f) % 360f, 0.7f, 1f), 0.7f)
            }
        },
    )
    SPARKY -> Spec(
        Skeleton.OBJECT, Color(0xFFF2EBDD), { rbox(-0.85f, -1.3f, 0.85f, 0.62f, 0.3f) }, noFace = true, hat = Offset(0f, -1.3f),
        behind = {
            curve(0.6f, 0.4f, 1.8f, 0.4f, 1.6f, 1f, Black, 2.2f)
            slab(1.45f, 0.85f, 1.75f, 1.05f, Black, 0.05f)
        },
        front = {
            val open = if (s.blink > 0f) 0.2f else 1f
            for (side in listOf(-1f, 1f)) slab(side * 0.3f - 0.08f, -0.62f - 0.22f * open, side * 0.3f + 0.08f, -0.62f + 0.22f * open, Black, 0.04f)
            fill(path { m(-0.2f, 0.18f); l(-0.2f, -0.02f); q(0f, -0.25f, 0.2f, -0.02f); l(0.2f, 0.18f); z() }, if (happy) Color(0xFF5A2A2A) else Black)
            for (side in listOf(-1f, 1f)) egg(side * 0.58f, -0.15f, 0.22f, 0.1f, Pink, alpha = 0.5f)
            if (charging || happy) light(0f, -1.55f, 0.1f, Color(0xFFFFE14D))
        },
    )
    KOI -> Spec(
        Skeleton.FLYER, Color(0xFFFF8C42), {
            path { m(0.95f, 0f); q(0.75f, -0.75f, -0.3f, -0.58f); q(-0.95f, -0.42f, -1.15f, 0f); q(-0.95f, 0.42f, -0.3f, 0.58f); q(0.75f, 0.75f, 0.95f, 0f); z() }
        },
        hover = 0.45f, mirror = true, face = Offset(0.45f, -0.1f), faceScale = 0.75f, hat = Offset(0.2f, -0.6f),
        behind = {
            rot(sin(t * 6f) * 18f, -1.1f, 0f) { poly(Color(0xFFFF8C42), -1.05f, 0f, -1.75f, -0.55f, -1.55f, 0f, -1.75f, 0.55f) }
            poly(Color(0xFFFFB27A), -0.1f, -0.55f, 0.25f, -0.95f, 0.4f, -0.5f)
        },
        front = {
            egg(-0.3f, -0.15f, 0.6f, 0.45f, White)
            egg(0.15f, 0.25f, 0.45f, 0.3f, White)
            dot(-0.55f, 0.2f, 0.12f, Red)
        },
    )
    SWEEP -> Spec(
        Skeleton.BLOB, Color(0xFF2B2E35), { rbox(-1.3f, 0.05f, 1.3f, 1f, 0.45f) }, metal = Materials.Carbon,
        face = Offset(0f, 0.5f), faceScale = 0.75f, ink = Color(0xFF9FF0FF), hat = Offset(0f, 0.05f),
        front = {
            egg(0f, 0.12f, 2.2f, 0.35f, Color(0xFF4A505B))
            light(0.95f, 0.25f, 0.06f, if (charging) Color(0xFF5CFF8A) else Color(0xFF7DF9FF))
            val a = t * 12f
            for (i in 0 until 3) {
                val ang = a + i * 2.1f
                line(-1.15f, 0.95f, -1.15f + cos(ang) * 0.35f, 0.95f + sin(ang) * 0.12f, Color(0xFFB0B7C0), 0.8f)
            }
        },
    )
    MOTH -> Spec(
        Skeleton.FLYER, Color(0xFFC9B79C), { oval(-0.5f, -1f, 0.5f, 0.85f) }, hover = 0.5f, face = Offset(0f, -0.45f), faceScale = 0.75f,
        hat = Offset(0f, -1f),
        behind = {
            val flap = sin(t * 12f) * 22f
            for (side in listOf(-1f, 1f)) rot(side * flap, side * 0.3f, -0.3f) {
                fill(path { m(side * 0.3f, -0.5f); q(side * 1.9f, -1.9f, side * 1.7f, -0.2f); q(side * 1.5f, 0.6f, side * 0.3f, 0.2f); z() }, Color(0xFFD9C8A8))
                dot(side * 1.15f, -0.55f, 0.2f, Color(0xFF7A5C3E))
                dot(side * 1.15f, -0.55f, 0.09f, Gold)
            }
            if (night) light(0f, -0.2f, 0.5f, Color(0xFFFFF2B0), 0.4f)
        },
        front = {
            curve(-0.15f, -0.95f, -0.5f, -1.6f, -0.75f, -1.55f, Color(0xFF7A5C3E), 1f)
            curve(0.15f, -0.95f, 0.5f, -1.6f, 0.75f, -1.55f, Color(0xFF7A5C3E), 1f)
        },
    )
    GUMMY -> Spec(
        Skeleton.BIPED, Color(0xFFFF4D6D), Round, translucent = true, hat = Offset(0f, -1.15f),
        behind = { roundEars(Color(0xFFFF4D6D), null, 0.62f, -0.95f, 0.3f) },
        front = { egg(0f, 0.35f, 1.1f, 0.9f, Color(0xFFFF8FA3), alpha = 0.6f) },
    )
    SNAIL_MAIL -> Spec(
        Skeleton.BLOB, Color(0xFFB5E3A8), {
            path { m(-1.45f, 1f); l(-1.45f, 0.8f); q(-1.2f, 0.5f, 0f, 0.55f); q(0.75f, 0.5f, 0.85f, -0.35f); q(1.05f, -0.9f, 1.3f, -0.3f); q(1.45f, 0.3f, 1.3f, 1f); z() }
        },
        mirror = true, speed = 0.4f, face = Offset(1.05f, -0.2f), faceScale = 0.6f, hat = Offset(1.05f, -0.6f),
        front = {
            dot(-0.35f, -0.1f, 0.8f, Color(0xFFC78A4A))
            pen.stroke(path { m(-0.35f, -0.1f); q(-0.05f, -0.35f, -0.25f, -0.55f); q(-0.75f, -0.75f, -0.85f, -0.15f); q(-0.85f, 0.45f, -0.25f, 0.55f) }, Color(0xFF7A4E22), 1.4f * d)
            slab(-0.75f, -0.75f, -0.05f, -0.3f, White, 0.05f)
            line(-0.75f, -0.75f, -0.4f, -0.5f, Color(0xFF9AA3AE), 0.8f)
            line(-0.05f, -0.75f, -0.4f, -0.5f, Color(0xFF9AA3AE), 0.8f)
            dot(-0.4f, -0.52f, 0.07f, Red)
        },
    )
    NIMBUS -> Spec(
        Skeleton.FLYER, Color(0xFFF4F7FB), {
            union(circlePath(-0.6f, 0.1f, 0.6f), circlePath(0.1f, -0.25f, 0.78f), circlePath(0.78f, 0.15f, 0.55f), rbox(-1.15f, 0.05f, 1.3f, 0.72f, 0.33f))
        },
        hover = 0.6f, face = Offset(0.05f, 0.1f), hat = Offset(0.1f, -1.0f),
        front = {
            if (raining || look.sky == Sky.DRIZZLE) for (i in 0 until 6) {
                val q = cycle(t + hash(i) * 3f, 0.7f)
                line(-0.9f + i * 0.38f, 0.8f + q * 1.2f, -0.95f + i * 0.38f, 0.98f + q * 1.2f, Color(0xFF6EC1FF), 1.3f, 1f - q)
            }
            if (look.sky == Sky.STORM && hash((t * 3f).toInt()) < 0.12f) poly(Gold, 0.1f, 0.75f, -0.15f, 1.3f, 0.05f, 1.3f, -0.2f, 1.85f, 0.3f, 1.15f, 0.1f, 1.15f, 0.3f, 0.75f)
        },
    )
    PIXIE -> Spec(
        Skeleton.FLYER, Color(0xFFB48CFF), { oval(-0.38f, -0.95f, 0.38f, 0.75f) }, hover = 0.5f, face = Offset(0f, -0.45f), faceScale = 0.7f,
        mirror = true, hat = Offset(0f, -0.95f),
        behind = {
            val flap = sin(t * 14f) * 25f
            for (side in listOf(-1f, 1f)) rot(side * flap, side * 0.2f, -0.2f) {
                fill(path { m(side * 0.2f, -0.3f); q(side * 1.6f, -1.8f, side * 1.4f, -0.2f); z() }, Color(0xFF7DF9FF), alpha = 0.85f)
                fill(path { m(side * 0.2f, 0f); q(side * 1.3f, 0.9f, side * 0.6f, 0.75f); z() }, Color(0xFFFF6EC7), alpha = 0.85f)
            }
            for (i in 0 until 5) {
                val q = cycle(t + i * 0.3f, 1.5f)
                light(-0.8f - q * 1.6f, 0.3f + sin(q * 8f + i) * 0.3f, 0.05f, hsv((i * 70f + t * 60f) % 360f, 0.5f, 1f), 1f - q)
            }
        },
        front = { curve(-0.1f, -0.9f, -0.3f, -1.4f, -0.45f, -1.35f, Black, 0.8f); curve(0.1f, -0.9f, 0.3f, -1.4f, 0.45f, -1.35f, Black, 0.8f) },
    )
    DRONE -> Spec(
        Skeleton.FLYER, Color(0xFF2F3440), { rbox(-0.85f, -0.6f, 0.85f, 0.45f, 0.28f) }, metal = Materials.Carbon, hover = 0.75f,
        face = Offset(0f, -0.08f), faceScale = 0.8f, ink = Color(0xFF7DF9FF), hat = Offset(0f, -0.6f),
        behind = {
            for (side in listOf(-1f, 1f)) {
                line(side * 0.6f, -0.45f, side * 1.25f, -0.85f, Color(0xFF4A505B), 2f)
                val w = 0.5f + 0.4f * abs(sin(t * 40f + side))
                egg(side * 1.25f, -0.92f, w, 0.12f, Silver, alpha = 0.6f)
            }
        },
        front = {
            light(0.6f, -0.35f, 0.06f, Red, if (cycle(t, 1f) < 0.5f) 1f else 0.2f)
            if (happy) {
                line(0f, 0.45f, 0f, 1.0f, Black, 0.8f)
                slab(-0.25f, 1.0f, 0.25f, 1.4f, Color(0xFFC78A4A), 0.05f)
            }
        },
    )
    // ---------------- Snack Pack
    BOBA -> Spec(
        Skeleton.BLOB, Color(0xFFD9B38C), {
            path { m(-0.9f, -1.25f); l(0.9f, -1.25f); l(0.68f, 0.8f); q(0.65f, 1f, 0.45f, 1f); l(-0.45f, 1f); q(-0.65f, 1f, -0.68f, 0.8f); z() }
        },
        metal = Materials.RoseGold, face = Offset(0f, -0.35f), hat = Offset(0f, -1.4f),
        front = {
            clip {
                val pearls = (battery / 10).coerceIn(0, 10)
                for (i in 0 until pearls) {
                    val row = i / 4
                    val col = i % 4
                    dot(-0.42f + col * 0.28f + (row % 2) * 0.14f, 0.78f - row * 0.26f + sin(t * 2f + i) * 0.03f, 0.13f, Color(0xFF2A1A12))
                }
            }
            egg(0f, -1.23f, 1.9f, 0.3f, White, alpha = 0.7f)
            line(0.25f, -1.25f, 0.55f, -2.3f, Color(0xFFFF6EC7), 3.2f)
        },
    )
    POPCORN -> Spec(
        Skeleton.OBJECT, Color(0xFFF5F0E6), { polyPath(-0.95f, -0.9f, 0.95f, -0.9f, 0.68f, 0.62f, -0.68f, 0.62f) },
        face = Offset(0f, -0.2f), hat = Offset(0f, -1.55f),
        behind = {
            val n = (3 + unread).coerceAtMost(12)
            for (i in 0 until n) dot(-0.8f + (i % 5) * 0.4f + (i / 5) * 0.2f, -1.05f - (i / 5) * 0.28f - hash(i) * 0.1f, 0.24f, Color(0xFFFFF4C9))
        },
        front = {
            clip { for (i in 0 until 5) poly(Red, -1f + i * 0.45f, -0.95f, -0.8f + i * 0.45f, -0.95f, -0.8f + i * 0.4f, 0.7f, -0.98f + i * 0.4f, 0.7f) }
            egg(0f, -0.25f, 0.9f, 0.6f, White)
            if (unread > 0) {
                val q = cycle(t, 2.6f)
                if (q < 0.5f) dot(0.3f, -1.3f - sin(q * 2f * PI.toFloat()) * 1.2f, 0.18f, Color(0xFFFFF4C9))
            }
        },
    )
    TOASTY -> Spec(
        Skeleton.OBJECT, Color(0xFFC8CDD4), { rbox(-1.05f, -0.85f, 1.05f, 0.62f, 0.35f) }, metal = Materials.LiquidChrome,
        face = Offset(0f, -0.1f), hat = Offset(0f, -1.4f),
        behind = {
            val pop = if (unread > 0) (0.25f + 0.5f * (1f - cycle(t, 5f).let { if (it < 0.15f) it / 0.15f else 1f })) else 0f
            for (side in listOf(-0.42f, 0.42f)) {
                slab(side - 0.32f, -1.05f - pop, side + 0.32f, -0.5f, Color(0xFFE0A863), 0.12f)
                slab(side - 0.24f, -0.98f - pop, side + 0.24f, -0.55f, Color(0xFFF6D49B), 0.08f)
            }
        },
        front = {
            for (side in listOf(-0.42f, 0.42f)) slab(side - 0.3f, -0.9f, side + 0.3f, -0.8f, Color(0xFF2B2E35), 0.04f)
            slab(1.0f, -0.2f, 1.2f, 0.0f, Color(0xFF2B2E35), 0.04f)
        },
    )
    RAMEN -> Spec(
        Skeleton.BLOB, Color(0xFFE94B3C), { path { m(-1.2f, -0.35f); l(1.2f, -0.35f); q(1.15f, 1f, 0f, 1f); q(-1.15f, 1f, -1.2f, -0.35f); z() } },
        face = Offset(0f, 0.3f), faceScale = 0.85f, ink = White, hat = Offset(0f, -0.6f),
        behind = {
            val steam = (battery / 25 + 1).coerceIn(1, 4)
            for (i in 0 until steam) {
                val q = cycle(t + i * 0.4f, 2.4f)
                curve(-0.6f + i * 0.4f, -0.6f - q, -0.4f + i * 0.4f, -0.9f - q, -0.6f + i * 0.4f, -1.2f - q, White, 1.4f, 0.6f * (1f - q))
            }
        },
        front = {
            egg(0f, -0.35f, 2.4f, 0.42f, Color(0xFFEFC27A))
            for (i in 0 until 4) curve(-0.9f + i * 0.4f, -0.35f, -0.7f + i * 0.4f, -0.5f, -0.5f + i * 0.4f, -0.3f, Color(0xFFFFE08A), 1.4f)
            dot(0.55f, -0.42f, 0.22f, White)
            dot(0.55f, -0.42f, 0.11f, Color(0xFFFFB300))
            slab(-0.75f, -0.62f, -0.4f, -0.3f, Color(0xFF1F3A2A), 0.03f)
            line(0.2f, -0.2f, 1.4f, -1.4f, Color(0xFFC78A4A), 1.6f)
            line(0.35f, -0.15f, 1.55f, -1.3f, Color(0xFFC78A4A), 1.6f)
            for (i in 0 until 4) line(-0.85f + i * 0.55f, 0.35f, -0.65f + i * 0.55f, 0.15f, White, 1f, 0.7f)
        },
    )
    SPRINKLES -> Spec(
        Skeleton.BLOB, Color(0xFFD8A15A), { minus(oval(-1f, -1f, 1f, 1f), circlePath(0f, 0f, 0.28f)) }, rolls = true,
        face = Offset(0f, -0.55f), faceScale = 0.7f, hat = Offset(0f, -1f),
        front = {
            val icing = path {
                m(-0.85f, 0f)
                for (i in 0..12) {
                    val a = PI.toFloat() + i / 12f * 2f * PI.toFloat()
                    val rr = 0.82f + if (i % 2 == 0) 0.06f else -0.04f
                    l(cos(a) * rr, sin(a) * rr)
                }
                z()
            }
            fill(minus(icing, circlePath(0f, 0f, 0.32f)), Color(0xFFFF7AB6))
            for (i in 0 until 9) {
                val a = i * 0.7f
                val rr = 0.45f + hash(i) * 0.3f
                val x = cos(a) * rr
                val y = sin(a) * rr
                if (y > -0.35f || abs(x) > 0.45f) line(x, y, x + 0.12f, y + 0.06f, hsv(i * 47f % 360f, 0.7f, 1f), 1.6f)
            }
        },
    )
    WIGGLES -> Spec(
        Skeleton.BLOB, Color(0xFFFF5470), {
            union(*segments(7, -1f, 0.75f, 0.35f, -0.85f, 0.32f, 0.18f, t * 3f).map { circlePath(it.x, it.y, 0.32f) }.toTypedArray())
        },
        face = Offset(0.35f, -0.9f), faceScale = 0.6f, hat = Offset(0.35f, -1.2f), speed = 0.7f,
        front = {
            clip {
                segments(7, -1f, 0.75f, 0.35f, -0.85f, 0.32f, 0.18f, t * 3f).forEachIndexed { i, o ->
                    if (i % 2 == 1) fill(circlePath(o.x, o.y, 0.34f), Color(0xFF4DD0E1))
                }
            }
            for (i in 0 until 6) light(-0.8f + i * 0.25f, 0.6f - i * 0.25f, 0.03f, White, 0.8f)
        },
    )
    YOLK -> Spec(
        Skeleton.BLOB, Color(0xFFFFF4E0), Egg, hat = Offset(0f, -1.35f),
        behind = { if (look.streak >= 7) rot(sin(t * 18f) * 6f, 0f, 1f) {} },
        front = {
            for (i in 0 until 5) dot(-0.5f + hash(i * 3) * 1f, -0.8f + hash(i * 5) * 1.4f, 0.06f, Color(0xFFD9C4A0))
            val cracks = look.streak.coerceIn(0, 7)
            for (i in 0 until cracks) {
                val x = -0.7f + i * 0.22f
                val y = -0.6f + (i % 3) * 0.25f
                pen.stroke(path { m(x, y); l(x + 0.1f, y + 0.15f); l(x + 0.02f, y + 0.25f); l(x + 0.14f, y + 0.42f) }, Color(0xFF7A5C3E), 1f * d)
            }
            if (look.streak >= 7) light(0f, -1.45f, 0.1f, Gold)
        },
    )
    BEAN -> Spec(
        Skeleton.OBJECT, Color(0xFFF2EBDD), { rbox(-0.85f, -1.05f, 0.75f, 0.62f, 0.2f) }, face = Offset(-0.05f, -0.15f), hat = Offset(-0.05f, -1.2f),
        behind = { pen.stroke(circlePath(0.85f, -0.2f, 0.35f), Color(0xFFF2EBDD), 3f * d) },
        front = {
            val hour = look.hour
            val level = when (hour) { in 5..11 -> 0.12f; in 12..15 -> 0.45f; else -> 0.75f }
            egg(-0.05f, -1.0f, 1.55f, 0.32f, Color(0xFF3B2416))
            slab(-0.85f, 0.1f, 0.75f, 0.42f, Color(0xFF8D5A3B))
            if (level > 0.3f) egg(-0.05f, -1.0f + level * 0.1f, 1.3f, 0.2f, Color(0xFFF2EBDD), alpha = 0.6f)
            if (hour >= 15) for (i in 0 until 3) line(-1.15f, -0.6f + i * 0.3f, -1.4f, -0.65f + i * 0.3f, Black, 1f, 0.6f)
            for (i in 0 until 2) curve(-0.3f + i * 0.4f, -1.2f, -0.1f + i * 0.4f, -1.45f, -0.3f + i * 0.4f, -1.7f, White, 1.2f, 0.5f)
        },
    )
    DILL -> Spec(
        Skeleton.BIPED, Color(0xFF6BAA3A), { rbox(-0.75f, -1.35f, 0.75f, 1f, 0.75f) }, hat = Offset(0f, -1.35f),
        front = { for (i in 0 until 8) dot(-0.5f + hash(i * 7) * 1f, -1f + hash(i * 13) * 1.8f, 0.07f, Color(0xFF4E8A28)) },
    )
    MAKI -> Spec(
        Skeleton.BLOB, Color(0xFF1F2A22), { rbox(-1f, -1.1f, 1f, 1f, 0.3f) }, face = Offset(0f, 0.2f), ink = White, hat = Offset(0f, -1.35f),
        front = {
            egg(0f, -1.1f, 2f, 0.7f, White)
            egg(0f, -1.1f, 0.85f, 0.32f, Color(0xFFFF8C69))
            dot(0.55f, -1.05f, 0.1f, Color(0xFF6BCB3A))
        },
    )
    // ---------------- Y2K Relics
    FLIP -> Spec(
        Skeleton.OBJECT, Color(0xFFC0C6CE), { rbox(-0.65f, -1.5f, 0.65f, 0.62f, 0.25f) }, metal = Materials.LiquidChrome,
        face = Offset(0f, -0.85f), faceScale = 0.8f, hat = Offset(0f, -1.5f),
        behind = { line(0.45f, -1.45f, 0.6f, -2.05f, Color(0xFF4A505B), 2f); dot(0.6f, -2.05f, 0.1f, Color(0xFF4A505B)) },
        front = {
            slab(-0.5f, -1.35f, 0.5f, -0.35f, if (unread > 0 && cycle(t, 1.2f) < 0.5f) Color(0xFFC8FFE4) else Color(0xFF9BE7C4), 0.08f)
            line(-0.65f, -0.18f, 0.65f, -0.18f, Color(0xFF6B737E), 1f)
            for (row in 0 until 3) for (col in 0 until 3) dot(-0.3f + col * 0.3f, 0.05f + row * 0.2f, 0.07f, Color(0xFF6B737E))
        },
    )
    DISC -> Spec(
        Skeleton.BLOB, Color(0xFFD9DEE6), { minus(oval(-1f, -1f, 1f, 1f), circlePath(0f, 0f, 0.18f)) }, rolls = true,
        face = Offset(0f, -0.52f), faceScale = 0.7f, hat = Offset(0f, -1f),
        front = {
            if (freeStyle) scope.drawPath(
                body,
                androidx.compose.ui.graphics.Brush.sweepGradient(List(8) { hsv((t * 40f + it * 45f) % 360f, 0.35f, 1f) }, center = c),
                alpha = 0.45f,
            )
            pen.stroke(circlePath(0f, 0f, 0.42f), Color(0xFFB0B7C0), 1.2f * d)
        },
    )
    FLOPPY -> Spec(
        Skeleton.OBJECT, Color(0xFF2E5BFF), { rbox(-0.95f, -1.3f, 0.95f, 0.62f, 0.08f) }, face = Offset(0f, -0.05f), ink = Black, hat = Offset(0f, -1.3f),
        front = {
            slab(-0.45f, -1.3f, 0.45f, -0.72f, Silver, 0.03f, metal = true)
            slab(0.08f, -1.22f, 0.28f, -0.82f, Color(0xFF4A505B))
            slab(-0.75f, -0.55f, 0.75f, 0.45f, White, 0.04f)
            line(-0.6f, 0.3f, 0.6f, 0.3f, Color(0xFF9AA3AE), 0.8f)
        },
    )
    TAPE -> Spec(
        Skeleton.OBJECT, Color(0xFF222226), { rbox(-1.25f, -0.95f, 1.25f, 0.62f, 0.12f) }, face = Offset(0f, -0.5f), faceScale = 0.75f, ink = Black,
        hat = Offset(0f, -0.95f),
        front = {
            slab(-1.05f, -0.82f, 1.05f, -0.18f, Color(0xFFF28C28), 0.05f)
            slab(-1.05f, -0.82f, 1.05f, -0.7f, Color(0xFFFFD54A))
            slab(-0.62f, -0.12f, 0.62f, 0.42f, Color(0xFF4A4A52), 0.08f)
            val spin = if (playing) t * 6f else 0f
            for (side in listOf(-0.36f, 0.36f)) {
                dot(side, 0.15f, 0.2f, White)
                for (k in 0 until 3) {
                    val a = spin + k * 2.09f
                    line(side, 0.15f, side + cos(a) * 0.16f, 0.15f + sin(a) * 0.16f, Color(0xFF4A4A52), 1f)
                }
            }
        },
    )
    DIAL_UP -> Spec(
        Skeleton.OBJECT, Color(0xFFE8DFC8), { rbox(-1.15f, -0.85f, 1.15f, 0.62f, 0.12f) }, face = Offset(0f, -0.3f), hat = Offset(0f, -0.85f),
        front = {
            slab(-1.15f, 0.12f, 1.15f, 0.62f, Color(0xFFCFC4AA), 0.1f)
            for (i in 0 until 5) {
                val on = hash((t * 7f).toInt() * 5 + i) > 0.45f
                light(-0.8f + i * 0.4f, 0.37f, 0.06f, if (i < 2) Color(0xFF5CFF8A) else Color(0xFFFFB300), if (on) 1f else 0.2f)
            }
            line(0.85f, -0.85f, 1.05f, -1.4f, Color(0xFF6B6B6B), 1.6f)
        },
    )
    LAVA -> Spec(
        Skeleton.OBJECT, Color(0xFF7B2FF7), { path { m(-0.42f, -1.6f); q(0f, -1.75f, 0.42f, -1.6f); l(0.8f, 0.12f); l(-0.8f, 0.12f); z() } },
        face = Offset(0f, -0.55f), faceScale = 0.8f, ink = White, hat = Offset(0f, -1.95f), translucent = false,
        behind = { poly(Silver, -0.42f, -1.6f, 0.42f, -1.6f, 0.3f, -1.95f, -0.3f, -1.95f, metal = true) },
        front = {
            clip {
                val top = -1.4f * battery / 100f
                for (i in 0 until 3) {
                    val y = 0f + (top - 0f) * ((i + 1) / 3f) + sin(t * 0.8f + i * 2f) * 0.15f
                    egg(sin(t * 0.5f + i) * 0.25f, y, 0.5f - i * 0.08f, 0.42f - i * 0.06f, Color(0xFFFFB347))
                }
            }
            poly(Silver, -0.8f, 0.12f, 0.8f, 0.12f, 0.55f, 0.62f, -0.55f, 0.62f, metal = true)
        },
    )
    CURSOR -> Spec(
        Skeleton.FLYER, Color(0xFFFFFFFF), {
            if (charging) polyPath(-0.6f, -1.3f, 0.6f, -1.3f, 0.1f, -0.15f, 0.6f, 1f, -0.6f, 1f, -0.1f, -0.15f)
            else polyPath(-0.55f, -1.4f, -0.55f, 0.55f, -0.15f, 0.15f, 0.15f, 0.85f, 0.42f, 0.72f, 0.1f, 0.05f, 0.62f, 0.05f)
        },
        hover = 0.3f, face = Offset(-0.25f, -0.35f), faceScale = 0.6f, ink = Black, hat = Offset(-0.45f, -1.35f),
        front = { if (charging) { poly(Color(0xFFFFE08A), -0.35f, 0.75f, 0.35f, 0.75f, 0f, 0.2f) } },
    )
    PAGER -> Spec(
        Skeleton.OBJECT, Color(0xFF1C1C22), { rbox(-1.15f, -0.85f, 1.15f, 0.62f, 0.25f) }, metal = Materials.Carbon,
        face = Offset(0f, 0.3f), faceScale = 0.65f, ink = Color(0xFFA8C66C), hat = Offset(0f, -0.85f),
        front = {
            slab(-0.85f, -0.68f, 0.85f, -0.05f, Color(0xFFA8C66C), 0.06f)
            text(unread.coerceAtMost(99).toString().padStart(2, '0'), 0f, -0.36f, 0.5f, Color(0xFF26331A))
            slab(0.8f, 0.15f, 1.0f, 0.4f, Color(0xFF4A505B), 0.05f)
            if (unread > 0 && cycle(t, 1.5f) < 0.3f) for (i in 1..2) pen.stroke(path { m(1.25f + i * 0.15f, -0.7f); q(1.4f + i * 0.2f, -0.45f, 1.25f + i * 0.15f, -0.2f) }, White, 1f * d, 0.7f)
        },
    )
    POCKET_PET -> Spec(
        Skeleton.BLOB, Color(0xFFFF8FB8), Egg, noFace = true, hat = Offset(0f, -1.35f),
        front = {
            slab(-0.52f, -0.78f, 0.52f, 0.12f, Color(0xFFC9D6B8), 0.1f)
            val hop = if (cycle(t, 1.4f) < 0.3f) -0.08f else 0f
            val pet = Color(0xFF2B3320)
            slab(-0.2f, -0.45f + hop, 0.2f, -0.15f + hop, pet)
            slab(-0.25f, -0.6f + hop, -0.1f, -0.45f + hop, pet)
            slab(0.1f, -0.6f + hop, 0.25f, -0.45f + hop, pet)
            slab(-0.12f, -0.38f + hop, -0.05f, -0.3f + hop, Color(0xFFC9D6B8))
            slab(0.05f, -0.38f + hop, 0.12f, -0.3f + hop, Color(0xFFC9D6B8))
            for (i in 0 until 3) dot(-0.35f + i * 0.35f, 0.5f, 0.11f, Color(0xFF7A3D5A))
        },
    )
    POP_UP -> Spec(
        Skeleton.FLYER, Color(0xFFEDEFF3), { rbox(-1.1f, -1.2f, 1.1f, 0.7f, 0.06f) }, hover = 0.35f, face = Offset(0f, -0.3f), hat = Offset(-0.5f, -1.2f),
        front = {
            slab(-1.1f, -1.2f, 1.1f, -0.85f, Color(0xFF1F5FD8), 0.06f)
            slab(0.7f, -1.15f, 1.02f, -0.9f, Color(0xFFE53935), 0.04f)
            line(0.78f, -1.1f, 0.94f, -0.95f, White, 1f)
            line(0.94f, -1.1f, 0.78f, -0.95f, White, 1f)
            slab(-0.35f, 0.18f, 0.35f, 0.5f, Color(0xFFC8CDD4), 0.05f)
            text("OK", 0f, 0.34f, 0.26f, Black)
        },
    )
    // ---------------- Critters
    AXO -> Spec(
        Skeleton.CRITTER, Color(0xFFFFB3C7), { oval(-1.15f, -0.85f, 1.15f, 0.9f) }, mirror = true, face = Offset(0.25f, -0.15f), hat = Offset(0.2f, -0.85f),
        behind = {
            curve(-1f, 0.4f, -1.6f, 0.2f, -1.7f, -0.3f + sin(t * 3f) * 0.2f, Color(0xFFFFB3C7), 4f)
            val grow = if (charging) 0.75f + 0.25f * cycle(t, 2f) else 1f
            for (side in listOf(-1f, 1f)) for (i in 0 until 3) {
                val a = (-40f + i * 35f) * PI.toFloat() / 180f
                val len = (0.55f + 0.1f * sin(t * 2f + i)) * grow
                val x0 = side * 0.85f + 0.25f
                curve(x0, -0.45f, x0 + side * cos(a) * len * 0.6f, -0.45f + sin(a) * len - 0.2f, x0 + side * cos(a) * len, -0.45f + sin(a) * len, Color(0xFFFF5F8F), 2.6f)
            }
        },
    )
    CAPY -> Spec(
        Skeleton.CRITTER, Color(0xFFA0703F), { rbox(-1.2f, -0.9f, 1.2f, 0.9f, 0.75f) }, mirror = true, speed = 0.6f, face = Offset(0.3f, -0.2f),
        hat = Offset(0.25f, -1.25f),
        front = {
            roundEars(Color(0xFF7A5230), null, 0.5f, -0.85f, 0.15f)
            egg(0.95f, 0.05f, 0.5f, 0.55f, Color(0xFF7A5230))
            dot(0.25f, -1.05f, 0.24f, Color(0xFFFFB000))
            line(0.25f, -1.28f, 0.32f, -1.38f, Color(0xFF3E7A28), 1.2f)
        },
    )
    BANDIT -> Spec(
        Skeleton.CRITTER, Color(0xFF8C8C94), Round, mirror = true, ink = White, face = Offset(0.15f, -0.15f), hat = Offset(0.1f, -1.25f),
        behind = {
            rot(-35f + sin(t * 2f) * 8f, -0.9f, 0.4f) {
                egg(-1.55f, 0.4f, 1.3f, 0.55f, Color(0xFF8C8C94))
                for (i in 0 until 3) slab(-2f + i * 0.35f, 0.15f, -1.85f + i * 0.35f, 0.65f, Color(0xFF2B2B30))
            }
        },
        front = {
            ears(Color(0xFF8C8C94), Color(0xFF2B2B30), 0.6f, -0.85f, 0.55f)
            egg(0.15f, -0.15f, 1.6f, 0.5f, Color(0xFF2B2B30))
            egg(0.15f, 0.4f, 0.9f, 0.55f, Color(0xFFE6E6EA))
        },
    )
    SLO -> Spec(
        Skeleton.BIPED, Color(0xFFB39B7A), Round, speed = 0.3f, hat = Offset(0f, -1.15f),
        front = {
            egg(0f, -0.15f, 1.5f, 1f, Color(0xFFD9C7A8))
            for (side in listOf(-1f, 1f)) rot(side * -20f, side * 0.4f, -0.12f) { egg(side * 0.4f, -0.12f, 0.45f, 0.3f, Color(0xFF7A5C3E)) }
        },
    )
    WHEELS -> Spec(
        Skeleton.CRITTER, Color(0xFFF2B266), Round, face = Offset(0f, -0.15f), hat = Offset(0f, -1.15f),
        behind = {
            val spin = t * (if (charging) 6f else 0.8f)
            pen.stroke(circlePath(0f, -0.5f, 1.7f), Color(0xFF9AA3AE), 2f * d)
            for (k in 0 until 8) {
                val a = spin + k * PI.toFloat() / 4f
                line(0f, -0.5f, cos(a) * 1.7f, -0.5f + sin(a) * 1.7f, Color(0xFF9AA3AE), 0.8f, 0.6f)
            }
        },
        front = {
            roundEars(Color(0xFFF2B266), Pink, 0.6f, -0.95f, 0.25f)
            egg(0f, 0.4f, 1.2f, 0.9f, Color(0xFFFFF1DC))
            for (side in listOf(-1f, 1f)) egg(side * 0.6f, 0.05f, 0.5f, 0.38f, Color(0xFFFFD6A0))
        },
    )
    INKY -> Spec(
        Skeleton.BLOB, Color(0xFF9B5CFF), { oval(-0.95f, -1.35f, 0.95f, 0.5f) }, face = Offset(0f, -0.4f), hat = Offset(0f, -1.35f),
        behind = {
            for (i in 0 until 8) {
                val x = -0.85f + i * 0.243f
                val sway = sin(t * 2.5f + i) * 0.25f
                curve(x, 0.3f, x + sway, 0.8f, x * 1.25f - sway * 0.5f, 1f, Color(0xFF9B5CFF), 4f)
            }
        },
        front = { for (i in 0 until 4) dot(-0.6f + i * 0.4f, 0.3f, 0.06f, Color(0xFFD6B8FF)) },
    )
    GLO -> Spec(
        Skeleton.FLYER, Color(0xFF7DE3FF), {
            path {
                m(-1f, 0.25f); q(-1f, -1.25f, 0f, -1.25f); q(1f, -1.25f, 1f, 0.25f)
                q(0.75f, 0.45f, 0.5f, 0.25f); q(0.25f, 0.45f, 0f, 0.25f); q(-0.25f, 0.45f, -0.5f, 0.25f); q(-0.75f, 0.45f, -1f, 0.25f); z()
            }
        },
        hover = 0.65f, translucent = true, face = Offset(0f, -0.45f), hat = Offset(0f, -1.25f),
        behind = {
            if (night) light(0f, -0.4f, 0.9f, Color(0xFF7DE3FF), 0.5f)
            for (i in 0 until 5) {
                val x = -0.7f + i * 0.35f
                curve(x, 0.3f, x + sin(t * 2f + i) * 0.25f, 0.9f, x - sin(t * 2f + i) * 0.15f, 1.5f, Color(0xFF7DE3FF), 1.3f, 0.7f)
            }
        },
    )
    BUZZ -> Spec(
        Skeleton.FLYER, Color(0xFFFFCF33), { oval(-1f, -0.8f, 1f, 0.8f) }, hover = 0.55f, mirror = true, wings = Color(0xFFE8F6FF),
        face = Offset(0.35f, -0.15f), faceScale = 0.85f, hat = Offset(0.3f, -0.8f),
        behind = { poly(Black, -0.95f, -0.12f, -1.35f, 0f, -0.95f, 0.12f) },
        front = {
            clip { slab(-0.55f, -1f, -0.3f, 1f, Black); slab(-0.05f, -1f, 0.15f, 1f, Black) }
            curve(0.5f, -0.75f, 0.6f, -1.3f, 0.85f, -1.35f, Black, 1f)
            curve(0.7f, -0.7f, 0.95f, -1.15f, 1.15f, -1.1f, Black, 1f)
            dot(0.85f, -1.35f, 0.07f, Black)
            dot(1.15f, -1.1f, 0.07f, Black)
        },
    )
    HONK -> Spec(
        Skeleton.BIPED, Color(0xFFF5F5F0), { union(oval(-1f, -0.55f, 0.9f, 0.9f), circlePath(0.62f, -1.45f, 0.42f)) },
        mirror = true, feet = Color(0xFFFF9A2E), face = Offset(0.62f, -1.48f), faceScale = 0.55f, hat = Offset(0.62f, -1.85f),
        behind = { poly(Color(0xFFE6E6E0), -0.95f, 0f, -1.35f, -0.35f, -1.25f, 0.15f) },
        front = {
            fill(path { m(0.3f, -0.4f); q(0.35f, -1f, 0.38f, -1.3f); l(0.85f, -1.3f); q(0.8f, -0.9f, 0.85f, -0.35f); z() }, Color(0xFFF5F5F0))
            poly(Color(0xFFFF9A2E), 0.95f, -1.55f, 1.4f, -1.42f, 0.95f, -1.3f)
            curve(-0.6f, 0.1f, -0.1f, 0.35f, 0.4f, 0.05f, Color(0xFFD6D6CF), 1.4f)
        },
    )
    COO -> Spec(
        Skeleton.BIPED, Color(0xFF8E98A8), Round, mirror = true, feet = Color(0xFFE57373), face = Offset(0.3f, -0.4f), faceScale = 0.85f,
        hat = Offset(0.2f, -1.15f),
        front = {
            egg(0.25f, 0.15f, 1.2f, 0.45f, Color(0xFF6FAF8F), alpha = 0.8f)
            egg(0.25f, 0.3f, 1f, 0.3f, Color(0xFF9B6FC4), alpha = 0.6f)
            poly(Color(0xFF3B3F46), 0.95f, -0.38f, 1.25f, -0.3f, 0.95f, -0.22f)
            if (unread > 0) {
                slab(1.1f, -0.45f, 1.6f, -0.12f, White, 0.03f)
                line(1.1f, -0.45f, 1.35f, -0.28f, Color(0xFF9AA3AE), 0.8f)
                line(1.6f, -0.45f, 1.35f, -0.28f, Color(0xFF9AA3AE), 0.8f)
            }
        },
    )
    MOCHI -> Spec(
        Skeleton.CRITTER, Color(0xFFF5E1C0), { rbox(-1.1f, -1.05f, 1.1f, 0.95f, 0.9f) }, mirror = true, face = Offset(0.15f, -0.2f), hat = Offset(0.1f, -1.05f),
        behind = { rot(sin(t * 12f) * 25f, -1f, 0.2f) { egg(-1.3f, 0f, 0.55f, 0.25f, Color(0xFFF5E1C0)) } },
        front = {
            for (side in listOf(-1f, 1f)) rot(side * 15f + sin(t * 3f) * 4f, side * 0.75f, -0.85f) { egg(side * 0.85f, -0.4f, 0.42f, 0.9f, Color(0xFFA86B3C)) }
            egg(-0.25f, -0.25f, 0.5f, 0.42f, Color(0xFFE0C49A))
            egg(0.15f, 0.12f, 0.22f, 0.15f, Black)
            if (happy) egg(0.15f, 0.45f, 0.2f, 0.28f, Color(0xFFFF7A9A))
        },
    )
    FANG -> Spec(
        Skeleton.FLYER, Color(0xFF3A2D4A), { oval(-0.75f, -0.95f, 0.75f, 0.6f) }, hover = 0.5f, ink = White, face = Offset(0f, -0.25f), hat = Offset(0f, -1.25f),
        behind = {
            val flap = sin(t * 10f) * 20f
            for (side in listOf(-1f, 1f)) rot(side * flap, side * 0.6f, -0.3f) {
                fill(path {
                    m(side * 0.6f, -0.6f); l(side * 1.9f, -0.9f); q(side * 1.75f, -0.35f, side * 1.5f, -0.3f)
                    q(side * 1.35f, 0f, side * 1.05f, -0.1f); q(side * 0.9f, 0.2f, side * 0.6f, 0.1f); z()
                }, Color(0xFF2A1F38))
            }
        },
        front = {
            ears(Color(0xFF3A2D4A), Color(0xFF8E6BB0), 0.42f, -0.8f, 0.55f, 0.35f)
            poly(White, -0.12f, 0.08f, -0.04f, 0.08f, -0.08f, 0.22f)
            poly(White, 0.04f, 0.08f, 0.12f, 0.08f, 0.08f, 0.22f)
            if (night) { light(-0.35f, -0.35f, 0.05f, Red, 0.5f); light(0.35f, -0.35f, 0.05f, Red, 0.5f) }
        },
    )
    // ---------------- Mythics
    KIT -> Spec(
        Skeleton.BLOB, Orange, Round, metal = Materials.Molten, hat = Offset(0f, -1.2f),
        behind = {
            val tails = unread.coerceIn(1, 9)
            for (i in 0 until tails) {
                val spread = if (tails == 1) 0f else (i / (tails - 1f) - 0.5f) * 110f
                rot(-30f + spread + sin(t * 3f + i * 0.7f) * 8f, 0f, 0.6f) {
                    fill(path { m(0f, 0.42f); q(1.1f, 0.1f, 1.9f, 0.6f); q(1.1f, 1.1f, 0f, 0.78f); z() }, Orange)
                    dot(1.7f, 0.6f, 0.26f, White)
                }
            }
        },
        front = {
            ears(Orange, Color(0xFF7A3510), 0.55f, -0.95f, 0.75f, 0.5f, 0f)
            egg(0f, 0.35f, 1.1f, 0.8f, White, alpha = 0.9f)
        },
    )
    HOARD -> Spec(
        Skeleton.CRITTER, Color(0xFF3FBF7F), Round, metal = Materials.Toxic, mirror = true, face = Offset(0.25f, -0.2f), hat = Offset(0.2f, -1.2f),
        behind = {
            for (i in 0 until 9) dot(-1.4f + i * 0.35f, 0.95f - (if (i in 2..6) 0.15f else 0f) - (if (i in 3..5) 0.12f else 0f), 0.22f, Gold, metal = true)
            val flap = sin(t * 4f) * 10f
            rot(flap, -0.3f, -0.6f) { poly(Color(0xFF2E9A62), -0.3f, -0.6f, -1.3f, -1.5f, -1.1f, -0.7f, -1.5f, -0.6f, -0.6f, -0.2f) }
            for (i in 0 until 4) poly(Color(0xFF2E9A62), -0.9f + i * 0.35f, -0.85f + abs(i - 1.5f) * 0.12f, -0.75f + i * 0.35f, -1.25f + abs(i - 1.5f) * 0.12f, -0.6f + i * 0.35f, -0.85f + abs(i - 1.5f) * 0.12f)
        },
        front = {
            egg(0.1f, 0.4f, 1.1f, 0.8f, Color(0xFFB8F0C8))
            poly(Color(0xFFF2E6C8), 0.35f, -0.95f, 0.55f, -1.45f, 0.6f, -0.9f)
            poly(Color(0xFFF2E6C8), -0.25f, -0.95f, -0.3f, -1.45f, -0.05f, -1f)
        },
    )
    BLAZE -> Spec(
        Skeleton.FLYER, Color(0xFFFF7A1A), { oval(-0.8f, -0.9f, 0.8f, 0.7f) }, metal = Materials.Molten, hover = 0.45f, mirror = true,
        face = Offset(0.1f, -0.2f), hat = Offset(0f, -1.6f),
        behind = {
            val ash = battery <= 5 && !charging
            val col = if (ash) Color(0xFF6B6B6B) else Color(0xFFFF7A1A)
            val flap = sin(t * 9f) * 22f
            for (side in listOf(-1f, 1f)) rot(side * flap, side * 0.5f, -0.3f) {
                fill(path { m(side * 0.5f, -0.5f); q(side * 1.6f, -1.6f, side * 2f, -0.6f); q(side * 1.5f, -0.5f, side * 1.7f, 0f); q(side * 1.2f, 0f, side * 0.5f, 0.2f); z() }, col)
            }
            if (!ash) for (i in 0 until 3) curve(-0.6f, 0.4f, -1.2f - i * 0.2f, 0.6f + i * 0.2f, -1.6f - i * 0.3f, 0.3f + sin(t * 5f + i) * 0.3f, Color(0xFFFFC14D), 2f)
        },
        front = {
            val ash = battery <= 5 && !charging
            if (ash) {
                for (i in 0 until 3) curve(0f, -1f - i * 0.3f, 0.2f, -1.2f - i * 0.3f, 0f, -1.4f - i * 0.3f, Color(0xFF9AA3AE), 1.2f, 0.5f)
            } else for (i in 0 until 3) {
                val f = sin(t * 9f + i * 2f) * 0.1f
                poly(if (i == 1) Color(0xFFFFE14D) else Color(0xFFFFA726), -0.35f + i * 0.35f, -0.8f, -0.25f + i * 0.35f + f, -1.45f + abs(i - 1) * 0.25f, -0.1f + i * 0.35f, -0.8f)
            }
            if (charging && battery < 30) for (i in 0 until 4) light(-0.8f + i * 0.55f, -1.4f + hash(i + (t * 4f).toInt()) * 0.6f, 0.05f, Gold)
        },
    )
    BOULDER -> Spec(
        Skeleton.BIPED, Color(0xFFA9B0BA), {
            polyPath(-1f, 0.95f, -1.05f, 0.1f, -0.75f, -0.6f, -0.2f, -0.95f, 0.35f, -0.9f, 0.85f, -0.5f, 1.08f, 0.15f, 0.95f, 0.95f)
        },
        metal = Materials.LiquidChrome, hat = Offset(0f, -0.95f), face = Offset(0f, -0.25f),
        front = {
            light(0f, 0.45f, 0.12f, Color(0xFF5CFFE0), 0.6f + 0.4f * sin(t * 2f))
            pen.stroke(path { m(-0.25f, 0.3f); l(0f, 0.6f); l(0.25f, 0.3f) }, Color(0xFF5CFFE0), 1.2f * d)
        },
    )
    WISP -> Spec(
        Skeleton.FLYER, Color(0xFF5CC8FF), {
            val f = sin(t * 7f) * 0.18f
            path { m(f, -1.65f); q(0.55f, -0.9f, 0.85f, -0.1f); q(1f, 0.75f, 0f, 0.95f); q(-1f, 0.75f, -0.85f, -0.1f); q(-0.55f, -0.9f, f, -1.65f); z() }
        },
        hover = 0.5f, face = Offset(0f, 0.15f), hat = Offset(0f, -0.9f),
        behind = { light(0f, 0f, 0.8f, Color(0xFF5CC8FF), 0.4f) },
        front = {
            val f = sin(t * 9f) * 0.1f
            fill(path { m(f, -0.6f); q(0.45f, -0.1f, 0.45f, 0.35f); q(0.4f, 0.75f, 0f, 0.75f); q(-0.4f, 0.75f, -0.45f, 0.35f); q(-0.45f, -0.1f, f, -0.6f); z() }, Color(0xFFC8F0FF), alpha = 0.8f)
        },
    )
    KRAKEN -> Spec(
        Skeleton.BLOB, Color(0xFF9C2C5A), { oval(-1f, -1.25f, 1f, 0.45f) }, metal = Materials.Plasma, face = Offset(0f, -0.45f), hat = Offset(0f, -1.25f),
        behind = {
            for (side in listOf(-1f, 1f)) for (k in 0 until 2) {
                val reach = sin(t * 1.5f + k + side) * 0.3f
                pen.stroke(path { m(side * (0.5f + k * 0.3f), 0.3f); q(side * (1.6f + k * 0.3f), 0.9f, side * (1.5f + k * 0.2f), -0.5f + reach); q(side * (1.4f + k * 0.2f), -1.1f + reach, side * (1.0f + k * 0.2f), -0.9f + reach) }, Color(0xFF9C2C5A), 3.6f * d)
            }
            for (i in 0 until 4) curve(-0.45f + i * 0.3f, 0.35f, -0.4f + i * 0.3f + sin(t * 2f + i) * 0.1f, 0.7f, -0.5f + i * 0.3f, 1f, Color(0xFF9C2C5A), 3.6f)
        },
        front = { for (i in 0 until 5) dot(-0.6f + i * 0.3f, 0.15f, 0.06f, Color(0xFFFFB3C7)) },
    )
    YETI -> Spec(
        Skeleton.BIPED, Color(0xFFF2F6FA), {
            val n = 24
            Path().apply {
                for (i in 0 until n) {
                    val a = i / n.toFloat() * 2f * PI.toFloat()
                    val rr = if (i % 2 == 0) 1f else 0.9f
                    val x = c.x + cos(a) * rr * r * 1.02f
                    val y = c.y - 0.09f * r + sin(a) * rr * r * 1.09f
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        },
        face = Offset(0f, -0.15f), hat = Offset(0f, -1.2f),
        front = {
            egg(0f, -0.12f, 1.2f, 0.9f, Color(0xFF9EC9FF))
            for (side in listOf(-1f, 1f)) curve(side * 0.45f, -0.95f, side * 0.75f, -1.35f, side * 0.95f, -1.15f, Color(0xFFF2E6C8), 2.4f)
            if (cold) for (i in 0 until 4) light(-1.4f + i * 0.9f, -1.5f + hash(i) * 0.4f, 0.05f, White)
        },
    )
    PRISM -> Spec(
        Skeleton.CRITTER, Color(0xFFF5F2FF), Round, metal = Materials.Pearl, mirror = true, feet = Gold, face = Offset(0.2f, -0.2f), hat = Offset(0f, -1.2f),
        behind = {
            for (i in 0 until 5) curve(-0.3f + i * 0.05f, -1f, -1f - i * 0.1f, -0.9f, -1.3f - i * 0.05f, 0f + i * 0.1f, hsv(i * 60f, 0.6f, 1f), 2f)
            if (unread == 0 && happy) for (i in 0 until 6) pen.stroke(path { m(-2.2f + i * 0.1f, 0.8f); q(0f, -3.2f + i * 0.15f, 2.2f - i * 0.1f, 0.8f) }, hsv(i * 55f, 0.7f, 1f), 1.6f * d, 0.8f)
        },
        front = {
            poly(Gold, 0.45f, -1.0f, 0.95f, -1.95f, 0.75f, -0.9f, metal = true)
            for (i in 0 until 3) line(0.55f + i * 0.1f, -1.2f - i * 0.2f, 0.75f + i * 0.08f, -1.15f - i * 0.2f, Color(0xFFB98222), 0.8f)
        },
    )
    // ---------------- Space Station
    LUNA -> Spec(
        Skeleton.BLOB, Color(0xFF2B2F6B), Round, metal = Materials.Galaxy, rim = Color(0xFFB9C4FF), ink = Color(0xFFF4F0FF), hat = Offset(0f, -1.2f),
        front = {
            val mc = p(0.95f, -1.05f + sin(t * 1.3f) * 0.08f)
            light(0.95f, -1.05f, 0.3f, Color(0xFFB9C4FF), 0.3f)
            if (art != BuddyArt.SHADOW) scope.drawMoonPhase(mc, r * 0.32f, moonPhase())
            for (i in 0 until 3) light((i - 1) * 0.7f, -(0.6f + 0.2f * i), 0.04f, White, 0.4f + 0.6f * sin(t * 2f + i * 2f).coerceAtLeast(0f))
        },
    )
    ASTRO -> Spec(
        Skeleton.BIPED, Color(0xFFEEF1F5), Round, hover = 0.2f, ink = White, face = Offset(0f, -0.28f), hat = Offset(0f, -1.2f),
        behind = {
            slab(-0.85f, -0.6f, -0.45f, 0.4f, Color(0xFFB0B7C0), 0.1f)
            curve(-0.9f, 0.3f, -1.8f, 0.9f, -1.4f, 1.6f, Color(0xFFB0B7C0), 1.2f)
        },
        front = {
            slab(-0.68f, -0.8f, 0.68f, 0.25f, Color(0xFF1B2A44), 0.42f)
            line(0.85f, -0.95f, 1.05f, -1.4f, Color(0xFF9AA3AE), 1.2f)
            light(1.05f, -1.45f, 0.07f, Red, if (cycle(t, 1.2f) < 0.5f) 1f else 0.2f)
            slab(-0.35f, 0.4f, 0.35f, 0.7f, Color(0xFF7DA2D6), 0.05f)
        },
        over = { egg(-0.3f, -0.55f, 0.35f, 0.2f, White, alpha = 0.35f) },
    )
    VOID -> Spec(
        Skeleton.FLYER, Color(0xFF0A0A10), { oval(-0.85f, -0.85f, 0.85f, 0.85f) }, metal = Materials.Obsidian, hover = 0.55f, ink = White,
        face = Offset(0f, -0.1f), rim = Color(0xFFB04DFF), hat = Offset(0f, -0.85f),
        behind = { rot(-14f, 0f, 0f) { pen.stroke(oval(-1.75f, -0.32f, 1.75f, 0.32f), Color(0xFFFF8A3D), 3f * d, 0.8f) } },
        front = {
            rot(-14f, 0f, 0f) { pen.stroke(path { m(-1.75f, 0f); cu(-1.75f, 0.45f, 1.75f, 0.45f, 1.75f, 0f) }, Color(0xFFB04DFF), 3f * d) }
            for (i in 0 until 4) {
                val a = t * 1.5f + i * 1.57f
                light(cos(a) * 1.5f, sin(a) * 0.35f - cos(a) * 0.35f, 0.04f, Color(0xFFFFD54A))
            }
        },
    )
    STREAK -> Spec(
        Skeleton.FLYER, Color(0xFF9EE7FF), { oval(-0.8f, -0.8f, 0.8f, 0.8f) }, metal = Materials.Ice, hover = 0.6f, mirror = true, face = Offset(0.1f, -0.1f),
        hat = Offset(0f, -0.8f),
        behind = {
            fill(path { m(-0.3f, -0.75f); q(-1.6f, -0.6f, -2.6f, 0f); q(-1.6f, 0.6f, -0.3f, 0.75f); z() }, Color(0xFF7DF9FF), alpha = 0.45f)
            for (i in 0 until 4) light(-1f - i * 0.45f, sin(t * 3f + i) * 0.3f, 0.05f, White, 0.8f - i * 0.15f)
        },
    )
    RINGO -> Spec(
        Skeleton.FLYER, Color(0xFFE8B96A), { oval(-0.85f, -0.85f, 0.85f, 0.85f) }, metal = Materials.DripGold, hover = 0.5f, face = Offset(0f, -0.05f),
        hat = Offset(0f, -0.85f),
        behind = { rot(-15f, 0f, 0f) { pen.stroke(oval(-1.6f, -0.35f, 1.6f, 0.35f), Color(0xFFF2D9A6), 3f * d) } },
        front = {
            clip { slab(-1f, -0.55f, 1f, -0.42f, Color(0xFFC98A3D)); slab(-1f, 0.45f, 1f, 0.58f, Color(0xFFC98A3D)) }
            rot(-15f, 0f, 0f) { pen.stroke(path { m(-1.6f, 0f); cu(-1.6f, 0.47f, 1.6f, 0.47f, 1.6f, 0f) }, Color(0xFFF2D9A6), 3f * d) }
            val a = t * 2f
            dot(cos(a) * 1.6f * 0.97f, sin(a) * 0.35f, 0.08f, White)
        },
    )
    PING -> Spec(
        Skeleton.FLYER, Color(0xFFE8B96A), { rbox(-0.5f, -0.7f, 0.5f, 0.45f, 0.08f) }, metal = Materials.DripGold, hover = 0.7f, face = Offset(0f, -0.15f),
        faceScale = 0.75f, hat = Offset(0f, -1.15f),
        behind = {
            for (side in listOf(-1f, 1f)) {
                line(side * 0.5f, -0.15f, side * 0.7f, -0.15f, Silver, 1.2f)
                slab(if (side < 0) -1.65f else 0.7f, -0.45f, if (side < 0) -0.7f else 1.65f, 0.15f, Color(0xFF2B5DBA), 0.03f)
            }
            for (k in 0 until 4) {
                line(-1.65f + k * 0.24f, -0.45f, -1.65f + k * 0.24f, 0.15f, Color(0xFF9EC9FF), 0.6f, 0.6f)
                line(0.7f + k * 0.24f, -0.45f, 0.7f + k * 0.24f, 0.15f, Color(0xFF9EC9FF), 0.6f, 0.6f)
            }
        },
        front = {
            pen.stroke(path { m(-0.3f, -0.85f); q(0f, -1.15f, 0.3f, -0.85f) }, Silver, 1.6f * d)
            line(0f, -0.95f, 0f, -0.7f, Silver, 1f)
            light(0f, -1.0f, 0.06f, Red, if (cycle(t, 1f) < 0.3f) 1f else 0.2f)
            if (happy || cycle(t, 4f) < 0.25f) for (i in 1..2) pen.stroke(path { m(0.55f + i * 0.15f, -1.3f); q(0.75f + i * 0.2f, -1.05f, 0.55f + i * 0.15f, -0.8f) }, White, 1f * d, 0.6f)
        },
    )
    // ---------------- Job Site
    BENNY -> Spec(
        Skeleton.BLOB, Color(0xFF9AA3AE), { rbox(-0.95f, -1.55f, 0.95f, 1f, 0.3f) }, metal = Materials.LiquidChrome, rim = Color(0xFF5CFF8A),
        face = Offset(0f, -0.35f), hat = Offset(0f, -1.55f),
        front = {
            line(-0.95f, -0.55f, 0.95f, -0.55f, Black, 0.8f, 0.35f)
            slab(-0.22f, 0.05f, 0.22f, 0.75f, Color(0xFF2B2F36), 0.06f)
            val tripped = happy || unread >= 20
            val hy = if (tripped) 0.05f + 0.7f * 0.62f else 0.05f + 0.07f
            slab(-0.17f, hy, 0.17f, hy + 0.2f, Color(0xFFDDE2E9), 0.05f)
            val led = if (charging) Color(0xFF5CFF8A) else if (tripped) Color(0xFFFF4A3D) else Color(0xFF5CFF8A)
            light(0.6f, 0.6f, 0.08f, led, if (charging || tripped) 1f else 0.35f)
        },
    )
    MULTIMETER_MIKE -> Spec(
        Skeleton.OBJECT, Color(0xFFFFC93C), { rbox(-0.85f, -1.45f, 0.85f, 0.62f, 0.2f) }, face = Offset(0f, -0.35f), faceScale = 0.7f, hat = Offset(0f, -1.45f),
        front = {
            slab(-0.65f, -1.28f, 0.65f, -0.72f, Color(0xFFB9C8A8), 0.05f)
            text("%.1fV".format(3.0f + battery / 100f * 1.2f), 0f, -1.0f, 0.38f, Color(0xFF26331A))
            dot(0f, 0.25f, 0.24f, Color(0xFF2B2E35))
            val a = (-140f + battery * 2.8f) * PI.toFloat() / 180f
            line(0f, 0.25f, cos(a) * 0.2f, 0.25f + sin(a) * 0.2f, White, 1.2f)
            curve(-0.85f, 0f, -1.4f, 0.3f, -1.25f, 0.85f, Red, 1.6f)
            curve(0.85f, 0f, 1.4f, 0.3f, 1.25f, 0.85f, Black, 1.6f)
        },
    )
    WIRE_NUT -> Spec(
        Skeleton.BLOB, Color(0xFFFF8A1E), { path { m(-0.85f, 1f); q(-0.9f, -0.3f, 0f, -1.35f); q(0.9f, -0.3f, 0.85f, 1f); z() } },
        face = Offset(0f, 0.15f), hat = Offset(0f, -1.25f),
        behind = {
            curve(-0.6f, 0.85f, -1.2f, 0.7f, -1.55f, 0.95f, Copper, 2f)
            curve(0.6f, 0.85f, 1.2f, 0.7f, 1.55f, 0.95f, Copper, 2f)
        },
        front = { for (i in 0 until 4) curve(-0.6f + i * 0.08f, -0.6f + i * 0.35f, 0f, -0.45f + i * 0.35f, 0.6f - i * 0.08f, -0.75f + i * 0.35f, Color(0xFFC85F00), 1f, 0.7f) },
    )
    HARD_HAT_HANK -> Spec(
        Skeleton.BIPED, Color(0xFFF2C9A0), Round, face = Offset(0f, -0.35f), hat = Offset(0f, -1.6f),
        front = {
            fill(path { m(-0.95f, 0.05f); l(0.95f, 0.05f); l(0.9f, 0.8f); q(0f, 1.05f, -0.9f, 0.8f); z() }, Color(0xFFFF7A00))
            slab(-0.95f, 0.38f, 0.95f, 0.5f, Silver)
            fill(path { m(-0.85f, -0.9f); q(-0.85f, -1.75f, 0f, -1.75f); q(0.85f, -1.75f, 0.85f, -0.9f); z() }, Color(0xFFFFD000))
            slab(-1.1f, -0.98f, 1.1f, -0.85f, Color(0xFFFFD000), 0.05f)
            slab(1.0f, -0.1f, 1.45f, 0.5f, Color(0xFFA86B3C), 0.04f)
            slab(1.05f, -0.02f, 1.4f, 0.45f, White, 0.02f)
        },
    )
    CONDUIT -> Spec(
        Skeleton.BLOB, Color(0xFFB0B7C0), {
            union(*segments(6, -1.3f, 0.6f, 0.85f, 0.35f, 0.38f, 0.12f, t * 4f).map { circlePath(it.x, it.y, 0.38f) }.toTypedArray(), circlePath(1.1f, -0.15f, 0.5f))
        },
        metal = Materials.LiquidChrome, mirror = true, speed = 0.8f, face = Offset(1.1f, -0.2f), faceScale = 0.6f, hat = Offset(1.1f, -0.62f),
        front = { segments(6, -1.3f, 0.6f, 0.85f, 0.35f, 0.38f, 0.12f, t * 4f).forEachIndexed { i, o -> if (i % 2 == 1) line(o.x, o.y - 0.38f, o.x, o.y + 0.38f, Color(0xFF6B737E), 1.6f) } },
    )
    BULB -> Spec(
        Skeleton.OBJECT, Color(0xFFFFF6C9), { union(circlePath(0f, -0.55f, 0.95f), rbox(-0.42f, 0.1f, 0.42f, 0.62f)) }, translucent = true,
        face = Offset(0f, -0.6f), hat = Offset(0f, -1.5f),
        behind = { if (happy || charging) light(0f, -0.55f, 1f, Color(0xFFFFF2A0), 0.5f) },
        front = {
            val flicker = hash((t * 10f).toInt()) < 0.04f
            val on = (happy || charging || night) && !flicker
            pen.stroke(path { m(-0.25f, 0.1f); l(-0.15f, -0.25f); l(-0.05f, 0f); l(0.05f, -0.25f); l(0.15f, 0f); l(0.25f, -0.25f) }, if (on) Color(0xFFFFB300) else Color(0xFF8A7A50), 1.2f * d)
            if (on) light(0f, -0.15f, 0.1f, Color(0xFFFFD54A))
            for (i in 0 until 3) slab(-0.45f, 0.18f + i * 0.15f, 0.45f, 0.26f + i * 0.15f, Color(0xFF9AA3AE), 0.04f, metal = true)
        },
    )
    // ---------------- Locker Room
    LINEBACKER -> Spec(
        Skeleton.BIPED, Color(0xFFC62828), Round, ink = White, face = Offset(0f, -0.45f), hat = Offset(0f, -1.3f),
        front = {
            fill(path { m(-0.95f, -0.55f); q(-0.95f, -1.35f, 0f, -1.35f); q(0.95f, -1.35f, 0.95f, -0.55f); z() }, Color(0xFFB0B7C0), metal = true)
            egg(0f, -0.05f, 2.2f, 0.4f, Color(0xFF8E1C1C))
            text("52", 0f, 0.45f, 0.5f, White)
        },
        over = {
            line(-0.55f, -0.38f, 0.55f, -0.38f, Color(0xFF6B737E), 1.2f)
            line(-0.5f, -0.18f, 0.5f, -0.18f, Color(0xFF6B737E), 1.2f)
            line(0f, -0.45f, 0f, -0.1f, Color(0xFF6B737E), 1.2f)
        },
    )
    PINNER -> Spec(
        Skeleton.BIPED, Color(0xFFF0C29E), Round, face = Offset(0f, -0.4f), hat = Offset(0f, -1.2f),
        front = {
            fill(path { m(-0.9f, 0.05f); l(-0.45f, -0.2f); l(-0.4f, 0.1f); l(0.4f, 0.1f); l(0.45f, -0.2f); l(0.9f, 0.05f); l(0.85f, 0.85f); q(0f, 1.05f, -0.85f, 0.85f); z() }, Color(0xFF1E5BD8))
            slab(-0.85f, 0.4f, 0.85f, 0.62f, Gold, 0.05f, metal = true)
            dot(0f, 0.51f, 0.14f, Color(0xFFFFF4C2), metal = true)
            for (side in listOf(-1f, 1f)) dot(side * 0.98f, -0.4f, 0.22f, Color(0xFF2B2E35))
            line(-0.98f, -0.6f, 0.98f, -0.6f, Color(0xFF2B2E35), 1f)
        },
    )
    HOOPER -> Spec(
        Skeleton.BIPED, Color(0xFFFF7F27), Round, face = Offset(0f, -0.35f), hat = Offset(0f, -1.25f),
        front = {
            slab(-0.95f, -0.98f, 0.95f, -0.8f, White, 0.04f)
            text("00", 0f, 0.42f, 0.5f, White)
            val a = t * 9f
            dot(1.2f, -1.25f, 0.34f, Color(0xFFF57C00))
            line(1.2f + cos(a) * 0.34f, -1.25f + sin(a) * 0.1f, 1.2f - cos(a) * 0.34f, -1.25f - sin(a) * 0.1f, Black, 0.8f)
            line(1.2f, -1.59f, 1.2f, -0.91f, Black, 0.8f)
            line(1.1f, -0.85f, 1.15f, -0.2f, Color(0xFFF2C9A0), 2f)
        },
    )
    GYM_RAT -> Spec(
        Skeleton.BIPED, Color(0xFF8C96A3), Round, face = Offset(0f, -0.35f), hat = Offset(0f, -1.25f),
        front = {
            slab(-0.95f, -1.0f, 0.95f, -0.86f, Red, 0.04f)
            val q = cycle(t, 2.4f)
            val y = -0.2f - 1.35f * sin(q * PI.toFloat()).coerceAtLeast(0f)
            line(-1.45f, y, 1.45f, y, Color(0xFF4A505B), 1.8f)
            for (side in listOf(-1f, 1f)) slab(side * 1.25f - 0.08f, y - 0.32f, side * 1.25f + 0.08f, y + 0.32f, Color(0xFF2B2E35), 0.04f)
            if (q in 0.3f..0.7f) light(0.85f, -0.85f, 0.05f, Color(0xFF9FDBFF))
        },
    )
    THE_REF -> Spec(
        Skeleton.BIPED, Color(0xFFF7F7F2), Round, face = Offset(0f, -0.35f), hat = Offset(0f, -1.3f),
        front = {
            clip { for (i in 0 until 5) slab(-1f + i * 0.45f, -0.7f, -0.8f + i * 0.45f, 1.1f, Black) }
            fill(path { m(-0.75f, -0.85f); q(-0.75f, -1.35f, 0f, -1.35f); q(0.75f, -1.35f, 0.75f, -0.85f); z() }, Black)
            slab(-0.1f, -0.92f, 0.95f, -0.82f, Black, 0.04f)
            dot(0.35f, 0.1f, 0.1f, Silver, metal = true)
            line(0f, -0.5f, 0.35f, 0.1f, Color(0xFF2B2E35), 0.7f)
            val q = cycle(t, 8f)
            if (q < 0.25f) slab(1.2f + q * 3f - 0.15f, -1.2f + q * 6f * q - 0.1f, 1.2f + q * 3f + 0.15f, -1.2f + q * 6f * q + 0.1f, Color(0xFFFFD000))
        },
    )
    // ---------------- Spooky Season
    SHEETS -> Spec(
        Skeleton.FLYER, Color(0xFFF4F4F8), { ghost(-1.4f, 0.95f) }, hover = 0.35f, noFace = true, hat = Offset(0f, -1.4f),
        front = {
            val open = if (s.blink > 0f) 0.15f else 1f
            for (side in listOf(-1f, 1f)) egg(side * 0.35f, -0.5f, 0.28f, 0.42f * open, Black)
            egg(0f, -0.05f, 0.22f, if (happy) 0.32f else 0.16f, Black)
            if (night && happy) text("boo", 1.2f, -1.5f, 0.42f, White)
        },
    )
    JACK -> Spec(
        Skeleton.BLOB, Color(0xFFFF8A1E), { union(oval(-1.18f, -0.95f, 0.18f, 1f), oval(-0.6f, -1.08f, 0.6f, 1f), oval(-0.18f, -0.95f, 1.18f, 1f)) },
        noFace = true, hat = Offset(0f, -1.15f),
        front = {
            for (x in listOf(-0.42f, 0.42f)) curve(x, -0.95f, x * 0.6f, 0f, x, 0.95f, Color(0xFFC85F00), 1f, 0.6f)
            slab(-0.1f, -1.4f, 0.1f, -0.95f, Color(0xFF4E7A28), 0.05f)
            val glow = if (night || napping) Color(0xFFFFE14D) else Color(0xFFFFB300)
            poly(glow, -0.6f, -0.25f, -0.25f, -0.25f, -0.42f, -0.6f)
            poly(glow, 0.25f, -0.25f, 0.6f, -0.25f, 0.42f, -0.6f)
            poly(glow, -0.6f, 0.15f, 0.6f, 0.15f, 0.45f, 0.5f, 0.25f, 0.35f, 0f, 0.55f, -0.25f, 0.35f, -0.45f, 0.5f)
            if (night) light(0f, 0f, 0.35f, glow, 0.35f)
        },
    )
    BONES -> Spec(
        Skeleton.BIPED, Color(0xFFEFEDE4), { rbox(-0.95f, -1.3f, 0.95f, 0.3f, 0.85f) }, noFace = true, feet = Color(0xFFEFEDE4), hat = Offset(0f, -1.3f),
        front = {
            val apart = if (held) 0.12f + 0.05f * sin(t * 20f) else 0f
            shift(0f, apart) {
                line(0f, 0.3f, 0f, 0.95f, Color(0xFFEFEDE4), 2.2f)
                for (i in 0 until 3) curve(-0.5f, 0.42f + i * 0.17f, 0f, 0.3f + i * 0.17f, 0.5f, 0.42f + i * 0.17f, Color(0xFFEFEDE4), 1.6f)
            }
            shift(0f, -apart) {
                val open = if (s.blink > 0f) 0.2f else 1f
                for (side in listOf(-1f, 1f)) egg(side * 0.38f, -0.55f, 0.42f, 0.46f * open, Black)
                poly(Black, -0.08f, -0.15f, 0.08f, -0.15f, 0f, -0.3f)
                line(-0.4f, 0.05f, 0.4f, 0.05f, Black, 1f)
                for (i in 0 until 5) line(-0.32f + i * 0.16f, -0.03f, -0.32f + i * 0.16f, 0.13f, Black, 0.8f)
            }
        },
    )
    WICK -> Spec(
        Skeleton.BLOB, Color(0xFFFFB3C7), {
            val top = 1f - (0.9f + 1.5f * battery / 100f)
            rbox(-0.6f, top, 0.6f, 1f, 0.08f)
        },
        faceAt = { Offset(0f, (1f - (0.9f + 1.5f * battery / 100f) + 1f) / 2f - 0.1f) },
        hatAt = { Offset(0f, 1f - (0.9f + 1.5f * battery / 100f) - 0.55f) },
        front = {
            val top = 1f - (0.9f + 1.5f * battery / 100f)
            for (i in 0 until 3) {
                val x = -0.45f + i * 0.45f
                slab(x - 0.09f, top - 0.02f, x + 0.09f, top + 0.25f + hash(i) * 0.3f, Color(0xFFFFD1DE), 0.09f)
            }
            line(0f, top, 0f, top - 0.22f, Black, 1f)
            if (!napping) {
                val f = sin(t * 11f) * 0.05f
                fill(path { m(f, top - 0.75f); q(0.22f, top - 0.35f, 0f, top - 0.18f); q(-0.22f, top - 0.35f, f, top - 0.75f); z() }, Color(0xFFFFB300))
                light(0f, top - 0.38f, 0.12f, Color(0xFFFFE14D), 0.8f)
            }
        },
    )
    // ---------------- Meme Lords
    ROCK -> Spec(
        Skeleton.BLOB, Color(0xFF8A8F98), {
            polyPath(-1f, 1f, -1.05f, 0.1f, -0.75f, -0.55f, -0.2f, -0.85f, 0.35f, -0.8f, 0.85f, -0.45f, 1.08f, 0.15f, 0.95f, 1f)
        },
        metal = Materials.Obsidian, speed = 0f, hat = Offset(0.05f, -0.85f),
        front = {
            clip { for (i in 0 until 7) dot(((i * 37) % 17 - 8) / 8f * 0.8f, ((i * 53) % 13 - 6) / 6f * 0.7f, 0.05f, Black, 0.25f) }
            line(0.1f, -0.8f, 0.1f, -1.35f, Color(0xFF3E9A3A), 1.6f)
            for (side in listOf(-1f, 1f)) rot(side * (35f + sin(t * 2f) * 6f), 0.1f, -1.3f) {
                egg(0.1f + side * 0.22f, -1.38f, 0.45f, 0.22f, Color(0xFF5CC85A))
            }
        },
    )
    LOAF -> Spec(
        Skeleton.BLOB, Color(0xFFF2A65A), { rbox(-1.2f, -0.75f, 1.2f, 1f, 0.7f) }, lazyBlink = true, speed = 0.5f, face = Offset(0f, -0.05f), hat = Offset(0f, -0.85f),
        front = {
            ears(Color(0xFFF2A65A), Pink, 0.6f, -0.6f, 0.55f, 0.45f, 8f)
            for (i in 0 until 3) curve(-0.3f + i * 0.3f, -0.75f, -0.25f + i * 0.3f, -0.55f, -0.3f + i * 0.3f, -0.4f, Color(0xFFC77A30), 1.4f)
            for (i in 0 until 2) curve(0.75f, 0.1f + i * 0.25f, 0.95f, 0.15f + i * 0.25f, 1.15f, 0.1f + i * 0.25f, Color(0xFFC77A30), 1.4f)
        },
    )
    NANA -> Spec(
        Skeleton.BLOB, Color(0xFFFFE135), {
            path { m(-0.25f, -1.55f); q(0.75f, -1.2f, 0.85f, 0f); q(0.85f, 0.9f, 0.05f, 1f); q(0.45f, 0.35f, 0.3f, -0.35f); q(0.15f, -1f, -0.35f, -1.4f); z() }
        },
        face = Offset(0.48f, -0.15f), faceScale = 0.6f, hat = Offset(-0.1f, -1.6f),
        front = {
            slab(-0.38f, -1.75f, -0.18f, -1.45f, Color(0xFF6B4E22), 0.05f)
            dot(0.12f, 0.95f, 0.08f, Color(0xFF6B4E22))
            curve(0.1f, -1.2f, 0.65f, -0.6f, 0.55f, 0.6f, Color(0xFFE0B800), 1f, 0.6f)
        },
    )
    LEFTY -> Spec(
        Skeleton.BLOB, Color(0xFFF5F5F0), {
            path { m(-0.55f, -1.5f); l(0.45f, -1.5f); l(0.45f, 0.2f); q(0.45f, 0.55f, 0.8f, 0.6f); q(1.25f, 0.65f, 1.25f, 0.85f); q(1.25f, 1f, 0.95f, 1f); l(-0.25f, 1f); q(-0.55f, 1f, -0.55f, 0.6f); z() }
        },
        face = Offset(-0.05f, -0.6f), faceScale = 0.75f, hat = Offset(-0.05f, -1.55f),
        front = {
            slab(-0.55f, -1.42f, 0.45f, -1.28f, Red)
            slab(-0.55f, -1.18f, 0.45f, -1.04f, Color(0xFF1E5BD8))
            fill(path { m(0.6f, 1f); q(1.25f, 1f, 1.25f, 0.82f); q(1.2f, 0.62f, 0.85f, 0.6f); z() }, Color(0xFFB0B7C0))
            fill(path { m(-0.55f, 0.55f); q(-0.55f, 1f, -0.2f, 1f); l(0.05f, 1f); q(-0.3f, 0.8f, -0.55f, 0.55f); z() }, Color(0xFFB0B7C0))
        },
    )
    QUACK -> Spec(
        Skeleton.BLOB, Color(0xFFFFD833), { union(oval(-1.15f, -0.25f, 1.05f, 1f), circlePath(0.35f, -0.75f, 0.58f)) },
        mirror = true, face = Offset(0.4f, -0.85f), faceScale = 0.7f, hat = Offset(0.35f, -1.35f),
        behind = { poly(Color(0xFFFFD833), -1.05f, 0.2f, -1.45f, -0.25f, -1.1f, 0.5f) },
        front = {
            egg(1.0f, -0.68f, 0.55f, 0.28f, Color(0xFFFF8A1E))
            curve(-0.6f, 0.3f, -0.1f, 0.65f, 0.35f, 0.3f, Color(0xFFE6B800), 1.6f)
        },
    )
    SHROOM -> Spec(
        Skeleton.BLOB, Color(0xFFF2E6D0), {
            val top = 1f - (0.9f + look.idleMin.coerceAtMost(120) / 120f * 0.8f)
            union(rbox(-0.5f, top, 0.5f, 1f, 0.3f))
        },
        faceAt = { Offset(0f, 1f - (0.9f + look.idleMin.coerceAtMost(120) / 120f * 0.8f) + 0.42f) },
        faceScale = 0.75f,
        hatAt = { Offset(0f, 1f - (0.9f + look.idleMin.coerceAtMost(120) / 120f * 0.8f) - 0.9f) },
        front = {
            val top = 1f - (0.9f + look.idleMin.coerceAtMost(120) / 120f * 0.8f)
            fill(path { m(-1.1f, top + 0.12f); q(-1.1f, top - 1.05f, 0f, top - 1.05f); q(1.1f, top - 1.05f, 1.1f, top + 0.12f); q(0f, top - 0.05f, -1.1f, top + 0.12f); z() }, Red)
            dot(-0.5f, top - 0.35f, 0.15f, White)
            dot(0.2f, top - 0.7f, 0.18f, White)
            dot(0.65f, top - 0.2f, 0.12f, White)
        },
    )
    NIGHT_BUNNY -> Spec(
        Skeleton.BLOB, Color(0xFF3A1F3D), Round, metal = Materials.Obsidian, rim = Color(0xFFFF5FA8), ink = Color(0xFFF4F0FF), hat = Offset(0f, -1.15f),
        behind = {
            for (side in listOf(-1f, 1f)) {
                val flop = if (side > 0) 38f + sin(t * 2f) * 6f else -6f + sin(t * 2.4f) * 3f
                rot(flop * side, side * 0.42f, -0.95f) {
                    egg(side * 0.42f, -1.68f, 0.52f, 1.75f, Color(0xFF3A1F3D))
                    egg(side * 0.42f, -1.68f, 0.32f, 1.35f, Pink)
                }
            }
        },
        front = {
            poly(Color(0xFFFF5FA8), -0.42f, -1.05f, -0.77f, -1.25f, -0.77f, -0.85f)
            poly(Color(0xFFFF5FA8), -0.42f, -1.05f, -0.07f, -1.25f, -0.07f, -0.85f)
            dot(-0.42f, -1.05f, 0.09f, Pink)
            dot(0.55f, -0.75f, 0.13f, White)
            dot(0.5f, -0.75f, 0.035f, Black)
            dot(0.6f, -0.75f, 0.035f, Black)
        },
    )
    // ---------------- World Tour
    JETT -> Spec(
        Skeleton.FLYER, Color(0xFFF2F4F7), { union(oval(-1.2f, -0.58f, 1.05f, 0.62f), polyPath(-0.95f, -0.25f, -1.45f, -1.1f, -1.12f, -1.1f, -0.6f, -0.4f)) },
        hover = 0.6f, mirror = true, face = Offset(0.35f, -0.08f), faceScale = 0.7f, hat = Offset(0.3f, -0.62f),
        behind = { slab(-1.5f, -0.05f, -0.85f, 0.08f, Red, 0.05f, 0.85f) },
        front = {
            clip { slab(-1.3f, 0.18f, 1.1f, 0.3f, Red) }
            slab(-0.55f, 0.02f, 0.4f, 0.2f, Red, 0.08f)
            // The propeller never stops, and spins harder on the charger.
            val spin = t * if (charging) 40f else 22f
            egg(1.17f, 0f, 0.14f, 1.3f, Silver, 0.25f)
            val blade = cos(spin) * 0.62f
            line(1.17f, -blade, 1.17f, blade, Black, 2.2f, 0.85f)
            dot(1.1f, 0f, 0.11f, Red)
        },
    )
    REVS -> Spec(
        Skeleton.BLOB, Color(0xFFE5312B), {
            path {
                m(-1.3f, 0.6f); l(-1.3f, 0.05f); q(-1.25f, -0.2f, -0.9f, -0.25f); l(-0.45f, -0.3f)
                q(-0.2f, -0.95f, 0.35f, -0.9f); q(0.75f, -0.85f, 0.85f, -0.3f); l(1.25f, -0.18f); q(1.4f, -0.1f, 1.4f, 0.2f); l(1.4f, 0.6f); z()
            }
        },
        mirror = true, speed = 1.5f, face = Offset(0.2f, -0.5f), faceScale = 0.6f, hat = Offset(0.2f, -0.95f),
        behind = {
            // The engine revs on the charger: puffs out the back.
            if (charging || walking) for (i in 0 until 3) {
                val k = cycle(t + i * 0.33f, 1f)
                dot(-1.4f - k * 0.8f, 0.4f - k * 0.25f, 0.1f + k * 0.16f, Silver, 1f - k)
            }
        },
        front = {
            clip { slab(-1.4f, -0.02f, 1.5f, 0.1f, White) }
            text("8", -0.75f, 0.3f, 0.42f, White)
            val a = t * when { charging -> 20f; walking -> 12f; else -> 0.5f }
            for (x in listOf(-0.8f, 0.85f)) {
                dot(x, 0.65f, 0.36f, Black)
                dot(x, 0.65f, 0.17f, Silver, metal = true)
                line(x + cos(a) * 0.3f, 0.65f + sin(a) * 0.3f, x - cos(a) * 0.3f, 0.65f - sin(a) * 0.3f, Silver, 1.2f, 0.8f)
            }
        },
    )
    ROAR -> Spec(
        Skeleton.CRITTER, Color(0xFFE8A64A), { union(oval(-1.15f, -0.5f, 1.0f, 0.9f), circlePath(0.45f, -0.35f, 0.62f)) }, mirror = true,
        face = Offset(0.5f, -0.32f), faceScale = 0.8f, hat = Offset(0.45f, -1.05f),
        behind = {
            // The mane fluffs up when the battery is full.
            val fluff = if (battery >= 95 || charging) 1.18f + 0.05f * sin(t * 6f) else 1f
            for (i in 0 until 12) {
                val a = i / 12f * 2f * PI.toFloat() + sin(t * 1.5f) * 0.05f
                dot(0.45f + cos(a) * 0.62f * fluff, -0.35f + sin(a) * 0.62f * fluff, 0.26f * fluff, Color(0xFFB8562A))
            }
            val wag = sin(t * 3f)
            curve(-1.05f, 0.3f, -1.55f, 0.3f + wag * 0.1f, -1.6f, -0.3f + wag * 0.2f, Color(0xFFE8A64A), 2.4f)
            dot(-1.6f, -0.35f + wag * 0.2f, 0.14f, Color(0xFFB8562A))
        },
        front = { for (side in listOf(-1f, 1f)) dot(0.45f + side * 0.42f, -0.84f, 0.15f, Color(0xFFE8A64A)) },
    )
    SCARAB -> Spec(
        Skeleton.CRITTER, Color(0xFFE8B96A), { union(oval(-1.05f, -0.8f, 0.85f, 0.75f), circlePath(0.85f, -0.05f, 0.38f)) }, metal = Materials.DripGold, mirror = true,
        face = Offset(0.85f, -0.08f), faceScale = 0.55f, hat = Offset(0.8f, -0.45f),
        behind = {
            // It rolls a little sun along in front of it.
            light(1.75f, 0.5f, 0.75f, Color(0xFFFFD54A), 0.45f)
            rot(t * if (walking) 220f else 40f, 1.75f, 0.5f) {
                for (i in 0 until 8) {
                    val a = i * PI.toFloat() / 4f
                    line(1.75f + cos(a) * 0.5f, 0.5f + sin(a) * 0.5f, 1.75f + cos(a) * 0.68f, 0.5f + sin(a) * 0.68f, Color(0xFFFFB300), 1.6f)
                }
                dot(1.75f, 0.5f, 0.42f, Color(0xFFFFC93C))
                dot(1.6f, 0.35f, 0.1f, White, 0.6f)
            }
        },
        front = {
            line(-0.1f, -0.78f, -0.1f, 0.72f, Color(0xFF6B4E00), 1.2f, 0.7f)
            for (side in listOf(-1f, 1f)) curve(0.95f + side * 0.05f, -0.4f, 1.1f, -0.9f, 1.25f + side * 0.1f, -0.85f, Color(0xFF6B4E00), 1.2f)
        },
    )
    ATLAS -> Spec(
        Skeleton.OBJECT, Color(0xFF3A8EE6), { circlePath(0f, -0.3f, 0.95f) }, face = Offset(0f, -0.3f), faceScale = 0.8f, hat = Offset(0f, -1.25f),
        behind = { pen.stroke(path { m(-0.25f, -1.4f); q(1.45f, -1.1f, 0.25f, 0.8f) }, Copper, 2.2f * d) },
        front = {
            // Land drifts across the globe: it never stops spinning.
            clip {
                for (i in 0 until 5) {
                    val x = ((i * 0.55f + t * 0.3f) % 2.75f) - 1.35f
                    val squash = (1f - x * x * 0.55f).coerceAtLeast(0.15f)
                    egg(x, -0.3f + (hash(i) - 0.5f) * 1.1f, (0.35f + hash(i + 7) * 0.3f) * squash, 0.3f + hash(i + 3) * 0.3f, Color(0xFF5CC85A))
                }
                egg(0f, -1.18f, 1.2f, 0.35f, White, 0.85f)
                light(-0.35f, -0.75f, 0.35f, White, 0.3f)
            }
        },
    )
    CHIP -> Spec(
        Skeleton.OBJECT, Color(0xFF23272E), { rbox(-0.9f, -1.25f, 0.9f, 0.6f, 0.12f) }, ink = Color(0xFF7DFFB0), rim = Color(0xFF2EFFB0),
        face = Offset(0f, -0.45f), faceScale = 0.8f, hat = Offset(0f, -1.25f),
        behind = {
            for (side in listOf(-1f, 1f)) for (i in 0 until 5) {
                slab(if (side < 0) -1.15f else 0.9f, -1.05f + i * 0.33f, if (side < 0) -0.9f else 1.15f, -0.93f + i * 0.33f, Silver, 0.02f, metal = true)
            }
        },
        front = {
            dot(-0.68f, -1.03f, 0.06f, Color(0xFF8A929E))
            // Its lights blink while it thinks: faster when it's busy.
            val rate = when { charging -> 10f; happy || walking -> 7f; else -> 3f }
            for (i in 0 until 4) {
                val on = hash((t * rate).toInt() * 4 + i) > 0.5f
                light(-0.54f + i * 0.36f, 0.3f, 0.06f, Color(0xFF2EFFB0), if (on) 1f else 0.15f)
            }
        },
    )
    SPROUT -> Spec(
        Skeleton.BLOB, Color(0xFFD9774A), { union(polyPath(-0.85f, -0.55f, 0.85f, -0.55f, 0.65f, 1f, -0.65f, 1f), rbox(-1f, -0.85f, 1f, -0.45f, 0.08f)) },
        speed = 0.7f, face = Offset(0f, 0.2f), faceScale = 0.75f, hat = Offset(0f, -1.75f),
        behind = {
            // A seedling that sways in the breeze, harder in the rain.
            val sway = sin(t * 1.6f) * (if (raining) 18f else 10f)
            rot(sway, 0f, -0.8f) {
                curve(0f, -0.8f, 0.12f, -1.3f, 0f, -1.7f, Color(0xFF3F8A3A), 2.6f)
                rot(-30f, 0f, -1.68f) { egg(-0.38f, -1.7f, 0.72f, 0.32f, Color(0xFF6FCF4A)) }
                rot(30f, 0f, -1.68f) { egg(0.38f, -1.7f, 0.72f, 0.32f, Color(0xFF6FCF4A)) }
            }
        },
        front = { line(-1f, -0.45f, 1f, -0.45f, Color(0xFFA9532E), 1.4f) },
    )
    FINN -> Spec(
        Skeleton.FLYER, Color(0xFFFF8A3D), { oval(-1f, -0.7f, 0.95f, 0.7f) }, hover = 0.5f, mirror = true,
        face = Offset(0.4f, -0.1f), faceScale = 0.7f, hat = Offset(0.2f, -0.7f),
        behind = {
            rot(sin(t * 6f) * 15f, -0.85f, 0f) { poly(Color(0xFFFF8A3D), -0.85f, 0f, -1.6f, -0.65f, -1.6f, 0.65f) }
            poly(Color(0xFFFF8A3D), -0.3f, -0.6f, 0.1f, -1.05f, 0.35f, -0.62f)
        },
        front = {
            clip {
                slab(-0.3f, -1f, -0.08f, 1f, White)
                slab(0.62f, -1f, 0.78f, 1f, White)
            }
            // A fish who blows bubbles.
            for (i in 0 until 3) {
                val k = cycle(t + i * 0.7f, 2.1f)
                pen.stroke(circlePath(1.1f + sin(k * 6f) * 0.1f, -0.3f - k * 1.6f, 0.08f + k * 0.1f), White, 1f * d, 1f - k)
            }
        },
    )
    REX -> Spec(
        Skeleton.BIPED, Color(0xFF5CB85A), { union(oval(-0.9f, -0.55f, 0.9f, 1f), circlePath(0.45f, -0.8f, 0.55f)) }, mirror = true,
        face = Offset(0.55f, -0.85f), faceScale = 0.7f, hat = Offset(0.5f, -1.35f),
        behind = {
            val swish = sin(t * 3f) * 0.12f
            fill(path { m(-0.7f, 0.15f); q(-1.5f, 0.3f + swish, -1.85f, 0.75f + swish); q(-1.3f, 0.78f, -0.6f, 0.65f); z() }, Color(0xFF5CB85A))
            for (i in 0 until 4) poly(Color(0xFFFFB020), -0.75f + i * 0.32f, -0.3f - i * 0.12f, -0.6f + i * 0.32f, -0.68f - i * 0.12f, -0.45f + i * 0.32f, -0.35f - i * 0.12f)
        },
        front = {
            egg(0.2f, 0.4f, 0.9f, 1f, Color(0xFFCDE6A0))
            // Tiny arms.
            line(0.6f, 0.05f, 0.88f, 0.22f + sin(t * 4f) * 0.05f, Color(0xFF4A9A48), 2.2f)
        },
    )
    STELLA -> Spec(
        Skeleton.FLYER, Color(0xFFFFD84F), { polyPath(*StarPoints) }, hover = 0.7f, face = Offset(0f, 0.08f), faceScale = 0.65f, hat = Offset(0f, -1.1f),
        behind = {
            // Shines brighter at night.
            val glow = if (night) 0.75f else 0.3f
            light(0f, 0f, if (night) 2f else 1.2f, Color(0xFFFFE89A), glow * (0.85f + 0.15f * sin(t * 2f)))
            for (i in 0 until 4) {
                val k = cycle(t + i * 0.6f, 2.4f)
                val a = i * 1.7f
                val x = cos(a) * 1.6f
                val y = sin(a) * 1.2f
                val s = 0.15f * sin(k * PI.toFloat())
                line(x - s, y, x + s, y, White, 1f, glow + 0.2f)
                line(x, y - s, x, y + s, White, 1f, glow + 0.2f)
            }
        },
    )
}

/** A five-pointed star in body units, for Stella. */
private val StarPoints = FloatArray(20).also {
    for (i in 0 until 10) {
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        val rr = if (i % 2 == 0) 1.2f else 0.58f
        it[i * 2] = cos(a) * rr
        it[i * 2 + 1] = sin(a) * rr + 0.1f
    }
}
