package com.aether.launcher.data

import kotlin.math.exp
import kotlin.random.Random

/*
 * Buddy life: the brain behind the buddies. Everything here is plain Kotlin with no Android
 * types, so it can be tested on its own and replayed from a seed.
 *
 * A buddy has six needs that drain over time. When it's done with what it was doing, it
 * scores every activity it could do right now: how much the activity fills its emptiest
 * needs, how much its personality likes that kind of thing, whether the moment suits it
 * (stargazing at night, puddle jumping in the rain) and whether it did it a minute ago.
 * Then it rolls weighted dice among the best few, so it's in character without being
 * predictable.
 */

enum class Need(val label: String) {
    ENERGY("Energy"),
    FUN("Fun"),
    SOCIAL("Social"),
    CURIOSITY("Curiosity"),
    TIDY("Tidy"),
    SNACK("Snack"),
}

/** The kind of thing an activity is; personalities like some kinds more than others. */
enum class Vibe { REST, PLAY, EXPLORE, TIDY, SNACK, SOCIAL, SHOW, MISCHIEF, CALM, MUSIC }

/** When an activity makes sense. */
enum class Cue { ANY, NIGHT, DAY, RAIN, SUNNY, COLD, HOT, MUSIC, CHARGING, CREW }

/** How the body moves while doing it. */
enum class Motion { STILL, BOB, SWAY, BOUNCE, SPIN, LIE, FLOAT, SHAKE, PACE, NOD, STRETCH }

/**
 * Everything a buddy can choose to do. Each has a prop drawn in the buddy's art style.
 * Pair activities need a crewmate; WANDER and CLIMB are how buddies get around.
 */
