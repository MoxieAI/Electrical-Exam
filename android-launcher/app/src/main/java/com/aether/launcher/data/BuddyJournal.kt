package com.aether.launcher.data

import android.content.Context
import androidx.core.content.edit

/**
 * Everything the buddies remember between launches: needs, growth, beads, fits, the
 * adventure log, what they've noticed about your day, and the cards you've collected.
 * It lives on the phone only, in its own preferences file.
 */
data class BuddyJournal(
    val needs: Needs = Needs(),
    val xp: Int = 0,
    val beads: Int = 20,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Epoch day the home screen was last opened. */
    val lastDay: Long = 0L,
    /** When the home screen was last on screen (wall-clock millis). */
    val lastSeen: Long = 0L,
    val owned: Set<Fit> = emptySet(),
    val worn: Fit? = null,
    val log: List<Adventure> = emptyList(),
    /** Recent things that happened, newest first, with when. */
    val memory: List<Pair<Long, String>> = emptyList(),
    /** Every buddy you've had, and when you met. */
    val cards: Map<BuddySpecies, Long> = emptyMap(),
    val trinkets: List<String> = emptyList(),
    /** Epoch day the featured moment last happened. */
    val featuredDay: Long = 0L,
    /** XP earned from taps today (capped so spam-tapping doesn't level up). */
    val tapXp: Int = 0,
    val tapDay: Long = 0L,
    /** Gift codes already opened on this phone. */
    val redeemed: Set<String> = emptySet(),
    /** A visiting buddy from someone else's code, and when it goes home. */
    val visitor: Visitor? = null,
) {
    val stage: Int get() = Growth.stage(xp)

    fun remember(now: Long, what: String) = copy(memory = (listOf(now to what) + memory).take(MEMORY))

    fun withLog(a: Adventure) = copy(log = (listOf(a) + log).take(LOG))

    companion object {
        const val MEMORY = 20
        const val LOG = 40
    }
}

/** A buddy staying over from someone else's visit code. */
data class Visitor(val species: BuddySpecies, val art: BuddyArt, val personality: Personality, val name: String, val until: Long)

object JournalStore {
    private const val FILE = "buddy_journal"

    fun load(context: Context): BuddyJournal = decode(context.getSharedPreferences(FILE, Context.MODE_PRIVATE).all.mapValues { it.value?.toString().orEmpty() })

