package com.aether.launcher.ui.overlay

import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import com.aether.launcher.ui.theme.themed
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.ShortcutItem
import com.aether.launcher.system.SystemActions
import com.aether.launcher.ui.components.ChromeTile
import com.aether.launcher.ui.components.CoordsHolder
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.motion.mix
import com.aether.launcher.ui.motion.stagger
import com.aether.launcher.ui.theme.LocalIconLook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import com.aether.launcher.ui.theme.clampTo

/** [page] is the home page the icon sits on (0 = main), or null when it came from the drawer or dock. */
data class QuickTarget(val app: AppInfo, val bounds: Rect, val page: Int? = null)

enum class QuickAction(val label: String, val glyph: GlyphType) {
    OPEN("Open", GlyphType.OPEN),
    PIN("Pin", GlyphType.STAR_OUTLINE),
    UNPIN("Unpin", GlyphType.STAR),
    DOCK("Dock", GlyphType.DOCK),
    UNDOCK("Undock", GlyphType.UNDOCK),
    INFO("Info", GlyphType.INFO),
    UNINSTALL("Uninstall", GlyphType.TRASH),
    MOVE("Move page", GlyphType.PAGES),
    SWIPE("Swipe app", GlyphType.SWIPE),
    SWIPE_OFF("No swipe", GlyphType.SWIPE_OFF),
    STYLE("Style", GlyphType.SPARKLE),
    FOCUS("Focus puddle", GlyphType.DROP),
    UNFOCUS("Keep out", GlyphType.DROP),
}

private const val BUBBLE_DP = 52
private const val BUBBLE_COLUMN_DP = 76

/**
 * Long-press menu. The screen dims, the pressed icon lifts, and action bubbles spring out of
 * it into a curved row that stays on screen. App shortcuts unfurl in a card
 * beyond the row. Everything retracts back into the icon on dismiss.
 */
