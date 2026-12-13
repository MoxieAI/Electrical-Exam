package com.aether.launcher.ui.keyboard

import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.KeyBackdrop
import com.aether.launcher.data.KeyColors
import com.aether.launcher.data.KeyCustom
import com.aether.launcher.data.KeyHand
import com.aether.launcher.data.KeyMotion
import com.aether.launcher.data.KeyShape
import com.aether.launcher.data.KeySound
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.motionFor
import com.aether.launcher.system.KeyPhoto
import com.aether.launcher.system.Keyword
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.fx.ScreenOverlay
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.TouchFxLayer
import com.aether.launcher.ui.fx.TouchFxState
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.moteAmount
import com.aether.launcher.ui.fx.swipeRibbon
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.easeOutBack
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.materialFor
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.rememberAnimatedPalette
import com.aether.launcher.ui.theme.textFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Chrome Keys: a keyboard that wears your world, and types well.
 *
 * Every touch lands on a key: the whole keyboard is one surface and each key owns the space
 * around it, so taps between keys, at the edges or sliding a little still count. A key types
 * when the finger lifts, or as soon as the next finger lands (rolling fast typists' keys).
 * Slide across the letters to glide a whole word; the trail is your swipe trail (or the one
 * you pick for the keyboard). Hold a key for accents and numbers, drag on the space bar to move
 * the cursor, hold it to switch keyboards, hold delete to keep deleting.
 *
 * The strip above shows suggestions as you type and fixes misspelled words for you (see
 * [Typing]); with no word going it has the keyboard's settings, letter styles and the switcher.
 *
 * Your buddy lives on it: it hops to the keys you press, chomps what you delete, chases your
 * glides, stretches on shift, flips on enter, gets hyped when you type fast and naps on the
 * space bar when you stop. Words like "love" or "congrats" set it off (checked as you type,
 * never stored). In password fields nothing shows which key you hit and the buddy sleeps.
 *
 * Like the phone keyboard, everything grows and shrinks with the screen (see [screenFit]): on a
 * phone set to a smaller display size the keys get bigger, so they're the same share of the screen.
 */
@Composable
fun ChromeKeyboard(
    state: KeyboardState,
    typing: Typing,
    modifier: Modifier = Modifier,
    onKeys: (KeyboardSettings) -> Unit = {},
) {
    val base = LocalDensity.current
    val metrics = LocalResources.current.displayMetrics
    val fit = screenFit(metrics.widthPixels / metrics.density, metrics.heightPixels / metrics.density)
    CompositionLocalProvider(LocalDensity provides Density(base.density * fit, base.fontScale)) {
        FittedKeyboard(state, typing, modifier, onKeys)
    }
}

@Composable
private fun FittedKeyboard(
    state: KeyboardState,
    typing: Typing,
    modifier: Modifier,
    onKeys: (KeyboardSettings) -> Unit,
) {
    val look = LocalIconLook.current
    val density = LocalDensity.current
    val d = density.density
    val view = LocalView.current
    val kb = state.keys
    val home = state.settings
    // A world the keyboard wears instead of home's: its keys, sky, overlay, font and taps. Your buddy stays yours.
    val settings = remember(home, kb.world) {
        kb.world?.applyTo(home)?.copy(buddySpecies = home.buddySpecies, buddyArt = home.buddyArt) ?: home
    }
    val material = remember(kb.world, settings.material, look.material) {
        (if (kb.world != null) materialFor(settings.material) else look.material) ?: Materials.LiquidChrome
    }
    val time = LocalAnimTime.current
    val hour by produceState(currentHour()) {
        while (true) {
            delay(60_000)
            value = currentHour()
        }
    }
    val palette = rememberAnimatedPalette(paletteFor(settings.theme, hour))
    val fx = remember { TouchFxState(d) }
    // What bursts on a key: the keyboard's own pick, or your tap effect (a ripple when that's off).
    val keyBurst = kb.keyEffect ?: settings.touchFx.takeIf { it != TouchFx.NONE } ?: TouchFx.RIPPLE
    SideEffect {
        fx.style = if (keyBurst == TouchFx.NONE) TouchFx.RIPPLE else keyBurst
        fx.metal = Triple(material.light, material.mid, material.dark)
        fx.crits = false
        fx.pack = ClickPack.NONE
        fx.energy = (look.energy * 0.6f).coerceAtLeast(0.3f)
        fx.trailFx = glideTrail(kb, settings)
        // A glide's trail stays for the whole word, so you see the shape you drew.
        fx.linger = 2.4f
    }
    val stage = remember { KeyStage() }
    val private by rememberUpdatedState(state.private)
    LaunchedEffect(stage) {
        while (true) {
            delay(250)
            stage.tick(time.value, private)
        }
    }
    val launcherFamily = LocalTextFamily.current
    val context = LocalContext.current
    val family = remember(kb.font, kb.world, launcherFamily, settings.textFont, settings.textFace) {
        kb.font?.let { textFamily(it) } ?: if (kb.world != null) textFamily(settings.textFont, settings.textFace, context.filesDir) else launcherFamily
    }
    val backLight = backdropIsLight(kb)
    val skin = remember(material, kb.colors, kb.custom, kb.shape, settings.iconShape, family, palette, backLight) {
        KeySkin(material, kb.colors, kb.shape, settings.iconShape, family, palette, kb.custom, backLight)
    }
    val visuals = remember { KeyVisuals() }
    val scope = rememberCoroutineScope()
    val sounds = rememberKeySounds(kb.sound, kb.soundPack)
    val handler = remember { KeyHandler(visuals, stage, fx) }
    // How the keys move: your pick, the look's, or the one that suits your world's icons. Still when the phone's animations are off.
    val calm = remember(context) { reducedMotion(context) }
    val motion = if (calm) KeyMotion.STILL else kb.motion ?: motionFor(settings.iconMotion)
    val living = kb.living && !calm
    LaunchedEffect(state.opened) {
        if (state.opened > 0 && !calm) {
            visuals.openT = time.value
            visuals.tick++
        }
    }
    val recent = remember { StringBuilder() }
    SideEffect {
        // An emoji for the word you're typing; the emoji are read the first time it's asked.
        typing.emojiFor = { w -> EmojiBook.forWord(EmojiBook.get(context), w) }
        typing.onWord = { w ->
            recent.append(w).append(' ')
            if (recent.length > 48) recent.delete(0, recent.length - 48)
            react(Keyword.find(recent.toString().takeLast(24)), stage, fx, time.value, palette.value.accent, d, kb.buddy)
        }
    }
    DisposableEffect(handler) { onDispose { handler.reset() } }
    LaunchedEffect(state.fixes) {
        if (state.fixes > 0) stage.happyUntil = time.value + 1.2f
    }

    val numberRow = kb.numberRow
    val rowDefs = remember(state.page, numberRow, state.mode) { Board.rows(state.page, numberRow, state.mode) }
    // Every page is as tall as the letters, so the keyboard never jumps when you switch.
    val letterRows = (if (numberRow) listOf(NUMBER_ROW) else emptyList()) + List(3) { LETTER_ROW } + SPACE_ROW
    val base = if (rowDefs.size == letterRows.size) letterRows else List(rowDefs.size) { letterRows.sum() / rowDefs.size }
    // Your size: the phone keyboard's at Normal, and never more than the screen can spare sideways.
    // The screen in the keyboard's own (fitted) dp.
    val metrics = LocalResources.current.displayMetrics
    val screenWidth = metrics.widthPixels / d
    val screenHeight = metrics.heightPixels / d
    val strip = if (screenWidth > screenHeight) STRIP_SIDEWAYS else STRIP
    val scale = keyScale(kb.height, screenWidth, screenHeight, base.sum() + PAD_TOP + PAD_BOTTOM, strip)
    val heights = base.map { it.dp * scale }
    // Searching, the strip doubles: the search on top, what it finds under it.
    val stripH = (if (state.search != null) strip * 2f else strip).dp
    val padTop = PAD_TOP.dp
    val keysH = heights.fold(0.dp) { a, b -> a + b } + padTop + PAD_BOTTOM.dp
    // Emoji, GIFs, stickers and emoticons stand taller than the keys, like the phone keyboard's.
    val lift = if (state.panel in TABS && state.search == null) panelLift((stripH + keysH).value, screenWidth, screenHeight, scale).dp else 0.dp
    val upper = state.shift != ShiftState.OFF && !state.symbols
    SideEffect { visuals.caseIs(upper, time.value) }

    // What's behind the keys reaches down under the phone's navigation bar, so the keyboard sits flush at the bottom.
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF16181F), Color(0xFF0B0C10)))),
    ) {
        Backdrop(kb, settings, palette, material, screenHeight.dp, time)
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(stripH + keysH + lift)) {
                val width = constraints.maxWidth.toFloat()
                val stripPx = with(density) { stripH.toPx() }
                // One-handed: the keys squeeze to one side, with buttons on the other.
                val boardW = if (kb.hand == KeyHand.BOTH) width else (width * ONE_HAND).toInt().toFloat()
                val boardLeft = if (kb.hand == KeyHand.RIGHT) width - boardW else 0f
                val board = remember(width, boardW, boardLeft, rowDefs, scale, d, stripPx) {
                    Board.build(
                        rowDefs.zip(heights.map { with(density) { it.toPx() } }),
                        width = boardW,
                        top = stripPx + with(density) { padTop.toPx() },
                        pad = KEY_PAD * d,
                        insetX = KEY_GAP_X * d,
                        insetY = KEY_GAP_Y * scale.coerceAtMost(1f) * d,
                        left = boardLeft,
                    )
                }
                SideEffect {
                    handler.typing = typing
                    handler.state = state
                    handler.view = view
                    handler.scope = scope
                    handler.time = time
                    handler.d = d
                    handler.accent = palette.value.accent
                    handler.sounds = sounds
                    handler.bursts = keyBurst != TouchFx.NONE
                    handler.motion = motion
                    if (handler.board !== board) {
                        handler.reset()
                        handler.board = board
                        visuals.size(board.cells.size)
                        board.space?.let { stage.home = Offset(it.cap.left + 28f * d, it.cap.bottom - 9f * d) }
                    }
                }

                LaunchedEffect(state.panel, state.page) { handler.reset() }
                if (state.panel != Panel.KEYS && state.search == null) {
                    val panelLook = remember(settings.buddySpecies, settings.buddyArt, material, palette.value.accent, calm) {
                        PanelLook(Actor(settings.buddySpecies, settings.buddyArt), material, palette.value.accent, calm)
                    }
                    MediaPanel(state, typing, skin, panelLook, onKeys, Modifier.matchParentSize())
                    Notice(state, skin, Modifier.align(Alignment.TopCenter))
                    return@BoxWithConstraints
                }

                if (living) LivingLight(visuals, stage, skin, backLight, time, state.private)

                Column(Modifier.fillMaxWidth()) {
                    KeyStrip(state, typing, skin, stripH, onKeys)
                }

                val measurer = rememberTextMeasurer(cacheSize = 96)
                KeyCaps(board, state, skin, visuals, stage, time, measurer, CapLook(numberRow, kb.letterSize / 100f, motion, living))

                // Each key as a node of its own, for TalkBack and tests; touches go through to the surface below.
                board.cells.forEach { cell ->
                    val label = description(cell, state)
                    Box(
                        Modifier
                            .offset { IntOffset(cell.cap.left.toInt(), cell.cap.top.toInt()) }
                            .size(with(density) { cell.cap.width.toDp() }, with(density) { cell.cap.height.toDp() })
                            .semantics {
                                contentDescription = label
                                onClick(label) {
                                    handler.click(cell)
                                    true
                                }
                            },
                    )
                }

                // The one touch surface over all the keys.
                val surfaceLeft by rememberUpdatedState(boardLeft)
                Box(
                    Modifier
                        .offset { IntOffset(boardLeft.toInt(), stripPx.toInt()) }
                        .width(with(density) { boardW.toDp() })
                        .height(keysH)
                        .pointerInput(Unit) {
                            handler.slop = viewConfiguration.touchSlop
                            awaitPointerEventScope {
                                while (true) {
                                    val e = awaitPointerEvent()
                                    for (c in e.changes) {
                                        val p = c.position + Offset(surfaceLeft, stripPx)
                                        when {
                                            c.changedToDownIgnoreConsumed() -> handler.down(c.id, p, c.uptimeMillis)
                                            c.changedToUpIgnoreConsumed() -> handler.up(c.id, p)
                                            c.pressed && c.positionChange() != Offset.Zero -> handler.move(c.id, p)
                                        }
                                        c.consume()
                                    }
                                }
                            }
                        },
                )

                if (kb.hand != KeyHand.BOTH) {
                    OneHandButtons(
                        kb,
                        skin,
                        onKeys,
                        Modifier
                            .offset { IntOffset(if (kb.hand == KeyHand.RIGHT) 0 else boardW.toInt(), stripPx.toInt()) }
                            .width(with(density) { (width - boardW).toDp() })
                            .height(keysH),
                    )
                }

                // The buddy, its crumbs, the key bubble and the accents, over the keys.
                Canvas(Modifier.matchParentSize()) {
                    visuals.tick
                    if (kb.buddy) {
                        stage.d = d
                        drawKeyBuddy(stage, time.value, settings, material, palette.value.accent, state.private, state.shift == ShiftState.LOCK)
                    }
                    if (!state.private) {
                        visuals.preview?.let { drawKeyBubble(it, visuals.previewText, skin, measurer) }
                        visuals.altCell?.let { drawAlts(it, visuals.alts, visuals.altSel, skin, measurer, board.right) }
                    }
                }
                TouchFxLayer(fx, Modifier.matchParentSize())
                Notice(state, skin, Modifier.align(Alignment.TopCenter))
            }
            // Raised off the bottom, if you like it higher.
            if (kb.lift > 0) Spacer(Modifier.height(kb.lift.dp))
        }
    }
}

