package com.aether.launcher.ui.drawer

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppKind
import com.aether.launcher.ui.components.drawAppScene
import com.aether.launcher.ui.components.drawChromeTile
import com.aether.launcher.ui.components.rimColor
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import com.aether.launcher.ui.theme.clampTo

/** Scroll position of a carousel, in items: 2.5 is halfway between the third and fourth app. */
@Stable
class CarouselState(private val scope: CoroutineScope) {
    private val anim = Animatable(0f)
    val position: Float get() = anim.value
    var count = 0

    private val last get() = (count - 1).coerceAtLeast(0)

    fun dragBy(items: Float) {
        scope.launch { anim.snapTo((anim.value + items).coerceIn(-0.45f, last + 0.45f)) }
    }

    /** Lets go with [velocity] items per second, coasting to the nearest app. */
    fun fling(velocity: Float) {
        // Queued behind the drag's last steps, so it coasts from where the finger let go.
        scope.launch {
            val target = (anim.value + velocity * 0.3f).roundSafe().coerceIn(0, last)
            anim.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 120f), initialVelocity = velocity)
        }
    }

    fun scrollTo(index: Int) {
        scope.launch { anim.animateTo(index.coerceIn(0, last).toFloat(), spring(dampingRatio = 0.85f, stiffness = 180f)) }
    }
}

