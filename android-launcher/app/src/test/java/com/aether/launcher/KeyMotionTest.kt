package com.aether.launcher

import android.view.inputmethod.EditorInfo
import androidx.compose.ui.unit.dp
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.KeyLook
import com.aether.launcher.data.KeyMotion
import com.aether.launcher.data.KeyboardSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.keysFor
import com.aether.launcher.data.motionFor
import com.aether.launcher.system.ChromeKeysService
import com.aether.launcher.ui.keyboard.KEY_GAP_Y
import com.aether.launcher.ui.keyboard.KeyPose
import com.aether.launcher.ui.keyboard.LETTER_ROW
import com.aether.launcher.ui.keyboard.PAD_BOTTOM
import com.aether.launcher.ui.keyboard.PANEL_LIFT
import com.aether.launcher.ui.keyboard.PANEL_SHARE
import com.aether.launcher.ui.keyboard.PAD_TOP
import com.aether.launcher.ui.keyboard.SETTLE
import com.aether.launcher.ui.keyboard.SIDEWAYS_SHARE
import com.aether.launcher.ui.keyboard.SPACE_ROW
import com.aether.launcher.ui.keyboard.STRIP
import com.aether.launcher.ui.keyboard.STRIP_SIDEWAYS
import com.aether.launcher.ui.keyboard.keyScale
import com.aether.launcher.ui.keyboard.panelLift
import com.aether.launcher.ui.keyboard.posePress
import com.aether.launcher.ui.keyboard.riseIn
import com.aether.launcher.ui.keyboard.toolEdge
import com.aether.launcher.ui.keyboard.typingAmp
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** How the keys move, how big they come out on each screen and where the keyboard sits. */
@RunWith(RobolectricTestRunner::class)
class KeyMotionTest {
    private val keysDp = LETTER_ROW * 3 + SPACE_ROW + PAD_TOP + PAD_BOTTOM

    @Test
    fun motionLivingAndPositionAreSavedAndReadBack() {
        val k = KeyboardSettings(motion = KeyMotion.POP, living = false, lift = 24)
        assertEquals(k, KeyboardSettings.decode(k.encode()))
        val back = KeyboardSettings.decode(KeyboardSettings().encode())
        assertNull("A new keyboard moves like your world", back.motion)
        assertTrue("and has the living background on", back.living)
        assertEquals(0, back.lift)
        // Too high, or a motion from some later version: kept sensible.
        val odd = KeyboardSettings.decode(k.encode().replace("lift=24", "lift=900").replace("motion=POP", "motion=TWIRL"))
        assertEquals(KeyboardSettings.MAX_LIFT, odd.lift)
        assertNull(odd.motion)
    }

    @Test
    fun everyLookMovesItsOwnWayAndWorldsFollowTheirIcons() {
        KeyLook.entries.forEach { look ->
            val worn = look.applyTo(KeyboardSettings())
            assertEquals(look.label, look.motion, worn.motion)
        }
        assertEquals("Every motion is used by some look", KeyMotion.entries.toSet() - KeyMotion.STILL, KeyLook.entries.map { it.motion }.toSet())
        val world = Preset.entries.first().keysFor(KeyLook.HOT_SAUCE.applyTo(KeyboardSettings()))
        assertNull("A world takes the motion of its icons", world.motion)
        IconMotion.entries.forEach { motionFor(it) }
        assertEquals(KeyMotion.JELLY, motionFor(IconMotion.JELLY))
        assertEquals(KeyMotion.SPRING, motionFor(IconMotion.NONE))
    }

    @Test
    fun eachMotionMovesTheKeyItsOwnWayAndSettles() {
        val h = 100f
        val pose = KeyPose()
        fun held(m: KeyMotion, amp: Float = 1f) = KeyPose().also { posePress(m, true, 0.2f, -1f, amp, h, it) }

        val spring = held(KeyMotion.SPRING)
        assertTrue("Spring keys push in", spring.sx < 0.95f && spring.sx == spring.sy)
        val jelly = held(KeyMotion.JELLY)
        assertTrue("Jelly keys squash wide and low", jelly.sx > 1.03f && jelly.sy < 0.95f)
        assertTrue("with their bottom on the board", jelly.dy > 0f)
        val pop = held(KeyMotion.POP)
        assertTrue("Pop keys jump up, bigger, over the rest", pop.dy < -h * 0.5f && pop.sx > 1.15f && pop.over)
        val glow = held(KeyMotion.GLOW)
        assertTrue("Light-up keys light up", glow.glow > 0.95f)
        val still = held(KeyMotion.STILL)
        assertTrue("Still keys barely move", abs(1f - still.sx) <= 0.02f && still.dy == 0f && !still.over)

        // Typing fast, the keys move less.
        assertTrue(abs(held(KeyMotion.POP, typingAmp(10f)).dy) < abs(pop.dy))
        assertTrue(typingAmp(0f) == 1f && typingAmp(20f) >= 0.5f)

        // Let go, every key comes back to rest.
        KeyMotion.entries.forEach { m ->
            posePress(m, false, 1f, SETTLE + 0.01f, 1f, h, pose)
            assertEquals(m.label, 1f, pose.sx, 0f)
            assertEquals(m.label, 1f, pose.sy, 0f)
            assertEquals(m.label, 0f, pose.dy, 0f)
            assertEquals(m.label, 0f, pose.glow, 0f)
            assertFalse(m.label, pose.over)
            // and never jumps or goes wild on the way.
            var r = 0f
            while (r <= SETTLE) {
                posePress(m, false, 1f, r, 1f, h, pose)
                assertTrue("${m.label} at $r", pose.sx in 0.8f..1.3f && pose.sy in 0.8f..1.3f && pose.dy in -h..h)
                r += 0.01f
            }
        }
    }

