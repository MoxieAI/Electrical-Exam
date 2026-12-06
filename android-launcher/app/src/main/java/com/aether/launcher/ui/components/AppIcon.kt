package com.aether.launcher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconLabel
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.IconShape
import com.aether.launcher.ui.fx.DripBadge
import com.aether.launcher.ui.fx.LocalBadges
import com.aether.launcher.ui.fx.LocalTouchFx
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalShockwaves
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalAppMaterials
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalMelted
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.materialFor
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.roundSafe
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import com.aether.launcher.ui.theme.hsv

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
    // A per-app material override wins over the global one.
    val material = LocalAppMaterials.current[app.key]?.let { materialFor(it) } ?: look.material
    val tilt = LocalTilt.current
    val energy = look.energy
    val view = LocalView.current
    val holder = remember { CoordsHolder() }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    var pressed by remember { mutableStateOf(false) }
    // Focus puddle: distracting apps slump into a puddle of their own metal.
    val melt by animateFloatAsState(
        targetValue = if (app.key in LocalMelted.current) 1f else 0f,
        animationSpec = tween(1100),
        label = "melt",
    )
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
                .drawBehind {
                    if (melt <= 0f) return@drawBehind
                    val m = material ?: Materials.LiquidChrome
                    val w = size.width * (0.5f + 0.55f * melt)
                    val h = size.height * 0.2f * melt
                    drawOval(
                        radialBrush(
                            listOf(m.light.copy(alpha = 0.75f), m.mid.copy(alpha = 0.6f), m.dark.copy(alpha = 0.0f)),
                            center = Offset(size.width / 2f, size.height - h / 2f),
                            radius = w / 2f,
                        ),
                        topLeft = Offset((size.width - w) / 2f, size.height - h),
                        size = Size(w, h),
                    )
                }
                .graphicsLayer {
                    val t = time.value
                    applyMotion(motion, t, phase, energy * (1f - melt))
                    if (look.gravity) {
                        // Icons slide with the tilt like they sit in liquid, each a little differently.
                        val give = (5f + 3f * sin(phase * 2.3f)).dp.toPx()
                        val tl = tilt.value
                        translationX += tl.x * give
                        translationY += tl.y * give
                        rotationZ += tl.x * 4f
                    }
                    val shown = appear()
                    val bump = holder.centerInRoot()?.let { shockwaves.displacement(it, t, density) } ?: 0f
                    val m = magnify()
                    val s = press * (0.35f + 0.65f * easeOutBack(shown)) * m * (1f + bump * 0.1f)
                    scaleX *= s
                    scaleY *= s
                    translationY += -bump * 14.dp.toPx() - (m - 1f) * size.height * 0.55f
                    alpha = shown.coerceIn(0f, 1f)
                    if (melt > 0f) {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleY *= 1f - 0.62f * melt
                        scaleX *= 1f + 0.2f * melt
                        alpha *= 1f - 0.4f * melt
                    } else {
                        transformOrigin = TransformOrigin.Center
                    }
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
                OriginalIcon(app, phase, look.shape, look.fx)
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
            IconLabelText(app, material, look.labelStyle, look.labelSize, phase, appear)
        }
    }
}

/** The real icon, cut to the chosen shape, with any stacked effects around it. */
@Composable
private fun OriginalIcon(app: AppInfo, phase: Float, shape: IconShape, effects: Set<IconFx>) {
    val time = LocalAnimTime.current
    val seed = remember(app.key) { app.key.hashCode() }
    Spacer(
        Modifier.fillMaxSize().semantics { contentDescription = app.label }.drawBehind {
            val t = time.value
            val w = size.width
            // Adaptive icons are already round-ish; only cut them when asked for a shape.
            val path = if (shape == IconShape.SQUIRCLE || shape == IconShape.NONE) null else tilePath(shape, w, size.height, t)
            if (effects.isNotEmpty()) drawIconFxBehind(effects, path, seed, t, app.accent, null)
            val dst = IntSize(w.roundSafe(), size.height.roundSafe())
            if (path != null) {
                clipPath(path) { drawImage(app.icon, dstSize = dst, filterQuality = FilterQuality.Medium) }
            } else {
                drawImage(app.icon, dstSize = dst, filterQuality = FilterQuality.Medium)
            }
            if (effects.isNotEmpty()) drawIconFxFront(effects, path, seed, t, app.accent, app.accent)
        },
    )
}

@Composable
private fun IconLabelText(app: AppInfo, material: ChromeMaterial?, style: IconLabel, sizeStep: Int, phase: Float, appear: () -> Float) {
    val family = LocalTextFamily.current
    val time = LocalAnimTime.current
    val scale = when (sizeStep) {
        0 -> 0.85f
        2 -> 1.2f
        else -> 1f
    }
    val resolved = if (style == IconLabel.AUTO) (if (material != null) IconLabel.CHROME else IconLabel.PLAIN) else style
    val base = when (resolved) {
        IconLabel.CHROME -> ChromeLabelStyle.copy(color = material?.label ?: Color(0xFFDDE2E9))
        IconLabel.NEON -> LabelStyle.copy(
            color = lerpColor(app.accent, Color.White, 0.55f),
            shadow = Shadow(material?.rim ?: app.accent, Offset.Zero, 14f),
            letterSpacing = 0.5.sp,
        )
        IconLabel.BOLD -> LabelStyle.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontSize = 10.5.sp)
        IconLabel.RAINBOW -> LabelStyle.copy(fontWeight = FontWeight.Bold)
        else -> LabelStyle
    }
    val text = when (resolved) {
        IconLabel.CHROME, IconLabel.BOLD -> app.label.uppercase()
        else -> app.label
    }
    val styled = base.copy(fontFamily = family, fontSize = base.fontSize * scale)
    if (resolved == IconLabel.RAINBOW || (resolved == IconLabel.CHROME && material != null)) {
        // Moving gradients: drawn into the text by a brush that changes every frame, without recomposing.
        BasicText(
            text = text,
            style = styled,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .graphicsLayer { alpha = appear().coerceIn(0f, 1f); compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val t = time.value
                    val brush = if (resolved == IconLabel.RAINBOW) {
                        val shift = ((t * 0.3f + phase * 0.05f) % 1f) * size.width
                        Brush.linearGradient(
                            List(7) { hsv((it * 60f) % 360f, 0.7f, 1f) },
                            start = Offset(-shift, 0f), end = Offset(size.width - shift, 0f), tileMode = TileMode.Repeated,
                        )
                    } else {
                        chromeBrush(material!!, size.width, size.height, t, Offset.Zero, phase)
                    }
                    drawRect(brush, blendMode = BlendMode.SrcIn)
                },
        )
    } else {
        BasicText(
            text = text,
            style = styled,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer { alpha = appear().coerceIn(0f, 1f) },
        )
    }
}

