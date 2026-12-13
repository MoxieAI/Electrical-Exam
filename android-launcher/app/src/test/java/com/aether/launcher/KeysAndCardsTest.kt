package com.aether.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aether.launcher.data.CardEnter
import com.aether.launcher.data.CardExit
import com.aether.launcher.data.CardFill
import com.aether.launcher.data.CardIcon
import com.aether.launcher.data.CardIdle
import com.aether.launcher.data.CardLook
import com.aether.launcher.data.CardSkin
import com.aether.launcher.data.CardText
import com.aether.launcher.data.CardTint
import com.aether.launcher.data.KeyVault
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
import com.aether.launcher.data.exitFor
import com.aether.launcher.ui.keyboard.EmojiBook
import com.aether.launcher.ui.keyboard.FIT_MAX
import com.aether.launcher.ui.keyboard.FIT_MIN
import com.aether.launcher.ui.keyboard.GifService
import com.aether.launcher.ui.keyboard.GifTrouble
import com.aether.launcher.ui.keyboard.GifWriter
import com.aether.launcher.ui.keyboard.WebGif
import com.aether.launcher.ui.keyboard.WebGifs
import com.aether.launcher.ui.keyboard.screenFit
import com.aether.launcher.ui.overlay.lifeOf
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** GIFs from the internet, the keyboard's private things, keys sized to the screen, and how notification cards look and go. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeysAndCardsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val real = WebGifs.get

    @After
    fun putBack() {
        WebGifs.get = real
    }

    // GIFs from the internet.

    @Test
    fun gifKeysAreToldApartByTheirShape() {
        assertEquals(GifService.TENOR, GifService.of(TENOR_KEY))
        assertEquals("copied with spaces and a new line", GifService.TENOR, GifService.of("  $TENOR_KEY\n"))
        assertEquals(GifService.GIPHY, GifService.of(GIPHY_KEY))
        listOf("", "hello", "AIza short", "https://example.com/key", "AIza" + "x".repeat(80), "a b c d e f g h i j k l m n o p").forEach {
            assertNull("not a key: $it", GifService.of(it))
        }
        assertEquals("Powered by Tenor", GifService.TENOR.credit)
    }

    @Test
    fun searchesAskTheRightPlace() {
        val popular = WebGifs.address(GifService.TENOR, TENOR_KEY, null, null)
        assertTrue(popular, popular.startsWith("https://tenor.googleapis.com/v2/featured?key=$TENOR_KEY"))
        assertTrue(popular, "limit=${WebGifs.PAGE}" in popular && "&q=" !in popular && "contentfilter=medium" in popular)
        val search = WebGifs.address(GifService.TENOR, TENOR_KEY, " happy dance ", "CAgQ")
        assertTrue(search, "/v2/search?" in search && "q=happy+dance" in search && "pos=CAgQ" in search)
        val giphy = WebGifs.address(GifService.GIPHY, GIPHY_KEY, "cat", "24")
        assertTrue(giphy, giphy.startsWith("https://api.giphy.com/v1/gifs/search?api_key=$GIPHY_KEY") && "q=cat" in giphy && "offset=24" in giphy && "rating=pg-13" in giphy)
        assertTrue(WebGifs.address(GifService.GIPHY, GIPHY_KEY, "", null).contains("/v1/gifs/trending?"))
    }

    @Test
    fun tenorAndGiphyAnswersAreRead() {
        val tenor = WebGifs.parse(GifService.TENOR, TENOR_JSON)
        assertEquals("the one with no pictures is left out", listOf("111", "333"), tenor.gifs.map { it.id })
        val first = tenor.gifs[0]
        assertEquals("Cat waving hello", first.title)
        assertEquals("https://media.example/t1.gif", first.preview)
        assertEquals(220 to 160, first.width to first.height)
        assertEquals("https://media.example/m1.gif", first.full)
        assertEquals("a plain gif stands in for both sizes", "https://media.example/g3.gif", tenor.gifs[1].full)
        assertEquals("CAgQ", tenor.next)
        assertNull(WebGifs.parse(GifService.TENOR, """{"results":[],"next":"0"}""").next)

        val giphy = WebGifs.parse(GifService.GIPHY, GIPHY_JSON)
        assertEquals(listOf("abc"), giphy.gifs.map { it.id })
        assertEquals(200 to 112, giphy.gifs[0].width to giphy.gifs[0].height)
        assertEquals("https://media.example/ds.gif", giphy.gifs[0].full)
        assertEquals("the next page starts after these", "2", giphy.next)
        assertNull("the end", WebGifs.parse(GifService.GIPHY, GIPHY_JSON.replace("\"total_count\":50", "\"total_count\":2")).next)
    }

    @Test
    fun troubleIsSaidPlainly() {
        val badKey = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        assertEquals("API key not valid. Please pass a valid API key.", WebGifs.trouble(GifService.TENOR, badKey))
        assertEquals("Unauthorized", WebGifs.trouble(GifService.GIPHY, """{"meta":{"status":401,"msg":"Unauthorized"}}"""))
        assertNull(WebGifs.trouble(GifService.GIPHY, GIPHY_JSON))
        assertNull(WebGifs.trouble(GifService.TENOR, TENOR_JSON))

        fun said(answer: (String) -> ByteArray): String {
            WebGifs.get = answer
            return try {
                WebGifs.page(GifService.TENOR, TENOR_KEY, "cat", null)
                fail("should have said what went wrong")
                ""
            } catch (e: GifTrouble) {
                e.message.orEmpty()
            }
        }
        assertEquals("Couldn't reach Tenor: check your connection", said { throw IOException("offline") })
        assertTrue(said { badKey.toByteArray() }.startsWith("Tenor said: API key not valid"))
        assertEquals("Tenor sent something unexpected", said { "<html>busy</html>".toByteArray() })

        val asked = mutableListOf<String>()
        WebGifs.get = { url ->
            asked += url
            TENOR_JSON.toByteArray()
        }
        assertEquals(2, WebGifs.page(GifService.TENOR, TENOR_KEY, "cat", null).gifs.size)
        assertTrue(asked.single().contains("q=cat"))
    }

    @Test
    fun sentGifsAreKeptAsPicturesAndOnlyTheLastFew() {
        val pic = GifWriter.bytes(listOf(IntArray(16) { 0xFFFF3366.toInt() }, IntArray(16) { 0xFF3366FF.toInt() }), 4, 4, 100)
        assertEquals("image/gif", WebGifs.mimeOf(pic))
        assertEquals("image/webp", WebGifs.mimeOf("RIFF\u0000\u0000\u0000\u0000WEBPVP8 ".toByteArray(Charsets.ISO_8859_1)))
        assertNull(WebGifs.mimeOf(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0, 0, 0, 0)))
        WebGifs.get = { pic }
        val dir = File(context.cacheDir, "share/gifs")
        dir.deleteRecursively()
        repeat(12) { i ->
            val (file, mime) = WebGifs.save(context, WebGif("id-$i/../x", "GIF $i", "https://media.example/p$i.gif", 4, 4, "https://media.example/f$i.gif"))
            assertEquals("image/gif", mime)
            assertEquals("kept where apps can be given it", dir, file.parentFile)
            assertTrue("no odd characters in the name", file.name.matches(Regex("[A-Za-z0-9]+\\.gif")))
            assertTrue(file.readBytes().contentEquals(pic))
        }
        assertTrue("only the last few are kept: ${dir.list()?.size}", (dir.list()?.size ?: 0) <= 8)
        WebGifs.get = { "not a picture".toByteArray() }
        try {
            WebGifs.save(context, WebGif("odd", "", "u", 1, 1, "u"))
            fail("not a picture")
        } catch (_: GifTrouble) {
            // Said plainly.
        }
    }

    // The keyboard's private things.

    @Test
    fun pinnedCopiesAndYourKeyStayOnThePhone() {
        val vault = KeyVault(context)
        vault.setPins(listOf("Zorblax cafe at 7", "Gate B12", "Zorblax cafe at 7", ""))
        assertEquals(listOf("Zorblax cafe at 7", "Gate B12"), KeyVault(context).pins())
        vault.setPins((1..40).map { "copy $it" })
        assertEquals(KeyVault.MAX_PINS, vault.pins().size)
        assertEquals(emptyList<String>(), KeyVault.decodePins("{broken"))
        assertEquals(emptyList<String>(), KeyVault.decodePins(null))
        vault.setGifKey("  $TENOR_KEY  ")
        assertEquals(TENOR_KEY, KeyVault(context).gifKey())
        // Left out of the phone's backups and transfers.
        listOf("backup_rules.xml", "data_extraction_rules.xml").forEach {
            val rules = File("src/main/res/xml/$it").readText()
            assertTrue(it, rules.contains("${KeyVault.FILE}.xml"))
        }
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("@xml/data_extraction_rules") && manifest.contains("@xml/backup_rules"))
        assertEquals(false, KeyboardSettings.decode(KeyboardSettings(emojiSuggest = false).encode()).emojiSuggest)
        assertTrue(KeyboardSettings.decode(null).emojiSuggest)
    }

    @Test
    fun emojiAreSuggestedForWordsThatHaveOne() {
        val groups = EmojiBook.get(context)
        val pizza = EmojiBook.forWord(groups, "pizza")
        assertNotNull(pizza)
        assertEquals("plurals too", pizza, EmojiBook.forWord(groups, "pizzas"))
        assertNotNull(EmojiBook.forWord(groups, "Love"))
        listOf("the", "and", "zzqx", "a", "information").forEach { assertNull(it, EmojiBook.forWord(groups, it)) }
    }

    @Test
    fun keysAreSizedToTheScreenLikeThePhoneKeyboard() {
        assertEquals(1f, screenFit(411f, 914f), 0.001f)
        assertEquals("a phone with a smaller display size setting", 480f / 411f, screenFit(480f, 1077f), 0.001f)
        assertEquals("the shorter side, held sideways too", 1f, screenFit(914f, 411f), 0.001f)
        assertEquals(FIT_MIN, screenFit(300f, 640f), 0.001f)
        assertEquals(FIT_MAX, screenFit(800f, 1280f), 0.001f)
        assertEquals(1f, screenFit(0f, 0f), 0.001f)
    }

    // Notification cards.

    @Test
    fun cardLooksAreSavedAndEveryStyleHasAWayToGo() {
        val look = CardLook(
            enter = CardEnter.FLIP, idle = CardIdle.SHIMMER, exit = CardExit.BURN, tint = CardTint.ROSE, fill = CardFill.SHEER,
            text = CardText.LARGE, icon = CardIcon.CIRCLE, glow = true, tilt = false, age = true, shine = false,
        )
        assertEquals(look, CardLook.decode(look.encode()))
        assertEquals(CardLook(), CardLook.decode(null))
        assertEquals("unknown values fall back", CardLook(), CardLook.decode("enter=NOPE;glow=maybe;junk"))
        for (skin in CardSkin.entries) {
            val exit = exitFor(CardExit.AUTO, skin)
            assertTrue("$skin goes some way of its own: $exit", exit != CardExit.AUTO && exit != CardExit.FLING)
            assertTrue("$exit plays", lifeOf(exit) > 0f)
            assertEquals(CardExit.POOF, exitFor(CardExit.POOF, skin))
        }
        // Kept with the other settings on the phone.
        val prefs = Prefs(context)
        prefs.saveSettings(LauncherSettings(cardLook = look))
        assertEquals(look, prefs.loadSettings().cardLook)
    }

    companion object {
        const val TENOR_KEY = "AIzaSyQ-made_up_for_tests_only_000000"
        const val GIPHY_KEY = "madeUpGiphyKeyForTests0000000000"

        val TENOR_JSON = """
            {"results":[
              {"id":"111","title":"","content_description":"Cat waving hello","media_formats":{
                "tinygif":{"url":"https://media.example/t1.gif","dims":[220,160]},
                "mediumgif":{"url":"https://media.example/m1.gif","dims":[498,362]}}},
              {"id":"222","content_description":"No pictures"},
              {"id":"333","content_description":"Dog dance","media_formats":{
                "gif":{"url":"https://media.example/g3.gif","dims":[300,300]}}}
            ],"next":"CAgQ"}
        """.trimIndent()

        val GIPHY_JSON = """
            {"data":[
              {"id":"abc","title":"Happy Dance GIF","images":{
                "fixed_width_downsampled":{"url":"https://media.example/fw.gif","width":"200","height":"112"},
                "downsized":{"url":"https://media.example/ds.gif","width":"480","height":"270"}}},
              {"id":"bad","title":"No size","images":{"fixed_width":{"url":"https://media.example/x.gif","width":"0","height":"0"}}}
            ],"pagination":{"total_count":50,"count":2,"offset":0},"meta":{"status":200,"msg":"OK"}}
        """.trimIndent()
    }
}
