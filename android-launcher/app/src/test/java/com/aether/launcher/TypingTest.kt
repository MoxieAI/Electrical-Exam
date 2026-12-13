package com.aether.launcher

import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.WordWays
import com.aether.launcher.ui.keyboard.Caps
import com.aether.launcher.ui.keyboard.FieldKind
import com.aether.launcher.ui.keyboard.KeyboardState
import com.aether.launcher.ui.keyboard.LetterStyle
import com.aether.launcher.ui.keyboard.Lexicon
import com.aether.launcher.ui.keyboard.PracticeField
import com.aether.launcher.ui.keyboard.ShiftState
import com.aether.launcher.ui.keyboard.Speller
import com.aether.launcher.ui.keyboard.Thesaurus
import com.aether.launcher.ui.keyboard.Typing
import com.aether.launcher.ui.keyboard.Ways
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

/** Chrome Keys' typing on a field of its own: composing, fixes, undo, picks, glides and spaces. */
class TypingTest {
    companion object {
        lateinit var lexicon: Lexicon
        lateinit var thesaurus: Thesaurus

        @BeforeClass
        @JvmStatic
        fun load() {
            lexicon = Lexicon.read(File("src/main/assets/words/en.txt").inputStream())
            thesaurus = Thesaurus.read(File("src/main/assets/words/ways.txt").inputStream())
        }
    }

    private class Rig(kind: FieldKind = FieldKind(caps = Caps.NONE), keys: KeyboardSettings = KeyboardSettings(), text: String = "") {
        val state = KeyboardState().apply { this.keys = keys }
        val field = PracticeField(text)
        val speller = Speller(lexicon)
        val typing = Typing(state, field).apply {
            speller = this@Rig.speller
            thesaurus = TypingTest.thesaurus
            start(field.textBefore(100), field.cursor, field.cursor, kind)
        }
        var learned: List<String> = emptyList()

        init {
            typing.onLearned = { learned = it }
            // Like an app: every edit reports where the cursor went.
            field.onMoved = { typing.cursorMoved(it, it) }
        }

        fun type(text: String) = text.forEach { typing.type(it.toString()) }
        val text get() = field.text
    }

    @Test
    fun wordsAreUnderlinedWhileTyped() {
        val r = Rig()
        r.type("hel")
        assertEquals("hel", r.text)
        assertEquals(0, r.field.composeStart)
        assertEquals(3, r.field.composeEnd)
        assertTrue(r.state.suggestions.isNotEmpty())
        r.type("lo ")
        assertEquals("hello ", r.text)
        assertEquals(-1, r.field.composeStart)
        assertTrue(r.state.suggestions.isEmpty())
    }

    @Test
    fun misspellingsAreFixedAndBackspacePutsThemBack() {
        val r = Rig()
        r.type("teh ")
        assertEquals("the ", r.text)
        assertEquals(1, r.state.fixes)
        r.typing.backspace()
        assertEquals("teh", r.text)
        assertEquals(listOf("teh"), r.learned)
        r.type(" ")
        assertEquals("teh ", r.text)
        // Learned: no longer fixed.
        r.type("teh ")
        assertEquals("teh teh ", r.text)
    }

    @Test
    fun apostrophesAndCapitalI() {
        val r = Rig()
        r.type("i dont think im late ")
        assertEquals("I don't think I'm late ", r.text)
    }

    @Test
    fun sentencesStartWithCapitals() {
        val r = Rig(FieldKind(caps = Caps.SENTENCES))
        assertEquals(ShiftState.ONCE, r.state.shift)
        r.type("hi there. how are you")
        assertEquals("Hi there. How are you", r.text)
        assertEquals(ShiftState.OFF, r.state.shift)
        val w = Rig(FieldKind(caps = Caps.WORDS))
        w.type("ada lovelace")
        assertEquals("Ada Lovelace", w.text)
    }

