package com.aether.launcher.ui.drawer

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.roundSafe
import java.text.Normalizer
import kotlin.math.exp
import kotlin.math.roundToInt

val RailLetters: List<Char> = listOf('#') + ('A'..'Z')

/** The rail letter an app files under: its first letter without accents, or # for anything else. */
fun railLetter(app: AppInfo): Char {
    val first = app.label.trim().firstOrNull() ?: return '#'
    val plain = Normalizer.normalize(first.toString(), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar() ?: return '#'
    return if (plain in 'A'..'Z') plain else '#'
}

/** Index of the first app at or after [letter], for jumping the list there. */
fun indexForLetter(apps: List<AppInfo>, letter: Char): Int? {
    if (apps.isEmpty()) return null
    val target = RailLetters.indexOf(letter)
    val i = apps.indexOfFirst { RailLetters.indexOf(railLetter(it)) >= target }
    return if (i >= 0) i else apps.lastIndex
}

/**
 * A–Z down the right edge. Slide a finger over it to jump: letters near the finger swell like
 * a fisheye, a liquid bubble shows the letter in big, and each new letter ticks. Letters
 * with no apps are dimmed.
 */
@Composable
fun AlphabetRail(
    apps: List<AppInfo>,
    material: ChromeMaterial,
    accent: Color,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val present = remember(apps) { apps.mapTo(HashSet()) { railLetter(it) } }
    var touchY by remember { mutableFloatStateOf(-1f) }
    var active by remember { mutableIntStateOf(-1) }
    val currentOnLetter by rememberUpdatedState(onLetter)
    val family = LocalTextFamily.current
    val slot = remember { FloatArray(1) { 1f } }

    Box(
        modifier
            .fillMaxHeight()
            .width(28.dp)
            .background(Color.Black.copy(alpha = if (active >= 0) 0.4f else 0.22f), RoundedCornerShape(14.dp))
            .semantics { contentDescription = "Jump to letter" }
            .pointerInput(apps) {
                fun select(y: Float) {
                    touchY = y
                    val i = (y / size.height * RailLetters.size).toInt().coerceIn(0, RailLetters.lastIndex)
                    if (i != active) {
                        active = i
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        currentOnLetter(RailLetters[i])
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    select(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        select(change.position.y)
                    }
                    touchY = -1f
                    active = -1
                }
            },
    ) {
        // Letters, laid out evenly over the full height.
        Layout(
            content = {
                RailLetters.forEachIndexed { i, letter ->
                    BasicText(
                        letter.toString(),
                        style = TextStyle(
                            color = if (letter in present) Color.White else Color.White.copy(alpha = 0.3f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = family,
                        ),
                        modifier = Modifier.graphicsLayer {
                            val y = touchY
                            if (y < 0f) return@graphicsLayer
                            val s = slot[0]
                            val k = exp(-((y - (i + 0.5f) * s) / (s * 1.8f)).let { it * it })
                            scaleX = 1f + 0.9f * k
                            scaleY = 1f + 0.9f * k
                            translationX = -18.dp.toPx() * k
                        },
                    )
                }
            },
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            val h = constraints.maxHeight
            val w = constraints.maxWidth
            val step = h.toFloat() / placeables.size
            slot[0] = step
            layout(w, h) {
                placeables.forEachIndexed { i, p ->
                    p.place(((w - p.width) / 2f).roundSafe(), (step * (i + 0.5f) - p.height / 2f).roundSafe())
                }
            }
        }

        // The big letter bubble beside the finger.
        if (active >= 0) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset((-58).dp.roundToPx(), (touchY - 30.dp.toPx()).roundSafe()) }
                    .requiredSize(60.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(60.dp)) {
                    val r = size.minDimension / 2f
                    val c = Offset(r, r)
                    // A droplet pointing at the rail.
                    val drop = Path().apply {
                        moveTo(c.x + r * 1.45f, c.y)
                        cubicTo(c.x + r * 0.9f, c.y - r * 0.55f, c.x + r * 0.55f, c.y - r, c.x, c.y - r)
                        cubicTo(c.x - r * 0.56f, c.y - r, c.x - r, c.y - r * 0.56f, c.x - r, c.y)
                        cubicTo(c.x - r, c.y + r * 0.56f, c.x - r * 0.56f, c.y + r, c.x, c.y + r)
                        cubicTo(c.x + r * 0.55f, c.y + r, c.x + r * 0.9f, c.y + r * 0.55f, c.x + r * 1.45f, c.y)
                        close()
                    }
                    drawCircle(accent.copy(alpha = 0.35f), r * 1.25f, c)
                    drawPath(drop, Brush.verticalGradient(material.ramp.map { it.second }))
                }
                BasicText(
                    RailLetters[active].toString(),
                    style = TextStyle(color = Color(0xFF14161C), fontSize = 28.sp, fontWeight = FontWeight.Black, fontFamily = family),
                )
            }
        }
    }
}
