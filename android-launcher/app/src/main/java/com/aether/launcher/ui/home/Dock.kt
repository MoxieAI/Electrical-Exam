package com.aether.launcher.ui.home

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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.stagger
import com.aether.launcher.ui.theme.LocalIconLook

/**
 * Frosted dock with a light sheen sweeping across it. While a finger is on the dock the
 * icons nearest to it swell and lift, like a magnifying glass sliding under them.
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
                val sweep = ((time.value * 0.12f) % 1.6f - 0.3f) * size.width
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
                style = LabelStyle.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f)),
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
                        modifier = Modifier.onPlaced { centers[i] = it.positionInParent().x + it.size.width / 2f },
                    )
                }
            }
        }
    }
}
