package com.aether.launcher.ui.os

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ControlBackdrop
import com.aether.launcher.data.ControlLook
import com.aether.launcher.data.TileShape
import com.aether.launcher.system.BatteryState
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.system.Net
import com.aether.launcher.system.NowPlaying
import com.aether.launcher.system.OsControls
import com.aether.launcher.system.Ringer
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.radialBrush
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.math.sin

/** The switches in the control center, in grid order. */
enum class OsTile(val label: String, val glyph: GlyphType) {
    WIFI("Wi-Fi", GlyphType.WIFI),
    INTERNET("Internet", GlyphType.DATA),
    BLUETOOTH("Bluetooth", GlyphType.BLUETOOTH),
    AIRPLANE("Airplane", GlyphType.PLANE),
    TORCH("Torch", GlyphType.TORCH),
    DND("Do not disturb", GlyphType.MOON),
    SOUND("Sound", GlyphType.VOLUME),
    LOCATION("Location", GlyphType.LOCATION),
    ROTATE("Auto-rotate", GlyphType.ROTATE),
    SCREENSHOT("Screenshot", GlyphType.SCREENSHOT),
    LOCK("Lock", GlyphType.LOCK),
    POWER("Power", GlyphType.POWER),
    TIMEOUT("Screen timeout", GlyphType.TIMER),
    SAVER("Battery saver", GlyphType.BATTERY),
    NFC("NFC", GlyphType.NFC),
    HOTSPOT("Hotspot", GlyphType.HOTSPOT),
    CAST("Cast", GlyphType.CAST),
    ALARM("Alarm", GlyphType.ALARM),
    CAMERA("Camera", GlyphType.CAMERA),
    STORAGE("Storage", GlyphType.STORAGE),
    NIGHT_LIGHT("Night light", GlyphType.NIGHT_LIGHT),
    GRAYSCALE("Grayscale", GlyphType.GRAYSCALE),
    BLOCK_ADS("Block ads", GlyphType.BLOCK_ADS),
    BEDTIME("Bedtime", GlyphType.BEDTIME),
}

/** The buttons along the bottom of the control center. */
enum class OsButton(val label: String, val glyph: GlyphType) {
    RECENTS("Recents", GlyphType.RECENTS),
    SYSTEM("System", GlyphType.GRID),
    HUB("Aether OS", GlyphType.SHIELD),
    SETTINGS("Settings", GlyphType.GEAR),
}

/** How a tile reads right now: lit or not, the line under it, and its glyph. */
data class TileState(val on: Boolean, val detail: String, val glyph: GlyphType)

