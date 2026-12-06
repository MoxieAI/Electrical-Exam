package com.aether.launcher.ui.buddy

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.aether.launcher.data.Activity
import com.aether.launcher.data.AppHours
import com.aether.launcher.data.Adventures
import com.aether.launcher.data.Brain
import com.aether.launcher.data.BuddyJournal
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.Director
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Growth
import com.aether.launcher.data.JournalStore
import com.aether.launcher.data.LifeSignals
import com.aether.launcher.data.Moment
import com.aether.launcher.data.Need
import com.aether.launcher.data.Personality
import com.aether.launcher.data.Say
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.radialBrush
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Places a buddy can climb onto: the clock and the rows of icons register themselves here,
 * and buddies with free roam jump up, sit, do their thing and hop back down. If a platform
 * slides away (you swipe to another page), whoever was standing on it falls to the dock.
 */
@Stable
class BuddyPlatforms {
    internal val coords = mutableMapOf<String, LayoutCoordinates>()
}

val LocalPlatforms = staticCompositionLocalOf<BuddyPlatforms?> { null }

/** Marks this element as something buddies can stand on. */
@Composable
fun Modifier.buddyPlatform(key: String): Modifier {
    val platforms = LocalPlatforms.current ?: return this
    DisposableEffect(platforms, key) { onDispose { platforms.coords.remove(key) } }
    return this.onPlaced { platforms.coords[key] = it }
}

/** Something the screen should show or play because of the buddies. */
sealed interface LifeEvent {
    data class Banner(val text: String) : LifeEvent
    data class Evolved(val name: String, val stage: Int) : LifeEvent
    data object Confetti : LifeEvent
    data class Voice(val index: Int, val excited: Boolean) : LifeEvent
}

/** A rare moment playing out right now, started at anim time [start]. */
internal class ActiveMoment(val kind: Moment, val start: Float, val x: Float)

/**
 * The buddies' shared life: their journal (needs, growth, beads, fits, log, memory), the
 * three crew slots on screen, the director's budget, and the decisions. The screen calls
 * [resumed] and [paused] around each visit; each buddy asks [decide] when it's free.
 */