enum class Activity(
    val label: String,
    val vibe: Vibe,
    val motion: Motion,
    val seconds: Float,
    val fills: Need,
    val amount: Float,
    val cue: Cue = Cue.ANY,
    val pair: Boolean = false,
    /** Energy this costs (or gives back when negative). */
    val effort: Float = 0.03f,
) {
    NAP("Napping", Vibe.REST, Motion.LIE, 40f, Need.ENERGY, 0.5f, effort = -0.1f),
    MEDITATE("Meditating", Vibe.CALM, Motion.FLOAT, 20f, Need.ENERGY, 0.2f, effort = -0.05f),
    STARGAZE("Stargazing", Vibe.CALM, Motion.STILL, 18f, Need.CURIOSITY, 0.25f, Cue.NIGHT, effort = 0f),
    DAYDREAM("Daydreaming", Vibe.CALM, Motion.SWAY, 14f, Need.ENERGY, 0.15f, effort = 0f),
    STRETCH("Stretching", Vibe.REST, Motion.STRETCH, 6f, Need.ENERGY, 0.1f, effort = 0f),
    SUNBATHE("Sunbathing", Vibe.REST, Motion.LIE, 25f, Need.ENERGY, 0.25f, Cue.SUNNY, effort = -0.05f),
    CHARGE_UP("Charging up", Vibe.REST, Motion.STILL, 20f, Need.SNACK, 0.45f, Cue.CHARGING, effort = -0.1f),
    JUGGLE("Juggling", Vibe.PLAY, Motion.BOB, 10f, Need.FUN, 0.3f),
    YOYO("Yo-yo", Vibe.PLAY, Motion.STILL, 8f, Need.FUN, 0.2f),
    KICKUPS("Keepy-uppy", Vibe.PLAY, Motion.BOUNCE, 10f, Need.FUN, 0.3f, effort = 0.06f),
    BUBBLES("Blowing bubbles", Vibe.PLAY, Motion.SWAY, 10f, Need.FUN, 0.25f),
    KITE("Flying a kite", Vibe.PLAY, Motion.SWAY, 16f, Need.FUN, 0.3f, Cue.DAY),
    SKATE("Skateboarding", Vibe.PLAY, Motion.PACE, 10f, Need.FUN, 0.35f, effort = 0.05f),
    JUMP_ROPE("Jump rope", Vibe.PLAY, Motion.BOUNCE, 8f, Need.FUN, 0.25f, effort = 0.07f),
    PAPER_PLANE("Paper planes", Vibe.PLAY, Motion.STILL, 8f, Need.FUN, 0.2f),
    HULA("Hula hoop", Vibe.PLAY, Motion.SWAY, 8f, Need.FUN, 0.25f, effort = 0.05f),
    PUDDLE_JUMP("Puddle jumping", Vibe.PLAY, Motion.BOUNCE, 10f, Need.FUN, 0.4f, Cue.RAIN, effort = 0.05f),
    SNOWMAN("Building a snowman", Vibe.PLAY, Motion.STILL, 16f, Need.FUN, 0.35f, Cue.COLD),
    DANCE("Dancing", Vibe.MUSIC, Motion.BOUNCE, 12f, Need.FUN, 0.3f, Cue.MUSIC, effort = 0.05f),
    DJ("DJing", Vibe.MUSIC, Motion.NOD, 14f, Need.FUN, 0.3f, Cue.MUSIC),
    AIR_GUITAR("Air guitar", Vibe.MUSIC, Motion.SHAKE, 8f, Need.FUN, 0.3f, Cue.MUSIC, effort = 0.05f),
    SING("Singing", Vibe.MUSIC, Motion.SWAY, 8f, Need.SOCIAL, 0.2f),
    DRUMS("Drumming", Vibe.MUSIC, Motion.NOD, 8f, Need.FUN, 0.25f),
    VIBING("Vibing", Vibe.MUSIC, Motion.NOD, 14f, Need.FUN, 0.2f, Cue.MUSIC, effort = 0f),
    READ("Reading", Vibe.CALM, Motion.STILL, 20f, Need.CURIOSITY, 0.35f, effort = 0f),
    MAGNIFY("Investigating", Vibe.EXPLORE, Motion.PACE, 10f, Need.CURIOSITY, 0.3f),
    TELESCOPE("Telescope", Vibe.EXPLORE, Motion.STILL, 12f, Need.CURIOSITY, 0.3f, Cue.NIGHT, effort = 0f),
    MAP("Reading a map", Vibe.EXPLORE, Motion.STILL, 10f, Need.CURIOSITY, 0.25f, effort = 0f),
    FISHING("Fishing", Vibe.CALM, Motion.STILL, 22f, Need.CURIOSITY, 0.2f, effort = 0f),
    DIG("Digging", Vibe.EXPLORE, Motion.SHAKE, 10f, Need.CURIOSITY, 0.25f, effort = 0.06f),
    SCIENCE("Doing science", Vibe.EXPLORE, Motion.STILL, 12f, Need.CURIOSITY, 0.35f),
    BINOCULARS("Bird watching", Vibe.EXPLORE, Motion.STILL, 12f, Need.CURIOSITY, 0.25f, Cue.DAY, effort = 0f),
    WANDER("Wandering", Vibe.EXPLORE, Motion.STILL, 0f, Need.CURIOSITY, 0.12f),
    CLIMB("Climbing", Vibe.EXPLORE, Motion.STILL, 0f, Need.CURIOSITY, 0.2f, effort = 0.05f),
    SWEEP("Sweeping", Vibe.TIDY, Motion.PACE, 10f, Need.TIDY, 0.4f),
    POLISH("Polishing", Vibe.TIDY, Motion.SHAKE, 10f, Need.TIDY, 0.35f),
    DUST("Dusting", Vibe.TIDY, Motion.PACE, 8f, Need.TIDY, 0.3f),
    WATER("Watering a sprout", Vibe.CALM, Motion.STILL, 10f, Need.TIDY, 0.2f, effort = 0f),
    STACK("Stacking blocks", Vibe.TIDY, Motion.STILL, 10f, Need.TIDY, 0.2f),
    SNACK("Having a cookie", Vibe.SNACK, Motion.NOD, 8f, Need.SNACK, 0.35f, effort = 0f),
    TEA("Tea time", Vibe.SNACK, Motion.STILL, 14f, Need.SNACK, 0.25f, effort = -0.03f),
    ICE_CREAM("Ice cream", Vibe.SNACK, Motion.STILL, 10f, Need.SNACK, 0.3f, Cue.HOT, effort = 0f),
    PIZZA("Pizza", Vibe.SNACK, Motion.NOD, 10f, Need.SNACK, 0.45f, effort = 0f),
    COCOA("Hot cocoa", Vibe.SNACK, Motion.STILL, 12f, Need.SNACK, 0.3f, Cue.COLD, effort = -0.03f),
    PANCAKES("Flipping pancakes", Vibe.SNACK, Motion.BOB, 10f, Need.SNACK, 0.35f),
    WAVE("Waving at you", Vibe.SOCIAL, Motion.SWAY, 4f, Need.SOCIAL, 0.15f, effort = 0f),
    SELFIE("Taking a selfie", Vibe.SHOW, Motion.STILL, 6f, Need.SOCIAL, 0.2f, effort = 0f),
    LETTER("Writing you a letter", Vibe.SOCIAL, Motion.STILL, 14f, Need.SOCIAL, 0.25f, effort = 0f),
    PHONE("On the phone", Vibe.SOCIAL, Motion.PACE, 12f, Need.SOCIAL, 0.3f),
    HIGH_FIVE("High five", Vibe.SOCIAL, Motion.STILL, 3f, Need.SOCIAL, 0.3f, Cue.CREW, pair = true),
    TAG("Playing tag", Vibe.PLAY, Motion.STILL, 8f, Need.FUN, 0.4f, Cue.CREW, pair = true, effort = 0.07f),
    GOSSIP("Gossiping", Vibe.SOCIAL, Motion.NOD, 10f, Need.SOCIAL, 0.4f, Cue.CREW, pair = true, effort = 0f),
    NAP_PILE("Nap pile", Vibe.REST, Motion.LIE, 30f, Need.ENERGY, 0.45f, Cue.CREW, pair = true, effort = -0.1f),
    DANCE_OFF("Dance-off", Vibe.MUSIC, Motion.BOUNCE, 10f, Need.FUN, 0.45f, Cue.CREW, pair = true, effort = 0.06f),
    MAGIC("Magic tricks", Vibe.SHOW, Motion.STILL, 10f, Need.FUN, 0.3f),
    PAINT("Painting", Vibe.CALM, Motion.STILL, 16f, Need.FUN, 0.25f, effort = 0f),
    FLEX("Flexing", Vibe.SHOW, Motion.BOB, 6f, Need.FUN, 0.15f),
    CHEER("Cheering you on", Vibe.SHOW, Motion.BOUNCE, 6f, Need.SOCIAL, 0.25f),
    ROAST("Roasting you", Vibe.SHOW, Motion.NOD, 6f, Need.SOCIAL, 0.25f, effort = 0f),
    FAINT("Fainting dramatically", Vibe.SHOW, Motion.LIE, 6f, Need.SOCIAL, 0.2f, effort = 0f),
    WHISTLE("Pep talk", Vibe.SHOW, Motion.BOUNCE, 6f, Need.SOCIAL, 0.2f),
    CORKBOARD("Connecting the dots", Vibe.EXPLORE, Motion.STILL, 12f, Need.CURIOSITY, 0.35f, effort = 0f),
    SERVE("Serving tea", Vibe.TIDY, Motion.STILL, 8f, Need.TIDY, 0.25f, effort = 0f),
    KNOCK_OVER("Knocking things over", Vibe.MISCHIEF, Motion.SHAKE, 6f, Need.FUN, 0.35f),
    PRANK("Whoopee cushion", Vibe.MISCHIEF, Motion.BOUNCE, 5f, Need.FUN, 0.3f),
    PEEK("Peeking", Vibe.CALM, Motion.STILL, 8f, Need.SOCIAL, 0.1f, effort = 0f),
    ROCKING("Rocking chair", Vibe.REST, Motion.SWAY, 20f, Need.ENERGY, 0.3f, effort = -0.05f),
    KNIT("Knitting", Vibe.CALM, Motion.STILL, 16f, Need.FUN, 0.15f, effort = 0f),
    PARADE("Parade", Vibe.SHOW, Motion.PACE, 10f, Need.SOCIAL, 0.3f),
    ;

    /** Activities where the buddy goes somewhere instead of staying put. */
    val travels: Boolean get() = this == WANDER || this == CLIMB
}

