package com.aether.launcher.system

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.aether.launcher.MainActivity
import com.aether.launcher.data.KeyVault
import com.aether.launcher.data.Prefs
import com.aether.launcher.ui.AetherLook
import com.aether.launcher.ui.keyboard.Caps
import com.aether.launcher.ui.keyboard.ChromeKeyboard
import com.aether.launcher.ui.keyboard.Clip
import com.aether.launcher.ui.keyboard.Editor
import com.aether.launcher.ui.keyboard.EmojiBook
import com.aether.launcher.ui.keyboard.EmojiMemory
import com.aether.launcher.ui.keyboard.FieldKind
import com.aether.launcher.ui.keyboard.FieldMode
import com.aether.launcher.ui.keyboard.GlideTyping
import com.aether.launcher.ui.keyboard.KeyPage
import com.aether.launcher.ui.keyboard.KeyboardState
import com.aether.launcher.ui.keyboard.Panel
import com.aether.launcher.ui.keyboard.Sent
import com.aether.launcher.ui.keyboard.ShiftState
import com.aether.launcher.ui.keyboard.Speller
import com.aether.launcher.ui.keyboard.Typing
import com.aether.launcher.ui.keyboard.backdropIsLight
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Chrome Keys, the keyboard: your launcher's look in every app you type in, with spelling
 * suggestions, fixes, glide typing and your own words. Turn it on in Settings > System >
 * Keyboard (the launcher's settings have a shortcut).
 *
 * Words are typed as composing text and the text before the cursor is mirrored in [Typing], so a
 * key press asks the app nothing: keys stay quick even when the app is busy.
 */
class ChromeKeysService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private val state = KeyboardState()

    /** Terminals and other fields that take key presses, not text. */
    private var raw = false

    private val editor: Editor = object : Editor {
        private val ic: InputConnection? get() = currentInputConnection

        override fun commit(text: String) {
            if (raw) {
                text.forEach { sendKeyChar(it) }
            } else {
                ic?.commitText(text, 1)
            }
        }

        override fun compose(text: String) {
            ic?.setComposingText(text, 1)
        }

        override fun finishComposing() {
            ic?.finishComposingText()
        }

        override fun recompose(length: Int, cursor: Int) {
            if (cursor >= length) ic?.setComposingRegion(cursor - length, cursor)
        }

        override fun deleteBefore(length: Int) {
            ic?.deleteSurroundingText(length, 0)
        }

        override fun backspaceKey() = sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)

        override fun action(): Boolean {
            val info = currentInputEditorInfo ?: return false
            if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return false
            val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
            if (action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) return false
            return ic?.performEditorAction(action) ?: false
        }

        override fun moveCursor(steps: Int) {
            val code = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(abs(steps)) { sendDownUpKeyEvents(code) }
        }

        override fun pickKeyboard() {
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
        }

        override fun openSettings() {
            typing.finish()
            requestHideSelf(0)
            val open = Intent(this@ChromeKeysService, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_KEYBOARD)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            runCatching { startActivity(open) }
        }

        override fun textBefore(length: Int): CharSequence? = ic?.getTextBeforeCursor(length, 0)

        override fun sendImage(file: File, mime: String, label: String): Sent {
            val info = currentInputEditorInfo ?: return Sent.NO
            val uri = runCatching { FileProvider.getUriForFile(this@ChromeKeysService, "$packageName.files", file) }.getOrNull() ?: return Sent.NO
            val takes = EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes(mime, it) }
            val connection = ic
            if (takes && connection != null) {
                val content = InputContentInfoCompat(uri, ClipDescription(label, arrayOf(mime)), null)
                if (InputConnectionCompat.commitContent(connection, info, content, InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)) return Sent.IN_APP
            }
            // The app doesn't take pictures here: it goes on the clipboard, to paste.
            val clipboard = getSystemService(ClipboardManager::class.java) ?: return Sent.NO
            return runCatching {
                clipboard.setPrimaryClip(ClipData.newUri(contentResolver, label, uri))
                Sent.COPIED
            }.getOrDefault(Sent.NO)
        }

        override fun voiceTyping(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val (method, subtype) = voiceInput() ?: return false
            return runCatching { switchInputMethod(method.id, subtype) }.isSuccess
        }
    }

    /** A voice typing keyboard that's turned on, and its voice mode. */
    private fun voiceInput(): Pair<InputMethodInfo, InputMethodSubtype>? {
        val imm = getSystemService(InputMethodManager::class.java) ?: return null
        return runCatching {
            imm.enabledInputMethodList.filter { it.packageName != packageName }.firstNotNullOfOrNull { method ->
                imm.getEnabledInputMethodSubtypeList(method, true).firstOrNull { it.mode == "voice" }?.let { method to it }
            }
        }.getOrNull()
    }

    private var clipboard: ClipboardManager? = null

    private val copied = ClipboardManager.OnPrimaryClipChangedListener { takeClip() }

    /**
     * Something was copied: it joins the clipboard panel, in memory only, for an hour. Copies
     * marked as passwords show as dots. As the phone's keyboard, Chrome Keys may read copies
     * while you type elsewhere; turn it off in the clipboard panel.
     */
    private fun takeClip() {
        if (!state.keys.clipboard) return
        val clip = runCatching { clipboard?.primaryClip }.getOrNull() ?: return
        if (clip.itemCount == 0 || !clip.description.hasMimeType("text/*")) return
        val text = runCatching { clip.getItemAt(0).coerceToText(this).toString() }.getOrNull()?.take(MAX_CLIP)?.takeIf { it.isNotBlank() } ?: return
        val hidden = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
        val now = System.currentTimeMillis()
        state.clips = (listOf(Clip(text, now, hidden)) + state.clips.filter { it.text != text && now - it.at < CLIP_LIFE }).take(MAX_CLIPS)
    }

    private val typing: Typing = Typing(state, editor)

    override fun onCreate() {
        super.onCreate()
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        val prefs = Prefs(this)
        state.keys = prefs.keyboard()
        typing.onLearned = { prefs.setKeyboardWords(it) }
        state.emoji = EmojiMemory(prefs.emojiRecents(), prefs.emojiTones(), prefs.recentFaces())
        state.onEmoji = { m ->
            prefs.setEmojiRecents(m.recents)
            prefs.setEmojiTones(m.tones)
            prefs.setRecentFaces(m.faces)
        }
        // Pinned copies and your GIF key, kept on this phone only.
        val vault = KeyVault(this)
        state.pins = vault.pins()
        state.onPins = { vault.setPins(it) }
        state.gifKey = vault.gifKey()
        state.onGifKey = { vault.setGifKey(it) }
        clipboard = getSystemService(ClipboardManager::class.java)?.also { it.addPrimaryClipChangedListener(copied) }
        // The emoji list is read ahead, so the emoji open at once.
        thread(name = "emoji", isDaemon = true) { EmojiBook.get(this) }
        Dictionary.get(this) { lexicon ->
            typing.speller = Speller(lexicon).apply {
                blockRude = state.keys.blockRude
                setLearned(prefs.keyboardWords())
            }
            typing.glider = GlideTyping(lexicon).apply { blockRude = state.keys.blockRude }
            typing.thesaurus = Dictionary.ways
        }
    }

    /**
     * Never the full-screen typing box, even sideways: the app stays in view above the keys,
     * which size themselves to fit.
     */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        window?.window?.let { w ->
            w.decorView.setViewTreeLifecycleOwner(this)
            w.decorView.setViewTreeSavedStateRegistryOwner(this)
            // The keyboard draws its own background down under the navigation bar, so it sits flush at the bottom.
            WindowCompat.setDecorFitsSystemWindows(w, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) w.isNavigationBarContrastEnforced = false
        }
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@ChromeKeysService)
            setViewTreeSavedStateRegistryOwner(this@ChromeKeysService)
            setContent {
                val light = backdropIsLight(state.keys)
                SideEffect { navigationIcons(light) }
                AetherLook(state.settings) {
                    ChromeKeyboard(state, typing, onKeys = { keys ->
                        Prefs(this@ChromeKeysService).setKeyboard(keys)
                        state.keys = keys
                        typing.restyle()
                    })
                }
            }
        }
    }

    /** The phone's buttons under the keys go dark on a light keyboard, so they still show. */
    private fun navigationIcons(light: Boolean) {
        val w = window?.window ?: return
        WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightNavigationBars = light
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // Pick up changes made in the launcher since last time.
        val prefs = Prefs(this)
        state.settings = prefs.loadSettings()
        state.keys = prefs.keyboard()
        typing.speller?.setLearned(prefs.keyboardWords())
        val type = info.inputType
        val kind = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        raw = type == InputType.TYPE_NULL
        // Numbers and phone numbers get the number pad; addresses and links get @ or / by the space bar.
        val numbers = kind == InputType.TYPE_CLASS_NUMBER || kind == InputType.TYPE_CLASS_PHONE || kind == InputType.TYPE_CLASS_DATETIME
        state.page = if (numbers) KeyPage.NUMBERS else KeyPage.LETTERS
        state.mode = when {
            kind != InputType.TYPE_CLASS_TEXT -> FieldMode.TEXT
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> FieldMode.EMAIL
            variation == InputType.TYPE_TEXT_VARIATION_URI -> FieldMode.URL
            else -> FieldMode.TEXT
        }
        val password = kind == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            ) || kind == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        state.private = password
        state.enterLabel = enterLabel(info)
        state.shift = ShiftState.OFF
        if (!restarting) {
            state.opened++
            // A new field starts on the keys.
            state.panel = Panel.KEYS
            state.search = null
            state.filter = ""
        }
        val now = System.currentTimeMillis()
        state.clips = state.clips.filter { now - it.at < CLIP_LIFE }
        state.voice = voiceInput() != null
        typing.start(
            if (raw) null else currentInputConnection?.getTextBeforeCursor(120, 0),
            info.initialSelStart,
            info.initialSelEnd,
            fieldKind(info, password),
        )
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        typing.cursorMoved(newSelStart, newSelEnd)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        typing.finish()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        clipboard?.removePrimaryClipChangedListener(copied)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    companion object {
        /** How long a copy stays in the clipboard panel: an hour. */
        private const val CLIP_LIFE = 60 * 60 * 1000L
        private const val MAX_CLIPS = 12

        /** The most of one copy that's kept. */
        private const val MAX_CLIP = 5000

        /** What the field allows: suggestions and fixes only where words are words, capitals as asked. */
        fun fieldKind(info: EditorInfo, password: Boolean): FieldKind {
            val type = info.inputType
            val incognito = info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0
            if (type and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) {
                return FieldKind(suggest = false, autocorrect = false, caps = Caps.NONE, private = password, incognito = incognito)
            }
            val variation = type and InputType.TYPE_MASK_VARIATION
            val noWords = password ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI ||
                type and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0
            val names = variation == InputType.TYPE_TEXT_VARIATION_PERSON_NAME ||
                variation == InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_FILTER
            val caps = when {
                type and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0 -> Caps.ALL
                type and InputType.TYPE_TEXT_FLAG_CAP_WORDS != 0 -> Caps.WORDS
                type and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0 -> Caps.SENTENCES
                else -> Caps.NONE
            }
            return FieldKind(
                suggest = !noWords,
                autocorrect = !noWords && !names,
                caps = if (password) Caps.NONE else caps,
                private = password,
                incognito = incognito,
            )
        }

        fun enterLabel(info: EditorInfo): String =
            if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) {
                "⏎"
            } else {
                when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
                    EditorInfo.IME_ACTION_GO -> "Go"
                    EditorInfo.IME_ACTION_SEARCH -> "Search"
                    EditorInfo.IME_ACTION_SEND -> "Send"
                    EditorInfo.IME_ACTION_NEXT -> "Next"
                    EditorInfo.IME_ACTION_DONE -> "Done"
                    EditorInfo.IME_ACTION_PREVIOUS -> "Back"
                    else -> "⏎"
                }
            }
    }
}