@Stable
class BuddyLife internal constructor(
    private val save: (BuddyJournal) -> Unit,
    initial: BuddyJournal,
    private val hours: MutableMap<String, IntArray>,
    private val recordHour: (String, Int) -> Unit,
) {
    var journal by mutableStateOf(initial)
        private set
    val states: List<BuddyState> = List(3) { BuddyState() }
    var personality: Personality = Personality.HYPE_MAN
    var enabled: Boolean = true
    var signals: LifeSignals = LifeSignals()
    var quiet: Boolean = false
    var names: List<String> = listOf("Drip")
    internal var budget = 1f
    internal var moment by mutableStateOf<ActiveMoment?>(null)
    var houseOpen by mutableStateOf(false)
    /** How long you were away last time, in minutes (Shroom grows with it). */
    var awayMinutes by mutableIntStateOf(0)
        private set
    internal var houseFor = 0
    private val _events = MutableSharedFlow<LifeEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<LifeEvent> = _events
    private val recent = ArrayDeque<Activity>()
    private val random = Random(System.nanoTime())
    private var dirtyFor = 0f
    private var lastTick = 0L

    val shinyToday: Boolean get() = Director.featured(today()).first == Moment.SHINY_DAY

    /** Whatever any buddy is doing, for the house panel. */
    fun doing(index: Int): String {
        val s = states.getOrNull(index) ?: return ""
        return s.activity?.label ?: when (s.mode) {
            Mode.HOP, Mode.MELT -> "Wandering"
            Mode.AIR -> "Flying (sort of)"
            Mode.HELD -> "Being held"
            Mode.IDLE -> if (s.napping) "Napping" else "Hanging out"
        }
    }

    /** The app you usually open around now, if you have a habit and it isn't on the dock. */
    fun habit(hour: Int, dock: Set<String>): String? = AppHours.habit(hours, hour, dock)

    private fun update(j: BuddyJournal) {
        val before = journal.stage
        journal = j
        dirtyFor = 0.1f
        if (j.stage > before) {
            _events.tryEmit(LifeEvent.Evolved(names.firstOrNull() ?: "Your buddy", j.stage))
            states[0].say = Brain.line(personality, Say.EVOLVED, random)
            states[0].sayLeft = 3.5f
            states[0].cheerPending = true
        }
    }

    // --- Called by the screen ---

    /** Back on the home screen: count the streak, roll an adventure, say hi. */
    fun resumed(now: Long, species: BuddySpecies) {
        val day = today()
        var j = journal
        val newDay = j.lastDay != day
        if (newDay) {
            val streak = Growth.streak(j.lastDay, day, j.streak)
            j = j.copy(streak = streak, bestStreak = maxOf(streak, j.bestStreak), lastDay = day, xp = j.xp + 10, beads = j.beads + 5)
            if (streak > 1) j = j.remember(now, "Day $streak in a row together")
        }
        if (species !in j.cards) j = j.copy(cards = j.cards + (species to now))
        val away = if (j.lastSeen > 0L) (now - j.lastSeen) / 60_000L else 0L
        awayMinutes = away.coerceIn(0L, 600L).toInt()
        if (away > 0) j = j.copy(needs = j.needs.drain(away.coerceAtMost(12 * 60).toFloat(), signals.night, signals.unread, signals.charging))
        val adventure = if (enabled && signals.freedom == com.aether.launcher.data.Freedom.FREE_ROAM) Adventures.roll(now xor 0x5DEECE66DL, away, now, j.owned) else null
        if (adventure != null) {
            j = j.withLog(adventure).copy(xp = j.xp + 15, beads = j.beads + adventure.beads, needs = j.needs.plus(Need.CURIOSITY, 0.5f).plus(Need.FUN, 0.3f))
            adventure.fit?.let { j = j.copy(owned = j.owned + it) }
            if (adventure.fit == null && adventure.beads == 0) j = j.copy(trinkets = (listOf(adventure.souvenir) + j.trinkets).take(60))
            j = j.remember(now, "Back from ${adventure.place}")
        }
        j = j.copy(lastSeen = now)
        update(j)
        if (!enabled) return
        val s = states[0]
        when {
            adventure != null -> {
                s.say = Brain.line(personality, Say.ADVENTURE, random)
                s.sayLeft = 4f
                s.backpack = 6f
                _events.tryEmit(LifeEvent.Banner("${names.firstOrNull() ?: "Buddy"} ${adventure.text.replaceFirstChar { it.lowercase() }}"))
            }
            away >= 120 && !quiet -> {
                s.say = Brain.line(personality, Say.WELCOME, random)
                s.sayLeft = 3.5f
                s.cheerPending = true
            }
        }
        if (newDay && shinyToday) _events.tryEmit(LifeEvent.Banner("Shiny day! Rainbow until midnight"))
    }

    fun paused(now: Long) {
        journal = journal.copy(lastSeen = now)
        save(journal)
        dirtyFor = 0f
    }

    /** Every frame while the home screen shows. */
    internal fun tick(dt: Float, t: Float, now: Long) {
        if (!enabled) return
        // Needs drain in real time; a full save at most every half minute.
        if (now - lastTick > 5_000L) {
            val minutes = if (lastTick == 0L) 0f else (now - lastTick) / 60_000f
            lastTick = now
            journal = journal.copy(needs = journal.needs.drain(minutes, signals.night, signals.unread, signals.charging))
            budget = Director.refill(budget, minutes)
            if (dirtyFor > 0f) dirtyFor = 30f
        }
        if (dirtyFor > 0f) {
            dirtyFor -= dt
            if (dirtyFor <= 0f) save(journal)
        }
        // The featured moment of the day, once, in its hour.
        val day = today()
        val (featured, hour) = Director.featured(day)
        if (moment == null && !quiet && journal.featuredDay != day && signals.hour == hour && featured != Moment.SHINY_DAY) {
            start(featured, t)
            update(journal.copy(featuredDay = day).remember(now, featured.label))
        }
        moment?.let { m -> if (t - m.start > momentLength(m.kind)) moment = null }
        for (s in states) {
            if (s.sayLeft > 0f) s.sayLeft -= dt
            if (s.backpack > 0f) s.backpack -= dt
        }
    }

    internal fun start(kind: Moment, t: Float) {
        val s = states[0]
        moment = ActiveMoment(kind, t, if (s.x.isNaN()) 0f else s.x)
        when (kind) {
            Moment.PARADE -> {
                for (b in states) if (!b.x.isNaN()) b.forced = Activity.PARADE
                _events.tryEmit(LifeEvent.Confetti)
            }
            Moment.METEOR -> for (b in states) if (!b.x.isNaN()) b.forced = Activity.STARGAZE
            Moment.BALLOON -> s.cheerPending = true
            else -> Unit
        }
    }

    /** Chooses what buddy [index] does next. */
    internal fun decide(index: Int, onPlatform: Boolean, partnerFree: Boolean): Activity {
        val s = states[index]
        s.forced?.let {
            s.forced = null
            return it
        }
        // A small surprise, if the director has budget for one.
        if (index == 0 && moment == null && !quiet && budget >= 1f && random.nextFloat() < 0.04f) {
            budget -= 1f
            start(if (random.nextBoolean()) Moment.BUTTERFLY else Moment.BALLOON, s.clock)
        }
        val sig = signals.copy(crewmates = if (partnerFree) signals.crewmates else 0, canClimb = signals.canClimb && !onPlatform)
        val a = Brain.choose(journal.needs, if (index == 0) personality else crewPersonality(index), sig, recent.toList(), random)
        recent.addFirst(a)
        while (recent.size > 8) recent.removeLast()
        return a
    }

    private fun crewPersonality(index: Int) = Personality.entries[(personality.ordinal + index * 3) % Personality.entries.size]

    /** An activity ran its course: it fills its need, costs its effort and earns a little XP. */
    internal fun finished(a: Activity) {
        var n = journal.needs.plus(a.fills, a.amount).plus(Need.ENERGY, -a.effort)
        if (a.pair) n = n.plus(Need.SOCIAL, 0.15f)
        update(journal.copy(needs = n, xp = journal.xp + 2))
    }

    internal fun tapped(index: Int) {
        val day = today()
        val j = journal
        val tapXp = if (j.tapDay == day) j.tapXp else 0
        val gain = if (tapXp < 25) 1 else 0
        update(j.copy(needs = j.needs.plus(Need.SOCIAL, 0.04f).plus(Need.FUN, 0.02f), xp = j.xp + gain, tapXp = tapXp + gain, tapDay = day))
        if (!quiet) _events.tryEmit(LifeEvent.Voice(index, excited = true))
        val s = states[index]
        if (random.nextFloat() < 0.3f) {
            s.say = Brain.line(if (index == 0) personality else crewPersonality(index), Say.TAP, random)
            s.sayLeft = 1.8f
        }
    }

    /** You told it to do something: a little fun and attention, and a happy chirp. */
    internal fun commanded(index: Int) {
        update(journal.copy(needs = journal.needs.plus(Need.FUN, 0.05f).plus(Need.SOCIAL, 0.03f)))
        if (!quiet) _events.tryEmit(LifeEvent.Voice(index, excited = true))
    }

    /** From the house panel: tell the main buddy what to do. */
    internal fun tell(order: Order) {
        states[0].command(order)
        commanded(0)
    }

    /** A few strokes of petting: a lot of social, a little fun, the same daily XP cap as taps. */
    internal fun petted(index: Int) {
        val day = today()
        val j = journal
        val tapXp = if (j.tapDay == day) j.tapXp else 0
        val gain = if (tapXp < 25) 1 else 0
        update(j.copy(needs = j.needs.plus(Need.SOCIAL, 0.06f).plus(Need.FUN, 0.01f), xp = j.xp + gain, tapXp = tapXp + gain, tapDay = day))
        if (!quiet) _events.tryEmit(LifeEvent.Voice(index, excited = false))
    }

    fun appOpened(key: String, label: String, hour: Int) {
        recordHour(key, hour)
        val now = System.currentTimeMillis()
        val last = journal.memory.firstOrNull()
        if (last == null || !last.second.endsWith(label) || now - last.first > 30 * 60_000L) update(journal.remember(now, "You opened $label"))
    }

    /** Says something out loud (well, in a bubble) from the main buddy. */
    fun say(text: String, seconds: Float = 3f) {
        states[0].say = text
        states[0].sayLeft = seconds
    }

    // --- The house panel's buttons ---

    fun feed(): String? {
        if (journal.beads < 2) return "Feeding costs 2 beads"
        update(journal.copy(beads = journal.beads - 2, needs = journal.needs.plus(Need.SNACK, 0.4f)))
        states[0].forced = Activity.SNACK
        states[0].idleLeft = 0f
        return null
    }

    fun play() {
        update(journal.copy(needs = journal.needs.plus(Need.FUN, 0.2f).plus(Need.SOCIAL, 0.1f), xp = journal.xp + 1))
        states[0].forced = listOf(Activity.JUGGLE, Activity.KICKUPS, Activity.BUBBLES, Activity.MAGIC)[random.nextInt(4)]
        states[0].idleLeft = 0f
    }

    fun tuckIn() {
        states[0].forced = Activity.NAP
        states[0].idleLeft = 0f
    }

    fun tidy() {
        update(journal.copy(needs = journal.needs.plus(Need.TIDY, 0.3f)))
        states[0].forced = Activity.SWEEP
        states[0].idleLeft = 0f
    }

    fun buy(fit: Fit): String? {
        if (fit in journal.owned) return null
        if (journal.beads < fit.beads) return "${fit.label} costs ${fit.beads} beads. You have ${journal.beads}"
        update(journal.copy(beads = journal.beads - fit.beads, owned = journal.owned + fit, worn = fit).remember(System.currentTimeMillis(), "Got a ${fit.label.lowercase()}"))
        return null
    }

    fun wear(fit: Fit?) = update(journal.copy(worn = fit))

    fun addBeads(n: Int, why: String) = update(journal.copy(beads = journal.beads + n).remember(System.currentTimeMillis(), why))

    fun giveFit(fit: Fit, code: String, from: String): Boolean {
        if (code in journal.redeemed) return false
        update(journal.copy(owned = journal.owned + fit, redeemed = journal.redeemed + code).remember(System.currentTimeMillis(), "$from sent a ${fit.label.lowercase()}"))
        return true
    }

    /** Takes a fit and/or beads out of the closet for a gift code. Returns a problem, or null. */
    fun packGift(fit: Fit?, beads: Int): String? {
        if (fit == null && beads <= 0) return "Pick a fit or some beads to send"
        if (fit != null && fit !in journal.owned) return "You don't have a ${fit.label.lowercase()} to give"
        if (beads > journal.beads) return "You have ${journal.beads} beads"
        val worn = if (journal.worn == fit) null else journal.worn
        val what = listOfNotNull(fit?.label?.lowercase()?.let { "a $it" }, if (beads > 0) "$beads beads" else null).joinToString(" and ")
        update(
            journal.copy(owned = if (fit != null) journal.owned - fit else journal.owned, worn = worn, beads = journal.beads - beads)
                .remember(System.currentTimeMillis(), "Wrapped up $what as a gift"),
        )
        return null
    }

    /** Opens a gift code. Returns what to say. */
    fun openGift(g: com.aether.launcher.data.Social.Gift, code: String): String {
        if (code in journal.redeemed) return "This gift was already opened on this phone"
        val now = System.currentTimeMillis()
        update(
            journal.copy(
                owned = if (g.fit != null) journal.owned + g.fit else journal.owned,
                beads = journal.beads + g.beads,
                redeemed = journal.redeemed + code,
            ).remember(now, "A friend sent ${g.label}"),
        )
        return "A friend sent ${g.label}!"
    }

    fun hostVisitor(v: com.aether.launcher.data.Visitor) =
        update(journal.copy(visitor = v, cards = if (v.species in journal.cards) journal.cards else journal.cards + (v.species to System.currentTimeMillis())).remember(System.currentTimeMillis(), "${v.name} came to visit"))

    fun endVisit() = update(journal.copy(visitor = null))

    companion object {
        fun today(): Long {
            val c = Calendar.getInstance()
            return (c.timeInMillis + c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)) / 86_400_000L
        }

        fun momentLength(m: Moment): Float = when (m) {
            Moment.BALLOON -> 11f
            Moment.BUTTERFLY -> 14f
            Moment.PARADE -> 10f
            Moment.UFO -> 9f
            Moment.METEOR -> 8f
            else -> 0f
        }
    }
}

