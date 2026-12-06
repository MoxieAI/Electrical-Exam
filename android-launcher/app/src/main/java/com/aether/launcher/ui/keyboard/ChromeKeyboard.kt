package com.aether.launcher.ui.keyboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.TouchFx
import com.aether.launcher.system.Keyword
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ShiftState { OFF, ONCE, LOCK }

/** What the keyboard needs from the input method service. */
interface KeyActions {
    fun commit(text: String)
    fun backspace()
    fun enter()
    fun moveCursor(steps: Int)

    /** Shows the system keyboard picker. */
    fun pickKeyboard()
}

/** Everything the service tells the keyboard about the field being typed in. */
@Stable
class KeyboardState {
    var settings by mutableStateOf(LauncherSettings())
    var shift by mutableStateOf(ShiftState.OFF)
    var symbols by mutableStateOf(false)

    /** "Go", "Send", "Search", "Next", "Done", or the return arrow. */
    var enterLabel by mutableStateOf("⏎")

    /** Password fields: no keyword reactions, nothing remembered, even in memory. */
    var private by mutableStateOf(false)
}

private enum class Kind { CHAR, SHIFT, BACK, MODE, SPACE, ENTER, GAP }

private data class Key(val label: String, val kind: Kind = Kind.CHAR, val weight: Float = 1f)

private fun chars(s: String) = s.map { Key(it.toString()) }
private val Gap = Key("", Kind.GAP, 0.5f)

private val NumberRow = chars("1234567890")
private val Letters = listOf(
    chars("qwertyuiop"),
    listOf(Gap) + chars("asdfghjkl") + Gap,
    listOf(Key("shift", Kind.SHIFT, 1.5f)) + chars("zxcvbnm") + Key("back", Kind.BACK, 1.5f),
)
private val Symbols = listOf(
    chars("@#\$_&-+()/"),
    listOf(Gap) + chars("*\"':;!?=%") + Gap,
    listOf(Key("~", weight = 1.5f)) + chars("|\\<>[]^") + Key("back", Kind.BACK, 1.5f),
)

/**
 * Chrome Keys: a keyboard in your launcher's material, font and tap effect. Keys are chrome
 * caps; a sheen runs across them now and then; every press throws your tap effect; and your
 * buddy lives on the space bar, hopping with each key and lighting up at words like "love"
 * or "congrats" (checked in memory as you type, never stored, and never in password fields).
 * Drag along the space bar to move the cursor; hold it to switch keyboards.
 */
