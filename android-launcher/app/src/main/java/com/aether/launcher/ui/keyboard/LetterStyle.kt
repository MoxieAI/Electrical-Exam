package com.aether.launcher.ui.keyboard

/**
 * Letter styles Chrome Keys can type into any app: they're Unicode letters of their own (the
 * same ones the "fancy text" sites use), so they show up in texts, posts and names without the
 * app having to support anything. Apps can't change the phone's own font; these travel with the
 * text instead. Not every font has every style, and screen readers may read them oddly, so
 * normal letters are always one tap away.
 */
enum class LetterStyle(val label: String) {
    NORMAL("Normal"),
    BOLD("Bold"),
    ITALIC("Italic"),
    BOLD_ITALIC("Bold italic"),
    SANS("Sans bold"),
    SCRIPT("Script"),
    FRAKTUR("Gothic"),
    DOUBLE("Outline"),
    MONO("Typewriter"),
    BUBBLE("Bubbles"),
    SQUARES("Squares"),
    SMALL_CAPS("Small caps"),
    WIDE("Wide"),
    STRIKE("Strikethrough"),
    UNDERLINE("Underline"),
    ;

    /** [text] in this style; anything without a styled form stays as it is. */
    fun apply(text: String): String {
        if (this == NORMAL) return text
        val b = StringBuilder(text.length * 2)
        for (ch in text) b.append(styled(ch))
        return b.toString()
    }

    /** One character in this style. */
    fun styled(ch: Char): String = when (this) {
        NORMAL -> ch.toString()
        BOLD -> math(ch, 0x1D400, 0x1D41A, 0x1D7CE)
        ITALIC -> if (ch == 'h') "ℎ" else math(ch, 0x1D434, 0x1D44E, null)
        BOLD_ITALIC -> math(ch, 0x1D468, 0x1D482, null)
        SANS -> math(ch, 0x1D5D4, 0x1D5EE, 0x1D7EC)
        SCRIPT -> math(ch, 0x1D4D0, 0x1D4EA, null)
        FRAKTUR -> math(ch, 0x1D56C, 0x1D586, null)
        DOUBLE -> DOUBLE_GAPS[ch]?.toString() ?: math(ch, 0x1D538, 0x1D552, 0x1D7D8)
        MONO -> math(ch, 0x1D670, 0x1D68A, 0x1D7F6)
        BUBBLE -> when (ch) {
            in 'A'..'Z' -> cp(0x24B6 + (ch - 'A'))
            in 'a'..'z' -> cp(0x24D0 + (ch - 'a'))
            '0' -> cp(0x24EA)
            in '1'..'9' -> cp(0x2460 + (ch - '1'))
            else -> ch.toString()
        }
        SQUARES -> when (ch) {
            in 'A'..'Z' -> cp(0x1F170 + (ch - 'A'))
            in 'a'..'z' -> cp(0x1F170 + (ch - 'a'))
            else -> ch.toString()
        }
        SMALL_CAPS -> if (ch in 'a'..'z') SMALL[ch - 'a'].toString() else ch.toString()
        WIDE -> when (ch) {
            in '!'..'~' -> (ch.code + 0xFEE0).toChar().toString()
            else -> ch.toString()
        }
        STRIKE -> if (ch.isWhitespace()) ch.toString() else "$ch̶"
        UNDERLINE -> if (ch.isWhitespace()) ch.toString() else "$ch̲"
    }

    companion object {
        private const val SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"

        /** Outline capitals that were in Unicode before the rest of the set. */
        private val DOUBLE_GAPS = mapOf('C' to 'ℂ', 'H' to 'ℍ', 'N' to 'ℕ', 'P' to 'ℙ', 'Q' to 'ℚ', 'R' to 'ℝ', 'Z' to 'ℤ')

        private fun cp(code: Int) = String(Character.toChars(code))

        private fun math(ch: Char, upper: Int, lower: Int, digits: Int?): String = when (ch) {
            in 'A'..'Z' -> cp(upper + (ch - 'A'))
            in 'a'..'z' -> cp(lower + (ch - 'a'))
            in '0'..'9' -> digits?.let { cp(it + (ch - '0')) } ?: ch.toString()
            else -> ch.toString()
        }

        /** Styled characters back to plain ones, for every style. */
        private val back: Map<String, Char> by lazy {
            val m = HashMap<String, Char>()
            val plain = ('A'..'Z') + ('a'..'z') + ('0'..'9')
            for (style in entries) {
                if (style == NORMAL || style == STRIKE || style == UNDERLINE || style == SQUARES) continue
                for (c in plain) {
                    val s = style.styled(c)
                    if (s != c.toString()) m.putIfAbsent(s, c)
                }
            }
            for (c in 'A'..'Z') m[cp(0x1F170 + (c - 'A'))] = c
            m
        }

        /** [text] with any styled letters turned back into plain ones. */
        fun plain(text: String): String {
            val b = StringBuilder(text.length)
            var i = 0
            while (i < text.length) {
                val code = text.codePointAt(i)
                val n = Character.charCount(code)
                val piece = text.substring(i, i + n)
                i += n
                if (code == 0x0336 || code == 0x0332) continue
                b.append(back[piece] ?: piece)
            }
            return b.toString()
        }
    }
}