/** The trail a glide leaves: the keyboard's own pick, or your swipe trail (as a line, not a sprinkle). */
private fun glideTrail(kb: KeyboardSettings, settings: LauncherSettings): TrailFx = when {
    !kb.glide -> TrailFx.OFF
    kb.trail != TrailFx.MATCH -> kb.trail
    else -> swipeRibbon(settings.trailFx, settings.touchFx)
}

/** What TalkBack (and the tests) call each key. */
private fun description(cell: Cell, state: KeyboardState): String = when (cell.def.kind) {
    Kind.CHAR -> shownLabel(cell, state)
    Kind.SHIFT -> "Shift"
    Kind.BACK -> "Delete"
    Kind.MODE -> when (cell.def.page) {
        KeyPage.LETTERS -> "Letters"
        KeyPage.SYMBOLS -> if (state.page == KeyPage.NUMBERS) "Symbols" else if (state.page == KeyPage.MORE) "Back to symbols" else "Symbols"
        KeyPage.MORE -> "More symbols"
        KeyPage.NUMBERS -> "Number pad"
    }
    Kind.SPACE -> "Space"
    Kind.ENTER -> "Enter"
    Kind.EMOJI -> "Emoji"
    Kind.GAP -> ""
}

private fun shownLabel(cell: Cell, state: KeyboardState): String =
    if (state.shift != ShiftState.OFF && !state.symbols) cell.def.label.uppercase() else cell.def.label

/** A word that means something: the buddy cheers and the keys burst in its style. */
private fun react(k: Keyword?, stage: KeyStage, fx: TouchFxState, t: Float, accent: Color, d: Float, buddy: Boolean) {
    k ?: return
    val style = when (k) {
        Keyword.LOVE -> TouchFx.HEARTS
        Keyword.PARTY -> TouchFx.CONFETTI
        Keyword.LAUGH -> TouchFx.COMIC
        Keyword.URGENT -> TouchFx.LIGHTNING
        Keyword.MONEY -> TouchFx.COINS
        Keyword.NIGHT -> TouchFx.STARDUST
        Keyword.FIRE -> TouchFx.EMBERS
    }
    val feet = stage.feet(t)
    if (buddy && feet.isSpecified) fx.burst(feet - Offset(0f, 14f * d), accent, 1.1f, style = style, poke = false)
    stage.happyUntil = t + 1.8f
}

