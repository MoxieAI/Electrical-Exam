package com.aether.launcher.ui.overlay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.aether.launcher.ui.os.osStatusBarPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.CardEnter
import com.aether.launcher.data.CardExit
import com.aether.launcher.data.CardIcon
import com.aether.launcher.data.CardIdle
import com.aether.launcher.data.CardLook
import com.aether.launcher.data.CardSkin
import com.aether.launcher.data.CardTint
import com.aether.launcher.data.exitFor
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.system.NotificationCard
import com.aether.launcher.ui.fx.drawBow
import com.aether.launcher.ui.fx.drawClaw
import com.aether.launcher.ui.fx.drawRune
import com.aether.launcher.ui.fx.twinklePath
import com.aether.launcher.ui.fx.HoliColors
import com.aether.launcher.ui.fx.KenteColors
import com.aether.launcher.ui.fx.diya
import com.aether.launcher.ui.fx.gelt
import com.aether.launcher.ui.fx.glow as fxGlow
import com.aether.launcher.ui.fx.heartOf
import com.aether.launcher.ui.fx.kenteBand
import com.aether.launcher.ui.fx.pumpkin
import com.aether.launcher.ui.fx.rangoli
import com.aether.launcher.ui.keyboard.reducedMotion
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.rememberTilt
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.themed
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** The card skin a theme wears when the setting is "Match the world". */
fun cardSkinFor(skin: CardSkin, theme: ThemeMode): CardSkin = if (skin != CardSkin.AUTO) skin else when (theme) {
    ThemeMode.ARCANE -> CardSkin.SCROLL
    ThemeMode.RADAR -> CardSkin.DOSSIER
    ThemeMode.BLUEPRINT -> CardSkin.GRAPH
    ThemeMode.SPARKLE -> CardSkin.SPARKLE
    ThemeMode.SILK -> CardSkin.SATIN
    ThemeMode.SHATTER -> CardSkin.SHARD
    ThemeMode.TOON -> CardSkin.COMIC
    ThemeMode.ZINE -> CardSkin.ZINE
    ThemeMode.GOTHIC -> CardSkin.GOTHIC
    ThemeMode.HARVEST -> CardSkin.TOMBSTONE
    ThemeMode.HOLI -> CardSkin.POWDER
    ThemeMode.VALENTINE -> CardSkin.LOVE_LETTER
    ThemeMode.WINTER_NIGHT -> CardSkin.GIFT_TAG
    ThemeMode.DIWALI -> CardSkin.RANGOLI
    ThemeMode.HANUKKAH -> CardSkin.STARLIT
    ThemeMode.KWANZAA -> CardSkin.KENTE
    ThemeMode.LUNAR -> CardSkin.RED_ENVELOPE
    ThemeMode.ORRERY, ThemeMode.STARGAZE -> CardSkin.STARLIT
    ThemeMode.ATLAS -> CardSkin.DOSSIER
    ThemeMode.CIRCUIT -> CardSkin.GRAPH
    ThemeMode.DUNES -> CardSkin.SCROLL
    ThemeMode.DINER -> CardSkin.SPARKLE
    else -> CardSkin.GLASS
}

/** Text colors and words for each skin. */
private class Skin(val title: Color, val body: Color, val meta: Color, val heading: String, val empty: String)

private fun skinOf(skin: CardSkin) = when (skin) {
    CardSkin.SCROLL -> Skin(Color(0xFF3B2410), Color(0xFF4E3418), Color(0xFF8A6430), "Scrolls", "No scrolls today. The tower is quiet.")
    CardSkin.DOSSIER -> Skin(Color(0xFFF2EDD5), Color(0xFFD8D2B4), Color(0xFFB5A642), "Intel", "No new intel. All quiet on the front.")
    CardSkin.GRAPH -> Skin(Color(0xFF16305C), Color(0xFF2A4A80), Color(0xFF5A7AB0), "Proofs", "Inbox = 0. Q.E.D.")
    CardSkin.SPARKLE -> Skin(Color.White, Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.8f), "Sparkle mail", "No new sparkles yet!")
    CardSkin.SATIN -> Skin(Color(0xFF6A1238), Color(0xFF7E2A4E), Color(0xFFB0577E), "Love notes", "Nothing new, gorgeous.")
    CardSkin.SHARD -> Skin(Color.White, Color(0xFFE0E0E0), Color(0xFFFF6B7F), "DAMAGE REPORT", "Nothing. Silence.")
    CardSkin.COMIC -> Skin(Color(0xFF111111), Color(0xFF222222), Color(0xFF5A5A5A), "Panels", "Nothing to see here, folks!")
    CardSkin.ZINE -> Skin(Color(0xFF111111), Color(0xFF2A2A2A), Color(0xFF7A2A5A), "Flyers", "No flyers. Go make some noise.")
    CardSkin.GOTHIC -> Skin(Color(0xFFEADCFF), Color(0xFFD5C4EE), Color(0xFFB79BD8), "Whispers", "Only silence, and the bats.")
    CardSkin.TOMBSTONE -> Skin(Color(0xFFEDE8F5), Color(0xFFC8C2D4), Color(0xFFFF9A3D), "Haunted mail", "No ghosts in the mailbox... yet.")
    CardSkin.POWDER -> Skin(Color(0xFF2A1040), Color(0xFF4A2A5A), Color(0xFFB0306A), "Color drops", "Nothing new. Go throw some color!")
    CardSkin.LOVE_LETTER -> Skin(Color(0xFF7A0A2A), Color(0xFF8A2A44), Color(0xFFC0506E), "Love letters", "No letters yet. Someone's thinking of you.")
    CardSkin.GIFT_TAG -> Skin(Color.White, Color(0xFFFFE0E0), Color(0xFFFFD36B), "Gift tags", "Nothing under the tree yet.")
    CardSkin.RANGOLI -> Skin(Color(0xFFFFE8B0), Color(0xFFF5D8C0), Color(0xFFFFB020), "Lamps lit", "All calm. Happy Diwali!")
    CardSkin.STARLIT -> Skin(Color.White, Color(0xFFD9E6FF), Color(0xFF8CC8FF), "Eight nights", "Quiet tonight. Let the candles glow.")
    CardSkin.KENTE -> Skin(Color(0xFFFFF0D8), Color(0xFFEAD8C0), Color(0xFFFFB830), "Habari gani?", "All clear. Harambee!")
    CardSkin.RED_ENVELOPE -> Skin(Color(0xFFFFE8A8), Color(0xFFFFD8C8), Color(0xFFFFC23D), "Red envelopes", "No envelopes yet. Good fortune is coming.")
    CardSkin.GLASS, CardSkin.AUTO -> Skin(Color.White, Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.6f), "Notifications", "All clear.")
}

