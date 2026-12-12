package com.aether.launcher.ui.os

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.aether.launcher.data.ControlBackdrop
import com.aether.launcher.data.ControlLook
import com.aether.launcher.data.TileColor
import com.aether.launcher.data.TileShape
import com.aether.launcher.system.DeviceStatus
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.theme.themed
import kotlin.math.roundToInt

/** [tiles] with [tile] moved [by] places, kept in bounds. */
fun moveTile(tiles: List<OsTile>, tile: OsTile, by: Int): List<OsTile> {
    val from = tiles.indexOf(tile)
    if (from < 0) return tiles
    val to = (from + by).coerceIn(0, tiles.lastIndex)
    return tiles.toMutableList().apply { add(to, removeAt(from)) }
}

/**
 * The control center's edit mode: your tiles (hold one and drag it to move it, tap its minus to
 * take it out), the tiles you could add, and how it all looks.
 */
@Composable
internal fun ControlEditor(look: ControlLook, tint: Color, status: DeviceStatus, systemActions: Boolean, onLook: (ControlLook) -> Unit) {
    val tiles = shownTiles(look)
    fun setTiles(list: List<OsTile>) = onLook(look.copy(tiles = list.map { it.name }))
    Column {
        if (tiles.isEmpty()) {
            Hint("No tiles yet: tap one below to add it")
        } else {
            EditGrid(tiles, look, tint, status, systemActions, ::setTiles)
        }
        val more = OsTile.entries.filter { it !in tiles }
        if (more.isNotEmpty()) {
            Heading("More tiles")
            Hint("Tap one to add it")
            AddRow(more, tint) { setTiles(tiles + it) }
        }

        Heading("Tiles")
        Options {
            TileShape.entries.forEach { s -> Choice(s.label, look.shape == s, tint, "Tile shape ${s.label}") { onLook(look.copy(shape = s)) } }
        }
        if (look.shape != TileShape.WIDE) {
            Spacer(Modifier.height(8.dp))
            Options {
                (ControlLook.MIN_COLUMNS..ControlLook.MAX_COLUMNS).forEach { n ->
                    Choice("$n across", look.columns == n, tint, "$n tiles across") { onLook(look.copy(columns = n)) }
                }
            }
        }

        Heading("Color")
        Options {
            TileColor.entries.forEach { c -> Swatch(c, look.color == c, tint) { onLook(look.copy(color = c)) } }
        }

        Heading("Background")
        Options {
            ControlBackdrop.entries.forEach { b -> Choice(b.label, look.backdrop == b, tint, "Background ${b.label}") { onLook(look.copy(backdrop = b)) } }
        }

        Heading("Show")
        Options {
            Choice("Clock", look.clock, tint, "Show clock") { onLook(look.copy(clock = !look.clock)) }
            Choice("Tile names", look.labels, tint, "Show tile names") { onLook(look.copy(labels = !look.labels)) }
            Choice("Sliders", look.sliders, tint, "Show sliders") { onLook(look.copy(sliders = !look.sliders)) }
            Choice("Music", look.media, tint, "Show music") { onLook(look.copy(media = !look.media)) }
            Choice("Buttons", look.buttons, tint, "Show buttons") { onLook(look.copy(buttons = !look.buttons)) }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable { onLook(ControlLook()) }.semantics { contentDescription = "Reset control center" }
                .padding(horizontal = 16.dp, vertical = 9.dp),
        ) {
            BasicText("Back to the usual", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium).themed)
        }
    }
}

