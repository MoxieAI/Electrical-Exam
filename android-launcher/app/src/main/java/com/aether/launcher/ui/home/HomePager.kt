package com.aether.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.Rect
import com.aether.launcher.data.PageFx
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.ui.components.drawChromeTile
import com.aether.launcher.ui.drawer.withSize
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** How far left (as a fraction of the screen) a swipe must pull before letting go opens the swipe app. */
const val SWIPE_OPEN_AT = 0.2f

/**
 * Horizontal position of the home screen, in pages: 0 is the main page with the clock,
 * 1..[layers] are the layers to its left. Values below 0 mean the user is pulling the swipe
 * app in from the right edge.
 */
@Stable
class HomePager(private val scope: CoroutineScope) {
    private val anim = Animatable(0f)
    val value: Float get() = anim.value

    var layers by mutableIntStateOf(3)

    /** The page it is resting on (or heading to). */
    var current by mutableIntStateOf(0)
        private set

    /** True while a pull to the left is far enough that letting go will open the swipe app. */
    var armed by mutableStateOf(false)
        private set

    var widthPx = 1080f

    /**
     * [dx] is a horizontal finger delta in px; moving right goes to the layers on the left.
     * Each step reads the position inside its own coroutine, so steps that arrive faster than
     * a frame all add up instead of overwriting each other.
     */
    fun dragBy(dx: Float) {
        scope.launch {
            val v = anim.value
            val resist = if (v < 0f || v > layers) 0.5f else 1f
            val next = (v + dx / widthPx * resist).coerceIn(-0.42f, layers + 0.25f)
            armed = next < -SWIPE_OPEN_AT
            anim.snapTo(next)
        }
    }

    /**
     * Ends a drag with [velocity] px/s. Queued behind the drag's last steps, so it decides
     * from where the finger really let go. Calls [onOpen] when the pull to the left went far
     * enough to open the swipe app.
     */
    fun settle(velocity: Float, onOpen: () -> Unit) {
        scope.launch {
            val v = anim.value
            armed = false
            if (v < 0f) {
                if (v < -SWIPE_OPEN_AT || (v < -0.08f && velocity < -2200f)) onOpen()
                animateTo(0)
                return@launch
            }
            val target = when {
                velocity > 900f -> floor(v).toInt() + 1
                velocity < -900f -> ceil(v).toInt() - 1
                else -> v.roundSafe()
            }
            animateTo(target.coerceIn(0, layers), velocity / widthPx)
        }
    }

    fun animateTo(page: Int, velocity: Float = 0f) {
        current = page.coerceIn(0, layers)
        scope.launch { anim.animateTo(current.toFloat(), spring(dampingRatio = 0.82f, stiffness = 260f), initialVelocity = velocity) }
    }

    fun snapHome() {
        current = 0
        armed = false
        scope.launch { anim.snapTo(0f) }
    }
}

/**
 * Places page [index] for the page turn [fx]. In any turn between two pages, the lower page
 * has d > 0 and the page drawn on top of it has d < 0, whichever way the finger goes.
 */
