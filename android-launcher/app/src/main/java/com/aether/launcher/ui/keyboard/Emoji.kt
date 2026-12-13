package com.aether.launcher.ui.keyboard

import android.content.Context
import android.graphics.Paint
import java.io.InputStream

/** One emoji: what it is, its name (for search and TalkBack), and whether it comes in skin tones. */
class Emoji(val text: String, val name: String, val tones: Boolean)

/** A group of emoji, the way emoji keyboards sort them, with the emoji that stands for it on the tabs. */
class EmojiGroup(val name: String, val icon: String, val list: List<Emoji>)

/**
 * Every emoji the phone can draw, in the usual groups, from `assets/emoji/emoji.tsv` (see its
 * NOTICE). Emoji newer than the phone's emoji font are left out, so there are never empty boxes.
 */
object EmojiBook {
    @Volatile
    private var loaded: List<EmojiGroup>? = null

    /** The groups, read once (it's quick: about 1,900 lines). */
    fun get(context: Context): List<EmojiGroup> = loaded ?: synchronized(this) {
        loaded ?: read(context).also { loaded = it }
    }

    private fun read(context: Context): List<EmojiGroup> = runCatching {
        context.assets.open("emoji/emoji.tsv").use { input -> parse(input, ::canDraw) }
    }.getOrDefault(emptyList())

    private val paint = Paint()

    @Volatile
    private var font: Boolean? = null

    /** The phone's emoji font draws [s] as one emoji. Where there's no emoji font to ask (a test machine), everything counts. */
    fun canDraw(s: String): Boolean = synchronized(paint) {
        val has = font ?: runCatching { paint.hasGlyph("😀") }.getOrDefault(false).also { font = it }
        !has || runCatching { paint.hasGlyph(s) }.getOrDefault(true)
    }

    /** The emoji [text] is, by its name: a toned one is found by its plain self. */
    fun find(groups: List<EmojiGroup>, text: String): Emoji? {
        val plain = TONES.fold(text) { t, tone -> t.replace(tone, "") }
        for (g in groups) for (e in g.list) if (e.text == text || e.text == plain || e.text.replace("\uFE0F", "") == plain) return e
        return null
    }

    /** [emoji] in its skin tones that the phone can draw, the plain one first. */
    fun toneChoices(emoji: Emoji): List<String> =
        if (!emoji.tones) listOf(emoji.text) else listOf(emoji.text) + (1..5).map { toned(emoji.text, it) }.filter(::canDraw)

    /** Reads the list, keeping the emoji [shows] says the phone can draw. */
    fun parse(input: InputStream, shows: (String) -> Boolean = { true }): List<EmojiGroup> {
        val groups = ArrayList<EmojiGroup>()
        var name: String? = null
        var list = ArrayList<Emoji>()
        fun close() {
            val n = name ?: return
            if (list.isNotEmpty()) groups += EmojiGroup(n, ICONS[n] ?: list.first().text, list)
        }
        input.bufferedReader().forEachLine { line ->
            if (line.startsWith("@")) {
                close()
                name = line.substring(1).trim()
                list = ArrayList()
            } else if (line.isNotBlank()) {
                val parts = line.split('\t')
                if (parts.size >= 2 && shows(parts[0])) list += Emoji(parts[0], parts[1], parts.getOrNull(2) == "1")
            }
        }
        close()
        return groups
    }

    /** The emoji standing for each group on the tabs. */
    private val ICONS = mapOf(
        "Smileys & Emotion" to "😀", "People & Body" to "👋", "Animals & Nature" to "🐻", "Food & Drink" to "🍔",
        "Travel & Places" to "🚗", "Activities" to "⚽", "Objects" to "💡", "Symbols" to "🔣", "Flags" to "🏁",
    )

    /** Words people search for that aren't in the names. */
    private val WORDS = mapOf(
        "lol" to "😂🤣😆😹", "haha" to "😂🤣😆😄", "love" to "❤️😍🥰😘💕💖💗💞", "heart" to "❤️💕💖💗💞",
        "happy" to "😀😃😄😊🙂☺️", "smile" to "😀😃😄😊🙂", "sad" to "😢😭☹️🙁😞😔", "cry" to "😢😭😿",
        "angry" to "😠😡🤬👿", "mad" to "😠😡🤬", "cool" to "😎🆒", "fire" to "🔥", "lit" to "🔥", "party" to "🥳🎉🎊🎈",
        "yes" to "👍✅👌", "ok" to "👌👍🆗", "no" to "👎❌🙅", "thanks" to "🙏💐", "thank" to "🙏💐", "please" to "🙏🥺",
        "hi" to "👋😊", "hello" to "👋😊", "bye" to "👋😘", "wow" to "😮🤯😲", "omg" to "😱🤯😲", "sleep" to "😴💤🛌",
        "tired" to "😴🥱😩", "kiss" to "😘😗😙😚💋", "hug" to "🤗🫂", "think" to "🤔💭", "money" to "💰💵🤑",
        "sick" to "🤒🤢🤧😷", "cold" to "🥶❄️", "hot" to "🥵🔥", "eyes" to "👀", "dead" to "💀☠️", "skull" to "💀",
        "strong" to "💪", "win" to "🏆🥇", "birthday" to "🎂🥳🎁🎉", "cake" to "🎂🍰", "food" to "🍕🍔🌮🍟🍜",
        "drink" to "🥤☕🍺🍷", "coffee" to "☕", "music" to "🎵🎶🎧", "shrug" to "🤷", "facepalm" to "🤦",
        "clap" to "👏", "pray" to "🙏", "hundred" to "💯", "100" to "💯", "star" to "⭐🌟✨", "sparkle" to "✨",
    )

