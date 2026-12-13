package com.aether.launcher.ui.keyboard

import java.io.InputStream

/**
 * Other ways to say a word, read from `assets/words/ways.txt`: for each word, everyday ways and
 * fancier ones. Everyday words are written by hand; the rest come from WordNet (see
 * `assets/words/NOTICE.md`). Everything is on the phone: nothing you type is looked up anywhere.
 */
class Thesaurus private constructor(private val entries: Map<String, Pair<List<String>, List<String>>>) {

    /** How many words have other ways to say them. */
    val size: Int get() = entries.size

    /**
     * Other ways to say [word], cased like it ("Hello" offers "Hi"): everyday ones first, or
     * [fancier] ones first; at most [limit].
     */
    fun ways(word: String, fancier: Boolean, limit: Int = MAX): List<String> {
        val (everyday, fancy) = entries[word.lowercase()] ?: return emptyList()
        return (if (fancier) fancy + everyday else everyday + fancy)
            .map { Speller.matchCase(word, it) }
            .filter { !it.equals(word, ignoreCase = true) }
            .distinct()
            .take(limit)
    }

    companion object {
        /** The most ways offered for one word. */
        const val MAX = 8

        /** Reads the `word<TAB>everyday,ways<TAB>fancier,ways` lines of `assets/words/ways.txt`. */
        fun read(input: InputStream): Thesaurus = input.bufferedReader().useLines { lines -> parse(lines) }

        /** From lines like the file's, for tests. */
        fun of(vararg lines: String): Thesaurus = parse(lines.asSequence())

        private fun parse(lines: Sequence<String>): Thesaurus {
            val entries = HashMap<String, Pair<List<String>, List<String>>>()
            for (line in lines) {
                val parts = line.split('\t')
                if (parts.size < 2 || parts[0].isBlank()) continue
                fun list(i: Int) = parts.getOrNull(i).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val everyday = list(1)
                val fancy = list(2)
                if (everyday.isNotEmpty() || fancy.isNotEmpty()) entries[parts[0].trim().lowercase()] = everyday to fancy
            }
            return Thesaurus(entries)
        }
    }
}