fun Modifier.pageLayer(pager: HomePager, index: Int, fx: PageFx = PageFx.SLIDE): Modifier = graphicsLayer {
    val d = pager.value - index // > 0: this page has moved right, < 0: moved left
    val w = size.width
    // Pulling the swipe app in only nudges the main page aside, whatever the page turn.
    if (index == 0 && d < 0f || fx == PageFx.SLIDE) {
        translationX = (if (index == 0 && d < 0f) d * 0.35f else d) * w
        val k = (if (index == 0 && d < 0f) abs(d) * 0.4f else abs(d)).coerceAtMost(1f)
        // A page sliding away tips back a little and dims, like a layer sinking under the next.
        rotationY = (d * 14f).coerceIn(-14f, 14f)
        val s = 1f - 0.08f * k
        scaleX = s
        scaleY = s
        alpha = 1f - 0.6f * k
        cameraDistance = 14f * density
        return@graphicsLayer
    }
    val u = d.coerceIn(-1f, 1f)
    val k = abs(u)
    val top = u < 0f
    cameraDistance = 22f * density
    when (fx) {
        PageFx.SLIDE -> Unit
        // The pages are faces of a cube turning on its edge.
        PageFx.CUBE -> {
            translationX = u * w
            transformOrigin = TransformOrigin(if (u < 0f) 1f else 0f, 0.5f)
            rotationY = 90f * u
            alpha = 1f - 0.3f * k
        }
        // One card flips over to show the next on its back.
        PageFx.FLIP -> {
            rotationY = 180f * u
            alpha = if (k < 0.5f) 1f else 0f
            val s = 1f - 0.12f * sin(k * PI.toFloat())
            scaleX = s
            scaleY = s
        }
        // A deck: the top card slides over (or off), the one under it sinks back.
        PageFx.STACK -> if (top) {
            translationX = u * w * 1.05f
            rotationZ = u * 9f
            transformOrigin = TransformOrigin(0.5f, 1.2f)
        } else {
            val s = 1f - 0.1f * k
            scaleX = s
            scaleY = s
            alpha = 1f - 0.55f * k
        }
        // Fly through: the old page rushes past you, the new one comes up from the distance.
        PageFx.ZOOM -> {
            val s = if (top) 1f - 0.45f * k else 1f + 0.7f * k
            scaleX = s
            scaleY = s
            alpha = (1f - k * 1.2f).coerceIn(0f, 1f)
        }
        // A round portal opens on the new page; the old one swirls away.
        PageFx.PORTAL -> if (top) {
            val r = (1f - k) * size.maxDimension * 0.75f
            clip = true
            shape = GenericShape { sz, _ -> addOval(Rect(Offset(sz.width / 2f, sz.height * 0.45f), r.coerceAtLeast(0.5f))) }
        } else {
            rotationZ = k * 40f
            val s = 1f - 0.35f * k
            scaleX = s
            scaleY = s
            alpha = 1f - k
        }
        // Pages ride a big wheel below the screen.
        PageFx.ROTATE -> {
            transformOrigin = TransformOrigin(0.5f, 2.2f)
            rotationZ = u * 32f
            alpha = 1f - 0.35f * k
        }
        // Pages fold up toward the far edge like an accordion.
        PageFx.ACCORDION -> {
            transformOrigin = TransformOrigin(if (top) 0f else 1f, 0.5f)
            scaleX = (1f - k).coerceAtLeast(0.001f)
            alpha = 1f - 0.4f * k
        }
        // The old page melts down the screen; the new one drops in from above.
        PageFx.MELT -> if (top) {
            translationY = -k * size.height * 0.35f
            alpha = 1f - k
        } else {
            transformOrigin = TransformOrigin(0.5f, 0f)
            translationY = k * k * size.height * 0.6f
            scaleY = 1f + 0.5f * k
            scaleX = 1f - 0.12f * k
            alpha = 1f - 0.9f * k
        }
        // The page jumps between frames, flickers and tears.
        PageFx.GLITCH -> {
            val step = kotlin.math.floor(u * 14f)
            val jitter = (sin(step * 12.9898f) * 43758.547f).let { it - kotlin.math.floor(it) } - 0.5f
            val shake = k * (1f - k) * 4f
            translationX = u * w + jitter * 48f * density * shake
            translationY = jitter * 10f * density * shake
            scaleX = 1f + jitter * 0.08f * shake
            alpha = if (abs(jitter) > 0.38f && shake > 0.3f) 0.35f else 1f - 0.3f * k
        }
        // A haunted door creaks open on its hinge; the room behind it is dim until it is wide open.
        PageFx.DOOR -> if (top) {
            transformOrigin = TransformOrigin(if (pager.value > index) 1f else 0f, 0.5f)
            rotationY = (if (pager.value > index) 1f else -1f) * 105f * k
            alpha = if (k < 0.75f) 1f else (1f - k) * 4f
        } else {
            val s = 0.92f + 0.08f * (1f - k)
            scaleX = s
            scaleY = s
            alpha = 1f - 0.5f * k
        }
        // Spun away in a whirl of color; the next page spins in to meet it.
        PageFx.SPIN -> if (top) {
            rotationZ = u * 200f
            val s = 1f - 0.65f * k
            scaleX = s
            scaleY = s
            alpha = 1f - k
        } else {
            rotationZ = -u * 70f
            val s = 1f - 0.35f * k
            scaleX = s
            scaleY = s
            alpha = 1f - 0.85f * k
        }
        // The next page shows through a heart that grows to fill the screen.
        PageFx.HEART -> if (top) {
            val r = (1f - k) * size.maxDimension * 1.05f
            clip = true
            shape = GenericShape { sz, _ ->
                val cx = sz.width / 2f
                val cy = sz.height * 0.48f
                val rr = r.coerceAtLeast(0.5f)
                moveTo(cx, cy + rr * 0.9f)
                cubicTo(cx - rr * 1.4f, cy - rr * 0.1f, cx - rr * 0.7f, cy - rr * 1.1f, cx, cy - rr * 0.35f)
                cubicTo(cx + rr * 0.7f, cy - rr * 1.1f, cx + rr * 1.4f, cy - rr * 0.1f, cx, cy + rr * 0.9f)
                close()
            }
        } else {
            // A heartbeat as the page goes.
            val beat = 1f - 0.08f * k + 0.04f * sin(k * PI.toFloat() * 4f)
            scaleX = beat
            scaleY = beat
            alpha = 1f - 0.6f * k
        }
        // A stage curtain: the page gathers up toward the top to reveal the next.
        PageFx.CURTAIN -> if (top) {
            transformOrigin = TransformOrigin(0.5f, 0f)
            scaleY = (1f - k).coerceAtLeast(0.001f)
            scaleX = 1f - 0.08f * sin(k * PI.toFloat())
            alpha = 1f - 0.4f * k
        } else {
            val s = 1f - 0.06f * k
            scaleX = s
            scaleY = s
            alpha = 1f - 0.45f * k
        }
    }
}