/** The six needs, 0 (empty) to 1 (full). */
data class Needs(
    val energy: Float = 0.8f,
    val fun_: Float = 0.6f,
    val social: Float = 0.6f,
    val curiosity: Float = 0.6f,
    val tidy: Float = 0.8f,
    val snack: Float = 0.7f,
) {
    operator fun get(n: Need): Float = when (n) {
        Need.ENERGY -> energy
        Need.FUN -> fun_
        Need.SOCIAL -> social
        Need.CURIOSITY -> curiosity
        Need.TIDY -> tidy
        Need.SNACK -> snack
    }

    fun plus(n: Need, by: Float): Needs = when (n) {
        Need.ENERGY -> copy(energy = (energy + by).coerceIn(0f, 1f))
        Need.FUN -> copy(fun_ = (fun_ + by).coerceIn(0f, 1f))
        Need.SOCIAL -> copy(social = (social + by).coerceIn(0f, 1f))
        Need.CURIOSITY -> copy(curiosity = (curiosity + by).coerceIn(0f, 1f))
        Need.TIDY -> copy(tidy = (tidy + by).coerceIn(0f, 1f))
        Need.SNACK -> copy(snack = (snack + by).coerceIn(0f, 1f))
    }

    val lowest: Need get() = Need.entries.minBy { get(it) }

    /** One word for how it feels, from its emptiest need. */
    val mood: String
        get() {
            val low = lowest
            if (get(low) > 0.55f) return "Great"
            return when (low) {
                Need.ENERGY -> "Sleepy"
                Need.FUN -> "Bored"
                Need.SOCIAL -> "Lonely"
                Need.CURIOSITY -> "Restless"
                Need.TIDY -> "Messy"
                Need.SNACK -> "Hungry"
            }
        }

    /**
     * Drains the needs over [minutes]. Nights tire faster, unread notifications make a mess,
     * and charging is a snack (they run on your battery).
     */
    fun drain(minutes: Float, night: Boolean, unread: Int, charging: Boolean): Needs {
        val h = minutes / 60f
        return Needs(
            energy = (energy - h * (if (night) 0.14f else 0.06f)).coerceIn(0f, 1f),
            fun_ = (fun_ - h * 0.3f).coerceIn(0f, 1f),
            social = (social - h * 0.2f).coerceIn(0f, 1f),
            curiosity = (curiosity - h * 0.25f).coerceIn(0f, 1f),
            tidy = (tidy - h * (0.08f + 0.01f * unread.coerceAtMost(20))).coerceIn(0f, 1f),
            snack = (snack + h * (if (charging) 0.6f else -0.12f)).coerceIn(0f, 1f),
        )
    }

    fun encode(): String = listOf(energy, fun_, social, curiosity, tidy, snack).joinToString(",") { "%.3f".format(java.util.Locale.ROOT, it) }

    companion object {
        fun decode(s: String?): Needs {
            val v = s?.split(',')?.mapNotNull { it.toFloatOrNull() } ?: return Needs()
            if (v.size != 6) return Needs()
            return Needs(v[0], v[1], v[2], v[3], v[4], v[5]).let { n -> Need.entries.fold(n) { acc, k -> acc.plus(k, 0f) } }
        }
    }
}