/** "now", "5m", "2h", "3d". */
fun timeAgo(time: Long, now: Long = System.currentTimeMillis()): String {
    val min = ((now - time) / 60_000L).coerceAtLeast(0L)
    return when {
        min < 1 -> "now"
        min < 60 -> "${min}m"
        min < 60 * 24 -> "${min / 60}h"
        else -> "${min / (60 * 24)}d"
    }
}

/**
 * Aether's own notification center: pull down on the home screen to open it. Cards wear the
 * world's skin; tap one to open it, swipe it sideways to dismiss it, or clear them all.
 */
@Composable
fun NotificationPanel(
    open: Boolean,
    cards: List<NotificationCard>,
    skin: CardSkin,
    accent: Color,
    hasAccess: Boolean,
    appFor: (String) -> AppInfo?,
    onOpenCard: (NotificationCard, Offset) -> Unit,
    onDismissCard: (NotificationCard, Offset) -> Unit,
    onArrive: (Offset) -> Unit,
    onClearAll: () -> Unit,
    controlsLabel: String,
    onControls: () -> Unit,
    onGrantAccess: () -> Unit,
    onClose: () -> Unit,
    style: CardLook = CardLook(),
) {
    BackHandler(enabled = open, onBack = onClose)
    val look = skinOf(skin)
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 4 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { -it / 4 },
    ) {
        val scope = rememberCoroutineScope()
        val moving = rememberCardMotion(style, skin)
        val bursts = remember { CardBursts() }
        val pull = remember { Animatable(0f) }
        val density = LocalDensity.current
        var clearing by remember { mutableStateOf(false) }
        val opened = remember { System.currentTimeMillis() }
        // Up puts the panel away; pulling down again opens the controls, like a phone's shade.
        // The pull down only stretches a little, with resistance. The finger's travel is kept
        // here, so a fast flick is judged by where it went, not by how far the panel had managed
        // to follow. A pull that starts on the cards counts too, once the list can't use it.
        val close by rememberUpdatedState(onClose)
        val controls by rememberUpdatedState(onControls)
        val shade = remember(density) {
            PanelShade(
                scope, pull,
                stretch = with(density) { 60.dp.toPx() },
                far = with(density) { 70.dp.toPx() },
                nudge = with(density) { 16.dp.toPx() },
                onClose = { close() },
                onControls = { controls() },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.66f), Color.Black.copy(alpha = 0.5f))))
                // A tap on empty space puts it away. Not clickable(): that would fold every card
                // and button into one big button for screen readers.
                .pointerInput(Unit) { detectTapGestures(onTap = { close() }) }
                .nestedScroll(shade)
                .draggable(
                    rememberDraggableState { dy -> shade.follow(dy) },
                    Orientation.Vertical,
                    onDragStopped = { v -> shade.release(v) },
                )
                .graphicsLayer { translationY = pull.value },
        ) {
            Column(Modifier.fillMaxSize().osStatusBarPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp, start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // The heading shrinks to fit (some world fonts are wide or tall); the buttons never move off screen.
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            look.heading,
                            style = TextStyle(
                                color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp,
                                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                            ).themed,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 26.sp),
                            modifier = Modifier.weight(1f, fill = false).semantics { contentDescription = "Notification center" },
                        )
                        if (cards.isNotEmpty()) {
                            Box(
                                Modifier.padding(start = 8.dp, end = 8.dp).background(accent.copy(alpha = 0.28f), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
                            ) { BasicText("${cards.size}", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1) }
                        }
                    }
                    PanelButton(controlsLabel, accent) { onControls() }
                    if (cards.any { it.clearable }) {
                        Spacer(Modifier.width(8.dp))
                        PanelButton("Clear all", accent) {
                            if (!clearing) {
                                clearing = true
                                scope.launch {
                                    delay(cards.size.coerceAtMost(10) * 45L + maxOf(280L, holdFor(moving.exit)))
                                    onClearAll()
                                    clearing = false
                                }
                            }
                        }
                    }
                }
                when {
                    !hasAccess -> AccessCard(skin, look, accent, onGrantAccess)
                    cards.isEmpty() -> EmptyCard(skin, look)
                    else -> LazyColumn(
                        Modifier.weight(1f, fill = false).padding(bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        itemsIndexed(cards, key = { _, c -> c.key }) { index, card ->
                            SwipeCard(
                                card = card,
                                index = index,
                                skin = skin,
                                look = look,
                                accent = accent,
                                app = appFor(card.packageName),
                                fresh = card.time > opened - 10_000L,
                                clearing = clearing,
                                motion = moving,
                                bursts = bursts,
                                onOpen = onOpenCard,
                                onDismiss = onDismissCard,
                                onArrive = onArrive,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
            // A grab bar: swipe up anywhere to put the panel away.
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp).size(44.dp, 5.dp).background(Color.White.copy(alpha = 0.4f), CircleShape))
            // Cards going away: shattering, burning, bursting, over everything.
            CardBurstLayer(bursts, Modifier.fillMaxSize())
        }
    }
}

/**
 * The panel's pull: the finger's travel, how far the panel follows it, and what a release does.
 * Drags on the panel itself come in through [follow] and [release]; drags that start on the cards
 * come in as nested scroll, and only the part the list can't use moves the panel. A swipe that
 * scrolled the list never also closes the panel or opens the controls: reading down to the end
 * and running out of cards keeps it open. A fresh swipe at the end does it, like a phone's shade.
 */
