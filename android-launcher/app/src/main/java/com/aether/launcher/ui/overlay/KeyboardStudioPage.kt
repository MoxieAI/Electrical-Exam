package com.aether.launcher.ui.overlay

import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aether.launcher.data.KeyBackdrop
import com.aether.launcher.data.KeyColors
import com.aether.launcher.data.KeyHand
import com.aether.launcher.data.KeyLook
import com.aether.launcher.data.KeyMotion
import com.aether.launcher.data.KeyShape
import com.aether.launcher.data.KeySound
import com.aether.launcher.data.KeyVault
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.LookGroup
import com.aether.launcher.data.Prefs
import com.aether.launcher.data.Preset
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.WordWays
import com.aether.launcher.data.keysFor
import com.aether.launcher.data.motionFor
import com.aether.launcher.data.shuffled
import com.aether.launcher.system.Dictionary
import com.aether.launcher.system.KeyPhoto
import com.aether.launcher.ui.fx.swipeRibbon
import com.aether.launcher.ui.keyboard.ChromeKeyboard
import com.aether.launcher.ui.keyboard.FieldKind
import com.aether.launcher.ui.keyboard.GlideTyping
import com.aether.launcher.ui.keyboard.KeyboardState
import com.aether.launcher.ui.keyboard.LetterStyle
import com.aether.launcher.ui.keyboard.PracticeField
import com.aether.launcher.ui.keyboard.Speller
import com.aether.launcher.ui.keyboard.Typing
import com.aether.launcher.ui.keyboard.reducedMotion
import com.aether.launcher.ui.theme.textFamily
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val StudioTitle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val StudioBody = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
private val StudioHint = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.5.sp)

/** Keyboard sizes offered: key height, percent of normal. */
private val Heights = listOf(70 to "Mini", 80 to "Compact", 90 to "Short", 100 to "Normal", 115 to "Tall", 130 to "Extra tall", 150 to "Giant")

/** Letter sizes offered, percent of normal. */
private val LetterSizes = listOf(85 to "Smaller letters", 100 to "Regular letters", 120 to "Bigger letters", 140 to "Giant letters")

/** How much a photo behind the keys is shaded, percent. */
/** How far up off the bottom the keyboard sits, dp. */
private val Lifts = listOf(0 to "At the bottom", 12 to "A little higher", 24 to "Higher", 40 to "Highest")

private val Shades = listOf(0 to "No shade", 20 to "Light shade", 35 to "Medium shade", 60 to "Heavy shade")

/**
 * Chrome Keys, made yours: every setting of the keyboard, with the keyboard itself at the bottom
 * and a field to try it in, so each change shows (and types) right away. Changes are saved as
 * they're made and the keyboard picks them up the next time it opens in an app.
 */