/** What's going on around the buddy when it decides. */
data class LifeSignals(
    val hour: Int = 12,
    val raining: Boolean = false,
    val sunny: Boolean = false,
    val cold: Boolean = false,
    val hot: Boolean = false,
    val playing: Boolean = false,
    val charging: Boolean = false,
    val battery: Int = 100,
    val unread: Int = 0,
    val crewmates: Int = 0,
    val freedom: Freedom = Freedom.FREE_ROAM,
    val canClimb: Boolean = false,
) {
    val night: Boolean get() = hour < 6 || hour >= 21
}

object Brain {
    /** How much each personality likes each kind of activity (1 = neutral). */
    fun taste(p: Personality, v: Vibe): Float = when (p) {
        Personality.HYPE_MAN -> when (v) { Vibe.PLAY -> 1.2f; Vibe.SOCIAL -> 1.4f; Vibe.SHOW -> 1.3f; Vibe.MUSIC -> 1.5f; Vibe.CALM -> 0.6f; else -> 1f }
        Personality.ROASTER -> when (v) { Vibe.SHOW -> 1.3f; Vibe.MISCHIEF -> 1.3f; Vibe.SOCIAL -> 1.1f; Vibe.CALM -> 0.8f; else -> 1f }
        Personality.ZEN_MONK -> when (v) { Vibe.CALM -> 1.7f; Vibe.REST -> 1.2f; Vibe.PLAY -> 0.7f; Vibe.MISCHIEF -> 0.3f; Vibe.SHOW -> 0.6f; else -> 1f }
        Personality.DRAMA_QUEEN -> when (v) { Vibe.SHOW -> 1.6f; Vibe.SOCIAL -> 1.3f; Vibe.MUSIC -> 1.2f; Vibe.TIDY -> 0.6f; else -> 1f }
        Personality.COACH -> when (v) { Vibe.PLAY -> 1.4f; Vibe.SHOW -> 1.2f; Vibe.REST -> 0.6f; Vibe.SNACK -> 0.8f; else -> 1f }
        Personality.CONSPIRACY -> when (v) { Vibe.EXPLORE -> 1.7f; Vibe.CALM -> 0.8f; Vibe.SOCIAL -> 0.7f; else -> 1f }
        Personality.BUTLER -> when (v) { Vibe.TIDY -> 1.8f; Vibe.SNACK -> 1.1f; Vibe.MISCHIEF -> 0.2f; Vibe.PLAY -> 0.8f; else -> 1f }
        Personality.CHAOS_GREMLIN -> when (v) { Vibe.MISCHIEF -> 1.9f; Vibe.PLAY -> 1.3f; Vibe.TIDY -> 0.4f; Vibe.CALM -> 0.6f; else -> 1f }
        Personality.SHY -> when (v) { Vibe.CALM -> 1.4f; Vibe.SOCIAL -> 0.6f; Vibe.SHOW -> 0.4f; Vibe.MUSIC -> 0.8f; else -> 1f }
        Personality.GRANDPA -> when (v) { Vibe.REST -> 1.7f; Vibe.CALM -> 1.3f; Vibe.PLAY -> 0.6f; Vibe.MUSIC -> 0.8f; else -> 1f }
    }

