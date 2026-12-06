package com.aether.launcher.ui.home

import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.themed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.DockStyle
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.components.chromeBrush
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.motion.stagger
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import kotlin.math.sin

/**
 * The dock, in one of five styles: a frosted glass bar with a sheen sweeping across it, a
 * chrome pill that reflects the tilt, icons floating over their own shadows, nothing at
 * all, or a metal shelf melting with drips. While a finger is on the dock the icons nearest
 * to it swell and lift, like a magnifying glass sliding under them.
 */
@Composable
fun Dock(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    modifier: Modifier = Modifier,
    onPositioned: (LayoutCoordinates) -> Unit = {},
) {
    val time = LocalAnimTime.current
    val chrome = LocalIconLook.current.material != null
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val tilt = LocalTilt.current
    val radiusPx = with(LocalDensity.current) { 84.dp.toPx() }
    var touching by remember { mutableStateOf(false) }
    val fingerX = remember { mutableFloatStateOf(0f) }
    val centers = remember { FloatArray(8) }
    val strength by animateFloatAsState(
        targetValue = if (touching) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "magnify",
    )

    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(84.dp)
            .onPlaced(onPositioned)
            .drawBehind {
                val t = time.value
                when (settings.dockStyle) {
                    DockStyle.GLASS -> drawGlassBar(t, chrome)
                    DockStyle.CHROME_PILL -> drawChromePill(material, t, tilt.value)
                    DockStyle.MELTING -> drawMeltingBar(material, t)
                    DockStyle.FLOATING -> {
                        // No bar: each icon hovers over its own soft shadow, bobbing a little.
                        for (i in apps.indices) {
                            val x = centers.getOrElse(i) { 0f }
                            if (x <= 0f) continue
                            val bob = 0.5f + 0.5f * sin(t * 1.4f + i * 0.8f)
                            val w = 44.dp.toPx() * (0.8f + 0.2f * bob)
                            drawOval(
                                radialBrush(
                                    listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
                                    center = Offset(x, size.height - 8.dp.toPx()),
                                    radius = w / 2f,
                                ),
                                topLeft = Offset(x - w / 2f, size.height - 14.dp.toPx()),
                                size = Size(w, 12.dp.toPx()),
                            )
                        }
                    }
                    DockStyle.INVISIBLE -> Unit
                }
            }
            .pointerInput(Unit) {
                // Observe only; the icons still handle taps and long-presses themselves.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touching = true
                    fingerX.floatValue = down.position.x
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.firstOrNull { it.id == down.id }?.let { fingerX.floatValue = it.position.x }
                    } while (event.changes.any { it.pressed })
                    touching = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (apps.isEmpty()) {
            BasicText(
                "Long-press any app, then tap Dock",
                style = LabelStyle.themed.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f)),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            apps.forEachIndexed { i, app ->
                key(app.key) {
                    AppIcon(
                        app = app,
                        phase = 3f + i * 0.8f,
                        showLabel = false,
                        iconSize = 52.dp,
                        appear = { stagger(appear(), 10 + i) },
                        magnify = {
                            val d = (fingerX.floatValue - centers[i]) / radiusPx
                            1f + 0.42f * strength * (1f - d * d).coerceAtLeast(0f)
                        },
                        onClick = { onLaunch(app, it) },
                        onLongClick = { onLongPress(app, it) },
                        modifier = Modifier
                            .onPlaced { centers[i] = it.positionInParent().x + it.size.width / 2f }
                            .then(if (settings.dockStyle == DockStyle.FLOATING) Modifier.floatBob(i) else Modifier),
                    )
                }
            }
        }
    }
}

/** Icons in the floating dock bob gently, each on its own beat. */
private fun Modifier.floatBob(i: Int): Modifier = composed {
    val time = LocalAnimTime.current
    graphicsLayer { translationY = -(0.5f + 0.5f * sin(time.value * 1.4f + i * 0.8f)) * 4.dp.toPx() }
}

private fun DrawScope.drawGlassBar(t: Float, chrome: Boolean) {
    val corner = CornerRadius(30.dp.toPx())
    if (chrome) {
        // Brushed-silver glass, like a chrome bar.
        drawRoundRect(
            Brush.verticalGradient(
                listOf(Color(0x66AEB4BD), Color(0x40575D66), Color(0x55878D96), Color(0x70C9CED6)),
            ),
            cornerRadius = corner,
        )
    } else {
        drawRoundRect(Color.White.copy(alpha = 0.11f), cornerRadius = corner)
    }
    val sweep = ((t * 0.12f) % 1.6f - 0.3f) * size.width
    drawRoundRect(
        Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent),
            startX = sweep - 70.dp.toPx(),
            endX = sweep + 70.dp.toPx(),
        ),
        cornerRadius = corner,
    )
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.04f))),
        cornerRadius = corner,
        style = Stroke(1.dp.toPx()),
    )
}