/** Ticks as each app passes the middle, like the detents of a jukebox dial. */
@Composable
private fun DetentTicks(state: CarouselState) {
    val view = LocalView.current
    LaunchedEffect(state) {
        snapshotFlow { state.position.roundSafe() }.drop(1).collect {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
}

private val TitleStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
private val SubtitleStyle = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, letterSpacing = 1.5.sp, textAlign = TextAlign.Center)

fun kindName(kind: AppKind): String = when (kind) {
    AppKind.OTHER -> "APP"
    else -> kind.name
}

/**
 * Apps as big glossy cards in a 3D row, like flipping through albums in a music app. Each card
 * plays a little animation of what the app does instead of a picture of a record. Swipe to
 * flip through; tap the middle card to open it, a side card to bring it to the middle; drag
 * down to close the drawer.
 */
@Composable
fun CoverFlow(
    apps: List<AppInfo>,
    state: CarouselState,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    onPull: (Float) -> Unit,
    onPullEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    state.count = apps.size
    DetentTicks(state)
    val fx = LocalTouchFx.current
    val family = LocalTextFamily.current
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val center by remember(apps) { derivedStateOf { state.position.roundSafe().coerceIn(0, (apps.size - 1).coerceAtLeast(0)) } }

    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { coords[0] = it }) {
        val density = LocalDensity.current
        val card = minOf(maxWidth * 0.64f, maxHeight * 0.46f, 280.dp)
        val cardPx = with(density) { card.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        // Card, its reflection and the title, as one block sitting a little above the middle.
        val cardTop = ((maxHeight - card * 1.2f - 64.dp) * 0.42f).coerceAtLeast(12.dp)
        val cardTopPx = with(density) { cardTop.toPx() }

        fun cardBounds(): Rect {
            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
            return Rect(Offset(origin.x + (widthPx - cardPx) / 2f, origin.y + cardTopPx), Size(cardPx, cardPx))
        }

        fun indexAt(x: Float): Int {
            val dx = x - widthPx / 2f
            if (abs(dx) < cardPx * 0.5f) return center
            val n = 1 + floor(((abs(dx) - cardPx * 0.5f) / (cardPx * 0.3f)).coerceAtLeast(0f)).toInt()
            return (center + sign(dx).toInt() * n).clampTo(0, apps.lastIndex)
        }

        Box(
            Modifier
                .fillMaxSize()
                .draggable(
                    rememberDraggableState { state.dragBy(-it / (cardPx * 0.62f)) },
                    Orientation.Horizontal,
                    onDragStopped = { v -> state.fling(-v / (cardPx * 0.62f)) },
                )
                .draggable(rememberDraggableState { onPull(it) }, Orientation.Vertical, onDragStopped = { onPullEnd(it) })
                .pointerInput(apps) {
                    detectTapGestures(
                        onTap = { at ->
                            if (apps.isEmpty()) return@detectTapGestures
                            val i = indexAt(at.x)
                            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
                            fx.burst(origin + at, apps[i].accent)
                            if (i == center) onLaunch(apps[i], cardBounds()) else state.scrollTo(i)
                        },
                        onLongPress = { at ->
                            if (apps.isNotEmpty() && indexAt(at.x) == center) onLongPress(apps[center], cardBounds())
                        },
                    )
                },
        ) {
            val range = (center - 5).coerceAtLeast(0)..(center + 5).coerceAtMost(apps.lastIndex)
            // Far cards first, so nearer ones cover them.
            for (i in range.sortedByDescending { abs(it - center) }) {
                val app = apps[i]
                key(app.key) {
                    Column(
                        Modifier
                            .offset { IntOffset(((widthPx - cardPx) / 2f).roundSafe(), cardTopPx.roundSafe()) }
                            .width(card)
                            .graphicsLayer {
                                val d = i - state.position
                                val ad = abs(d)
                                val near = ad.coerceAtMost(1f)
                                val side = sign(d)
                                translationX = side * (near * cardPx * 0.62f + (ad - near) * cardPx * 0.3f)
                                rotationY = side * near * -58f
                                val shown = appear()
                                val s = (1f - 0.18f * near) * (0.7f + 0.3f * shown)
                                scaleX = s
                                scaleY = s
                                alpha = (1f - (ad - 4f).coerceIn(0f, 1f)) * shown.coerceIn(0f, 1f)
                                cameraDistance = 14f * density.density
                            }
                            .semantics { contentDescription = app.label },
                    ) {
                        AppCard(app, Modifier.size(card))
                        CardReflection(app, Modifier.size(card, card * 0.38f))
                    }
                }
            }

            if (apps.isNotEmpty()) {
                val app = apps[center]
                Column(
                    Modifier
                        .fillMaxWidth()
                        .offset(y = cardTop + card + card * 0.2f)
                        .padding(horizontal = 32.dp)
                        .graphicsLayer { alpha = appear().coerceIn(0f, 1f) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(app.label, style = TitleStyle.copy(fontFamily = family), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    BasicText("${kindName(app.kind)}  ·  ${center + 1} / ${apps.size}", style = SubtitleStyle.copy(fontFamily = family))
                }
            }
        }
    }
}

/** One cover: glass tile, the app's animated scene (or its chrome icon), a small icon badge and a neon edge. */
@Composable
fun AppCard(app: AppInfo, modifier: Modifier = Modifier) {
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val look = LocalIconLook.current
    Canvas(modifier) { drawAppCard(app, look.material, time.value, tilt.value, look.glow) }
}

@Composable
private fun CardReflection(app: AppInfo, modifier: Modifier) {
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val look = LocalIconLook.current
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val w = size.width
        // The card mirrored under itself, fading into the floor.
        val h = size.height
        scale(1f, -1f, Offset(w / 2f, 0f)) {
            translate(top = -w - 4.dp.toPx()) {
                withSize(Size(w, w)) { drawAppCard(app, look.material, time.value, tilt.value, glow = false) }
            }
        }
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent)),
            size = Size(w, h),
            blendMode = BlendMode.DstIn,
        )
    }
}

/** Runs [block] as if the canvas were [size], then puts the real size back. */
inline fun DrawScope.withSize(size: Size, block: DrawScope.() -> Unit) {
    val old = drawContext.size
    drawContext.size = size
    try {
        block()
    } finally {
        drawContext.size = old
    }
}

private fun DrawScope.drawIconOrTile(app: AppInfo, material: com.aether.launcher.ui.theme.ChromeMaterial?, t: Float, tilt: Offset, phase: Float) {
    if (material != null) {
        drawChromeTile(app, material, t, tilt, phase, glow = false)
    } else {
        drawImage(app.icon, dstSize = IntSize(size.width.roundSafe(), size.height.roundSafe()), filterQuality = FilterQuality.Medium)
    }
}

