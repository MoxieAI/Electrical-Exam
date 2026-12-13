package com.aether.launcher.ui.keyboard

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.WordWays
import java.io.File

enum class ShiftState { OFF, ONCE, LOCK }

/**
 * What typing needs from the text field. The keyboard service does it over the app's input
 * connection; tests and the settings preview use a field of their own.
 */
interface Editor {
    /** Puts [text] in place of the word being typed (or at the cursor, over any selection). */
    fun commit(text: String)

    /** Shows [text] as the word being typed, underlined, in place of the last one. */
    fun compose(text: String)

    /** Leaves the word being typed as it is. */
    fun finishComposing()

    /** Turns the [length] characters before the cursor (at [cursor] in the text) back into the word being typed. */
    fun recompose(length: Int, cursor: Int)

    fun deleteBefore(length: Int)

    /** The backspace key itself: deletes a selection, a whole emoji, or a character. */
    fun backspaceKey()

    /** Runs the field's own action (Send, Search, Go…); false when it has none and wants a new line. */
    fun action(): Boolean

    fun moveCursor(steps: Int)

    /** Shows the system keyboard picker. */
    fun pickKeyboard()

    /** Opens Chrome Keys' settings. */
    fun openSettings()

    /** Up to [length] characters before the cursor; asked only when the cursor moved on its own. */
    fun textBefore(length: Int): CharSequence?

    /** Sends a picture (a GIF or a sticker) into the field: [file], of type [mime], described as [label]. */
    fun sendImage(file: File, mime: String, label: String): Sent = Sent.NO

    /** Switches to the phone's voice typing; false when none is turned on. */
    fun voiceTyping(): Boolean = false
}

/** How a picture went: into the app, onto the clipboard for you to paste, or nowhere. */
enum class Sent { IN_APP, COPIED, NO }

/** What shows in place of the keys: the emoji, GIFs, stickers, emoticons, the clipboard or every tool. */
enum class Panel { KEYS, EMOJI, GIFS, STICKERS, EMOTICONS, CLIPBOARD, TOOLS }

/** Something you copied: kept for an hour, in memory only, never saved. [hidden] when it came from a password. */
data class Clip(val text: String, val at: Long, val hidden: Boolean = false)

/** Emoji you've used lately (newest first), the skin tone you last picked for each, and your recent emoticons. */
data class EmojiMemory(val recents: List<String> = emptyList(), val tones: Map<String, String> = emptyMap(), val faces: List<String> = emptyList())

/** Which capitals a field asks for. */
enum class Caps { NONE, SENTENCES, WORDS, ALL }

/** What kind of field is being typed in. */
data class FieldKind(
    /** Spelling suggestions make sense here (not passwords, addresses or codes). */
    val suggest: Boolean = true,
    /** The field lets the keyboard fix words. */
    val autocorrect: Boolean = true,
    val caps: Caps = Caps.SENTENCES,
    /** Passwords: nothing learned, shown or styled. */
    val private: Boolean = false,
    /** Incognito: suggestions and fixes still work, but nothing is learned or reacted to. */
    val incognito: Boolean = false,
)

/** One word in the suggestion strip. [main] is what a space will type; [typed] is your own spelling. */
data class Suggestion(val text: String, val main: Boolean = false, val typed: Boolean = false)

/**
 * Other ways to say [word], the word just typed: [options] in the order shown, and [shown], the
 * one in the text now ([word] until you pick another).
 */
data class Ways(val word: String, val options: List<String>, val shown: String = word)

/** Everything the keyboard shows about the field and what's being typed. */
@Stable
class KeyboardState {
    var settings by mutableStateOf(LauncherSettings())
    var keys by mutableStateOf(KeyboardSettings())
    var shift by mutableStateOf(ShiftState.OFF)

    /** Letters, one of the two pages of symbols, or the number pad. */
    var page by mutableStateOf(KeyPage.LETTERS)

    /** Any page but the letters. */
    val symbols: Boolean get() = page != KeyPage.LETTERS

