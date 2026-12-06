package com.aether.launcher.ui.os

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.RecentApp
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.overlay.timeAgo
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Aether's app switcher: the apps you opened lately as a carousel of cards that tilt in 3D as
 * they slide by. Tap a card to jump back in, flick it up to take it out of the list, or clear
 * them all. Android doesn't share other apps' screenshots, so each card shows the app's icon
 * in a window of its own color instead.
 */
@Composable
fun AppSwitcher(
    open: Boolean,
    recents: List<RecentApp>,
    accent: Color,
    usageAccess: Boolean,
    onOpen: (AppInfo, Rect) -> Unit,
    onForget: (AppInfo?, Offset?) -> Unit,
    onSystemRecents: () -> Unit,
    onUsageAccess: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(enabled = open, onBack = onClose)
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 420f), initialScale = 1.12f),
        exit = fadeOut(tween(180)) + scaleOut(tween(200), targetScale = 1.08f),
    ) {
        val time = LocalAnimTime.current
        var clearing by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.82f), Color.Black.copy(alpha = 0.92f))))
                    val k = 0.18f + 0.05f * sin(time.value * 0.9f)
                    drawCircle(
                        radialBrush(listOf(accent.copy(alpha = k), Color.Transparent), center = Offset(size.width / 2f, size.height), radius = size.width),
                        radius = size.width, center = Offset(size.width / 2f, size.height),
                    )
                }
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        ) {
            Column(Modifier.fillMaxSize().osStatusBarPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        "Recent apps",
                        style = TextStyle(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold).themed,
                        maxLines = 1, modifier = Modifier.weight(1f),
                    )
                    if (recents.isNotEmpty()) {
                        Pill("Clear all", accent) {
                            if (!clearing) {
                                clearing = true
                                scope.launch {
                                    delay(recents.size.coerceAtMost(6) * 60L + 320L)
                                    onForget(null, null)
                                    clearing = false
                                }
                            }
                        }
                    }
                }
                if (recents.isEmpty()) {
                    Empty(Modifier.weight(1f).fillMaxWidth(), accent, usageAccess, onUsageAccess)
                } else {
                    Carousel(recents, accent, clearing, onOpen, onForget, Modifier.weight(1f))
                    BasicText(
                        "Tap a card to open it · flick it up to close it",
                        style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, textAlign = TextAlign.Center).themed,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    if (!usageAccess && recents.isNotEmpty()) Pill("Include other apps", accent, onUsageAccess)
                    Pill("System recents", accent, onSystemRecents)
                }
            }
        }
    }
}

@Composable
private fun Carousel(
    recents: List<RecentApp>,
    accent: Color,
    clearing: Boolean,
    onOpen: (AppInfo, Rect) -> Unit,
    onForget: (AppInfo?, Offset?) -> Unit,
    modifier: Modifier,
) {
    val state = rememberLazyListState()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cardW = maxWidth * 0.66f
        val side = (maxWidth - cardW) / 2f
        LazyRow(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state),
            contentPadding = PaddingValues(horizontal = side, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(recents, key = { _, r -> r.app.key }) { index, r ->
                Card(
                    recent = r,
                    index = index,
                    state = state,
                    accent = accent,
                    clearing = clearing,
                    onOpen = onOpen,
                    onForget = onForget,
                    modifier = Modifier.width(cardW).fillMaxHeight().animateItem(),
                )
            }
        }
    }
}

