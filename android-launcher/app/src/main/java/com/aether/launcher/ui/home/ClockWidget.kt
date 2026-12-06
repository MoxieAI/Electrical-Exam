package com.aether.launcher.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.rememberClockFamily
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import com.aether.launcher.ui.theme.hsv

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
 * - Split-flap: train-station cards that fold over.
 * - Rainbow wave, Glitch (RGB split and torn slices), 3D extrude (swings with tilt),
 *   Kinetic bounce, Fire (flames and embers), Ice (frost glints) and Typewriter (a caret).
 * With drips (or the dripping-colon switch) on, the colon drips like a faucet once a second. Below: a sweeping seconds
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
    drippingColon: Boolean = false,
    /** A font-library face that replaces [font]; see [com.aether.launcher.data.Faces]. */
    face: String = "",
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
    val family = rememberClockFamily(font, battery, tilt, face)
    val textFamily = LocalTextFamily.current
    val is24h = DateFormat.is24HourFormat(context)
    val hour = if (is24h) now.hour else (now.hour + 11) % 12 + 1
    val text = if (is24h) "%02d:%02d".format(hour, now.minute) else "%d:%02d".format(hour, now.minute)
    val subStyle = SubStyle.copy(fontFamily = textFamily)

    val scale = clockScale(font, face)
    var digitStyle = ClockStyleBase.copy(
        fontFamily = family,
        fontSize = 80.sp * scale,
        fontWeight = if (family == null) FontWeight.Thin else FontWeight.Normal,
        letterSpacing = if (family == null) (-2).sp else 0.sp,
    )
    when (style) {
        ClockStyle.NEON -> {
            val glow = material.rim ?: accent()
            digitStyle = digitStyle.copy(color = Color.White, shadow = Shadow(glow, Offset.Zero, 28f))
        }
        // A pink ghost offset to one side: the RGB split of a bad signal.
        ClockStyle.GLITCH -> digitStyle = digitStyle.copy(shadow = Shadow(Color(0xFFFF2A6D), Offset(-5f, 0f), 0f))
        // These pour a gradient into the letters inside their own layer, where a soft shadow
        // would be cut off square at the edges, so they go without.
        ClockStyle.FIRE, ClockStyle.ICE, ClockStyle.RAINBOW -> digitStyle = digitStyle.copy(shadow = null)
        ClockStyle.SPLIT_FLAP -> digitStyle = digitStyle.copy(fontSize = digitStyle.fontSize * 0.82f, shadow = null)
        ClockStyle.TYPEWRITER -> digitStyle = digitStyle.copy(color = Color(0xFFF2EEE3))
        else -> Unit
    }
    val chromeFill = style == ClockStyle.CHROME && !isColorFont(font, face)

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
                        Digit(ch, index, style, digitStyle, colonDrips = ch == ':' && (look.drips || drippingColon), dripColor = material)
                    }
                }
                if (style == ClockStyle.TYPEWRITER) Caret(accent(), 80.dp * scale)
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
    val tilt = LocalTilt.current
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
        ClockStyle.RAINBOW -> modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                // A rainbow that rolls along the digits, each a little further round the wheel.
                drawContent()
                val hue = ((time.value * 70f + index * 38f) % 360f + 360f) % 360f
                drawRect(
                    Brush.verticalGradient(listOf(hsv(hue, 0.75f, 1f), hsv((hue + 50f) % 360f, 0.9f, 1f))),
                    blendMode = BlendMode.SrcIn,
                )
            }
        ClockStyle.GLITCH -> modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val tick = ((time.value * 14f).toInt() * 37 + index * 11) % 61
                translationX = if (tick < 3) (hashOf(tick + index) - 0.5f) * 10.dp.toPx() else 0f
            }
            .drawWithContent {
                drawContent()
                // Now and then a horizontal slice tears loose and slides sideways.
                val step = (time.value * 14f).toInt()
                val tick = (step * 53 + index * 29) % 47
                if (tick < 5) {
                    val top = hashOf(step + index * 7) * size.height * 0.8f
                    val h = size.height * (0.08f + 0.14f * hashOf(step * 3 + index))
                    val dx = (hashOf(step * 5 + index * 3) - 0.5f) * 18.dp.toPx()
                    clipRect(top = top, bottom = top + h) {
                        drawRect(Color.Black, blendMode = BlendMode.Clear)
                        translate(left = dx) { this@drawWithContent.drawContent() }
                    }
                }
            }
        ClockStyle.BOUNCE -> modifier = modifier.graphicsLayer {
            // Every second a wave of hops runs along the digits, with a squash on landing.
            if (time.value < 0f) return@graphicsLayer
            val q = (System.currentTimeMillis() % 1000L) / 1000f
            val k = ((q - index * 0.07f) / 0.38f).coerceIn(0f, 1f)
            val hop = sin(k * PI.toFloat())
            translationY = -hop * 12.dp.toPx()
            val land = if (k in 0.85f..1f) (1f - (k - 0.85f) / 0.15f) else 0f
            val squash = if (k >= 1f) ((q - index * 0.07f - 0.38f) / 0.12f).coerceIn(0f, 1f) else 0f
            val s = if (squash in 0f..1f && squash > 0f) sin(squash * PI.toFloat()) * 0.12f else 0f
            scaleX = 1f + s - land * 0.02f
            scaleY = 1f - s + hop * 0.06f
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
        ClockStyle.FIRE -> modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val t = time.value
                val flick = 0.06f * sin(t * 11f + index * 2.1f) + 0.04f * sin(t * 17.3f + index)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color(0xFFFF2D00),
                        (0.35f + flick) to Color(0xFFFF7A00),
                        (0.7f + flick) to Color(0xFFFFC21A),
                        1f to Color(0xFFFFF6C8),
                    ),
                    blendMode = BlendMode.SrcIn,
                )
                // Embers float up off the top of each digit.
                for (i in 0 until 4) {
                    val seed = index * 13 + i * 7
                    val life = ((t * (0.5f + hashOf(seed) * 0.4f) + hashOf(seed + 1)) % 1f)
                    val x = size.width * (0.2f + 0.6f * hashOf(seed + 2)) + sin(t * 3f + seed) * 4.dp.toPx()
                    val y = size.height * (0.25f - life * 0.6f)
                    drawCircle(
                        Color(0xFFFFB347),
                        radius = (1.6f - life) * 1.4.dp.toPx(),
                        center = Offset(x, y),
                        alpha = (1f - life) * 0.9f,
                    )
                }
            }
        ClockStyle.ICE -> modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val t = time.value
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFBFF3FF), Color(0xFF6CC8FF), Color(0xFFE6FBFF)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                    blendMode = BlendMode.SrcIn,
                )
                // Frost glints that wink on and off across the letter.
                for (i in 0 until 3) {
                    val seed = index * 19 + i * 5
                    val blink = sin(t * 1.7f + hashOf(seed) * 6.28f)
                    if (blink < 0.6f) continue
                    val c = Offset(size.width * hashOf(seed + 1), size.height * (0.15f + 0.7f * hashOf(seed + 2)))
                    val r = (blink - 0.6f) / 0.4f * 5.dp.toPx()
                    drawLine(Color.White, c.copy(x = c.x - r), c.copy(x = c.x + r), strokeWidth = 1.2f, blendMode = BlendMode.SrcAtop)
                    drawLine(Color.White, c.copy(y = c.y - r), c.copy(y = c.y + r), strokeWidth = 1.2f, blendMode = BlendMode.SrcAtop)
                }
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
                drawCircle(radialBrush(listOf(dripColor.light, dripColor.mid)), radius = r * grow, center = Offset(x, start + r * grow))
            } else {
                val k = (q - 0.55f) / 0.45f
                drawCircle(
                    radialBrush(listOf(dripColor.light, dripColor.mid)),
                    radius = r * (1f - 0.3f * k),
                    center = Offset(x, start + r + k * k * 36.dp.toPx()),
                    alpha = 1f - k,
                )
            }
        }
    }
    when (style) {
        ClockStyle.SPLIT_FLAP -> SplitFlap(ch, textStyle, modifier)
        ClockStyle.EXTRUDE -> AnimatedContent(
            targetState = ch,
            transitionSpec = { digitTransition(style) },
            label = "digit",
            modifier = modifier,
        ) { c ->
            // Copies stacked behind the face give the digit depth; tilting the phone swings it.
            Box {
                val depth = 7
                for (i in depth downTo 1) {
                    val shade = 0.25f + 0.5f * (1f - i / depth.toFloat())
                    BasicText(
                        c.toString(),
                        style = textStyle.copy(color = lerp(dripColor.dark, dripColor.mid, shade), shadow = null),
                        modifier = Modifier.graphicsLayer {
                            val v = tilt.value
                            translationX = (0.7f - v.x * 0.9f) * i * 1.dp.toPx()
                            translationY = (0.9f - v.y * 0.6f) * i * 1.dp.toPx()
                        },
                    )
                }
                BasicText(c.toString(), style = textStyle.copy(shadow = null))
            }
        }
        else -> AnimatedContent(
            targetState = ch,
            transitionSpec = { digitTransition(style) },
            label = "digit",
            modifier = modifier,
        ) { c -> BasicText(c.toString(), style = textStyle) }
    }
}

