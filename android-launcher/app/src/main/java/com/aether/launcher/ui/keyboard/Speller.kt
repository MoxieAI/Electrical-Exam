package com.aether.launcher.ui.keyboard

import kotlin.math.abs
import kotlin.math.hypot

/** Where each letter sits on a QWERTY phone keyboard, in key widths and rows. */
internal object Qwerty {
    private val rows = listOf("qwertyuiop" to 0.5f, "asdfghjkl" to 1f, "zxcvbnm" to 2f)
    private val x = FloatArray(26)
    private val y = FloatArray(26)

    init {
        rows.forEachIndexed { r, (letters, start) ->
            letters.forEachIndexed { i, c ->
                x[c - 'a'] = start + i
                y[c - 'a'] = r.toFloat()
            }
        }
    }

    /** Which keys touch, side by side or diagonally, worked out once. */
    private val touching = BooleanArray(26 * 26) { k ->
        val a = k / 26
        val b = k % 26
        a != b && hypot(x[a] - x[b], y[a] - y[b]) < 1.2f
    }

    /** Distance between two letters' keys, in key widths; far away for anything else. */
    fun distance(a: Char, b: Char): Float {
        if (a !in 'a'..'z' || b !in 'a'..'z') return 9f
        return hypot(x[a - 'a'] - x[b - 'a'], y[a - 'a'] - y[b - 'a'])
    }

    /** Keys that touch: side by side or diagonally. */
    fun near(a: Char, b: Char) = a in 'a'..'z' && b in 'a'..'z' && touching[(a - 'a') * 26 + (b - 'a')]

    /** [c] and the letters around it. */
    fun around(c: Char): List<Char> = ('a'..'z').filter { it == c || near(it, c) }
}

/**
 * Spell checking for Chrome Keys: what you meant, what you might be typing, and when to fix a
 * word for you.
 *
 * A word's score adds how unlikely the typo is to how rare the word is. Typos are weighed by
 * the keyboard: hitting a key next to the right one, swapping two letters, missing one of a
 * double letter or leaving out an apostrophe are cheap; a far-off letter is not. A word you
 * typed that is in the list (or that you taught it) is never changed, except to add its
 * capital ("i" becomes "I", "monday" becomes "Monday"). Rude words are never suggested while
 * [blockRude] is on, but one you type yourself is left alone.
 */
class Speller(private val lexicon: Lexicon) {
    var blockRude = true
        set(value) {
            field = value
            rankedFor = ""
        }

    /** Words you taught it, with how often you've used them. */
    private val mine = LinkedHashMap<String, Int>()

    val learned: List<String> get() = mine.keys.toList()

    fun learn(word: String) {
        val w = word.trim()
        if (w.length < 2 || w.length > MAX_LEN || w.any { !it.isLetter() && it != '\'' && it != '’' && it != '-' }) return
        if (lexicon.find(w)?.let { lexicon.word(it) == w } == true) return
        mine[w] = (mine.remove(w) ?: 0) + 1
        while (mine.size > MAX_MINE) mine.remove(mine.keys.first())
        rankedFor = ""
    }

    fun forget(word: String) {
        mine.remove(word)
        rankedFor = ""
    }

    fun setLearned(words: Collection<String>) {
        mine.clear()
        words.forEach { if (it.isNotBlank()) mine[it] = 1 }
        rankedFor = ""
    }

    /** Whether [word] is a word as typed (any case), from the list or yours. */
    fun isWord(word: String): Boolean = lexicon.find(word) != null || mine.keys.any { it.equals(word, ignoreCase = true) }