/** How the keys look: shape, colors and font, from the keyboard's settings and your world. */
@Stable
internal class KeySkin(
    val material: ChromeMaterial,
    val colors: KeyColors,
    val shape: KeyShape,
    private val iconShape: IconShape,
    val family: FontFamily?,
    private val palette: State<Palette>,
    own: KeyCustom = KeyCustom(),
    /** What's behind the keys is light, so the strip's words go dark. */
    private val backLight: Boolean = false,
) {
    val world = colors == KeyColors.WORLD
    val accent: Color get() = palette.value.accent
    private val custom = colors == KeyColors.CUSTOM

    /** "No tile" icons make barely-there glass keys. */
    val glass = world && iconShape == IconShape.NONE

    /** The cap's top and bottom, its rim and its letters, when the keys aren't the world's. */
    val top: Color = if (custom) Color(own.key) else Color(colors.top)
    val bottom: Color = if (custom) lerp(top, Color.Black.copy(alpha = top.alpha), 0.16f) else Color(colors.bottom)
    val rim: Color = if (custom) Color(own.rim) else Color(colors.rim)
    val text: Color = when {
        world -> material.label
        custom -> Color(own.text)
        else -> Color(colors.text)
    }

    /** Text in the strip, which sits on what's behind the keys, not on the keys. */
    val stripText: Color = when {
        backLight -> if (text.luminance() < 0.3f) text else Color(0xFF1E2128)
        text.luminance() > 0.45f -> text
        else -> Color(0xFFEDEFF7)
    }

    /** The word a space will type: the world's accent, or the key rim when it shows up on the strip. */
    val accentText: Color get() = when {
        world -> lerp(accent, Color.White, 0.45f)
        backLight -> if (rim.alpha > 0.5f && rim.luminance() < 0.25f) rim else lerp(accent, Color.Black, 0.5f)
        rim.alpha > 0.5f && rim.luminance() > 0.3f -> rim
        else -> lerp(accent, Color.White, 0.45f)
    }

    /** The light a lit key gives off: your key edges when they show, or the world's accent. */
    val glow: Color get() = when {
        world -> lerp(accent, Color.White, 0.2f)
        rim.alpha > 0.4f -> rim.copy(alpha = 1f)
        else -> accent
    }

    /** The keys are light, so a shine across them needs color, not white. */
    val lightKeys: Boolean = !world && top.alpha > 0.5f && top.luminance() > 0.6f

    val textBrush: Brush =
        if (!world) {
            SolidColor(text)
        } else if (material.ramp.size >= 2) {
            Brush.verticalGradient(*material.ramp.toTypedArray())
        } else {
            Brush.verticalGradient(listOf(Color.White, Color.Gray))
        }

    fun corner(cap: Rect, d: Float): Float = when (shape) {
        KeyShape.MATCH -> keyCorner(iconShape).value * d
        KeyShape.ROUND, KeyShape.OUTLINE -> 10f * d
        KeyShape.SOFT -> 6f * d
        KeyShape.SQUARE -> 2f * d
        KeyShape.PILL, KeyShape.BUBBLE -> cap.minDimension / 2f
        KeyShape.FLAT -> 8f * d
    }.coerceAtMost(cap.minDimension / 2f)
}

/** Key caps round off like your icons do. */
internal fun keyCorner(shape: IconShape): Dp = when (shape) {
    IconShape.SHARP -> 3.dp
    IconShape.SOFT, IconShape.HEXAGON, IconShape.DIAMOND -> 6.dp
    IconShape.SQUIRCLE, IconShape.NONE -> 10.dp
    IconShape.CIRCLE, IconShape.PILL, IconShape.BLOB, IconShape.DROP, IconShape.HEART, IconShape.STAR, IconShape.PUMPKIN, IconShape.LANTERN -> 16.dp
}

/**
 * Which keys are down and when they went down or up, the ripple, the bubble and the accents
 * popup. Plain fields, read where they're drawn; [tick] tells the drawing something changed.
 */
@Stable
private class KeyVisuals {
    var tick by mutableIntStateOf(0)
    var pressT = FloatArray(0)
    var releaseT = FloatArray(0)
    var held = BooleanArray(0)
    var waveAt = Offset.Unspecified
    var waveT = -10f
    var preview: Cell? = null
    var previewText = ""
    var altCell: Cell? = null
    var alts: List<String> = emptyList()
    var altSel = 0

    /** When the keyboard last came up, so the keys rise in. */
    var openT = -10f

    /** When the letters last changed case, so they flip over. */
    var flipT = -10f
    private var upper: Boolean? = null

    /** The last key pressed, for the light it spills onto its neighbors. */
    var last = -1

    /** Where the finger last was, and when, for the light that follows it. */
    var spotAt = Offset.Unspecified
    var spotT = -10f

    /** How lively the light behind the keys is, 0 to 1, following how fast you type. */
    var energy = 0f
    var drift = 0f
    var drawnT = 0f

    /** The keys a popped-up key is drawn over, after the rest. */
    var over = IntArray(0)

    fun size(n: Int) {
        if (pressT.size == n) return
        pressT = FloatArray(n) { -10f }
        releaseT = FloatArray(n) { -10f }
        held = BooleanArray(n)
        over = IntArray(n)
        last = -1
        tick++
    }

    /** The letters are capitals now ([now]) or not: flips them over when that changes. */
    fun caseIs(now: Boolean, t: Float) {
        val was = upper
        upper = now
        if (was != null && was != now) {
            flipT = t
            tick++
        }
    }

    fun press(i: Int, t: Float) {
        if (i !in held.indices) return
        held[i] = true
        pressT[i] = t
        last = i
        tick++
    }

    fun release(i: Int, t: Float) {
        if (i !in held.indices || !held[i]) return
        held[i] = false
        releaseT[i] = t
        tick++
    }

    fun clear() {
        held.fill(false)
        preview = null
        altCell = null
        tick++
    }

    /** Something is moving: a key is down or settling, a ripple is running, the keys are rising in or flipping over. */
    fun busy(t: Float): Boolean =
        held.any { it } || releaseT.any { t - it in 0f..SETTLE } || t - waveT in 0f..0.6f || t - openT in 0f..0.8f || t - flipT in 0f..0.4f

    /** How far the last ripple lifts a key centered at [c], 0 to 1. */
    fun lift(c: Offset, t: Float, d: Float): Float {
        val age = t - waveT
        if (age !in 0f..0.6f || !waveAt.isSpecified) return 0f
        val dist = (c - waveAt).getDistance()
        if (dist < 2f) return 0f
        val g = (dist - age * 900f * d) / (36f * d)
        return exp(-g * g) * (1f - age / 0.6f)
    }
}

/** One finger on the keys. */
private class Press(val id: PointerId, var cell: Cell, val downAt: Offset) {
    var at = downAt
    var gliding = false
    var xs = FloatArray(128)
    var ys = FloatArray(128)
    var n = 0

    /** Already typed (another finger landed first). */
    var done = false
    var alts = false

    /** Space bar: 0 tap so far, 1 moving the cursor, 2 the keyboard picker is up. */
    var space = 0

    /** Delete: how many words are marked, sliding left; -1 when not sliding. */
    var erase = -1

    /** Delete: held long enough to keep deleting. */
    var repeating = false
    var anchor = 0f
    var job: Job? = null

    fun add(p: Offset) {
        if (n > 0 && abs(xs[n - 1] - p.x) + abs(ys[n - 1] - p.y) < 2f) return
        if (n == xs.size) {
            xs = xs.copyOf(n * 2)
            ys = ys.copyOf(n * 2)
        }
        xs[n] = p.x
        ys[n] = p.y
        n++
    }
}

/**
 * How far (in key widths) a finger must slide from where it landed before it's a glide and not
 * a tap: far enough that a hurried tap that drags a little still types its key.
 */
private const val GLIDE_START = 0.9f

/** How far to slide from delete, in key widths, for each more word to go. */
private const val ERASE_STEP = 0.9f

/** Turns touches on the keys into typing, effects and buddy hops. */
@Stable
private class KeyHandler(val visuals: KeyVisuals, val stage: KeyStage, val fx: TouchFxState) {
    lateinit var typing: Typing
    lateinit var state: KeyboardState
    var board: Board? = null
    var view: View? = null
    var scope: CoroutineScope? = null
    var time: State<Float>? = null
    var d = 1f
    var accent = Color.White
    var slop = 8f
    var sounds: KeySounds? = null

    /** Whether keys burst at all (the key effect can be off while the wave across the keys stays). */
    var bursts = true

    /** How the keys move; popping keys show their own letter, so no bubble. */
    var motion = KeyMotion.SPRING
    private val presses = ArrayList<Press>(4)
    private var lastShift = 0L
    private var lastFollow = 0f

    private fun t() = time?.value ?: 0f

    fun reset() {
        presses.forEach { it.job?.cancel() }
        if (presses.any { it.erase >= 0 } && ::typing.isInitialized) typing.cancelErase()
        presses.clear()
        visuals.clear()
    }

    /** A key fired without a touch (TalkBack). */
    fun click(cell: Cell) {
        when (cell.def.kind) {
            Kind.CHAR -> typing.type(cell.def.label)
            Kind.SHIFT -> typing.toggleShift(false)
            Kind.BACK -> typing.backspace()
            Kind.MODE -> state.page = cell.def.page
            Kind.SPACE -> typing.space()
            Kind.ENTER -> typing.enter()
            Kind.EMOJI -> openEmoji()
            Kind.GAP -> Unit
        }
    }

    /** The emoji, in place of the keys; while searching, back to the emoji. */
    private fun openEmoji() {
        state.search = null
        state.styling = false
        state.panel = Panel.EMOJI
    }