    fun save(context: Context, j: BuddyJournal) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            clear()
            encode(j).forEach { (k, v) -> putString(k, v) }
        }
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')

    fun encode(j: BuddyJournal): Map<String, String> = buildMap {
        put("needs", j.needs.encode())
        put("xp", j.xp.toString())
        put("beads", j.beads.toString())
        put("streak", j.streak.toString())
        put("best", j.bestStreak.toString())
        put("lastDay", j.lastDay.toString())
        put("lastSeen", j.lastSeen.toString())
        put("owned", j.owned.joinToString(",") { it.name })
        put("worn", j.worn?.name.orEmpty())
        put("log", j.log.joinToString("\n") { listOf(it.at, clean(it.place), clean(it.deed), clean(it.souvenir), it.fit?.name.orEmpty(), it.beads).joinToString("\t") })
        put("memory", j.memory.joinToString("\n") { "${it.first}\t${clean(it.second)}" })
        put("cards", j.cards.entries.joinToString(",") { "${it.key.name}:${it.value}" })
        put("trinkets", j.trinkets.joinToString("\n") { clean(it) })
        put("featuredDay", j.featuredDay.toString())
        put("tapXp", j.tapXp.toString())
        put("tapDay", j.tapDay.toString())
        put("redeemed", j.redeemed.joinToString(","))
        j.visitor?.let { v -> put("visitor", listOf(v.species.name, v.art.name, v.personality.name, clean(v.name), v.until).joinToString("\t")) }
    }

    fun decode(m: Map<String, String>): BuddyJournal {
        val d = BuddyJournal()
        if (m.isEmpty()) return d
        fun long(k: String, def: Long) = m[k]?.toLongOrNull() ?: def
        fun int(k: String, def: Int) = m[k]?.toIntOrNull() ?: def
        fun lines(k: String) = m[k].orEmpty().split('\n').filter { it.isNotBlank() }
        return BuddyJournal(
            needs = Needs.decode(m["needs"]),
            xp = int("xp", d.xp),
            beads = int("beads", d.beads),
            streak = int("streak", d.streak),
            bestStreak = int("best", d.bestStreak),
            lastDay = long("lastDay", 0L),
            lastSeen = long("lastSeen", 0L),
            owned = m["owned"].orEmpty().split(',').mapNotNull { n -> Fit.entries.firstOrNull { it.name == n } }.toSet(),
            worn = Fit.entries.firstOrNull { it.name == m["worn"] },
            log = lines("log").mapNotNull { line ->
                val f = line.split('\t')
                if (f.size < 6) null else Adventure(f[0].toLongOrNull() ?: 0L, f[1], f[2], f[3], Fit.entries.firstOrNull { it.name == f[4] }, f[5].toIntOrNull() ?: 0)
            },
            memory = lines("memory").mapNotNull { line ->
                val i = line.indexOf('\t')
                if (i <= 0) null else (line.substring(0, i).toLongOrNull() ?: 0L) to line.substring(i + 1)
            },
            cards = m["cards"].orEmpty().split(',').mapNotNull { e ->
                val i = e.indexOf(':')
                if (i <= 0) return@mapNotNull null
                val sp = BuddySpecies.entries.firstOrNull { it.name == e.substring(0, i) } ?: return@mapNotNull null
                sp to (e.substring(i + 1).toLongOrNull() ?: 0L)
            }.toMap(),
            trinkets = lines("trinkets"),
            featuredDay = long("featuredDay", 0L),
            tapXp = int("tapXp", 0),
            tapDay = long("tapDay", 0L),
            redeemed = m["redeemed"].orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
            visitor = m["visitor"]?.split('\t')?.takeIf { it.size >= 5 }?.let { f ->
                val sp = BuddySpecies.entries.firstOrNull { it.name == f[0] } ?: return@let null
                Visitor(
                    sp,
                    BuddyArt.entries.firstOrNull { it.name == f[1] } ?: BuddyArt.CHROME,
                    Personality.entries.firstOrNull { it.name == f[2] } ?: Personality.HYPE_MAN,
                    f[3],
                    f[4].toLongOrNull() ?: 0L,
                )
            },
        )
    }
}

/**
 * When you open which apps, by hour, kept on the phone. The buddies use it to notice
 * habits ("you open Music around now") and suggest a dock swap.
 */
object AppHours {
    private const val FILE = "app_hours"
    private const val KEEP = 40

    fun load(context: Context): Map<String, IntArray> =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).all.mapNotNull { (k, v) ->
            val counts = v?.toString()?.split(',')?.mapNotNull { it.toIntOrNull() }
            if (counts == null || counts.size != 24) null else k to counts.toIntArray()
        }.toMap()

    fun record(context: Context, hours: MutableMap<String, IntArray>, key: String, hour: Int) {
        val row = hours.getOrPut(key) { IntArray(24) }
        row[hour.coerceIn(0, 23)]++
        // Keep the busiest apps only, so the file stays small.
        if (hours.size > KEEP) {
            hours.entries.minByOrNull { it.value.sum() }?.key?.let { hours.remove(it) }
        }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            clear()
            hours.forEach { (k, v) -> putString(k, v.joinToString(",")) }
        }
    }

    /** The app you open most around [hour] (counting the hours either side), if it's a habit. */
    fun habit(hours: Map<String, IntArray>, hour: Int, exclude: Set<String>): String? =
        hours.entries
            .filter { it.key !in exclude }
            .map { (k, v) -> k to (v[(hour + 23) % 24] + 2 * v[hour] + v[(hour + 1) % 24]) }
            .filter { it.second >= 6 }
            .maxByOrNull { it.second }
            ?.first
}