    /** The thing each personality is known for. */
    fun signature(p: Personality): Set<Activity> = when (p) {
        Personality.HYPE_MAN -> setOf(Activity.CHEER, Activity.DANCE)
        Personality.ROASTER -> setOf(Activity.ROAST)
        Personality.ZEN_MONK -> setOf(Activity.MEDITATE, Activity.WATER)
        Personality.DRAMA_QUEEN -> setOf(Activity.FAINT, Activity.SING, Activity.SELFIE)
        Personality.COACH -> setOf(Activity.WHISTLE, Activity.FLEX, Activity.JUMP_ROPE)
        Personality.CONSPIRACY -> setOf(Activity.CORKBOARD, Activity.MAGNIFY, Activity.BINOCULARS)
        Personality.BUTLER -> setOf(Activity.SERVE, Activity.POLISH, Activity.TEA)
        Personality.CHAOS_GREMLIN -> setOf(Activity.KNOCK_OVER, Activity.PRANK)
        Personality.SHY -> setOf(Activity.PEEK, Activity.READ, Activity.KNIT)
        Personality.GRANDPA -> setOf(Activity.ROCKING, Activity.NAP, Activity.FISHING)
    }

    /** Activities that only make sense for one personality. */
    private val signatureOnly = setOf(
        Activity.CHEER, Activity.ROAST, Activity.FAINT, Activity.WHISTLE, Activity.CORKBOARD,
        Activity.SERVE, Activity.KNOCK_OVER, Activity.PEEK, Activity.ROCKING, Activity.PARADE,
    )

