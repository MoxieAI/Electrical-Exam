package com.aether.launcher

import com.aether.launcher.ui.keyboard.Lexicon
import com.aether.launcher.ui.keyboard.Speller
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

/** Chrome Keys' spell checking against the real word list. */
class SpellerTest {
    companion object {
        lateinit var lexicon: Lexicon

        @BeforeClass
        @JvmStatic
        fun load() {
            lexicon = Lexicon.read(File("src/main/assets/words/en.txt").inputStream())
        }
    }

    private val speller get() = Speller(lexicon)

    @Test
    fun theListLoads() {
        assertEquals(60_000, lexicon.size)
        assertEquals("the", lexicon.word(0))
        assertEquals("I'm", lexicon.word(lexicon.find("i'm")!!))
        assertEquals("may", lexicon.word(lexicon.find("May")!!))
        assertTrue(lexicon.completions("keyb", 3).map { lexicon.word(it) }.contains("keyboard"))
    }

    @Test
    fun commonTyposAreFixed() {
        val s = speller
        mapOf(
            "teh" to "the", "hte" to "the", "adn" to "and", "waht" to "what", "taht" to "that", "jsut" to "just",
            "dont" to "don't", "im" to "I'm", "youre" to "you're", "cant" to "can't", "wont" to "won't",
            "i" to "I", "recieve" to "receive", "definately" to "definitely", "wierd" to "weird", "untill" to "until",
            "tommorow" to "tomorrow", "keybaord" to "keyboard", "occured" to "occurred", "seperate" to "separate",
            "becuase" to "because", "thier" to "their", "qick" to "quick", "thnks" to "thanks", "alot" to "a lot",
            "monday" to "Monday", "london" to "London",
        ).forEach { (typed, fixed) -> assertEquals("\"$typed\"", fixed, s.autocorrect(typed)) }
    }

    @Test
    fun capitalsAreKept() {
        val s = speller
        assertEquals("Hello", s.autocorrect("Hwllo"))
        assertEquals("The", s.autocorrect("Teh"))
        assertEquals("Don't", s.autocorrect("Dont"))
        // Shouting and acronyms stay as typed.
        assertNull(s.autocorrect("TEH"))
        assertNull(s.autocorrect("HELO"))
        assertNull(s.autocorrect("iPhone"))
    }

    @Test
    fun realWordsSlangAndNamesAreLeftAlone() {
        val s = speller
        listOf(
            "the", "its", "ill", "well", "were", "yay", "cuz", "lol", "gonna", "idk", "brb", "omw", "ur", "ty", "rn",
            "thx", "lmk", "pls", "th", "Zorblax", "x", "a", "u", "h3llo", "e-mail",
        ).forEach { assertNull("\"$it\" was changed to ${s.autocorrect(it)}", s.autocorrect(it)) }
    }

    @Test
    fun suggestionsOfferFixesAndEndings() {
        val s = speller
        assertEquals("hello", s.suggest("helo").first())
        assertTrue(s.suggest("th").contains("the"))
        assertTrue(s.suggest("keyb").contains("keyboard"))
        assertTrue(s.suggest("its").containsAll(listOf("its", "it's")))
        assertEquals(listOf("Hello", "Help", "Hell").toSet(), s.suggest("Helo").toSet())
        assertTrue(s.suggest("").isEmpty())
        assertTrue(s.suggest("x".repeat(40)).isEmpty())
    }

    @Test
    fun itLearnsYourWords() {
        val s = speller
        assertEquals("the", s.autocorrect("teh"))
        s.learn("teh")
        assertNull(s.autocorrect("teh"))
        assertTrue(s.isWord("teh"))
        s.forget("teh")
        assertEquals("the", s.autocorrect("teh"))

        s.learn("Zorblax")
        assertEquals("Zorblax", s.suggest("Zorb").first())
        // A slip on a word of yours is fixed back to it.
        assertEquals("Zorblax", s.autocorrect("Zorbalx"))
        assertEquals(listOf("Zorblax"), s.learned)
    }

    @Test
    fun rudeWordsAreNeverSuggestedButNeverChangedEither() {
        val s = speller
        val rude = (0 until lexicon.size).filter { lexicon.rude(it) }.map { lexicon.word(it) }.filter { it.length >= 4 }.take(20)
        assertTrue(rude.size >= 10)
        rude.forEach { w ->
            assertNull(s.autocorrect(w))
            assertFalse("$w suggested", s.suggest(w.dropLast(1), 6).contains(w))
        }
        s.blockRude = false
        assertTrue(rude.any { s.suggest(it.dropLast(1), 6).contains(it) })
    }

    @Test
    fun typoCostsFollowTheKeys() {
        val near = Speller.distanceFor("tge", "the")
        val far = Speller.distanceFor("tpe", "the")
        val swap = Speller.distanceFor("teh", "the")
        val double = Speller.distanceFor("helo", "hello")
        assertTrue(near < far)
        assertTrue(swap < far)
        assertTrue(double < near)
        assertEquals(0f, Speller.distanceFor("same", "same"), 0f)
    }

    @Test
    fun itIsQuickEnoughForEveryKey() {
        val s = speller
        val words = listOf("teh", "helo", "keybaord", "recieve", "thnks", "omw", "definately", "gonna", "Hwllo", "occured")
        repeat(3) { words.forEach { w -> s.autocorrect(w); s.suggest(w) } }
        val start = System.nanoTime()
        repeat(5) { words.forEach { w -> s.autocorrect(w + ""); s.suggest(w + "") } }
        val perWord = (System.nanoTime() - start) / 50 / 1_000_000.0
        assertTrue("took $perWord ms a word", perWord < 25.0)
    }
}
