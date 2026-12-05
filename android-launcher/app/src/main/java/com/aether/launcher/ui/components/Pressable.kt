package com.aether.launcher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import com.aether.launcher.ui.fx.LocalTouchFx

/** Remembers where a composable sits so gestures can report bounds in root coordinates. */
class CoordsHolder {
    var coords: LayoutCoordinates? = null

    fun boundsInRoot(): Rect? = coords?.takeIf { it.isAttached }?.boundsInRoot()

    fun centerInRoot(): Offset? = coords?.takeIf { it.isAttached }?.let {
        it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
    }

    fun toRoot(local: Offset): Offset? = coords?.takeIf { it.isAttached }?.localToRoot(local)
}

/**
 * A tap target that squashes on press, springs back with overshoot on release, gives a
 * haptic tick and fires a small burst in [burstColor]. Consumes its touches.
 */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    burstColor: Color = Color.White,
    pressedScale: Float = 0.9f,
    content: @Composable BoxScope.() -> Unit,
) {
    val fx = LocalTouchFx.current
    val view = LocalView.current
    val holder = remember { CoordsHolder() }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentColor by rememberUpdatedState(burstColor)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) spring(dampingRatio = 0.9f, stiffness = 1400f) else spring(dampingRatio = 0.35f, stiffness = 500f),
        label = "pressable",
    )
    Box(
        modifier
            .onGloballyPositioned { holder.coords = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            up.consume()
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            holder.toRoot(up.position)?.let { fx.burst(it, currentColor, 0.6f) }
                            currentOnClick()
                        }
                    } finally {
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