@Composable
fun ChromeKeyboard(state: KeyboardState, actions: KeyActions, modifier: Modifier = Modifier) {
    val look = LocalIconLook.current
    val material = look.material ?: Materials.LiquidChrome
    val density = LocalDensity.current
    val view = LocalView.current
    val fx = remember { TouchFxState(density.density) }
    val settings = state.settings
    SideEffect {
        fx.style = if (settings.touchFx == TouchFx.NONE) TouchFx.RIPPLE else settings.touchFx
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = false
        fx.pack = ClickPack.NONE
        fx.energy = (look.energy * 0.6f).coerceAtLeast(0.3f)
    }
    val buddy = remember { SpaceBuddy() }
    val time = LocalAnimTime.current
    // Keys report positions in root coordinates; the effects layer draws in the keyboard's.
    val origin = remember { floatArrayOf(0f, 0f) }
    val typed = remember { StringBuilder() }
    var lastShiftTap by remember { mutableLongStateOf(0L) }
    val accent = material.rim ?: material.light

    fun press(at: Offset) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        fx.burst(at - Offset(origin[0], origin[1]), accent, 0.55f, poke = false)
        buddy.lookAt = at.x
        buddy.hops++
    }

    fun react(word: String) {
        if (state.private) return
        val k = Keyword.find(word) ?: return
        val style = when (k) {
            Keyword.LOVE -> TouchFx.HEARTS
            Keyword.PARTY -> TouchFx.CONFETTI
            Keyword.LAUGH -> TouchFx.COMIC
            Keyword.URGENT -> TouchFx.LIGHTNING
            Keyword.MONEY -> TouchFx.COINS
            Keyword.NIGHT -> TouchFx.STARDUST
            Keyword.FIRE -> TouchFx.EMBERS
        }
        val at = Offset(buddy.x - origin[0], buddy.y - origin[1])
        fx.burst(at, accent, 1.6f, style = style, poke = false)
        buddy.happyUntil = System.currentTimeMillis() + 1800L
    }

    fun typedChar(text: String) {
        if (state.private) return
        typed.append(text)
        if (typed.length > 48) typed.delete(0, typed.length - 48)
    }

    fun wordEnded() {
        if (state.private) return
        react(typed.toString().takeLast(24))
        if (typed.length > 24) typed.delete(0, typed.length - 24)
    }

    val textFamily = LocalTextFamily.current
    Box(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                val p = it.boundsInRoot().topLeft
                origin[0] = p.x
                origin[1] = p.y
            }
            .background(Brush.verticalGradient(listOf(Color(0xFF16181F), Color(0xFF0B0C10))))
            .navigationBarsPadding(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 6.dp)) {
            val rows = if (state.symbols) Symbols else Letters
            KeyRow(NumberRow, 40.dp) { key, at -> press(at); actions.commit(key.label); typedChar(key.label) }
            rows.forEach { row ->
                KeyRow(row, 50.dp, state, material, textFamily, onBack = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    actions.backspace()
                    if (typed.isNotEmpty()) typed.setLength(typed.length - 1)
                }) { key, at ->
                    press(at)
                    when (key.kind) {
                        Kind.SHIFT -> {
                            val now = System.currentTimeMillis()
                            state.shift = when {
                                state.shift == ShiftState.LOCK -> ShiftState.OFF
                                now - lastShiftTap < 320L -> ShiftState.LOCK
                                state.shift == ShiftState.ONCE -> ShiftState.OFF
                                else -> ShiftState.ONCE
                            }
                            lastShiftTap = now
                        }
                        else -> {
                            val text = if (state.shift != ShiftState.OFF && !state.symbols) key.label.uppercase() else key.label
                            actions.commit(text)
                            typedChar(text)
                            if (state.shift == ShiftState.ONCE) state.shift = ShiftState.OFF
                            if (text in listOf("!", "?", ";", ":")) wordEnded()
                        }
                    }
                }
            }
            BottomRow(
                state = state,
                material = material,
                textFamily = textFamily,
                buddy = buddy,
                onMode = { at -> press(at); state.symbols = !state.symbols },
                onChar = { text, at -> press(at); actions.commit(text); typedChar(text); wordEnded() },
                onSpace = { at ->
                    press(at)
                    actions.commit(" ")
                    typedChar(" ")
                    wordEnded()
                },
                onCursor = { steps -> actions.moveCursor(steps) },
                onPick = { actions.pickKeyboard() },
                onEnter = { at -> press(at); actions.enter(); wordEnded(); typed.setLength(0) },
            )
        }
        // A sheen that runs across all the keys every few seconds.
        Canvas(Modifier.matchParentSize()) {
            val t = time.value
            val q = (t % 7f) / 7f
            if (q > 0.35f) return@Canvas
            val x = (q / 0.35f * 1.6f - 0.3f) * size.width
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    start = Offset(x - 90.dp.toPx(), 0f),
                    end = Offset(x + 90.dp.toPx(), size.height),
                ),
            )
        }
        TouchFxLayer(fx, Modifier.matchParentSize())
    }
}

/** The buddy who lives on the space bar. */
@Stable
private class SpaceBuddy {
    var hops by mutableIntStateOf(0)
    var lookAt by mutableFloatStateOf(0f)
    var happyUntil by mutableLongStateOf(0L)

    /** Where the buddy sits, in keyboard coordinates, for bursts it sets off. */
    var x = 0f
    var y = 0f
}

