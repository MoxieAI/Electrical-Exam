package com.aether.launcher.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.KeyboardSettings

/**
 * The strip over the keys: suggestions while you type a word; other ways to say the word you
 * just typed; otherwise the toolbar, laid out like the phone keyboard's (every tool, stickers,
 * GIFs, letter styles, settings, clipboard and the mic); the letter style picker; or, while you
 * search for an emoji, GIF or sticker, the search and what it finds.
 */
@Composable
internal fun KeyStrip(state: KeyboardState, typing: Typing, skin: KeySkin, height: Dp, onKeys: (KeyboardSettings) -> Unit) {
    Box(Modifier.fillMaxWidth().height(height)) {
        val erasing = state.erasing
        val ways = state.ways
        when {
            erasing != null -> EraseStrip(erasing, skin)
            state.search != null -> SearchStrip(state, typing, skin)
            state.styling -> StylePicker(state, skin, onKeys)
            state.suggestions.isNotEmpty() -> Suggestions(state.suggestions, state.emojiHint, skin, onPick = { typing.pick(it) }) { e ->
                typing.addEmoji(e)
                rememberEmoji(state, e)
            }
            ways != null -> WaysStrip(ways, skin, onSay = { typing.sayInstead(it) }) { typing.hideWays() }
            else -> Toolbar(state, typing, skin)
        }
    }
}

/** Sliding left from delete: what goes when you let go. */
@Composable
private fun EraseStrip(words: String, skin: KeySkin) {
    val ink = skin.stripText
    Row(
        Modifier.fillMaxSize().padding(horizontal = 14.dp).semantics { contentDescription = if (words.isEmpty()) "Slide left to delete words" else "Deleting $words" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) { drawBackspace(center, SolidColor(ink), density) }
        Spacer(Modifier.width(10.dp))
        BasicText(
            if (words.isEmpty()) "Slide left to delete words" else "Delete “${words.replace('\n', ' ')}”",
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.weight(1f),
            style = TextStyle(color = if (words.isEmpty()) ink.copy(alpha = 0.6f) else ink, fontSize = 15.sp, fontFamily = skin.family),
        )
    }
}

@Composable
private fun Suggestions(list: List<Suggestion>, emoji: String?, skin: KeySkin, onPick: (Suggestion) -> Unit, onEmoji: (String) -> Unit) {
    // Always three places, so words don't jump around as you type.
    val slots = if (list.size >= 3) list.take(3) else listOf(null) + list + List(2 - list.size) { null }
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        slots.forEachIndexed { i, s ->
            if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight(0.5f).background(skin.stripText.copy(alpha = 0.18f)))
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (s == null) Modifier else Modifier
                            .semantics { contentDescription = "Suggestion ${s.text}" }
                            .clickable { onPick(s) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (s != null) {
                    val shown = if (s.typed && !s.main && i != 1) "“${s.text}”" else s.text
                    BasicText(
                        shown,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp),
                        style = TextStyle(
                            color = if (s.main) skin.accentText else skin.stripText,
                            fontSize = 16.sp,
                            fontWeight = if (s.main || i == 1) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = skin.family,
                        ),
                    )
                }
            }
        }
        // An emoji for the word, at the end, like the phone keyboard's.
        if (emoji != null) {
            Box(Modifier.width(1.dp).fillMaxHeight(0.5f).background(skin.stripText.copy(alpha = 0.18f)))
            Box(
                Modifier.width(52.dp).fillMaxHeight().semantics { contentDescription = "Add $emoji" }.clickable { onEmoji(emoji) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(emoji, style = TextStyle(fontSize = 22.sp))
            }
        }
    }
}

/**
 * Other ways to say the word just typed: your word, then ≈ and the other ways. Tap one and it
 * takes your word's place; the one in the text is lit, and your word stays first so you can go
 * back. Nothing moves as you swap, so the one you tapped stays under your finger.
 */
