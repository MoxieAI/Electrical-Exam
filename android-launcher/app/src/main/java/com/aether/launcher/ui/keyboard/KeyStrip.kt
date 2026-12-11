package com.aether.launcher.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.KeyboardSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The strip over the keys: suggestions while you type a word; otherwise the toolbar (keyboard
 * settings, letter styles, the keyboard switcher); or the letter style picker.
 */
@Composable
internal fun KeyStrip(state: KeyboardState, typing: Typing, skin: KeySkin, height: Dp, onKeys: (KeyboardSettings) -> Unit) {
    Box(Modifier.fillMaxWidth().height(height)) {
        when {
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

@Composable
private fun Toolbar(state: KeyboardState, typing: Typing, skin: KeySkin) {
    Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolButton("Keyboard settings", skin) { typing.openSettings() }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .semantics { contentDescription = "Letter styles" }
                .clickable { if (!state.private) state.styling = true }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val style = state.style
            BasicText(
                if (style == LetterStyle.NORMAL) "Aa" else style.apply("Aa") + "  " + style.label,
                style = TextStyle(color = if (state.private) skin.stripText.copy(alpha = 0.3f) else skin.stripText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = skin.family),
            )
        }
        Spacer(Modifier.weight(1f))
        if (state.private || state.field.incognito) {
            BasicText("Private: nothing learned", style = TextStyle(color = skin.stripText.copy(alpha = 0.55f), fontSize = 12.sp, fontFamily = skin.family))
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).semantics { contentDescription = "Switch keyboard" }.clickable { typing.pickKeyboard() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp)) { drawGlobe(skin.stripText) }
        }
    }
}

@Composable
private fun ToolButton(description: String, skin: KeySkin, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).semantics { contentDescription = description }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) { drawGear(skin.stripText) }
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
            Canvas(Modifier.size(14.dp)) {
                val s = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(skin.stripText, Offset.Zero, Offset(size.width, size.height), strokeWidth = s.width, cap = StrokeCap.Round)
                drawLine(skin.stripText, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = s.width, cap = StrokeCap.Round)
            }
        }
    }
}

/** A cog: a ring with eight teeth. */
private fun DrawScope.drawGear(color: Color) {
    val c = center
    val r = size.minDimension / 2f
    for (i in 0 until 8) {
        val a = i * PI.toFloat() / 4f
        drawLine(color, c + Offset(cos(a), sin(a)) * (r * 0.55f), c + Offset(cos(a), sin(a)) * r, strokeWidth = r * 0.32f, cap = StrokeCap.Round)
    }
    drawCircle(color, radius = r * 0.62f, center = c)
    drawCircle(Color.Black.copy(alpha = 0.55f), radius = r * 0.26f, center = c)
}

/** A globe: the usual "switch keyboard" sign. */
private fun DrawScope.drawGlobe(color: Color) {
    val r = size.minDimension / 2f
    val s = Stroke(r * 0.16f)
    drawCircle(color, radius = r * 0.9f, style = s)
    drawOval(color, topLeft = Offset(center.x - r * 0.4f, center.y - r * 0.9f), size = androidx.compose.ui.geometry.Size(r * 0.8f, r * 1.8f), style = s)
    drawLine(color, Offset(center.x - r * 0.9f, center.y), Offset(center.x + r * 0.9f, center.y), strokeWidth = s.width)
}
