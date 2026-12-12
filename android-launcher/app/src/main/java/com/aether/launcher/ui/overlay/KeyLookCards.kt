package com.aether.launcher.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.KeyBackdrop
import com.aether.launcher.data.KeyColors
import com.aether.launcher.data.KeyCustom
import com.aether.launcher.data.KeyLook
import com.aether.launcher.data.KeyMotion
import com.aether.launcher.data.KeyShape
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.motionFor
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.keyboard.KeyPose
import com.aether.launcher.ui.keyboard.keyCorner
import com.aether.launcher.ui.keyboard.posePress
import com.aether.launcher.ui.keyboard.reducedMotion
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.materialFor
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.textFamily
import com.aether.launcher.ui.theme.themed
import kotlin.math.max
import kotlin.random.Random

/** The hour the world cards are shown at: evening, when most worlds glow. */
private const val CARD_HOUR = 20f

/** A designed look as a little keyboard you can tap to wear. */
@Composable
internal fun KeyLookCard(look: KeyLook, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val family = remember(look) { textFamily(look.font) }
    LookCard(look.label, selected, accent, onClick) { m, t ->
        val c = look.colors
        val back = Color(c.back)
        when (look.backdrop) {
            KeyBackdrop.STARS -> {
                drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color(c.rim), 0.18f))))
                val rnd = Random(look.ordinal)
                repeat(26) { drawCircle(Color.White, radius = (0.5f + rnd.nextFloat()) * density, center = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), alpha = 0.4f + rnd.nextFloat() * 0.6f) }
            }
            KeyBackdrop.AURORA -> {
                drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, 0.35f))))
                val glow = Color(c.rim).copy(alpha = 1f)
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.5f), Color.Transparent), center = Offset(size.width * 0.3f, size.height * 0.35f), radius = size.width * 0.5f), radius = size.width * 0.5f, center = Offset(size.width * 0.3f, size.height * 0.35f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF9C6BFF).copy(alpha = 0.4f), Color.Transparent), center = Offset(size.width * 0.8f, size.height * 0.5f), radius = size.width * 0.45f), radius = size.width * 0.45f, center = Offset(size.width * 0.8f, size.height * 0.5f))
            }
            else -> drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, 0.22f))))
        }
        val top = Color(c.key)
        val bottom = lerp(top, Color.Black.copy(alpha = top.alpha), 0.16f)
        val rim = Color(c.rim)
        val text = Color(c.text)
        val glow = if (rim.alpha > 0.4f) rim.copy(alpha = 1f) else text
        val demo = Demo(look.motion, t, look.ordinal, glow)
        miniBoard(m, TextStyle(color = text, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = family), demo) { r ->
            val corner = CornerRadius(miniCorner(look.shape, r))
            when (look.shape) {
                KeyShape.FLAT -> Unit
                KeyShape.OUTLINE -> {
                    drawRoundRect(top, r.topLeft, r.size, corner)
                    drawRoundRect(rim.copy(alpha = 0.85f * rim.alpha), r.topLeft, r.size, corner, style = Stroke(1f * density))
                }
                else -> {
                    drawRoundRect(Brush.verticalGradient(listOf(top, bottom), startY = r.top, endY = r.bottom), r.topLeft, r.size, corner)
                    drawRoundRect(rim.copy(alpha = 0.7f * rim.alpha), r.topLeft, r.size, corner, style = Stroke(0.8f * density))
                }
            }
        }
    }
}

/** A world's keys over its sky, as a little keyboard. */
@Composable
internal fun WorldLookCard(world: Preset, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val palette = remember(world) { paletteFor(world.theme, CARD_HOUR) }
    val material = remember(world) { materialFor(world.material) ?: Materials.LiquidChrome }
    val family = remember(world) { textFamily(world.textFont) }
    LookCard(world.label, selected, accent, onClick) { m, t ->
        drawRect(Brush.verticalGradient(listOf(palette.skyTop, palette.skyBottom)))
        drawCircle(Brush.radialGradient(listOf(palette.glow1.copy(alpha = 0.55f), Color.Transparent), center = Offset(size.width * 0.25f, size.height), radius = size.width * 0.6f), radius = size.width * 0.6f, center = Offset(size.width * 0.25f, size.height))
        drawRect(Color.Black, alpha = 0.3f)
        val rim = lerp(material.light, palette.accent, 0.35f).copy(alpha = 0.65f)
        val demo = Demo(motionFor(world.motion), t, world.ordinal + 7, lerp(palette.accent, Color.White, 0.2f))
        miniBoard(m, TextStyle(color = material.label, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = family), demo) { r ->
            val corner = CornerRadius((keyCorner(world.shape).value * density * 0.45f).coerceAtMost(r.minDimension / 2f))
            drawRoundRect(Brush.verticalGradient(listOf(material.tileTop.copy(alpha = 0.8f), material.tileBottom.copy(alpha = 0.8f)), startY = r.top, endY = r.bottom), r.topLeft, r.size, corner)
            drawRoundRect(rim, r.topLeft, r.size, corner, style = Stroke(0.8f * density))
        }
    }
}