@Composable
fun rememberBuddyLife(): BuddyLife {
    val context = LocalContext.current.applicationContext
    return remember {
        val hours = AppHours.load(context).toMutableMap()
        BuddyLife(
            save = { JournalStore.save(context, it) },
            initial = JournalStore.load(context),
            hours = hours,
            recordHour = { key, hour -> AppHours.record(context, hours, key, hour) },
        )
    }
}

/** A life with nothing saved, for previews and tests. */
fun previewLife(journal: BuddyJournal = BuddyJournal()): BuddyLife = BuddyLife({}, journal, mutableMapOf(), { _, _ -> })

/**
 * Runs the life clock and draws the rare moments (a balloon, a butterfly, a UFO, meteors) in
 * the buddies' layer.
 */
@Composable
fun BuddyMoments(life: BuddyLife, modifier: Modifier = Modifier) {
    val time = LocalAnimTime.current
    val density = LocalDensity.current
    LaunchedEffect(life) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                life.tick(dt, time.value, System.currentTimeMillis())
                life.moment?.let { m -> steer(life, m, time.value - m.start, dt, density.density) }
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        val m = life.moment ?: return@Canvas
        drawMoment(m, t - m.start, life.states[0], t)
    }
}

/** Moments that move the buddy: the UFO lifts it, the balloon makes it jump. */
private fun steer(life: BuddyLife, m: ActiveMoment, mt: Float, dt: Float, d: Float) {
    val s = life.states[0]
    if (s.x.isNaN()) return
    when (m.kind) {
        Moment.UFO -> when {
            mt in 3f..6f -> {
                s.mode = Mode.HELD
                s.activity = null
                s.y -= 26f * d * dt
                s.facing = if (sin(mt * 6f) > 0f) 1f else -1f
                s.happy = 1f
            }
            mt > 6f && s.mode == Mode.HELD && !s.grabbed -> {
                s.mode = Mode.AIR
                s.vy = 0f
                s.say = "?!"
                s.sayLeft = 2f
            }
        }
        Moment.BUTTERFLY -> if (mt in 4f..10f) {
            s.lookAt = Offset(s.x, s.y - 80f * d)
            s.lookFor = 0.3f
        }
        else -> Unit
    }
}