@Composable
private fun WaysStrip(ways: Ways, skin: KeySkin, onSay: (String) -> Unit, onHide: () -> Unit) {
    val ink = skin.stripText
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        // A new word starts at the start, not where the last one was scrolled to.
        key(ways.word) {
            val scroll = rememberScrollState()
            Row(
                Modifier
                    .weight(1f)
                    .fadedEdges(scroll)
                    .horizontalScroll(scroll)
                    .padding(horizontal = 8.dp)
                    .semantics { contentDescription = "Other ways to say ${ways.word}" },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WayChip("“${ways.word}”", ways.word, ways.shown == ways.word, skin, onSay)
                BasicText("≈", modifier = Modifier.padding(horizontal = 2.dp), style = TextStyle(color = ink.copy(alpha = 0.6f), fontSize = 20.sp, fontWeight = FontWeight.Bold))
                ways.options.forEach { way -> WayChip(way, way, way == ways.shown, skin, onSay) }
            }
        }
        Box(
            Modifier.size(40.dp).semantics { contentDescription = "Hide other ways" }.clickable(onClick = onHide),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(12.dp)) { drawClose(ink.copy(alpha = 0.7f)) }
        }
    }
}

/** One way to say it: lit when it's the one in the text. */
@Composable
private fun WayChip(label: String, way: String, on: Boolean, skin: KeySkin, onSay: (String) -> Unit) {
    Box(
        Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (on) skin.accent.copy(alpha = 0.35f) else skin.stripText.copy(alpha = 0.08f))
            .semantics { contentDescription = if (on) "$way, in your text" else "Say $way instead" }
            .clickable(enabled = !on) { onSay(way) }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(color = if (on) skin.accentText else skin.stripText, fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, fontFamily = skin.family),
        )
    }
}

/** The ends of a scrolling row fade out where there's more to scroll to. */
private fun Modifier.fadedEdges(scroll: ScrollState): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = FADE.toPx().coerceAtMost(size.width / 2f)
        if (fade <= 0f) return@drawWithContent
        if (scroll.canScrollBackward) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade), size = Size(fade, size.height), blendMode = BlendMode.DstIn)
        }
        if (scroll.canScrollForward) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                topLeft = Offset(size.width - fade, 0f),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/** How wide the fade at a scrolling row's ends is. */
private val FADE = 20.dp

/** How recent a copy must be to be offered for pasting on the toolbar, ms. */
private const val FRESH_CLIP = 60_000L

/** Each tool's place on the toolbar: what you touch. */
private val TOOL = 40.dp

/** How big each tool's picture is: the phone keyboard's size. */
private val TOOL_ICON = 14.dp

/** Keys across the top row of letters, which the tools line up over. */
private const val KEYS_ACROSS = 10

/**
 * Where the tools sit on a toolbar [width] across, as on the phone keyboard: the first over the
 * first key, the mic over the last, the rest evenly between. This is how far in from each side
 * the first and last places start.
 */
internal fun toolEdge(width: Dp): Dp = (width / (KEYS_ACROSS * 2) - TOOL / 2).coerceAtLeast(0.dp)

@Composable
private fun Toolbar(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val ink = skin.stripText
    val fresh = state.clips.firstOrNull()?.takeIf { !it.hidden && !state.private && System.currentTimeMillis() - it.at < FRESH_CLIP && it.at != state.pasted }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = toolEdge(maxWidth)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolIcon("All tools", ink) { state.panel = Panel.TOOLS }
            if (fresh != null) {
                PasteChip(fresh, state, typing, skin, Modifier.weight(1f))
            } else {
                ToolIcon("Stickers", ink) { state.panel = Panel.STICKERS }
                ToolText("GIFs", "GIF", TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)) { state.panel = Panel.GIFS }
                if (state.private || state.field.incognito) {
                    ToolIcon("Private: nothing learned", ink.copy(alpha = 0.7f)) { state.notice = "Private: nothing you type here is learned or shown" }
                } else {
                    val style = state.style
                    val aa = if (style == LetterStyle.NORMAL) "Aa" else style.apply("Aa")
                    ToolText("Letter styles", aa, TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = skin.family)) { state.styling = true }
                }
                ToolIcon("Keyboard settings", ink) { typing.openSettings() }
                ToolIcon("Clipboard", ink) { state.panel = Panel.CLIPBOARD }
            }
            // The mic sits in its own small circle at the end, like on the phone's keyboard.
            Box(
                Modifier
                    .size(TOOL)
                    .clip(CircleShape)
                    .semantics { contentDescription = "Voice typing" }
                    .clickable { if (!typing.voice()) state.notice = "Turn on a voice typing keyboard in Settings > System > Keyboard, and the mic switches to it" },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(ink.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(16.dp)) { drawMic(ink) }
                }
            }
        }
    }
}