    fun allowed(a: Activity, p: Personality, s: LifeSignals): Boolean {
        if (a in signatureOnly && a !in signature(p)) return false
        if (a == Activity.CLIMB && (!s.canClimb || s.freedom != Freedom.FREE_ROAM)) return false
        if (a == Activity.WANDER && s.freedom == Freedom.STAY_HOME) return false
        if (a.pair && (s.crewmates == 0 || s.freedom == Freedom.STAY_HOME)) return false
        return when (a.cue) {
            Cue.ANY, Cue.CREW -> true
            Cue.NIGHT -> s.night
            Cue.DAY -> !s.night && !s.raining
            Cue.RAIN -> s.raining
            Cue.SUNNY -> s.sunny && !s.night
            Cue.COLD -> s.cold
            Cue.HOT -> s.hot
            Cue.MUSIC -> s.playing
            Cue.CHARGING -> s.charging
        }
    }

    /** How much the buddy wants to do [a] right now; 0 means it won't. */
    fun score(a: Activity, needs: Needs, p: Personality, s: LifeSignals, recent: List<Activity>): Float {
        if (!allowed(a, p, s)) return 0f
        val want = 1f - needs[a.fills]
        var score = 0.35f + 2.4f * want * want * (a.amount / 0.3f).coerceIn(0.4f, 1.6f)
        score *= taste(p, a.vibe)
        if (a in signature(p)) score *= 1.6f
        // Fitting the moment is half the fun.
        if (a.cue != Cue.ANY) score *= 1.7f
        // Tired buddies rest; rested ones don't.
        if (needs.energy < 0.25f) score *= if (a.effort < 0f) 2.2f else if (a.effort > 0.04f) 0.35f else 1f
        if (needs.energy > 0.85f && a.effort < 0f) score *= 0.4f
        // Low battery: everyone gets a little dramatic about it.
        if (s.battery in 0..15 && !s.charging && (a == Activity.FAINT || a == Activity.NAP)) score *= 2f
        // Don't do the same thing twice in a row.
        val i = recent.indexOf(a)
        if (i == 0) score *= 0.08f else if (i in 1..4) score *= 0.4f
        return score
    }

    /**
     * Picks what to do next: scores everything, keeps the best six and rolls dice weighted by
     * score squared, so the favorite usually wins but not always.
     */
    fun choose(needs: Needs, p: Personality, s: LifeSignals, recent: List<Activity>, random: Random): Activity {
        val ranked = Activity.entries
            .map { it to score(it, needs, p, s, recent) }
            .filter { it.second > 0f }
            .sortedByDescending { it.second }
            .take(6)
        if (ranked.isEmpty()) return Activity.DAYDREAM
        val weights = ranked.map { it.second * it.second }
        var roll = random.nextFloat() * weights.sum()
        for ((i, w) in weights.withIndex()) {
            roll -= w
            if (roll <= 0f) return ranked[i].first
        }
        return ranked.last().first
    }

