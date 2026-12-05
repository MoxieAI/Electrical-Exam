package com.aether.launcher.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.system.rememberBattery
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.components.chromeBrush
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.clockScale
import com.aether.launcher.ui.theme.isColorFont
import com.aether.launcher.ui.theme.rememberClockFamily
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.sin

private val TextShadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 12f)

private val ClockStyleBase = TextStyle(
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
 * The big clock, in the chosen font and letter style:
 * - Roll: digits roll in when they change.
 * - Chrome sweep: the letters are liquid chrome with a reflection running across them.
 * - Drip-in: new digits pour in from above and old ones melt away.
 * - Neon flicker: a glowing tube that buzzes now and then.
 * - Jelly: every digit wobbles on its own.
 * With drips on, the colon drips like a faucet once a second. Below: a sweeping seconds
 * bar and a greeting / date / battery line. Tap the time for alarms, the date for the
 * calendar.
 */
@Composable
fun ClockWidget(
    accent: () -> Color,
    font: ClockFont,
    style: ClockStyle,
    onTimeTap: () -> Unit,
    onDateTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val time = LocalAnimTime.current
    val tilt = LocalTilt.current
    val look = LocalIconLook.current
    val material = look.material ?: Materials.LiquidChrome
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L + 5L)
        }
    }
    val battery = rememberBattery()
    val family = rememberClockFamily(font, battery, tilt)
    val textFamily = LocalTextFamily.current
    val is24h = DateFormat.is24HourFormat(context)
    val hour = if (is24h) now.hour else (now.hour + 11) % 12 + 1
    val text = if (is24h) "%02d:%02d".format(hour, now.minute) else "%d:%02d".format(hour, now.minute)
    val subStyle = SubStyle.copy(fontFamily = textFamily)

    val scale = clockScale(font)
    var digitStyle = ClockStyleBase.copy(
        fontFamily = family,
        fontSize = 80.sp * scale,
        fontWeight = if (family == null) FontWeight.Thin else FontWeight.Normal,
        letterSpacing = if (family == null) (-2).sp else 0.sp,
    )
    if (style == ClockStyle.NEON) {
        val glow = material.rim ?: accent()
        digitStyle = digitStyle.copy(color = Color.White, shadow = Shadow(glow, Offset.Zero, 28f))
    }
    val chromeFill = style == ClockStyle.CHROME && !isColorFont(font)

    Column(modifier) {
        Pressable(onClick = onTimeTap, pressedScale = 0.96f) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = if (!chromeFill) {
                    Modifier
                } else {
                    // Pour chrome into the letters, then run a bright reflection across them.
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val t = time.value
                            drawRect(chromeBrush(material, size.width, size.height, t, tilt.value, 0f), blendMode = BlendMode.SrcIn)
                            val sweep = ((t * 0.18f) % 1.6f - 0.3f) * size.width
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                                    start = Offset(sweep - 40.dp.toPx(), 0f),
                                    end = Offset(sweep + 40.dp.toPx(), size.height),
                                ),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                },
            ) {
                text.forEachIndexed { index, ch ->
                    key(index, text.length) {
                        Digit(ch, index, style, digitStyle, colonDrips = ch == ':' && look.drips, dripColor = material)
                    }
                }
                if (!is24h) {
                    BasicText(
                        if (now.hour < 12) "AM" else "PM",
                        style = subStyle.copy(fontSize = 16.sp),
                        modifier = Modifier.padding(start = 8.dp, bottom = 18.dp * scale),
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
                    style = subStyle,
                )
                val b = battery.value
                if (b.percent >= 0) {
                    BasicText("  ·  ", style = subStyle)
                    if (b.charging) {
                        Glyph(GlyphType.BOLT, accent(), Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                    }
                    BasicText("${b.percent}%", style = subStyle)
                }
            }
        }
    }
}

@Composable
private fun Digit(
    ch: Char,
    index: Int,
    style: ClockStyle,
    textStyle: TextStyle,
    colonDrips: Boolean,
    dripColor: com.aether.launcher.ui.theme.ChromeMaterial,
) {
    val time = LocalAnimTime.current
    var modifier: Modifier = Modifier
    when (style) {
        ClockStyle.JELLY -> modifier = modifier.graphicsLayer {
            val t = time.value
            val wobble = sin(t * 3.1f + index * 1.3f)
            scaleX = 1f + 0.06f * wobble
            scaleY = 1f - 0.06f * wobble
            transformOrigin = TransformOrigin(0.5f, 1f)
            translationY = -abs(sin(t * 1.6f + index * 0.9f)) * 3.dp.toPx()
        }
        ClockStyle.NEON -> modifier = modifier.graphicsLayer {
            // Mostly steady, with a brief stutter every few seconds, a different moment per tube.
            val t = time.value
            val tick = ((t * 9f).toInt() * 31 + index * 17) % 97
            alpha = if (tick < 3) 0.35f else 1f
        }
        else -> Unit
    }
    if (colonDrips) {
        modifier = modifier.drawBehind {
            // A faucet: a bead swells under the lower dot, falls and fades, once a second.
            val q = (System.currentTimeMillis() % 1000L) / 1000f
            if (time.value < 0f) return@drawBehind
            val x = size.width / 2f
            val start = size.height * 0.72f
            val r = 3.dp.toPx()
            if (q < 0.55f) {
                val grow = q / 0.55f
                drawCircle(Brush.radialGradient(listOf(dripColor.light, dripColor.mid)), radius = r * grow, center = Offset(x, start + r * grow))
            } else {
                val k = (q - 0.55f) / 0.45f
                drawCircle(
                    Brush.radialGradient(listOf(dripColor.light, dripColor.mid)),
                    radius = r * (1f - 0.3f * k),
                    center = Offset(x, start + r + k * k * 36.dp.toPx()),
                    alpha = 1f - k,
                )
            }
        }
    }
    AnimatedContent(
        targetState = ch,
        transitionSpec = { digitTransition(style) },
        label = "digit",
        modifier = modifier,
    ) { c -> BasicText(c.toString(), style = textStyle) }
}

private fun digitTransition(style: ClockStyle): ContentTransform = when (style) {
    // New digits pour in from above; old ones sag and melt away downward.
    ClockStyle.DRIP -> ContentTransform(
        slideInVertically(spring(dampingRatio = 0.45f, stiffness = 180f)) { -it } + fadeIn(tween(250)),
        slideOutVertically(tween(450)) { it / 2 } +
            scaleOut(tween(450), targetScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeOut(tween(450)),
        sizeTransform = SizeTransform(clip = false),
    )
    else -> ContentTransform(
        slideInVertically(spring(dampingRatio = 0.65f, stiffness = 260f)) { -it } + fadeIn(),
        slideOutVertically { it } + fadeOut(),
        sizeTransform = SizeTransform(clip = false),
    )
}

private fun greeting(hour: Int) = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}
