package com.aether.launcher.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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
 * The strip over the keys: suggestions while you type a word; otherwise the toolbar, laid out
 * like the phone keyboard's (every tool, stickers, GIFs, letter styles, settings, clipboard and
 * the mic); the letter style picker; or, while you search for an emoji, GIF or sticker, the
 * search and what it finds.
 */
@Composable
internal fun KeyStrip(state: KeyboardState, typing: Typing, skin: KeySkin, height: Dp, onKeys: (KeyboardSettings) -> Unit) {
    Box(Modifier.fillMaxWidth().height(height)) {
        when {
            state.search != null -> SearchStrip(state, typing, skin)
            state.styling -> StylePicker(state, skin, onKeys)
            state.suggestions.isNotEmpty() -> Suggestions(state.suggestions, skin) { typing.pick(it) }
            else -> Toolbar(state, typing, skin)
        }
    }
}

@Composable
private fun Suggestions(list: List<Suggestion>, skin: KeySkin, onPick: (Suggestion) -> Unit) {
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
    }
}

/** How recent a copy must be to be offered for pasting on the toolbar, ms. */
private const val FRESH_CLIP = 60_000L

@Composable
private fun Toolbar(state: KeyboardState, typing: Typing, skin: KeySkin) {
    val ink = skin.stripText
    val fresh = state.clips.firstOrNull()?.takeIf { !it.hidden && !state.private && System.currentTimeMillis() - it.at < FRESH_CLIP && it.at != state.pasted }
    Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolIcon("All tools", ink, Modifier.weight(1f)) { state.panel = Panel.TOOLS }
        if (fresh != null) {
            // Something you just copied, ready to paste.
            Row(
                Modifier
                    .weight(5f)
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
        } else {
            ToolIcon("Stickers", ink, Modifier.weight(1f)) { state.panel = Panel.STICKERS }
            ToolText("GIFs", "GIF", ink, skin, Modifier.weight(1f), boxed = true) { state.panel = Panel.GIFS }
            if (state.private || state.field.incognito) {
                ToolIcon("Private: nothing learned", ink.copy(alpha = 0.7f), Modifier.weight(1f)) { state.notice = "Private: nothing you type here is learned or shown" }
            } else {
                val style = state.style
                ToolText("Letter styles", if (style == LetterStyle.NORMAL) "Aa" else style.apply("Aa"), ink, skin, Modifier.weight(1f)) { state.styling = true }
            }
            ToolIcon("Keyboard settings", ink, Modifier.weight(1f)) { typing.openSettings() }
            ToolIcon("Clipboard", ink, Modifier.weight(1f)) { state.panel = Panel.CLIPBOARD }
        }
        // The mic sits in its own circle at the end, like on the phone's keyboard.
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.12f))
                    .semantics { contentDescription = "Voice typing" }
                    .clickable { if (!typing.voice()) state.notice = "Turn on a voice typing keyboard in Settings > System > Keyboard, and the mic switches to it" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(20.dp)) { drawMic(ink) }
            }
        }
    }
}

@Composable
private fun ToolIcon(description: String, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).semantics { contentDescription = description }.clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp)) { toolIcon(description, ink) }
        }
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

@Composable
private fun ToolText(description: String, text: String, ink: Color, skin: KeySkin, modifier: Modifier, boxed: Boolean = false, onClick: () -> Unit) {
    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .semantics { contentDescription = description }
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val label = TextStyle(color = ink, fontSize = if (boxed) 12.sp else 16.sp, fontWeight = FontWeight.Bold, fontFamily = if (boxed) null else skin.family, letterSpacing = if (boxed) 1.sp else 0.sp)
            if (boxed) {
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = 0.16f)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                    BasicText(text, maxLines = 1, style = label)
                }
            } else {
                BasicText(text, maxLines = 1, style = label)
            }
        }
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
    val what = when (state.panel) {
        Panel.GIFS -> "GIFs"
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
            if (state.panel == Panel.EMOJI) {
                EmojiResults(state, typing, skin, query)
            } else {
                MomentResults(state, skin, query)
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
    val m = state.emoji
    val next = m.copy(recents = (listOf(text) + m.recents.filter { it != text }).take(RECENT_EMOJI))
    state.emoji = next
    state.onEmoji(next)
}

/** How many recent emoji are kept: four rows. */
internal const val RECENT_EMOJI = 36
