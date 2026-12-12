package com.aether.launcher.ui.keyboard

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.KeyHand
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.ChromeMaterial
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Who's in the GIFs and stickers, and in what finish and color. */
internal class PanelLook(val actor: Actor, val material: ChromeMaterial, val accent: Color, val still: Boolean)

/** The panels with the tab bar at the bottom: emoji, GIFs, stickers and emoticons. They stand taller than the keys. */
internal val TABS = setOf(Panel.EMOJI, Panel.GIFS, Panel.STICKERS, Panel.EMOTICONS)

/**
 * What shows in place of the keys, laid out like the phone keyboard's: emoji, GIFs, stickers and
 * emoticons with a tab bar along the bottom (ABC back to the keys, delete at the end), standing
 * taller than the keys as the phone keyboard's do; the clipboard, and every tool in one place,
 * as tall as the keys.
 */
@Composable
internal fun MediaPanel(state: KeyboardState, typing: Typing, skin: KeySkin, look: PanelLook, onKeys: (KeyboardSettings) -> Unit, modifier: Modifier = Modifier) {
    // A veil over the world behind, so emoji and words read clearly on any backdrop.
    val veil = if (skin.stripText.luminance() < 0.5f) Color.White.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.55f)
    Column(modifier.background(veil)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (state.panel) {
                Panel.EMOJI -> EmojiPage(state, typing, skin)
                Panel.EMOTICONS -> FacesPage(state, typing, skin)
                Panel.STICKERS -> StickerPage(state, typing, skin, look)
                Panel.GIFS -> GifPage(state, typing, skin, look)
                Panel.CLIPBOARD -> ClipPage(state, typing, skin, onKeys)
                Panel.TOOLS -> ToolsPage(state, typing, skin, onKeys)
                Panel.KEYS -> Unit
            }
        }
        if (state.panel in TABS) BottomBar(state, typing, skin)
    }
}

/** A short message over the keyboard, gone after a few seconds. */
@Composable
internal fun Notice(state: KeyboardState, skin: KeySkin, modifier: Modifier = Modifier) {
    val text = state.notice ?: return
    LaunchedEffect(text) {
        delay(4000)
        if (state.notice == text) state.notice = null
    }
    Box(
        modifier
            .padding(top = 6.dp, start = 18.dp, end = 18.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF0202330))
            .clickable { state.notice = null }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        BasicText(text, style = TextStyle(color = Color.White, fontSize = 13.sp, fontFamily = skin.family, textAlign = TextAlign.Center))
    }
}

// The bars.

/** The bar along the top of a panel, and the pills and round buttons in it and the bottom bar, as small as the phone keyboard's. */
private val BAR = 44.dp
private val PILL = 32.dp

/** The tab bar along the bottom, with 32dp pills, sitting where the space bar row does. */
private val TAB_BAR = 56.dp

@Composable
private fun TopBar(state: KeyboardState, skin: KeySkin, searchFor: String?, tabs: LazyListScope.() -> Unit) {
    val ink = skin.stripText
    Row(Modifier.fillMaxWidth().height(BAR).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton("Back to keys", ink) {
            state.panel = Panel.KEYS
            state.filter = ""
        }
        if (searchFor != null) {
            Spacer(Modifier.width(4.dp))
            val filter = state.filter
            Row(
                Modifier
                    .height(PILL)
                    .clip(RoundedCornerShape(PILL / 2))
                    .background(if (filter.isEmpty()) ink.copy(alpha = 0.1f) else skin.accent.copy(alpha = 0.35f))
                    .semantics { contentDescription = if (filter.isEmpty()) "Search $searchFor" else "Clear search" }
                    .clickable { if (filter.isEmpty()) state.search = "" else state.filter = "" }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(16.dp)) { if (filter.isEmpty()) drawSearch(ink) else drawClose(ink) }
                Spacer(Modifier.width(6.dp))
                BasicText(
                    if (filter.isEmpty()) "Search" else filter,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(if (filter.isEmpty()) 52.dp else 72.dp),
                    style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = skin.family),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically, content = tabs)
    }
}