    @Test
    fun twoSpacesMakeAPeriod() {
        val r = Rig(FieldKind(caps = Caps.SENTENCES))
        r.type("ok  ")
        assertEquals("Ok. ", r.text)
        assertEquals(ShiftState.ONCE, r.state.shift)
        val off = Rig(keys = KeyboardSettings(doubleSpacePeriod = false))
        off.type("ok  ")
        assertEquals("ok  ", off.text)
    }

    @Test
    fun aPickedWordGetsASpaceAndPunctuationTradesPlaces() {
        val r = Rig()
        r.type("helo")
        val main = r.state.suggestions.first { it.text == "hello" }
        r.typing.pick(main)
        assertEquals("hello ", r.text)
        r.type(".")
        assertEquals("hello. ", r.text)
        r.type("you")
        assertEquals("hello. you", r.text)
    }

    @Test
    fun pickingYourOwnSpellingTeachesIt() {
        val r = Rig()
        r.type("zorblax")
        val mine = r.state.suggestions.first { it.typed }
        assertEquals("zorblax", mine.text)
        r.typing.pick(mine)
        assertEquals("zorblax ", r.text)
        assertEquals(listOf("zorblax"), r.learned)
    }

    @Test
    fun glidedWordsAreSpacedForYou() {
        val r = Rig()
        r.typing.glide(listOf("hello", "help", "hell"))
        assertEquals("hello", r.text)
        assertEquals(listOf("help", "hello", "hell"), r.state.suggestions.map { it.text })
        r.typing.glide(listOf("world"))
        assertEquals("hello world", r.text)
        r.type("!")
        assertEquals("hello world!", r.text)
        r.typing.glide(listOf("yes"))
        assertEquals("hello world! yes", r.text)
        r.type("x")
        assertEquals("hello world! yes x", r.text)
    }

    @Test
    fun backspaceTakesAWholeGlidedWord() {
        val r = Rig(text = "so ")
        r.typing.start(r.field.textBefore(100), 3, 3, FieldKind(caps = Caps.NONE))
        r.typing.glide(listOf("awesome"))
        assertEquals("so awesome", r.text)
        r.typing.backspace()
        assertEquals("so ", r.text)
    }

    @Test
    fun anAlternativeReplacesTheGlidedWord() {
        val r = Rig()
        r.typing.glide(listOf("hello", "help"))
        r.typing.pick(r.state.suggestions.first { it.text == "help" })
        assertEquals("help ", r.text)
    }

    @Test
    fun backspacingIntoAWordBringsBackItsSuggestions() {
        val r = Rig()
        r.type("helo ")
        assertEquals("helo ", r.text)
        assertEquals(-1, r.field.composeStart)
        r.typing.backspace()
        assertEquals("helo", r.text)
        assertEquals(0, r.field.composeStart)
        assertTrue(r.state.suggestions.any { it.text == "hello" })
        r.typing.pick(r.state.suggestions.first { it.text == "hello" })
        assertEquals("hello ", r.text)
    }

    @Test
    fun theAppsOwnCursorReportsDontBreakTheWord() {
        val r = Rig()
        r.field.onMoved = {}
        val seen = ArrayList<Int>()
        "hel".forEach {
            r.typing.type(it.toString())
            seen += r.field.cursor
        }
        // Reports arrive late, after more typing.
        seen.forEach { r.typing.cursorMoved(it, it) }
        r.type("lo")
        assertEquals("hello", r.text)
        assertEquals(0, r.field.composeStart)
    }

    @Test
    fun aTapElsewhereInTheTextStartsOver() {
        val r = Rig(text = "abc")
        r.typing.start(r.field.textBefore(100), 3, 3, FieldKind(caps = Caps.NONE))
        r.type("de")
        r.typing.moveCursor(-5)
        assertEquals(0, r.field.cursor)
        assertEquals(-1, r.field.composeStart)
        r.type("x")
        assertEquals("xabcde", r.text)
    }