private fun DrawScope.drawMoment(m: ActiveMoment, mt: Float, s: BuddyState, t: Float) {
    val d = density
    val w = size.width
    when (m.kind) {
        Moment.BALLOON -> {
            val baseY = if (s.x.isNaN()) size.height * 0.8f else s.ground
            val x = m.x + 70f * d + sin(mt * 1.3f) * 18f * d
            val y = baseY - 40f * d - mt * (baseY / 9f)
            val r = 15f * d
            drawLine(Color.White.copy(alpha = 0.7f), Offset(x, y + r * 1.15f), Offset(x + sin(mt * 2f) * 6f * d, y + r * 3.6f), strokeWidth = 1f * d)
            drawOval(radialBrush(listOf(Color(0xFFFF8A9A), Color(0xFFE5243B)), center = Offset(x - r * 0.3f, y - r * 0.4f), radius = r * 1.4f), topLeft = Offset(x - r, y - r * 1.15f), size = Size(r * 2f, r * 2.3f))
            drawOval(Color.White.copy(alpha = 0.5f), topLeft = Offset(x - r * 0.55f, y - r * 0.8f), size = Size(r * 0.4f, r * 0.6f))
            val knot = Path().apply { moveTo(x - 3f * d, y + r * 1.25f); lineTo(x + 3f * d, y + r * 1.25f); lineTo(x, y + r * 1.1f); close() }
            drawPath(knot, Color(0xFFE5243B))
        }
        Moment.BUTTERFLY -> {
            val home = if (s.x.isNaN()) Offset(w / 2f, size.height * 0.8f) else Offset(s.x, s.y - 40f * d)
            val pos = when {
                mt < 4f -> {
                    val q = mt / 4f
                    Offset(-20f * d + (home.x + 20f * d) * q, home.y - 120f * d * (1f - q) + sin(mt * 5f) * 16f * d)
                }
                mt < 10f -> home
                else -> {
                    val q = (mt - 10f) / 4f
                    Offset(home.x + q * (w - home.x + 40f * d), home.y - q * 160f * d + sin(mt * 5f) * 12f * d)
                }
            }
            val flap = if (mt in 4f..10f) 0.35f + 0.25f * abs(sin(mt * 3f)) else abs(sin(mt * 18f))
            drawButterfly(pos, 9f * d, flap)
        }
        Moment.UFO -> {
            val target = if (s.x.isNaN()) Offset(w / 2f, size.height * 0.8f) else Offset(m.x, s.ground - 150f * d)
            val y = when {
                mt < 2.5f -> -60f * d + (target.y + 60f * d) * (mt / 2.5f)
                mt < 7f -> target.y + sin(mt * 3f) * 3f * d
                else -> target.y - (mt - 7f) / 2f * (target.y + 80f * d)
            }
            val x = target.x + if (mt > 7f) (mt - 7f) * 120f * d else 0f
            if (mt in 2.8f..6.4f) {
                val beam = Path().apply {
                    moveTo(x - 12f * d, y + 8f * d)
                    lineTo(x + 12f * d, y + 8f * d)
                    lineTo(x + 34f * d, s.ground)
                    lineTo(x - 34f * d, s.ground)
                    close()
                }
                drawPath(beam, Brush.verticalGradient(listOf(Color(0xAA9CFFB0), Color(0x109CFFB0)), startY = y, endY = s.ground))
            }
            drawOval(Color(0xFF9CFFE0).copy(alpha = 0.7f), topLeft = Offset(x - 12f * d, y - 16f * d), size = Size(24f * d, 18f * d))
            drawOval(Brush.verticalGradient(listOf(Color(0xFFE8EDF5), Color(0xFF6C7686)), startY = y - 6f * d, endY = y + 8f * d), topLeft = Offset(x - 30f * d, y - 6f * d), size = Size(60f * d, 14f * d))
            for (i in 0 until 5) {
                val on = ((t * 6f).toInt() + i) % 2 == 0
                drawCircle(if (on) Color(0xFFFFE066) else Color(0xFFFF6B6B), radius = 2f * d, center = Offset(x - 20f * d + i * 10f * d, y + 2f * d))
            }
        }
        Moment.METEOR -> for (i in 0 until 7) {
            val q = (mt * 0.55f + i * 0.37f) % 1f
            val sx = w * (1.1f - ((i * 0.29f) % 1f) * 0.5f) - q * w * 0.8f
            val sy = size.height * (0.05f + (i * 0.13f) % 0.35f) + q * size.height * 0.25f
            val tail = Offset(sx + 60f * d, sy - 18f * d)
            drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), start = Offset(sx, sy), end = tail), Offset(sx, sy), tail, strokeWidth = 2.2f * d)
            drawCircle(Color.White, radius = 2f * d, center = Offset(sx, sy), alpha = 1f - q * 0.5f)
        }
        else -> Unit
    }
}

