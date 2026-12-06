package com.aether.launcher.ui.buddy

import com.aether.launcher.ui.theme.themed
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Growth
import com.aether.launcher.data.Need
import com.aether.launcher.data.Personality
import com.aether.launcher.ui.components.Pressable

private val Title = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val Section = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
private val Body = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
private val Hint = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)

/**
 * The Buddy House: hold a buddy and let go to open it. Its stage and XP, needs, what it's up
 * to, quick care, the closet and fit shop, the adventure log, what it has noticed about your
 * day and the cards you've collected.
 */
@Composable
fun BuddyHouse(
    open: Boolean,
    life: BuddyLife,
    species: BuddySpecies,
    art: BuddyArt,
    personality: Personality,
    accent: Color,
    habitLabel: String?,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(if (open) 1f else 0f, if (open) spring(dampingRatio = 0.8f, stiffness = 300f) else spring(dampingRatio = 1f, stiffness = 520f))
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!open && !visible) return
    BackHandler(enabled = open) { onDismiss() }
    val j = life.journal
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.82f).dp

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.5f * progress.value.coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .graphicsLayer { translationY = (1f - progress.value) * size.height }
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF2232037), Color(0xF7100E20))))
                .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(84.dp, 92.dp), contentAlignment = Alignment.BottomCenter) {
                    BuddyPortrait(species, art, Modifier.graphicsLayer { scaleX = 1.45f; scaleY = 1.45f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }, stage = j.stage, fit = j.worn, shiny = life.shinyToday)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(species.label, style = Title.themed)
                    BasicText("${Growth.stageNames[j.stage]} · ${personality.label} · ${species.series.label}", style = Hint.themed)
                    Spacer(Modifier.height(8.dp))
                    Bar(Growth.progress(j.xp), accent)
                    Spacer(Modifier.height(4.dp))
                    val next = Growth.nextAt(j.xp)
                    BasicText(if (next == null) "${j.xp} XP · fully grown" else "${j.xp} / $next XP to ${Growth.stageNames[j.stage + 1]}", style = Hint.themed)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("${j.streak}", if (j.streak == 1) "day streak" else "day streak", accent)
                Stat("${j.bestStreak}", "best streak", accent)
                Stat("${j.beads}", "chrome beads", accent)
            }
            Spacer(Modifier.height(10.dp))
            BasicText("Right now: ${life.doing(0)} · feels ${j.needs.mood.lowercase()}", style = Body.themed.copy(color = accent))

            Header("NEEDS")
            Need.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { n ->
                        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                            BasicText(n.label, style = Hint.themed)
                            Spacer(Modifier.height(3.dp))
                            Bar(j.needs[n], needColor(j.needs[n]))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button("Feed · 2", accent) { life.feed()?.let(onToast) ?: onDismiss() }
                Button("Play", accent) { life.play(); onDismiss() }
                Button("Tuck in", accent) { life.tuckIn(); onDismiss() }
                Button("Tidy", accent) { life.tidy(); onDismiss() }
            }

            Header("TELL IT TO")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RingOrders.filter { it != Order.HOUSE }.forEach { o ->
                    Button(o.label, accent) { life.tell(o); onDismiss() }
                }
            }
            Spacer(Modifier.height(6.dp))
            BasicText("Or hold your buddy for a moment: the same commands fan out over it. A tap calls one off.", style = Hint.themed)

            Header("NOTICED")
            if (habitLabel != null) {
                BasicText("You usually open $habitLabel around now. Long-press it and tap Dock to keep it close.", style = Body.themed)
                Spacer(Modifier.height(6.dp))
            }
            if (j.memory.isEmpty()) BasicText("Nothing yet. Give it a day.", style = Hint.themed)
            j.memory.take(6).forEach { (at, what) -> Line(what, ago(at)) }

            Header("CLOSET")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("No fit", j.worn == null, accent) { life.wear(null) }
                Fit.entries.filter { it in j.owned }.forEach { f -> Pill(f.label, j.worn == f, accent) { life.wear(f) } }
            }
            Spacer(Modifier.height(10.dp))
            BasicText("Fit shop", style = Body.themed)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Fit.entries.filter { it.beads > 0 && it !in j.owned }.forEach { f ->
                    Pill("${f.label} · ${f.beads}", false, accent) { life.buy(f)?.let(onToast) }
                }
            }
            Spacer(Modifier.height(4.dp))
            BasicText("Beads come from days together, adventures and gifts. Nothing here costs real money.", style = Hint.themed)

            Header("ADVENTURES")
            if (j.log.isEmpty()) BasicText("Leave the phone for half an hour or more and it might go exploring.", style = Hint.themed)
            j.log.take(8).forEach { a -> Line(a.text, ago(a.at)) }
            if (j.trinkets.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                BasicText("Shelf: ${j.trinkets.take(10).joinToString(", ")}${if (j.trinkets.size > 10) " and ${j.trinkets.size - 10} more" else ""}", style = Hint.themed)
            }

            Header("CARDS · ${j.cards.size} OF ${BuddySpecies.entries.size}")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(j.cards.keys.sortedBy { it.ordinal }, key = { it.name }) { sp ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BuddyPortrait(sp, art)
                        BasicText(sp.label, style = Hint.themed.copy(fontSize = 10.sp), maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            BasicText("A card for every buddy that has lived with you or come to visit.", style = Hint.themed)

            extra()
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun Header(text: String) {
    Spacer(Modifier.height(20.dp))
    BasicText(text, style = Section.themed)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Bar(value: Float, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(7.dp)) {
        val r = CornerRadius(size.height / 2f)
        drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = r)
        drawRoundRect(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)), size = Size(size.width * value.coerceIn(0.02f, 1f), size.height), cornerRadius = r)
        drawRoundRect(Color.White.copy(alpha = 0.25f), topLeft = Offset(0f, 0f), size = Size(size.width * value.coerceIn(0.02f, 1f), size.height * 0.4f), cornerRadius = r)
    }
}

private fun needColor(v: Float): Color = when {
    v > 0.6f -> Color(0xFF5CFFA8)
    v > 0.3f -> Color(0xFFFFD23F)
    else -> Color(0xFFFF5C6C)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Stat(value: String, label: String, accent: Color) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.06f)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(value, style = Title.themed.copy(fontSize = 18.sp, color = accent))
        BasicText(label, style = Hint.themed.copy(fontSize = 10.5.sp))
    }
}

@Composable
private fun Line(text: String, at: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        BasicText(text, style = Body.themed.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal), modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        BasicText(at, style = Hint.themed.copy(fontSize = 11.sp))
    }
}

@Composable
internal fun Pill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Pressable(onClick = onClick, burstColor = accent) {
        BasicText(
            label,
            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal).themed,
            modifier = Modifier
                .clip(shape)
                .background(if (selected) accent.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.07f))
                .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), shape)
                .padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}

@Composable
internal fun Button(label: String, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Pressable(onClick = onClick, burstColor = accent) {
        BasicText(
            label,
            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed,
            modifier = Modifier.clip(shape).background(accent.copy(alpha = 0.22f)).border(1.dp, accent.copy(alpha = 0.6f), shape).padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

internal fun ago(at: Long, now: Long = System.currentTimeMillis()): String {
    val m = ((now - at) / 60_000L).coerceAtLeast(0)
    return when {
        m < 1 -> "now"
        m < 60 -> "${m}m"
        m < 24 * 60 -> "${m / 60}h"
        else -> "${m / (24 * 60)}d"
    }
}
