package com.aether.launcher.ui.overlay

import com.aether.launcher.ui.theme.themed
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.Fit
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.LookGuide
import com.aether.launcher.data.LookLayer
import com.aether.launcher.data.Preset
import com.aether.launcher.data.Social
import com.aether.launcher.ui.buddy.BuddyLife
import com.aether.launcher.ui.buddy.BuddyPortrait
import com.aether.launcher.ui.buddy.Button
import com.aether.launcher.ui.buddy.Pill

private val Title = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val Body = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
private val Hint = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp)

/**
 * The look guide's box: type what you want, see what changed, undo it. Commands that aren't
 * about the look (focus, open an app) go to [onAction].
 */
@Composable
fun LookGuideBox(settings: LauncherSettings, accent: Color, onChange: (LauncherSettings) -> Unit, onAction: (LookGuide.Action) -> Unit) {
    var text by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }
    var undo by remember { mutableStateOf<LauncherSettings?>(null) }
    fun go(input: String) {
        val r = LookGuide.interpret(input, settings)
        when {
            r.action != null -> {
                reply = when (val a = r.action) {
                    is LookGuide.Action.Focus -> "Focus for ${a.minutes} min"
                    is LookGuide.Action.Open -> "Opening ${a.query}"
                    LookGuide.Action.EndFocus -> "Focus off"
                }
                undo = null
                onAction(r.action)
            }
            r.settings != null -> {
                undo = settings
                onChange(r.settings)
                reply = r.reply
            }
            else -> {
                reply = r.reply
                undo = null
            }
        }
        text = ""
    }
    BasicTextField(
        value = text,
        onValueChange = { text = it.take(120) },
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp).themed,
        cursorBrush = SolidColor(accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (text.isNotBlank()) go(text) }),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (text.isEmpty()) BasicText("Say what you want: \"make it gold\", \"cozy\"…", style = Hint.themed)
            inner()
        },
    )
    Spacer(Modifier.height(8.dp))
    if (reply.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(reply, style = Body.themed.copy(fontSize = 13.sp, color = accent), modifier = Modifier.weight(1f))
            undo?.let { before ->
                Spacer(Modifier.width(8.dp))
                Pill("Undo", false, accent) {
                    onChange(before)
                    undo = null
                    reply = "Undone"
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (e in LookGuide.examples) Pill(e, false, accent) { go(e) }
    }
    Spacer(Modifier.height(6.dp))
    BasicText("Rules, not AI: it knows every option by name, plus colors, vibes and a few commands. Works offline.", style = Hint.themed)
}

/** What arrives in a link, a shared message or a QR picture. */
@Composable
fun ImportSheet(
    found: Social.Found?,
    settings: LauncherSettings,
    life: BuddyLife,
    accent: Color,
    onApply: (LauncherSettings) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(found) }
    if (found != null) shown = found
    val open = found != null
    LaunchedEffect(open) {
        progress.animateTo(if (open) 1f else 0f, if (open) spring(dampingRatio = 0.8f, stiffness = 300f) else spring(dampingRatio = 1f, stiffness = 520f))
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    val item = shown ?: return
    if (!open && !visible) return
    BackHandler(enabled = open) { onDismiss() }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.55f * progress.value.coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = (1f - progress.value) * size.height }
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF2232037), Color(0xF7100E20))))
                .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
            Spacer(Modifier.height(14.dp))
            when (item) {
                is Social.Found.Look -> {
                    val s = item.settings
                    val name = Preset.entries.firstOrNull { it.matches(s) }?.label ?: "${s.material.label} on ${s.theme.label}"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Portrait(s.buddySpecies, s.buddyArt)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            BasicText("A friend's look", style = Hint.themed)
                            BasicText(name, style = Title.themed)
                            BasicText("${s.clockFont.label} clock, ${s.iconShape.label.lowercase()} icons, ${s.buddySpecies.label} in ${s.buddyArt.label.lowercase()}", style = Hint.themed)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    for (layer in LookLayer.entries) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                BasicText(layer.label, style = Body.themed)
                                BasicText(layer.blurb, style = Hint.themed)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button("Take", accent) {
                                onApply(layer.apply(settings, s))
                                onToast(if (layer == LookLayer.ALL) "Look applied" else "${layer.label.removePrefix("Just the ").replaceFirstChar { it.uppercase() }} applied")
                                onDismiss()
                            }
                        }
                    }
                }
                is Social.Found.BuddyVisit -> {
                    val v = item.visit
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Portrait(v.species, v.art, v.stage, v.fit)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            BasicText("Knock knock", style = Hint.themed)
                            BasicText("${v.name} the ${v.species.label}", style = Title.themed)
                            BasicText("wants to hang out with your crew for ${Social.VISIT_HOURS} hours. ${v.personality.label}, ${v.art.label.lowercase()} style.", style = Hint.themed)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button("Let them in", accent) {
                            if (!settings.buddyLife) onToast("Turn on Buddy life to have visitors") else {
                                life.hostVisitor(v.visitor(System.currentTimeMillis()))
                                onToast("${v.name} is here! They'll stay ${Social.VISIT_HOURS} hours")
                            }
                            onDismiss()
                        }
                        Pill("Not now", false, accent, onDismiss)
                    }
                }
                is Social.Found.BuddyGift -> {
                    val g = item.gift
                    BasicText("A gift!", style = Hint.themed)
                    BasicText(g.label.replaceFirstChar { it.uppercase() }, style = Title.themed)
                    BasicText("From a friend's buddy to yours. Each gift opens once per phone.", style = Hint.themed)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button("Open it", accent) {
                            onToast(life.openGift(g, item.code))
                            onDismiss()
                        }
                        Pill("Later", false, accent, onDismiss)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Portrait(species: com.aether.launcher.data.BuddySpecies, art: com.aether.launcher.data.BuddyArt, stage: Int = 1, fit: Fit? = null) {
    Box(Modifier.size(76.dp, 84.dp), contentAlignment = Alignment.BottomCenter) {
        BuddyPortrait(species, art, Modifier.graphicsLayer { scaleX = 1.3f; scaleY = 1.3f; transformOrigin = TransformOrigin(0.5f, 1f) }, stage = stage, fit = fit)
    }
}

/**
 * In the Buddy House: send your buddy to visit a friend, or wrap a gift. The fit and beads
 * leave your closet when the code is made.
 */
@Composable
fun FriendsPanel(life: BuddyLife, accent: Color, onInvite: () -> Unit, onGift: (String) -> Unit, onToast: (String) -> Unit) {
    var giftFit by remember { mutableStateOf<Fit?>(null) }
    var beads by remember { mutableIntStateOf(0) }
    val j = life.journal
    Spacer(Modifier.height(20.dp))
    BasicText("FRIENDS", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp).themed)
    Spacer(Modifier.height(8.dp))
    BasicText("No accounts and no server: visits and gifts travel as a code or a QR card in any chat.", style = Hint.themed)
    Spacer(Modifier.height(10.dp))
    Button("Send my buddy to visit", accent, onInvite)
    Spacer(Modifier.height(12.dp))
    BasicText("Wrap a gift", style = Body.themed)
    Spacer(Modifier.height(6.dp))
    val giveable = j.owned.filter { it != Fit.UMBRELLA }.sortedBy { it.ordinal }
    if (giveable.isEmpty()) BasicText("No fits to give yet. Beads work too.", style = Hint.themed)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (f in giveable) Pill(f.label, giftFit == f, accent) { giftFit = if (giftFit == f) null else f }
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText("Beads: $beads of ${j.beads}", style = Body.themed, modifier = Modifier.weight(1f))
        Pill("−5", false, accent) { beads = (beads - 5).coerceAtLeast(0) }
        Spacer(Modifier.width(6.dp))
        Pill("+5", false, accent) { beads = (beads + 5).coerceAtMost(minOf(j.beads, 255)) }
    }
    Spacer(Modifier.height(8.dp))
    Button("Wrap it and share", accent) {
        val problem = life.packGift(giftFit, beads)
        if (problem != null) onToast(problem) else {
            onGift(Social.giftCode(Social.newGift(giftFit, beads)))
            giftFit = null
            beads = 0
        }
    }
}