/** Something you just copied, ready to paste, in place of the middle tools. */
@Composable
private fun PasteChip(fresh: Clip, state: KeyboardState, typing: Typing, skin: KeySkin, modifier: Modifier) {
    val ink = skin.stripText
    Row(
        modifier
            .padding(horizontal = 6.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(ink.copy(alpha = 0.1f))
            .semantics { contentDescription = "Paste ${fresh.text.take(40)}" }
            .clickable {
                state.pasted = fresh.at
                typing.insert(fresh.text)
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(16.dp)) { drawClipboard(ink) }
        Spacer(Modifier.width(8.dp))
        BasicText(fresh.text.replace('\n', ' '), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), style = TextStyle(color = ink, fontSize = 14.sp, fontFamily = skin.family))
        Box(Modifier.size(28.dp).semantics { contentDescription = "Not now" }.clickable { state.pasted = fresh.at }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(10.dp)) { drawClose(ink.copy(alpha = 0.7f)) }
        }
    }
}

@Composable
private fun ToolIcon(description: String, ink: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(TOOL).clip(CircleShape).semantics { contentDescription = description }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(TOOL_ICON)) { toolIcon(description, ink) }
    }
}

private fun DrawScope.toolIcon(description: String, ink: Color) = when (description) {
    "All tools" -> drawTiles(ink)
    "Stickers" -> drawStickerIcon(ink)
    "Keyboard settings" -> drawGear(ink)
    "Clipboard" -> drawClipboard(ink)
    "Private: nothing learned" -> drawLock(ink)
    else -> drawGlobe(ink)
}

/** A tool that's a word, like GIF; as wide as it needs, if that's more than the others. */
@Composable
private fun ToolText(description: String, text: String, style: TextStyle, onClick: () -> Unit) {
    Box(
        Modifier
            .widthIn(min = TOOL)
            .height(TOOL)
            .clip(RoundedCornerShape(TOOL / 2))
            .semantics { contentDescription = description }
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, maxLines = 1, softWrap = false, style = style)
    }
}

@Composable
private fun StylePicker(state: KeyboardState, skin: KeySkin, onKeys: (KeyboardSettings) -> Unit) {
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LetterStyle.entries.forEach { style ->
                val on = state.keys.letterStyle == style
                Box(
                    Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (on) skin.accent.copy(alpha = 0.35f) else skin.stripText.copy(alpha = 0.08f))
                        .semantics { contentDescription = "Letter style ${style.label}" }
                        .clickable {
                            onKeys(state.keys.copy(letterStyle = style))
                            state.styling = false
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(style.apply(style.label), maxLines = 1, style = TextStyle(color = skin.stripText, fontSize = 15.sp, fontFamily = skin.family))
                }
            }
        }
        Box(
            Modifier.size(40.dp).semantics { contentDescription = "Close letter styles" }.clickable { state.styling = false },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(14.dp)) { drawClose(skin.stripText) }
        }
    }
}