    /**
     * What a space or punctuation after [typed] should turn it into, or null to leave it as
     * typed. Only for words that aren't words, when one fix clearly stands out.
     */
    fun autocorrect(typed: String): String? {
        if (typed.isEmpty() || typed.length > MAX_LEN || typed.any { !it.isLetter() && it != '\'' && it != '’' }) return null
        lexicon.find(typed)?.let { i ->
            // A real word: only its capitals can change, for common words that always have them.
            val w = lexicon.word(i)
            val lower = typed.all { it.isLowerCase() || !it.isLetter() }
            val capital = w != typed.lowercase() && w.lowercase() == typed.lowercase()
            val sure = w == "I" || w.startsWith("I'") || (w.length >= 3 && lexicon.zipf(i) >= 3f && w.count { it.isUpperCase() } == 1)
            return if (lower && capital && sure) w else null
        }
        mineLike(typed)?.let { return if (it == typed) null else matchCase(typed, it) }
        // Shouted words and acronyms stay as they are.
        if (!correctable(typed) || typed.count { it.isUpperCase() } >= 2) return null
        SPLITS[typed.lowercase()]?.let { return matchCase(typed, it) }
        // Only an apostrophe missing: "dont", "im", "youre".
        lexicon.foldMatches(typed).firstOrNull { !(blockRude && lexicon.rude(it)) }?.let { return matchCase(typed, lexicon.word(it)) }
        val ranked = rank(typed)
        val best = ranked.firstOrNull() ?: return null
        val next = ranked.getOrNull(1)
        val limit = when {
            typed.length <= 2 -> 0.3f
            typed.length == 3 -> 0.65f
            typed[0].isUpperCase() -> 0.65f
            typed.length == 4 -> 0.95f
            else -> 1.45f
        }
        if (best.cost > limit) return null
        if (next != null && next.score - best.score < if (typed.length <= 3) 1f else MARGIN) return null
        return matchCase(typed, best.word)
    }

    /**
     * Up to [limit] words for the suggestion strip while [typed] is being typed, best first:
     * fixes and words it could be the start of.
     */
    fun suggest(typed: String, limit: Int = 3): List<String> {
        if (typed.isEmpty() || typed.length > MAX_LEN) return emptyList()
        val out = LinkedHashMap<String, Float>()
        fun offer(word: String, score: Float) {
            val shown = matchCase(typed, word)
            val had = out[shown]
            if (had == null || score < had) out[shown] = score
        }
        val exact = lexicon.find(typed)
        if (exact != null) offer(lexicon.word(exact), -lexicon.zipf(exact) - EXACT_BONUS)
        mine.keys.filter { it.startsWith(typed, ignoreCase = true) }.forEach { w ->
            offer(w, if (w.length == typed.length) -MINE_ZIPF - EXACT_BONUS else -MINE_ZIPF + COMPLETE_COST + 0.25f * (w.length - typed.length))
        }
        if (correctable(typed)) {
            SPLITS[typed.lowercase()]?.let { offer(it, -8f) }
            for (c in rank(typed).take(6)) offer(c.word, c.score)
        }
        for (i in lexicon.completions(typed, 8)) {
            if (blockRude && lexicon.rude(i)) continue
            val w = lexicon.word(i)
            if (w.length < typed.length || acronym(w, typed)) continue
            val extra = Lexicon.fold(w).length - Lexicon.fold(typed).length
            offer(w, -lexicon.zipf(i) + if (extra == 0) 0f else COMPLETE_COST + 0.25f * extra)
        }
        return out.entries.sortedBy { it.value }.map { it.key }.take(limit)
    }

    /** A word of yours that [typed] matches, ignoring case and apostrophes. */
    private fun mineLike(typed: String): String? {
        val f = Lexicon.fold(typed)
        return mine.keys.firstOrNull { Lexicon.fold(it) == f }
    }

    /** Short enough, all letters (apostrophes allowed), and no capitals past the first unless it's all capitals. */
    private fun correctable(typed: String): Boolean {
        if (typed.length < 2 || typed.length > MAX_LEN) return false
        if (typed.any { !it.isLetter() && it != '\'' && it != '’' }) return false
        if (typed.any { it.code > 0x24F }) return false
        val inner = typed.drop(1)
        return inner.none { it.isUpperCase() } || typed.all { it.isUpperCase() || !it.isLetter() }
    }

    private class Candidate(val word: String, val cost: Float, val score: Float)