    @Test
    fun keysRiseInRowByRowWhenTheKeyboardOpens() {
        assertEquals(0f, riseIn(0f, 0, 0f), 0f)
        assertEquals(1f, riseIn(1f, 3, 1f), 0f)
        assertTrue("The top row comes first", riseIn(0.15f, 0, 0.5f) > riseIn(0.15f, 2, 0.5f))
        assertEquals("The clock wrapping never hides the keys", 1f, riseIn(-5f, 0, 0f), 0f)
    }

    @Test
    fun keysAreThePhoneKeyboardsSizeOnEveryPhone() {
        // Like the phone's own keyboard, keys stay the same size from phone to phone: 54dp rows.
        assertEquals(1f, keyScale(100, 411f, 860f, keysDp), 0.001f)
        assertEquals(1f, keyScale(100, 411f, 920f, keysDp), 0.001f)
        assertEquals(1f, keyScale(100, 360f, 740f, keysDp), 0.001f)
        assertEquals("Bigger keys when asked", 1.3f, keyScale(130, 411f, 920f, keysDp), 0.001f)
        // Only a very short screen shrinks them, so the app stays in view, and never tiny.
        assertTrue(keyScale(100, 360f, 480f, keysDp) < 1f)
        assertTrue("but never tiny", keyScale(70, 360f, 300f, keysDp) >= 0.5f)
        // Sideways, the keys and the strip leave the app in view, and the keys are still big enough to hit.
        val sideways = keyScale(150, 891f, 411f, keysDp, STRIP_SIDEWAYS)
        assertTrue(sideways * keysDp + STRIP_SIDEWAYS <= 411f * SIDEWAYS_SHARE + 0.5f)
        assertTrue("letter rows over 36dp sideways", sideways * LETTER_ROW > 36f)
        // Giant on a phone held upright still leaves room for the app.
        assertTrue(keyScale(150, 411f, 891f, keysDp) * keysDp + STRIP <= 891f * 0.52f + 0.5f)
        // The phone keyboard's measures: 54dp rows, 44dp keys (5dp apart up and down), a 44dp tool row.
        assertEquals(54f, LETTER_ROW, 0f)
        assertEquals(44f, LETTER_ROW - 2 * KEY_GAP_Y, 0f)
        assertEquals(44f, STRIP, 0f)
    }

    @Test
    fun theToolsLineUpOverTheKeysLikeThePhoneKeyboards() {
        // The first tool over the first key and the mic over the last: half a key in, less half a tool.
        assertEquals(0.55f, toolEdge(411.dp).value, 0.01f)
        assertEquals(20f, toolEdge(800.dp).value, 0.01f)
        assertEquals("never past the edge", 0f, toolEdge(300.dp).value, 0f)
    }

    @Test
    fun emojiAndGifsStandTallerThanTheKeysHeldUpright() {
        val keyboard = STRIP + 4 * LETTER_ROW + PAD_BOTTOM
        // Like the phone keyboard's: about 106dp taller than the keys.
        assertEquals(PANEL_LIFT, panelLift(keyboard, 411f, 914f), 0f)
        assertEquals("bigger keys, a bigger lift", PANEL_LIFT * 1.2f, panelLift(keyboard, 411f, 914f, 1.2f), 0.01f)
        // A short screen keeps the message in view.
        val short = panelLift(keyboard, 360f, 560f)
        assertTrue(short < PANEL_LIFT)
        assertTrue(keyboard + short <= 560f * PANEL_SHARE + 0.01f)
        assertEquals("sideways there's no room to spare", 0f, panelLift(keyboard, 914f, 411f), 0f)
        assertEquals("never below the keys", 0f, panelLift(500f, 411f, 600f), 0f)
    }

    @Test
    fun theKeyboardNeverTakesOverTheScreenSideways() {
        val service = Robolectric.setupService(ChromeKeysService::class.java)
        assertFalse(service.onEvaluateFullscreenMode())
        val info = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEND }
        assertEquals("Send", ChromeKeysService.enterLabel(info))
    }
}