/** A solid pill of the current metal, with a bright rim and a reflection that follows tilt. */
private fun DrawScope.drawChromePill(material: ChromeMaterial, t: Float, tilt: Offset) {
    val inset = 6.dp.toPx()
    val top = inset
    val h = size.height - inset * 2f
    val corner = CornerRadius(h / 2f)
    val pillSize = Size(size.width, h)
    // A drop shadow under the pill.
    drawRoundRect(
        Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(0f, top + 4.dp.toPx()),
        size = pillSize,
        cornerRadius = corner,
    )
    drawRoundRect(
        chromeBrush(material, size.width, h, t, tilt, 0f),
        topLeft = Offset(0f, top),
        size = pillSize,
        cornerRadius = corner,
        alpha = 0.92f,
    )
    // Darken the middle a touch so the icons stand out against the metal.
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f), Color.Transparent),
            startY = top,
            endY = top + h,
        ),
        topLeft = Offset(0f, top),
        size = pillSize,
        cornerRadius = corner,
    )
    val glint = (0.5f + tilt.x * 0.45f).coerceIn(0f, 1f) * size.width
    drawRoundRect(
        Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
            startX = glint - 50.dp.toPx(),
            endX = glint + 50.dp.toPx(),
        ),
        topLeft = Offset(0f, top),
        size = Size(size.width, h * 0.45f),
        cornerRadius = corner,
    )
    drawRoundRect(
        Brush.verticalGradient(listOf(material.light, material.dark)),
        topLeft = Offset(0f, top),
        size = pillSize,
        cornerRadius = corner,
        style = Stroke(1.5.dp.toPx()),
    )
}

/**
 * A metal shelf melting: drips hang from its bottom edge, stretch, let go and fall, each
 * on its own clock.
 */
private fun DrawScope.drawMeltingBar(material: ChromeMaterial, t: Float) {
    val corner = CornerRadius(26.dp.toPx())
    val barH = size.height - 14.dp.toPx()
    val bar = Size(size.width, barH)
    val body = Brush.verticalGradient(
        listOf(material.light.copy(alpha = 0.55f), material.mid.copy(alpha = 0.45f), material.dark.copy(alpha = 0.6f)),
        startY = 0f,
        endY = barH,
    )
    drawRoundRect(body, size = bar, cornerRadius = corner)
    val drops = 7
    val dripBrush = Brush.verticalGradient(listOf(material.mid.copy(alpha = 0.7f), material.dark.copy(alpha = 0.85f)))
    for (i in 0 until drops) {
        val x = size.width * (i + 0.5f) / drops + sin(i * 2.3f) * 10.dp.toPx()
        val speed = 0.18f + 0.07f * ((i * 37) % 5)
        val q = ((t * speed + i * 0.37f) % 1f)
        val w = (5f + (i * 13) % 4).dp.toPx()
        // The drip stretches down from the edge, then a bead breaks off and falls.
        val stretch = if (q < 0.7f) q / 0.7f else 1f
        val len = (6f + 14f * stretch).dp.toPx()
        val path = Path().apply {
            moveTo(x - w, barH - 4.dp.toPx())
            cubicTo(x - w * 0.45f, barH + len * 0.3f, x - w * 0.6f, barH + len * 0.75f, x, barH + len * 0.85f)
            cubicTo(x + w * 0.6f, barH + len * 0.75f, x + w * 0.45f, barH + len * 0.3f, x + w, barH - 4.dp.toPx())
            close()
        }
        drawPath(path, dripBrush)
        // A round bead at the tip, so it reads as liquid rather than an icicle.
        drawCircle(material.dark.copy(alpha = 0.85f), radius = w * 0.55f, center = Offset(x, barH + len - w * 0.4f))
        drawCircle(material.light.copy(alpha = 0.7f), radius = w * 0.18f, center = Offset(x - w * 0.2f, barH + len * 0.5f))
        if (q >= 0.7f) {
            val k = (q - 0.7f) / 0.3f
            drawCircle(
                radialBrush(listOf(material.light, material.mid), center = Offset(x, barH + len + k * k * 60.dp.toPx())),
                radius = w * 0.55f * (1f - 0.3f * k),
                center = Offset(x, barH + len + k * k * 60.dp.toPx()),
                alpha = 1f - k,
            )
        }
    }
    // Highlight along the top edge and a soft rim.
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent), endY = barH * 0.4f),
        size = Size(size.width, barH * 0.4f),
        cornerRadius = corner,
    )
    drawRoundRect(material.light.copy(alpha = 0.5f), size = bar, cornerRadius = corner, style = Stroke(1.dp.toPx()))
}
