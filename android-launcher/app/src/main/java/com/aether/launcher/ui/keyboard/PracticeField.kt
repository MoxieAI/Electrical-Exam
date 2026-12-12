package com.aether.launcher.ui.keyboard

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * A text field of the keyboard's own, for trying Chrome Keys out in its settings (and for
 * tests): it keeps the text, the cursor and the underlined word the way an app's field does.
 */
@Stable
class PracticeField(initial: String = "") : Editor {
    var text by mutableStateOf(initial)
        private set
    var cursor by mutableIntStateOf(initial.length)
        private set

    /** The underlined word being typed, start until end; -1 when there's none. */
    var composeStart by mutableIntStateOf(-1)
        private set
    var composeEnd by mutableIntStateOf(-1)
        private set

    /** Told when the cursor moves on its own (a drag on the space bar), as an app would tell the keyboard. */
    var onMoved: (Int) -> Unit = {}
    var onPickKeyboard: () -> Unit = {}
    var onSettings: () -> Unit = {}

    /** What Enter does: false for a new line, or true to run [onAction] instead. */
    var hasAction = false
    var onAction: () -> Unit = {}

    private fun replace(from: Int, to: Int, with: String) {
        text = text.substring(0, from) + with + text.substring(to)
    }

    override fun commit(text: String) {
        val (from, to) = if (composeStart >= 0) composeStart to composeEnd else cursor to cursor
        replace(from, to, text)
        cursor = from + text.length
        composeStart = -1
        composeEnd = -1
    }

    override fun compose(text: String) {
        val (from, to) = if (composeStart >= 0) composeStart to composeEnd else cursor to cursor
        replace(from, to, text)
        cursor = from + text.length
        if (text.isEmpty()) {
            composeStart = -1
            composeEnd = -1
        } else {
            composeStart = from
            composeEnd = cursor
        }
    }

    override fun finishComposing() {
        composeStart = -1
        composeEnd = -1
    }

    override fun recompose(length: Int, cursor: Int) = recompose(length)

    /** Its own cursor is always right, so the app's idea of it isn't needed. */
    private fun recompose(length: Int) {
        val n = length.coerceIn(0, cursor)
        composeStart = cursor - n
        composeEnd = cursor
    }

    override fun deleteBefore(length: Int) {
        val n = length.coerceIn(0, cursor)
        replace(cursor - n, cursor, "")
        cursor -= n
        finishComposing()
    }

    override fun backspaceKey() {
        if (cursor == 0) return
        val n = Character.charCount(text.codePointBefore(cursor))
        deleteBefore(n)
    }

    override fun action(): Boolean {
        if (hasAction) onAction()
        return hasAction
    }

    override fun moveCursor(steps: Int) {
        finishComposing()
        cursor = (cursor + steps).coerceIn(0, text.length)
        onMoved(cursor)
    }

    override fun pickKeyboard() = onPickKeyboard()

    override fun openSettings() = onSettings()

    override fun textBefore(length: Int): CharSequence = text.substring((cursor - length).coerceAtLeast(0), cursor)

    /** Pictures sent from the keyboard: this field can't show them, so by default they don't go. */
    var onImage: (File, String) -> Sent = { _, _ -> Sent.NO }

    override fun sendImage(file: File, mime: String, label: String): Sent = onImage(file, mime)

    /** Starts over with [value], cursor at the end. */
    fun reset(value: String = "") {
        text = value
        cursor = value.length
        finishComposing()
    }
}