@Composable
private fun Card(
    recent: RecentApp,
    index: Int,
    state: LazyListState,
    accent: Color,
    clearing: Boolean,
    onOpen: (AppInfo, Rect) -> Unit,
    onForget: (AppInfo?, Offset?) -> Unit,
    modifier: Modifier,
) {
    val app = recent.app
    val scope = rememberCoroutineScope()
    val lift = remember { Animatable(0f) }
    val appear = remember { Animatable(0f) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val time = LocalAnimTime.current
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(5) * 55L)
        appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 300f))
    }
    LaunchedEffect(clearing) {
        if (clearing) {
            delay(index.coerceAtMost(6) * 60L)
            lift.animateTo(-bounds.height * 1.3f - 400f, tween(300))
        }
    }
    Column(
        modifier
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .graphicsLayer {
                // How far this card sits from the middle of the row, in card widths.
                val info = state.layoutInfo
                val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                val off = if (item == null) 0f else ((item.offset + item.size / 2f) - mid) / item.size.coerceAtLeast(1)
                val a = appear.value
                rotationY = (-off * 28f).coerceIn(-50f, 50f)
                cameraDistance = 14f * density
                val s = (1f - abs(off).coerceAtMost(1.5f) * 0.12f) * (0.8f + 0.2f * a)
                scaleX = s
                scaleY = s
                translationY = lift.value + (1f - a) * 80.dp.toPx()
                alpha = (a * (1f - (-lift.value / (size.height * 0.9f)).coerceIn(0f, 1f))).coerceIn(0f, 1f)
            }
            .pointerInput(app.key) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (lift.value < -size.height * 0.22f) {
                                val at = bounds.center
                                lift.animateTo(-size.height * 1.4f, tween(220))
                                onForget(app, at)
                            } else {
                                lift.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 400f))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { lift.animateTo(0f, spring()) } },
                ) { change, dy ->
                    change.consume()
                    // Free upward, stiff downward.
                    scope.launch { lift.snapTo((lift.value + if (dy > 0f && lift.value >= 0f) dy * 0.25f else dy).coerceAtMost(60f)) }
                }
            }
            .pointerInput(app.key) { detectTapGestures { onOpen(app, bounds) } }
            .semantics { contentDescription = "${app.label}, opened ${timeAgo(recent.lastMillis)} ago" },
    ) {
        Row(Modifier.padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(app.icon, null, Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)))
            Spacer(Modifier.width(8.dp))
            BasicText(
                app.label, style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            BasicText(timeAgo(recent.lastMillis), style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp).themed, maxLines = 1)
        }
        // The window: the app's own color, its icon glowing in the middle, a hint of a screen.
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .drawBehind {
                    val c = app.accent
                    drawRect(Brush.verticalGradient(listOf(lerp(c, Color.Black, 0.35f), lerp(c, Color.Black, 0.82f))))
                    val d = density
                    // A top bar and a few rows of content, faint, like the app's screen out of focus.
                    drawRoundRect(Color.White.copy(alpha = 0.12f), topLeft = Offset(16f * d, 18f * d), size = Size(size.width * 0.45f, 10f * d), cornerRadius = CornerRadius(5f * d))
                    drawCircle(Color.White.copy(alpha = 0.12f), 9f * d, Offset(size.width - 25f * d, 23f * d))
                    for (i in 0 until 4) {
                        val y = size.height * 0.68f + i * 22f * d
                        if (y > size.height - 20f * d) break
                        drawCircle(Color.White.copy(alpha = 0.09f), 7f * d, Offset(24f * d, y + 5f * d))
                        drawRoundRect(
                            Color.White.copy(alpha = 0.09f), topLeft = Offset(38f * d, y),
                            size = Size(size.width * (0.42f + 0.2f * ((i * 37 + app.key.length) % 5) / 5f), 10f * d), cornerRadius = CornerRadius(5f * d),
                        )
                    }
                    val glowC = Offset(size.width / 2f, size.height * 0.38f)
                    val pulse = 0.3f + 0.08f * sin(time.value * 1.6f + index)
                    drawCircle(radialBrush(listOf(c.copy(alpha = pulse), Color.Transparent), center = glowC, radius = size.width * 0.5f), size.width * 0.5f, glowC)
                    drawRoundRect(Color.White.copy(alpha = 0.22f), cornerRadius = CornerRadius(26f * d), style = Stroke(1f * d))
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                app.icon, null,
                Modifier.align(Alignment.Center).padding(bottom = 40.dp).size(84.dp)
                    .graphicsLayer {
                        val bob = sin(time.value * 1.3f + index * 0.9f)
                        translationY = bob * 3.dp.toPx()
                    },
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.align(Alignment.CenterHorizontally).size(30.dp, 4.dp).background(accent.copy(alpha = 0.6f), CircleShape))
    }
}

@Composable
private fun Empty(modifier: Modifier, accent: Color, usageAccess: Boolean, onUsageAccess: () -> Unit) {
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val time = LocalAnimTime.current
        Canvas(Modifier.size(84.dp)) {
            val r = size.minDimension * 0.42f
            for (i in 0 until 3) {
                val k = (time.value * 0.4f + i / 3f) % 1f
                drawCircle(accent.copy(alpha = 0.5f * (1f - k)), r * (0.4f + 0.6f * k), style = Stroke(2.dp.toPx()))
            }
        }
        Glyph(GlyphType.RECENTS, Color.White, Modifier.size(30.dp).graphicsLayer { translationY = -57.dp.toPx() })
        BasicText("Nothing here yet", style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold).themed)
        Spacer(Modifier.height(6.dp))
        BasicText(
            if (usageAccess) "Apps you open show up here." else "Apps you open from Aether show up here. Allow usage access to include apps opened from anywhere.",
            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center).themed,
        )
        if (!usageAccess) {
            Spacer(Modifier.height(14.dp))
            Pill("Allow usage access", accent, onUsageAccess)
        }
    }
}

@Composable
private fun Pill(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1, softWrap = false) }
}
