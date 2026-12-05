package com.aether.launcher.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.motion.LocalAnimTime
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val TextShadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 12f)

private val ClockStyle = TextStyle(
    color = Color.White,
    fontSize = 80.sp,
    fontWeight = FontWeight.Thin,
    letterSpacing = (-2).sp,
    fontFeatureSettings = "tnum",
    shadow = TextShadow,
)

private val SubStyle = TextStyle(
    color = Color.White.copy(alpha = 0.88f),
    fontSize = 15.sp,
    fontWeight = FontWeight.Medium,
    shadow = TextShadow,
)

/**
 * Big clock whose digits roll in individually when they change, a sweeping seconds bar,
 * and a greeting / date / battery line. Tap the time for alarms, the date for the calendar.
 */
@Composable
fun ClockWidget(
    accent: () -> Color,
    onTimeTap: () -> Unit,
    onDateTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val time = LocalAnimTime.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L + 5L)
        }
    }
    val battery by rememberBattery()
    val is24h = DateFormat.is24HourFormat(context)
    val hour = if (is24h) now.hour else (now.hour + 11) % 12 + 1
    val text = if (is24h) "%02d:%02d".format(hour, now.minute) else "%d:%02d".format(hour, now.minute)

    Column(modifier) {
        Pressable(onClick = onTimeTap, pressedScale = 0.96f) {
            Row(verticalAlignment = Alignment.Bottom) {
                text.forEachIndexed { index, ch ->
                    key(index, text.length) {
                        AnimatedContent(
                            targetState = ch,
                            transitionSpec = {
                                (slideInVertically(spring(dampingRatio = 0.65f, stiffness = 260f)) { -it } + fadeIn()) togetherWith
                                    (slideOutVertically { it } + fadeOut()) using SizeTransform(clip = false)
                            },
                            label = "digit",
                        ) { c -> BasicText(c.toString(), style = ClockStyle) }
                    }
                }
                if (!is24h) {
                    BasicText(
                        if (now.hour < 12) "AM" else "PM",
                        style = SubStyle.copy(fontSize = 16.sp),
                        modifier = Modifier.padding(start = 8.dp, bottom = 18.dp),
                    )
                }
            }
        }

        // Seconds sweep: redraws every frame from the wall clock.
        Canvas(Modifier.padding(start = 4.dp).width(150.dp).height(3.dp)) {
            if (time.value < 0f) return@Canvas
            val f = (System.currentTimeMillis() % 60_000L) / 60_000f
            val radius = CornerRadius(size.height)
            val c = accent()
            drawRoundRect(Color.White.copy(alpha = 0.18f), cornerRadius = radius)
            drawRoundRect(
                Brush.horizontalGradient(listOf(c.copy(alpha = 0.25f), c)),
                size = Size(size.width * f, size.height),
                cornerRadius = radius,
            )
            drawCircle(Color.White, radius = size.height * 1.2f, center = Offset(size.width * f, size.height / 2f))
        }

        Spacer(Modifier.height(10.dp))
        Pressable(onClick = onDateTap, pressedScale = 0.97f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "${greeting(now.hour)} · ${now.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))}",
                    style = SubStyle,
                )
                if (battery.percent >= 0) {
                    BasicText("  ·  ", style = SubStyle)
                    if (battery.charging) {
                        Glyph(GlyphType.BOLT, accent(), Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                    }
                    BasicText("${battery.percent}%", style = SubStyle)
                }
            }
        }
    }
}

private fun greeting(hour: Int) = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}