    @Test
    fun letterStylesWorkWithFixesToo() {
        val r = Rig(keys = KeyboardSettings(letterStyle = LetterStyle.BOLD))
        r.type("teh ")
        assertEquals("${LetterStyle.BOLD.apply("the")} ", r.text)
        r.typing.backspace()
        assertEquals(LetterStyle.BOLD.apply("teh"), r.text)
        assertEquals("teh", LetterStyle.plain(r.text))
    }

    @Test
    fun privateFieldsLearnNothingAndShowNothing() {
        val r = Rig(FieldKind(suggest = false, autocorrect = false, caps = Caps.NONE, private = true), KeyboardSettings(letterStyle = LetterStyle.SCRIPT))
        r.state.private = true
        r.type("teh")
        assertTrue(r.state.suggestions.isEmpty())
        r.type(" ")
        assertEquals("teh ", r.text)
        r.typing.backspace()
        assertEquals("teh", r.text)
        assertTrue(r.learned.isEmpty())
    }

    @Test
    fun enterRunsTheFieldsActionOrMakesANewLine() {
        val r = Rig()
        r.type("hi")
        r.typing.enter()
        assertEquals("hi\n", r.text)
        var sent = false
        r.field.hasAction = true
        r.field.onAction = { sent = true }
        r.type("teh")
        r.typing.enter()
        assertTrue(sent)
        assertEquals("hi\nthe", r.text)
    }

    @Test
    fun backspaceDeletesEmojiWhole() {
        val r = Rig(text = "hi 😀")
        r.typing.start(r.field.textBefore(100), r.field.cursor, r.field.cursor, FieldKind(caps = Caps.NONE))
        r.typing.backspace()
        assertEquals("hi ", r.text)
        r.typing.backspace()
        assertEquals("hi", r.text)
        assertFalse(r.text.any { it.isSurrogate() })
    }

    @Test
    fun sentenceStarts() {
        assertTrue(Typing.sentenceStart(""))
        assertTrue(Typing.sentenceStart("Hi. "))
        assertTrue(Typing.sentenceStart("Wow!  "))
        assertTrue(Typing.sentenceStart("ok\n"))
        assertTrue(Typing.sentenceStart("He said \"go.\" "))
        assertFalse(Typing.sentenceStart("Hi"))
        assertFalse(Typing.sentenceStart("Hi there "))
        assertFalse(Typing.sentenceStart("e.g"))
    }
    @Test
    fun wordSpansCountWholeWordsAndTheSpacesAfter() {
        assertEquals("world ".length, Typing.wordSpan("hello world ", 1))
        assertEquals("hello world".length, Typing.wordSpan("hello world", 2))
        assertEquals("done.".length, Typing.wordSpan("it's done.", 1))
        assertEquals("b  ".length, Typing.wordSpan("a  b  ", 1))
        assertEquals("more than there are takes it all", 3, Typing.wordSpan("a b", 9))
        assertEquals(0, Typing.wordSpan("", 3))
        assertEquals(0, Typing.wordSpan("one", 0))
    }

    @Test
    fun slidingLeftFromDeleteTakesWholeWords() {
        val r = Rig()
        r.type("see you soon ")
        r.typing.markWords(1)
        assertEquals("soon", r.state.erasing)
        // The words to go are underlined in the field.
        assertEquals("see you ".length, r.field.composeStart)
        assertEquals("see you soon ".length, r.field.composeEnd)
        r.typing.markWords(2)
        assertEquals("you soon", r.state.erasing)
        // Sliding back keeps them all.
        r.typing.markWords(0)
        assertEquals("", r.state.erasing)
        assertEquals(-1, r.field.composeStart)
        r.typing.markWords(2)
        r.typing.eraseMarked()
        assertEquals("see ", r.text)
        assertEquals(null, r.state.erasing)
        assertEquals(-1, r.field.composeStart)
        // Halfway through a word: it stays as typed, then goes.
        r.type("yo")
        r.typing.markWords(1)
        assertEquals("yo", r.state.erasing)
        r.typing.eraseMarked()
        assertEquals("see ", r.text)
        // Cut short: nothing goes.
        r.typing.markWords(1)
        r.typing.cancelErase()
        assertEquals("see ", r.text)
        assertEquals(null, r.state.erasing)
        assertEquals(-1, r.field.composeStart)
    }

