package com.aether.launcher.ui.keyboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.TouchFx
import com.aether.launcher.system.Keyword
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.fx.ScreenOverlay
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.moteAmount
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.rememberAnimatedPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.aether.launcher.data.LauncherSettings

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

    /** Password fields: no keyword reactions, nothing remembered, nothing that shows which key you hit. */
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
 * Chrome Keys: a keyboard that wears your world. The same sky and overlay as the home screen
 * show through glassy key caps shaped like your icons, in your material, font, colors and tap
 * effect. Keys spring when pressed, a ripple runs out through the rest, and a bubble shows the
 * letter. Your buddy lives on it: it hops to every key you press, chomps the letters you
 * delete, stretches on shift, flips on enter, gets hyped when you type fast, wanders home to
 * the space bar when you stop and naps there after a while. Words like "love" or "congrats"
 * set it off (checked in memory as you type, never stored). In password fields there are no
 * bubbles, ripples, hops or reactions, and the buddy keeps its eyes shut.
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
    val time = LocalAnimTime.current
    val hour by produceState(currentHour()) {
        while (true) {
            delay(60_000)
            value = currentHour()
        }
    }
    val palette = rememberAnimatedPalette(paletteFor(settings.theme, hour))
    SideEffect {
        fx.style = if (settings.touchFx == TouchFx.NONE) TouchFx.RIPPLE else settings.touchFx
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = false
        fx.pack = ClickPack.NONE
        fx.energy = (look.energy * 0.6f).coerceAtLeast(0.3f)
    }
    val stage = remember { KeyStage() }
    val private by rememberUpdatedState(state.private)
    LaunchedEffect(stage) {
        while (true) {
            delay(250)
            stage.tick(time.value, private)
        }
    }
    val textFamily = LocalTextFamily.current
    val keyLook = remember(material, textFamily, settings.iconShape) {
        KeyLook(material, textFamily, keyCorner(settings.iconShape), settings.iconShape == IconShape.NONE, palette, stage, time)
    }
    val typed = remember { StringBuilder() }
    var lastShiftTap by remember { mutableLongStateOf(0L) }
    val screenHeight = with(density) { LocalContext.current.resources.displayMetrics.heightPixels.toDp() }

    fun accent() = palette.value.accent

    /** A key went down: the buddy hops onto it right away. */
    fun down(at: Offset) {
        if (state.private || !settings.buddy) return
        stage.hopTo(at + Offset(0f, 12f * density.density), time.value)
    }

    /** A key was tapped: a burst, a ripple, and the buddy reacts. Nothing shows in password fields. */
    fun press(at: Offset, hop: Hop = Hop.KEY) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val t = time.value
        stage.pressed(t)
        if (state.private) return
        fx.burst(stage.toLocal(at), accent(), 0.55f, poke = false)
        stage.waveAt = at
        stage.waveT = t
        if (settings.buddy) {
            when (hop) {
                Hop.KEY -> Unit
                Hop.HOME -> stage.hopHome(t)
                Hop.ENTER -> {
                    stage.hopTo(at + Offset(0f, 12f * density.density), t, big = true)
                    stage.spinT = t
                }
            }
        }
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
        val t = time.value
        val feet = stage.feet(t)
        if (!feet.x.isNaN()) fx.burst(stage.toLocal(feet) - Offset(0f, 14f * density.density), accent(), 1.6f, style = style, poke = false)
        stage.happyUntil = t + 1.8f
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

    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF16181F), Color(0xFF0B0C10))))
            .navigationBarsPadding(),
    ) {
        // The world behind the keys: the bottom of the same sky the home screen shows, as if the
        // keyboard were a window onto it. Dimmed so the letters stay easy to read.
        val sky = remember { SkyAssets() }
        Box(Modifier.matchParentSize().clipToBounds()) {
            Canvas(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Bottom, unbounded = true).height(screenHeight)) {
                val p = palette.value
                drawSky(sky, time.value, p, Offset.Zero, moteAmount(settings.motes, p))
                drawRect(Color.Black, alpha = 0.34f)
            }
        }
        ScreenOverlay(settings.screenFx, palette, material, front = null, modifier = Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 6.dp)) {
            val rows = if (state.symbols) Symbols else Letters
            KeyRow(NumberRow, 40.dp, keyLook, onDown = ::down) { key, at -> press(at); actions.commit(key.label); typedChar(key.label) }
            rows.forEach { row ->
                KeyRow(row, 50.dp, keyLook, state, onDown = ::down, onBack = { at ->
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    actions.backspace()
                    if (typed.isNotEmpty()) typed.setLength(typed.length - 1)
                    if (!state.private && settings.buddy) {
                        // The buddy hops over and eats the letter.
                        val t = time.value
                        stage.pressed(t)
                        stage.hopTo(at + Offset(0f, 12f * density.density), t)
                        stage.chomp(t)
                    }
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
                            stage.stretchT = time.value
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
                look = keyLook,
                onDown = ::down,
                onMode = { at -> press(at); state.symbols = !state.symbols },
                onChar = { text, at -> press(at); actions.commit(text); typedChar(text); wordEnded() },
                onSpace = { at ->
                    press(at, Hop.HOME)
                    actions.commit(" ")
                    typedChar(" ")
                    wordEnded()
                },
                onCursor = { steps -> actions.moveCursor(steps) },
                onPick = { actions.pickKeyboard() },
                onEnter = { at -> press(at, Hop.ENTER); actions.enter(); wordEnded(); typed.setLength(0) },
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
        // The buddy, its crumbs and the key bubble, over the keys.
        val measurer = rememberTextMeasurer()
        Canvas(
            Modifier.matchParentSize().onGloballyPositioned {
                val p = it.boundsInRoot().topLeft
                stage.originX = p.x
                stage.originY = p.y
            },
        ) {
            val t = time.value
            stage.d = this.density
            if (settings.buddy) drawKeyBuddy(stage, t, settings, material, palette.value.accent, state.private, state.shift == ShiftState.LOCK)
            if (!state.private && stage.previewOn && stage.preview.isNotEmpty()) {
                drawKeyBubble(stage, keyLook, measurer.measure(stage.preview, TextStyle(brush = keyLook.textBrush, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = textFamily)))
            }
        }
        TouchFxLayer(fx, Modifier.matchParentSize())
    }
}

private enum class Hop { KEY, HOME, ENTER }

/** How every key looks, worked out once for the whole keyboard. */
@Stable
private class KeyLook(
    val material: ChromeMaterial,
    val family: FontFamily?,
    val corner: Dp,
    /** "No tile" icons: barely-there glass keys. */
    val glass: Boolean,
    val palette: State<Palette>,
    val stage: KeyStage,
    val time: State<Float>,
) {
    val textBrush: Brush =
        if (material.ramp.size >= 2) Brush.verticalGradient(*material.ramp.toTypedArray()) else Brush.verticalGradient(listOf(Color.White, Color.Gray))
}

/** Key caps round off like your icons do. */
private fun keyCorner(shape: IconShape): Dp = when (shape) {
    IconShape.SHARP -> 3.dp
    IconShape.SOFT, IconShape.HEXAGON, IconShape.DIAMOND -> 6.dp
    IconShape.SQUIRCLE, IconShape.NONE -> 10.dp
    IconShape.CIRCLE, IconShape.PILL, IconShape.BLOB, IconShape.DROP, IconShape.HEART, IconShape.STAR, IconShape.PUMPKIN, IconShape.LANTERN -> 16.dp
}

/**
 * Where things are on the keyboard and what the buddy is doing. Positions are in root
 * coordinates; the overlay turns them into its own when it draws. Plain fields, because the
 * overlay redraws every frame and reads them there; [waveT] is state so the keys only follow
 * the clock while a ripple is running.
 */
@Stable
private class KeyStage {
    var d = 1f
    var originX = 0f
    var originY = 0f

    /** Home: where the buddy sits on the space bar, feet first. */
    var home = Offset.Unspecified

    // The ripple from the last press.
    var waveAt = Offset.Unspecified
    var waveT by mutableFloatStateOf(-10f)

    // The key bubble.
    var preview = ""
    var previewAt = Offset.Zero
    var previewOn = false

    // The buddy's hop: from, to, when and how high.
    private var placed = false
    private var from = Offset.Zero
    private var to = Offset.Zero
    var hopT = -10f
        private set
    var hopDur = 0.24f
        private set
    private var arc = 0f
    var walking = false
        private set
    var facing = 1f
        private set
    var lastPress = -100f
        private set
    var spinT = -10f
    var stretchT = -10f
    var chompT = -10f
        private set
    var happyUntil = -10f
    private val recent = FloatArray(10) { -100f }
    private var recentN = 0

    /** Crumbs from chomped letters: x, y, vx, vy, born. */
    val crumbs = ArrayList<FloatArray>()

    fun toLocal(root: Offset) = Offset(root.x - originX, root.y - originY)

    fun pressed(t: Float) {
        lastPress = t
        recent[recentN % recent.size] = t
        recentN++
    }

    /** Seconds since the last key; the shared clock wraps every few hours, so a jump back counts as long ago. */
    fun idle(t: Float): Float = (t - lastPress).let { if (it < 0f) 1000f else it }

    /** Four times a second: after five quiet seconds, the buddy strolls back to the space bar. */
    fun tick(t: Float, private: Boolean) {
        if (t < hopT) hopT = t - hopDur
        if (private) {
            if (placed && !atHome(t)) hopHome(t)
        } else if (idle(t) > 5f && !hopping(t) && !atHome(t)) {
            walkHome(t)
        }
    }

    /** Keys a second over the last second and a half. */
    fun typingSpeed(t: Float): Float = recent.count { t - it in 0f..1.5f } / 1.5f

    /** Where the buddy's feet are at [t], in root coordinates; unspecified before the space bar is laid out. */
    fun feet(t: Float): Offset {
        if (!placed) return home
        val k = if (t < hopT) 1f else ((t - hopT) / hopDur).coerceIn(0f, 1f)
        val e = if (walking) k else k * k * (3f - 2f * k)
        return Offset(from.x + (to.x - from.x) * e, from.y + (to.y - from.y) * e - sin(k * PI.toFloat()) * arc)
    }

    fun hopping(t: Float) = placed && t in hopT..(hopT + hopDur)

    /** How high off the ground the buddy is mid-hop, for its shadow. */
    fun lift(t: Float): Float {
        if (!hopping(t)) return 0f
        return sin((t - hopT) / hopDur * PI.toFloat()) * arc
    }

    fun atHome(t: Float): Boolean {
        if (!home.isSpecified) return true
        val f = feet(t)
        return abs(f.x - home.x) < 1f && abs(f.y - home.y) < 1f
    }

    fun hopTo(target: Offset, t: Float, big: Boolean = false) {
        val now = feet(t)
        if (!now.isSpecified) return
        from = now
        to = target
        val dist = (target - now).getDistance()
        hopDur = when {
            big -> 0.55f
            typingSpeed(t) > 4f -> 0.14f
            else -> 0.24f
        }
        arc = if (big) 70f * d else (14f * d + dist * 0.12f).coerceAtMost(40f * d)
        walking = false
        hopT = t
        placed = true
        if (abs(target.x - now.x) > 1f) facing = if (target.x > now.x) 1f else -1f
    }

    fun hopHome(t: Float) {
        if (home.isSpecified) hopTo(home, t)
    }

    /** Strolls back to the space bar, with a little hop down between rows. */
    fun walkHome(t: Float) {
        val now = feet(t)
        if (!now.isSpecified || !home.isSpecified) return
        from = now
        to = home
        hopDur = ((abs(home.x - now.x) + abs(home.y - now.y)) / (70f * d)).coerceIn(0.3f, 3f)
        arc = if (abs(home.y - now.y) > 4f * d) 16f * d else 0f
        walking = true
        hopT = t
        placed = true
        facing = if (home.x < now.x) -1f else 1f
    }

    fun chomp(t: Float) {
        chompT = t
        val f = feet(t)
        if (!f.isSpecified) return
        repeat(6) { i ->
            val a = -PI.toFloat() / 2f + (i - 2.5f) * 0.45f
            crumbs += floatArrayOf(f.x, f.y - 12f * d, cos(a) * 70f * d, sin(a) * 90f * d, t)
        }
        if (crumbs.size > 60) crumbs.subList(0, crumbs.size - 60).clear()
    }
}

/** The buddy on the keys, with its crumbs and its hype sparkles. */
private fun DrawScope.drawKeyBuddy(
    stage: KeyStage,
    t: Float,
    settings: LauncherSettings,
    material: ChromeMaterial,
    accent: Color,
    private: Boolean,
    capsLock: Boolean,
) {
    // A nap after twenty quiet seconds at home, or right away in a password field.
    val idle = stage.idle(t)
    val feetRoot = stage.feet(t)
    if (!feetRoot.isSpecified) return
    val f = stage.toLocal(feetRoot)
    val d = density
    val hopping = stage.hopping(t)
    val napping = private || (idle > 20f && stage.atHome(t))
    val sinceLand = t - (stage.hopT + stage.hopDur)
    val land = if (!hopping && !stage.walking && sinceLand in 0f..0.14f) 1f - sinceLand / 0.14f else 0f
    val chomp = (t - stage.chompT).let { if (it in 0f..0.3f) sin(it / 0.3f * PI.toFloat() * 2f).let { s -> abs(s) } else 0f }
    val stretch = (t - stage.stretchT).let { if (it in 0f..0.45f) sin(it / 0.45f * PI.toFloat()) * 0.35f else 0f } + if (capsLock) 0.12f else 0f
    val sx = 1f + land * 0.25f + chomp * 0.18f - stretch * 0.25f
    val sy = 1f - land * 0.22f - chomp * 0.14f + stretch
    val spinK = (t - stage.spinT) / 0.55f
    val spin = if (spinK in 0f..1f) spinK * 360f else 0f
    val hype = !private && stage.typingSpeed(t) > 5f
    val happy = !napping && (t < stage.happyUntil || hype)

    // Its shadow stays on the keys and shrinks as it jumps.
    val lift = stage.lift(t)
    val shadow = (1f - lift / (80f * d)).coerceIn(0.3f, 1f)
    drawOval(
        Color.Black.copy(alpha = 0.3f * shadow),
        topLeft = Offset(f.x - 11f * d * shadow, f.y + lift - 2f * d),
        size = Size(22f * d * shadow, 4.5f * d * shadow),
    )
    withTransform({
        scale(sx, sy, pivot = f)
        rotate(spin, pivot = f - Offset(0f, 14f * d))
    }) {
        drawBuddyAt(
            settings.buddySpecies, settings.buddyArt, material, f.x, f.y, t, accent,
            scale = 0.56f, walking = hopping && stage.walking, facing = stage.facing, napping = napping, happy = if (happy) 1f else 0f,
        )
    }

    // Crumbs fly off what it chomped and fall away.
    val it = stage.crumbs.iterator()
    while (it.hasNext()) {
        val c = it.next()
        val age = t - c[4]
        if (age !in 0f..0.7f) {
            it.remove()
            continue
        }
        val at = stage.toLocal(Offset(c[0] + c[2] * age, c[1] + c[3] * age + 260f * d * age * age))
        drawCircle(lerp(accent, Color.White, 0.4f), radius = 1.8f * d, center = at, alpha = 1f - age / 0.7f)
    }

    // Typing fast: little glints spin around it.
    if (hype) for (i in 0 until 3) {
        val a = t * 5f + i * 2.1f
        val c = f + Offset(cos(a) * 18f * d, -14f * d + sin(a) * 10f * d)
        val s = (2.5f + 1.5f * sin(t * 12f + i)) * d
        drawLine(Color.White, c - Offset(s, 0f), c + Offset(s, 0f), strokeWidth = 1.2f * d, cap = StrokeCap.Round)
        drawLine(Color.White, c - Offset(0f, s), c + Offset(0f, s), strokeWidth = 1.2f * d, cap = StrokeCap.Round)
    }
}

/** The bubble over a held key that shows its letter big. */
private fun DrawScope.drawKeyBubble(stage: KeyStage, look: KeyLook, text: androidx.compose.ui.text.TextLayoutResult) {
    val d = density
    val c = stage.toLocal(stage.previewAt)
    val w = 48f * d
    val h = 56f * d
    val left = (c.x - w / 2f).coerceIn(2f * d, (size.width - w - 2f * d).coerceAtLeast(2f * d))
    val top = (c.y - 24f * d - h).coerceAtLeast(2f * d)
    val corner = CornerRadius(look.corner.toPx().coerceAtMost(w / 2f))
    val m = look.material
    val accent = look.palette.value.accent
    drawRoundRect(Color.Black.copy(alpha = 0.45f), topLeft = Offset(left, top + 3f * d), size = Size(w, h), cornerRadius = corner)
    drawRoundRect(Brush.verticalGradient(listOf(m.tileTop, m.tileBottom), startY = top, endY = top + h), topLeft = Offset(left, top), size = Size(w, h), cornerRadius = corner)
    drawRoundRect(accent.copy(alpha = 0.18f), topLeft = Offset(left, top), size = Size(w, h), cornerRadius = corner)
    drawRoundRect(lerp(m.light, accent, 0.5f), topLeft = Offset(left, top), size = Size(w, h), cornerRadius = corner, style = Stroke(1.5f * d))
    drawText(text, topLeft = Offset(left + (w - text.size.width) / 2f, top + (h - text.size.height) / 2f))
}

@Composable
private fun KeyRow(
    keys: List<Key>,
    height: Dp,
    look: KeyLook,
    state: KeyboardState? = null,
    onDown: (Offset) -> Unit = {},
    onBack: (Offset) -> Unit = {},
    onKey: (Key, Offset) -> Unit,
) {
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
                    look = look,
                    small = height < 45.dp,
                    lit = lit,
                    modifier = Modifier.weight(key.weight).fillMaxSize(),
                    repeat = key.kind == Kind.BACK,
                    onRepeat = onBack,
                    shift = if (key.kind == Kind.SHIFT) state?.shift ?: ShiftState.OFF else null,
                    preview = key.kind == Kind.CHAR && state?.private != true,
                    onDown = if (key.kind == Kind.CHAR) onDown else null,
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
    look: KeyLook,
    onDown: (Offset) -> Unit,
    onMode: (Offset) -> Unit,
    onChar: (String, Offset) -> Unit,
    onSpace: (Offset) -> Unit,
    onCursor: (Int) -> Unit,
    onPick: () -> Unit,
    onEnter: (Offset) -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(56.dp)) {
        KeyCap(if (state.symbols) "ABC" else "?123", look, small = true, modifier = Modifier.weight(1.5f).fillMaxSize(), onTap = onMode)
        KeyCap(",", look, modifier = Modifier.weight(1f).fillMaxSize(), preview = !state.private, onDown = onDown) { onChar(",", it) }
        SpaceBar(look, Modifier.weight(5f).fillMaxSize(), onSpace, onCursor, onPick)
        KeyCap(".", look, modifier = Modifier.weight(1f).fillMaxSize(), preview = !state.private, onDown = onDown) { onChar(".", it) }
        KeyCap(
            state.enterLabel, look, small = state.enterLabel.length > 1, lit = true,
            modifier = Modifier.weight(1.5f).fillMaxSize(), description = "Enter", onTap = onEnter,
        )
    }
}

/** A key cap's tile: see-through so the world shows, rimmed in the material and the world's accent. */
private fun DrawScope.drawCap(look: KeyLook, lit: Boolean, pressed: Boolean) {
    val m = look.material
    val accent = look.palette.value.accent
    val corner = CornerRadius(look.corner.toPx().coerceAtMost(size.minDimension / 2f))
    val tile = if (look.glass) 0.25f else 0.8f
    drawRoundRect(Color.Black.copy(alpha = 0.4f * tile), topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = corner)
    drawRoundRect(Brush.verticalGradient(listOf(m.tileTop.copy(alpha = tile), m.tileBottom.copy(alpha = tile))), cornerRadius = corner)
    if (pressed || lit) drawRoundRect(lerp(m.rim ?: m.light, accent, 0.5f).copy(alpha = if (pressed) 0.38f else 0.16f), cornerRadius = corner)
    drawRoundRect(
        Brush.verticalGradient(listOf(lerp(m.light, accent, 0.35f).copy(alpha = 0.6f), m.dark.copy(alpha = 0.25f))),
        cornerRadius = corner,
        style = Stroke(1.dp.toPx()),
    )
}

/** How far the last press's ripple lifts a key whose center is at [center], 0 to 1. */
private fun KeyLook.bump(center: Offset, density: Float): Float {
    val age = time.value - stage.waveT
    if (age !in 0f..0.6f || !stage.waveAt.isSpecified || !center.isSpecified) return 0f
    val dist = (center - stage.waveAt).getDistance()
    if (dist < 2f) return 0f
    val g = (dist - age * 900f * density) / (36f * density)
    return exp(-g * g) * (1f - age / 0.6f)
}

/**
 * One key cap. It springs down when pressed and bounces back, lifts as a ripple passes, and
 * with [preview] shows its letter in a bubble while held. With [repeat], it fires on press
 * and keeps firing while held.
 */
@Composable
private fun KeyCap(
    label: String,
    look: KeyLook,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    lit: Boolean = false,
    repeat: Boolean = false,
    onRepeat: (Offset) -> Unit = {},
    description: String = label,
    shift: ShiftState? = null,
    preview: Boolean = false,
    onDown: ((Offset) -> Unit)? = null,
    onTap: (Offset) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var center by remember { mutableStateOf(Offset.Unspecified) }
    val scope = rememberCoroutineScope()
    // The same cap can show another key after a layout switch, so always call the latest.
    val tap by rememberUpdatedState(onTap)
    val again by rememberUpdatedState(onRepeat)
    val shown by rememberUpdatedState(label)
    val landed by rememberUpdatedState(onDown)
    val sink by animateFloatAsState(if (pressed) 0.86f else 1f, spring(dampingRatio = 0.38f, stiffness = 1100f), label = "key")
    Box(
        modifier
            .padding(horizontal = 2.5.dp, vertical = 3.dp)
            .semantics { contentDescription = description }
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .graphicsLayer {
                // Only follows the clock while a ripple is running (waveT is state).
                val lift = look.bump(center, density)
                val s = sink * (1f + 0.06f * lift)
                scaleX = s
                scaleY = s
                translationY = -lift * 4.dp.toPx()
            }
            .drawBehind { drawCap(look, lit, pressed) }
            .pointerInput(repeat) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    pressed = true
                    if (preview) {
                        look.stage.preview = shown
                        look.stage.previewAt = center
                        look.stage.previewOn = true
                    }
                    landed?.invoke(center)
                    var job: Job? = null
                    if (repeat) {
                        again(center)
                        job = scope.launch {
                            delay(420)
                            while (true) {
                                again(center)
                                delay(55)
                            }
                        }
                    }
                    val up = waitForUpOrCancellation()
                    job?.cancel()
                    pressed = false
                    if (preview && look.stage.previewAt == center) look.stage.previewOn = false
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
            Canvas(Modifier.size(20.dp)) { drawShiftArrow(look.textBrush, shift) }
        } else {
            BasicText(
                label,
                style = TextStyle(
                    brush = look.textBrush,
                    fontSize = if (small) 14.sp else 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = look.family,
                ),
            )
        }
    }
}