    fun down(id: PointerId, p: Offset, now: Long) {
        val b = board ?: return
        // Another finger landing: the first one's key goes in now. Not in the middle of a glide.
        for (o in presses) {
            if (o.gliding) return
            if (!o.done && o.cell.def.kind == Kind.CHAR && !o.alts) {
                o.done = true
                o.job?.cancel()
                visuals.release(o.cell.index, t())
                hidePreview(o.cell)
                typing.type(o.cell.def.label)
            }
        }
        val cell = b.at(p)
        val press = Press(id, cell, p)
        press.add(p)
        presses += press
        feedback(cell)
        val t = t()
        when (cell.def.kind) {
            Kind.BACK -> {
                // A tap deletes when it lifts; held, it keeps deleting; slid left, whole words go.
                if (buddyOn()) {
                    stage.hopTo(feetOn(cell), t)
                    stage.chomp(t)
                }
                press.job = scope?.launch {
                    delay(380)
                    press.repeating = true
                    var gap = 70L
                    var n = 0
                    while (true) {
                        typing.backspace()
                        if (state.keys.vibrate && n++ % 3 == 0) view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        delay(gap)
                        gap = (gap - 4).coerceAtLeast(28)
                    }
                }
            }
            Kind.SHIFT -> {
                typing.toggleShift(now - lastShift < 320L)
                lastShift = now
                stage.stretchT = t
            }
            Kind.MODE -> {
                press.done = true
                state.page = cell.def.page
            }
            Kind.EMOJI -> press.done = true
            Kind.SPACE -> press.job = scope?.launch {
                delay(520)
                if (press.space == 0 && !press.done) {
                    press.space = 2
                    typing.pickKeyboard()
                }
            }
            Kind.CHAR -> if (cell.def.alts.isNotEmpty()) {
                press.job = scope?.launch {
                    delay(360)
                    if (!press.gliding && !press.done) openAlts(press)
                }
            }
            Kind.ENTER, Kind.GAP -> Unit
        }
    }

    fun move(id: PointerId, p: Offset) {
        val press = presses.firstOrNull { it.id == id } ?: return
        val b = board ?: return
        press.at = p
        when (press.cell.def.kind) {
            Kind.BACK -> if (!press.repeating) eraseWords(press, p, b)
            Kind.SPACE -> {
                if (press.space == 0 && abs(p.x - press.downAt.x) > slop * 1.5f) {
                    press.space = 1
                    press.job?.cancel()
                    press.anchor = p.x
                }
                if (press.space == 1) {
                    val notch = 12f * d
                    val steps = ((p.x - press.anchor) / notch).toInt()
                    if (steps != 0) {
                        typing.moveCursor(steps)
                        press.anchor += steps * notch
                        if (state.keys.vibrate) view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }
            Kind.CHAR -> {
                if (press.alts) {
                    pickAlt(p)
                    return
                }
                if (press.gliding) {
                    press.add(p)
                    fx.trail(p, accent)
                    follow(p)
                    visuals.spotAt = p
                    visuals.spotT = t()
                    return
                }
                if (canGlide(press) && (p - press.downAt).getDistance() > b.keyWidth * GLIDE_START) {
                    press.gliding = true
                    press.job?.cancel()
                    visuals.release(press.cell.index, t())
                    hidePreview(press.cell)
                    for (i in 0 until press.n) fx.trail(Offset(press.xs[i], press.ys[i]), accent)
                    press.add(p)
                    fx.trail(p, accent)
                } else if (!canGlide(press)) {
                    // Sliding to the right key before letting go.
                    val now = b.at(p)
                    if (now !== press.cell && now.def.kind == Kind.CHAR) {
                        press.job?.cancel()
                        visuals.release(press.cell.index, t())
                        hidePreview(press.cell)
                        press.cell = now
                        visuals.press(now.index, t())
                        showPreview(now)
                    }
                }
            }
            else -> Unit
        }
    }

    fun up(id: PointerId, p: Offset) {
        val press = presses.firstOrNull { it.id == id } ?: return
        presses.remove(press)
        press.job?.cancel()
        val t = t()
        visuals.release(press.cell.index, t)
        hidePreview(press.cell)
        if (press.done) {
            released(press)
            return
        }
        when (press.cell.def.kind) {
            Kind.CHAR -> when {
                press.gliding -> {
                    press.add(p)
                    fx.lift()
                    finishGlide(press)
                }
                press.alts -> {
                    val pick = visuals.alts.getOrNull(visuals.altSel)
                    visuals.altCell = null
                    visuals.tick++
                    if (pick != null) typing.type(pick)
                }
                else -> typing.type(press.cell.def.label)
            }
            Kind.SPACE -> if (press.space == 0) {
                typing.space()
                if (buddyOn()) stage.hopHome(t)
            }
            Kind.ENTER -> {
                typing.enter()
                if (buddyOn()) {
                    stage.hopTo(feetOn(press.cell), t, big = true)
                    stage.spinT = t
                }
            }
            Kind.BACK -> when {
                press.erase >= 0 -> typing.eraseMarked()
                !press.repeating -> typing.backspace()
            }
            else -> Unit
        }
    }

    /**
     * Sliding left from delete, like the phone keyboard: past a little way the last word is
     * marked, and each further key width marks one more; sliding back right unmarks them.
     */
    private fun eraseWords(press: Press, p: Offset, b: Board) {
        val dist = press.downAt.x - p.x
        val start = slop * 1.5f
        if (press.erase < 0) {
            if (dist <= start) return
            press.job?.cancel()
            press.erase = 0
        }
        val words = if (dist <= start) 0 else 1 + ((dist - start) / (b.keyWidth * ERASE_STEP)).toInt()
        if (words == press.erase && state.erasing != null) return
        press.erase = words
        typing.markWords(words)
        if (state.keys.vibrate) view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** The emoji key opens the emoji when it's let go, so the touch that pressed it is over. */
    private fun released(press: Press) {
        if (press.cell.def.kind == Kind.EMOJI) openEmoji()
    }

    private fun buddyOn() = state.keys.buddy && !state.private

    private fun canGlide(press: Press) =
        state.keys.glide && !state.symbols && state.search == null && !state.private && state.field.suggest && press.cell.def.letter && presses.size == 1 && typing.glider != null

    private fun finishGlide(press: Press) {
        val g = typing.glider ?: return
        val b = board ?: return
        g.mine = typing.speller?.learned ?: emptyList()
        val xs = press.xs.copyOf(press.n)
        val ys = press.ys.copyOf(press.n)
        val words = g.decode(xs, ys, b.centers)
        if (words.isEmpty()) {
            // A tap that slid a little is still a tap: the key it lifted on, so no key is lost.
            if (pathLength(xs, ys) < b.keyWidth * 1.6f) {
                val lifted = b.at(Offset(xs.last(), ys.last()))
                typing.type((if (lifted.def.kind == Kind.CHAR) lifted else press.cell).def.label)
            }
            return
        }
        typing.glide(words)
        if (buddyOn()) stage.happyUntil = t() + 0.8f
    }

    /** How far a finger went along its path. */
    private fun pathLength(xs: FloatArray, ys: FloatArray): Float {
        var total = 0f
        for (i in 1 until xs.size) total += hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1])
        return total
    }

    /** The buddy bounds after a gliding finger. */
    private fun follow(p: Offset) {
        if (!buddyOn()) return
        val t = t()
        if (t - lastFollow < 0.09f && t >= lastFollow) return
        lastFollow = t
        stage.hopTo(p + Offset(0f, 14f * d), t)
    }

    private fun feetOn(cell: Cell) = cell.cap.center + Offset(0f, 12f * d)

    private fun feedback(cell: Cell) {
        val kb = state.keys
        val t = t()
        if (kb.vibrate) view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (kb.sound) {
            val own = sounds
            if (kb.soundPack == KeySound.PHONE || own == null) click(cell.def.kind) else own.play(cell.def.kind)
        }
        visuals.press(cell.index, t)
        stage.pressed(t)
        if (state.private) return
        if (cell.def.kind == Kind.CHAR) showPreview(cell)
        visuals.spotAt = cell.cap.center
        visuals.spotT = t
        if (kb.keyFx && bursts) fx.burst(cell.cap.center, accent, 0.55f, poke = false)
        // Wave keys always send one across the board; the others when key effects are on.
        if (kb.keyFx || motion == KeyMotion.WAVE) {
            visuals.waveAt = cell.cap.center
            visuals.waveT = t
        }
        if (buddyOn() && cell.def.kind == Kind.CHAR) stage.hopTo(feetOn(cell), t)
    }

    private fun click(kind: Kind) {
        val v = view ?: return
        val audio = v.context.getSystemService(AudioManager::class.java) ?: return
        val effect = when (kind) {
            Kind.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            Kind.BACK -> AudioManager.FX_KEYPRESS_DELETE
            Kind.ENTER -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        audio.playSoundEffect(effect, -1f)
    }

    private fun showPreview(cell: Cell) {
        if (!state.keys.popups || state.private || motion == KeyMotion.POP) return
        visuals.preview = cell
        visuals.previewText = shownLabel(cell, state)
        visuals.tick++
    }

    private fun hidePreview(cell: Cell) {
        if (visuals.preview === cell) {
            visuals.preview = null
            visuals.tick++
        }
    }

    private fun openAlts(press: Press) {
        val cell = press.cell
        val upper = state.shift != ShiftState.OFF && !state.symbols
        press.alts = true
        hidePreview(cell)
        visuals.alts = cell.def.alts.map { if (upper && it.length == 1) it.uppercase() else it }
        visuals.altSel = 0
        visuals.altCell = cell
        visuals.tick++
        if (state.keys.vibrate) view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun pickAlt(p: Offset) {
        val cell = visuals.altCell ?: return
        val b = board ?: return
        val box = altBox(cell, visuals.alts.size, b.right, d)
        val w = box.width / visuals.alts.size.coerceAtLeast(1)
        val sel = ((p.x - box.left) / w).toInt().coerceIn(0, visuals.alts.lastIndex.coerceAtLeast(0))
        if (sel != visuals.altSel) {
            visuals.altSel = sel
            visuals.tick++
        }
    }
}

/** Where the accents popup sits over [cell]: starting at the key, kept on screen. */
private fun altBox(cell: Cell, count: Int, width: Float, d: Float): Rect {
    val w = cell.cap.width.coerceAtMost(44f * d)
    val total = w * count
    val left = (cell.cap.center.x - w / 2f).coerceAtMost(width - total - 4f * d).coerceAtLeast(4f * d)
    val h = cell.cap.height * 1.05f
    val top = cell.cap.top - h - 8f * d
    return Rect(left, top, left + total, top + h)
}

/** What's behind the keys: your world (moving or still), a glow, an aurora, a night sky, your color or photo, or plain dark. */
@Composable
private fun BoxScope.Backdrop(
    kb: KeyboardSettings,
    settings: LauncherSettings,
    palette: State<Palette>,
    material: ChromeMaterial,
    screenHeight: Dp,
    time: State<Float>,
) {
    val backdrop = kb.backdrop
    val back = Color(kb.custom.back)
    when (backdrop) {
        KeyBackdrop.WORLD, KeyBackdrop.STILL -> {
            val sky = remember { SkyAssets() }
            // The sky moves at fifteen frames a second: smooth enough behind keys, and it leaves the phone free for typing.
            val frame by remember(backdrop) { derivedStateOf { if (backdrop == KeyBackdrop.WORLD) (time.value * 15f).toInt() else 0 } }
            Box(Modifier.matchParentSize().clipToBounds()) {
                Canvas(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Bottom, unbounded = true).height(screenHeight)) {
                    val p = palette.value
                    drawSky(sky, frame / 15f, p, Offset.Zero, moteAmount(settings.motes, p))
                    drawRect(Color.Black, alpha = 0.34f)
                }
            }
            // Kept inside the keyboard, so a world's ghosts and leaves don't drift over what you're typing in.
            if (backdrop == KeyBackdrop.WORLD) ScreenOverlay(settings.screenFx, palette, material, front = null, modifier = Modifier.matchParentSize().clipToBounds())
        }
        KeyBackdrop.GLOW -> Canvas(Modifier.matchParentSize()) {
            val a = palette.value.accent
            drawRect(Brush.verticalGradient(listOf(lerp(a, Color.Black, 0.72f), Color(0xFF07080B))))
            drawCircle(Brush.radialGradient(listOf(a.copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width * 0.5f, size.height), radius = size.width * 0.8f), radius = size.width, center = Offset(size.width * 0.5f, size.height))
        }
        KeyBackdrop.AURORA -> {
            val frame by remember { derivedStateOf { (time.value * 15f).toInt() } }
            Canvas(Modifier.matchParentSize().clipToBounds()) {
                drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, 0.35f))))
                drawAurora(frame / 15f, skyTint(kb, palette.value))
            }
        }
        KeyBackdrop.STARS -> {
            val stars = remember { NightSky() }
            val frame by remember { derivedStateOf { (time.value * 15f).toInt() } }
            Canvas(Modifier.matchParentSize().clipToBounds()) {
                val night = if (back.luminance() > 0.12f) Color(0xFF060818) else back
                drawStars(stars, frame / 15f, night, skyTint(kb, palette.value))
            }
        }
        KeyBackdrop.COLOR -> Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, 0.22f))))
        }
        KeyBackdrop.PHOTO -> PhotoBackdrop(kb, back)
        KeyBackdrop.DARK -> Unit
        KeyBackdrop.BLACK -> Box(Modifier.matchParentSize().background(Color.Black))
    }
}