/** Pure, so tests can check every tile against a status. */
fun tileState(tile: OsTile, s: DeviceStatus, systemActions: Boolean): TileState = when (tile) {
    OsTile.WIFI -> TileState(
        s.wifi ?: (s.net == Net.WIFI),
        when {
            s.net == Net.WIFI -> "Connected"
            s.wifi == true -> "On"
            s.wifi == false && s.power -> "Off"
            else -> "Tap for networks"
        },
        tile.glyph,
    )
    OsTile.INTERNET -> TileState(
        s.net != Net.NONE,
        when {
            // With Power mode this tile flips mobile data, so it says when that's off.
            s.power && s.mobileData == false && s.net != Net.WIFI -> "Data off"
            s.net == Net.WIFI -> "Wi-Fi"
            s.net == Net.CELL -> "Mobile data"
            s.net == Net.ETHERNET -> "Ethernet"
            else -> "Offline"
        },
        tile.glyph,
    )
    OsTile.BLUETOOTH -> TileState(s.bluetooth == true, when (s.bluetooth) { true -> "On"; false -> "Off"; null -> "Tap to open" }, tile.glyph)
    OsTile.AIRPLANE -> TileState(s.airplane, if (s.airplane) "On" else "Off", tile.glyph)
    OsTile.TORCH -> TileState(s.torch, if (!s.hasTorch) "No torch" else if (s.torch) "On" else "Off", tile.glyph)
    OsTile.DND -> TileState(s.dnd, if (!s.dndAccess) "Needs access" else if (s.dnd) "On" else "Off", tile.glyph)
    OsTile.SOUND -> when (s.ringer) {
        Ringer.RING -> TileState(true, "Ring", GlyphType.VOLUME)
        Ringer.VIBRATE -> TileState(true, "Vibrate", GlyphType.VIBRATE)
        Ringer.SILENT -> TileState(false, "Silent", GlyphType.MUTE)
    }
    OsTile.LOCATION -> TileState(s.location, if (s.location) "On" else "Off", tile.glyph)
    OsTile.ROTATE -> TileState(s.autoRotate, if (!s.canWriteSettings) "Needs access" else if (s.autoRotate) "On" else "Locked", tile.glyph)
    OsTile.SCREENSHOT, OsTile.LOCK, OsTile.POWER -> TileState(false, if (systemActions) "Tap" else "Needs access", tile.glyph)
    // Lit once the screen stays on long enough to read a recipe by.
    OsTile.TIMEOUT -> TileState(s.screenTimeout >= 600_000, if (!s.canWriteSettings) "Needs access" else timeoutText(s.screenTimeout), tile.glyph)
    OsTile.SAVER -> TileState(s.batterySaver, if (s.batterySaver) "On" else "Off", tile.glyph)
    OsTile.NFC -> TileState(s.nfc == true, when (s.nfc) { true -> "On"; false -> "Off"; null -> "Not on this phone" }, tile.glyph)
    OsTile.HOTSPOT -> TileState(false, "Tap to share", tile.glyph)
    OsTile.CAST -> TileState(false, "Pick a screen", tile.glyph)
    OsTile.ALARM -> TileState(s.alarm != null, s.alarm ?: "None set", tile.glyph)
    OsTile.CAMERA -> TileState(false, "Tap", tile.glyph)
    // Lit as a warning once the phone is nearly full.
    OsTile.STORAGE -> TileState(storageLow(s), storageText(s), tile.glyph)
    // Phone-wide switches that only Power mode can reach.
    OsTile.NIGHT_LIGHT -> TileState(s.nightLight, powerDetail(s, s.nightLight), tile.glyph)
    OsTile.GRAYSCALE -> TileState(s.grayscale, powerDetail(s, s.grayscale), tile.glyph)
    OsTile.BLOCK_ADS -> TileState(s.blockAds, powerDetail(s, s.blockAds), tile.glyph)
    OsTile.BEDTIME -> TileState(s.bedtime, s.bedtimeNote, tile.glyph)
}

/** "On" or "Off", or "Needs Power" before Power mode opens phone-wide settings. */
private fun powerDetail(s: DeviceStatus, on: Boolean): String = when {
    !s.secure -> "Needs Power"
    on -> "On"
    else -> "Off"
}

/** "30 sec", "2 min", "30 min". */
fun timeoutText(millis: Int): String = when {
    millis < 60_000 -> "${(millis / 1000).coerceAtLeast(1)} sec"
    millis < 3_600_000 -> "${millis / 60_000} min"
    else -> "${millis / 3_600_000} hr"
}

/** Under a tenth of the phone free. */
fun storageLow(s: DeviceStatus): Boolean = s.storageTotal > 0 && s.storageFree * 10 < s.storageTotal

/** "5.3 GB free", or "Almost full · 5.3 GB" when it is. */
fun storageText(s: DeviceStatus): String {
    if (s.storageTotal <= 0) return "Tap to see"
    val gb = s.storageFree / 1_000_000_000.0
    val free = if (gb >= 10) "${gb.roundToInt()} GB" else "${(gb * 10).roundToInt() / 10.0} GB"
    return if (storageLow(s)) "Almost full · $free" else "$free free"
}

/**
 * Aether's control center: pull down on the right half of the home screen. The phone's
 * switches as tiles, brightness and volume sliders, the song that's playing, and doors to the
 * app switcher, the system panel and Aether OS. Swipe up or press back to put it away.
 */