    /** Things they say, by personality and occasion. */
    fun line(p: Personality, about: Say, random: Random): String {
        val lines = when (about) {
            Say.WELCOME -> when (p) {
                Personality.HYPE_MAN -> listOf("YOU'RE BACK!!", "Let's GO!", "The legend returns!")
                Personality.ROASTER -> listOf("Oh, you remembered me", "Took you long enough", "Back for more?")
                Personality.ZEN_MONK -> listOf("Welcome back. Breathe in", "Peace returns", "Hello, friend")
                Personality.DRAMA_QUEEN -> listOf("I thought you'd LEFT me", "Finally!!", "I was SO alone")
                Personality.COACH -> listOf("Back in the game!", "Let's crush today", "Ready, champ?")
                Personality.CONSPIRACY -> listOf("Were you followed?", "They were here. Trust me", "Act natural")
                Personality.BUTLER -> listOf("Welcome home", "Your dock is polished", "Good to see you")
                Personality.CHAOS_GREMLIN -> listOf("I didn't break anything", "Nothing happened. Probably", "Hiii")
                Personality.SHY -> listOf("oh. hi", "...welcome back", "hi :)")
                Personality.GRANDPA -> listOf("Back so soon?", "In my day we had no phones", "Hello, kiddo")
            }
            Say.LOW_BATTERY -> when (p) {
                Personality.DRAMA_QUEEN -> listOf("I'm FADING", "Tell my story...", "Goodbye, cruel world")
                Personality.BUTLER -> listOf("Might I suggest a charger?", "The battery, if I may")
                Personality.ROASTER -> listOf("5%? Bold strategy", "Living dangerously, huh")
                else -> listOf("Getting sleepy...", "Charger, please?", "Running on fumes")
            }
            Say.INBOX_ZERO -> when (p) {
                Personality.HYPE_MAN -> listOf("INBOX ZERO!!", "Clean sweep!")
                Personality.ROASTER -> listOf("Wow, productive for once")
                Personality.COACH -> listOf("That's a W!", "Inbox zero, champ!")
                else -> listOf("All clear!", "Nothing waiting. Nice")
            }
            Say.TAP -> when (p) {
                Personality.HYPE_MAN -> listOf("Yeah!", "Again!", "Woo!")
                Personality.ROASTER -> listOf("Hey, hands off", "Rude", "Do you mind?")
                Personality.ZEN_MONK -> listOf("Hm", "Be present", "...")
                Personality.DRAMA_QUEEN -> listOf("Ow!", "How DARE you", "My hair!")
                Personality.COACH -> listOf("Hustle!", "Let's go!", "One more!")
                Personality.CONSPIRACY -> listOf("Who sent you?", "Psst", "Shh")
                Personality.BUTLER -> listOf("Yes?", "At your service", "Indeed")
                Personality.CHAOS_GREMLIN -> listOf("Hehe", "Chaos!", "Boop")
                Personality.SHY -> listOf("eep", "!", "...")
                Personality.GRANDPA -> listOf("Eh?", "Whippersnapper", "Hm?")
            }
            Say.EVOLVED -> listOf("I grew up!", "Look at me now!", "Level up!")
            Say.ADVENTURE -> listOf("I went on an adventure!", "You won't believe where I went", "I brought you something")
        }
        return lines[random.nextInt(lines.size)]
    }
}

enum class Say { WELCOME, LOW_BATTERY, INBOX_ZERO, TAP, EVOLVED, ADVENTURE }

/** Growing up: XP comes from days together, attention, activities and adventures. */
object Growth {
    val stageNames = listOf("Baby", "Kid", "Teen", "Legend")
    private val thresholds = intArrayOf(0, 120, 500, 1500)

    fun stage(xp: Int): Int = thresholds.indexOfLast { xp >= it }.coerceAtLeast(0)

    /** Progress to the next stage, 0..1 (1 at the top). */
    fun progress(xp: Int): Float {
        val s = stage(xp)
        if (s >= thresholds.size - 1) return 1f
        return (xp - thresholds[s]).toFloat() / (thresholds[s + 1] - thresholds[s])
    }

    fun nextAt(xp: Int): Int? = thresholds.getOrNull(stage(xp) + 1)

    /** Days in a row: the same day keeps it, the next day adds one, a gap starts over. */
    fun streak(lastDay: Long, today: Long, streak: Int): Int = when {
        lastDay == today -> streak.coerceAtLeast(1)
        lastDay == today - 1 -> streak + 1
        else -> 1
    }
}

/**
 * The director: keeps rare moments rare. Each day has one featured moment at a time picked
 * from the date, so it's the same all day and different tomorrow; small surprises spend an
 * excitement budget that refills slowly.
 */