/** Idle motion, scaled by [e] (the mood dial's energy: calm is gentle, chaos is wild). */
private fun GraphicsLayerScope.applyMotion(motion: IconMotion, t: Float, phase: Float, e: Float) {
    when (motion) {
        IconMotion.WAVE, IconMotion.FLOAT -> translationY = sin(t * 2.1f + phase) * 3.5.dp.toPx() * e
        IconMotion.BREATHE -> {
            val s = 1f + 0.05f * e * sin(t * 2.3f + phase)
            scaleX = s
            scaleY = s
        }
        IconMotion.WOBBLE -> {
            // Short bursts of wiggle at a different moment for each icon.
            val envelope = sin(t * 0.8f + phase * 0.7f).coerceAtLeast(0f).pow(6)
            rotationZ = 9f * e * envelope * sin(t * 16f)
        }
        IconMotion.ORBIT -> {
            translationX = cos(t * 1.5f + phase) * 2.5.dp.toPx() * e
            translationY = sin(t * 1.5f + phase) * 2.5.dp.toPx() * e
        }
        IconMotion.JELLY -> {
            val envelope = sin(t * 0.7f + phase * 0.6f).coerceAtLeast(0f).pow(8)
            val j = 0.09f * e * envelope * sin(t * 13f)
            scaleX = 1f + j
            scaleY = 1f - j
        }
        IconMotion.BOUNCE -> {
            val c = ((t * 0.9f + phase * 0.13f) % 1f + 1f) % 1f
            val hop = sin(c * PI.toFloat())
            translationY = -hop * 7.dp.toPx() * e
            // Squash on landing.
            val squash = (1f - hop).pow(12) * 0.12f * e
            scaleX = 1f + squash
            scaleY = 1f - squash
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
        IconMotion.SWING -> {
            // Hanging from a hook at the top.
            transformOrigin = TransformOrigin(0.5f, -0.15f)
            rotationZ = sin(t * 2.2f + phase) * 8f * e
        }
        IconMotion.SPIN -> {
            // Every few seconds the icon flips once like a coin.
            val c = ((t * 0.22f + phase * 0.09f) % 1f + 1f) % 1f
            cameraDistance = 14f * density
            rotationY = if (c < 0.18f) easeInOut(c / 0.18f) * 360f else 0f
        }
        IconMotion.GLITCH -> {
            val tick = floor(t * 14f).toInt()
            val seed = (phase * 997f).toInt()
            val chance = 0.04f + 0.06f * e
            if (hash01(seed, tick) < chance) {
                translationX = (hash01(seed, tick + 1) - 0.5f) * 9.dp.toPx() * e
                scaleX = 1f + (hash01(seed, tick + 2) - 0.5f) * 0.18f
                alpha = 0.75f
            }
        }
        IconMotion.MELT -> {
            val k = sin(t * 0.8f + phase).coerceAtLeast(0f).pow(2) * e
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleY = 1f - 0.08f * k
            scaleX = 1f + 0.06f * k
        }
        IconMotion.HEARTBEAT -> {
            val c = ((t * 1.1f + phase * 0.08f) % 1f + 1f) % 1f
            val beat = blip(c, 0.05f) + 0.65f * blip(c, 0.22f)
            val s = 1f + 0.09f * e * beat
            scaleX = s
            scaleY = s
        }
        IconMotion.SHAKE -> {
            val envelope = sin(t * 0.9f + phase * 0.8f).coerceAtLeast(0f).pow(10)
            translationX = sin(t * 46f) * 2.5.dp.toPx() * envelope * e
            rotationZ = sin(t * 40f) * 3f * envelope * e
        }
        IconMotion.TILT -> {
            cameraDistance = 12f * density
            rotationX = sin(t * 1.3f + phase) * 14f * e
            rotationY = cos(t * 1.1f + phase) * 14f * e
        }
        IconMotion.DANCE -> {
            val a = t * 4.2f + phase
            translationX = sin(a) * 3.dp.toPx() * e
            translationY = -abs(cos(a)) * 3.5.dp.toPx() * e
            rotationZ = sin(a) * 7f * e
        }
        IconMotion.NONE -> Unit
    }
}

private fun blip(x: Float, at: Float): Float = (1f - abs(x - at) / 0.07f).coerceAtLeast(0f)

private fun easeInOut(x: Float): Float = if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f

@Composable
private fun GlowRing(color: Color, phase: Float, modifier: Modifier) {
    val time = LocalAnimTime.current
    Spacer(
        modifier.drawBehind {
            val t = time.value
            val r = size.minDimension / 2f
            val pulse = 0.55f + 0.45f * sin(t * 1.8f + phase)
            drawCircle(
                radialBrush(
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
