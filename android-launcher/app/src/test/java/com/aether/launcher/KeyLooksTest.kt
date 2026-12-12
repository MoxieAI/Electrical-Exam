package com.aether.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.test.core.app.ApplicationProvider
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.KeyBackdrop
import com.aether.launcher.data.KeyColors
import com.aether.launcher.data.KeyCustom
import com.aether.launcher.data.KeyHand
import com.aether.launcher.data.KeyLook
import com.aether.launcher.data.KeyShape
import com.aether.launcher.data.KeySound
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.LookGroup
import com.aether.launcher.data.Preset
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.keysFor
import com.aether.launcher.data.shuffled
import com.aether.launcher.system.KeyPhoto
import com.aether.launcher.system.Synth
import com.aether.launcher.ui.keyboard.Board
import com.aether.launcher.ui.keyboard.KeySkin
import com.aether.launcher.ui.keyboard.KeySounds
import com.aether.launcher.ui.keyboard.backdropIsLight
import com.aether.launcher.ui.overlay.contrast
import com.aether.launcher.ui.overlay.hardToRead
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.paletteFor
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Keyboard looks, your own colors, size, one-handed keys, key sounds and the photo behind the keys. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyLooksTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun everyNewSettingIsSavedAndReadBack() {
        val k = KeyboardSettings(
            world = Preset.REEF,
            custom = KeyCustom(0x33FFFFFF, 0xFF112233.toInt(), 0x00000000, 0xFFABCDEF.toInt()),
            keyEffect = TouchFx.NONE,
            soundPack = KeySound.TYPEWRITER,
            letterSize = 140,
            hand = KeyHand.RIGHT,
            photoDim = 60,
            photoStamp = 1_700_000_000_123L,
            height = 150,
            colors = KeyColors.CUSTOM,
            backdrop = KeyBackdrop.STARS,
        )
        assertEquals(k, KeyboardSettings.decode(k.encode()))
        // Settings saved by an older version keep working: the new ones start at their defaults.
        val old = KeyboardSettings.decode("shape=PILL;colors=CANDY;height=115;sound=true")
        assertEquals(KeyShape.PILL, old.shape)
        assertEquals(115, old.height)
        assertNull(old.world)
        assertNull(old.keyEffect)
        assertEquals(KeySound.PHONE, old.soundPack)
        assertEquals(KeyHand.BOTH, old.hand)
        assertEquals(100, old.letterSize)
        // Out-of-range numbers are pulled back in; unknown names fall back.
        val wild = KeyboardSettings.decode("height=999;letterSize=5;photoDim=400;hand=MIDDLE;world=ATLANTIS;keyEffect=NOPE;soundPack=KAZOO")
        assertEquals(KeyboardSettings.MAX_HEIGHT, wild.height)
        assertEquals(KeyboardSettings.MIN_LETTERS, wild.letterSize)
        assertEquals(KeyboardSettings.MAX_DIM, wild.photoDim)
        assertEquals(KeyHand.BOTH, wild.hand)
        assertNull(wild.world)
        assertNull(wild.keyEffect)
        assertEquals(KeySound.PHONE, wild.soundPack)
    }

    @Test
    fun yourOwnColorsSurviveAnythingStored() {
        val c = KeyCustom(0x00000000, 0x80FF0000.toInt(), 0xFFFFFFFF.toInt(), 0xFF000001.toInt())
        assertEquals(c, KeyCustom.decode(c.encode()))
        assertEquals(KeyCustom(), KeyCustom.decode(null))
        assertEquals(KeyCustom(), KeyCustom.decode(""))
        assertEquals(KeyCustom(), KeyCustom.decode("FF000000,FFFFFFFF"))
        assertEquals(KeyCustom(), KeyCustom.decode("zz,FFFFFFFF,FF000000,FF000000"))
        assertEquals(KeyCustom(), KeyCustom.decode("1FFFFFFFF,FFFFFFFF,FF000000,FF000000"))
    }

    @Test
    fun everyLookIsEasyToRead() {
        val palette = mutableStateOf(paletteFor(Preset.HOLO_Y2K.theme, 20f))
        for (look in KeyLook.entries) {
            val k = look.applyTo(KeyboardSettings())
            val skin = KeySkin(Materials.LiquidChrome, k.colors, k.shape, IconShape.SQUIRCLE, null, palette, k.custom, backdropIsLight(k))
            val back = Color(look.colors.back)
            val key = if (look.shape == KeyShape.FLAT) back else skin.top.compositeOver(back)
            val onKeys = contrast(skin.text.compositeOver(key), key)
            val inStrip = contrast(skin.stripText, back)
            assertTrue("${look.label}: letters on the keys (${"%.2f".format(onKeys)})", onKeys >= 4.5f)
            assertTrue("${look.label}: words in the strip (${"%.2f".format(inStrip)})", inStrip >= 4.5f)
            assertFalse(look.label, hardToRead(k))
        }
    }

    @Test
    fun looksHaveTheirOwnNamesAndEveryGroupHasSome() {
        val labels = KeyLook.entries.map { it.label }
        assertEquals("look names are unique", labels.size, labels.toSet().size)
        // No look shares a name with a world or another choice on the page, so every chip is clear.
        val others = Preset.entries.map { it.label } + KeyColors.entries.map { it.label } + KeyShape.entries.map { it.label } +
            KeyBackdrop.entries.map { it.label } + TouchFx.entries.map { it.label } + KeySound.entries.map { it.label } +
            LookGroup.entries.map { it.label } + TextFont.entries.map { it.label }
        assertTrue(labels.filter { it in others }.toString(), labels.none { it in others })
        LookGroup.entries.forEach { g -> assertEquals(g.label, 6, KeyLook.entries.count { it.group == g }) }
    }

    @Test
    fun aLookOrAWorldIsWornInOneTap() {
        val mine = KeyboardSettings(height = 130, letterSize = 120, hand = KeyHand.LEFT, autocorrect = false, buddy = false)
        val worn = KeyLook.SYNTHWAVE.applyTo(mine)
        assertTrue(KeyLook.SYNTHWAVE.matches(worn))
        assertEquals(KeyColors.CUSTOM, worn.colors)
        assertEquals(KeyBackdrop.STARS, worn.backdrop)
        assertEquals(TouchFx.PORTAL, worn.keyEffect)
        assertEquals(KeySound.ARCADE, worn.soundPack)
        // Size, hand, typing and the buddy are yours and stay put.
        assertEquals(130, worn.height)
        assertEquals(120, worn.letterSize)
        assertEquals(KeyHand.LEFT, worn.hand)
        assertFalse(worn.autocorrect)
        assertFalse(worn.buddy)
        assertFalse(KeyLook.HACKER.matches(worn))

        val world = Preset.HALLOWEEN.keysFor(worn)
        assertEquals(Preset.HALLOWEEN, world.world)
        assertEquals(KeyColors.WORLD, world.colors)
        assertEquals(KeyShape.MATCH, world.shape)
        assertEquals(KeyBackdrop.WORLD, world.backdrop)
        assertNull(world.font)
        assertNull(world.keyEffect)
        assertFalse(KeyLook.SYNTHWAVE.matches(world))
        assertEquals(130, world.height)

        // Shuffle always lands on something whole: a designed look or a world.
        val random = Random(3)
        repeat(40) {
            val s = mine.shuffled(random)
            assertTrue(KeyLook.entries.any { it.matches(s) } || (s.world != null && s.colors == KeyColors.WORLD))
            assertEquals(130, s.height)
        }
    }

    @Test
    fun oneHandedKeysSitToOneSideAndEveryTouchStillLands() {
        val rows = listOf(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"))
            .map { row -> row.map { com.aether.launcher.ui.keyboard.KeyDef(it) } to 100f }
        val board = Board.build(rows, width = 820f, top = 50f, pad = 6f, insetX = 4f, insetY = 4f, left = 180f)
        assertTrue(board.cells.all { it.cap.left >= 180f && it.cap.right <= 1000f })
        assertEquals(180f, board.cells.first().hit.left)
        assertEquals(1000f, board.right)
        // A touch past either edge still goes to the nearest key.
        assertEquals("q", board.at(Offset(100f, 90f)).def.label)
        assertEquals("p", board.at(Offset(1040f, 90f)).def.label)
        assertEquals("a", board.at(Offset(190f, 190f)).def.label)
        // Full width is the same as before.
        val full = Board.build(rows, width = 1000f, top = 50f, pad = 6f, insetX = 4f, insetY = 4f)
        assertEquals(0f, full.cells.first().hit.left)
        assertEquals(1000f, full.right)
    }

    @Test
    fun keySoundsAreMadeInCodeAndTheOldSoundsKeepTheirPlace() {
        // New tones go at the end, so every sound already rendered to the cache keeps its name and number.
        assertEquals(17, Synth.Tone.TICK.ordinal)
        assertEquals(18, Synth.Tone.CHIME.ordinal)
        for (sound in KeySound.entries) {
            val tone = KeySounds.toneFor(sound)
            if (sound == KeySound.PHONE) {
                assertNull(tone)
                continue
            }
            assertNotNull(sound.label, tone)
            val pcm = Synth.render(tone!!)
            assertTrue("${sound.label} is short", pcm.size in 200..(Synth.RATE / 4))
            assertTrue("${sound.label} makes a sound", pcm.maxOf { kotlin.math.abs(it.toInt()) } > 10_000)
            // It fades out instead of stopping with a click.
            assertTrue("${sound.label} fades out", pcm.takeLast(40).maxOf { kotlin.math.abs(it.toInt()) } < 4_000)
        }
    }

    @Test
    fun aPhotoIsKeptSmallAndCanBeTakenAway() {
        val big = Bitmap.createBitmap(3000, 2000, Bitmap.Config.ARGB_8888)
        Canvas(big).apply {
            drawColor(android.graphics.Color.rgb(30, 60, 120))
            drawCircle(1500f, 1000f, 600f, Paint().apply { color = android.graphics.Color.rgb(255, 180, 60) })
        }
        val src = File(context.cacheDir, "beach.png").apply { outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        KeyPhoto.clear(context)
        assertFalse(KeyPhoto.exists(context))
        assertNull(KeyPhoto.load(context))
        assertTrue(KeyPhoto.save(context, Uri.fromFile(src)))
        val saved = KeyPhoto.load(context)
        assertNotNull(saved)
        assertEquals(KeyPhoto.MAX_SIDE, maxOf(saved!!.width, saved.height))
        assertEquals(1.5f, saved.width.toFloat() / saved.height, 0.02f)
        // The middle of the picture made it across.
        val mid = saved.getPixel(saved.width / 2, saved.height / 2)
        assertTrue(android.graphics.Color.red(mid) > 200 && android.graphics.Color.blue(mid) < 120)

        // Something that isn't a picture is turned down, and the photo you had stays.
        val junk = File(context.cacheDir, "notes.txt").apply { writeText("not a picture") }
        assertFalse(KeyPhoto.save(context, Uri.fromFile(junk)))
        assertTrue(KeyPhoto.exists(context))

        KeyPhoto.clear(context)
        assertFalse(KeyPhoto.exists(context))
    }
}