/**
 * A split-flap card, like an old train-station board: when the digit changes the top half
 * folds down over the old one, then the new digit settles flat with a little bounce.
 */
@Composable
private fun SplitFlap(ch: Char, textStyle: TextStyle, modifier: Modifier) {
    var shown by remember { mutableStateOf(ch) }
    val flip = remember { Animatable(0f) }
    LaunchedEffect(ch) {
        if (ch == shown) return@LaunchedEffect
        flip.animateTo(1f, tween(140))
        shown = ch
        flip.snapTo(-1f)
        flip.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 500f))
    }
    val isColon = shown == ':'
    Box(
        modifier
            .padding(horizontal = if (isColon) 0.dp else 1.5.dp)
            .drawBehind {
                if (isColon) return@drawBehind
                // The card, its seam and a shadow under the top half.
                val corner = CornerRadius(8.dp.toPx())
                drawRoundRect(Color(0xCC15171C), cornerRadius = corner)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color.Transparent, Color(0x22000000))),
                    cornerRadius = corner,
                )
                drawLine(Color(0xAA000000), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx())
            }
            .graphicsLayer {
                rotationX = flip.value * 90f
                cameraDistance = 12f * density
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(shown.toString(), style = textStyle, modifier = Modifier.padding(horizontal = if (isColon) 0.dp else 4.dp))
    }
}