/** Your tiles, as they'll look. Hold one, then drag it to its new place; the others make room. */
@Composable
private fun EditGrid(tiles: List<OsTile>, look: ControlLook, tint: Color, status: DeviceStatus, systemActions: Boolean, onTiles: (List<OsTile>) -> Unit) {
    val columns = tileColumns(look)
    var order by remember { mutableStateOf(tiles) }
    var held by remember { mutableStateOf<OsTile?>(null) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    // While a tile is held, the order follows your finger; otherwise it's the saved one.
    val shown = if (held != null) order else tiles
    // The buttons and TalkBack's actions act on the tiles as they are when used.
    val current by rememberUpdatedState(tiles)
    val save by rememberUpdatedState(onTiles)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val gap = 10.dp
        val cellW = (maxWidth - gap * (columns - 1)) / columns
        val cellH = if (look.shape == TileShape.WIDE) 62.dp else cellW / tileAspect(look.shape) + 30.dp
        val rows = (shown.size + columns - 1) / columns
        val stepX = with(density) { (cellW + gap).toPx() }
        val stepY = with(density) { (cellH + gap).toPx() }
        fun slot(i: Int) = Offset((i % columns) * stepX, (i / columns) * stepY)
        fun at(p: Offset): Int {
            val c = (p.x / stepX).toInt().coerceIn(0, columns - 1)
            val r = (p.y / stepY).toInt().coerceAtLeast(0)
            return r * columns + c
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(cellH * rows + gap * (rows - 1).coerceAtLeast(0))
                .pointerInput(tiles, columns, stepX, stepY) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { p ->
                            val i = at(p)
                            if (i in tiles.indices) {
                                order = tiles
                                held = tiles[i]
                                grab = p - slot(i)
                                finger = p
                            }
                        },
                        onDrag = { change, amount ->
                            val t = held ?: return@detectDragGesturesAfterLongPress
                            change.consume()
                            finger += amount
                            val to = at(finger).coerceIn(0, order.lastIndex)
                            val from = order.indexOf(t)
                            if (to != from) order = order.toMutableList().apply { add(to, removeAt(from)) }
                        },
                        onDragEnd = {
                            if (held != null && order != tiles) onTiles(order)
                            held = null
                        },
                        onDragCancel = { held = null },
                    )
                },
        ) {
            shown.forEachIndexed { i, tile ->
                key(tile) {
                    val lifted = tile == held
                    val home = slot(i)
                    val glide by animateIntOffsetAsState(IntOffset(home.x.roundToInt(), home.y.roundToInt()), spring(dampingRatio = 0.7f, stiffness = 500f), label = "slot")
                    EditTile(
                        tile,
                        tileState(tile, status, systemActions),
                        look,
                        tint,
                        lifted,
                        Modifier
                            .offset { if (lifted) (finger - grab).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } else glide }
                            .size(cellW, cellH)
                            .zIndex(if (lifted) 1f else 0f),
                        onMove = { t, by -> save(moveTile(current, t, by)) },
                        onRemove = { t -> save(current - t) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditTile(
    tile: OsTile,
    state: TileState,
    look: ControlLook,
    tint: Color,
    lifted: Boolean,
    modifier: Modifier,
    onMove: (OsTile, Int) -> Unit,
    onRemove: (OsTile) -> Unit,
) {
    val shape = tileShape(look.shape)
    val ink = if (accentIsLight(tint) && state.on) Color(0xFF141414) else Color.White
    Box(
        modifier
            .graphicsLayer {
                val k = if (lifted) 1.08f else 1f
                scaleX = k
                scaleY = k
                shadowElevation = if (lifted) 12.dp.toPx() else 0f
            }
            // Its own stop for TalkBack, with the moves as actions.
            .semantics(mergeDescendants = true) {
                contentDescription = tile.label
                customActions = listOf(
                    CustomAccessibilityAction("Move earlier") { onMove(tile, -1); true },
                    CustomAccessibilityAction("Move later") { onMove(tile, 1); true },
                    CustomAccessibilityAction("Remove") { onRemove(tile); true },
                )
            },
    ) {
        val fill = if (state.on) tint.copy(alpha = 0.85f) else Color.White.copy(alpha = if (lifted) 0.22f else 0.12f)
        if (look.shape == TileShape.WIDE) {
            Row(
                Modifier.fillMaxWidth().height(62.dp).clip(shape).background(fill).border(1.dp, Color.White.copy(alpha = 0.3f), shape).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(state.glyph, ink, Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                BasicText(tile.label, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(tileAspect(look.shape)).clip(shape).background(fill).border(1.dp, Color.White.copy(alpha = 0.3f), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(state.glyph, ink, Modifier.size(24.dp))
                }
                Spacer(Modifier.height(4.dp))
                BasicText(
                    tile.label,
                    style = TextStyle(color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center).themed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // The minus: take it out.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0xFF2B2E3A))
                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                .clickable { onRemove(tile) }
                .semantics { contentDescription = "Remove ${tile.label}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(10.dp, 2.dp).background(Color.White, CircleShape))
        }
    }
}

/** Tiles you could add, in a row that wraps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRow(tiles: List<OsTile>, tint: Color, onAdd: (OsTile) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.forEach { tile ->
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, tint.copy(alpha = 0.45f), CircleShape)
                    .clickable { onAdd(tile) }
                    .semantics { contentDescription = "Add ${tile.label}" }
                    .padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(GlyphType.PLUS, tint, Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Glyph(tile.glyph, Color.White, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                BasicText(tile.label, style = TextStyle(color = Color.White, fontSize = 12.sp).themed, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    BasicText(
        text,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp).themed,
    )
}

@Composable
private fun Hint(text: String) {
    BasicText(text, modifier = Modifier.padding(bottom = 8.dp), style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp).themed)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Options(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Choice(text: String, on: Boolean, tint: Color, description: String, onClick: () -> Unit) {
    val dark = accentIsLight(tint)
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (on) tint else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (on) tint else Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                selected = on
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        BasicText(text, style = TextStyle(color = if (on && dark) Color(0xFF141414) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium).themed, maxLines = 1)
    }
}

@Composable
private fun Swatch(c: TileColor, on: Boolean, tint: Color, onClick: () -> Unit) {
    val color = c.argb?.let { Color(it) } ?: tint
    Column(Modifier.width(38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(if (on) 3.dp else 1.dp, if (on) Color.White else Color.White.copy(alpha = 0.3f), CircleShape)
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = "Tile color ${c.label}"
                    selected = on
                },
            contentAlignment = Alignment.Center,
        ) {
            if (c == TileColor.WORLD) Glyph(GlyphType.SPARKLE, if (accentIsLight(color)) Color(0xFF141414) else Color.White, Modifier.size(16.dp))
        }
        Spacer(Modifier.height(3.dp))
        BasicText(c.label, style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp).themed, maxLines = 1)
    }
}