    @Test
    fun anEmojiIsOfferedForAWordAndGoesAfterIt() {
        val r = Rig()
        r.typing.emojiFor = { if (it == "pizza") "🍕" else null }
        r.type("piz")
        assertEquals(null, r.state.emojiHint)
        r.type("za")
        assertEquals("🍕", r.state.emojiHint)
        r.typing.addEmoji("🍕")
        assertEquals("pizza 🍕 ", r.text)
        assertEquals(null, r.state.emojiHint)
        // Off in the settings, and never in incognito.
        val off = Rig(keys = KeyboardSettings(emojiSuggest = false))
        off.typing.emojiFor = { "🍕" }
        off.type("pizza")
        assertEquals(null, off.state.emojiHint)
        val hidden = Rig(FieldKind(caps = Caps.NONE, incognito = true))
        hidden.typing.emojiFor = { "🍕" }
        hidden.type("pizza")
        assertEquals(null, hidden.state.emojiHint)
    }

    @Test
    fun theThesaurusOffersEverydayOrFancierWays() {
        assertTrue(thesaurus.size > 1000)
        val hello = thesaurus.ways("hello", fancier = false)
        assertEquals("hi", hello.first())
        assertTrue(hello.containsAll(listOf("hey", "greetings")))
        assertEquals("greetings", thesaurus.ways("hello", fancier = true).first())
        assertEquals(listOf("Hi", "Hey"), thesaurus.ways("Hello", fancier = false, limit = 2))
        assertEquals("HI", thesaurus.ways("HELLO", fancier = false).first())
        assertTrue(thesaurus.ways("zorblax", fancier = false).isEmpty())
        // Small words have nothing to swap.
        listOf("the", "and", "i", "is", "to", "you", "it", "of", "a").forEach { assertTrue(it, thesaurus.ways(it, fancier = false).isEmpty()) }
        val t = Thesaurus.of("glad\thappy,pleased,happy\tjubilant", "", "broken", "calm\t\tserene")
        assertEquals(2, t.size)
        assertEquals(listOf("happy", "pleased", "jubilant"), t.ways("glad", fancier = false))
        assertEquals(listOf("jubilant", "happy"), t.ways("glad", fancier = true, limit = 2))
        assertEquals(listOf("serene"), t.ways("calm", fancier = false))
    }

    @Test
    fun theThesaurusFileIsClean() {
        val lines = File("src/main/assets/words/ways.txt").readLines()
        val heads = HashSet<String>()
        lines.forEach { line ->
            val parts = line.split('\t')
            assertEquals(line, 3, parts.size)
            val head = parts[0]
            assertTrue(line, heads.add(head))
            assertTrue(line, head.matches(Regex("[a-z]+")))
            val ways = (parts[1].split(',') + parts[2].split(',')).filter { it.isNotEmpty() }
            assertTrue(line, ways.isNotEmpty() && ways.size <= 10)
            ways.forEach { w ->
                assertTrue(line, w.matches(Regex("[a-z]+(?:[ '-][a-z]+)*")))
                assertFalse(line, w == head)
                // Nothing the keyboard counts as rude.
                lexicon.find(w)?.let { assertFalse(line, lexicon.rude(it)) }
            }
        }
    }

    @Test
    fun otherWaysToSayAWordWaitAfterIt() {
        val r = Rig()
        r.type("hel")
        assertNull(r.state.ways)
        r.type("lo ")
        val ways = r.state.ways!!
        assertEquals("hello", ways.word)
        assertEquals("hi", ways.options.first())
        assertTrue(r.state.suggestions.isEmpty())
        r.typing.sayInstead("hi")
        assertEquals("hi ", r.text)
        // Still there, so you can swap again or back.
        assertEquals(Ways("hello", ways.options, shown = "hi"), r.state.ways)
        r.typing.sayInstead("greetings")
        assertEquals("greetings ", r.text)
        r.typing.sayInstead("hello")
        assertEquals("hello ", r.text)
        assertEquals("hello", r.state.ways!!.shown)
        r.type("there")
        assertNull(r.state.ways)
        assertEquals("hello there", r.text)
    }

