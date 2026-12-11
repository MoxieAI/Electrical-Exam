package com.aether.launcher.ui.keyboard

import java.io.BufferedReader
import java.io.InputStream

/**
 * The keyboard's English word list: 60,000 words, most common first, each with how common it is
 * on the Zipf scale (8 is "the", 3 is about once in a million words) and a flag for words most
 * people would rather not have suggested. Built from openly licensed data, see
 * `assets/words/NOTICE.md`.
 *
 * Words are matched "folded": lower case with apostrophes left out, so "dont" finds "don't" and
 * "im" finds "I'm". Spellings keep their capitals ("I", "Monday", "London").
 */
class Lexicon private constructor(
    private val words: Array<String>,
    private val zipf: ByteArray,
    private val rude: BooleanArray,
) {
    /** Folded spelling of every word. */
    private val folded = Array(words.size) { fold(words[it]) }

    /** Which letters each word has, one bit per letter. */
    private val letters = IntArray(words.size) { letterMask(folded[it]) }

    /** Lower-case spelling to word; an all-lower-case spelling wins over a capitalized one ("may", not "May"). */
    private val byLower = HashMap<String, Int>(words.size * 2)

    /** Folded spelling to every word that folds to it, most common first ("its", "it's"). */
    private val byFold = HashMap<String, IntArray>(words.size * 2)

    /** Word indexes sorted by folded spelling, for finishing words. */
    private val sorted: IntArray

    /** Words by the first letter and length of their folded spelling, most common first. */
    private val buckets: Array<Array<IntArray>>

    init {
        val folds = HashMap<String, MutableList<Int>>(words.size * 2)
        for (i in words.indices) {
            val lower = words[i].lowercase()
            val had = byLower[lower]
            if (had == null || (words[had] != lower && words[i] == lower)) byLower[lower] = i
            folds.getOrPut(folded[i]) { ArrayList(1) } += i
        }
        folds.forEach { (k, v) -> byFold[k] = v.toIntArray() }
        sorted = words.indices.sortedWith(compareBy<Int> { folded[it] }.thenBy { it }).toIntArray()
        val lists = Array(26) { Array(LONGEST + 1) { ArrayList<Int>() } }
        for (i in words.indices) {
            val f = folded[i]
            val c = f.firstOrNull() ?: continue
            if (c in 'a'..'z' && f.length <= LONGEST) lists[c - 'a'][f.length] += i
        }
        buckets = Array(26) { c -> Array(LONGEST + 1) { n -> lists[c][n].toIntArray() } }
    }

    val size get() = words.size

    fun word(i: Int) = words[i]

    /** Zipf frequency, roughly 1 (rare) to 8 ("the"). */
    fun zipf(i: Int): Float = zipf[i] / 10f

    fun rude(i: Int) = rude[i]

    fun folded(i: Int) = folded[i]

    /** One bit for each letter a to z the word has. */
    fun letters(i: Int) = letters[i]

    /** The word spelled like [text], ignoring case; null if there isn't one. */
    fun find(text: String): Int? = byLower[text.lowercase()]

    /** Every word that folds to the same letters as [text], most common first. */
    fun foldMatches(text: String): IntArray = byFold[fold(text)] ?: EMPTY

    /** Words whose folded spelling starts with [c] and is [length] letters long, most common first. */
    fun bucket(c: Char, length: Int): IntArray = if (c in 'a'..'z' && length in 0..LONGEST) buckets[c - 'a'][length] else EMPTY

    /** Up to [limit] words starting with [prefix] (folded), most common first. */
    fun completions(prefix: String, limit: Int): List<Int> {
        val p = fold(prefix)
        if (p.isEmpty()) return emptyList()
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (folded[sorted[mid]] < p) lo = mid + 1 else hi = mid
        }
        val best = ArrayList<Int>(limit + 1)
        var k = lo
        while (k < sorted.size && folded[sorted[k]].startsWith(p)) {
            val i = sorted[k++]
            // Indexes are frequency ranks: a lower index is a more common word.
            if (best.size < limit || i < best.last()) {
                val at = best.binarySearch(i).let { if (it < 0) -it - 1 else it }
                best.add(at, i)
                if (best.size > limit) best.removeAt(best.lastIndex)
            }
        }
        return best
    }

    companion object {
        private val EMPTY = IntArray(0)

        /** The longest word the list holds. */
        const val LONGEST = 24

        /** One bit for each letter a to z in [text]. */
        fun letterMask(text: String): Int {
            var m = 0
            for (ch in text) if (ch in 'a'..'z') m = m or (1 shl (ch - 'a'))
            return m
        }

        /** Lower case, apostrophes (straight or curly) left out. */
        fun fold(text: String): String {
            val b = StringBuilder(text.length)
            for (ch in text) {
                if (ch == '\'' || ch == '’') continue
                b.append(ch.lowercaseChar())
            }
            return b.toString()
        }

        /** Reads the `word<TAB>zipf×10[<TAB>!]` lines of `assets/words/en.txt`. */
        fun read(input: InputStream): Lexicon = input.bufferedReader().use { parse(it) }

        private fun parse(reader: BufferedReader): Lexicon {
            val words = ArrayList<String>(60_000)
            val freqs = ArrayList<Byte>(60_000)
            val flags = ArrayList<Boolean>(60_000)
            reader.forEachLine { line ->
                val parts = line.split('\t')
                if (parts.size < 2 || parts[0].isEmpty()) return@forEachLine
                val z = parts[1].toIntOrNull() ?: return@forEachLine
                words += parts[0]
                freqs += z.coerceIn(0, 127).toByte()
                flags += parts.getOrNull(2) == "!"
            }
            return Lexicon(words.toTypedArray(), freqs.toByteArray(), flags.toBooleanArray())
        }

        /** A small list for previews and tests: word to Zipf, in any order. */
        fun of(vararg entries: Pair<String, Float>): Lexicon {
            val ranked = entries.sortedByDescending { it.second }
            return Lexicon(
                ranked.map { it.first }.toTypedArray(),
                ranked.map { (it.second * 10f).toInt().toByte() }.toByteArray(),
                BooleanArray(ranked.size),
            )
        }
    }
}