@Composable
private fun KeyRow(
    keys: List<Key>,
    height: Dp,
    state: KeyboardState? = null,
    material: ChromeMaterial? = null,
    textFamily: androidx.compose.ui.text.font.FontFamily? = null,
    onBack: () -> Unit = {},
    onKey: (Key, Offset) -> Unit,
) {
    val m = material ?: LocalIconLook.current.material ?: Materials.LiquidChrome
    val family = textFamily ?: LocalTextFamily.current
    Row(Modifier.fillMaxWidth().height(height + 6.dp)) {
        keys.forEach { key ->
            if (key.kind == Kind.GAP) {
                Spacer(Modifier.weight(key.weight))
            } else {
                val label = when (key.kind) {
                    Kind.SHIFT -> if (state?.shift == ShiftState.LOCK) "⇪" else "⇧"
                    Kind.BACK -> "⌫"
                    else -> if (state != null && state.shift != ShiftState.OFF && !state.symbols) key.label.uppercase() else key.label
                }
                val lit = key.kind == Kind.SHIFT && state?.shift != ShiftState.OFF
                KeyCap(
                    label = label,
                    material = m,
                    family = family,
                    small = height < 45.dp,
                    lit = lit,
                    modifier = Modifier.weight(key.weight).fillMaxSize(),
                    repeat = key.kind == Kind.BACK,
                    onRepeat = onBack,
                    shift = if (key.kind == Kind.SHIFT) state?.shift ?: ShiftState.OFF else null,
                    description = when (key.kind) {
                        Kind.SHIFT -> "Shift"
                        Kind.BACK -> "Delete"
                        else -> label
                    },
                ) { at -> if (key.kind != Kind.BACK) onKey(key, at) }
            }
        }
    }
}

@Composable
private fun BottomRow(
    state: KeyboardState,
    material: ChromeMaterial,
    textFamily: androidx.compose.ui.text.font.FontFamily?,
    buddy: SpaceBuddy,
    onMode: (Offset) -> Unit,
    onChar: (String, Offset) -> Unit,
    onSpace: (Offset) -> Unit,
    onCursor: (Int) -> Unit,
    onPick: () -> Unit,
    onEnter: (Offset) -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(56.dp)) {
        KeyCap(if (state.symbols) "ABC" else "?123", material, textFamily, small = true, modifier = Modifier.weight(1.5f).fillMaxSize(), onTap = onMode)
        KeyCap(",", material, textFamily, modifier = Modifier.weight(1f).fillMaxSize()) { onChar(",", it) }
        SpaceBar(state, material, buddy, Modifier.weight(5f).fillMaxSize(), onSpace, onCursor, onPick)
        KeyCap(".", material, textFamily, modifier = Modifier.weight(1f).fillMaxSize()) { onChar(".", it) }
        KeyCap(
            state.enterLabel, material, textFamily, small = state.enterLabel.length > 1, lit = true,
            modifier = Modifier.weight(1.5f).fillMaxSize(), description = "Enter", onTap = onEnter,
        )
    }
}

/**
 * One chrome key cap: a dark tile with metal letters and a thin rim. It sinks and glows
 * while pressed. With [repeat], it fires on press and keeps firing while held.
 */
