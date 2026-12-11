package com.aether.launcher

import com.aether.launcher.ui.buddy.BuddyState
import com.aether.launcher.ui.buddy.Emote
import com.aether.launcher.ui.buddy.Face
import com.aether.launcher.ui.buddy.Fidget
import com.aether.launcher.ui.buddy.alivePose
import com.aether.launcher.ui.buddy.currentFace
import com.aether.launcher.ui.buddy.nextFidget
import com.aether.launcher.ui.buddy.pop
import com.aether.launcher.ui.buddy.pull
import com.aether.launcher.ui.buddy.stepAlive
import com.aether.launcher.ui.buddy.tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The buddies' alive layer: moods, emotes, fidgets and how they react to being poked. */
class BuddyAliveTest {
    private fun buddy() = BuddyState().apply { x = 100f; y = 500f }

    @Test
    fun facesAndEmotesWearOff() {
        val s = buddy()
        s.pull(Face.LOVE, 1f)
        s.pop(Emote.HEARTS, 1f)
        assertEquals(Face.LOVE, s.currentFace())
        stepAlive(s, 0.6f, idle = false, napping = false, sleepyHour = false)
        assertEquals(Face.LOVE, s.currentFace())
        stepAlive(s, 0.6f, idle = false, napping = false, sleepyHour = false)
        assertNull(s.currentFace())
        assertNull(s.emote)
    }

    @Test
    fun pettingShowsBliss() {
        val s = buddy()
        s.petting = true
        assertEquals(Face.BLISS, s.currentFace())
        repeat(3) { s.petStroke() }
        assertEquals(Emote.HEARTS, s.emote)
    }

    @Test
    fun idleBuddiesFidgetAndStop() {
        val s = buddy()
        var t = 0f
        var started: Fidget? = null
        while (t < 12f && started == null) {
            stepAlive(s, 0.1f, idle = true, napping = false, sleepyHour = false)
            started = s.fidget
            t += 0.1f
        }
        assertNotNull("an idle buddy fidgets within a few seconds", started)
        // Fidgets end on their own, and stop the moment it isn't idle.
        stepAlive(s, 0.1f, idle = false, napping = false, sleepyHour = false)
        assertNull(s.fidget)
    }

    @Test
    fun sleepyHoursMeanYawns() {
        val r = Random(3)
        val yawns = (0 until 400).count { nextFidget(r, sleepy = true) == Fidget.YAWN }
        val awakeYawns = (0 until 400).count { nextFidget(r, sleepy = false) == Fidget.YAWN }
        assertTrue("sleepy $yawns vs awake $awakeYawns", yawns > awakeYawns * 3)
    }

    @Test
    fun tapsTickleThenAnnoy() {
        val s = buddy()
        repeat(4) { tap(s, 1f) }
        assertEquals(Face.GIGGLE, s.currentFace())
        assertTrue(s.giggle > 0f)
        val facing = s.facing
        repeat(4) { tap(s, 1f) }
        assertEquals(Face.GRUMPY, s.currentFace())
        assertEquals(Emote.ANGER, s.emote)
        assertNotEquals(facing, s.facing)
        // Left alone for a few seconds, it lets it go.
        repeat(50) { stepAlive(s, 0.1f, idle = false, napping = false, sleepyHour = false) }
        assertEquals(0, s.pokeStreak)
        assertNull(s.currentFace())
    }

    @Test
    fun aBonkOnTheHeadSquishesInsteadOfJumping() {
        val s = buddy()
        tap(s, 1f, hitY = 0.1f)
        assertEquals(Face.SURPRISED, s.currentFace())
        assertEquals(Emote.STARS, s.emote)
        assertTrue(s.squashV > 5f)
        assertEquals(0f, s.vy)
    }

    @Test
    fun posesBreatheAndLean() {
        val s = buddy()
        val a = alivePose(s, 0f, 0f)
        val b = alivePose(s, 1.7f, 0f)
        assertNotEquals("it sways over time", a.rot, b.rot, 0.01f)
        val leanRight = alivePose(s, 0f, 1f)
        assertTrue("tilting the phone leans it", leanRight.rot > a.rot + 5f)
        s.petting = true
        val pet = alivePose(s, 0f, 0f)
        assertTrue("petting squishes it", pet.sx > 1.03f && pet.sy < 0.97f)
    }

    @Test
    fun aFingerOnItStopsItWhereItIs() {
        // Mid-hop toward somewhere far away: it lands on the spot instead.
        val hopping = buddy().apply {
            mode = com.aether.launcher.ui.buddy.Mode.HOP
            fromX = 80f
            legTo = 130f
            toX = 400f
            hopsLeft = 6
        }
        hopping.touched()
        assertEquals(100f, hopping.legTo)
        assertEquals(100f, hopping.toX)
        assertEquals(1, hopping.hopsLeft)
        // Mid-jump: it falls straight down under the finger.
        val flying = buddy().apply {
            mode = com.aether.launcher.ui.buddy.Mode.AIR
            vx = 600f
        }
        flying.touched()
        assertEquals(0f, flying.vx)
        // Held, or with the ring up, commands and free will wait.
        val s = buddy()
        assertTrue(!s.waiting)
        s.grabbed = true
        assertTrue(s.waiting)
        s.grabbed = false
        s.ring = androidx.compose.ui.geometry.Offset(100f, 460f)
        assertTrue(s.waiting)
    }
}