@Composable
fun ControlCenter(
    open: Boolean,
    status: DeviceStatus,
    battery: BatteryState,
    nowPlaying: NowPlaying?,
    systemActions: Boolean,
    accent: Color,
    /** The world's sky, which the panel is tinted with. Null for plain dark glass. */
    sky: Palette? = null,
    onTile: (OsTile, Offset) -> Unit,
    onBrightness: (Float) -> Unit,
    onBrightnessLocked: () -> Unit,
    onAutoBrightness: () -> Unit,
    onVolume: (OsControls.Stream, Float) -> Unit,
    onMedia: (OsControls.MediaKey) -> Unit,
    onOpenSong: () -> Unit,
    onButton: (OsButton) -> Unit,
    onClose: () -> Unit,
    clock: String = rememberClockText(),
    /** Which tiles show and how it looks; changed in its edit mode. */
    look: ControlLook = ControlLook(),
    onLook: (ControlLook) -> Unit = {},
    /** Changing the tiles and the look, in place. */
    editing: Boolean = false,
    onEditing: (Boolean) -> Unit = {},
) {
    BackHandler(enabled = open) { if (editing) onEditing(false) else onClose() }
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.78f, stiffness = 420f)) { -it / 3 },
        exit = fadeOut(tween(170)) + slideOutVertically(tween(210)) { -it / 3 },
    ) {
        val scope = rememberCoroutineScope()
        val pull = remember { Animatable(0f) }
        val density = LocalDensity.current
        val time = LocalAnimTime.current
        // Tiles and sliders light up in the color you picked, or the world's accent.
        val tint = look.color.argb?.let { Color(it) } ?: accent
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (look.backdrop == ControlBackdrop.CLEAR) {
                        // Home stays in view behind the controls.
                        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.4f), Color.Black.copy(alpha = 0.3f))))
                    } else if (look.backdrop == ControlBackdrop.GLOW) {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(lerp(tint, Color.Black, 0.55f).copy(alpha = 0.96f), lerp(tint, Color.Black, 0.78f).copy(alpha = 0.92f), Color.Black.copy(alpha = 0.88f)),
                            ),
                        )
                    } else if (sky != null && look.backdrop == ControlBackdrop.WORLD) {
                        // The world's own sky, dimmed so the controls stay easy to read.
                        drawRect(
                            Brush.verticalGradient(
                                listOf(
                                    lerp(sky.skyTop, Color.Black, 0.55f).copy(alpha = 0.95f),
                                    lerp(sky.skyBottom, Color.Black, 0.62f).copy(alpha = 0.9f),
                                    lerp(sky.skyBottom, Color.Black, 0.7f).copy(alpha = 0.86f),
                                ),
                            ),
                        )
                        val drift = sin(time.value * 0.3f)
                        val a = Offset(size.width * (0.15f + 0.05f * drift), size.height * 0.55f)
                        val b = Offset(size.width * (0.8f - 0.05f * drift), size.height * 0.85f)
                        drawCircle(radialBrush(listOf(sky.glow1.copy(alpha = 0.16f), Color.Transparent), center = a, radius = size.width * 0.7f), radius = size.width * 0.7f, center = a)
                        drawCircle(radialBrush(listOf(sky.glow2.copy(alpha = 0.13f), Color.Transparent), center = b, radius = size.width * 0.6f), radius = size.width * 0.6f, center = b)
                    } else {
                        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.84f), Color.Black.copy(alpha = 0.78f))))
                    }
                    // The world's accent glowing in from the top right, where the pull came from.
                    val k = 0.22f + 0.05f * sin(time.value * 0.8f)
                    drawCircle(
                        radialBrush(listOf(tint.copy(alpha = k), Color.Transparent), center = Offset(size.width * 0.85f, 0f), radius = size.width * 0.9f),
                        radius = size.width * 0.9f, center = Offset(size.width * 0.85f, 0f),
                    )
                }
                // A tap on empty space puts it away; while you're changing it, it stays.
                .clickable(remember { MutableInteractionSource() }, indication = null) { if (!editing) onClose() }
                .draggable(
                    rememberDraggableState { dy -> scope.launch { pull.snapTo((pull.value + dy).coerceAtMost(0f)) } },
                    Orientation.Vertical,
                    enabled = !editing,
                    onDragStopped = { v ->
                        if (pull.value < -with(density) { 70.dp.toPx() } || v < -1800f) onClose() else pull.animateTo(0f, spring())
                    },
                )
                .graphicsLayer { translationY = pull.value },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .osStatusBarPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
            ) {
                Header(clock, battery, tint, look.clock, editing, onEdit = { onEditing(!editing) }) { onButton(OsButton.SETTINGS) }
                Spacer(Modifier.height(14.dp))
                if (editing) {
                    ControlEditor(look, tint, status, systemActions, onLook)
                } else {
                    TileGrid(shownTiles(look), look, status, systemActions, tint, onTile)
                    if (look.sliders) {
                        Spacer(Modifier.height(16.dp))
                        Sliders(status, tint, onBrightness, onBrightnessLocked, onAutoBrightness, onVolume)
                    }
                    if (look.media) {
                        Spacer(Modifier.height(14.dp))
                        MediaCard(nowPlaying, tint, onMedia, onOpenSong)
                    }
                    if (look.buttons) {
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OsButton.entries.filter { it != OsButton.SETTINGS }.forEach { b ->
                                BottomButton(b, tint, Modifier.weight(1f)) { onButton(b) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp).size(44.dp, 5.dp).background(Color.White.copy(alpha = 0.4f), CircleShape))
        }
    }
}