    /** Each one-word name, and the first word of the others, to its emoji, for [forWord]; built once per book. */
    @Volatile
    private var named: Pair<List<EmojiGroup>, Map<String, String>>? = null

    private fun names(groups: List<EmojiGroup>): Map<String, String> {
        named?.let { (g, m) -> if (g === groups) return m }
        val exact = HashMap<String, String>()
        val first = HashMap<String, String>()
        for (g in groups) for (e in g.list) {
            val n = e.name.lowercase()
            exact.putIfAbsent(n, e.text)
            first.putIfAbsent(n.substringBefore(' '), e.text)
        }
        val m = first + exact
        named = groups to m
        return m
    }

    /**
     * The emoji for a whole word you've typed, for the end of the suggestion strip: the one people
     * use for it ("lol" → 😂), the one named for it ("pizza" → 🍕, "cats" → 🐈), or null.
     */
    fun forWord(groups: List<EmojiGroup>, word: String): String? {
        val w = word.lowercase().trim('\'', '’')
        if (w.length < 2 || w in PLAIN) return null
        WORDS[w]?.let { return split(it).firstOrNull() }
        val m = names(groups)
        return m[w] ?: w.removeSuffix("s").takeIf { it.length >= 3 && it != w }?.let { m[it] }
    }

    /** Everyday words that have an emoji named after them but aren't worth one. */
    private val PLAIN = setOf(
        "the", "and", "for", "you", "end", "back", "soon", "top", "on", "up", "down", "left", "right", "new", "free",
        "information", "id", "vs", "sos", "atm", "face", "two", "first", "last", "light", "medium", "dark", "high", "input",
    )

    /** Emoji whose name has words starting with each word of [query], or that people use for it; best first. */
    fun search(groups: List<EmojiGroup>, query: String, limit: Int = 80): List<Emoji> {
        val words = query.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val all = groups.flatMap { it.list }
        val byText = all.associateBy { it.text }
        val out = LinkedHashSet<Emoji>()
        if (words.size == 1) {
            WORDS[words[0]]?.let { s -> split(s).forEach { e -> byText[e]?.let { out += it } } }
        }
        val named = all.filter { e ->
            val parts = e.name.lowercase().split(' ', '-', ':', ',')
            words.all { w -> parts.any { it.startsWith(w) } }
        }
        // Names that start with the search come first: "cat" finds the cat before the cat face.
        out += named.filter { it.name.lowercase().startsWith(words[0]) }
        out += named
        return out.take(limit)
    }

    /** The emoji in [s], each with its modifiers and joined parts kept together. */
    fun split(s: String): List<String> {
        val out = ArrayList<String>()
        val b = StringBuilder()
        var i = 0
        var joined = false
        while (i < s.length) {
            val cp = s.codePointAt(i)
            val n = Character.charCount(cp)
            val extends = cp == 0xFE0F || cp == 0x200D || cp in 0x1F3FB..0x1F3FF || cp == 0x20E3 || cp in 0xE0020..0xE007F || joined
            // Two regional letters make one flag.
            val flagPair = cp in 0x1F1E6..0x1F1FF && b.length == 2 && b.codePointAt(0) in 0x1F1E6..0x1F1FF
            if (b.isNotEmpty() && !extends && !flagPair) {
                out += b.toString()
                b.setLength(0)
            }
            b.appendCodePoint(cp)
            joined = cp == 0x200D
            i += n
        }
        if (b.isNotEmpty()) out += b.toString()
        return out
    }

    /** The five skin tones, lightest first. */
    val TONES = (0x1F3FB..0x1F3FF).map { String(Character.toChars(it)) }

    /** The people in a sequence that each take the tone, so couples and families match. */
    private val PEOPLE = setOf(0x1F466, 0x1F467, 0x1F468, 0x1F469, 0x1F9D1, 0x1F9D2, 0x1F474, 0x1F475, 0x1F9D3, 0x1FAF1, 0x1FAF2)