    /** An address or link field: the comma's place has an @ or a /. */
    var mode by mutableStateOf(FieldMode.TEXT)

    /** The keys, or what's shown in their place. */
    var panel by mutableStateOf(Panel.KEYS)

    /** A search being typed (emoji, GIFs or stickers): the keys spell it here, not in the app. Null when not searching. */
    var search by mutableStateOf<String?>(null)

    /** What the panel shows results for; empty shows everything. */
    var filter by mutableStateOf("")

    /** Your copies from the last hour, newest first. */
    var clips by mutableStateOf(emptyList<Clip>())

    /** Copies you pinned: they stay until you unpin them, kept on this phone only. */
    var pins by mutableStateOf(emptyList<String>())

    /** Called when [pins] change, so they can be saved. */
    var onPins: (List<String>) -> Unit = {}

    /** Your key for a GIF service (Tenor or GIPHY), for GIFs from the internet; empty when there's none. */
    var gifKey by mutableStateOf("")

    /** Called when [gifKey] changes, so it can be saved. */
    var onGifKey: (String) -> Unit = {}

    /** When the copy last offered on the toolbar was made: pasted or waved off, it isn't offered again. */
    var pasted by mutableLongStateOf(0L)

    var emoji by mutableStateOf(EmojiMemory())

    /** Called when [emoji] changes, so it can be saved. */
    var onEmoji: (EmojiMemory) -> Unit = {}

    /** A short message over the keys ("Copied: paste it in"); the keyboard clears it after a moment. */
    var notice by mutableStateOf<String?>(null)

    /** A voice typing keyboard is turned on, for the mic to switch to. */
    var voice by mutableStateOf(false)

    /** "Go", "Send", "Search", "Next", "Done", or the return arrow. */
    var enterLabel by mutableStateOf("⏎")

    /** Password fields: no keyword reactions, nothing remembered, nothing that shows which key you hit. */
    var private by mutableStateOf(false)

    var field by mutableStateOf(FieldKind())

    /** The suggestion strip, in the order shown; empty shows the toolbar. */
    var suggestions by mutableStateOf(emptyList<Suggestion>())

    /** An emoji for the word being typed, at the end of the strip; null when none fits. */
    var emojiHint by mutableStateOf<String?>(null)

    /** Other ways to say the word just typed, in the strip in place of the toolbar; null when there are none. */
    var ways by mutableStateOf<Ways?>(null)

    /**
     * Sliding left from delete: the words that go when you let go, shown in the strip; empty
     * while none are picked yet, null when you're not sliding.
     */
    var erasing by mutableStateOf<String?>(null)

    /** The letter style picker is open. */
    var styling by mutableStateOf(false)

    /** Bumped when a word is fixed for you, so the buddy can react. */
    var fixes by mutableIntStateOf(0)

    /** Bumped each time the keyboard comes up, so the keys can rise in. */
    var opened by mutableIntStateOf(0)

    /** The style letters are typed in; never in password fields. */
    val style: LetterStyle get() = if (private) LetterStyle.NORMAL else keys.letterStyle
}

/**
 * The typing itself: words are composed (underlined) as you type, fixed when you finish them if
 * they're clearly misspelled (backspace right away puts your spelling back and learns it),
 * suggested as you go, glided in whole, and spaced for you after a pick or a glide. Two spaces
 * make a period. Capitals come at the start of sentences when the field wants them.
 *
 * The text before the cursor is mirrored here as it's typed, so nothing is asked of the app on
 * each key; the app is asked again only when the cursor moves on its own (a tap in the text).
 */
class Typing(private val state: KeyboardState, private val editor: Editor) {
    var speller: Speller? = null
    var glider: GlideTyping? = null

    /** Called when you teach it a word, with all your words, to be saved. */
    var onLearned: (List<String>) -> Unit = {}

    /** Called with each word you finish (never in private fields), so the buddy can react to it. */
    var onWord: (String) -> Unit = {}