/**
 * A card in the looks gallery: the little keyboard typing a word to show how its keys move,
 * ringed when it's the one you're wearing, and its name.
 */
@Composable
private fun LookCard(label: String, selected: Boolean, accent: Color, onClick: () -> Unit, draw: DrawScope.(TextMeasurer, Float) -> Unit) {
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val time = LocalAnimTime.current
    val context = LocalContext.current
    val still = remember(context) { reducedMotion(context) }
    // Twelve frames a second is plenty for a card this small.
    val frame = remember(still) { derivedStateOf { if (still) 0 else (time.value * 12f).toInt() } }
    val shape = RoundedCornerShape(14.dp)
    Pressable(onClick = onClick, burstColor = accent, pressedScale = 0.95f) {
        Column(Modifier.width(CARD_W.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(CARD_W.dp, CARD_H.dp)
                    .clip(shape)
                    .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), shape),
            ) { draw(measurer, frame.value / 12f) }
            Spacer(Modifier.height(6.dp))
            BasicText(
                label,
                maxLines = 1,
                style = TextStyle(color = if (selected) accent else Color.White, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            )
        }
    }
}

private const val CARD_W = 128
private const val CARD_H = 80

private fun DrawScope.miniCorner(shape: KeyShape, r: Rect): Float = when (shape) {
    KeyShape.PILL, KeyShape.BUBBLE -> r.minDimension / 2f
    KeyShape.SQUARE -> 1f * density
    KeyShape.SOFT -> 2.5f * density
    else -> 3.5f * density
}.coerceAtMost(r.minDimension / 2f)

/** A little keyboard typing [word] over and over in [motion], from [t] seconds; [glow] is the light lit keys give off. */
private class Demo(val motion: KeyMotion, val t: Float, seed: Int, val glow: Color) {
    val word: String = DEMO_WORDS[(seed % DEMO_WORDS.size + DEMO_WORDS.size) % DEMO_WORDS.size]
    val start: Float = seed * 0.37f
}

private val DEMO_WORDS = listOf("hey", "wow", "yes", "fun", "cool", "hi", "omg", "nice")

/** The little keyboard's letters, row by row, matching the caps [miniBoard] draws. */
private const val MINI_KEYS = "qwertyuiopasdfghjklzxcvbnm"

/** How long each letter of a demo word takes, and how long a key stays down, seconds. */
private const val DEMO_STEP = 0.34f
private const val DEMO_HOLD = 0.14f

/** How key [index] (of [MINI_KEYS]) is moving in [demo] right now. */
private fun demoPose(demo: Demo, index: Int, capH: Float, out: KeyPose) {
    val period = demo.word.length * DEMO_STEP + 1.1f
    val at = ((demo.t + demo.start) % period + period) % period
    var pressedAt = -10f
    demo.word.forEachIndexed { i, ch ->
        val s = i * DEMO_STEP
        if (MINI_KEYS.indexOf(ch) == index && s <= at) pressedAt = s
    }
    val held = at - pressedAt < DEMO_HOLD
    posePress(demo.motion, held, at - pressedAt, at - pressedAt - DEMO_HOLD, 1f, capH, out)
}

/**
 * A little keyboard: three rows of keys and a space row, each cap drawn by [cap], the top row
 * lettered, typing a word in the look's motion (pressed keys pop over the rest).
 */