@Composable
private fun Header(clock: String, battery: BatteryState, accent: Color, showClock: Boolean, editing: Boolean, onEdit: () -> Unit, onSettings: () -> Unit) {
    val date = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (editing) {
                BasicText("Edit controls", style = TextStyle(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold).themed, maxLines = 1)
                BasicText("Hold a tile and drag it to move it", style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp).themed, maxLines = 1)
                return@Column
            }
            if (showClock) {
                BasicText(clock, style = TextStyle(color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp).themed, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showClock) {
                    BasicText(date, style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp).themed, maxLines = 1)
                    Spacer(Modifier.width(8.dp))
                }
                if (battery.percent >= 0) {
                    Box(
                        Modifier.background(if (battery.charging) Color(0xFF6BFF8A).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        BasicText(
                            (if (battery.charging) "Charging " else "") + "${battery.percent}%",
                            style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1,
                        )
                    }
                }
            }
        }
        if (editing) {
            Box(
                Modifier.height(42.dp).clip(CircleShape).background(accent).clickable(onClick = onEdit)
                    .semantics { contentDescription = "Done editing" }.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("Done", style = TextStyle(color = if (accentIsLight(accent)) Color(0xFF141414) else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold).themed)
            }
        } else {
            RoundIcon(GlyphType.EDIT, "Edit control center", accent, onEdit)
        }
        Spacer(Modifier.width(8.dp))
        RoundIcon(GlyphType.GEAR, "Aether settings", accent, onSettings)
    }
}

@Composable
private fun RoundIcon(glyph: GlyphType, description: String, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White, Modifier.size(20.dp)) }
}

/** The tiles [look] shows, in its order: every tile until you pick. */
fun shownTiles(look: ControlLook): List<OsTile> =
    look.tiles?.mapNotNull { n -> OsTile.entries.firstOrNull { it.name == n } } ?: OsTile.entries

/** How many tiles to a row: wide tiles go two to a row. */
internal fun tileColumns(look: ControlLook): Int = if (look.shape == TileShape.WIDE) 2 else look.columns