    /** The emoji for a word ("pizza" → 🍕), or null; set by the keyboard, which has the emoji. */
    var emojiFor: (String) -> String? = { null }

    /** Other ways to say words, for the strip after a word; null until it's read. */
    var thesaurus: Thesaurus? = null

    /** How many characters before the cursor are marked to go, sliding left from delete. */
    private var marked = 0

    private val before = StringBuilder()
    private val word = StringBuilder()

    /** What the field shows for [word], styled; its length is what the composing text spans. */
    private var shown = ""
    private var glided = false
    private var alternatives: List<String> = emptyList()

    private enum class Space { NONE, OWED, AUTO }

    /** OWED: the next word gets a space before it (after a glide). AUTO: a space was put after a pick. */
    private var space = Space.NONE
    private var lastWasSpace = false

    private class Undo(val typed: String, val fixed: String, val after: String)

    private var undo: Undo? = null

    /** A word you just put back after a fix: left alone this time. */
    private var keep: String? = null

    /** Text is selected: typing replaces it and backspace deletes it. */
    private var selecting = false

    /** The last word finished, as typed or picked, for other ways to say it. */
    private var said: String? = null

    /** Other ways to say a word you swapped it for one of: kept, so you can swap again or back. */
    private var held: Ways? = null

    /** Other ways were waved off: not offered again until the next word. */
    private var waysHidden = false

    /** Where our own edits put the cursor, oldest first, so reports of them aren't taken for a move. */
    private val expected = ArrayDeque<Int>()
    private var cursor = -1

    val composing: String get() = word.toString()

    /** A new field: what's before the cursor (if the app says), and where the cursor is. */
    fun start(textBefore: CharSequence?, selStart: Int, selEnd: Int, kind: FieldKind) {
        state.field = kind
        before.setLength(0)
        textBefore?.let { before.append(it.takeLast(MIRROR)) }
        word.setLength(0)
        shown = ""
        glided = false
        space = Space.NONE
        lastWasSpace = false
        undo = null
        keep = null
        forgetSaid()
        selecting = selStart != selEnd && selStart >= 0
        expected.clear()
        cursor = minOf(selStart, selEnd)
        state.styling = false
        speller?.blockRude = state.keys.blockRude
        glider?.blockRude = state.keys.blockRude
        refresh()
        caps()
    }

    /** A key with text: letters, digits and apostrophes inside a word build it; anything else ends it. */
    fun type(text: String) {
        if (text.isEmpty()) return
        if (searching { it + text.lowercase() }) return
        val c = text[0]
        val wordy = text.length == 1 && (c.isLetterOrDigit() || ((c == '\'' || c == '’') && word.isNotEmpty()))
        if (wordy) letter(text) else separator(text)
    }

    private fun letter(text: String) {
        lastWasSpace = false
        undo = null
        if (glided || space == Space.OWED) {
            if (word.isNotEmpty()) commitWord(word.toString())
            put(" ")
        }
        space = Space.NONE
        selecting = false
        val t = when (state.shift) {
            ShiftState.OFF -> text
            else -> text.uppercase()
        }
        if (suggesting()) {
            word.append(t)
            composeWord()
        } else {
            // No strip here (passwords, codes, terminals): letters go straight in, nothing underlined.
            put(state.style.apply(t))
        }
        if (state.shift == ShiftState.ONCE) state.shift = ShiftState.OFF
        refresh()
        if (word.isEmpty()) caps()
    }