    /** The words [typed] is closest to, with their typo cost and score, for tests and tuning. */
    internal fun explain(typed: String, limit: Int = 5): List<Triple<String, Float, Float>> =
        rank(typed).take(limit).map { Triple(it.word, it.cost, it.score) }

    private var rankedFor = ""
    private var ranked: List<Candidate> = emptyList()

    /** Words close to [typed], best first, none more than [SUGGEST_COST] typos away. The last answer is kept. */
    private fun rank(typed: String): List<Candidate> {
        if (typed == rankedFor) return ranked
        ranked = rankFresh(typed, SUGGEST_COST)
        rankedFor = typed
        return ranked
    }

    /** Acronyms ("IL", "TV") only come up when you type in capitals. */
    private fun acronym(word: String, typed: String) = word.count { it.isUpperCase() } >= 2 && typed.count { it.isUpperCase() } < 2

    private fun rankFresh(typed: String, maxCost: Float): List<Candidate> {
        val t = Lexicon.fold(typed)
        if (t.isEmpty() || t.any { it !in 'a'..'z' }) return emptyList()
        val firsts = LinkedHashSet<Char>()
        firsts += Qwerty.around(t[0])
        if (t.length > 1) firsts += t[1]
        val out = ArrayList<Candidate>()
        val slack = if (t.length <= 3) 1 else 2
        val row = FloatArray(3 * (MAX_LEN + 1))
        val extras = extraCosts(t)
        val mask = Lexicon.letterMask(t)
        for (c in firsts) {
            for (len in (t.length - slack).coerceAtLeast(1)..(t.length + slack).coerceAtMost(MAX_LEN)) {
                for (i in lexicon.bucket(c, len)) {
                    // Every letter the word has that wasn't typed at all takes a typo; so does every typed letter it lacks.
                    val m = lexicon.letters(i)
                    val lacking = Integer.bitCount(m and mask.inv())
                    val unused = Integer.bitCount(mask and m.inv())
                    if (0.45f * lacking + 0.3f * (unused - lacking).coerceAtLeast(0) > maxCost) continue
                    if (blockRude && lexicon.rude(i)) continue
                    val cost = distance(t, lexicon.folded(i), maxCost, row, extras)
                    if (cost > maxCost) continue
                    val w = lexicon.word(i)
                    if (acronym(w, typed)) continue
                    out += Candidate(w, cost, cost * COST_WEIGHT - lexicon.zipf(i))
                }
            }
        }
        // The same letters with an apostrophe: "dont" is "don't".
        for (i in lexicon.foldMatches(t)) {
            if (blockRude && lexicon.rude(i)) continue
            val w = lexicon.word(i)
            val cost = if (w.lowercase() == typed.lowercase()) 0f else APOSTROPHE
            out += Candidate(w, cost, cost * COST_WEIGHT - lexicon.zipf(i))
        }
        mine.keys.forEach { w ->
            val f = Lexicon.fold(w)
            if (abs(f.length - t.length) > slack || f.length > MAX_LEN || f.any { it !in 'a'..'z' }) return@forEach
            val cost = distance(t, f, maxCost, row, extras)
            if (cost <= maxCost) out += Candidate(w, cost, cost * COST_WEIGHT - MINE_ZIPF)
        }
        val best = HashMap<String, Candidate>()
        for (c in out) {
            val had = best[c.word]
            if (had == null || c.score < had.score) best[c.word] = c
        }
        return best.values.sortedBy { it.score }
    }