@Composable
private fun TileGrid(tiles: List<OsTile>, look: ControlLook, status: DeviceStatus, systemActions: Boolean, accent: Color, onTile: (OsTile, Offset) -> Unit) {
    val columns = tileColumns(look)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { c, tile ->
                    Tile(tile, tileState(tile, status, systemActions), look, accent, r * columns + c, Modifier.weight(1f), onTile)
                }
                // A short last row keeps its tiles the same size.
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The outline a tile has in [shape]. */
internal fun tileShape(shape: TileShape) = when (shape) {
    TileShape.ROUNDED -> RoundedCornerShape(22.dp)
    TileShape.CIRCLE -> CircleShape
    TileShape.SQUARE -> RoundedCornerShape(8.dp)
    TileShape.WIDE -> RoundedCornerShape(30.dp)
}

/** Wider than tall for rounded tiles, so they all still leave room for the sliders; round and square ones are square. */
internal fun tileAspect(shape: TileShape) = if (shape == TileShape.ROUNDED) 1.22f else 1f

@Composable
private fun Tile(tile: OsTile, state: TileState, look: ControlLook, accent: Color, index: Int, modifier: Modifier, onTile: (OsTile, Offset) -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 22L)
        appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
    }
    val lit by animateFloatAsState(if (state.on) 1f else 0f, spring(stiffness = 300f), label = "lit")
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.4f, stiffness = 700f), label = "press")
    val shape = tileShape(look.shape)
    val wide = look.shape == TileShape.WIDE
    // Dark ink on pale colors once lit, so the glyph never vanishes.
    val ink = if (accentIsLight(accent)) lerp(Color.White, Color(0xFF141414), lit) else Color.White
    val face = Modifier
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .clip(shape)
        .drawBehind {
            drawRect(lerp(Color.White.copy(alpha = 0.1f), accent.copy(alpha = 0.85f), lit))
            if (lit > 0.01f) {
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f * lit), Color.Transparent), endY = size.height * 0.6f))
            }
        }
        .border(1.dp, lerp(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.55f), lit), shape)
        .clickable(interaction, indication = null, role = Role.Button) { onTile(tile, bounds.center) }
        .semantics {
            contentDescription = tile.label
            stateDescription = state.detail
        }
    Column(
        modifier.graphicsLayer {
            val a = appear.value
            alpha = a.coerceIn(0f, 1f)
            translationY = (1f - a) * -18.dp.toPx()
            scaleX = (0.85f + 0.15f * a) * press
            scaleY = (0.85f + 0.15f * a) * press
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (wide) {
            // The name inside, like a phone's quick settings.
            Row(face.fillMaxWidth().height(62.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(state.glyph, ink, Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(tile.label, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (look.labels) {
                        BasicText(state.detail, style = TextStyle(color = ink.copy(alpha = 0.7f), fontSize = 11.sp).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            return@Column
        }
        Box(face.fillMaxWidth().aspectRatio(tileAspect(look.shape)), contentAlignment = Alignment.Center) {
            Glyph(state.glyph, ink, Modifier.size(26.dp))
        }
        if (look.labels) {
            Spacer(Modifier.height(5.dp))
            BasicText(
                tile.label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                state.detail, style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 9.5.sp, textAlign = TextAlign.Center).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}


@Composable
private fun Sliders(
    status: DeviceStatus,
    accent: Color,
    onBrightness: (Float) -> Unit,
    onBrightnessLocked: () -> Unit,
    onAutoBrightness: () -> Unit,
    onVolume: (OsControls.Stream, Float) -> Unit,
) {
    OsSlider(
        value = status.brightness,
        glyph = GlyphType.SUN,
        label = if (status.autoBrightness) "Brightness · auto" else "Brightness",
        accent = accent,
        locked = !status.canWriteSettings,
        lockedHint = "Tap to let Aether set brightness",
        onChange = onBrightness,
        onLocked = onBrightnessLocked,
        trailing = if (status.canWriteSettings) ({ AutoChip(status.autoBrightness, accent, onAutoBrightness) }) else null,
    )
    Spacer(Modifier.height(10.dp))
    var stream by remember { mutableStateOf(OsControls.Stream.MEDIA) }
    val level = when (stream) {
        OsControls.Stream.MEDIA -> status.mediaVolume
        OsControls.Stream.RING -> status.ringVolume
        OsControls.Stream.ALARM -> status.alarmVolume
    }
    OsSlider(
        value = level,
        glyph = when {
            stream == OsControls.Stream.ALARM -> GlyphType.ALARM
            level < 0.01f -> GlyphType.MUTE
            else -> GlyphType.VOLUME
        },
        label = "${stream.label} volume",
        accent = accent,
        locked = false,
        lockedHint = "",
        onChange = { onVolume(stream, it) },
        onLocked = {},
        trailing = {
            StreamChip(stream, accent) {
                stream = OsControls.Stream.entries[(stream.ordinal + 1).mod(OsControls.Stream.entries.size)]
            }
        },
    )
}

/** True when white glyphs would vanish on the accent (pale yellows, mints). */
internal fun accentIsLight(c: Color) = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue > 0.72f

@Composable
private fun OsSlider(
    value: Float,
    glyph: GlyphType,
    label: String,
    accent: Color,
    locked: Boolean,
    lockedHint: String,
    onChange: (Float) -> Unit,
    onLocked: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    var dragging by remember { mutableStateOf(false) }
    var local by remember { mutableFloatStateOf(value) }
    val shown = if (dragging) local else value
    val fill by animateFloatAsState(shown, if (dragging) spring(stiffness = 10_000f) else spring(stiffness = 300f), label = "fill")
    var width by remember { mutableFloatStateOf(1f) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(20.dp))
            .onGloballyPositioned { width = it.size.width.toFloat().coerceAtLeast(1f) }
            .drawBehind {
                drawRect(Color.White.copy(alpha = 0.1f))
                if (!locked) {
                    val w = size.width * fill.coerceIn(0f, 1f)
                    drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent)), size = Size(w, size.height))
                    // A bright edge where your finger is.
                    drawRect(Color.White.copy(alpha = 0.7f), topLeft = Offset((w - 3.dp.toPx()).coerceAtLeast(0f), size.height * 0.25f), size = Size(3.dp.toPx(), size.height * 0.5f))
                }
                drawRoundRect(Color.White.copy(alpha = 0.16f), cornerRadius = CornerRadius(20.dp.toPx()), style = Stroke(1.dp.toPx()))
            }
            .pointerInput(locked) {
                detectTapGestures { p ->
                    if (locked) onLocked() else {
                        local = (p.x / width).coerceIn(0f, 1f)
                        onChange(local)
                    }
                }
            }
            .pointerInput(locked) {
                if (locked) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { p ->
                        dragging = true
                        local = (p.x / width).coerceIn(0f, 1f)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    local = (change.position.x / width).coerceIn(0f, 1f)
                    onChange(local)
                }
            }
            .semantics { contentDescription = label; stateDescription = if (locked) lockedHint else "${(shown * 100).toInt()}%" },
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(glyph, Color.White, Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            BasicText(
                if (locked) lockedHint else label,
                style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (!locked) {
                BasicText("${(shown * 100).toInt()}%", style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp).themed, maxLines = 1)
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
private fun AutoChip(on: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(if (on) Color.White else Color.Black.copy(alpha = 0.35f))
            .border(1.dp, if (on) accent else Color.White.copy(alpha = 0.4f), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 3.dp),
    ) { BasicText("Auto", style = TextStyle(color = if (on) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold).themed) }
}

/** Which volume the slider moves; tap to step Media, Ring, Alarm. */
@Composable
private fun StreamChip(stream: OsControls.Stream, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, accent.copy(alpha = 0.7f), CircleShape)
            .clickable(onClickLabel = "Switch volume", onClick = onClick)
            .semantics { contentDescription = "${stream.label} volume, tap for the next" }
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) { BasicText(stream.label + " ›", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold).themed) }
}

@Composable
private fun MediaCard(song: NowPlaying?, accent: Color, onMedia: (OsControls.MediaKey) -> Unit, onOpen: () -> Unit) {
    val time = LocalAnimTime.current
    val tint = song?.color ?: accent
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .clickable(enabled = song != null, onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A record spinning while the song plays.
        Canvas(Modifier.size(46.dp)) {
            val r = size.minDimension / 2f
            drawCircle(Color(0xFF111114), r)
            for (i in 1..3) drawCircle(Color.White.copy(alpha = 0.08f), r * (0.45f + i * 0.15f), style = Stroke(1f))
            drawCircle(tint, r * 0.36f)
            val spin = if (song?.playing == true) time.value * 3f else 0f
            val gx = center.x + kotlin.math.cos(spin) * r * 0.62f
            val gy = center.y + sin(spin) * r * 0.62f
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.08f, center = Offset(gx, gy))
            drawCircle(Color(0xFF111114), r * 0.07f)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            BasicText(
                song?.title ?: "Nothing playing",
                style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                song?.artist ?: if (song == null) "Play resumes your last app" else "",
                style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp).themed,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        MediaButton(GlyphType.PREV, "Previous") { onMedia(OsControls.MediaKey.PREVIOUS) }
        MediaButton(if (song?.playing == true) GlyphType.PAUSE else GlyphType.PLAY, if (song?.playing == true) "Pause" else "Play", big = true) {
            onMedia(OsControls.MediaKey.PLAY_PAUSE)
        }
        MediaButton(GlyphType.NEXT, "Next") { onMedia(OsControls.MediaKey.NEXT) }
    }
}

@Composable
private fun MediaButton(glyph: GlyphType, label: String, big: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(if (big) 42.dp else 36.dp).clip(CircleShape)
            .background(if (big) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White, Modifier.size(if (big) 20.dp else 16.dp)) }
}

@Composable
private fun BottomButton(b: OsButton, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .semantics { contentDescription = b.label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Glyph(b.glyph, Color.White, Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        BasicText(b.label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1)
    }
}