    private fun separator(text: String) {
        val wasSpace = lastWasSpace
        lastWasSpace = false
        selecting = false
        var fixed: Undo? = null
        if (word.isNotEmpty()) {
            val typed = word.toString()
            val fix = if (!glided && typed != keep && canFix()) speller?.autocorrect(typed) else null
            commitWord(fix ?: typed)
            if (fix != null && fix != typed) {
                fixed = Undo(typed, state.style.apply(fix), "")
                state.fixes++
            }
            keep = null
        }
        val auto = space == Space.AUTO && before.endsWith(" ")
        space = Space.NONE
        val after: String
        if (text == " ") {
            if (state.keys.doubleSpacePeriod && (wasSpace || auto) && fixed == null && endsAfterWord(1)) {
                del(1)
                put(". ")
                after = ". "
            } else if (auto) {
                after = ""
            } else {
                put(" ")
                after = " "
                lastWasSpace = true
            }
        } else if (auto && text in SWAPS) {
            // "word " + "." is "word. ": the space moves after the punctuation.
            del(1)
            put("$text ")
            space = Space.AUTO
            after = "$text "
        } else {
            put(text)
            after = text
        }
        undo = fixed?.let { Undo(it.typed, it.fixed, after) }
        refresh()
        caps()
    }

    fun space() {
        if (searching { if (it.isEmpty() || it.endsWith(" ")) it else "$it " }) return
        separator(" ")
        // Like the phone keyboard, a space after symbols goes back to the letters.
        if (state.page == KeyPage.SYMBOLS || state.page == KeyPage.MORE) state.page = KeyPage.LETTERS
    }

    fun enter() {
        state.search?.let { q ->
            // Search: the panel shows what you spelled.
            state.filter = q.trim()
            state.search = null
            return
        }
        if (word.isNotEmpty()) {
            val typed = word.toString()
            val fix = if (!glided && typed != keep && canFix()) speller?.autocorrect(typed) else null
            commitWord(fix ?: typed)
        }
        undo = null
        keep = null
        space = Space.NONE
        lastWasSpace = false
        if (!editor.action()) put("\n")
        refresh()
        caps()
    }

    fun backspace() {
        if (searching { it.dropLast(1) }) return
        lastWasSpace = false
        if (selecting) {
            // The selection goes; the cursor stays where it started, after the same text.
            selecting = false
            editor.backspaceKey()
            if (cursor >= 0) expected.addLast(cursor)
            refresh()
            caps()
            return
        }
        if (word.isNotEmpty()) {
            if (glided) {
                word.setLength(0)
                glided = false
                space = Space.NONE
            } else {
                val code = word.codePointBefore(word.length)
                word.setLength(word.length - Character.charCount(code))
            }
            if (word.isEmpty()) {
                editor.commit("")
                moved(-shown.length)
                shown = ""
            } else {
                composeWord()
            }
            refresh()
            caps()
            return
        }
        val u = undo
        undo = null
        if (u != null && before.endsWith(u.fixed + u.after)) {
            // Put back what you typed, and remember it.
            del(u.fixed.length + u.after.length)
            if (u.after == " ") {
                word.append(u.typed)
                composeWord()
                keep = u.typed
            } else {
                put(state.style.apply(u.typed) + u.after)
            }
            learn(u.typed)
            space = Space.NONE
            refresh()
            caps()
            return
        }
        if (space == Space.AUTO && before.endsWith(" ")) {
            space = Space.NONE
            del(1)
            recompose()
            refresh()
            caps()
            return
        }
        space = Space.NONE
        editor.backspaceKey()
        if (before.isNotEmpty()) {
            val code = before.codePointBefore(before.length)
            val n = Character.charCount(code)
            before.setLength(before.length - n)
            moved(-n)
        } else {
            cursor = -1
        }
        recompose()
        refresh()
        caps()
    }

    /**
     * Sliding left from delete, like the phone keyboard: the last [words] words are marked
     * (underlined in the field and shown in the strip) to go when you let go; none, as you
     * slide back, keeps them all. The word being typed stays as you typed it.
     */
    fun markWords(words: Int) {
        if (state.search != null || selecting) return
        if (word.isNotEmpty()) {
            editor.finishComposing()
            before.append(shown)
            trim()
            word.setLength(0)
            shown = ""
            glided = false
            undo = null
            state.suggestions = emptyList()
            state.emojiHint = null
        }
        val n = wordSpan(before, words)
        if (n == marked) {
            if (state.erasing == null) state.erasing = ""
            return
        }
        marked = n
        if (n > 0 && cursor >= n) editor.recompose(n, cursor) else editor.finishComposing()
        state.erasing = before.takeLast(n).toString().trim()
    }