/** Whether what's behind the keys is light, so the words in the strip go dark. */
internal fun backdropIsLight(kb: KeyboardSettings): Boolean = when (kb.backdrop) {
    KeyBackdrop.COLOR, KeyBackdrop.AURORA -> Color(kb.custom.back).luminance() > 0.4f
    else -> false
}

/** The color an aurora or night sky glows in: your own key edges, or your world's accent. */
private fun skyTint(kb: KeyboardSettings, palette: Palette): Color {
    if (kb.colors != KeyColors.CUSTOM) return palette.accent
    val rim = Color(kb.custom.rim)
    return if (rim.alpha > 0.4f) rim.copy(alpha = 1f) else Color(kb.custom.text).copy(alpha = 1f)
}

/** [c] turned [degrees] around the color wheel. */
private fun turn(c: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    hsv[0] = ((hsv[0] + degrees) % 360f + 360f) % 360f
    hsv[1] = hsv[1].coerceAtLeast(0.45f)
    hsv[2] = hsv[2].coerceAtLeast(0.6f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** Northern lights: three soft glows drifting past each other in [tint] and its neighbors. */
private fun DrawScope.drawAurora(t: Float, tint: Color) {
    val w = size.width
    val h = size.height
    val colors = arrayOf(tint, turn(tint, 55f), turn(tint, -45f))
    for (i in colors.indices) {
        val c = Offset(w * (0.5f + 0.42f * sin(t * 0.21f + i * 2.1f)), h * (0.38f + 0.2f * sin(t * 0.33f + i * 1.3f)))
        val r = w * (0.42f + 0.08f * sin(t * 0.5f + i))
        drawCircle(Brush.radialGradient(listOf(colors[i].copy(alpha = 0.4f), colors[i].copy(alpha = 0.12f), Color.Transparent), center = c, radius = r), radius = r, center = c)
    }
    // Curtains: faint streaks hanging down through the glow.
    for (k in 0 until 9) {
        val x = w * ((k + 0.5f) / 9f + 0.03f * sin(t * 0.7f + k * 1.7f))
        val a = 0.05f + 0.05f * (0.5f + 0.5f * sin(t * 1.1f + k * 2.3f))
        drawLine(
            Brush.verticalGradient(listOf(Color.Transparent, colors[k % 3].copy(alpha = a * 2f), Color.Transparent), startY = 0f, endY = h * 0.9f),
            Offset(x, 0f), Offset(x, h * 0.9f), strokeWidth = w / 16f,
        )
    }
}

/** Where the stars are: x and y (0..1), size, twinkle phase and speed. Fixed, so the sky doesn't jump. */
private class NightSky {
    val count = 90
    val x = FloatArray(count)
    val y = FloatArray(count)
    val r = FloatArray(count)
    val phase = FloatArray(count)
    val speed = FloatArray(count)

    init {
        val rnd = Random(11)
        for (i in 0 until count) {
            x[i] = rnd.nextFloat()
            y[i] = rnd.nextFloat()
            r[i] = 0.5f + rnd.nextFloat() * rnd.nextFloat() * 1.6f
            phase[i] = rnd.nextFloat() * 6.28f
            speed[i] = 0.8f + rnd.nextFloat() * 2.2f
        }
    }
}

/** A night sky: twinkling stars, a faint glow of [tint] and now and then a shooting star. */
private fun DrawScope.drawStars(sky: NightSky, t: Float, night: Color, tint: Color) {
    val d = density
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(night, lerp(night, tint, 0.14f))))
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.16f), Color.Transparent), center = Offset(w * 0.8f, h), radius = w * 0.6f), radius = w * 0.6f, center = Offset(w * 0.8f, h))
    for (i in 0 until sky.count) {
        val a = 0.3f + 0.7f * (0.5f + 0.5f * sin(t * sky.speed[i] + sky.phase[i]))
        val c = Offset(sky.x[i] * w, sky.y[i] * h)
        val rr = sky.r[i] * d
        drawCircle(Color.White, radius = rr, center = c, alpha = a)
        if (sky.r[i] > 1.5f) {
            val s = rr * 3.2f * a
            drawLine(Color.White.copy(alpha = a * 0.6f), c - Offset(s, 0f), c + Offset(s, 0f), strokeWidth = 0.8f * d)
            drawLine(Color.White.copy(alpha = a * 0.6f), c - Offset(0f, s), c + Offset(0f, s), strokeWidth = 0.8f * d)
        }
    }
    // A shooting star every seven seconds or so, for half a second.
    val k = (t % 7f) / 0.5f
    if (k in 0f..1f) {
        val n = (t / 7f).toInt()
        val from = Offset(w * (0.15f + 0.6f * ((n * 37) % 10) / 10f), h * 0.12f)
        val head = from + Offset(w * 0.3f, h * 0.45f) * k
        val tail = head - Offset(w * 0.08f, h * 0.12f)
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * (1f - k))), start = tail, end = head), tail, head, strokeWidth = 1.6f * d, cap = StrokeCap.Round)
    }
}