/**
 * Dots for the pages, layers on the left and home (a little house) on the right. A chrome
 * pill flows between them as you swipe.
 */
@Composable
fun PageDots(pager: HomePager, accent: () -> Color, material: ChromeMaterial, modifier: Modifier = Modifier) {
    val count = pager.layers + 1
    Canvas(modifier.width((count * 18 + 14).dp).height(14.dp)) {
        val gap = 18.dp.toPx()
        val cy = size.height / 2f
        val r = 3.dp.toPx()
        // Page i sits at slot (layers - i): the furthest layer on the far left.
        fun x(slot: Float) = 7.dp.toPx() + slot * gap + gap / 2f
        for (i in 0 until count) {
            val cx = x((pager.layers - i).toFloat())
            if (i == 0) {
                val house = Path().apply {
                    moveTo(cx - r * 1.3f, cy + r * 1.2f)
                    lineTo(cx - r * 1.3f, cy - r * 0.2f)
                    lineTo(cx, cy - r * 1.5f)
                    lineTo(cx + r * 1.3f, cy - r * 0.2f)
                    lineTo(cx + r * 1.3f, cy + r * 1.2f)
                    close()
                }
                drawPath(house, Color.White.copy(alpha = 0.55f))
            } else {
                drawCircle(Color.White.copy(alpha = 0.45f), r, Offset(cx, cy))
            }
        }
        // The pill stretches toward the page you're heading to.
        val v = pager.value.coerceIn(0f, pager.layers.toFloat())
        val from = x(pager.layers - floor(v))
        val to = x(pager.layers - ceil(v))
        val frac = v - floor(v)
        val stretch = sin(frac * Math.PI.toFloat())
        val center = from + (to - from) * frac
        val half = r * 1.6f + stretch * gap * 0.35f
        val glow = accent()
        drawRoundRect(glow, Offset(center - half - 2.dp.toPx(), cy - r * 1.6f - 2.dp.toPx()), Size(half * 2 + 4.dp.toPx(), r * 3.2f + 4.dp.toPx()), CornerRadius(r * 3f), alpha = 0.25f)
        drawRoundRect(
            Brush.verticalGradient(material.ramp.map { it.second }, startY = cy - r * 1.6f, endY = cy + r * 1.6f),
            Offset(center - half, cy - r * 1.6f),
            Size(half * 2, r * 3.2f),
            CornerRadius(r * 1.6f),
        )
    }
}