    /** The slide from delete was cut short (the keys changed): nothing goes. */
    fun cancelErase() {
        marked = 0
        state.erasing = null
        editor.finishComposing()
    }

    /** Let go after sliding from delete: the marked words go. */
    fun eraseMarked() {
        val n = marked
        marked = 0
        state.erasing = null
        if (n <= 0) {
            editor.finishComposing()
            return
        }
        if (cursor >= n) {
            // The marked words are the underlined text: replacing it with nothing takes them out.
            editor.commit("")
        } else {
            // Where the cursor is wasn't known, so nothing was underlined: delete before it.
            editor.finishComposing()
            editor.deleteBefore(n)
        }
        moved(-n)
        before.setLength((before.length - n).coerceAtLeast(0))
        undo = null
        keep = null
        space = Space.NONE
        lastWasSpace = false
        refresh()
        caps()
    }

    /** The emoji at the end of the strip: your word stays as typed, and the emoji goes after it. */
    fun addEmoji(emoji: String) {
        if (emoji.isEmpty()) return
        val glide = glided
        if (word.isNotEmpty()) {
            commitWord(word.toString())
            put(" ")
        } else if (glide || needsSpaceBefore()) {
            put(" ")
        }
        undo = null
        keep = null
        lastWasSpace = false
        selecting = false
        put("$emoji ")
        space = Space.AUTO
        refresh()
        caps()
    }

    /** A word from the strip: it replaces the one being typed, with a space after. */
    fun pick(s: Suggestion) {
        if (word.isEmpty()) return
        val typed = word.toString()
        commitWord(s.text)
        if (s.typed && speller?.isWord(typed) == false) learn(typed)
        undo = null
        keep = null
        lastWasSpace = false
        put(" ")
        space = Space.AUTO
        refresh()
        caps()
    }

    /** A glide spelled [words] (best first): the best goes in, the rest wait in the strip. */
    fun glide(words: List<String>) {
        if (words.isEmpty()) return
        undo = null
        keep = null
        lastWasSpace = false
        selecting = false
        if (word.isNotEmpty()) {
            commitWord(word.toString())
            put(" ")
        } else if (space != Space.AUTO && (space == Space.OWED || needsSpaceBefore())) {
            put(" ")
        }
        val cased = words.map { w ->
            when {
                state.shift == ShiftState.LOCK -> w.uppercase()
                state.shift == ShiftState.ONCE -> w.replaceFirstChar { it.uppercaseChar() }
                else -> w
            }
        }
        if (state.shift == ShiftState.ONCE) state.shift = ShiftState.OFF
        word.append(cased[0])
        glided = true
        alternatives = cased
        composeWord()
        space = Space.OWED
        refresh()
    }

    /** The cursor is now at [selStart]..[selEnd]: one of ours, or a move in the app (then start over there). */
    fun cursorMoved(selStart: Int, selEnd: Int) {
        if (cursor < 0 && selStart >= 0 && selStart == selEnd) {
            // We didn't know where it was: take the app's word for it.
            cursor = selStart
            expected.clear()
            reload()
            refresh()
            caps()
            return
        }
        if (selStart == selEnd && selStart >= 0) {
            val i = expected.indexOf(selStart)
            if (i >= 0) {
                repeat(i + 1) { expected.removeFirst() }
                return
            }
            if (selStart == cursor) return
        }
        // Moved by a tap, a selection or the app itself.
        if (word.isNotEmpty()) editor.finishComposing()
        word.setLength(0)
        shown = ""
        glided = false
        space = Space.NONE
        undo = null
        keep = null
        forgetSaid()
        lastWasSpace = false
        selecting = selStart != selEnd
        expected.clear()
        cursor = minOf(selStart, selEnd)
        reload()
        refresh()
        caps()
    }