    @Test
    fun otherWaysKeepThePunctuationAndSpacing() {
        val r = Rig()
        r.type("good, ")
        assertEquals("good", r.state.ways!!.word)
        r.typing.sayInstead("great")
        assertEquals("great, ", r.text)
        // Two spaces still make a period.
        val p = Rig()
        p.type("happy ")
        p.typing.sayInstead("glad")
        p.type(" ")
        assertEquals("glad. ", p.text)
        // A picked word's space still trades places with punctuation.
        val k = Rig()
        k.type("helo")
        k.typing.pick(k.state.suggestions.first { it.text == "hello" })
        k.typing.sayInstead("hey")
        k.type(".")
        assertEquals("hey. ", k.text)
        // Backspace goes back into the new word.
        val b = Rig()
        b.type("sad ")
        b.typing.sayInstead("down")
        b.typing.backspace()
        assertEquals("down", b.text)
        assertNull(b.state.ways)
        assertTrue(b.state.suggestions.isNotEmpty())
    }

    @Test
    fun otherWaysFollowCapitalsAndLetterStyles() {
        val r = Rig(FieldKind(caps = Caps.SENTENCES))
        r.type("hello ")
        assertEquals("Hello ", r.text)
        assertEquals("Hi", r.state.ways!!.options.first())
        r.typing.sayInstead("Greetings")
        assertEquals("Greetings ", r.text)
        assertEquals(ShiftState.OFF, r.state.shift)
        val styled = Rig(keys = KeyboardSettings(letterStyle = LetterStyle.SCRIPT))
        styled.type("big ")
        assertEquals("big", styled.state.ways!!.word)
        styled.typing.sayInstead("huge")
        assertEquals(LetterStyle.SCRIPT.apply("huge") + " ", styled.text)
        val fancy = Rig(keys = KeyboardSettings(ways = WordWays.FANCIER))
        fancy.type("hello ")
        assertEquals("greetings", fancy.state.ways!!.options.first())
    }

    @Test
    fun otherWaysCanBeHiddenOrTurnedOff() {
        val r = Rig()
        r.type("nice ")
        r.typing.hideWays()
        assertNull(r.state.ways)
        // Back for the next word.
        r.type("happy ")
        assertEquals("happy", r.state.ways!!.word)
        // A tap elsewhere in the text, or a drag on the space bar, starts over.
        r.typing.cursorMoved(0, 0)
        assertNull(r.state.ways)
        val drag = Rig()
        drag.type("happy ")
        drag.typing.moveCursor(-1)
        assertNull(drag.state.ways)
        val off = Rig(keys = KeyboardSettings(ways = WordWays.OFF))
        off.type("hello ")
        assertNull(off.state.ways)
        val private = Rig(FieldKind(suggest = false, autocorrect = false, caps = Caps.NONE, private = true))
        private.state.private = true
        private.type("hello ")
        assertNull(private.state.ways)
        // Not after two spaces; after a period, yes.
        val gap = Rig(keys = KeyboardSettings(doubleSpacePeriod = false))
        gap.type("hello  ")
        assertNull(gap.state.ways)
        gap.typing.sayInstead("hi")
        assertEquals("hello  ", gap.text)
        val end = Rig()
        end.type("hello  ")
        assertEquals("hello. ", end.text)
        end.typing.sayInstead("hey")
        assertEquals("hey. ", end.text)
        assertEquals(WordWays.FANCIER, KeyboardSettings.decode(KeyboardSettings(ways = WordWays.FANCIER).encode()).ways)
        assertEquals(WordWays.EVERYDAY, KeyboardSettings.decode(null).ways)
    }
}