private class PanelShade(
    private val scope: CoroutineScope,
    private val pull: Animatable<Float, *>,
    private val stretch: Float,
    private val far: Float,
    private val nudge: Float,
    private val onClose: () -> Unit,
    private val onControls: () -> Unit,
) : NestedScrollConnection {
    private var travel = 0f

    /** This swipe has scrolled the list. */
    private var scrolled = false

    fun follow(dy: Float) {
        if (!dy.isFinite()) return
        travel += dy
        val shown = if (travel > 0f) (travel * 0.35f).coerceAtMost(stretch) else travel
        scope.launch { pull.snapTo(shown) }
    }

    /** Lets go at [v] px/s. True if that closed the panel or opened the controls. */
    fun release(v: Float): Boolean {
        val k = travel
        travel = 0f
        val acted = when {
            k < -far || (k < -nudge && v < -1800f) -> { onClose(); true }
            k * 0.35f > far * 0.5f || (k > nudge && v > 1800f) -> { onControls(); true }
            else -> false
        }
        scope.launch { pull.animateTo(0f, spring()) }
        return acted
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // Turning back after a pull unwinds the pull before the list scrolls again.
        if (source != NestedScrollSource.UserInput || travel == 0f) return Offset.Zero
        val take = when {
            travel > 0f && available.y < 0f -> maxOf(available.y, -travel)
            travel < 0f && available.y > 0f -> minOf(available.y, -travel)
            else -> return Offset.Zero
        }
        follow(take)
        return Offset(0f, take)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (consumed.y != 0f && travel == 0f) scrolled = true
        if (available.y == 0f || scrolled) return Offset.Zero
        follow(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (travel == 0f) return Velocity.Zero
        return if (release(available.y)) available else Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        scrolled = false
        return Velocity.Zero
    }
}

@Composable
private fun PanelButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1, softWrap = false) }
}

/**
 * How cards move here: their look, how they go, and the phone's tilt. With the phone's
 * animations turned off they fade in, sit still and slide away.
 */
private class CardMotion(val style: CardLook, val exit: CardExit, val tilt: State<Offset>)

@Composable
private fun rememberCardMotion(style: CardLook, skin: CardSkin): CardMotion {
    val context = LocalContext.current
    val calm = remember(context) { reducedMotion(context) }
    val moves = if (calm) style.copy(enter = CardEnter.FADE, idle = CardIdle.STILL, tilt = false, shine = false) else style
    val tilt = rememberTilt(moves.tilt)
    val exit = if (calm) CardExit.FLING else exitFor(style.exit, skin)
    return remember(moves, exit, tilt) { CardMotion(moves, exit, tilt) }
}

/** A card's own color: the world's accent, its app's color, or the one picked. */
private fun cardTone(tint: CardTint, accent: Color, app: AppInfo?): Color = when (tint) {
    CardTint.OWN -> accent
    CardTint.APP -> app?.accent ?: accent
    else -> tint.argb?.let { Color(it) } ?: accent
}

/** How long until a notification has faded back as far as it goes, with "Older ones fade". */
private const val AGE_SPAN = 6f * 60f * 60f * 1000f

private fun enterSpec(enter: CardEnter): AnimationSpec<Float> = when (enter) {
    CardEnter.POP -> spring(dampingRatio = 0.45f, stiffness = 300f)
    CardEnter.SWING -> spring(dampingRatio = 0.5f, stiffness = 220f)
    CardEnter.FADE -> tween(320)
    else -> spring(dampingRatio = 0.62f, stiffness = 320f)
}