@Composable
fun QuickActionsOverlay(
    target: QuickTarget?,
    isPinned: (QuickTarget) -> Boolean,
    isDocked: (AppInfo) -> Boolean,
    isSwipeApp: (AppInfo) -> Boolean,
    canMove: Boolean,
    isFocusApp: (AppInfo) -> Boolean = { false },
    onAction: (QuickAction, QuickTarget) -> Unit,
    onShortcut: (ShortcutItem, Rect?) -> Unit,
    onDismiss: () -> Unit,
) {
    var shown by remember { mutableStateOf<QuickTarget?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(target) {
        if (target != null) {
            if (shown != target) progress.snapTo(0f)
            shown = target
            progress.animateTo(1f, tween(480, easing = LinearEasing))
        } else if (shown != null) {
            progress.animateTo(0f, tween(220, easing = LinearEasing))
            shown = null
        }
    }
    val current = shown ?: return
    BackHandler(enabled = target != null) { onDismiss() }

    val context = LocalContext.current
    val shortcuts by produceState(emptyList<ShortcutItem>(), current.app.key) {
        value = withContext(Dispatchers.Default) { SystemActions.loadShortcuts(context, current.app) }
    }
    val app = current.app
    val pinned = isPinned(current)
    val docked = isDocked(app)
    val swipe = isSwipeApp(app)
    val focus = isFocusApp(app)
    val actions = remember(current, pinned, docked, swipe, canMove, focus) {
        buildList {
            add(QuickAction.OPEN)
            add(if (pinned) QuickAction.UNPIN else QuickAction.PIN)
            if (current.page != null && canMove) add(QuickAction.MOVE)
            add(if (docked) QuickAction.UNDOCK else QuickAction.DOCK)
            add(if (swipe) QuickAction.SWIPE_OFF else QuickAction.SWIPE)
            add(QuickAction.STYLE)
            add(if (focus) QuickAction.UNFOCUS else QuickAction.FOCUS)
            add(QuickAction.INFO)
            if (app.canUninstall) add(QuickAction.UNINSTALL)
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.7f * progress.value.coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val arc = remember(current, actions.size, widthPx, heightPx) {
            arcLayout(current.bounds, actions.size, widthPx, heightPx, density)
        }
        val origin = current.bounds.center
        val b = current.bounds

        // The pressed icon, lifted above the scrim.
        Box(
            Modifier
                .offset { IntOffset(b.left.roundSafe(), b.top.roundSafe()) }
                .size(with(density) { b.width.toDp() }, with(density) { b.height.toDp() })
                .graphicsLayer {
                    val lift = easeOutBack(progress.value.coerceIn(0f, 1f))
                    scaleX = 1f + 0.14f * lift
                    scaleY = 1f + 0.14f * lift
                }
                .drawBehind {
                    val r = size.minDimension * 0.85f
                    drawCircle(
                        radialBrush(listOf(app.accent.copy(alpha = 0.55f), Color.Transparent), radius = r),
                        radius = r,
                        alpha = progress.value.coerceIn(0f, 1f),
                    )
                },
        ) {
            val material = LocalIconLook.current.material
            if (material != null) {
                ChromeTile(app, material, phase = 0f, modifier = Modifier.fillMaxSize())
            } else {
                Image(app.icon, contentDescription = null, modifier = Modifier.fillMaxSize())
            }
        }

        actions.forEachIndexed { i, action ->
            val point = arc.points[i]
            Column(
                Modifier
                    .offset {
                        val e = easeOutBack(stagger(progress.value, i, step = 0.08f, maxDelay = 0.35f))
                        val half = BUBBLE_COLUMN_DP.dp.roundToPx() / 2
                        val bubbleHalf = BUBBLE_DP.dp.roundToPx() / 2
                        IntOffset(
                            (mix(origin.x, point.x, e)).roundSafe() - half,
                            (mix(origin.y, point.y, e)).roundSafe() - bubbleHalf,
                        )
                    }
                    .width(BUBBLE_COLUMN_DP.dp)
                    .graphicsLayer {
                        val local = stagger(progress.value, i, step = 0.08f, maxDelay = 0.35f)
                        val e = easeOutBack(local).coerceAtLeast(0f)
                        scaleX = e
                        scaleY = e
                        alpha = local
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Pressable(onClick = { onAction(action, current) }, burstColor = app.accent) {
                    Box(
                        Modifier
                            .size(BUBBLE_DP.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))),
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val tint = if (action == QuickAction.UNINSTALL) Color(0xFFFF8A8A) else Color.White
                        Glyph(action.glyph, tint, Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(5.dp))
                BasicText(action.label, style = LabelStyle.themed.copy(fontSize = 11.sp))
            }
        }

        if (shortcuts.isNotEmpty()) {
            val anchorY = if (arc.above) arc.edgeY - with(density) { 12.dp.toPx() } else arc.edgeY + with(density) { 12.dp.toPx() }
            AnchoredBox(anchorX = origin.x, anchorY = anchorY, above = arc.above) {
                ShortcutCard(
                    shortcuts = shortcuts,
                    accent = app.accent,
                    onShortcut = onShortcut,
                    modifier = Modifier.graphicsLayer {
                        val local = ((progress.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
                        val e = easeOutBack(local, overshoot = 1.2f)
                        scaleX = 0.85f + 0.15f * e
                        scaleY = 0.85f + 0.15f * e
                        alpha = local
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, if (arc.above) 1f else 0f)
                    },
                )
            }
        }
    }
}

private class ArcLayout(val points: List<Offset>, val above: Boolean, val edgeY: Float)

/**
 * Places [n] bubbles in a gently curved row above the icon (below it when the icon sits
 * high on screen). Bubbles are evenly spaced so they never overlap, the row slides sideways
 * to stay on screen when the icon hugs an edge, and its ends bend back toward the icon.
 */
private fun arcLayout(bounds: Rect, n: Int, width: Float, height: Float, density: Density): ArcLayout {
    val d = density.density
    val c = bounds.center
    val above = c.y > height * 0.42f
    val margin = (BUBBLE_COLUMN_DP / 2f + 2f) * d
    val spacing = min(74f * d, if (n <= 1) 0f else (width - 2f * margin) / (n - 1))
    val half = spacing * (n - 1) / 2f
    val rowCenter = c.x.clampTo(margin + half, width - margin - half)
    val lift = 104f * d
    val bend = 26f * d
    val dir = if (above) -1f else 1f
    // Too many bubbles for one row: every other one steps out a row, so labels never collide.
    val zig = spacing < 70f * d
    val points = (0 until n).map { i ->
        val x = rowCenter - half + spacing * i
        val u = if (half > 0f) (x - rowCenter) / half else 0f
        val y = c.y + dir * (lift - bend * u * u + if (zig && i % 2 == 1) 74f * d else 0f)
        Offset(x, y.clampTo(margin + 24f * d, height - margin - 24f * d))
    }
    val bubbleHalf = BUBBLE_DP / 2f * d
    val edgeY = if (above) points.minOf { it.y } - bubbleHalf else points.maxOf { it.y } + bubbleHalf + 22f * d
    return ArcLayout(points, above, edgeY)
}

/** Places its single child centered on [anchorX], ending at (above) or starting at [anchorY]. */
@Composable
private fun AnchoredBox(anchorX: Float, anchorY: Float, above: Boolean, content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val x = (anchorX - placeable.width / 2f).roundSafe().coerceIn(0, max(0, constraints.maxWidth - placeable.width))
            val y = (if (above) anchorY - placeable.height else anchorY).roundSafe()
                .coerceIn(0, max(0, constraints.maxHeight - placeable.height))
            placeable.place(x, y)
        }
    }
}

@Composable
private fun ShortcutCard(
    shortcuts: List<ShortcutItem>,
    accent: Color,
    onShortcut: (ShortcutItem, Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .width(250.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xE6202436), Color(0xE6141726))))
            .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.6f), Color.White.copy(alpha = 0.08f))), shape)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        shortcuts.forEach { item ->
            val holder = remember(item.info.id) { CoordsHolder() }
            Pressable(
                onClick = { onShortcut(item, holder.boundsInRoot()) },
                burstColor = accent,
                pressedScale = 0.97f,
                modifier = Modifier.fillMaxWidth().onGloballyPositioned { holder.coords = it },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val icon = item.icon
                    if (icon != null) {
                        Image(icon, contentDescription = null, modifier = Modifier.size(26.dp))
                    } else {
                        Glyph(GlyphType.SPARKLE, accent, Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    BasicText(
                        item.label,
                        style = LabelStyle.themed.copy(fontSize = 14.sp, textAlign = TextAlign.Start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