    /** Drag on the space bar: the word being typed stays as typed, then the cursor moves. */
    fun moveCursor(steps: Int) {
        if (steps == 0) return
        if (word.isNotEmpty()) {
            editor.finishComposing()
            before.append(shown)
            word.setLength(0)
            shown = ""
            glided = false
        }
        undo = null
        forgetSaid()
        space = Space.NONE
        expected.clear()
        cursor = -1
        editor.moveCursor(steps)
        refresh()
    }

    /**
     * Another way to say the word just typed, from the strip: it takes the word's place, and the
     * punctuation and space after it stay. A bare space is then the keyboard's, like after a pick,
     * so a period trades places with it. The other ways stay in the strip, with the word you typed
     * first, so you can swap again or back.
     */
    fun sayInstead(way: String) {
        val w = state.ways ?: return
        if (way == w.shown || word.isNotEmpty() || way.isBlank()) return
        val end = waysEnd(w.shown) ?: return
        val tail = before.substring(before.length - end)
        del(state.style.apply(w.shown).length + end)
        put(state.style.apply(way) + tail)
        if (end == 1) space = Space.AUTO
        undo = null
        keep = null
        held = w.copy(shown = way)
        refresh()
        caps()
    }

    /** The other ways were waved off: the toolbar comes back until the next word. */
    fun hideWays() {
        waysHidden = true
        held = null
        refresh()
    }

    fun pickKeyboard() = editor.pickKeyboard()

    /**
     * Puts [text] in just as it is: an emoji, an emoticon or a clip. A word being typed goes in as
     * typed first, with a space after a glided one.
     */
    fun insert(text: String) {
        if (text.isEmpty()) return
        undo = null
        keep = null
        lastWasSpace = false
        selecting = false
        if (word.isNotEmpty()) {
            val glide = glided
            commitWord(word.toString())
            if (glide) put(" ")
        }
        space = Space.NONE
        put(text)
        refresh()
        caps()
    }

    /** Sends a picture into the field, after the word being typed. */
    fun send(file: File, mime: String, label: String): Sent {
        finish()
        return editor.sendImage(file, mime, label)
    }

    /** Switches to the phone's voice typing; false when there's none. */
    fun voice(): Boolean {
        finish()
        return editor.voiceTyping()
    }

    /** The keyboard is going away: the word being typed stays as it is. */
    fun finish() {
        if (word.isNotEmpty()) {
            editor.finishComposing()
            before.append(shown)
            trim()
            word.setLength(0)
            shown = ""
            glided = false
        }
        undo = null
        space = Space.NONE
        state.styling = false
        refresh()
    }

    fun openSettings() = editor.openSettings()

    fun toggleShift(doubleTap: Boolean) {
        state.shift = when {
            state.shift == ShiftState.LOCK -> ShiftState.OFF
            doubleTap -> ShiftState.LOCK
            state.shift == ShiftState.ONCE -> ShiftState.OFF
            else -> ShiftState.ONCE
        }
        // A glided word follows the shift you give it.
        if (glided && word.isNotEmpty() && state.shift != ShiftState.OFF) {
            val w = word.toString()
            word.setLength(0)
            word.append(if (state.shift == ShiftState.LOCK) w.uppercase() else w.replaceFirstChar { it.uppercaseChar() })
            composeWord()
            refresh()
        }
    }

    /** Settings changed: the style shows on the word being typed right away. */
    fun restyle() {
        speller?.blockRude = state.keys.blockRude
        glider?.blockRude = state.keys.blockRude
        held = null
        if (word.isNotEmpty()) composeWord()
        refresh()
    }

    /** In a search, keys spell the search instead of typing in the app: true when [edit] went there. */
    private fun searching(edit: (String) -> String): Boolean {
        val q = state.search ?: return false
        state.search = edit(q).take(SEARCH_MAX)
        return true
    }

    // Field edits, with the mirror and the expected cursor kept in step.

    private fun composeWord() {
        val s = state.style.apply(word.toString())
        editor.compose(s)
        moved(s.length - shown.length)
        shown = s
    }

