package com.aether.launcher.ui.keyboard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** Kinds of keys. [MODE] keys switch to another page of keys; [EMOJI] opens the emoji. */
internal enum class Kind { CHAR, SHIFT, BACK, MODE, SPACE, ENTER, GAP, EMOJI }

/** Which keys show: letters, the two pages of symbols, or the number pad. */
enum class KeyPage { LETTERS, SYMBOLS, MORE, NUMBERS }

/** What the field is for, which changes the key beside the space bar: an @ for addresses, a / for links. */
enum class FieldMode { TEXT, EMAIL, URL }

/**
 * A key: what it types or does, how wide it is, and what a long press offers. A [Kind.MODE] key
 * goes to [page].
 */
internal class KeyDef(
    val label: String,
    val kind: Kind = Kind.CHAR,
    val weight: Float = 1f,
    val alts: List<String> = emptyList(),
    val page: KeyPage = KeyPage.LETTERS,
) {
    /** A letter key, which glides can start on. */
    val letter get() = kind == Kind.CHAR && label.length == 1 && label[0].isLetter()
}

/**
 * A key laid out. [hit] is everything that types it: its share of the gaps and the edges too,
 * so no touch on the keyboard is lost. [cap] is the key that's drawn.
 */
internal class Cell(val def: KeyDef, val hit: Rect, val cap: Rect, val row: Int, val index: Int)

/** A laid-out keyboard: rows of cells, top to bottom, with no space between them that isn't a key's. */
internal class Board(val cells: List<Cell>, private val rowTops: FloatArray, private val rowBottoms: FloatArray, val keyWidth: Float) {
    private val byRow: List<List<Cell>> = List(rowTops.size) { r -> cells.filter { it.row == r } }

    val top get() = rowTops.firstOrNull() ?: 0f
    val bottom get() = rowBottoms.lastOrNull() ?: 0f

    /** The right edge of the keys' touch area. */
    val right: Float = cells.maxOfOrNull { it.hit.right } ?: 0f

    /** The key under [p]; a touch above, below or beside the keys goes to the nearest one. */
    fun at(p: Offset): Cell {
        var r = rowTops.indices.firstOrNull { p.y < rowBottoms[it] } ?: rowTops.lastIndex
        if (r < 0) r = 0
        val row = byRow[r]
        return row.firstOrNull { p.x < it.hit.right } ?: row.last()
    }

    /** Where the letters are, for glide typing. */
    val centers: KeyCenters by lazy {
        val k = KeyCenters(keyWidth)
        cells.filter { it.def.letter }.forEach { k.put(it.def.label[0], it.cap.center.x, it.cap.center.y) }
        k
    }

    val space: Cell? get() = cells.firstOrNull { it.def.kind == Kind.SPACE }