    companion object {
        private const val MAX_LEN = 24
        private const val MAX_MINE = 2000

        /** How many "typos" away a suggestion may be. */
        private const val SUGGEST_COST = 1.7f

        /** One typo costs about as much as a word being this many Zipf points rarer. */
        private const val COST_WEIGHT = 3.8f

        /** How far ahead the best fix has to be before it's made for you. */
        private const val MARGIN = 0.55f

        private const val EXACT_BONUS = 2f
        private const val COMPLETE_COST = 1.4f
        private const val MINE_ZIPF = 4.6f
        private const val APOSTROPHE = 0.1f

        /** Two words typed as one. */
        private val SPLITS = mapOf(
            "alot" to "a lot", "aswell" to "as well", "atleast" to "at least", "eachother" to "each other",
            "incase" to "in case", "infront" to "in front", "inbetween" to "in between", "noone" to "no one",
            "thankyou" to "thank you", "everytime" to "every time", "ofcourse" to "of course",
        )

        /** Gives [word] the capitals [typed] had: Title, ALL CAPS, or its own ("I'm", "Monday"). */
        fun matchCase(typed: String, word: String): String {
            val letters = typed.filter { it.isLetter() }
            if (letters.isEmpty()) return word
            return when {
                letters.length >= 2 && letters.all { it.isUpperCase() } -> word.uppercase()
                letters[0].isUpperCase() -> word.replaceFirstChar { it.uppercaseChar() }
                else -> word
            }
        }

        /** Weighted typo distance from [typed] to [word], for tests and tuning. */
        internal fun distanceFor(typed: String, word: String) = distance(Lexicon.fold(typed), Lexicon.fold(word))

        /**
         * Weighted typo distance from what was typed ([a]) to a word ([b]), both folded. Stops
         * early (returning something over [limit]) once it can't come in under [limit].
         */
        internal fun distance(
            a: String,
            b: String,
            limit: Float = Float.MAX_VALUE,
            scratch: FloatArray? = null,
            extras: FloatArray = extraCosts(a),
        ): Float {
            val n = a.length
            val m = b.length
            // Three rows for the swap rule: two back, one back, this one.
            val width = m + 1
            val rows = if (scratch != null && scratch.size >= 3 * width) scratch else FloatArray(3 * width)
            var prev2 = 0
            var prev = width
            var cur = 2 * width
            rows[prev] = 0f
            for (j in 1..m) rows[prev + j] = rows[prev + j - 1] + missing(b, j - 1)
            for (i in 1..n) {
                val more = extras[i - 1]
                rows[cur] = rows[prev] + more
                var low = rows[cur]
                for (j in 1..m) {
                    var d = rows[prev + j - 1] + swap(a[i - 1], b[j - 1])
                    d = minOf(d, rows[prev + j] + more)
                    d = minOf(d, rows[cur + j - 1] + missing(b, j - 1))
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1] && a[i - 1] != a[i - 2]) {
                        d = minOf(d, rows[prev2 + j - 2] + TRANSPOSE)
                    }
                    rows[cur + j] = d
                    if (d < low) low = d
                }
                if (low > limit) return low
                val t = prev2
                prev2 = prev
                prev = cur
                cur = t
            }
            return rows[prev + m]
        }

        private const val TRANSPOSE = 0.6f

        private fun isVowel(c: Char) = c in "aeiouy"

        /** Typing [y] where the word has [x]. */
        private fun swap(y: Char, x: Char): Float = when {
            y == x -> 0f
            Qwerty.near(y, x) -> 0.45f
            isVowel(y) && isVowel(x) -> 0.75f
            else -> 1f
        }

        /** What each typed letter costs if the word doesn't have it. */
        internal fun extraCosts(a: String) = FloatArray(a.length) { extra(a, it) }

        /** A letter typed that the word doesn't have. */
        private fun extra(a: String, i: Int): Float {
            val c = a[i]
            return when {
                i > 0 && a[i - 1] == c -> 0.3f
                (i > 0 && Qwerty.near(a[i - 1], c)) || (i + 1 < a.length && Qwerty.near(a[i + 1], c)) -> 0.6f
                else -> 0.9f
            }
        }

        /** A letter the word has that wasn't typed. */
        private fun missing(b: String, j: Int): Float = when {
            j > 0 && b[j - 1] == b[j] -> 0.12f
            // Vowels get skipped typing fast ("thnks"), and so do keys between two you hit.
            j > 0 && isVowel(b[j]) -> 0.6f
            (j > 0 && Qwerty.near(b[j - 1], b[j])) || (j + 1 < b.length && Qwerty.near(b[j + 1], b[j])) -> 0.6f
            else -> 0.9f
        }
    }
}