    private fun commitWord(text: String) {
        if (!state.private && !state.field.private && !state.field.incognito) onWord(text)
        said = text
        held = null
        waysHidden = false
        val s = state.style.apply(text)
        editor.commit(s)
        moved(s.length - shown.length)
        before.append(s)
        trim()
        word.setLength(0)
        shown = ""
        glided = false
    }

    private fun put(text: String) {
        editor.commit(text)
        moved(text.length)
        before.append(text)
        trim()
    }

    private fun del(n: Int) {
        editor.deleteBefore(n)
        moved(-n)
        before.setLength((before.length - n).coerceAtLeast(0))
    }

    private fun moved(by: Int) {
        if (cursor < 0) return
        cursor = (cursor + by).coerceAtLeast(0)
        expected.addLast(cursor)
        while (expected.size > 24) expected.removeFirst()
    }

    private fun trim() {
        if (before.length > MIRROR * 2) before.delete(0, before.length - MIRROR)
    }

    private fun reload() {
        before.setLength(0)
        editor.textBefore(MIRROR)?.let { before.append(it) }
    }

    /** Back into a plain word that ends at the cursor, so the strip can fix it. */
    private fun recompose() {
        if (!suggesting() || before.isEmpty() || cursor < 0) return
        var i = before.length
        while (i > 0 && ((before[i - 1].isLetter() && before[i - 1].code < 0x250) || before[i - 1] == '\'')) i--
        val n = before.length - i
        if (n == 0 || n > 24 || before[i] == '\'') return
        val w = before.substring(i)
        editor.recompose(n, cursor)
        before.setLength(i)
        word.append(w)
        shown = w
    }

    private fun canFix() = state.keys.autocorrect && suggesting() && state.field.autocorrect

    private fun suggesting() = state.keys.suggestions && state.field.suggest && !state.field.private && !state.private

    private fun learn(w: String) {
        if (state.private || state.field.private || state.field.incognito || !state.keys.learnWords) return
        val s = speller ?: return
        s.learn(w)
        onLearned(s.learned)
    }

    /** The cursor follows a word or sentence end, so a glided word wants a space before it. */
    private fun needsSpaceBefore(): Boolean {
        val c = before.lastOrNull() ?: return false
        return !c.isWhitespace() && c !in "([{\"'“‘/@#-"
    }

    /** What's before the cursor ends with [spaces] spaces right after a word. */
    private fun endsAfterWord(spaces: Int): Boolean {
        if (before.length <= spaces) return false
        for (k in 1..spaces) if (before[before.length - k] != ' ') return false
        val c = before[before.length - spaces - 1]
        return c.isLetterOrDigit() || c.isSurrogate()
    }

    private fun refresh() {
        state.ways = if (word.isEmpty()) waysNow() else null
        val s = speller
        if (word.isEmpty() || s == null || !suggesting()) {
            state.suggestions = emptyList()
            state.emojiHint = null
            return
        }
        val typed = word.toString()
        state.emojiHint = if (state.keys.emojiSuggest && !state.field.incognito && typed.length >= MIN_EMOJI_WORD) emojiFor(typed) else null
        if (glided) {
            val alts = alternatives.filter { it != typed }
            state.suggestions = listOfNotNull(
                alts.getOrNull(0)?.let { Suggestion(it) },
                Suggestion(typed, main = true),
                alts.getOrNull(1)?.let { Suggestion(it) },
            )
            return
        }
        val fix = if (canFix() && typed != keep) s.autocorrect(typed) else null
        val words = s.suggest(typed, 4)
        val center = fix ?: if (s.isWord(typed)) typed else words.firstOrNull() ?: typed
        val others = words.filter { it != center && it != typed }
        state.suggestions = if (center != typed) {
            listOf(Suggestion(typed, typed = true), Suggestion(center, main = fix != null)) + others.take(1).map { Suggestion(it) }
        } else {
            listOfNotNull(others.getOrNull(0)?.let { Suggestion(it) }, Suggestion(typed, main = true, typed = true), others.getOrNull(1)?.let { Suggestion(it) })
        }
    }