    companion object {
        /**
         * Lays out [rows] (keys and each row's height) across [width] from [top] down. Keys are
         * drawn [insetX] and [insetY] in from their cells; the rows sit [pad] in from the sides,
         * but the edge keys take that margin too. [left] moves the whole board over (one-handed).
         */
        fun build(rows: List<Pair<List<KeyDef>, Float>>, width: Float, top: Float, pad: Float, insetX: Float, insetY: Float, left: Float = 0f): Board {
            val cells = ArrayList<Cell>()
            val tops = FloatArray(rows.size)
            val bottoms = FloatArray(rows.size)
            var y = top
            var keyWidth = 0f
            rows.forEachIndexed { r, (keys, h) ->
                tops[r] = y
                bottoms[r] = y + h
                val total = keys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
                val unit = (width - 2f * pad) / total
                if (keys.count { it.kind == Kind.CHAR } >= 9) keyWidth = maxOf(keyWidth, unit)
                // Each key's own span, then gaps handed to their neighbors.
                val lefts = FloatArray(keys.size)
                val rights = FloatArray(keys.size)
                var x = left + pad
                keys.forEachIndexed { i, k ->
                    lefts[i] = x
                    x += unit * k.weight
                    rights[i] = x
                }
                val real = keys.indices.filter { keys[it].kind != Kind.GAP }
                real.forEachIndexed { n, i ->
                    val hitLeft = if (n == 0) left else (rights[real[n - 1]] + lefts[i]) / 2f
                    val hitRight = if (n == real.lastIndex) left + width else (rights[i] + lefts[real[n + 1]]) / 2f
                    val k = keys[i]
                    cells += Cell(
                        def = k,
                        hit = Rect(hitLeft, y, hitRight, y + h),
                        cap = Rect(lefts[i] + insetX, y + insetY, rights[i] - insetX, y + h - insetY),
                        row = r,
                        index = cells.size,
                    )
                }
                y += h
            }
            return Board(cells, tops, bottoms, if (keyWidth > 0f) keyWidth else width / 10f)
        }

        private val ACCENTS = mapOf(
            'a' to "àáâäãåæ", 'e' to "èéêëē", 'i' to "ìíîïī", 'o' to "òóôöõøœ", 'u' to "ùúûüū",
            'c' to "çć", 'n' to "ñń", 's' to "ßś", 'y' to "ýÿ", 'z' to "žźż", 'l' to "ł",
        )

        private fun each(s: String) = s.map { it.toString() }

        private fun letters(row: String, digits: String?) = row.mapIndexed { i, c ->
            KeyDef(c.toString(), alts = each((digits?.getOrNull(i)?.toString() ?: "") + (ACCENTS[c] ?: "")))
        }

        private fun chars(s: String, alts: Map<Char, String> = emptyMap(), weight: Float = 1f) =
            s.map { KeyDef(it.toString(), weight = weight, alts = each(alts[it] ?: "")) }

        private val GAP = KeyDef("", Kind.GAP, 0.5f)

        private val DIGIT_ALTS = mapOf('1' to "¹½⅓¼", '2' to "²⅔", '3' to "³¾", '0' to "°∅")

        private val SYMBOL_ALTS = mapOf(
            '-' to "–—_", '$' to "€£¥¢₹", '(' to "[{<", ')' to "]}>", '/' to "\\|", '&' to "§",
            '*' to "†‡★", '"' to "“”«»", '\'' to "‘’‚", '!' to "¡", '?' to "¿", '%' to "‰", '=' to "≠≈±",
            '+' to "±", '@' to "©®", '#' to "№",
        )

        private fun mode(label: String, page: KeyPage, weight: Float = 1.5f) = KeyDef(label, Kind.MODE, weight, page = page)

        private fun back() = KeyDef("⌫", Kind.BACK, 1.5f)

        private fun enter(weight: Float = 1.5f) = KeyDef("⏎", Kind.ENTER, weight)

        private fun space(weight: Float = 4f) = KeyDef(" ", Kind.SPACE, weight)

        /** The comma's place: an @ in address fields and a / in link fields, where they're what you need. */
        private fun comma(mode: FieldMode) = when (mode) {
            FieldMode.EMAIL -> KeyDef("@", alts = each(",_-"))
            FieldMode.URL -> KeyDef("/", alts = each(",:_-"))
            FieldMode.TEXT -> KeyDef(",", alts = each(";:"))
        }

        private fun period(mode: FieldMode) = when (mode) {
            FieldMode.TEXT -> KeyDef(".", alts = each("?!,'\"-:;()…"))
            else -> KeyDef(".", alts = listOf(".com", ".net", ".org", "-", "_"))
        }

        /**
         * The keys for [page], laid out like the phone's own keyboard: letters with numbers on the
         * top row's long press (or a [numberRow] over them), ?123 to two pages of symbols, and a
         * number pad. The bottom row is ?123, comma, emoji, space, period and enter.
         */
        fun rows(page: KeyPage, numberRow: Boolean, mode: FieldMode = FieldMode.TEXT): List<List<KeyDef>> = when (page) {
            KeyPage.LETTERS -> buildList {
                if (numberRow) add(chars("1234567890", DIGIT_ALTS))
                add(letters("qwertyuiop", if (numberRow) null else "1234567890"))
                add(listOf(GAP) + letters("asdfghjkl", null) + GAP)
                add(listOf(KeyDef("⇧", Kind.SHIFT, 1.5f)) + letters("zxcvbnm", null) + back())
                add(listOf(mode("?123", KeyPage.SYMBOLS), comma(mode), KeyDef("☺", Kind.EMOJI), space(), period(mode), enter()))
            }
            KeyPage.SYMBOLS -> listOf(
                chars("1234567890", DIGIT_ALTS),
                chars("@#\$_&-+()/", SYMBOL_ALTS),
                listOf(mode("=\\<", KeyPage.MORE)) + chars("*\"':;!?", SYMBOL_ALTS) + back(),
                listOf(mode("ABC", KeyPage.LETTERS), comma(mode), mode("1234", KeyPage.NUMBERS, 1f), space(), period(mode), enter()),
            )
            KeyPage.MORE -> listOf(
                chars("~`|•√π÷×§Δ", mapOf('•' to "·○●□■♪♥", '√' to "∛∜", 'π' to "Π", '÷' to "/", '×' to "*", 'Δ' to "∞")),
                chars("£¢€¥^°={}\\", mapOf('°' to "′″", '=' to "≠≈≡", '{' to "[(<", '}' to "])>")),
                listOf(mode("?123", KeyPage.SYMBOLS)) + chars("%©®™✓[]", mapOf('%' to "‰", '✓' to "✔✗✘")) + back(),
                listOf(mode("ABC", KeyPage.LETTERS), KeyDef("<", alts = each("≤«‹")), mode("1234", KeyPage.NUMBERS, 1f), space(), KeyDef(">", alts = each("≥»›")), enter()),
            )
            KeyPage.NUMBERS -> listOf(
                listOf(KeyDef("+", alts = each("±=")), *chars("123", DIGIT_ALTS, 1.5f).toTypedArray(), KeyDef("%", alts = each("#‰"))),
                listOf(KeyDef("-", alts = each("–_")), *chars("456", weight = 1.5f).toTypedArray(), space(1f)),
                listOf(KeyDef("*", alts = each("×÷/#")), *chars("789", weight = 1.5f).toTypedArray(), KeyDef("⌫", Kind.BACK)),
                listOf(
                    mode("!?#", KeyPage.SYMBOLS, 1f),
                    KeyDef(",", weight = 1.5f, alts = each("()")),
                    KeyDef("0", weight = 1.5f, alts = each("°∅")),
                    KeyDef(".", weight = 1.5f, alts = each(":/")),
                    enter(1f),
                ),
            )
        }
    }
}