/**
 * The swipe app being pulled in from the right edge: a bulge of liquid metal with the app
 * riding it. It swells as you pull and lights up once letting go will open it.
 */
@Composable
fun SwipeOpenEdge(pager: HomePager, app: AppInfo?, iconMaterial: ChromeMaterial?, accent: () -> Color, modifier: Modifier = Modifier) {
    val material = iconMaterial ?: Materials.LiquidChrome
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val family = LocalTextFamily.current
    Box(modifier.fillMaxWidth().fillMaxHeight()) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
            val pull = (-pager.value / SWIPE_OPEN_AT).coerceIn(0f, 1.6f)
            if (pull <= 0.001f) return@Canvas
            val w = size.width
            val h = size.height
            val cy = h * 0.5f
            val depth = w * 0.3f * pull.coerceAtMost(1.3f)
            val spread = h * (0.22f + 0.1f * pull)
            val ready = pull >= 1f
            val glow = accent()
            // The bulge: a smooth hump out of the right edge.
            val bulge = Path().apply {
                moveTo(w, cy - spread)
                cubicTo(w, cy - spread * 0.45f, w - depth, cy - spread * 0.5f, w - depth, cy)
                cubicTo(w - depth, cy + spread * 0.5f, w, cy + spread * 0.45f, w, cy + spread)
                close()
            }
            drawPath(bulge, glow.copy(alpha = if (ready) 0.35f else 0.18f), style = Stroke(10.dp.toPx()))
            drawPath(bulge, Brush.horizontalGradient(material.ramp.map { it.second }, startX = w - depth, endX = w))
            // The app riding the bulge, growing as it comes in.
            val t = time.value
            val iconSize = 56.dp.toPx() * (0.45f + 0.55f * pull.coerceAtMost(1f)) * (if (ready) 1.08f + 0.04f * sin(t * 10f) else 1f)
            val cx = w - depth * 0.55f - iconSize * 0.15f
            if (ready) drawCircle(glow, iconSize * 0.9f, Offset(cx, cy), alpha = 0.3f)
            if (app != null) {
                translate(cx - iconSize / 2f, cy - iconSize / 2f) {
                    withSize(Size(iconSize, iconSize)) {
                        if (iconMaterial != null) {
                            drawChromeTile(app, iconMaterial, t, tilt.value, 0f, glow = ready)
                        } else {
                            drawImage(app.icon, dstSize = IntSize(iconSize.roundSafe(), iconSize.roundSafe()), filterQuality = FilterQuality.Medium)
                        }
                    }
                }
            }
        }
        val label = if (app == null) "Long-press an app → Swipe app" else app.label
        BasicText(
            label,
            style = TextStyle(
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                fontFamily = family,
                shadow = Shadow(Color.Black.copy(alpha = 0.9f), Offset(0f, 1f), 8f),
            ),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset { IntOffset((-16).dp.roundToPx(), 52.dp.roundToPx()) }
                .width(200.dp)
                .graphicsLayer { alpha = ((-pager.value / SWIPE_OPEN_AT) - 0.3f).coerceIn(0f, 1f) },
        )
    }
}