@Composable
fun KeyboardStudioPage(open: Boolean, settings: LauncherSettings, accent: Color, onDismiss: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(
            if (open) 1f else 0f,
            if (open) spring(dampingRatio = 0.85f, stiffness = 300f) else spring(dampingRatio = 1f, stiffness = 500f),
        )
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!open && !visible) return
    BackHandler(enabled = open) { onDismiss() }

    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var keys by remember { mutableStateOf(prefs.keyboard()) }
    var words by remember { mutableStateOf(prefs.keyboardWords()) }
    val vault = remember { KeyVault(context) }
    val state = remember {
        KeyboardState().apply {
            this.keys = keys
            pins = vault.pins()
            onPins = { vault.setPins(it) }
            gifKey = vault.gifKey()
            onGifKey = { vault.setGifKey(it) }
        }
    }
    val field = remember { PracticeField() }
    val typing = remember { Typing(state, field) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var photoTrouble by remember { mutableStateOf(false) }
    SideEffect { state.settings = settings }
    LaunchedEffect(typing) {
        typing.onLearned = {
            words = it
            prefs.setKeyboardWords(it)
        }
        field.onMoved = { typing.cursorMoved(it, it) }
        field.onPickKeyboard = { context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker() }
        field.onSettings = { scope.launch { scroll.animateScrollTo(0) } }
        typing.start("", 0, 0, FieldKind())
        Dictionary.get(context) { lexicon ->
            typing.speller = Speller(lexicon).apply { setLearned(words) }
            typing.glider = GlideTyping(lexicon)
            typing.thesaurus = Dictionary.ways
            typing.restyle()
        }
    }
    fun change(k: KeyboardSettings) {
        keys = k
        prefs.setKeyboard(k)
        state.keys = k
        typing.restyle()
    }
    // Your photo behind the keys: copied in small, then shown right away.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { KeyPhoto.save(context, uri) }
                photoTrouble = !ok
                if (ok) change(keys.copy(backdrop = KeyBackdrop.PHOTO, photoStamp = System.currentTimeMillis()))
            }
        }
    }
    fun choosePhoto() = pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    fun forget(list: List<String>) {
        words = list
        prefs.setKeyboardWords(list)
        typing.speller?.setLearned(list)
    }

    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = (1f - progress.value) * size.height }
            .background(Brush.verticalGradient(listOf(Color(0xFA161A2A), Color(0xFF0B0C14))))
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(scroll)
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText("Chrome Keys", style = StudioTitle.themed, modifier = Modifier.weight(1f))
                SmallButton("Done", accent, onDismiss)
            }
            Spacer(Modifier.height(6.dp))
            KeyboardStatus(accent)

            Section("LOOKS")
            BasicText("One tap wears a whole look: the keys, their colors, what's behind them, the font, the key effect and the sound. Change any part of it below.", style = StudioHint.themed)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton("Shuffle", accent) { change(keys.shuffled()) }
                val home = keys.world == null && keys.colors == KeyColors.WORLD && keys.shape == KeyShape.MATCH && keys.backdrop == KeyBackdrop.WORLD
                Chip("Match my home screen", home, accent) {
                    change(keys.copy(world = null, colors = KeyColors.WORLD, shape = KeyShape.MATCH, backdrop = KeyBackdrop.WORLD, font = null, keyEffect = null))
                }
            }
            LookGroup.entries.forEach { group ->
                Spacer(Modifier.height(14.dp))
                BasicText(group.label, style = StudioBody.themed)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(KeyLook.entries.filter { it.group == group }, key = { it.name }) { look ->
                        KeyLookCard(look, look.matches(keys), accent) { change(look.applyTo(keys)) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Wear a world", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("Any world's keys, sky, overlay, font and tap effect, whatever your home screen wears. Your buddy comes along", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Preset.entries, key = { it.name }) { world ->
                    WorldLookCard(world, keys.world == world && keys.colors == KeyColors.WORLD, accent) { change(world.keysFor(keys)) }
                }
            }

            Section("MAKE IT YOURS")
            BasicText("Key shape", style = StudioBody.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                KeyShape.entries.forEach { s -> Chip(s.label, keys.shape == s, accent) { change(keys.copy(shape = s)) } }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Key colors", style = StudioBody.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                KeyColors.entries.forEach { c ->
                    val dot = when (c) {
                        KeyColors.WORLD -> null
                        KeyColors.CUSTOM -> Brush.linearGradient(listOf(Color(keys.custom.key), Color(keys.custom.rim), Color(keys.custom.text)))
                        else -> Brush.linearGradient(listOf(Color(c.top), Color(c.bottom), Color(c.text)))
                    }
                    Chip(c.label, keys.colors == c, accent, dot = dot) {
                        // Your own colors start from the ones you're wearing, so there's something to change.
                        val start = if (c == KeyColors.CUSTOM && keys.colors != KeyColors.CUSTOM && keys.colors != KeyColors.WORLD) {
                            keys.custom.copy(key = keys.colors.top.toInt(), text = keys.colors.text.toInt(), rim = keys.colors.rim.toInt())
                        } else {
                            keys.custom
                        }
                        change(keys.copy(colors = c, custom = start))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Behind the keys", style = StudioBody.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                KeyBackdrop.entries.forEach { b ->
                    Chip(b.label, keys.backdrop == b, accent) {
                        if (b == KeyBackdrop.PHOTO && !KeyPhoto.exists(context)) choosePhoto() else change(keys.copy(backdrop = b))
                    }
                }
            }
            if (keys.backdrop == KeyBackdrop.PHOTO) {
                Spacer(Modifier.height(10.dp))
                Chips {
                    Shades.forEach { (dim, label) -> Chip(label, keys.photoDim == dim, accent) { change(keys.copy(photoDim = dim)) } }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton("Pick another photo", accent) { choosePhoto() }
                    SmallButton("Remove photo", accent) {
                        KeyPhoto.clear(context)
                        change(keys.copy(backdrop = KeyBackdrop.COLOR))
                    }
                }
            }
            if (photoTrouble) {
                Spacer(Modifier.height(6.dp))
                BasicText("That photo couldn't be opened. Try another one", style = StudioHint.themed.copy(color = Color(0xFFFF8A80)))
            }
            if (keys.colors == KeyColors.CUSTOM || keys.backdrop == KeyBackdrop.COLOR) {
                Spacer(Modifier.height(14.dp))
                ColorMaker(keys, accent) { change(it) }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Key font", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("The letters on the keys and in the strip", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                Chip("Like my launcher", keys.font == null, accent) { change(keys.copy(font = null)) }
                TextFont.entries.forEach { f ->
                    Chip(f.label, keys.font == f, accent, fontFamily = remember(f) { textFamily(f) }) { change(keys.copy(font = f)) }
                }
            }

            Section("MOTION")
            BasicText("Key motion", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("How the keys move under your finger. They calm down when you type fast, so quick typing stays crisp", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                val world = keys.world?.motion ?: settings.iconMotion
                Chip("Like my world (${motionFor(world).label})", keys.motion == null, accent) { change(keys.copy(motion = null)) }
                KeyMotion.entries.forEach { m -> Chip(m.label, keys.motion == m, accent) { change(keys.copy(motion = m)) } }
            }
            Spacer(Modifier.height(8.dp))
            Toggle(
                "Living background",
                "Soft light drifts behind the keys, glows where you touch and gets livelier the faster you type. The keys breathe when you stop",
                keys.living,
                accent,
            ) { change(keys.copy(living = it)) }
            if (remember(context) { reducedMotion(context) }) {
                BasicText("Your phone's animations are off (Accessibility, Remove animations), so the keys stay still.", style = StudioHint.themed)
            }

            Section("SIZE")
            BasicText("Keyboard size", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("Sized to your screen: bigger keys on taller phones. Sideways, they fit below the app so it stays in view", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                Heights.forEach { (h, label) -> Chip(label, keys.height == h, accent) { change(keys.copy(height = h)) } }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Position", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("Lift the keys up off the bottom edge of the screen", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                Lifts.forEach { (lift, label) -> Chip(label, keys.lift == lift, accent) { change(keys.copy(lift = lift)) } }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Letter size", style = StudioBody.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                LetterSizes.forEach { (size, label) -> Chip(label, keys.letterSize == size, accent) { change(keys.copy(letterSize = size)) } }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("One-handed", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("The keys move toward your thumb. The buttons beside them swap sides or go back to full width", style = StudioHint.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                KeyHand.entries.forEach { h -> Chip(h.label, keys.hand == h, accent) { change(keys.copy(hand = h)) } }
            }

            Section("LETTER STYLES FOR ANY APP")
            BasicText(
                "Android lets no app change the font other apps draw their text in; only your phone's own font setting can. " +
                    "Letter styles are the way around it: Chrome Keys types special letters that look styled everywhere they go, " +
                    "in texts, posts, bios and names. Pick one here or with Aa on the keyboard.",
                style = StudioHint.themed,
            )
            Spacer(Modifier.height(10.dp))
            Chips {
                LetterStyle.entries.forEach { s ->
                    Chip(s.apply(s.label), keys.letterStyle == s, accent) { change(keys.copy(letterStyle = s)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            BasicText(
                "Styled letters are real characters, so they can't be spell checked, search may not find them, a few old phones show boxes and screen readers read them letter by letter. Passwords always get plain letters.",
                style = StudioHint.themed,
            )
            Spacer(Modifier.height(10.dp))
            SmallButton("Phone font settings", accent) { openSystem(context, Settings.ACTION_DISPLAY_SETTINGS) }

            Section("TYPING")
            Toggle("Suggestions", "Words to pick from above the keys as you type", keys.suggestions, accent) { change(keys.copy(suggestions = it)) }
            Toggle("Emoji suggestions", "An emoji for the word you're typing, at the end of the strip: \"pizza\" offers 🍕", keys.emojiSuggest, accent) { change(keys.copy(emojiSuggest = it)) }
            Spacer(Modifier.height(10.dp))
            BasicText("Other ways to say it", style = StudioBody.themed)
            Spacer(Modifier.height(2.dp))
            BasicText(
                "After you type a word, other ways to say it wait in the strip: \"hello\" offers hi, hey, greetings. Tap one to swap it in. Fancier first puts the more advanced words up front. All on your phone",
                style = StudioHint.themed,
            )
            Spacer(Modifier.height(8.dp))
            Chips {
                WordWays.entries.forEach { w -> Chip(w.label, keys.ways == w, accent) { change(keys.copy(ways = w)) } }
            }
            Spacer(Modifier.height(10.dp))
            Toggle(
                "Fix my typos",
                "Clear misspellings are fixed when you finish the word. Backspace right after puts yours back and remembers it",
                keys.autocorrect,
                accent,
            ) { change(keys.copy(autocorrect = it)) }
            Toggle("Capitals", "A capital at the start of each sentence", keys.autoCaps, accent) { change(keys.copy(autoCaps = it)) }
            Toggle("Two spaces make a period", "Tap space twice to end the sentence", keys.doubleSpacePeriod, accent) {
                change(keys.copy(doubleSpacePeriod = it))
            }
            Toggle(
                "Keep suggestions clean",
                "Swear words are never suggested or swapped in. Type them yourself and they're left alone",
                keys.blockRude,
                accent,
            ) { change(keys.copy(blockRude = it)) }
            Toggle(
                "Learn my words",
                "Names and slang you pick or put back are remembered, on this phone only",
                keys.learnWords,
                accent,
            ) { change(keys.copy(learnWords = it)) }
            if (words.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                BasicText("Your words (tap one to forget it)", style = StudioHint.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    words.take(MAX_SHOWN).forEach { w -> Chip("$w  ✕", false, accent) { forget(words - w) } }
                }
                if (words.size > MAX_SHOWN) {
                    Spacer(Modifier.height(4.dp))
                    BasicText("and ${words.size - MAX_SHOWN} more", style = StudioHint.themed)
                }
                Spacer(Modifier.height(8.dp))
                SmallButton("Forget them all", accent) { forget(emptyList()) }
            }

            Section("GLIDE TYPING")
            Toggle(
                "Glide typing",
                "Slide from letter to letter without lifting. The strip offers the other words it could be",
                keys.glide,
                accent,
            ) { change(keys.copy(glide = it)) }
            if (keys.glide) {
                Spacer(Modifier.height(6.dp))
                BasicText("Glide trail", style = StudioBody.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    TrailFx.entries.forEach { t ->
                        val label = when (t) {
                            TrailFx.MATCH -> "Like my swipe trail (${swipeRibbon(settings.trailFx, settings.touchFx).label})"
                            TrailFx.OFF -> "No trail"
                            else -> t.label
                        }
                        Chip(label, keys.trail == t, accent) { change(keys.copy(trail = t)) }
                    }
                }
            }

            Section("FEEL")
            Toggle("Number row", "Digits above the letters all the time", keys.numberRow, accent) { change(keys.copy(numberRow = it)) }
            Toggle("Key bubble", "The letter pops up over your finger", keys.popups, accent) { change(keys.copy(popups = it)) }
            Toggle("Key effects", "Something bursts from each key you hit", keys.keyFx, accent) { change(keys.copy(keyFx = it)) }
            if (keys.keyFx) {
                Spacer(Modifier.height(6.dp))
                BasicText("Key effect", style = StudioBody.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    Chip("Like my tap effect", keys.keyEffect == null, accent) { change(keys.copy(keyEffect = null)) }
                    TouchFx.entries.forEach { fx -> Chip(fx.label, keys.keyEffect == fx, accent) { change(keys.copy(keyEffect = fx)) } }
                }
                Spacer(Modifier.height(8.dp))
            }
            Toggle("Vibrate", "A light tick on each key", keys.vibrate, accent) { change(keys.copy(vibrate = it)) }
            Toggle("Sound", "A sound on each key, at your phone's touch sound volume. Never on silent", keys.sound, accent) { change(keys.copy(sound = it)) }
            Spacer(Modifier.height(6.dp))
            BasicText("Key sound", style = StudioBody.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                KeySound.entries.forEach { snd -> Chip(snd.label, keys.sound && keys.soundPack == snd, accent) { change(keys.copy(soundPack = snd, sound = true)) } }
            }
            Spacer(Modifier.height(8.dp))
            Toggle("Buddy on the keys", "Your buddy hops to the keys you hit and naps on the space bar", keys.buddy, accent) {
                change(keys.copy(buddy = it))
            }
            Spacer(Modifier.height(10.dp))
            SmallButton("Back to how it came", accent) {
                change(KeyboardSettings())
            }
            Spacer(Modifier.height(18.dp))
        }

        TryItHere(field, accent) {
            field.reset()
            typing.start("", 0, 0, FieldKind())
        }
        ChromeKeyboard(state, typing, onKeys = { change(it) })
    }
}

/** How many learned words are shown as chips. */
private const val MAX_SHOWN = 40

/** Whether Chrome Keys is turned on and in use, with the way to get there. */
@Composable
private fun KeyboardStatus(accent: Color) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(keyboardStatus(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = keyboardStatus(context) }
    val text = when (status) {
        KeyboardUse.IN_USE -> "Chrome Keys is your keyboard ✓"
        KeyboardUse.ON -> "Chrome Keys is on. Switch to it to use it everywhere"
        KeyboardUse.OFF -> "Turn Chrome Keys on in your phone's keyboard list, then switch to it"
    }
    BasicText(text, style = StudioHint.themed.copy(color = if (status == KeyboardUse.IN_USE) accent else Color.White.copy(alpha = 0.7f)))
    if (status != KeyboardUse.IN_USE) {
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (status == KeyboardUse.OFF) SmallButton("Turn on", accent) { openSystem(context, Settings.ACTION_INPUT_METHOD_SETTINGS) }
            SmallButton("Switch keyboard", accent) {
                context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                status = keyboardStatus(context)
            }
        }
    }
}

private enum class KeyboardUse { OFF, ON, IN_USE }

private fun keyboardStatus(context: android.content.Context): KeyboardUse {
    val imm = context.getSystemService(InputMethodManager::class.java) ?: return KeyboardUse.OFF
    val ours = runCatching { imm.enabledInputMethodList.firstOrNull { it.packageName == context.packageName } }.getOrNull() ?: return KeyboardUse.OFF
    val current = runCatching { Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) }.getOrNull()
    return if (current == ours.id) KeyboardUse.IN_USE else KeyboardUse.ON
}

/** The practice field over the keyboard: what you type, the underlined word, and a blinking cursor. */
@Composable
private fun TryItHere(field: PracticeField, accent: Color, onClear: () -> Unit) {
    val blink by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse),
        label = "caretAlpha",
    )
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(field.text) { scroll.scrollTo(scroll.maxValue) }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.5f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).heightIn(min = 22.dp, max = 76.dp).verticalScroll(scroll)) {
            if (field.text.isEmpty()) {
                BasicText("Try it here: type, glide, pick a letter style…", style = StudioHint.copy(fontSize = 15.sp).themed)
            }
            val text = field.text
            val shown = if (field.composeStart in 0..field.composeEnd && field.composeEnd <= text.length) {
                AnnotatedString.Builder(text).apply {
                    addStyle(SpanStyle(textDecoration = TextDecoration.Underline), field.composeStart, field.composeEnd)
                }.toAnnotatedString()
            } else {
                AnnotatedString(text)
            }
            BasicText(
                shown,
                style = StudioBody.copy(fontWeight = FontWeight.Normal).themed,
                onTextLayout = { layout = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Practice field" }
                    .drawWithContent {
                        drawContent()
                        val l = layout ?: return@drawWithContent
                        val at = field.cursor.coerceIn(0, l.layoutInput.text.length)
                        val r = l.getCursorRect(at)
                        drawLine(accent, Offset(r.left + 1f, r.top + 2f), Offset(r.left + 1f, r.bottom - 2f), strokeWidth = 2.dp.toPx(), alpha = blink)
                    },
            )
        }
        if (field.text.isNotEmpty()) {
            Spacer(Modifier.width(10.dp))
            SmallButton("Clear", accent, onClear)
        }
    }
}