    /**
     * Other ways to say the word just finished, while the cursor is still right after it (and
     * after a comma or a period and one space); null when there are none or they're off.
     */
    private fun waysNow(): Ways? {
        val order = state.keys.ways
        if (order == WordWays.OFF || !suggesting() || selecting || waysHidden) {
            held = null
            return null
        }
        held?.let { h ->
            if (waysEnd(h.shown) != null) return h
            held = null
        }
        val w = said ?: return null
        if (waysEnd(w) == null) return null
        val options = thesaurus?.ways(w, fancier = order == WordWays.FANCIER).orEmpty()
        return if (options.isEmpty()) null else Ways(w, options)
    }

    /**
     * How many characters follow [w] at the cursor: its space, or a mark and a space ("hello, "
     * is 2); null when the text before the cursor doesn't end with [w] that way.
     */
    private fun waysEnd(w: String): Int? {
        if (!before.endsWith(' ')) return null
        val styled = state.style.apply(w)
        val end = if (before.length >= 2 && before[before.length - 2] in WAYS_MARKS) 2 else 1
        val start = before.length - end - styled.length
        if (start < 0 || before.substring(start, before.length - end) != styled) return null
        // A whole word: nothing that's part of a word right before it.
        if (start > 0 && (before[start - 1].isLetterOrDigit() || before[start - 1] == '\'' || before[start - 1] == '’')) return null
        return end
    }

    private fun forgetSaid() {
        said = null
        held = null
        waysHidden = false
    }

    /** Capitals where the field wants them: a sentence start, every word, or everything. */
    private fun caps() {
        if (state.shift == ShiftState.LOCK) return
        if (word.isNotEmpty()) {
            if (state.shift == ShiftState.ONCE) state.shift = ShiftState.OFF
            return
        }
        val on = state.keys.autoCaps && when (state.field.caps) {
            Caps.NONE -> false
            Caps.ALL -> true
            Caps.WORDS -> before.isEmpty() || before.last().isWhitespace()
            Caps.SENTENCES -> sentenceStart(before)
        }
        state.shift = if (on) ShiftState.ONCE else ShiftState.OFF
    }

    companion object {
        /** How much text before the cursor is mirrored. */
        private const val MIRROR = 120

        /** The longest search. */
        private const val SEARCH_MAX = 32

        /** The shortest word that gets an emoji at the end of the strip. */
        private const val MIN_EMOJI_WORD = 3

        /**
         * How many characters the last [words] words take at the end of [text], with the spaces
         * after them: a word is anything between spaces, so "it's done." is two.
         */
        fun wordSpan(text: CharSequence, words: Int): Int {
            var i = text.length
            repeat(words.coerceAtLeast(0)) {
                while (i > 0 && text[i - 1].isWhitespace()) i--
                while (i > 0 && !text[i - 1].isWhitespace()) i--
            }
            return text.length - i
        }

        /** Punctuation that trades places with a space put after a picked word. */
        private val SWAPS = setOf(".", ",", "!", "?", ";", ":")

        /** Marks a word can have after it and still be offered other ways to say it. */
        private const val WAYS_MARKS = ".,!?;:"

        /** At the start of the text, after a new line, or after a sentence's end and a space. */
        fun sentenceStart(text: CharSequence): Boolean {
            var i = text.length
            if (i == 0) return true
            if (text[i - 1] == '\n') return true
            if (!text[i - 1].isWhitespace()) return false
            while (i > 0 && text[i - 1].isWhitespace()) {
                if (text[i - 1] == '\n') return true
                i--
            }
            if (i == 0) return true
            var j = i - 1
            // Closing quotes and brackets after the period: 'He left.' Then
            while (j > 0 && text[j] in "\"'”’)]") j--
            return text[j] in ".!?¡¿…"
        }
    }
}