@Composable
private fun Title(text: String, skin: KeySkin, state: KeyboardState, end: @Composable () -> Unit = {}) {
    val ink = skin.stripText
    Row(Modifier.fillMaxWidth().height(BAR).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton("Back to keys", ink) { state.panel = Panel.KEYS }
        Spacer(Modifier.width(8.dp))
        BasicText(text, modifier = Modifier.weight(1f), style = TextStyle(color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = skin.family))
        end()
    }
}

@Composable
private fun RoundButton(description: String, ink: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(PILL).clip(CircleShape).background(ink.copy(alpha = 0.1f)).semantics { contentDescription = description }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) { drawBack(ink) }
    }
}

/** A tab with an icon: lit when it's the one showing. */
@Composable
private fun IconTab(selected: Boolean, description: String, skin: KeySkin, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 2.dp)
            .size(PILL)
            .clip(CircleShape)
            .background(if (selected) skin.accent.copy(alpha = 0.4f) else Color.Transparent)
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

/** A tab with a word on it. */
@Composable
private fun WordTab(selected: Boolean, text: String, skin: KeySkin, onClick: () -> Unit) {
    Box(
        Modifier
            .height(PILL)
            .clip(RoundedCornerShape(PILL / 2))
            .background(if (selected) skin.accent.copy(alpha = 0.4f) else Color.Transparent)
            .semantics { contentDescription = text }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, maxLines = 1, style = TextStyle(color = if (selected) skin.stripText else skin.stripText.copy(alpha = 0.7f), fontSize = 15.sp, fontFamily = skin.family))
    }
}

@Composable
private fun BottomBar(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val ink = skin.stripText
    val scope = rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth().height(TAB_BAR).padding(horizontal = 4.dp, vertical = (TAB_BAR - PILL) / 2),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(48.dp).fillMaxHeight().clip(RoundedCornerShape(PILL / 2)).semantics { contentDescription = "Letters" }.clickable {
                state.panel = Panel.KEYS
                state.filter = ""
            },
            contentAlignment = Alignment.Center,
        ) {
            BasicText("ABC", style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = skin.family))
        }
        listOf(Panel.EMOJI to "Emoji", Panel.GIFS to "GIFs", Panel.STICKERS to "Stickers", Panel.EMOTICONS to "Emoticons").forEach { (panel, name) ->
            val on = state.panel == panel
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(PILL / 2))
                    .background(if (on) skin.accent.copy(alpha = 0.45f) else ink.copy(alpha = 0.08f))
                    .semantics { contentDescription = name }
                    .clickable {
                        state.panel = panel
                        state.filter = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (panel) {
                    Panel.GIFS -> BasicText("GIF", style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp))
                    Panel.EMOTICONS -> BasicText(":-)", style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    else -> Canvas(Modifier.size(18.dp)) { if (panel == Panel.EMOJI) drawSmiley(ink) else drawStickerIcon(ink) }
                }
            }
        }
        // Delete, held to keep deleting.
        Box(
            Modifier
                .width(52.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(PILL / 2))
                .semantics {
                    contentDescription = "Delete"
                    onClick {
                        typing.backspace()
                        true
                    }
                }
                .pointerInput(typing) {
                    detectTapGestures(onPress = {
                        typing.backspace()
                        val repeat = scope.launch {
                            delay(400)
                            while (isActive) {
                                typing.backspace()
                                delay(60)
                            }
                        }
                        tryAwaitRelease()
                        repeat.cancel()
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(22.dp)) { drawBackspace(center, SolidColor(ink), density) }
        }
    }
}

// Emoji.

private class Tile(val text: String, val emoji: Emoji?)

private class Section(val title: String, val icon: String, val cells: List<Tile>)

/** Stands for the recent tab, drawn as a clock. */
private const val RECENT = "recent"

/** Where each section's header is in the grid, and which one is showing at the top. */
private class Sections(val list: List<Section>) {
    val starts: List<Int> = list.runningFold(0) { at, s -> at + 1 + s.cells.size }.dropLast(1)

    fun showing(grid: LazyGridState): Int = starts.indexOfLast { it <= grid.firstVisibleItemIndex }.coerceAtLeast(0)
}