private fun DrawScope.miniBoard(measurer: TextMeasurer, letters: TextStyle, demo: Demo, cap: DrawScope.(Rect) -> Unit) {
    val d = density
    val pad = 6f * d
    val gap = 2.2f * d
    val rowH = (size.height - pad * 2f - gap * 3f) / 4f
    val unit = (size.width - pad * 2f) / 10f
    val pose = KeyPose()
    val over = ArrayList<Int>(2)
    fun rect(index: Int): Rect {
        val row = if (index < 10) 0 else if (index < 19) 1 else 2
        val n = intArrayOf(10, 9, 7)[row]
        val first = intArrayOf(0, 10, 19)[row]
        val left = pad + (10 - n) * unit / 2f
        val y = pad + row * (rowH + gap)
        val i = index - first
        return Rect(left + i * unit + gap / 2f, y, left + (i + 1) * unit - gap / 2f, y + rowH)
    }
    fun key(index: Int) {
        val r = rect(index)
        withTransform({
            translate(0f, pose.dy)
            scale(pose.sx, pose.sy, pivot = r.center)
        }) {
            if (pose.glow > 0.01f) {
                drawCircle(Brush.radialGradient(listOf(demo.glow.copy(alpha = 0.55f * pose.glow), Color.Transparent), center = r.center, radius = r.maxDimension), radius = r.maxDimension, center = r.center)
            }
            cap(r)
            if (pose.glow > 0.01f) drawRoundRect(demo.glow.copy(alpha = 0.35f * pose.glow), r.topLeft, r.size, CornerRadius(2f * d))
            if (index < 10) {
                val t = measurer.measure(MINI_KEYS[index].toString(), letters, maxLines = 1)
                drawText(t, topLeft = Offset(r.center.x - t.size.width / 2f, r.center.y - t.size.height / 2f))
            }
        }
    }
    for (index in MINI_KEYS.indices) {
        demoPose(demo, index, rowH, pose)
        if (pose.over) over += index else key(index)
    }
    val y = pad + 3f * (rowH + gap)
    cap(Rect(pad + gap / 2f, y, pad + unit * 1.5f - gap / 2f, y + rowH))
    cap(Rect(pad + unit * 1.5f + gap / 2f, y, pad + unit * 8.5f - gap / 2f, y + rowH))
    cap(Rect(pad + unit * 8.5f + gap / 2f, y, size.width - pad - gap / 2f, y + rowH))
    for (index in over) {
        demoPose(demo, index, rowH, pose)
        key(index)
    }
}

/** Which of your colors is being changed. */
private enum class Paint(val label: String) {
    KEYS("Key color"),
    LETTERS("Letter color"),
    EDGES("Edge color"),
    BACK("Background color"),
}

private fun KeyCustom.of(p: Paint): Int = when (p) {
    Paint.KEYS -> key
    Paint.LETTERS -> text
    Paint.EDGES -> rim
    Paint.BACK -> back
}

private fun KeyCustom.with(p: Paint, argb: Int): KeyCustom = when (p) {
    Paint.KEYS -> copy(key = argb)
    Paint.LETTERS -> copy(text = argb)
    Paint.EDGES -> copy(rim = argb)
    Paint.BACK -> copy(back = argb)
}

/** Colors to start from; see-through is offered for keys and edges only. */
private val Swatches = listOf(
    "White" to 0xFFFFFFFF, "Silver" to 0xFFC9CED6, "Graphite" to 0xFF3A3D44, "Black" to 0xFF0B0B0D,
    "Red" to 0xFFE53935, "Coral" to 0xFFFF7A59, "Orange" to 0xFFFF9800, "Yellow" to 0xFFFFD83B,
    "Lime" to 0xFFB6F23A, "Green" to 0xFF2EB872, "Teal" to 0xFF14B8A6, "Sky" to 0xFF4FC3F7,
    "Blue" to 0xFF2962FF, "Indigo" to 0xFF5C3BE6, "Purple" to 0xFF9C4DFF, "Pink" to 0xFFFF5FA2,
    "Blush" to 0xFFFFC6DA, "Cream" to 0xFFFFF1D6, "Brown" to 0xFF7A4E2A,
)

/**
 * Your own colors: pick what to change (keys, letters, edges or what's behind), then a swatch,
 * a hue and a shade. Warns when the letters would be hard to read.
 */