private fun DrawScope.drawButterfly(at: Offset, s: Float, open: Float) {
    val c1 = Color(0xFF7DF9FF)
    val c2 = Color(0xFFFF8AF3)
    for (side in listOf(-1f, 1f)) {
        val wx = side * s * (0.3f + open)
        drawOval(radialBrush(listOf(c2, c1), center = Offset(at.x + wx, at.y - s * 0.4f), radius = s), topLeft = Offset(at.x + wx - s * 0.55f * open - s * 0.2f, at.y - s * 1.1f), size = Size(s * (1.1f * open + 0.4f), s * 1.1f))
        drawOval(c1, topLeft = Offset(at.x + side * s * 0.5f * open - s * 0.25f, at.y), size = Size(s * (0.7f * open + 0.3f), s * 0.7f))
    }
    drawRoundRect(Color(0xFF2B2E35), topLeft = Offset(at.x - s * 0.12f, at.y - s * 0.9f), size = Size(s * 0.24f, s * 1.6f), cornerRadius = CornerRadius(s * 0.12f))
}

private val speechPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(30, 32, 40)
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

/** A speech bubble above the buddy, popping in and fading out. */
internal fun DrawScope.drawSpeech(text: String, tip: Offset, left: Float) {
    val d = density
    val a = (left / 0.3f).coerceIn(0f, 1f)
    speechPaint.textSize = 11f * d
    speechPaint.alpha = (255 * a).toInt()
    val tw = speechPaint.measureText(text)
    val bw = tw + 14f * d
    val bh = 20f * d
    val x = tip.x.coerceIn(bw / 2f + 4f * d, (size.width - bw / 2f - 4f * d).coerceAtLeast(bw / 2f + 4f * d))
    val top = tip.y - bh - 7f * d
    drawRoundRect(Color.White.copy(alpha = 0.94f * a), topLeft = Offset(x - bw / 2f, top), size = Size(bw, bh), cornerRadius = CornerRadius(10f * d))
    val tail = Path().apply {
        moveTo(tip.x - 5f * d, top + bh - 1f)
        lineTo(tip.x + 5f * d, top + bh - 1f)
        lineTo(tip.x, top + bh + 6f * d)
        close()
    }
    drawPath(tail, Color.White.copy(alpha = 0.94f * a))
    drawContext.canvas.nativeCanvas.drawText(text, x, top + bh / 2f + 4f * d, speechPaint)
}

/** A little backpack worn home from an adventure. */
internal fun DrawScope.drawBackpack(c: Offset, r: Float, facing: Float) {
    val x = c.x - facing * r * 0.95f
    drawRoundRect(Color(0xFFE0703A), topLeft = Offset(x - r * 0.4f, c.y - r * 0.5f), size = Size(r * 0.8f, r * 0.95f), cornerRadius = CornerRadius(r * 0.2f))
    drawRoundRect(Color(0xFFB3522A), topLeft = Offset(x - r * 0.32f, c.y - r * 0.05f), size = Size(r * 0.64f, r * 0.35f), cornerRadius = CornerRadius(r * 0.1f))
    drawLine(Color(0xFF6B3A1E), Offset(x - r * 0.2f, c.y - r * 0.5f), Offset(x + facing * r * 0.5f, c.y - r * 0.2f), strokeWidth = r * 0.1f)
}
