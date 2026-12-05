package com.aether.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * The focus puddle: while focus is on, the distracting apps have melted into this pool of
 * metal above the dock. It shows the time left; hold it to end focus early, tap it for a
 * reminder of how it works.
 */
@Composable
fun FocusPuddle(
    endsAt: Long,
    melted: Int,
    onTap: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = endsAt > System.currentTimeMillis()
    val time = LocalAnimTime.current
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val family = LocalTextFamily.current
    val left by produceState(endsAt - System.currentTimeMillis(), endsAt) {
        while (true) {
            value = endsAt - System.currentTimeMillis()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    val tap by rememberUpdatedState(onTap)
    val end by rememberUpdatedState(onEnd)
    AnimatedVisibility(active && left > 0, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically(), modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp, vertical = 4.dp)
                .height(46.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { end() }) }
                .drawBehind {
                    val t = time.value
                    // The pool, its sheen, and rings spreading across it.
                    drawOval(
                        Brush.verticalGradient(listOf(material.light.copy(alpha = 0.55f), material.mid.copy(alpha = 0.5f), material.dark.copy(alpha = 0.65f))),
                        size = size,
                    )
                    drawOval(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                            startX = size.width * (0.2f + 0.15f * sin(t * 0.7f)),
                            endX = size.width * (0.6f + 0.15f * sin(t * 0.7f)),
                        ),
                        topLeft = Offset(size.width * 0.1f, size.height * 0.08f),
                        size = Size(size.width * 0.8f, size.height * 0.3f),
                    )
                    for (i in 0 until 2) {
                        val q = ((t * 0.35f + i * 0.5f) % 1f)
                        val w = size.width * (0.15f + 0.7f * q)
                        val h = size.height * (0.15f + 0.6f * q)
                        drawOval(
                            Color.White.copy(alpha = (1f - q) * 0.35f),
                            topLeft = Offset(size.width * 0.5f - w / 2f, size.height * 0.55f - h / 2f),
                            size = Size(w, h),
                            style = Stroke(1.2f * density),
                        )
                    }
                    drawOval(material.light.copy(alpha = 0.6f), size = size, style = Stroke(1f * density))
                },
            contentAlignment = Alignment.Center,
        ) {
            val secs = (left / 1000L).coerceAtLeast(0L)
            BasicText(
                "Focus · %d:%02d left · %d melted".format(secs / 60, secs % 60, melted),
                style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = family),
            )
        }
    }
}