/** A blinking typewriter caret after the time. */
@Composable
private fun Caret(color: Color, height: androidx.compose.ui.unit.Dp) {
    val time = LocalAnimTime.current
    Canvas(Modifier.padding(start = 4.dp, bottom = height * 0.18f).width(4.dp).height(height * 0.62f)) {
        val on = (System.currentTimeMillis() / 530L) % 2L == 0L
        if (time.value < 0f || !on) return@Canvas
        drawRect(color)
    }
}

private fun hashOf(n: Int): Float {
    var x = n * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFF) / 65535f
}

private fun digitTransition(style: ClockStyle): ContentTransform = when (style) {
    // New digits pour in from above; old ones sag and melt away downward.
    ClockStyle.DRIP -> ContentTransform(
        slideInVertically(spring(dampingRatio = 0.45f, stiffness = 180f)) { -it } + fadeIn(tween(250)),
        slideOutVertically(tween(450)) { it / 2 } +
            scaleOut(tween(450), targetScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeOut(tween(450)),
        sizeTransform = SizeTransform(clip = false),
    )
    // Struck onto the page: the old letter vanishes, the new one stamps down.
    ClockStyle.TYPEWRITER -> ContentTransform(
        fadeIn(tween(40, delayMillis = 140)) + scaleIn(tween(160, delayMillis = 140), initialScale = 1.35f),
        fadeOut(tween(100)),
        sizeTransform = SizeTransform(clip = false),
    )
    // Dropped from above and bounced on landing.
    ClockStyle.BOUNCE -> ContentTransform(
        slideInVertically(spring(dampingRatio = 0.28f, stiffness = 300f)) { -it * 2 } + fadeIn(tween(120)),
        slideOutVertically(tween(260)) { it } + fadeOut(tween(200)),
        sizeTransform = SizeTransform(clip = false),
    )
    // Flashes in and out, like a bad signal.
    ClockStyle.GLITCH -> ContentTransform(
        fadeIn(tween(60, delayMillis = 60)) + slideInHorizontally(tween(90)) { it / 3 },
        fadeOut(tween(60)) + slideOutHorizontally(tween(90)) { -it / 3 },
        sizeTransform = SizeTransform(clip = false),
    )
    // Melts away, and the new digit rises like a flame.
    ClockStyle.FIRE -> ContentTransform(
        slideInVertically(tween(380)) { it / 2 } + fadeIn(tween(300)) +
            scaleIn(tween(380), initialScale = 0.6f, transformOrigin = TransformOrigin(0.5f, 1f)),
        slideOutVertically(tween(300)) { -it / 2 } + fadeOut(tween(250)),
        sizeTransform = SizeTransform(clip = false),
    )
    // Freezes in: grows out of a frosty point; the old one shatters smaller.
    ClockStyle.ICE -> ContentTransform(
        scaleIn(spring(dampingRatio = 0.6f, stiffness = 260f), initialScale = 0.2f) + fadeIn(tween(200)),
        scaleOut(tween(220), targetScale = 1.4f) + fadeOut(tween(220)),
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