@Composable
internal fun ColorMaker(keys: KeyboardSettings, accent: Color, onChange: (KeyboardSettings) -> Unit) {
    val paints = if (keys.colors == KeyColors.CUSTOM) Paint.entries else listOf(Paint.BACK)
    var picked by remember { mutableStateOf(Paint.KEYS) }
    val paint = if (picked in paints) picked else paints.first()
    val custom = keys.custom
    val now = Color(custom.of(paint))
    fun set(c: Color) = onChange(keys.copy(custom = custom.with(paint, c.toArgb())))

    BasicText("Your colors", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium).themed)
    Spacer(Modifier.height(8.dp))
    if (paints.size > 1) {
        Chips { paints.forEach { p -> Chip(p.label, paint == p, accent) { picked = p } } }
        Spacer(Modifier.height(10.dp))
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Swatches.forEach { (name, argb) -> Swatch(name, Color(argb), now.toArgb() == argb.toInt(), accent) { set(Color(argb)) } }
        if (paint == Paint.KEYS || paint == Paint.EDGES) Swatch("See-through", Color.Transparent, now.alpha == 0f, accent) { set(Color.Transparent) }
    }
    Spacer(Modifier.height(12.dp))
    val hsv = remember(now) { FloatArray(3).also { android.graphics.Color.colorToHSV(now.copy(alpha = 1f).toArgb(), it) } }
    val solid = if (now.alpha < 0.05f) 1f else now.alpha
    val pure = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f)))
    Bar("Hue", Brush.horizontalGradient((0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) }), hsv[0] / 360f) { f ->
        set(Color(android.graphics.Color.HSVToColor(floatArrayOf(f * 360f, max(hsv[1], 0.55f), max(hsv[2], 0.55f)))).copy(alpha = solid))
    }
    Spacer(Modifier.height(10.dp))
    val shade = if (hsv[1] >= 0.99f) hsv[2] * 0.5f else 0.5f + (1f - hsv[1]) * 0.5f
    Bar("Shade", Brush.horizontalGradient(listOf(Color.Black, pure, Color.White)), shade) { f ->
        val s = if (f <= 0.5f) 1f else 1f - (f - 0.5f) * 2f
        val v = if (f <= 0.5f) f * 2f else 1f
        set(Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], s, v))).copy(alpha = solid))
    }
    if (keys.colors == KeyColors.CUSTOM && hardToRead(keys)) {
        Spacer(Modifier.height(8.dp))
        BasicText("The letters are hard to read on these keys. Try a lighter or darker letter color", style = TextStyle(color = Color(0xFFFFD27A), fontSize = 12.5.sp).themed)
    }
}

/** True when your letters barely stand out from your keys (or from what's behind see-through keys). */
internal fun hardToRead(keys: KeyboardSettings): Boolean {
    val back = Color(keys.custom.back).copy(alpha = 1f)
    val key = if (keys.shape == KeyShape.FLAT) back else Color(keys.custom.key).compositeOver(back)
    return contrast(Color(keys.custom.text).compositeOver(key), key) < 3f
}

/** How far apart two colors are in brightness, 1 (the same) to 21 (black on white). */
internal fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

@Composable
private fun Swatch(name: String, color: Color, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Pressable(onClick = onClick, burstColor = accent, pressedScale = 0.88f) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (color.alpha == 0f) Color.White.copy(alpha = 0.08f) else color)
                .border(if (selected) 3.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.3f), CircleShape)
                .semantics { contentDescription = "Color $name" },
        ) {
            if (color.alpha == 0f) {
                // See-through: a slash across an empty circle.
                Canvas(Modifier.size(32.dp)) {
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(size.width * 0.25f, size.height * 0.75f), Offset(size.width * 0.75f, size.height * 0.25f), strokeWidth = 2f * density)
                }
            }
        }
    }
}

/** A bar to tap or slide along: hue or shade, with a ring where the color is now. */
@Composable
private fun Bar(description: String, brush: Brush, at: Float, onPick: (Float) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pick((down.position.x / size.width).coerceIn(0f, 1f))
                    drag(down.id) { c ->
                        c.consume()
                        pick((c.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        drawRect(brush)
        val r = size.height * 0.36f
        val x = (at.coerceIn(0f, 1f) * size.width).coerceIn(r + 2f, size.width - r - 2f)
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = r + 1.5f * density, center = Offset(x, size.height / 2f), style = Stroke(1.5f * density))
        drawCircle(Color.White, radius = r, center = Offset(x, size.height / 2f), style = Stroke(2.5f * density))
    }
}