@Composable
private fun SwipeCard(
    card: NotificationCard,
    index: Int,
    skin: CardSkin,
    look: Skin,
    accent: Color,
    app: AppInfo?,
    fresh: Boolean,
    clearing: Boolean,
    motion: CardMotion,
    bursts: CardBursts,
    onOpen: (NotificationCard, Offset) -> Unit,
    onDismiss: (NotificationCard, Offset) -> Unit,
    onArrive: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = motion.style
    val offset = remember { Animatable(0f) }
    // The finger's part of the offset, applied the moment it moves; the Animatable takes over on release.
    var dragX by remember { mutableFloatStateOf(0f) }
    val appear = remember { Animatable(0f) }
    val sheen = remember { Animatable(0f) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    var width by remember { mutableFloatStateOf(1080f) }
    var gone by remember { mutableStateOf(false) }
    val picture = rememberGraphicsLayer()
    val time = LocalAnimTime.current
    val tone = cardTone(style.tint, accent, app)
    val old = remember(card.time, style.age) { if (style.age) ((System.currentTimeMillis() - card.time) / AGE_SPAN).coerceIn(0f, 1f) else 0f }
    LaunchedEffect(card.key, style.enter) {
        delay(index.coerceAtMost(8) * 45L)
        appear.animateTo(1f, enterSpec(style.enter))
        if (fresh && bounds != Rect.Zero) onArrive(bounds.center)
        if (fresh && style.shine) sheen.animateTo(1f, tween(900))
    }

    /** Sends the card off: flung aside, or in a burst drawn from a picture of it. */
    suspend fun leave(dir: Float) {
        if (gone) return
        if (motion.exit == CardExit.FLING) {
            offset.animateTo(dir * width * 1.4f, tween(200))
        } else {
            // A picture of the card for the pieces; a moment at most, else plain pieces.
            val shot = try {
                withTimeoutOrNull(SNAPSHOT_WAIT) { picture.toImageBitmap() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            bursts.add(CardBurst(motion.exit, bounds.translate(offset.value + dragX, 0f), shot, tone, card.key.hashCode()))
        }
        gone = true
    }

    LaunchedEffect(clearing) {
        if (clearing && card.clearable) {
            delay(index.coerceAtMost(10) * 45L)
            leave(if (index % 2 == 0) 1f else -1f)
        }
    }
    val lean = remember(card.key) { if (skin == CardSkin.ZINE) (Random(card.key.hashCode()).nextFloat() - 0.5f) * 3f else 0f }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val squish by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "squish")
    val k = style.text.scale
    Box(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                bounds = it.boundsInRoot()
                width = it.size.width.toFloat()
            }
            // The card's layer reaches past the card, so a fading card keeps its glow and the bits of its style that stick out.
            .layout { measurable, constraints ->
                val room = CARD_ROOM.roundToPx()
                val inner = measurable.measure(constraints.offset(room * 2, room * 2))
                layout((inner.width - room * 2).coerceAtLeast(0), (inner.height - room * 2).coerceAtLeast(0)) { inner.place(-room, -room) }
            }
            .graphicsLayer {
                val x = offset.value + dragX
                val a = appear.value
                var tx = x
                var ty = 0f
                var s = squish * (1f - 0.04f * old)
                var rx = 0f
                var rz = lean + x / width.coerceAtLeast(1f) * 10f
                val fade = when (style.enter) {
                    CardEnter.DROP -> {
                        ty += (1f - a) * -36.dp.toPx()
                        s *= 0.92f + 0.08f * a
                        a
                    }
                    CardEnter.POP -> {
                        s *= a.coerceAtLeast(0f)
                        a * 1.5f
                    }
                    CardEnter.SLIDE -> {
                        tx += (1f - a) * width * 0.7f * (if (index % 2 == 0) -1f else 1f)
                        a
                    }
                    CardEnter.FLIP -> {
                        rx += (1f - a) * 90f
                        a * 1.4f
                    }
                    CardEnter.SWING -> {
                        rx += (1f - a) * -100f
                        a * 1.6f
                    }
                    CardEnter.ZOOM -> {
                        s *= 1.35f - 0.35f * a
                        a
                    }
                    CardEnter.FADE -> a
                }
                val phase = index * 0.9f
                when (style.idle) {
                    CardIdle.FLOAT -> ty += sin(time.value * 1.7f + phase) * 2.5.dp.toPx()
                    CardIdle.BREATHE -> s *= 1f + 0.012f * sin(time.value * 1.5f + phase)
                    CardIdle.SWAY -> rz += sin(time.value * 1.3f + phase) * 1.1f
                    else -> Unit
                }
                val tilt = if (style.tilt) motion.tilt.value else Offset.Zero
                translationX = tx
                translationY = ty
                scaleX = s
                scaleY = s
                rotationX = rx - tilt.y * 5f
                rotationY = tilt.x * 7f
                rotationZ = rz
                cameraDistance = 14f * density
                transformOrigin = if (style.enter == CardEnter.SWING) TransformOrigin(0.5f, CARD_ROOM.toPx() / size.height.coerceAtLeast(1f)) else TransformOrigin.Center
                alpha = if (gone) 0f else (fade.coerceIn(0f, 1f) * (1f - abs(x) / (width * 1.2f)) * (1f - 0.4f * old)).coerceIn(0f, 1f)
            }
            .padding(CARD_ROOM)
            .drawBehind {
                val strength = when {
                    style.glow -> 1f
                    style.idle == CardIdle.PULSE -> 0.7f
                    else -> 0f
                }
                if (strength > 0f) {
                    val pulse = if (style.idle == CardIdle.PULSE) 0.55f + 0.45f * sin(time.value * 2.4f + index * 0.9f) else 1f
                    drawGlow(tone, strength * pulse)
                }
            }
            .drawWithContent {
                val shimmer = if (style.idle == CardIdle.SHIMMER) ((time.value + index * 0.35f) % SHIMMER_EVERY) / SHIMMER_TAKES else -1f
                val shine = sheen.value
                val shining = shine > 0f && shine < 1f
                if (shimmer !in 0f..1f && !shining) {
                    drawContent()
                    return@drawWithContent
                }
                // Light sweeping across goes on a layer of the card's own, so it lands only on the card.
                val room = CARD_ROOM.toPx()
                drawIntoCanvas { it.saveLayer(Rect(-room, -room, size.width + room, size.height + room), Paint()) }
                drawContent()
                if (shimmer in 0f..1f) drawSweep(shimmer, 0.32f)
                if (shining) {
                    drawRect(tone.copy(alpha = 0.45f * (1f - shine)), blendMode = BlendMode.SrcAtop)
                    drawSweep(shine, 0.6f)
                }
                drawIntoCanvas { it.restore() }
            }
            // A picture of the card as it is, for the bursts to break apart.
            .drawWithContent {
                picture.record { this@drawWithContent.drawContent() }
                drawLayer(picture)
            }
            .draggable(
                rememberDraggableState { dx -> dragX += if (card.clearable) dx else dx * 0.25f },
                Orientation.Horizontal,
                enabled = !gone,
                onDragStarted = { offset.stop() },
                onDragStopped = { v ->
                    offset.snapTo(offset.value + dragX)
                    dragX = 0f
                    val away = card.clearable && (abs(offset.value) > width * 0.35f || abs(v) > 1500f)
                    if (away) {
                        val at = bounds.center
                        leave(if (offset.value + v * 0.1f >= 0f) 1f else -1f)
                        // Its place stays open while it goes, then the cards below close up; going even if the panel shuts meanwhile.
                        withContext(NonCancellable) {
                            delay(holdFor(motion.exit))
                            onDismiss(card, at)
                        }
                    } else {
                        offset.animateTo(0f, spring(dampingRatio = 0.6f))
                    }
                },
            )
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = !gone) { onOpen(card, bounds.center) }
            .semantics { contentDescription = "Notification from ${app?.label ?: card.packageName.substringAfterLast('.')}: ${card.title}" },
    ) {
        SkinnedCard(skin, tone, seed = card.key.hashCode(), wash = if (style.tint == CardTint.OWN) null else tone, fill = style.fill.alpha) {
            Row(verticalAlignment = Alignment.Top) {
                if (style.icon != CardIcon.HIDDEN) AppBadge(app, card.packageName, tone, style.icon)
                Column(Modifier.padding(start = if (style.icon == CardIcon.HIDDEN) 0.dp else 12.dp).weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            (app?.label ?: card.packageName.substringAfterLast('.')).let { if (skin == CardSkin.SHARD || skin == CardSkin.DOSSIER) it.uppercase() else it },
                            style = TextStyle(color = look.meta, fontSize = 11.5.sp * k, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp).themed,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                        )
                        BasicText("  ·  " + timeAgo(card.time), style = TextStyle(color = look.meta, fontSize = 11.5.sp * k).themed)
                    }
                    if (card.title.isNotBlank()) {
                        BasicText(
                            card.title,
                            style = TextStyle(color = look.title, fontSize = 15.5.sp * k, fontWeight = FontWeight.Bold).themed,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    if (card.text.isNotBlank()) {
                        BasicText(
                            card.text,
                            style = TextStyle(color = look.body, fontSize = 13.5.sp * k, lineHeight = 18.sp * k).themed,
                            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Room around a card for its glow and for styles that reach past it: tabs, tape and twine. */
private val CARD_ROOM = 24.dp

/** How long a card's place stays open while it goes, milliseconds: most of its effect, none for a fling. */
private fun holdFor(exit: CardExit): Long = (lifeOf(exit) * 750f).toLong()

/** The longest a card's picture is waited for as it goes, milliseconds. */
private const val SNAPSHOT_WAIT = 250L

/** Shimmer: a sweep of light every few seconds, taking a little over one. */
private const val SHIMMER_EVERY = 4f
private const val SHIMMER_TAKES = 1.3f

/** A soft glow around the card in [color]. */
private fun DrawScope.drawGlow(color: Color, strength: Float) {
    val d = density
    for (i in 1..4) {
        val grow = i * 3f * d
        drawRoundRect(
            color.copy(alpha = (0.26f * (1f - i / 5f) * strength).coerceIn(0f, 1f)),
            topLeft = Offset(-grow, -grow),
            size = Size(size.width + grow * 2f, size.height + grow * 2f),
            cornerRadius = CornerRadius(20f * d + grow),
            style = Stroke(3.2f * d),
        )
    }
}

/** A band of light across the card, [q] of the way over, landing only on the card. */
private fun DrawScope.drawSweep(q: Float, strength: Float) {
    val band = 70f * density
    val x = -band + (size.width + band * 2f) * q
    val a = (strength * sin(q * PI.toFloat())).coerceIn(0f, 1f)
    drawRect(
        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = a), Color.Transparent), start = Offset(x - band, 0f), end = Offset(x + band, size.height)),
        blendMode = BlendMode.SrcAtop,
    )
}

/**
 * One card in [skin] and [style], for the settings: it comes in and moves as cards will, and
 * goes away with Play or a swipe, then comes back.
 */
@Composable
internal fun CardLookPreview(skin: CardSkin, accent: Color, style: CardLook, modifier: Modifier = Modifier) {
    val motion = rememberCardMotion(style, skin)
    val bursts = remember { CardBursts() }
    var round by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(leaving) {
        if (leaving) {
            delay(1300)
            round++
            leaving = false
        }
    }
    Column(modifier) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            key(round, motion.style.enter) {
                val card = remember {
                    NotificationCard("preview-$round", "com.example.messages", "Sam", "Running late, save me a seat!", System.currentTimeMillis(), clearable = true, autoCancel = true, intent = null)
                }
                SwipeCard(
                    card = card, index = 0, skin = skin, look = skinOf(skin), accent = accent, app = null, fresh = true, clearing = leaving,
                    motion = motion, bursts = bursts, onOpen = { _, _ -> }, onDismiss = { _, _ -> leaving = true }, onArrive = {},
                )
            }
            CardBurstLayer(bursts, Modifier.matchParentSize())
        }
        SmallButton(if (leaving) "Coming back…" else "Play: swipe it away", accent) { leaving = true }
    }
}

@Composable
private fun AppBadge(app: AppInfo?, pkg: String, accent: Color, icon: CardIcon = CardIcon.ROUNDED) {
    val shape = if (icon == CardIcon.CIRCLE) CircleShape else RoundedCornerShape(11.dp)
    if (app != null && icon == CardIcon.CIRCLE) {
        // Icons come in the phone's own shape: a little larger, on a disc of their color, they fill the circle.
        Box(Modifier.size(38.dp).clip(shape).background(app.accent)) {
            Image(app.icon, contentDescription = null, modifier = Modifier.fillMaxSize().scale(CIRCLE_FILL))
        }
    } else if (app != null) {
        Image(app.icon, contentDescription = null, modifier = Modifier.size(38.dp).clip(shape))
    } else {
        Box(Modifier.size(38.dp).background(accent.copy(alpha = 0.35f), shape), contentAlignment = Alignment.Center) {
            BasicText(pkg.substringAfterLast('.').take(1).uppercase(), style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold).themed)
        }
    }
}

/** How much larger an icon is drawn to fill a round badge. */
private const val CIRCLE_FILL = 1.22f

@Composable
private fun EmptyCard(skin: CardSkin, look: Skin) {
    SkinnedCard(skin, Color.White, seed = 7) {
        BasicText(
            look.empty,
            style = TextStyle(color = look.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold).themed,
            modifier = Modifier.padding(vertical = 18.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun AccessCard(skin: CardSkin, look: Skin, accent: Color, onGrant: () -> Unit) {
    SkinnedCard(skin, accent, seed = 11) {
        Column {
            BasicText("Let Aether see your notifications", style = TextStyle(color = look.title, fontSize = 16.sp, fontWeight = FontWeight.Bold).themed)
            BasicText(
                "Turn on notification access to read, open and clear notifications here. They stay on your phone and are never stored or sent.",
                style = TextStyle(color = look.body, fontSize = 13.5.sp, lineHeight = 18.sp).themed,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
            Box(Modifier.clip(RoundedCornerShape(50)).background(accent).clickable(onClick = onGrant).padding(horizontal = 16.dp, vertical = 9.dp)) {
                BasicText("Allow access", style = TextStyle(color = Color(0xFF111318), fontSize = 14.sp, fontWeight = FontWeight.Bold).themed)
            }
        }
    }
}

/**
 * A card in [skin]: the backdrop is drawn behind [content], which is padded inside it, washed
 * with [wash] if there is one and [fill] solid.
 */
@Composable
private fun SkinnedCard(skin: CardSkin, accent: Color, seed: Int, wash: Color? = null, fill: Float = 1f, content: @Composable () -> Unit) {
    val pad = when (skin) {
        CardSkin.SCROLL -> PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 20.dp)
        CardSkin.COMIC -> PaddingValues(start = 16.dp, end = 20.dp, top = 18.dp, bottom = 18.dp)
        CardSkin.GOTHIC -> PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 16.dp)
        CardSkin.ZINE -> PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 16.dp)
        CardSkin.TOMBSTONE -> PaddingValues(start = 18.dp, end = 18.dp, top = 26.dp, bottom = 16.dp)
        CardSkin.KENTE -> PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp)
        CardSkin.LOVE_LETTER, CardSkin.RED_ENVELOPE -> PaddingValues(start = 18.dp, end = 44.dp, top = 18.dp, bottom = 18.dp)
        CardSkin.GIFT_TAG -> PaddingValues(start = 30.dp, end = 40.dp, top = 16.dp, bottom = 16.dp)
        else -> PaddingValues(16.dp)
    }
    Box(Modifier.fillMaxWidth().drawBehind { drawSkinned(skin, accent, seed, wash, fill) }.padding(pad)) { content() }
}

/** How strongly a picked color washes over a card's style. */
private const val WASH = 0.3f

/** How much of a picked color glass takes in. */
private const val GLASS_TINT = 0.2f

/** The skin, see-through by [fill] and washed in [wash], the wash landing only where the skin is. */
private fun DrawScope.drawSkinned(skin: CardSkin, accent: Color, seed: Int, wash: Color?, fill: Float) {
    if (wash == null && fill >= 1f) {
        drawSkin(skin, accent, seed)
        return
    }
    // Some skins reach a little past the card: tabs, tape and twine.
    val m = 24f * density
    val area = Rect(-m, -m, size.width + m, size.height + m)
    drawIntoCanvas { canvas ->
        canvas.saveLayer(area, Paint().apply { alpha = fill.coerceIn(0f, 1f) })
        // Glass is nearly clear, leaving a wash little to land on, so the color goes into the glass.
        if (wash != null && (skin == CardSkin.GLASS || skin == CardSkin.AUTO)) {
            drawRoundRect(wash.copy(alpha = GLASS_TINT), cornerRadius = CornerRadius(20f * density))
        }
        drawSkin(skin, accent, seed)
        if (wash != null) drawRect(wash.copy(alpha = WASH), topLeft = area.topLeft, size = area.size, blendMode = BlendMode.SrcAtop)
        canvas.restore()
    }
}

internal fun DrawScope.drawSkin(skin: CardSkin, accent: Color, seed: Int) {
    val d = density
    val w = size.width
    val h = size.height
    when (skin) {
        CardSkin.GLASS, CardSkin.AUTO -> {
            drawRoundRect(Color.White.copy(alpha = 0.1f), cornerRadius = CornerRadius(20f * d))
            drawRoundRect(Color.White.copy(alpha = 0.18f), cornerRadius = CornerRadius(20f * d), style = Stroke(1f * d))
            drawRoundRect(accent.copy(alpha = 0.7f), topLeft = Offset(0f, 14f * d), size = Size(3f * d, h - 28f * d), cornerRadius = CornerRadius(2f * d))
        }
        CardSkin.SCROLL -> {
            val roll = 9f * d
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF5E7C6), Color(0xFFE6CC97), Color(0xFFF0DDB0))), topLeft = Offset(6f * d, roll / 2f), size = Size(w - 12f * d, h - roll))
            // Burnt edges.
            drawRect(Color(0xFF8A5A20).copy(alpha = 0.25f), topLeft = Offset(6f * d, roll / 2f), size = Size(w - 12f * d, h - roll), style = Stroke(3f * d))
            for (y in listOf(0f, h - roll)) {
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD9B57A), Color(0xFFA8783A), Color(0xFFD9B57A)), startY = y, endY = y + roll), topLeft = Offset(0f, y), size = Size(w, roll), cornerRadius = CornerRadius(roll / 2f))
            }
            drawRune(seed, Offset(w - 22f * d, h / 2f), 22f * d, Color(0xFF8A5A20), 0.35f, 1.6f * d)
        }
        CardSkin.DOSSIER -> {
            drawRoundRect(Color(0xFF2F3B24), cornerRadius = CornerRadius(6f * d))
            drawRoundRect(Color(0xFF3E4C30), topLeft = Offset(14f * d, -6f * d), size = Size(70f * d, 12f * d), cornerRadius = CornerRadius(4f * d))
            drawRoundRect(Color(0xFFB5A642).copy(alpha = 0.6f), cornerRadius = CornerRadius(6f * d), style = Stroke(1f * d))
            rotate(-14f, pivot = Offset(w - 52f * d, 22f * d)) {
                drawRoundRect(Color(0xFFE04B3A).copy(alpha = 0.6f), topLeft = Offset(w - 92f * d, 12f * d), size = Size(80f * d, 20f * d), cornerRadius = CornerRadius(3f * d), style = Stroke(2f * d))
            }
            // Tape.
            drawRect(Color(0xFFE8E0B0).copy(alpha = 0.35f), topLeft = Offset(-6f * d, h - 20f * d), size = Size(36f * d, 12f * d))
        }
        CardSkin.GRAPH -> {
            drawRoundRect(Color(0xFFF4F8FF), cornerRadius = CornerRadius(10f * d))
            val gap = 12f * d
            var x = gap
            while (x < w) {
                drawLine(Color(0xFF3D7BD9).copy(alpha = 0.14f), Offset(x, 0f), Offset(x, h), strokeWidth = 0.8f * d)
                x += gap
            }
            var y = gap
            while (y < h) {
                drawLine(Color(0xFF3D7BD9).copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), strokeWidth = 0.8f * d)
                y += gap
            }
            drawLine(Color(0xFFE04B6A).copy(alpha = 0.55f), Offset(60f * d, 0f), Offset(60f * d, h), strokeWidth = 1.2f * d)
        }
        CardSkin.SPARKLE -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFF8AD0), Color(0xFFC29BFF), Color(0xFF8FD8FF)), start = Offset.Zero, end = Offset(w, h)), cornerRadius = CornerRadius(26f * d))
            drawRoundRect(Color.White.copy(alpha = 0.55f), cornerRadius = CornerRadius(26f * d), style = Stroke(1.5f * d))
            val tw = Path()
            for ((o, r) in listOf(Offset(w - 18f * d, 14f * d) to 7f, Offset(w - 34f * d, 26f * d) to 4f, Offset(14f * d, h - 12f * d) to 5f)) {
                drawPath(twinklePath(o, r * d, into = tw), Color.White, alpha = 0.95f)
            }
        }
        CardSkin.SATIN -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFE0EC), Color(0xFFFFB8D2), Color(0xFFFFD6E6)), start = Offset.Zero, end = Offset(w, h)), cornerRadius = CornerRadius(22f * d))
            drawRoundRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent), start = Offset(w * 0.2f, 0f), end = Offset(w * 0.5f, h)), cornerRadius = CornerRadius(22f * d))
            drawBow(Offset(w - 22f * d, 6f * d), 11f * d, Color(0xFFFF4F8E), 1f)
        }
        CardSkin.SHARD -> {
            val cut = 16f * d
            val p = Path().apply {
                moveTo(cut, 0f); lineTo(w, 0f); lineTo(w, h - cut); lineTo(w - cut, h); lineTo(0f, h); lineTo(0f, cut); close()
            }
            drawPath(p, Color(0xFF0D0D0D))
            drawPath(p, Color(0xFFFF2E4D).copy(alpha = 0.35f), style = Stroke(4f * d, join = StrokeJoin.Miter))
            drawPath(p, Color(0xFFFF2E4D), style = Stroke(1.2f * d, join = StrokeJoin.Miter))
            drawClaw(Offset(w - 34f * d, h / 2f), 46f * d, 1f, Color(0xFFFF2E4D), 0.28f, d)
        }
        CardSkin.COMIC -> {
            val shadow = 5f * d
            drawRect(Color.Black, topLeft = Offset(shadow, shadow), size = Size(w - shadow, h - shadow))
            drawRect(Color.White, size = Size(w - shadow, h - shadow))
            drawRect(Color(0xFFFFD84F), size = Size(w - shadow, 7f * d))
            drawRect(Color.Black, size = Size(w - shadow, h - shadow), style = Stroke(3f * d))
            // Halftone in the corner.
            var y = h - 34f * d
            while (y < h - shadow - 4f * d) {
                var x = w - 60f * d
                while (x < w - shadow - 4f * d) {
                    drawCircle(Color(0xFFFF6B6B).copy(alpha = 0.5f), radius = ((y - (h - 34f * d)) / (30f * d) * 2.6f + 0.4f) * d, center = Offset(x, y))
                    x += 7f * d
                }
                y += 7f * d
            }
        }
        CardSkin.ZINE -> {
            val rnd = Random(seed)
            val p = Path()
            val jag = 4f * d
            var x = 0f
            p.moveTo(0f, rnd.nextFloat() * jag)
            while (x < w) { x += 8f * d; p.lineTo(x.coerceAtMost(w), rnd.nextFloat() * jag) }
            var y = 0f
            while (y < h) { y += 8f * d; p.lineTo(w - rnd.nextFloat() * jag, y.coerceAtMost(h)) }
            while (x > 0f) { x -= 8f * d; p.lineTo(x.coerceAtLeast(0f), h - rnd.nextFloat() * jag) }
            while (y > 0f) { y -= 8f * d; p.lineTo(rnd.nextFloat() * jag, y.coerceAtLeast(0f)) }
            p.close()
            drawPath(p, Color(0xFFEDE6D6))
            // Photocopy specks and a tape strip.
            repeat(40) { drawRect(Color.Black.copy(alpha = 0.18f), topLeft = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h), size = Size(1.3f * d, 1.3f * d)) }
            rotate(-4f, pivot = Offset(w / 2f, 0f)) {
                drawRect(Color(0xFFFFF3A0).copy(alpha = 0.75f), topLeft = Offset(w / 2f - 36f * d, -8f * d), size = Size(72f * d, 18f * d))
            }
            drawRect(Color(0xFFFF2FA0), topLeft = Offset(0f, h - 4f * d), size = Size(w * 0.4f, 4f * d))
        }
        CardSkin.GOTHIC -> {
            val arch = 18f * d
            val p = Path().apply {
                moveTo(0f, arch)
                quadraticTo(w * 0.25f, arch * 0.2f, w / 2f, 0f)
                quadraticTo(w * 0.75f, arch * 0.2f, w, arch)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFF241030), Color(0xFF12061A))))
            drawPath(p, Color(0xFFC9A55A).copy(alpha = 0.6f), style = Stroke(1.2f * d))
            val inner = Path().apply {
                val i = 5f * d
                moveTo(i, arch + i * 0.6f)
                quadraticTo(w * 0.25f, arch * 0.2f + i, w / 2f, i)
                quadraticTo(w * 0.75f, arch * 0.2f + i, w - i, arch + i * 0.6f)
                lineTo(w - i, h - i); lineTo(i, h - i); close()
            }
            drawPath(inner, Color(0xFF8A6BB8).copy(alpha = 0.5f), style = Stroke(0.8f * d))
            drawCircle(radialBrush(listOf(Color(0xFFB0102A).copy(alpha = 0.25f), Color.Transparent), center = Offset(w / 2f, 0f), radius = 60f * d), radius = 60f * d, center = Offset(w / 2f, 0f))
        }
        else -> drawSeasonSkin(skin, seed)
    }
}