/** Your photo behind the keys: filling the space, dimmed as much as you like, with a shade under the strip. */
@Composable
private fun BoxScope.PhotoBackdrop(kb: KeyboardSettings, back: Color) {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, kb.photoStamp) {
        value = withContext(Dispatchers.IO) { KeyPhoto.load(context)?.asImageBitmap() }
    }
    Canvas(Modifier.matchParentSize().clipToBounds()) {
        val img = photo
        if (img == null || img.width <= 0 || img.height <= 0) {
            drawRect(Brush.verticalGradient(listOf(back, lerp(back, Color.Black, 0.22f))))
            return@Canvas
        }
        // Cropped from the middle to fill, never stretched.
        val scale = maxOf(size.width / img.width, size.height / img.height)
        val sw = (size.width / scale).toInt().coerceIn(1, img.width)
        val sh = (size.height / scale).toInt().coerceIn(1, img.height)
        drawImage(
            img,
            srcOffset = IntOffset((img.width - sw) / 2, (img.height - sh) / 2),
            srcSize = IntSize(sw, sh),
            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
        )
        drawRect(Color.Black, alpha = kb.photoDim / 100f)
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), endY = 48f * density))
    }
}

/** One-handed: move the keys to the other side, or back to full width. */
@Composable
private fun OneHandButtons(kb: KeyboardSettings, skin: KeySkin, onKeys: (KeyboardSettings) -> Unit, modifier: Modifier = Modifier) {
    val other = if (kb.hand == KeyHand.LEFT) KeyHand.RIGHT else KeyHand.LEFT
    val ink = skin.stripText
    Column(modifier, verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
        HandButton("Move keyboard to the other side", ink, { onKeys(kb.copy(hand = other)) }) { drawSideArrow(ink, toRight = other == KeyHand.RIGHT) }
        HandButton("Full width keyboard", ink, { onKeys(kb.copy(hand = KeyHand.BOTH)) }) { drawWiden(ink) }
    }
}

@Composable
private fun HandButton(description: String, ink: Color, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(ink.copy(alpha = 0.1f))
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp), onDraw = draw)
    }
}

