package com.aether.launcher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMotion
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.fx.DripBadge
import com.aether.launcher.ui.fx.LocalBadges
import androidx.compose.foundation.layout.offset
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalShockwaves
import com.aether.launcher.ui.motion.easeOutBack
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

val LabelStyle = TextStyle(
    color = Color.White,
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Medium,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1.5f), 6f),
)

/** Board-style labels for metal looks: small caps, tracked out, soft silver. */
val ChromeLabelStyle = TextStyle(
    color = Color(0xFFDDE2E9),
    fontSize = 10.5.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.8.sp,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f),
)

/**
 * An app icon that is never quite still:
 * - an idle [motion] (wave, float, breathe, wobble, orbit, jelly), offset by [phase] so a
 *   grid ripples instead of moving in lockstep,
 * - drawn in the current material (chrome glyph, neon rim, drips, sparkles) or as the
 *   original icon with a rotating glow ring in its own color,
 * - squash on press and a springy overshoot on release, plus a burst of particles,
 * - hops as shockwaves pass under it,
 * - [appear] (0..1) pops it in with overshoot; [magnify] scales it (the dock uses this).
 * All per-frame work happens in graphicsLayer/draw, so animation never recomposes.
 */
@Composable
fun AppIcon(
    app: AppInfo,
    phase: Float,
    showLabel: Boolean,
    onClick: (Rect) -> Unit,
    onLongClick: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 54.dp,
    appear: () -> Float = { 1f },
    magnify: () -> Float = { 1f },
) {
    val time = LocalAnimTime.current
    val fx = LocalTouchFx.current
    val shockwaves = LocalShockwaves.current
    val look = LocalIconLook.current
    val motion = look.motion
    val material = look.material
    val view = LocalView.current
    val holder = remember { CoordsHolder() }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    var pressed by remember { mutableStateOf(false) }
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = if (pressed) spring(dampingRatio = 0.8f, stiffness = 1500f) else spring(dampingRatio = 0.3f, stiffness = 420f),
        label = "press",
    )

    Column(modifier.width(iconSize + 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                // Above the label, so drips can run down over it.
                .zIndex(1f)
                .size(iconSize)
                .onGloballyPositioned { holder.coords = it }
                .graphicsLayer {
                    val t = time.value
                    applyMotion(motion, t, phase)
                    val shown = appear()
                    val bump = holder.centerInRoot()?.let { shockwaves.displacement(it, t, density) } ?: 0f
                    val m = magnify()
                    val s = press * (0.35f + 0.65f * easeOutBack(shown)) * m * (1f + bump * 0.1f)
                    scaleX *= s
                    scaleY *= s
                    translationY += -bump * 14.dp.toPx() - (m - 1f) * size.height * 0.55f
                    alpha = shown.coerceIn(0f, 1f)
                }
                .pointerInput(app.key) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        pressed = true
                        try {
                            var cancelled = false
                            val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                waitForUpOrCancellation().also { if (it == null) cancelled = true }
                            }
                            when {
                                up != null -> {
                                    up.consume()
                                    pressed = false
                                    // With rich haptics on, the tap style's own pattern plays instead.
                                    if (fx.onBurst == null) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    holder.toRoot(up.position)?.let { fx.burst(it, app.accent) }
                                    holder.boundsInRoot()?.let { currentOnClick(it) }
                                }
                                cancelled -> Unit
                                else -> {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    holder.centerInRoot()?.let { fx.burst(it, app.accent, 0.5f) }
                                    holder.boundsInRoot()?.let { currentOnLongClick(it) }
                                    // Swallow the rest of this gesture.
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                        if (event.changes.none { it.pressed }) break
                                    }
                                }
                            }
                        } finally {
                            pressed = false
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (material != null) {
                ChromeTile(app, material, phase, Modifier.fillMaxSize().semantics { contentDescription = app.label })
            } else {
                if (look.glow) GlowRing(app.accent, phase, Modifier.fillMaxSize())
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize(),
                    filterQuality = FilterQuality.Medium,
                )
            }
            val badge = LocalBadges.current[app.packageName] ?: 0
            if (badge > 0) {
                DripBadge(
                    count = badge,
                    material = material ?: Materials.LiquidChrome,
                    rim = material?.rim ?: app.accent,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp),
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(7.dp))
            BasicText(
                text = if (material != null) app.label.uppercase() else app.label,
                style = (if (material != null) ChromeLabelStyle.copy(color = material.label) else LabelStyle)
                    .copy(fontFamily = LocalTextFamily.current),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = appear().coerceIn(0f, 1f) },
            )
        }
    }
}

private fun GraphicsLayerScope.applyMotion(motion: IconMotion, t: Float, phase: Float) {
    when (motion) {
        IconMotion.WAVE, IconMotion.FLOAT -> translationY = sin(t * 2.1f + phase) * 3.5.dp.toPx()
        IconMotion.BREATHE -> {
            val s = 1f + 0.05f * sin(t * 2.3f + phase)
            scaleX = s
            scaleY = s
        }
        IconMotion.WOBBLE -> {
            // Short bursts of wiggle at a different moment for each icon.
            val envelope = sin(t * 0.8f + phase * 0.7f).coerceAtLeast(0f).pow(6)
            rotationZ = 9f * envelope * sin(t * 16f)
        }
        IconMotion.ORBIT -> {
            translationX = cos(t * 1.5f + phase) * 2.5.dp.toPx()
            translationY = sin(t * 1.5f + phase) * 2.5.dp.toPx()
        }
        IconMotion.JELLY -> {
            val envelope = sin(t * 0.7f + phase * 0.6f).coerceAtLeast(0f).pow(8)
            val j = 0.09f * envelope * sin(t * 13f)
            scaleX = 1f + j
            scaleY = 1f - j
        }
        IconMotion.NONE -> Unit
    }
}

@Composable
private fun GlowRing(color: Color, phase: Float, modifier: Modifier) {
    val time = LocalAnimTime.current
    Spacer(
        modifier.drawBehind {
            val t = time.value
            val r = size.minDimension / 2f
            val pulse = 0.55f + 0.45f * sin(t * 1.8f + phase)
            drawCircle(
                Brush.radialGradient(
                    listOf(color.copy(alpha = 0.4f * pulse), color.copy(alpha = 0f)),
                    center = center,
                    radius = r * 1.55f,
                ),
                radius = r * 1.55f,
            )
            rotate((t * 70f + phase * 57f) % 360f) {
                drawCircle(
                    Brush.sweepGradient(
                        listOf(
                            color.copy(alpha = 0f), color.copy(alpha = 0.95f), Color.White.copy(alpha = 0.9f),
                            color.copy(alpha = 0f), color.copy(alpha = 0f), color.copy(alpha = 0.6f), color.copy(alpha = 0f),
                        ),
                        center = center,
                    ),
                    radius = r + 3.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        },
    )
}
