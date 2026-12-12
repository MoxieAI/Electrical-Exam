package com.aether.launcher

import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.ui.keyboard.Actor
import com.aether.launcher.ui.keyboard.Board
import com.aether.launcher.ui.keyboard.EmojiBook
import com.aether.launcher.ui.keyboard.Emoticons
import com.aether.launcher.ui.keyboard.FieldMode
import com.aether.launcher.ui.keyboard.GIF_H
import com.aether.launcher.ui.keyboard.GIF_W
import com.aether.launcher.ui.keyboard.GifWriter
import com.aether.launcher.ui.keyboard.KeyPage
import com.aether.launcher.ui.keyboard.Moment
import com.aether.launcher.ui.keyboard.StickerMaker
import com.aether.launcher.ui.theme.Materials
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The keyboard laid out like the phone's, its emoji, and the GIFs and stickers it makes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyMediaTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    // The layout.

    @Test
    fun everyPageIsLaidOutLikeThePhoneKeyboard() {
        for (page in KeyPage.entries) for (numbers in listOf(false, true)) for (mode in FieldMode.entries) {
            val rows = Board.rows(page, numbers, mode)
            val widths = rows.map { r -> r.sumOf { it.weight.toDouble() } }
            // Every row fills the same width, so the keys line up.
            widths.forEach { assertEquals("$page $numbers $mode $widths", widths.first(), it, 0.001) }
        }
        val letters = Board.rows(KeyPage.LETTERS, numberRow = false)
        assertEquals("four rows and no number row", 4, letters.size)
        assertEquals("qwertyuiop", letters[0].joinToString("") { it.label })
        // The digits wait on the top row: hold q for 1.
        assertEquals("1", letters[0][0].alts.first())
        assertEquals("0", letters[0][9].alts.first())
        assertEquals(listOf("?123", ",", "☺", " ", ".", "⏎"), letters[3].map { it.label })
        assertEquals("a wide space", 4f, letters[3][3].weight, 0f)
        assertEquals(5, Board.rows(KeyPage.LETTERS, numberRow = true).size)
        // The symbols, in the phone's order.
        val symbols = Board.rows(KeyPage.SYMBOLS, numberRow = false)
        assertEquals("1234567890", symbols[0].joinToString("") { it.label })
        assertEquals("@#\$_&-+()/", symbols[1].joinToString("") { it.label })
        assertEquals("*\"':;!?", symbols[2].filter { it.label.length == 1 && it.label != "⌫" }.joinToString("") { it.label })
        val more = Board.rows(KeyPage.MORE, numberRow = false)
        assertEquals("~`|•√π÷×§Δ", more[0].joinToString("") { it.label })
        assertEquals("£¢€¥^°={}\\", more[1].joinToString("") { it.label })
        val pad = Board.rows(KeyPage.NUMBERS, numberRow = false)
        assertEquals(listOf("+", "1", "2", "3", "%"), pad[0].map { it.label })
        assertTrue(pad.flatten().any { it.label == "0" })
        // Addresses: @ by the space in email, / in links, and quick endings on the period.
        assertEquals("@", Board.rows(KeyPage.LETTERS, false, FieldMode.EMAIL)[3][1].label)
        assertEquals("/", Board.rows(KeyPage.LETTERS, false, FieldMode.URL)[3][1].label)
        assertTrue(".com" in Board.rows(KeyPage.LETTERS, false, FieldMode.URL)[3][4].alts)
    }

    @Test
    fun theNumberRowStartsOffOnceThenStaysYourChoice() {
        // Settings from before: the number row was on by default. It starts off, like the phone's.
        val old = KeyboardSettings().encode().replace("numberRow=false", "numberRow=true").replace(Regex(";?layout=\\d+"), "")
        assertTrue(old.contains("numberRow=true"))
        assertFalse(KeyboardSettings.decode(old).numberRow)
        // Turned on now, it stays on.
        val mine = KeyboardSettings(numberRow = true, clipboard = false)
        val back = KeyboardSettings.decode(mine.encode())
        assertTrue(back.numberRow)
        assertFalse(back.clipboard)
        assertTrue(KeyboardSettings.decode(null).clipboard)
    }

    // Emoji.

    @Test
    fun everyEmojiInItsGroupWithItsName() {
        val groups = context.assets.open("emoji/emoji.tsv").use { EmojiBook.parse(it) }
        assertEquals(
            listOf("Smileys & Emotion", "People & Body", "Animals & Nature", "Food & Drink", "Travel & Places", "Activities", "Objects", "Symbols", "Flags"),
            groups.map { it.name },
        )
        val all = groups.flatMap { it.list }
        assertTrue("${all.size}", all.size > 1800)
        assertEquals("every emoji once", all.size, all.map { it.text }.toSet().size)
        assertEquals("grinning face", all.first().name)
        assertTrue(all.first { it.text == "👋" }.tones)
        assertFalse(all.first { it.text == "😀" }.tones)
        // The phone's own font decides: emoji it can't draw are left out.
        val few = context.assets.open("emoji/emoji.tsv").use { input -> EmojiBook.parse(input) { it == "😀" || it == "🐱" } }
        assertEquals(listOf("😀", "🐱"), few.flatMap { g -> g.list.map { it.text } })
        assertEquals(EmojiBook.get(context), EmojiBook.get(context))
        assertTrue(EmojiBook.get(context).isNotEmpty())
    }

    @Test
    fun searchFindsEmojiByNameAndByWhatPeopleSay() {
        val groups = context.assets.open("emoji/emoji.tsv").use { EmojiBook.parse(it) }
        val cat = EmojiBook.search(groups, "cat").map { it.text }
        assertTrue(cat.take(4).toString(), "🐱" in cat.take(4) && "🐈" in cat.take(4))
        assertEquals("😂", EmojiBook.search(groups, "lol").first().text)
        assertTrue(EmojiBook.search(groups, "red heart").any { it.text == "❤️" })
        assertTrue(EmojiBook.search(groups, "  ").isEmpty())
        assertTrue(EmojiBook.search(groups, "zorblax").isEmpty())
        assertEquals(5, EmojiBook.search(groups, "face", limit = 5).size)
        // A toned emoji is found by its plain self.
        assertEquals("waving hand", EmojiBook.find(groups, "👋🏽")?.name)
    }

    @Test
    fun skinTonesGoWhereThePhoneExpectsThem() {
        assertEquals("👍🏽", EmojiBook.toned("👍", 3))
        assertEquals("👍", EmojiBook.toned("👍", 0))
        assertEquals("A new tone replaces the old", "👍🏿", EmojiBook.toned("👍🏻", 5))
        // The picture-style mark after a hand goes once it has a tone.
        assertEquals("🖐🏼", EmojiBook.toned("🖐️", 2))
        // Both people in a couple take it.
        assertEquals("🧑🏾‍🤝‍🧑🏾", EmojiBook.toned("🧑‍🤝‍🧑", 4))
        assertEquals(4, EmojiBook.toneOf("🧑🏾‍🤝‍🧑🏾"))
        assertEquals(0, EmojiBook.toneOf("😀"))
        assertEquals(6, EmojiBook.toneChoices(com.aether.launcher.ui.keyboard.Emoji("👋", "waving hand", tones = true)).size)
        assertEquals(1, EmojiBook.toneChoices(com.aether.launcher.ui.keyboard.Emoji("😀", "grinning face", tones = false)).size)
    }

    @Test
    fun emojiTextSplitsIntoWholeEmoji() {
        assertEquals(listOf("😀", "👋🏽", "🇯🇵", "👨‍👩‍👧", "1️⃣", "❤️"), EmojiBook.split("😀👋🏽🇯🇵👨‍👩‍👧1️⃣❤️"))
        assertEquals(listOf("🇺🇸", "🇬🇧"), EmojiBook.split("🇺🇸🇬🇧"))
        assertTrue(EmojiBook.split("").isEmpty())
    }

    @Test
    fun emoticonsComeInGroups() {
        assertEquals("Classic", Emoticons.groups.first().first)
        assertTrue(Emoticons.groups.size >= 8)
        val all = Emoticons.groups.flatMap { it.second }
        assertTrue(":-)" in all && "¯\\_(ツ)_/¯" in all)
        assertTrue(all.none { it.isBlank() })
    }

    // GIFs and stickers.

    @Test
    fun gifsDecodeToExactlyWhatWasDrawn() {
        val red = 0xFFF83018.toInt()
        val blue = 0xFF1830F8.toInt()
        val white = 0xFFF8F8F8.toInt()
        val clear = 0x00000000
        val frames = listOf(
            intArrayOf(red, red, blue, clear, white, blue, clear, clear, red, white, white, blue),
            intArrayOf(clear, blue, blue, red, white, white, red, clear, blue, red, clear, white),
        )
        val gif = Gif.read(GifWriter.bytes(frames, 4, 3, 80))
        assertEquals(4, gif.width)
        assertEquals(3, gif.height)
        assertEquals(2, gif.frames.size)
        assertTrue("loops forever", gif.loops)
        assertEquals(8, gif.delays.first())
        assertTrue("clears between frames", gif.disposals.all { it == 2 })
        frames.forEachIndexed { i, f -> assertArrayEquals(f, gif.argb(i)) }
    }

    @Test
    fun bigNoisyGifsSurviveTheCodeTableFillingUp() {
        // 200 colors in 200x200 random pixels: the code table fills and starts over many times.
        val colors = IntArray(200) { i -> 0xFF000000.toInt() or ((i % 8 * 32 + 8) shl 16) or ((i / 8 % 5 * 48 + 8) shl 8) or ((i / 40) * 56 + 8) }
        assertEquals(200, colors.toSet().size)
        val r = Random(7)
        val frame = IntArray(200 * 200) { colors[r.nextInt(colors.size)] }
        val gif = Gif.read(GifWriter.bytes(listOf(frame), 200, 200, 100))
        assertFalse("no see-through needed", gif.disposals.single() == 2)
        assertArrayEquals(frame, gif.argb(0))
        // A flat frame packs small.
        assertTrue(GifWriter.bytes(listOf(IntArray(200 * 200) { colors[3] }), 200, 200, 100).size < 2500)
    }

    @Test
    fun theMostUsedColorsMakeThePalette() {
        // 300 colors, color i used i + 1 times: the 255 used most make the palette.
        fun color(i: Int) = 0xFF000000.toInt() or ((i % 32 * 8) shl 16) or ((i / 32 * 8) shl 8)
        val pixels = (0 until 300).flatMap { i -> List(i + 1) { color(i) } }.toIntArray()
        val pal = GifWriter.palette(listOf(pixels)).toList()
        assertEquals(255, pal.size)
        assertEquals("the most used first", color(299) and 0xFFFFFF, pal.first())
        assertTrue(color(100) and 0xFFFFFF in pal)
        assertFalse(color(10) and 0xFFFFFF in pal)
        // Nothing to see: one color, all see-through.
        assertEquals(1, GifWriter.palette(listOf(IntArray(10))).size)
    }

    @Test
    fun theKeyboardMakesItsOwnGifsAndStickers() {
        val actor = Actor(BuddySpecies.entries.first(), BuddyArt.CHROME)
        val file = StickerMaker.gif(context, Moment.HI, actor, Materials.LiquidChrome, Color(0xFF7CF6FF))
        assertTrue(file.path.contains("share"))
        val gif = Gif.read(file.readBytes())
        assertEquals(GIF_W, gif.width)
        assertEquals(GIF_H, gif.height)
        assertEquals(24, gif.frames.size)
        assertTrue("it moves", (1 until gif.frames.size).any { !gif.frames[it].contentEquals(gif.frames[0]) })
        val png = StickerMaker.sticker(context, Moment.LOVE, actor, Materials.LiquidChrome, Color(0xFFFF6FA8))
        val bitmap = android.graphics.BitmapFactory.decodeFile(png.path)
        assertNotNull(bitmap)
        // A sticker: see-through at the corner, drawn in the middle.
        assertEquals(0, bitmap.getPixel(2, 2) ushr 24)
        assertEquals(255, bitmap.getPixel(bitmap.width / 2, bitmap.height / 2) ushr 24)
        // Old ones are tidied away.
        repeat(30) { StickerMaker.sticker(context, Moment.entries[it % Moment.entries.size], actor, Materials.LiquidChrome, Color.White) }
        val kept = File(context.cacheDir, "share/stickers").listFiles().orEmpty()
        assertTrue("${kept.size}", kept.size <= 24)
    }

    @Test
    fun momentsAreFoundByWhatYouSearch() {
        assertTrue(Moment.HI.matches("hello"))
        assertTrue(Moment.LOL.matches("Haha"))
        assertTrue(Moment.HI.matches(""))
        assertFalse(Moment.HI.matches("zorblax"))
        assertEquals("every moment has a caption and words", 0, Moment.entries.count { it.caption.isBlank() || it.words.isBlank() })
    }

    /** A plain GIF reader, written from the format, to check what the keyboard writes. */
    private class Gif(
        val width: Int,
        val height: Int,
        val palette: IntArray,
        val frames: List<IntArray>,
        val transparent: List<Int>,
        val disposals: List<Int>,
        val delays: List<Int>,
        val loops: Boolean,
    ) {
        fun argb(i: Int): IntArray = IntArray(frames[i].size) { p ->
            val k = frames[i][p]
            if (k == transparent[i]) 0 else 0xFF000000.toInt() or palette[k]
        }

        companion object {
            fun read(b: ByteArray): Gif {
                var at = 0
                fun u8() = b[at++].toInt() and 0xFF
                fun u16() = u8() or (u8() shl 8)
                fun blocks(): ByteArray {
                    val out = java.io.ByteArrayOutputStream()
                    while (true) {
                        val n = u8()
                        if (n == 0) return out.toByteArray()
                        out.write(b, at, n)
                        at += n
                    }
                }
                check(String(b, 0, 6, Charsets.US_ASCII) == "GIF89a")
                at = 6
                val w = u16()
                val h = u16()
                val packed = u8()
                u8()
                u8()
                val size = 2 shl (packed and 7)
                val palette = IntArray(size) { (u8() shl 16) or (u8() shl 8) or u8() }
                val frames = ArrayList<IntArray>()
                val transparent = ArrayList<Int>()
                val disposals = ArrayList<Int>()
                val delays = ArrayList<Int>()
                var loops = false
                var clear = -1
                var dispose = 0
                var delay = 0
                while (true) {
                    when (u8()) {
                        0x21 -> when (u8()) {
                            0xF9 -> {
                                val gce = blocks()
                                dispose = (gce[0].toInt() shr 2) and 7
                                clear = if (gce[0].toInt() and 1 != 0) gce[3].toInt() and 0xFF else -1
                                delay = (gce[1].toInt() and 0xFF) or ((gce[2].toInt() and 0xFF) shl 8)
                            }
                            0xFF -> {
                                val app = blocks()
                                if (String(app, 0, 11, Charsets.US_ASCII) == "NETSCAPE2.0") loops = true
                            }
                            else -> blocks()
                        }
                        0x2C -> {
                            u16()
                            u16()
                            val fw = u16()
                            val fh = u16()
                            u8()
                            val min = u8()
                            frames += lzw(blocks(), min, fw * fh)
                            transparent += clear
                            disposals += dispose
                            delays += delay
                        }
                        0x3B -> return Gif(w, h, palette, frames, transparent, disposals, delays, loops)
                        else -> error("bad block at $at")
                    }
                }
            }

            private fun lzw(data: ByteArray, min: Int, count: Int): IntArray {
                val out = IntArray(count)
                var n = 0
                val clear = 1 shl min
                val end = clear + 1
                val prefix = IntArray(4096)
                val suffix = IntArray(4096)
                val first = IntArray(4096)
                for (i in 0 until clear) {
                    suffix[i] = i
                    first[i] = i
                    prefix[i] = -1
                }
                var size = min + 1
                var next = end + 1
                var prev = -1
                var bit = 0
                val stack = IntArray(4097)
                fun read(): Int {
                    var v = 0
                    for (i in 0 until size) {
                        val byte = bit / 8
                        if (byte >= data.size) return end
                        if ((data[byte].toInt() shr (bit % 8)) and 1 != 0) v = v or (1 shl i)
                        bit++
                    }
                    return v
                }
                fun emit(code: Int) {
                    var c = code
                    var top = 0
                    while (c >= 0) {
                        stack[top++] = suffix[c]
                        c = prefix[c]
                    }
                    while (top > 0 && n < count) out[n++] = stack[--top]
                }
                while (true) {
                    val code = read()
                    if (code == clear) {
                        size = min + 1
                        next = end + 1
                        prev = -1
                        continue
                    }
                    if (code == end) break
                    if (prev < 0) {
                        emit(code)
                        prev = code
                        continue
                    }
                    check(code <= next) { "code $code past $next" }
                    val head = if (code < next) first[code] else first[prev]
                    if (next < 4096) {
                        prefix[next] = prev
                        suffix[next] = head
                        first[next] = first[prev]
                        next++
                    }
                    emit(code)
                    prev = code
                    if (next == (1 shl size) && size < 12) size++
                }
                check(n == count) { "decoded $n of $count" }
                return out
            }
        }
    }
}