/** An arrow to the side the keys will move to, with a bar where they'll stop. */
private fun DrawScope.drawSideArrow(ink: Color, toRight: Boolean) {
    val w = size.width
    val h = size.height
    val sw = 2f * density
    val tip = if (toRight) w * 0.78f else w * 0.22f
    val tail = if (toRight) w * 0.08f else w * 0.92f
    val back = if (toRight) -h * 0.28f else h * 0.28f
    drawLine(ink, Offset(tail, h / 2f), Offset(tip, h / 2f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(ink, Offset(tip, h / 2f), Offset(tip + back, h * 0.22f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(ink, Offset(tip, h / 2f), Offset(tip + back, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
    val bar = if (toRight) w * 0.96f else w * 0.04f
    drawLine(ink, Offset(bar, h * 0.12f), Offset(bar, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
}

/** Arrows out to both sides, between two bars: full width. */
private fun DrawScope.drawWiden(ink: Color) {
    val w = size.width
    val h = size.height
    val sw = 2f * density
    val y = h / 2f
    drawLine(ink, Offset(w * 0.22f, y), Offset(w * 0.78f, y), strokeWidth = sw, cap = StrokeCap.Round)
    for ((tip, dir) in listOf(w * 0.22f to 1f, w * 0.78f to -1f)) {
        drawLine(ink, Offset(tip, y), Offset(tip + dir * h * 0.22f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(ink, Offset(tip, y), Offset(tip + dir * h * 0.22f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
    }
    drawLine(ink, Offset(w * 0.04f, h * 0.12f), Offset(w * 0.04f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(ink, Offset(w * 0.96f, h * 0.12f), Offset(w * 0.96f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
}

/** How wide the keys are with one hand, of the whole width. */
private const val ONE_HAND = 0.82f

/**
 * Soft light drifting behind the keys in their glow color: livelier and brighter the faster you
 * type, rising along the bottom when you're flying, and following your finger as you type and
 * glide. Nothing follows your finger in password fields.
 */
@Composable
private fun BoxScope.LivingLight(visuals: KeyVisuals, stage: KeyStage, skin: KeySkin, light: Boolean, time: State<Float>, private: Boolean) {
    val frame by remember { derivedStateOf { (time.value * 15f).toInt() } }
    Canvas(Modifier.matchParentSize().clipToBounds()) {
        frame // Fifteen frames a second.
        val t = Snapshot.withoutReadObservation { time.value }
        val dt = (t - visuals.drawnT).coerceIn(0f, 0.2f)
        visuals.drawnT = t
        val target = if (private) 0f else (stage.typingSpeed(t) / 7f).coerceIn(0f, 1f)
        visuals.energy += (target - visuals.energy) * (dt * 3f).coerceAtMost(1f)
        val e = visuals.energy
        visuals.drift += dt * (0.35f + e * 1.4f)
        val p = visuals.drift
        val w = size.width
        val h = size.height
        val tint = skin.glow
        val base = if (light) 0.07f else 0.1f
        for (i in 0 until 3) {
            val color = when (i) {
                0 -> tint
                1 -> turn(tint, 50f)
                else -> turn(tint, -40f)
            }
            val c = Offset(w * (0.5f + 0.45f * sin(p * (0.37f + 0.11f * i) + i * 2.1f)), h * (0.55f + 0.35f * sin(p * 0.29f + i * 1.4f)))
            val r = w * (0.26f + 0.05f * sin(p * 0.8f + i)) * (1f + 0.3f * e)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = base + 0.16f * e), Color.Transparent), center = c, radius = r), radius = r, center = c)
        }
        if (e > 0.02f) {
            val top = h * (1f - 0.5f * e)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, tint.copy(alpha = 0.22f * e)), startY = top, endY = h), topLeft = Offset(0f, top), size = Size(w, h - top))
        }
        val age = t - visuals.spotT
        if (!private && visuals.spotAt.isSpecified && age in 0f..1.2f) {
            val k = (1f - age / 1.2f).let { it * it }
            val r = 72f * density * (1f + 0.5f * e)
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.38f * k), Color.Transparent), center = visuals.spotAt, radius = r), radius = r, center = visuals.spotAt)
        }
    }
}

/** What the caps are drawn with besides the skin: the number row, the letter size, how they move and whether they idle. */
private class CapLook(val numberRow: Boolean, val letterScale: Float, val motion: KeyMotion, val living: Boolean)

/**
 * All the key caps, in one pass, and popped-up keys after, over the rest. Pressed keys move in
 * the keyboard's motion, the keys rise in when it opens, letters flip over when they change
 * case and, left alone, the keys breathe and a shine sweeps across them now and then.
 */
@Composable
private fun BoxScope.KeyCaps(board: Board, state: KeyboardState, skin: KeySkin, visuals: KeyVisuals, stage: KeyStage, time: State<Float>, measurer: TextMeasurer, look: CapLook) {
    // Idle keys move at fifteen frames a second; pressed ones follow every frame.
    val frame = remember { derivedStateOf { (time.value * 15f).toInt() } }
    val pose = remember { KeyPose() }
    val lastPose = remember { KeyPose() }
    Canvas(Modifier.matchParentSize()) {
        visuals.tick
        val peek = Snapshot.withoutReadObservation { time.value }
        val idling = look.living && !state.private
        val t = when {
            visuals.busy(peek) -> time.value
            idling -> {
                frame.value // So idle keys redraw fifteen times a second.
                peek
            }
            else -> peek
        }
        val d = density
        val letters = TextStyle(brush = skin.textBrush, fontSize = 22.sp * look.letterScale, fontWeight = FontWeight.SemiBold, fontFamily = skin.family)
        val small = letters.copy(fontSize = 15.sp * (1f + (look.letterScale - 1f) * 0.6f))
        val hint = TextStyle(color = skin.text.copy(alpha = 0.55f), fontSize = 9.5.sp, fontFamily = skin.family)
        val amp = typingAmp(stage.typingSpeed(t))
        val waveLift = when (look.motion) {
            KeyMotion.WAVE -> 2.2f
            KeyMotion.STILL -> 0f
            else -> 1f
        }
        // Left alone for a moment, the keys breathe in a slow wave and a shine sweeps across every seven seconds.
        val calm = if (idling) ((stage.idle(t) - 1.5f) / 1.5f).coerceIn(0f, 1f) else 0f
        val cycle = t % 7f
        val shineAt = if (calm > 0f && cycle < 1.3f) -0.25f + 1.5f * cycle / 1.3f else -9f
        val shine = if (skin.lightKeys) skin.glow else Color.White
        // Light keys spill light onto the keys around the last one pressed.
        val lastCell = board.cells.getOrNull(visuals.last)
        if (look.motion == KeyMotion.GLOW && lastCell != null && !state.private) {
            val i = lastCell.index
            posePress(look.motion, visuals.held[i], t - visuals.pressT[i], t - visuals.releaseT[i], amp, lastCell.cap.height, lastPose)
        } else {
            lastPose.reset()
        }
        val flipping = t - visuals.flipT in 0f..0.4f

        fun place(cell: Cell): Boolean {
            val i = cell.index
            // In password fields every key looks the same, pressed or not.
            if (state.private) pose.reset() else posePress(look.motion, visuals.held[i], t - visuals.pressT[i], t - visuals.releaseT[i], amp, cell.cap.height, pose)
            return pose.over
        }

        fun draw(cell: Cell) {
            val cap = cell.cap
            val across = (cap.center.x / size.width).coerceIn(0f, 1f)
            var dy = pose.dy
            var sx = pose.sx
            var sy = pose.sy
            val rise = riseIn(t - visuals.openT, cell.row, across)
            if (rise <= 0f) return
            if (rise < 1f) {
                val k = easeOutBack(rise)
                sx *= k
                sy *= k
                dy += (1f - rise) * 14f * d
            }
            val lift = visuals.lift(cap.center, t, d) * waveLift
            dy -= lift * 4f * d
            sx *= 1f + 0.06f * lift
            sy *= 1f + 0.06f * lift
            if (calm > 0f) dy += sin(t * 1.7f - across * 5f - cell.row * 0.6f) * 1.2f * d * calm
            withTransform({
                translate(0f, dy)
                scale(sx, sy, pivot = cap.center)
            }) {
                val corner = CornerRadius(skin.corner(cap, d))
                if (pose.glow > 0.01f) {
                    val r = cap.maxDimension
                    drawCircle(Brush.radialGradient(listOf(skin.glow.copy(alpha = 0.5f * pose.glow), Color.Transparent), center = cap.center, radius = r), radius = r, center = cap.center)
                }
                if (pose.over) drawRoundRect(Color.Black.copy(alpha = 0.22f), cap.topLeft + Offset(0f, 7f * d), cap.size, corner)
                val lit = (cell.def.kind == Kind.SHIFT && state.shift != ShiftState.OFF) || cell.def.kind == Kind.ENTER
                // Like the phone's keyboard: enter and the page key under shift are pills.
                val pill = cell.def.kind == Kind.ENTER || (cell.def.kind == Kind.MODE && cell.def.weight > 1f)
                drawCap(cap, skin, lit, !state.private && visuals.held[cell.index], pill)
                if (pose.glow > 0.01f) drawRoundRect(skin.glow.copy(alpha = 0.32f * pose.glow), cap.topLeft, cap.size, corner)
                if (lastPose.glow > 0.01f && lastCell != null && lastCell !== cell) {
                    val g = (cap.center - lastCell.cap.center).getDistance() / (board.keyWidth * 1.4f)
                    val spill = lastPose.glow * exp(-g * g)
                    if (spill > 0.02f) drawRoundRect(skin.glow.copy(alpha = 0.24f * spill), cap.topLeft, cap.size, corner)
                }
                if (shineAt > -9f) {
                    val g = (across + cap.center.y / size.height * 0.25f - shineAt) / 0.08f
                    val f = exp(-g * g) * calm
                    if (f > 0.02f) drawRoundRect(shine.copy(alpha = 0.18f * f), cap.topLeft, cap.size, corner)
                }
                when (cell.def.kind) {
                    Kind.SHIFT -> translate(cap.center.x - 10f * d, cap.center.y - 10f * d) { drawShiftArrow(skin.textBrush, state.shift, 20f * d) }
                    Kind.BACK -> drawBackspace(cap.center, skin.textBrush, d)
                    Kind.ENTER -> if (state.enterLabel == "⏎") drawEnterArrow(cap.center, skin.textBrush, d) else centered(measurer, state.enterLabel, small, cap)
                    Kind.SPACE -> if (cap.width < 90f * d) {
                        // The number pad's space key: just the sign.
                        centered(measurer, "␣", small, cap)
                    } else {
                        drawLine(
                            Brush.horizontalGradient(listOf(Color.Transparent, skin.text.copy(alpha = 0.35f), Color.Transparent), startX = cap.left, endX = cap.right),
                            Offset(cap.left + cap.width * 0.3f, cap.top + cap.height * 0.7f),
                            Offset(cap.left + cap.width * 0.9f, cap.top + cap.height * 0.7f),
                            strokeWidth = 1.5f * d,
                            cap = StrokeCap.Round,
                        )
                        val tag = state.style.let { if (it == LetterStyle.NORMAL) "Chrome Keys" else it.apply(it.label) }
                        centered(measurer, tag, TextStyle(color = skin.text.copy(alpha = 0.45f), fontSize = 11.sp, letterSpacing = 1.sp, fontFamily = skin.family), cap)
                    }
                    Kind.MODE -> if (cell.def.label == "1234") {
                        // Stacked in two, like the phone keyboard's number pad key.
                        val tiny = small.copy(fontSize = small.fontSize * 0.8f)
                        centered(measurer, "12", tiny, Rect(cap.left, cap.top, cap.right, cap.center.y + 2f * d))
                        centered(measurer, "34", tiny, Rect(cap.left, cap.center.y - 2f * d, cap.right, cap.bottom))
                    } else {
                        centered(measurer, cell.def.label, small, cap)
                    }
                    Kind.EMOJI -> {
                        val s = 22f * d
                        translate(cap.center.x - s / 2f, cap.center.y - s / 2f) {
                            drawSmiley(skin.text, s)
                        }
                    }
                    Kind.CHAR -> {
                        val label = shownLabel(cell, state)
                        val style = if (label.length > 1) small else letters
                        // Letters flip over, left to right, when they change case.
                        if (flipping && cell.def.letter) {
                            val k = (((t - visuals.flipT) - across * 0.12f) / 0.2f).coerceIn(0f, 1f)
                            withTransform({ scale(1f, 0.2f + 0.8f * easeOutBack(k), pivot = cap.center) }) { centered(measurer, label, style, cap) }
                        } else {
                            centered(measurer, label, style, cap)
                        }
                        // Numbers live on the top row's long press when there's no number row.
                        val first = cell.def.alts.firstOrNull()
                        if (!look.numberRow && !state.symbols && first != null && first.length == 1 && first[0].isDigit()) {
                            val m = measurer.measure(first, hint)
                            drawText(m, topLeft = Offset(cap.right - m.size.width - 4f * d, cap.top + 2f * d))
                        }
                    }
                    Kind.GAP -> Unit
                }
            }
        }

        var overs = 0
        for (cell in board.cells) {
            if (cell.def.kind == Kind.GAP) continue
            if (place(cell)) {
                if (overs < visuals.over.size) visuals.over[overs++] = cell.index
            } else {
                draw(cell)
            }
        }
        for (k in 0 until overs) {
            val cell = board.cells[visuals.over[k]]
            place(cell)
            draw(cell)
        }
    }
}

private fun DrawScope.centered(measurer: TextMeasurer, text: String, style: TextStyle, box: Rect) {
    val m = measurer.measure(text, style, maxLines = 1)
    drawText(m, topLeft = Offset(box.center.x - m.size.width / 2f, box.center.y - m.size.height / 2f))
}

/** A key cap: see-through so the world shows, rimmed in the material and the world's accent; or your colors and shape. */
private fun DrawScope.drawCap(cap: Rect, skin: KeySkin, lit: Boolean, pressed: Boolean, pill: Boolean = false) {
    val d = density
    val r = CornerRadius(if (pill && skin.shape != KeyShape.SQUARE) cap.minDimension / 2f else skin.corner(cap, d))
    val accent = skin.accent
    val m = skin.material
    val tl = cap.topLeft
    val sz = cap.size
    when (skin.shape) {
        KeyShape.FLAT -> {
            if (pressed) drawRoundRect(accent.copy(alpha = 0.22f), tl, sz, r)
            return
        }
        KeyShape.OUTLINE -> {
            val rim = if (skin.world) lerp(m.light, accent, 0.4f) else skin.rim
            if (pressed || lit) drawRoundRect(rim.copy(alpha = if (pressed) 0.3f else 0.12f), tl, sz, r)
            drawRoundRect(rim.copy(alpha = 0.8f), tl, sz, r, style = Stroke(1.5f * d))
            return
        }
        else -> Unit
    }
    if (skin.world) {
        val tile = if (skin.glass) 0.25f else 0.8f
        drawRoundRect(Color.Black.copy(alpha = 0.4f * tile), tl + Offset(0f, 2f * d), sz, r)
        drawRoundRect(Brush.verticalGradient(listOf(m.tileTop.copy(alpha = tile), m.tileBottom.copy(alpha = tile)), startY = cap.top, endY = cap.bottom), tl, sz, r)
        if (pressed || lit) drawRoundRect(lerp(m.rim ?: m.light, accent, 0.5f).copy(alpha = if (pressed) 0.38f else 0.16f), tl, sz, r)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(m.light, accent, 0.35f).copy(alpha = 0.6f), m.dark.copy(alpha = 0.25f)), startY = cap.top, endY = cap.bottom),
            tl, sz, r, style = Stroke(1f * d),
        )
    } else {
        drawRoundRect(Color.Black.copy(alpha = 0.3f * skin.top.alpha.coerceAtLeast(0.3f)), tl + Offset(0f, 2f * d), sz, r)
        drawRoundRect(Brush.verticalGradient(listOf(skin.top, skin.bottom), startY = cap.top, endY = cap.bottom), tl, sz, r)
        if (pressed || lit) drawRoundRect(skin.rim.copy(alpha = if (pressed) 0.4f else 0.18f), tl, sz, r)
        drawRoundRect(skin.rim.copy(alpha = 0.7f * skin.rim.alpha), tl, sz, r, style = Stroke(1f * d))
    }
}

/** An upward arrow: outlined when off, filled for one capital, filled and underlined for caps lock. */
private fun DrawScope.drawShiftArrow(brush: Brush, shift: ShiftState, s: Float) {
    val arrow = Path().apply {
        moveTo(s * 0.5f, s * 0.08f)
        lineTo(s * 0.92f, s * 0.5f)
        lineTo(s * 0.68f, s * 0.5f)
        lineTo(s * 0.68f, s * 0.76f)
        lineTo(s * 0.32f, s * 0.76f)
        lineTo(s * 0.32f, s * 0.5f)
        lineTo(s * 0.08f, s * 0.5f)
        close()
    }
    if (shift == ShiftState.OFF) drawPath(arrow, brush, style = Stroke(s * 0.08f, join = StrokeJoin.Round)) else drawPath(arrow, brush)
    if (shift == ShiftState.LOCK) drawRect(brush, topLeft = Offset(s * 0.32f, s * 0.86f), size = Size(s * 0.36f, s * 0.1f))
}

/** The return arrow: down, then left. */
private fun DrawScope.drawEnterArrow(c: Offset, brush: Brush, d: Float) {
    val s = 9f * d
    val path = Path().apply {
        moveTo(c.x + s, c.y - s)
        lineTo(c.x + s, c.y + s * 0.3f)
        lineTo(c.x - s, c.y + s * 0.3f)
    }
    drawPath(path, brush, style = Stroke(2f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(brush, Offset(c.x - s, c.y + s * 0.3f), Offset(c.x - s * 0.45f, c.y - s * 0.25f), strokeWidth = 2f * d, cap = StrokeCap.Round)
    drawLine(brush, Offset(c.x - s, c.y + s * 0.3f), Offset(c.x - s * 0.45f, c.y + s * 0.85f), strokeWidth = 2f * d, cap = StrokeCap.Round)
}

/** The bubble over a held key that shows its letter big. */
private fun DrawScope.drawKeyBubble(cell: Cell, text: String, skin: KeySkin, measurer: TextMeasurer) {
    val d = density
    val c = cell.cap.center
    val w = maxOf(48f * d, cell.cap.width + 8f * d)
    val h = 56f * d
    val left = (c.x - w / 2f).coerceIn(2f * d, (size.width - w - 2f * d).coerceAtLeast(2f * d))
    val top = (cell.cap.top - h - 4f * d).coerceAtLeast(2f * d)
    bubbleBox(Rect(left, top, left + w, top + h), skin)
    centered(measurer, text, TextStyle(brush = skin.textBrush, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = skin.family), Rect(left, top, left + w, top + h))
}

/** The accents and numbers a held key offers, the chosen one lit. */
private fun DrawScope.drawAlts(cell: Cell, alts: List<String>, sel: Int, skin: KeySkin, measurer: TextMeasurer, right: Float) {
    if (alts.isEmpty()) return
    val d = density
    val box = altBox(cell, alts.size, right, d)
    bubbleBox(box, skin)
    val w = box.width / alts.size
    alts.forEachIndexed { i, a ->
        val slot = Rect(box.left + i * w, box.top, box.left + (i + 1) * w, box.bottom)
        if (i == sel) drawRoundRect(skin.accent.copy(alpha = 0.55f), slot.topLeft + Offset(2f * d, 3f * d), Size(slot.width - 4f * d, slot.height - 6f * d), CornerRadius(8f * d))
        centered(measurer, a, TextStyle(brush = skin.textBrush, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = skin.family), slot)
    }
}

private fun DrawScope.bubbleBox(box: Rect, skin: KeySkin) {
    val d = density
    val r = CornerRadius(skin.corner(box, d).coerceAtLeast(10f * d).coerceAtMost(box.minDimension / 2f))
    val m = skin.material
    val accent = skin.accent
    drawRoundRect(Color.Black.copy(alpha = 0.45f), box.topLeft + Offset(0f, 3f * d), box.size, r)
    if (skin.world) {
        drawRoundRect(Brush.verticalGradient(listOf(m.tileTop, m.tileBottom), startY = box.top, endY = box.bottom), box.topLeft, box.size, r)
        drawRoundRect(accent.copy(alpha = 0.18f), box.topLeft, box.size, r)
        drawRoundRect(lerp(m.light, accent, 0.5f), box.topLeft, box.size, r, style = Stroke(1.5f * d))
    } else {
        // See-through keys get a solid bubble, so its letter reads over anything.
        val solid = skin.top.alpha >= 0.5f
        val top = if (solid) skin.top.copy(alpha = 1f) else if (skin.text.luminance() > 0.5f) Color(0xFF2A2D36) else Color(0xFFF2F3F6)
        val bottom = if (solid) skin.bottom.copy(alpha = 1f) else if (skin.text.luminance() > 0.5f) Color(0xFF1A1C22) else Color(0xFFDDE0E6)
        drawRoundRect(Brush.verticalGradient(listOf(top, bottom), startY = box.top, endY = box.bottom), box.topLeft, box.size, r)
        drawRoundRect(if (skin.rim.alpha > 0.3f) skin.rim.copy(alpha = 1f) else skin.text.copy(alpha = 0.5f), box.topLeft, box.size, r, style = Stroke(1.5f * d))
    }
}

/**
 * Where the buddy is and what it's doing, in the keyboard's own coordinates. Plain fields: the
 * overlay redraws every frame and reads them there.
 */
private class KeyStage {
    var d = 1f

    /** Home: where the buddy sits on the space bar, feet first. */
    var home = Offset.Unspecified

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

    fun pressed(t: Float) {
        lastPress = t
        recent[recentN.mod(recent.size)] = t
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

    /** Where the buddy's feet are at [t]; unspecified before the space bar is laid out. */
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
    val f = stage.feet(t)
    if (!f.isSpecified) return
    val d = density
    val hopping = stage.hopping(t)
    val napping = private || (idle > 20f && stage.atHome(t))
    val sinceLand = t - (stage.hopT + stage.hopDur)
    val land = if (!hopping && !stage.walking && sinceLand in 0f..0.14f) 1f - sinceLand / 0.14f else 0f
    val chomp = (t - stage.chompT).let { if (it in 0f..0.3f) abs(sin(it / 0.3f * PI.toFloat() * 2f)) else 0f }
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
        val at = Offset(c[0] + c[2] * age, c[1] + c[3] * age + 260f * d * age * age)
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
