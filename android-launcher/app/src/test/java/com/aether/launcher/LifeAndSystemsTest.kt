package com.aether.launcher

import com.aether.launcher.data.Adventure
import com.aether.launcher.data.Adventures
import com.aether.launcher.data.Brain
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddyJournal
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.BuddyVoice
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Freedom
import com.aether.launcher.data.Growth
import com.aether.launcher.data.JournalStore
import com.aether.launcher.data.LifeSignals
import com.aether.launcher.data.Need
import com.aether.launcher.data.Needs
import com.aether.launcher.data.Personality
import com.aether.launcher.data.Sky
import com.aether.launcher.data.Visitor
import com.aether.launcher.data.WeatherCodes
import com.aether.launcher.system.BeatDetector
import com.aether.launcher.system.Synth
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The buddy's brain, its journal, the synth, the beat detector and the weather parser. */
class LifeAndSystemsTest {
    @Test
    fun brainPicksSomethingAllowedAndFollowsNeeds() {
        val r = Random(1)
        val tired = Needs(energy = 0.02f, fun_ = 0.9f, social = 0.9f, curiosity = 0.9f, tidy = 0.9f, snack = 0.9f)
        val picks = List(300) { Brain.choose(tired, Personality.entries[it % Personality.entries.size], LifeSignals(hour = 23), emptyList(), r) }
        // A worn-out buddy mostly rests.
        val resting = picks.count { it.fills == Need.ENERGY }
        assertTrue("rested $resting of 300", resting > 150)
        // Never does something it isn't allowed to: no climbing when it can't, nothing off the dock when docked.
        val docked = LifeSignals(hour = 12, freedom = Freedom.CHILL, canClimb = false)
        repeat(300) {
            val p = Personality.entries.random(r)
            val a = Brain.choose(Needs(), p, docked, emptyList(), r)
            assertTrue("$a not allowed", Brain.allowed(a, p, docked))
        }
    }

    @Test
    fun growthStagesAndStreaks() {
        assertEquals(0, Growth.stage(0))
        assertEquals(1, Growth.stage(120))
        assertEquals(2, Growth.stage(900))
        assertEquals(3, Growth.stage(99_999))
        assertEquals(4, Growth.streak(lastDay = 9, today = 10, streak = 3))
        assertEquals(1, Growth.streak(lastDay = 5, today = 10, streak = 3))
        assertEquals(3, Growth.streak(lastDay = 10, today = 10, streak = 3))
    }

    @Test
    fun adventuresOnlyHappenAfterTimeAway() {
        assertNull(Adventures.roll(1, 10, 0L, emptySet()))
        val some = (0L until 200L).mapNotNull { Adventures.roll(it, 180, 0L, emptySet()) }
        assertTrue(some.size in 80..199)
    }

    @Test
    fun journalSurvivesSaving() {
        val j = BuddyJournal(
            needs = Needs(energy = 0.25f, snack = 0.125f), xp = 777, beads = 31, streak = 4, bestStreak = 9, lastDay = 20_000L,
            owned = setOf(Fit.CROWN, Fit.SCARF), worn = Fit.SCARF,
            log = listOf(Adventure(123L, "the arcade", "won a prize", "a ticket", Fit.CAP, 7)),
            memory = listOf(5L to "Got a scarf"), cards = mapOf(BuddySpecies.KIT to 9L),
            redeemed = setOf("GIFT-AAAA-BBBB-CCCC"),
            visitor = Visitor(BuddySpecies.AXO, BuddyArt.FELT, Personality.entries.last(), "Pip the Axo", 99L),
        )
        val back = JournalStore.decode(JournalStore.encode(j))
        assertEquals(j.xp, back.xp)
        assertEquals(j.beads, back.beads)
        assertEquals(j.owned, back.owned)
        assertEquals(j.worn, back.worn)
        assertEquals(j.log, back.log)
        assertEquals(j.memory, back.memory)
        assertEquals(j.cards, back.cards)
        assertEquals(j.redeemed, back.redeemed)
        assertEquals(j.visitor, back.visitor)
        assertEquals(j.needs.energy, back.needs.energy, 0.001f)
    }

    @Test
    fun synthMakesRealWavFiles() {
        for (t in Synth.Tone.entries) {
            val pcm = Synth.render(t)
            assertTrue("${t.name} is empty", pcm.isNotEmpty() && pcm.any { it.toInt() != 0 })
            val wav = Synth.wav(pcm)
            assertEquals("RIFF", String(wav, 0, 4))
            assertEquals("WAVE", String(wav, 8, 4))
            assertEquals(44 + pcm.size * 2, wav.size)
        }
        for (v in BuddyVoice.entries) if (v != BuddyVoice.SILENT) assertTrue(Synth.voice(v, 0, true).isNotEmpty())
    }

    @Test
    fun beatDetectorFindsTheTempo() {
        val beat = BeatDetector()
        // 120 BPM: a loud thump every 500 ms, quiet hum in between, captures every 20 ms.
        var hits = 0
        for (i in 0 until 500) {
            val ms = i * 20L
            val loud = ms % 500L < 40L
            val samples = ByteArray(256) { k -> (128 + (if (loud) 90 else 6) * sin(k * 0.3)).toInt().toByte() }
            beat.feed(samples, ms * 1_000_000L)
            if (beat.level(ms * 1_000_000L) > 0.99f) hits++
        }
        assertTrue("bpm ${beat.bpm}", beat.bpm in 110..130)
        assertTrue("hits $hits", hits in 15..25)
    }

    @Test
    fun weatherParsing() {
        assertEquals(Sky.CLEAR, WeatherCodes.sky(0))
        assertEquals(Sky.RAIN, WeatherCodes.sky(63))
        assertEquals(Sky.SNOW, WeatherCodes.sky(73))
        assertEquals(Sky.STORM, WeatherCodes.sky(95))
        val json = """{"utc_offset_seconds":3600,"current":{"time":"2026-12-05T14:00","temperature_2m":-2.5,"is_day":1,"weather_code":71},"daily":{"sunrise":["2026-12-05T07:58"],"sunset":["2026-12-05T16:21"]}}"""
        val w = WeatherCodes.parseForecast(json, "Oslo", 1L)
        assertNotNull(w)
        assertEquals(Sky.SNOW, w!!.sky)
        assertEquals(-2.5f, w.tempC, 0.01f)
        assertTrue(w.sunset > w.sunrise)
        val place = WeatherCodes.parsePlace("""{"results":[{"id":1,"name":"Lisbon","latitude":38.72,"longitude":-9.14,"country":"Portugal"}]}""")
        assertEquals(Triple(38.72, -9.14, "Lisbon"), place)
        assertNull(WeatherCodes.parsePlace("""{"generationtime_ms":0.1}"""))
    }
}