fun DrawScope.drawAppCard(app: AppInfo, material: com.aether.launcher.ui.theme.ChromeMaterial?, t: Float, tilt: Offset, glow: Boolean) {
    val m = material ?: Materials.LiquidChrome
    val w = size.width
    val corner = CornerRadius(w * 0.1f)
    val phase = (app.key.hashCode() % 1000) / 100f
    val rim = if (material == null) app.accent else rimColor(m, app.accent, t, phase)
    drawRoundRect(Brush.verticalGradient(listOf(m.tileTop, m.tileBottom)), cornerRadius = corner)
    drawRoundRect(
        radialBrush(listOf(rim.copy(alpha = 0.32f), Color.Transparent), center = Offset(w * 0.5f, w * 0.45f), radius = w * 0.6f),
        cornerRadius = corner,
    )
    var scene = false
    inset(w * 0.12f) { scene = drawAppScene(app.kind, t + phase, m, rim) }
    if (!scene) {
        // No scene for this app: its icon floats and turns slowly, ringed by orbiting light.
        val c = Offset(w / 2f, w / 2f)
        for (k in 0 until 3) {
            val a = t * (0.9f + k * 0.3f) + k * 2.1f
            val r = w * (0.34f + 0.03f * k)
            val p = c + Offset(cos(a) * r, sin(a) * r * 0.42f)
            drawCircle(rim, w * 0.018f, p, alpha = 0.5f + 0.5f * sin(a).coerceAtLeast(0f))
        }
        val bob = sin(t * 1.6f + phase) * w * 0.025f
        translate(w * 0.24f, w * 0.22f + bob) {
            withSize(Size(w * 0.52f, w * 0.52f)) { drawIconOrTile(app, material, t, tilt, phase) }
        }
    } else {
        // A small badge so similar scenes (two chat apps) are still told apart.
        val b = w * 0.2f
        translate(w * 0.06f, w - b - w * 0.06f) {
            withSize(Size(b, b)) { drawIconOrTile(app, material, t, tilt, phase) }
        }
    }
    // Gloss and neon edge.
    drawRoundRect(
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), start = Offset.Zero, end = Offset(w * 0.6f, w * 0.6f)),
        cornerRadius = corner,
    )
    if (glow) drawRoundRect(rim, cornerRadius = corner, style = Stroke(6.dp.toPx()), alpha = 0.18f)
    drawRoundRect(rim, cornerRadius = corner, style = Stroke(1.6.dp.toPx()), alpha = 0.9f)
}

/**
 * Apps on a spinning drum, like the title strips of a jukebox: drag up and down to spin it;
 * the app in the middle window shows its animation. Tap the middle to open; pull down at
 * the top to close the drawer.
 */