/** Searching: what you've typed so far, and what it finds as you type. Enter shows it all in the panel. */
@Composable
private fun SearchStrip(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val ink = skin.stripText
    val query = state.search.orEmpty()
    val web = if (state.panel == Panel.GIFS) GifService.of(state.gifKey) else null
    val what = when (state.panel) {
        Panel.GIFS -> web?.label ?: "GIFs"
        Panel.STICKERS -> "stickers"
        else -> "emoji"
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).semantics { contentDescription = "Close search" }.clickable { state.search = null }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(18.dp)) { drawBack(ink) }
            }
            Row(
                Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(18.dp)).background(ink.copy(alpha = 0.1f)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(16.dp)) { drawSearch(ink.copy(alpha = 0.7f)) }
                Spacer(Modifier.width(8.dp))
                BasicText(
                    if (query.isEmpty()) "Search $what" else "$query|",
                    maxLines = 1,
                    modifier = Modifier.semantics { contentDescription = "Search for $what" },
                    style = TextStyle(color = if (query.isEmpty()) ink.copy(alpha = 0.55f) else ink, fontSize = 16.sp, fontFamily = skin.family),
                )
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
            when {
                state.panel == Panel.EMOJI -> EmojiResults(state, typing, skin, query)
                web != null -> Hint(if (query.isBlank()) "Type anything: party, cat, happy dance…" else "Enter searches ${web.label} for “${query.trim()}”", skin)
                else -> MomentResults(state, skin, query)
            }
        }
    }
}

@Composable
private fun EmojiResults(state: KeyboardState, typing: Typing, skin: KeySkin, query: String) {
    val context = LocalContext.current
    val groups = remember { EmojiBook.get(context) }
    val found = remember(query, groups) { EmojiBook.search(groups, query) }
    if (found.isEmpty()) {
        BasicText(
            if (query.isBlank()) "Type a word: smile, heart, cat…" else "No emoji for “$query”",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = TextStyle(color = skin.stripText.copy(alpha = 0.6f), fontSize = 14.sp, fontFamily = skin.family),
        )
        return
    }
    LazyRow(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        items(found, key = { it.text }) { e ->
            val shown = state.emoji.tones[e.text] ?: e.text
            Box(
                Modifier.size(44.dp).semantics { contentDescription = e.name }.clickable { pickEmoji(state, typing, shown) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(shown, style = TextStyle(fontSize = 26.sp))
            }
        }
    }
}

/** A line of help under a search. */
@Composable
private fun Hint(text: String, skin: KeySkin) {
    BasicText(
        text,
        modifier = Modifier.padding(horizontal = 16.dp),
        style = TextStyle(color = skin.stripText.copy(alpha = 0.6f), fontSize = 14.sp, fontFamily = skin.family),
    )
}

@Composable
private fun MomentResults(state: KeyboardState, skin: KeySkin, query: String) {
    val found = Moment.entries.filter { query.isNotBlank() && it.matches(query) }
    if (found.isEmpty()) {
        BasicText(
            if (query.isBlank()) "Type a word: hi, love, lol, night…" else "Nothing for “$query” yet: try hi, love or lol",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = TextStyle(color = skin.stripText.copy(alpha = 0.6f), fontSize = 14.sp, fontFamily = skin.family),
        )
        return
    }
    LazyRow(Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        items(found) { m ->
            Box(
                Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.accent.copy(alpha = 0.3f))
                    .semantics { contentDescription = "Show ${m.label}" }
                    .clickable {
                        state.filter = m.label
                        state.search = null
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(m.label, style = TextStyle(color = skin.stripText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = skin.family))
            }
        }
    }
}

/** Types an emoji and puts it first in your recent ones. */
internal fun pickEmoji(state: KeyboardState, typing: Typing, text: String) {
    typing.insert(text)
    rememberEmoji(state, text)
}

/** Puts an emoji first in your recent ones. */
internal fun rememberEmoji(state: KeyboardState, text: String) {
    val m = state.emoji
    val next = m.copy(recents = (listOf(text) + m.recents.filter { it != text }).take(RECENT_EMOJI))
    state.emoji = next
    state.onEmoji(next)
}

/** How many recent emoji are kept: four rows. */
internal const val RECENT_EMOJI = 36