/** An upward arrow: outlined when off, filled for one capital, filled and underlined for caps lock. */
private fun DrawScope.drawShiftArrow(brush: Brush, shift: ShiftState) {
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
 * The space bar, the buddy's home. Tap for a space, drag to move the cursor a letter per
 * notch, hold still to pick another keyboard.
 */
@Composable
private fun SpaceBar(
    look: KeyLook,
    modifier: Modifier,
    onSpace: (Offset) -> Unit,
    onCursor: (Int) -> Unit,
    onPick: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val space by rememberUpdatedState(onSpace)
    val cursor by rememberUpdatedState(onCursor)
    val pick by rememberUpdatedState(onPick)
    val sink by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.4f, stiffness = 900f), label = "space")
    val homeInset = with(LocalDensity.current) { 28.dp.toPx() }
    val homeLift = with(LocalDensity.current) { 9.dp.toPx() }
    Box(
        modifier
            .padding(horizontal = 2.5.dp, vertical = 3.dp)
            .semantics { contentDescription = "Space" }
            .onGloballyPositioned {
                bounds = it.boundsInRoot()
                look.stage.home = Offset(bounds.left + homeInset, bounds.bottom - homeLift)
            }
            .graphicsLayer {
                scaleX = sink
                scaleY = 1f - (1f - sink) * 1.6f
            }
            .drawBehind {
                drawCap(look, lit = false, pressed = pressed)
                // A little brushed groove down the middle.
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, look.material.light.copy(alpha = 0.35f), Color.Transparent)),
                    Offset(size.width * 0.3f, size.height * 0.68f),
                    Offset(size.width * 0.9f, size.height * 0.68f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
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
            style = TextStyle(color = look.material.label.copy(alpha = 0.45f), fontSize = 11.sp, letterSpacing = 1.sp, fontFamily = look.family),
        )
    }
}