object Director {
    fun featured(epochDay: Long): Pair<Moment, Int> {
        val r = Random(epochDay * 7919L + 17L)
        // About one day in sixty is a shiny day.
        val moment = if (r.nextInt(60) == 0) Moment.SHINY_DAY else listOf(Moment.BALLOON, Moment.BUTTERFLY, Moment.PARADE, Moment.UFO, Moment.METEOR)[r.nextInt(5)]
        val hour = 9 + r.nextInt(13)
        return moment to hour
    }

    const val BUDGET_MAX = 3f

    /** Budget refills one surprise every 20 minutes the home screen is open. */
    fun refill(budget: Float, minutes: Float) = (budget + minutes / 20f).coerceAtMost(BUDGET_MAX)
}

enum class Moment(val label: String) {
    BALLOON("A balloon floated by"),
    BUTTERFLY("A butterfly landed on its head"),
    PARADE("A parade!"),
    UFO("Beamed up by a UFO (and dropped back)"),
    METEOR("A meteor shower"),
    SHINY_DAY("Shiny day: rainbow until midnight"),
    WELCOME("Welcomed you back"),
}

/** One adventure, told in the log. */
data class Adventure(val at: Long, val place: String, val deed: String, val souvenir: String, val fit: Fit? = null, val beads: Int = 0) {
    val text: String get() = "Went to $place and $deed. Brought back $souvenir."
}

object Adventures {
    val places = listOf(
        "the Wi-Fi router", "the cloud (the real one)", "the sock drawer", "the recycle bin", "the top of the fridge",
        "the junk drawer", "the moon (briefly)", "a group chat", "the lost-and-found", "the bottom of your bag",
        "the charging cable", "the screenshots folder", "a vending machine", "the airport lounge", "the back of the couch",
        "a rooftop garden", "the arcade", "the library after hours", "a ramen stand", "the beach at sunrise",
        "the server room", "the snooze button", "a thrift store", "the tallest bookshelf",
    )
    val deeds = listOf(
        "made a new friend", "got completely lost", "won a staring contest", "took a nap in a hat",
        "learned a dance", "found a secret door", "raced a pigeon", "ate something questionable",
        "saw the sunrise", "helped a lost cable", "started a band", "got a tiny tattoo (washable)",
        "fixed a wobbly table", "hid from a vacuum", "wrote a poem", "collected three shiny rocks",
    )
    val trinkets = listOf(
        "a shiny bolt", "a pressed flower", "a tiny key", "a sea-glass marble", "a bottle cap", "a lucky penny",
        "a feather", "a paper crane", "a sticker", "a pinecone", "a mini cassette", "a glow stick", "a postcard",
        "a single sock", "a gold star", "a ticket stub", "a smooth pebble", "a button", "a fortune cookie fortune",
        "a broken pixel", "a seashell", "a tiny umbrella", "a chrome bead", "a mystery seed",
    )

    /**
     * Rolls an adventure for time away: under 30 minutes nothing happens; after that the
     * odds rise to 70% after two hours. A souvenir is a fit you don't have yet (one in four),
     * a trinket, or a handful of beads.
     */
    fun roll(seed: Long, awayMinutes: Long, now: Long, owned: Set<Fit>): Adventure? {
        if (awayMinutes < 30) return null
        val r = Random(seed)
        val odds = if (awayMinutes >= 120) 0.7f else 0.35f
        if (r.nextFloat() > odds) return null
        val place = places[r.nextInt(places.size)]
        val deed = deeds[r.nextInt(deeds.size)]
        val missing = Fit.entries.filter { it.beads > 0 && it !in owned }
        return when {
            missing.isNotEmpty() && r.nextInt(4) == 0 -> {
                val fit = missing[r.nextInt(missing.size)]
                Adventure(now, place, deed, "a ${fit.label.lowercase()}", fit = fit)
            }
            r.nextBoolean() -> Adventure(now, place, deed, trinkets[r.nextInt(trinkets.size)])
            else -> {
                val beads = 5 + r.nextInt(16)
                Adventure(now, place, deed, "$beads chrome beads", beads = beads)
            }
        }
    }
}
