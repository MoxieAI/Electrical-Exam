package com.aether.launcher.ui.drawer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.drawChromeTile
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A plain alphabetical list: small living icon, name, and what kind of app it is. The
 * quickest layout for long app lists; the A–Z rail jumps through it.
 */
@Composable
fun DrawerList(
    apps: List<AppInfo>,
    state: LazyListState,
    nested: NestedScrollConnection,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val family = LocalTextFamily.current
    LazyColumn(
        state = state,
        modifier = modifier.fillMaxSize().nestedScroll(nested),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(apps, key = { _, app -> app.key }) { index, app ->
            val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
            fun bounds(): Rect? = coords[0]?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }
            Row(
                Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .graphicsLayer {
                        val visible = (index - state.firstVisibleItemIndex).coerceIn(0, 12)
                        val k = ((appear() - visible * 0.04f) / 0.6f).coerceIn(0f, 1f)
                        alpha = k
                        translationX = (1f - k) * 40.dp.toPx()
                    }
                    .pointerInput(app.key) {
                        detectTapGestures(
                            onTap = { onLaunch(app, bounds()) },
                            onLongPress = { bounds()?.let { b -> onLongPress(app, b) } },
                        )
                    }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.onGloballyPositioned { coords[0] = it }) {
                    AppIcon(
                        app = app,
                        phase = index * 0.6f,
                        showLabel = false,
                        iconSize = 42.dp,
                        onClick = { onLaunch(app, it) },
                        onLongClick = { onLongPress(app, it) },
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(
                        app.label,
                        style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = family),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        kindName(app.kind),
                        style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, letterSpacing = 1.2.sp, fontFamily = family),
                    )
                }
                // A small dot in the app's own color.
                Canvas(Modifier.padding(start = 8.dp).width(8.dp).height(8.dp)) { drawCircle(app.accent) }
            }
        }
    }
}

/**
 * Apps riding a tilted ring around a glowing core, like moons. Swipe sideways to spin the
 * ring; the app at the front is big and named; tap it to open, or tap another to bring it
 * round to the front.
 */
@Composable
fun OrbitDrawer(
    apps: List<AppInfo>,
    state: CarouselState,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    onPull: (Float) -> Unit,
    onPullEnd: (Float) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    state.count = apps.size
    val time = LocalAnimTime.current
    val look = LocalIconLook.current
    val fx = LocalTouchFx.current
    val family = LocalTextFamily.current
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val front by remember(apps) { derivedStateOf { state.position.roundSafe().coerceIn(0, (apps.size - 1).coerceAtLeast(0)) } }
    // How many apps share the ring at once.
    val slots = 12

    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { coords[0] = it }) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val tile = with(density) { 64.dp.toPx() }
        val center = Offset(w / 2f, h * 0.42f)
        val rx = w * 0.38f
        val ry = h * 0.17f

        /** Where app [i] sits, how big it is (0..1 depth), and whether it's on the ring at all. */
        fun place(i: Int): Triple<Offset, Float, Boolean> {
            val k = i - state.position
            val angle = k * (2f * PI.toFloat() / slots)
            val onRing = abs(k) <= slots / 2f
            val depth = (cos(angle) + 1f) / 2f
            return Triple(center + Offset(sin(angle) * rx, cos(angle) * ry), depth, onRing)
        }

        fun boundsOf(i: Int): Rect {
            val (p, depth, _) = place(i)
            val s = tile * (0.55f + 0.75f * depth)
            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
            return Rect(origin + p - Offset(s / 2f, s / 2f), Size(s, s))
        }

        fun indexAt(at: Offset): Int? {
            var best: Int? = null
            var bestDepth = -1f
            for (i in apps.indices) {
                val (p, depth, onRing) = place(i)
                if (!onRing) continue
                val s = tile * (0.55f + 0.75f * depth)
                if ((at - p).getDistance() < s * 0.6f && depth > bestDepth) {
                    best = i
                    bestDepth = depth
                }
            }
            return best
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = "App orbit" }
                .draggable(
                    rememberDraggableState { state.dragBy(-it / (w * 0.22f)) },
                    Orientation.Horizontal,
                    onDragStopped = { v -> state.fling(-v / (w * 0.22f)) },
                )
                .draggable(rememberDraggableState { onPull(it) }, Orientation.Vertical, onDragStopped = { onPullEnd(it) })
                .pointerInput(apps) {
                    detectTapGestures(
                        onTap = { at ->
                            val i = indexAt(at) ?: return@detectTapGestures
                            val origin = coords[0]?.positionInRoot() ?: Offset.Zero
                            fx.burst(origin + at, apps[i].accent)
                            if (i == front) onLaunch(apps[i], boundsOf(i)) else state.scrollTo(i)
                        },
                        onLongPress = { at ->
                            val i = indexAt(at) ?: return@detectTapGestures
                            if (i == front) onLongPress(apps[i], boundsOf(i))
                        },
                    )
                },
        ) {
            val t = time.value
            val shown = appear().coerceIn(0f, 1f)
            // The core and the ring it lights.
            drawCircle(
                radialBrush(listOf(Color.White.copy(alpha = 0.9f * shown), accent.copy(alpha = 0.45f * shown), Color.Transparent), center = center, radius = tile * 1.1f),
                radius = tile * 1.1f, center = center,
            )
            drawOval(accent, topLeft = center - Offset(rx, ry), size = Size(rx * 2f, ry * 2f), alpha = 0.35f * shown, style = Stroke(1.5f * density.density))
            drawOval(accent, topLeft = center - Offset(rx, ry), size = Size(rx * 2f, ry * 2f), alpha = 0.08f * shown, style = Stroke(9f * density.density))
            // Back to front, so nearer moons cover farther ones.
            val order = apps.indices.filter { place(it).third }.sortedBy { place(it).second }
            for (i in order) {
                val app = apps[i]
                val (p, depth, _) = place(i)
                val s = tile * (0.55f + 0.75f * depth) * (0.4f + 0.6f * shown)
                val a = (0.25f + 0.75f * depth) * shown
                // Farther moons fade into the dark.
                drawIntoCanvas { it.saveLayer(Rect(p - Offset(s, s), Size(s * 2f, s * 2f)), Paint().apply { alpha = a }) }
                translate(p.x - s / 2f, p.y - s / 2f) {
                    scale(s / tile, s / tile, pivot = Offset.Zero) {
                        val box = Size(tile, tile)
                        val mat = look.material
                        if (mat != null) {
                            withSize(box) { drawChromeTile(app, mat, t, Offset.Zero, i * 1.3f, glow = depth > 0.9f, living = look.living, shape = look.shape) }
                        } else {
                            drawImage(app.icon, dstSize = IntSize(tile.roundSafe(), tile.roundSafe()), filterQuality = FilterQuality.Medium)
                        }
                    }
                }
                drawIntoCanvas { it.restore() }
            }
        }
        if (apps.isNotEmpty()) {
            val app = apps[front]
            BasicText(
                app.label,
                style = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontFamily = family),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, (center.y + ry + tile * 1.05f).roundSafe()) }
                    .padding(horizontal = 24.dp)
                    .graphicsLayer { alpha = appear().coerceIn(0f, 1f) },
            )
        }
    }
}