@Composable
private fun KeyCap(
    label: String,
    material: ChromeMaterial,
    family: androidx.compose.ui.text.font.FontFamily?,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    lit: Boolean = false,
    repeat: Boolean = false,
    onRepeat: () -> Unit = {},
    description: String = label,
    shift: ShiftState? = null,
    onTap: (Offset) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()
    // The same cap can show another key after a layout switch, so always call the latest.
    val tap by rememberUpdatedState(onTap)
    val again by rememberUpdatedState(onRepeat)
    val textBrush = remember(material) {
        if (material.ramp.size >= 2) Brush.verticalGradient(*material.ramp.toTypedArray()) else Brush.verticalGradient(listOf(Color.White, Color.Gray))
    }
    Box(
        modifier
            .padding(horizontal = 2.5.dp, vertical = 3.dp)
            .semantics { contentDescription = description }
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .graphicsLayer {
                val s = if (pressed) 0.92f else 1f
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val corner = CornerRadius(9.dp.toPx())
                drawRoundRect(Color.Black.copy(alpha = 0.45f), topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = corner)
                drawRoundRect(Brush.verticalGradient(listOf(material.tileTop, material.tileBottom)), cornerRadius = corner)
                if (pressed || lit) {
                    drawRoundRect((material.rim ?: material.light).copy(alpha = if (pressed) 0.35f else 0.14f), cornerRadius = corner)
                }
                drawRoundRect(
                    Brush.verticalGradient(listOf(material.light.copy(alpha = 0.55f), material.dark.copy(alpha = 0.25f))),
                    cornerRadius = corner,
                    style = Stroke(1.dp.toPx()),
                )
            }
            .pointerInput(repeat) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    pressed = true
                    var job: Job? = null
                    if (repeat) {
                        again()
                        job = scope.launch {
                            delay(420)
                            while (true) {
                                again()
                                delay(55)
                            }
                        }
                    }
                    val up = waitForUpOrCancellation()
                    job?.cancel()
                    pressed = false
                    if (up != null) {
                        up.consume()
                        tap(center)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (shift != null) {
            // Drawn rather than typed: not every font has the shift arrows.
            Canvas(Modifier.size(20.dp)) { drawShiftArrow(textBrush, shift) }
        } else {
            BasicText(
                label,
                style = TextStyle(
                    brush = textBrush,
                    fontSize = if (small) 14.sp else 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = family,
                ),
            )
        }
    }
}

/** An upward arrow: outlined when off, filled for one capital, filled and underlined for caps lock. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShiftArrow(brush: Brush, shift: ShiftState) {
    val w = size.width
    val h = size.height
    val arrow = androidx.compose.ui.graphics.Path().apply {
        moveTo(w * 0.5f, h * 0.08f)
        lineTo(w * 0.92f, h * 0.5f)
        lineTo(w * 0.68f, h * 0.5f)
        lineTo(w * 0.68f, h * 0.76f)
        lineTo(w * 0.32f, h * 0.76f)
        lineTo(w * 0.32f, h * 0.5f)
        lineTo(w * 0.08f, h * 0.5f)
        close()
    }
    if (shift == ShiftState.OFF) {
        drawPath(arrow, brush, style = Stroke(w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    } else {
        drawPath(arrow, brush)
    }
    if (shift == ShiftState.LOCK) {
        drawRect(brush, topLeft = Offset(w * 0.32f, h * 0.86f), size = Size(w * 0.36f, h * 0.1f))
    }
}

/**
 * The space bar, home of the buddy. Tap for a space, drag to move the cursor a letter per
 * notch, hold still to pick another keyboard.
 */
@Composable
private fun SpaceBar(
    state: KeyboardState,
    material: ChromeMaterial,
    buddy: SpaceBuddy,
    modifier: Modifier,
    onSpace: (Offset) -> Unit,
    onCursor: (Int) -> Unit,
    onPick: () -> Unit,
) {
    val time = LocalAnimTime.current
    val buddyInset = with(LocalDensity.current) { 22.dp.toPx() }
    var pressed by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val hop = remember { Animatable(0f) }
    val space by rememberUpdatedState(onSpace)
    val cursor by rememberUpdatedState(onCursor)
    val pick by rememberUpdatedState(onPick)
    LaunchedEffect(buddy.hops) {
        if (buddy.hops == 0) return@LaunchedEffect
        hop.snapTo(0f)
        hop.animateTo(1f, tween(260))
    }
    val showBuddy = state.settings.buddy
    Box(
        modifier
            .padding(horizontal = 2.5.dp, vertical = 3.dp)
            .semantics { contentDescription = "Space" }
            .onGloballyPositioned {
                bounds = it.boundsInRoot()
                buddy.x = bounds.left + buddyInset
                buddy.y = bounds.top
            }
            .graphicsLayer { if (pressed) { scaleX = 0.97f; scaleY = 0.95f } }
            .drawBehind {
                val corner = CornerRadius(9.dp.toPx())
                drawRoundRect(Color.Black.copy(alpha = 0.45f), topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = corner)
                drawRoundRect(Brush.verticalGradient(listOf(material.tileTop, material.tileBottom)), cornerRadius = corner)
                drawRoundRect(
                    Brush.verticalGradient(listOf(material.light.copy(alpha = 0.55f), material.dark.copy(alpha = 0.25f))),
                    cornerRadius = corner,
                    style = Stroke(1.dp.toPx()),
                )
                // A little brushed groove down the middle.
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, material.light.copy(alpha = 0.35f), Color.Transparent)),
                    Offset(size.width * 0.3f, size.height * 0.68f),
                    Offset(size.width * 0.9f, size.height * 0.68f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (!showBuddy) return@drawBehind
                val t = time.value
                val d = density
                val r = 11f * d
                val h = hop.value
                val lift = sin(h * PI.toFloat()) * 10f * d
                val squash = if (h < 0.15f || h > 0.92f) 0.08f else 0f
                val c = Offset(22f * d, size.height * 0.62f - lift)
                val rx = r * (1f + squash)
                val ry = r * (0.86f - squash) * (1f + 0.025f * sin(t * 2.2f))
                drawOval(Color.Black.copy(alpha = 0.25f), topLeft = Offset(c.x - r, size.height * 0.62f + ry - 2f * d), size = Size(r * 2f, 4f * d))
                drawOval(
                    radialBrush(listOf(material.light, material.mid, material.dark), center = Offset(c.x - rx * 0.35f, c.y - ry * 0.5f), radius = rx * 1.7f),
                    topLeft = Offset(c.x - rx, c.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                )
                drawOval(Color.White.copy(alpha = 0.6f), topLeft = Offset(c.x - rx * 0.6f, c.y - ry * 0.78f), size = Size(rx * 0.45f, ry * 0.3f))
                val ink = Color(0xFF15161B)
                val happy = System.currentTimeMillis() < buddy.happyUntil
                val look = ((buddy.lookAt - (bounds.left + c.x)) / (bounds.width.coerceAtLeast(1f) * 2f)).coerceIn(-0.25f, 0.25f) * r
                for (side in listOf(-1f, 1f)) {
                    val ex = c.x + side * rx * 0.38f + look
                    val ey = c.y - ry * 0.05f
                    if (happy) {
                        drawArc(
                            ink, 200f, 140f, false,
                            topLeft = Offset(ex - r * 0.16f, ey - r * 0.1f), size = Size(r * 0.32f, r * 0.28f),
                            style = Stroke(1.6f * d, cap = StrokeCap.Round),
                        )
                    } else {
                        val blink = if ((t % 4.3f) < 0.12f) 0.15f else 1f
                        drawOval(ink, topLeft = Offset(ex - r * 0.12f, ey - r * 0.17f * blink), size = Size(r * 0.24f, r * 0.34f * blink))
                    }
                }
                if (happy) {
                    drawOval(Color(0xFFFF7AB6).copy(alpha = 0.45f), topLeft = Offset(c.x - rx * 0.85f, c.y + ry * 0.1f), size = Size(r * 0.3f, r * 0.16f))
                    drawOval(Color(0xFFFF7AB6).copy(alpha = 0.45f), topLeft = Offset(c.x + rx * 0.55f, c.y + ry * 0.1f), size = Size(r * 0.3f, r * 0.16f))
                }
            }
            .pointerInput(Unit) {
                val notch = 14.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    // Released (0), moved (1), or still held after a moment (-1)?
                    var outcome = -1
                    withTimeoutOrNull(480L) {
                        while (outcome == -1) {
                            val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (c == null || !c.pressed) {
                                outcome = 0
                            } else if (abs(c.position.x - down.position.x) > viewConfiguration.touchSlop) {
                                outcome = 1
                            }
                        }
                    }
                    when (outcome) {
                        0 -> space(bounds.center)
                        1 -> {
                            var anchor = down.position.x
                            while (true) {
                                val e = awaitPointerEvent()
                                val c = e.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                c.consume()
                                val steps = ((c.position.x - anchor) / notch).toInt()
                                if (steps != 0) {
                                    cursor(steps)
                                    anchor += steps * notch
                                }
                            }
                        }
                        else -> {
                            pick()
                            waitForUpOrCancellation()
                        }
                    }
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            "Chrome Keys",
            style = TextStyle(color = material.label.copy(alpha = 0.4f), fontSize = 11.sp, letterSpacing = 1.sp, fontFamily = LocalTextFamily.current),
        )
    }
}