@Composable
fun JukeboxWheel(
    apps: List<AppInfo>,
    state: CarouselState,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    onPull: (Float) -> Unit,
    onPullEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    state.count = apps.size
    DetentTicks(state)
    val fx = LocalTouchFx.current
    val look = LocalIconLook.current
    val time = LocalAnimTime.current
    val family = LocalTextFamily.current
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val center by remember(apps) { derivedStateOf { state.position.roundSafe().coerceIn(0, (apps.size - 1).coerceAtLeast(0)) } }
    val pulling = remember { BooleanArray(1) }

    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { coords[0] = it }) {
        val density = LocalDensity.current
        val rowH = 78.dp
        val rowPx = with(density) { rowH.toPx() }
        val midY = maxHeight * 0.42f
        val midPx = with(density) { midY.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val radius = rowPx * 2.9f
        val m = look.material ?: Materials.LiquidChrome

        fun rowBounds(): Rect {
            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
            return Rect(origin.x + 16.dp.value * density.density, origin.y + midPx - rowPx / 2f, origin.x + widthPx - 16.dp.value * density.density, origin.y + midPx + rowPx / 2f)
        }

        fun indexAt(y: Float): Int {
            val dy = ((y - midPx) / radius).coerceIn(-0.99f, 0.99f)
            val angle = kotlin.math.asin(dy) * 180f / PI.toFloat()
            return (state.position + angle / 20f).roundSafe().clampTo(0, apps.lastIndex)
        }

        Box(
            Modifier
                .fillMaxSize()
                // The selection window, behind the drum.
                .drawBehind {
                    val top = midPx - rowPx / 2f - 4.dp.toPx()
                    val left = 12.dp.toPx()
                    val shape = CornerRadius(22.dp.toPx())
                    val sz = Size(size.width - left * 2f, rowPx + 8.dp.toPx())
                    val accent = m.rim ?: Color(0xFFCFE0FF)
                    drawRoundRect(Color.White.copy(alpha = 0.08f), Offset(left, top), sz, shape)
                    drawRoundRect(accent, Offset(left, top), sz, shape, style = Stroke(1.5.dp.toPx()), alpha = 0.7f)
                    drawRoundRect(accent, Offset(left, top), sz, shape, style = Stroke(7.dp.toPx()), alpha = 0.12f + 0.06f * sin(time.value * 2f))
                }
                .draggable(
                    rememberDraggableState { delta ->
                        if (pulling[0] || (state.position <= 0.01f && delta > 0f)) {
                            pulling[0] = true
                            onPull(delta)
                        } else {
                            state.dragBy(-delta / rowPx)
                        }
                    },
                    Orientation.Vertical,
                    onDragStopped = { v ->
                        if (pulling[0]) onPullEnd(v) else state.fling(-v / rowPx)
                        pulling[0] = false
                    },
                )
                .pointerInput(apps) {
                    detectTapGestures(
                        onTap = { at ->
                            if (apps.isEmpty()) return@detectTapGestures
                            val i = indexAt(at.y)
                            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
                            fx.burst(origin + at, apps[i].accent)
                            if (i == center) onLaunch(apps[i], rowBounds()) else state.scrollTo(i)
                        },
                        onLongPress = { at ->
                            if (apps.isNotEmpty() && indexAt(at.y) == center) onLongPress(apps[center], rowBounds())
                        },
                    )
                },
        ) {
            val range = (center - 5).coerceAtLeast(0)..(center + 5).coerceAtMost(apps.lastIndex)
            for (i in range) {
                val app = apps[i]
                key(app.key) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(rowH)
                            .offset { IntOffset(0, (midPx - rowPx / 2f).roundSafe()) }
                            .graphicsLayer {
                                val d = i - state.position
                                val angle = (d * 20f).coerceIn(-89f, 89f)
                                val rad = angle * PI.toFloat() / 180f
                                translationY = sin(rad) * radius
                                rotationX = -angle
                                val c = cos(rad).coerceAtLeast(0f)
                                val shown = appear().coerceIn(0f, 1f)
                                alpha = c.pow(1.4f) * shown
                                val s = 0.82f + 0.18f * c
                                scaleX = s
                                scaleY = s
                                translationX = (1f - shown) * 60.dp.toPx() * (1 + abs(d))
                                cameraDistance = 12f * density.density
                            }
                            .padding(horizontal = 30.dp)
                            .semantics { contentDescription = app.label },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Canvas(Modifier.size(54.dp)) {
                            val t = time.value
                            val mat = look.material
                            if (mat != null) {
                                drawChromeTile(app, mat, t, Offset.Zero, i * 1.3f, glow = false, living = look.living)
                            } else {
                                drawImage(app.icon, dstSize = IntSize(size.width.roundSafe(), size.height.roundSafe()), filterQuality = FilterQuality.Medium)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        BasicText(
                            app.label,
                            style = TextStyle(color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium, fontFamily = family),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // The app in the window plays its animation.
                        Box(
                            Modifier.size(62.dp).graphicsLayer {
                                val d = abs(i - state.position)
                                val k = (1f - d * 1.6f).coerceIn(0f, 1f)
                                alpha = k
                                scaleX = 0.6f + 0.4f * k
                                scaleY = 0.6f + 0.4f * k
                            },
                        ) {
                            if (abs(i - center) <= 1) AppCard(app, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}