@Composable
private fun EmojiPage(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val context = LocalContext.current
    val groups = remember { EmojiBook.get(context) }
    val memory = state.emoji
    val filter = state.filter
    val sections = remember(groups, memory.recents, filter) {
        Sections(
            if (filter.isNotBlank()) {
                listOf(Section("Emoji for “$filter”", "🔍", EmojiBook.search(groups, filter, 200).map { Tile(it.text, it) }))
            } else {
                buildList {
                    if (memory.recents.isNotEmpty()) add(Section("Recent emoji", RECENT, memory.recents.map { Tile(it, EmojiBook.find(groups, it)) }))
                    groups.forEach { g -> add(Section(g.name, g.icon, g.list.map { Tile(it.text, it) })) }
                }
            },
        )
    }
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val showing by remember(sections) { derivedStateOf { sections.showing(grid) } }
    var toneFor by remember { mutableStateOf<Emoji?>(null) }
    val ink = skin.stripText
    Column(Modifier.fillMaxSize()) {
        TopBar(state, skin, "emoji") {
            itemsIndexed(sections.list) { i, s ->
                IconTab(i == showing, s.title, skin, { scope.launch { grid.scrollToItem(sections.starts[i]) } }) {
                    if (s.icon == RECENT) {
                        Canvas(Modifier.size(20.dp)) { drawClock(ink.copy(alpha = if (i == showing) 1f else 0.6f)) }
                    } else {
                        BasicText(s.icon, style = TextStyle(fontSize = 19.sp, color = Color.Black.copy(alpha = if (i == showing) 1f else 0.55f)))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (sections.list.all { it.cells.isEmpty() }) {
                Empty(if (filter.isNotBlank()) "No emoji for “$filter”" else "Emoji are loading…", skin)
            }
            LazyVerticalGrid(GridCells.Adaptive(42.dp), state = grid, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                sections.list.forEach { s ->
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") { Header(s.title, skin) }
                    items(s.cells, contentType = { "emoji" }) { c ->
                        EmojiCell(c, memory, skin, onPick = { pickEmoji(state, typing, it) }, onTones = { toneFor = it })
                    }
                }
            }
            toneFor?.let { e -> TonePicker(e, state, typing, skin) { toneFor = null } }
        }
    }
}

@Composable
private fun Header(title: String, skin: KeySkin) {
    BasicText(
        title,
        modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp),
        style = TextStyle(color = skin.stripText.copy(alpha = 0.65f), fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = skin.family),
    )
}

@Composable
private fun Empty(text: String, skin: KeySkin) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        BasicText(text, style = TextStyle(color = skin.stripText.copy(alpha = 0.6f), fontSize = 14.sp, fontFamily = skin.family, textAlign = TextAlign.Center))
    }
}

@Composable
private fun EmojiCell(c: Tile, memory: EmojiMemory, skin: KeySkin, onPick: (String) -> Unit, onTones: (Emoji) -> Unit) {
    val e = c.emoji
    // Your skin tone for it, if you've picked one.
    val shown = if (e != null && c.text == e.text) memory.tones[e.text] ?: e.text else c.text
    val tones = e?.tones == true
    Box(
        Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = e?.name ?: c.text }
            .combinedClickable(onClick = { onPick(shown) }, onLongClick = { if (tones && e != null) onTones(e) else onPick(shown) }),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(shown, style = TextStyle(fontSize = 27.sp, textAlign = TextAlign.Center))
        if (tones) {
            // A little corner mark: hold for skin tones.
            val ink = skin.stripText.copy(alpha = 0.45f)
            Canvas(Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp).size(5.dp)) {
                drawPath(Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, ink)
            }
        }
    }
}

@Composable
private fun TonePicker(e: Emoji, state: KeyboardState, typing: Typing, skin: KeySkin, onClose: () -> Unit) {
    val choices = remember(e) { EmojiBook.toneChoices(e) }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).semantics { contentDescription = "Close skin tones" }.clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xF2262A36)).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText("Pick a skin tone", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontFamily = skin.family))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                choices.forEachIndexed { i, choice ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .semantics { contentDescription = if (i == 0) "${e.name}, no skin tone" else "${e.name}, skin tone $i" }
                            .clickable {
                                val m = state.emoji
                                val tones = if (i == 0) m.tones - e.text else m.tones + (e.text to choice)
                                val next = m.copy(tones = tones.entries.toList().takeLast(TONES_KEPT).associate { it.key to it.value })
                                state.emoji = next
                                state.onEmoji(next)
                                pickEmoji(state, typing, choice)
                                onClose()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(choice, style = TextStyle(fontSize = 28.sp))
                    }
                }
            }
        }
    }
}