/** The seasonal card skins. */
private fun DrawScope.drawSeasonSkin(skin: CardSkin, seed: Int) {
    val d = density
    val w = size.width
    val h = size.height
    when (skin) {
        CardSkin.TOMBSTONE -> {
            // A rounded headstone with moss at its foot and a little pumpkin.
            val top = 22f * d
            val p = Path().apply {
                moveTo(0f, h)
                lineTo(0f, top)
                quadraticTo(0f, 0f, top, 0f)
                lineTo(w - top, 0f)
                quadraticTo(w, 0f, w, top)
                lineTo(w, h)
                close()
            }
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFF4A4A56), Color(0xFF2A2A33))))
            drawPath(p, Color(0xFF8A8A9A).copy(alpha = 0.5f), style = Stroke(1.2f * d))
            val rnd = Random(seed)
            repeat(5) {
                val x = rnd.nextFloat() * w
                val y = rnd.nextFloat() * h * 0.7f
                drawLine(Color.Black.copy(alpha = 0.25f), Offset(x, y), Offset(x + (rnd.nextFloat() - 0.5f) * 20f * d, y + 10f * d), strokeWidth = 1f * d)
            }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF3F6B22).copy(alpha = 0.6f)), startY = h - 14f * d, endY = h), topLeft = Offset(0f, h - 14f * d), size = Size(w, 14f * d))
            pumpkin(Offset(w - 22f * d, 20f * d), 11f * d, 0.85f, 0.9f, seed.mod(3))
        }
        CardSkin.POWDER -> {
            drawRoundRect(Color(0xFFFFFBF2), cornerRadius = CornerRadius(20f * d))
            val rnd = Random(seed)
            repeat(4) { i ->
                val c = HoliColors[(seed + i).mod(HoliColors.size)]
                val o = Offset(if (i % 2 == 0) rnd.nextFloat() * w * 0.25f else w - rnd.nextFloat() * w * 0.25f, rnd.nextFloat() * h)
                fxGlow(o, (30f + rnd.nextFloat() * 30f) * d, c, 0.5f)
                repeat(6) { drawCircle(c, radius = (1f + rnd.nextFloat() * 1.5f) * d, center = o + Offset((rnd.nextFloat() - 0.5f) * 60f * d, (rnd.nextFloat() - 0.5f) * 40f * d), alpha = 0.7f) }
            }
            drawRoundRect(HoliColors[seed.mod(HoliColors.size)].copy(alpha = 0.5f), cornerRadius = CornerRadius(20f * d), style = Stroke(1.5f * d))
        }
        CardSkin.LOVE_LETTER -> {
            // An envelope with its flap folded and a wax heart seal.
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFF4F0), Color(0xFFFFE0E6)), start = Offset.Zero, end = Offset(w, h)), cornerRadius = CornerRadius(8f * d))
            val ink = Color(0xFFE8A0B4)
            drawLine(ink, Offset(0f, 0f), Offset(w / 2f, h * 0.55f), strokeWidth = 1f * d)
            drawLine(ink, Offset(w, 0f), Offset(w / 2f, h * 0.55f), strokeWidth = 1f * d)
            drawLine(ink, Offset(0f, h), Offset(w * 0.4f, h * 0.45f), strokeWidth = 1f * d, alpha = 0.6f)
            drawLine(ink, Offset(w, h), Offset(w * 0.6f, h * 0.45f), strokeWidth = 1f * d, alpha = 0.6f)
            drawRoundRect(ink, cornerRadius = CornerRadius(8f * d), style = Stroke(1f * d))
            val seal = Offset(w - 24f * d, h / 2f)
            drawCircle(Color(0xFFC0102C), radius = 13f * d, center = seal)
            drawCircle(Color(0xFF8A0A1E), radius = 13f * d, center = seal, style = Stroke(1.5f * d))
            drawPath(heartOf(seal, 6.5f * d), Color(0xFFFF7A9A))
        }
        CardSkin.GIFT_TAG -> {
            // A red tag with a punched hole, twine and a gold ribbon with a bow.
            val notch = 18f * d
            val p = Path().apply {
                moveTo(notch, 0f); lineTo(w, 0f); lineTo(w, h); lineTo(notch, h); lineTo(0f, h / 2f); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFFC8141E), Color(0xFF8A0A12))))
            drawPath(p, Color(0xFFFFD36B).copy(alpha = 0.6f), style = Stroke(1.2f * d))
            drawCircle(Color(0xFF2A0A0A), radius = 4f * d, center = Offset(notch, h / 2f))
            drawCircle(Color(0xFFFFD36B), radius = 4f * d, center = Offset(notch, h / 2f), style = Stroke(1.2f * d))
            drawLine(Color(0xFFE8D2A0), Offset(notch, h / 2f), Offset(-6f * d, h / 2f - 18f * d), strokeWidth = 1.5f * d)
            drawRect(Color(0xFFFFD36B), topLeft = Offset(w - 26f * d, 0f), size = Size(10f * d, h))
            drawBow(Offset(w - 21f * d, 14f * d), 12f * d, Color(0xFFFFD36B), 1f)
            // A sprig of holly.
            for (s in listOf(-1f, 1f)) drawOval(Color(0xFF1F8A4A), topLeft = Offset(w - 60f * d + s * 7f * d - 6f * d, h - 18f * d), size = Size(12f * d, 6f * d))
            for (i in 0..2) drawCircle(Color(0xFFFF3B3B), radius = 2.5f * d, center = Offset(w - 60f * d + (i - 1) * 4f * d, h - 18f * d))
        }
        CardSkin.RANGOLI -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFF5A0A4A), Color(0xFF2A0630)), start = Offset.Zero, end = Offset(w, h)), cornerRadius = CornerRadius(18f * d))
            drawRoundRect(Color(0xFFFFB020).copy(alpha = 0.7f), cornerRadius = CornerRadius(18f * d), style = Stroke(1.5f * d))
            // A rangoli peeking from the corner and a diya at the bottom.
            rangoli(Offset(w, 0f), 48f * d, seed * 7f, 1f, listOf(Color(0xFFFF3D7F), Color(0xFFFFB020), Color(0xFF16C5B0), Color(0xFFFFE08A)), 0.45f)
            diya(Offset(w - 28f * d, h - 14f * d), 10f * d, seed.toFloat(), 1f)
        }
        CardSkin.STARLIT -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF0E2A6A), Color(0xFF081438))), cornerRadius = CornerRadius(16f * d))
            drawRoundRect(Color(0xFFD9E6FF).copy(alpha = 0.6f), cornerRadius = CornerRadius(16f * d), style = Stroke(1.2f * d))
            drawRect(Color(0xFF8CC8FF).copy(alpha = 0.35f), topLeft = Offset(0f, h - 8f * d), size = Size(w, 2f * d))
            drawRect(Color(0xFF8CC8FF).copy(alpha = 0.35f), topLeft = Offset(0f, h - 4f * d), size = Size(w, 1f * d))
            val rnd = Random(seed)
            val tw = Path()
            repeat(7) { drawPath(twinklePath(Offset(w * (0.55f + rnd.nextFloat() * 0.43f), rnd.nextFloat() * h), (2f + rnd.nextFloat() * 3f) * d, into = tw), Color.White, alpha = 0.7f) }
            gelt(Offset(w - 22f * d, h - 22f * d), 9f * d, seed.toFloat(), 0.9f)
        }
        CardSkin.KENTE -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3A1E0C), Color(0xFF1E0E04))), cornerRadius = CornerRadius(14f * d))
            kenteBand(Offset(0f, 7f * d), Offset(w, 7f * d), 14f * d, seed * 0.1f, 1f)
            drawRoundRect(Color(0xFFFFB830).copy(alpha = 0.5f), cornerRadius = CornerRadius(14f * d), style = Stroke(1.2f * d))
            for (i in 0 until 3) drawCircle(KenteColors[i], radius = 3f * d, center = Offset(w - 16f * d - i * 10f * d, h - 12f * d))
        }
        CardSkin.RED_ENVELOPE -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFB8101C), Color(0xFF7A0610))), cornerRadius = CornerRadius(10f * d))
            drawRoundRect(Color(0xFFFFC23D), topLeft = Offset(4f * d, 4f * d), size = Size(w - 8f * d, h - 8f * d), cornerRadius = CornerRadius(7f * d), style = Stroke(1f * d))
            // The flap and the gold coin seal.
            val flap = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, 10f * d); quadraticTo(w / 2f, 30f * d, 0f, 10f * d); close() }
            drawPath(flap, Color(0xFFD01A24))
            val c = Offset(w - 26f * d, h / 2f)
            drawCircle(radialBrush(listOf(Color(0xFFFFF2A8), Color(0xFFE8B030)), center = c - Offset(4f * d, 4f * d), radius = 16f * d), radius = 13f * d, center = c)
            drawRect(Color(0xFFA80A14), topLeft = c - Offset(3.5f * d, 3.5f * d), size = Size(7f * d, 7f * d))
        }
        else -> Unit
    }
}