    /**
     * [emoji] in skin tone [tone] (1 lightest to 5 darkest; 0 leaves it as it is): the tone goes
     * after the first person or hand, and after every other person joined to it.
     */
    fun toned(emoji: String, tone: Int): String {
        if (tone !in 1..5) return emoji
        val mod = TONES[tone - 1]
        val b = StringBuilder()
        var i = 0
        var first = true
        var afterJoin = false
        var skipSelector = false
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            i += Character.charCount(cp)
            if (skipSelector && cp == 0xFE0F) {
                skipSelector = false
                continue
            }
            skipSelector = false
            if (cp in 0x1F3FB..0x1F3FF) continue
            b.appendCodePoint(cp)
            if (first || (afterJoin && cp in PEOPLE)) {
                b.append(mod)
                skipSelector = true
            }
            first = false
            afterJoin = cp == 0x200D
        }
        return b.toString()
    }

    /** The tone of [emoji], 1 to 5, or 0 for none. */
    fun toneOf(emoji: String): Int {
        val i = TONES.indexOfFirst { emoji.contains(it) }
        return i + 1
    }
}

/** Text faces, in groups like the phone keyboard's. */
object Emoticons {
    val groups: List<Pair<String, List<String>>> = listOf(
        "Classic" to listOf(
            ":-)", ":)", ";-)", ";)", ":-D", "XD", ":-P", ":P", ":-O", ":-(", ":'(", ":-|",
            ":-/", ":-*", "<3", "</3", "B-)", "8-)", "O:-)", ">:(", ":-S", ":3", "^_^", "^^",
            "-_-", "o_O", "T_T", ">_<", "=)", "xP", ":-$", ":-X",
        ),
        "Happy" to listOf(
            "(◕‿◕)", "(＾▽＾)", "(*^▽^*)", "ヽ(•‿•)ノ", "(✿◠‿◠)", "(≧◡≦)", "\\(^o^)/", "(•̀ᴗ•́)و",
            "( ˘▽˘)っ♨", "(⌒‿⌒)", "(o^▽^o)", "٩(◕‿◕)۶", "(＾ｖ＾)", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "☆*:.｡.o(≧▽≦)o.｡.:*☆", "(^_^)v",
        ),
        "Love" to listOf(
            "(♥ω♥)", "(´｡• ᵕ •｡`) ♡", "(っ˘з(˘⌣˘ )", "(≧◡≦) ♡", "( ˘ ³˘)♥", "(´∀`)♡", "♥‿♥", "(◍•ᴗ•◍)❤",
            "(灬º‿º灬)♡", "(˘∀˘)/(μ‿μ) ❤", "♡( ◡‿◡ )", "(*˘︶˘*).｡*♡", "(づ￣ ³￣)づ", "<3 <3 <3",
        ),
        "Hugs" to listOf(
            "(っ´▽`)っ", "⊂(・▽・⊂)", "(づ｡◕‿‿◕｡)づ", "(つ≧▽≦)つ", "(っ◕‿◕)っ", "⊂(◉‿◉)つ", "(⊃｡•́‿•̀｡)⊃", "ʕっ•ᴥ•ʔっ",
            "(ノ^_^)ノ", "(づ ◕‿◕ )づ", "\\(^-^)/", "(｡•̀ᴗ-)✧",
        ),
        "Strong" to listOf(
            "ᕦ(ò_óˇ)ᕤ", "ᕙ(⇀‸↼‶)ᕗ", "(ง •̀_•́)ง", "٩(๑•̀ω•́๑)۶", "(•̀ᴗ•́)و ̑̑", "ᕦ(•̀ᴗ•́)ᕤ", "(ง'̀-'́)ง", "o(｀ω´ )o",
        ),
        "Animals" to listOf(
            "ʕ•ᴥ•ʔ", "(=^･ω･^=)", "(＾• ω •＾)", "▼・ᴥ・▼", "(・θ・)", "<コ:彡", "><((('>", "~>°)~~~",
            "(•ㅅ•)", "(=①ω①=)", "∪･ω･∪", "(・⊝・)",
        ),
        "Sad" to listOf(
            "(╥﹏╥)", "(ಥ﹏ಥ)", "(｡•́︿•̀｡)", "(T_T)", "(；へ：)", "( ´•︵•` )", "(._.)", "(-_-;)",
            "(っ˘̩╭╮˘̩)っ", "(´；ω；`)", "( ; ω ; )", "(ノ_<。)",
        ),
        "Angry" to listOf(
            "(╯°□°)╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)", "(ಠ_ಠ)", "(｀Д´)", "ヽ(`⌒´メ)ノ", "(ノ°益°)ノ", "(¬_¬)", "(눈_눈)",
            "(╬ Ò﹏Ó)", "(＃`Д´)",
        ),
        "Shrug" to listOf(
            "¯\\_(ツ)_/¯", "┐(￣ヘ￣)┌", "ʅ(°_°)ʃ", "¯\\(°_o)/¯", "(・_・ヾ", "(￣～￣;)", "┐(´～｀)┌", "ㄟ( ▔, ▔ )ㄏ",
        ),
        "Wow" to listOf(
            "(°o°)", "(⊙_⊙)", "Σ(°△°|||)", "(ﾟДﾟ;)", "w(°ｏ°)w", "(o_O)", "(O_O)", "(☉_☉)",
        ),
        "Sleepy" to listOf(
            "(－_－) zzZ", "(∪｡∪)｡｡｡zzZ", "(=_=)", "(￣o￣) zzZZ", "(_ _).｡o○", "(-.-)Zzz",
        ),
    )
}