/** How many emoji remember their skin tone. */
private const val TONES_KEPT = 80

// Emoticons.

@Composable
private fun FacesPage(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val memory = state.emoji
    val sections = remember(memory.faces) {
        Sections(
            buildList {
                if (memory.faces.isNotEmpty()) add(Section("Recent", RECENT, memory.faces.map { Tile(it, null) }))
                Emoticons.groups.forEach { (name, list) -> add(Section(name, name, list.map { Tile(it, null) })) }
            },
        )
    }
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val showing by remember(sections) { derivedStateOf { sections.showing(grid) } }
    val ink = skin.stripText
    Column(Modifier.fillMaxSize()) {
        TopBar(state, skin, null) {
            itemsIndexed(sections.list) { i, s ->
                val go = { scope.launch { grid.scrollToItem(sections.starts[i]) }; Unit }
                if (s.icon == RECENT) {
                    IconTab(i == showing, "Recent emoticons", skin, go) { Canvas(Modifier.size(20.dp)) { drawClock(ink.copy(alpha = if (i == showing) 1f else 0.6f)) } }
                } else {
                    WordTab(i == showing, s.title, skin, go)
                }
            }
        }
        LazyVerticalGrid(GridCells.Adaptive(84.dp), state = grid, modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
            sections.list.forEach { s ->
                item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") { Header(s.title, skin) }
                items(s.cells, span = { GridItemSpan(if (it.text.length > 11) minOf(2, maxLineSpan) else 1) }, contentType = { "face" }) { c ->
                    Box(
                        Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics { contentDescription = c.text }
                            .clickable {
                                typing.insert(c.text)
                                val m = state.emoji
                                val next = m.copy(faces = (listOf(c.text) + m.faces.filter { it != c.text }).take(RECENT_FACES))
                                state.emoji = next
                                state.onEmoji(next)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(c.text, maxLines = 1, softWrap = false, style = TextStyle(color = ink, fontSize = 17.sp, textAlign = TextAlign.Center))
                    }
                }
            }
        }
    }
}

private const val RECENT_FACES = 16

// GIFs and stickers.

/** Makes a picture, then sends it, saying what happened if it didn't go straight in. */
private fun send(state: KeyboardState, typing: Typing, scope: CoroutineScope, mime: String, label: String, making: String, make: () -> File) {
    state.notice = making
    scope.launch {
        val file = runCatching { withContext(Dispatchers.Default) { make() } }.getOrNull()
        state.notice = when (if (file == null) null else typing.send(file, mime, label)) {
            Sent.IN_APP -> null
            Sent.COPIED -> "This app doesn't take pictures here, so it's copied: hold the text box and paste"
            Sent.NO -> "Pictures can't go in here"
            null -> "Couldn't make that one"
        }
    }
}

/** Your buddy first, then the guests. */
private fun cast(look: PanelLook): List<Actor> = listOf(look.actor) + GUESTS.filter { it != look.actor.species }.map { Actor(it, look.actor.art) }

@Composable
private fun StickerPage(state: KeyboardState, typing: Typing, skin: KeySkin, look: PanelLook) {
    val context = LocalContext.current
    val face = remember { CaptionFont.get(context) }
    val actors = remember(look.actor) { cast(look) }
    var pack by remember { mutableIntStateOf(0) }
    val actor = actors.getOrElse(pack) { actors.first() }
    val moments = Moment.entries.filter { it.matches(state.filter) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        TopBar(state, skin, "stickers") {
            itemsIndexed(actors) { i, a ->
                IconTab(i == pack, "${a.species.label} stickers", skin, { pack = i }) {
                    Canvas(Modifier.size(26.dp)) {
                        drawBuddyAt(a.species, a.art, look.material, size.width / 2f, size.height, 0.4f, look.accent, scale = size.height / (64f * density), happy = 1f)
                    }
                }
            }
        }
        if (moments.isEmpty()) {
            Empty("No stickers for “${state.filter}”: try hi, love or lol", skin)
            return@Column
        }
        LazyVerticalGrid(GridCells.Adaptive(86.dp), modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(6.dp)) {
            items(moments) { m ->
                Box(
                    Modifier
                        .padding(3.dp)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(skin.stripText.copy(alpha = 0.06f))
                        .semantics { contentDescription = "${m.caption} sticker" }
                        .clickable {
                            send(state, typing, scope, "image/png", "${m.caption} sticker", "Sending your sticker…") {
                                StickerMaker.sticker(context, m, actor, look.material, look.accent)
                            }
                        },
                ) {
                    Canvas(Modifier.fillMaxSize().padding(4.dp)) { drawMoment(m, actor, look.material, look.accent, StickerMaker.STILL, gif = false, face = face) }
                }
            }
        }
    }
}

@Composable
private fun GifPage(state: KeyboardState, typing: Typing, skin: KeySkin, look: PanelLook) {
    val context = LocalContext.current
    val face = remember { CaptionFont.get(context) }
    val actors = remember(look.actor) { cast(look) }
    var tab by remember { mutableIntStateOf(0) }
    val filter = state.filter
    val shown: List<Pair<Moment, Actor>> = when {
        filter.isNotBlank() -> Moment.entries.filter { it.matches(filter) }.flatMap { m -> actors.take(4).map { m to it } }
        tab == 0 -> Moment.entries.map { it to look.actor }
        else -> actors.map { Moment.entries[tab - 1] to it }
    }
    // GIFs play at twelve frames a second here, like the ones they make.
    val time = LocalAnimTime.current
    val frame = remember { derivedStateOf { (time.value * 12f).toInt() } }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        TopBar(state, skin, "GIFs") {
            itemsIndexed(listOf("For you") + Moment.entries.map { it.label }) { i, name ->
                WordTab(i == tab && filter.isBlank(), name, skin) {
                    tab = i
                    state.filter = ""
                }
            }
        }
        if (shown.isEmpty()) {
            Empty("No GIFs for “$filter”: try hi, love or lol", skin)
            return@Column
        }
        LazyVerticalGrid(GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(6.dp)) {
            items(shown) { (m, a) ->
                GifTile(m, a, look, face, frame) {
                    send(state, typing, scope, "image/gif", "${m.caption} GIF", "Making your GIF…") {
                        StickerMaker.gif(context, m, a, look.material, look.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun GifTile(m: Moment, a: Actor, look: PanelLook, face: Typeface, frame: State<Int>, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(3.dp)
            .aspectRatio(GIF_W.toFloat() / GIF_H)
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = "${m.caption} GIF with ${a.species.label}" }
            .clickable(onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (look.still) StickerMaker.STILL else frame.value / 12f
            drawMoment(m, a, look.material, look.accent, t, gif = true, face = face)
        }
    }
}

// The clipboard.

@Composable
private fun ClipPage(state: KeyboardState, typing: Typing, skin: KeySkin, onKeys: (KeyboardSettings) -> Unit) {
    val ink = skin.stripText
    val clips = state.clips
    val on = state.keys.clipboard
    Column(Modifier.fillMaxSize()) {
        Title("Clipboard", skin, state) {
            if (clips.isNotEmpty()) TextButton("Clear", "Clear clipboard", skin) { state.clips = emptyList() }
            TextButton(if (on) "On" else "Off", if (on) "Keep copies, on" else "Keep copies, off", skin, lit = on) {
                if (on) state.clips = emptyList()
                onKeys(state.keys.copy(clipboard = !on))
            }
        }
        if (!on) {
            Empty("Copies aren't kept. Turn it on to have what you copy waiting here for an hour.", skin)
            return@Column
        }
        if (clips.isEmpty()) {
            Empty("Copy something in any app and it waits here for an hour, ready to paste.\nIt's only kept while the keyboard runs, never saved.", skin)
            return@Column
        }
        val now = System.currentTimeMillis()
        LazyVerticalGrid(GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(8.dp)) {
            items(clips, key = { it.at }) { clip ->
                Column(
                    Modifier
                        .padding(4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .semantics { contentDescription = if (clip.hidden) "Paste hidden copy" else "Paste ${clip.text.take(40)}" }
                        .clickable { typing.insert(clip.text) }
                        .padding(start = 12.dp, top = 10.dp, bottom = 6.dp, end = 4.dp),
                ) {
                    BasicText(
                        if (clip.hidden) "••••••••" else clip.text,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 8.dp),
                        style = TextStyle(color = ink, fontSize = 14.sp, fontFamily = skin.family),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            (if (clip.hidden) "From a password · " else "") + ago(now - clip.at),
                            modifier = Modifier.weight(1f),
                            style = TextStyle(color = ink.copy(alpha = 0.55f), fontSize = 11.sp, fontFamily = skin.family),
                        )
                        Box(Modifier.size(30.dp).semantics { contentDescription = "Remove copy" }.clickable { state.clips = state.clips - clip }, contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(10.dp)) { drawClose(ink.copy(alpha = 0.6f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButton(text: String, description: String, skin: KeySkin, lit: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(start = 4.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (lit) skin.accent.copy(alpha = 0.4f) else skin.stripText.copy(alpha = 0.08f))
            .semantics { contentDescription = description }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TextStyle(color = skin.stripText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = skin.family))
    }
}

private fun ago(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> "Just now"
        min < 60 -> "$min min ago"
        else -> "An hour ago"
    }
}

// Every tool.

private class Tool(val name: String, val on: Boolean?, val icon: DrawScope.(Color) -> Unit, val text: String? = null, val go: () -> Unit)

@Composable
private fun ToolsPage(state: KeyboardState, typing: Typing, skin: KeySkin, onKeys: (KeyboardSettings) -> Unit) {
    val ink = skin.stripText
    val kb = state.keys
    val tools = listOf(
        Tool("Emoji", null, { drawSmiley(it) }) { state.panel = Panel.EMOJI },
        Tool("GIFs", null, {}, "GIF") { state.panel = Panel.GIFS },
        Tool("Stickers", null, { drawStickerIcon(it) }) { state.panel = Panel.STICKERS },
        Tool("Emoticons", null, {}, ":-)") { state.panel = Panel.EMOTICONS },
        Tool("Clipboard", null, { drawClipboard(it) }) { state.panel = Panel.CLIPBOARD },
        Tool("Letter styles", null, {}, "Aa") {
            state.panel = Panel.KEYS
            if (!state.private) state.styling = true
        },
        Tool("Voice typing", null, { drawMic(it) }) {
            state.panel = Panel.KEYS
            if (!typing.voice()) state.notice = "Turn on a voice typing keyboard in Settings > System > Keyboard, and the mic switches to it"
        },
        Tool("Number row", kb.numberRow, {}, "123") { onKeys(kb.copy(numberRow = !kb.numberRow)) },
        Tool("One-handed", kb.hand != KeyHand.BOTH, { drawOneHand(it) }) { onKeys(kb.copy(hand = if (kb.hand == KeyHand.BOTH) KeyHand.RIGHT else KeyHand.BOTH)) },
        Tool("Keyboard settings", null, { drawGear(it) }) { typing.openSettings() },
        Tool("Switch keyboard", null, { drawGlobe(it) }) { typing.pickKeyboard() },
    )
    Column(Modifier.fillMaxSize()) {
        Title("All tools", skin, state)
        LazyVerticalGrid(GridCells.Adaptive(88.dp), modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(8.dp)) {
            items(tools, key = { it.name }) { tool ->
                val lit = tool.on == true
                Column(
                    Modifier
                        .padding(4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (lit) skin.accent.copy(alpha = 0.35f) else ink.copy(alpha = 0.07f))
                        .semantics { contentDescription = tool.name + (if (tool.on == null) "" else if (lit) ", on" else ", off") }
                        .clickable(onClick = tool.go)
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        val text = tool.text
                        if (text != null) {
                            BasicText(text, style = TextStyle(color = ink, fontSize = if (text.length > 2) 14.sp else 18.sp, fontWeight = FontWeight.Bold))
                        } else {
                            Canvas(Modifier.size(24.dp)) { tool.icon(this, ink) }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    BasicText(tool.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = ink, fontSize = 12.sp, fontFamily = skin.family, textAlign = TextAlign.Center))
                }
            }
        }
    }
}

/** A phone with its keys squeezed to one side. */
private fun DrawScope.drawOneHand(ink: Color) {
    val w = size.minDimension
    drawRoundRect(ink, Offset(w * 0.12f, w * 0.1f), Size(w * 0.76f, w * 0.8f), CornerRadius(w * 0.1f), style = Stroke(w * 0.08f))
    drawRoundRect(ink, Offset(w * 0.38f, w * 0.48f), Size(w * 0.4f, w * 0.32f), CornerRadius(w * 0.05f))
}
