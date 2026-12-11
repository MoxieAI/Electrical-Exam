package com.aether.launcher.system

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.os.Build
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.aether.launcher.data.Prefs
import com.aether.launcher.data.Vip
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Words in a new message that set off a reaction on the home screen. */
enum class Keyword(val label: String, val words: List<String>) {
    LOVE("Love", listOf("love", "love you", "luv", "<3", "\u2764", "miss you", "xoxo")),
    PARTY("Party", listOf("congrats", "congratulations", "happy birthday", "hbd", "\uD83C\uDF89", "we did it")),
    LAUGH("Laugh", listOf("lol", "lmao", "haha", "hahaha", "rofl", "\uD83D\uDE02", "\uD83E\uDD23")),
    URGENT("Urgent", listOf("urgent", "asap", "emergency", "call me", "911")),
    MONEY("Money", listOf("paid you", "sent you", "payment", "deposit", "payday")),
    NIGHT("Goodnight", listOf("goodnight", "good night", "gn", "sweet dreams", "sleep well")),
    FIRE("Hype", listOf("\uD83D\uDD25", "fire", "lit", "lets go", "let's go", "hype")),
    ;

    companion object {
        /** The first keyword in [text], matching whole words only ("lit" won't match "split"). */
        fun find(text: String): Keyword? {
            val lower = text.lowercase()
            return entries.firstOrNull { k ->
                k.words.any { w ->
                    val word = w
                    if (word.first().isLetterOrDigit()) {
                        Regex("(^|[^\\p{L}\\p{N}])" + Regex.escape(word) + "($|[^\\p{L}\\p{N}])").containsMatchIn(lower)
                    } else {
                        word in lower
                    }
                }
            }
        }
    }
}

/**
 * What a new notification should set off: a VIP's signature, a keyword effect, or just the
 * kind of app it came from. Holds no message text.
 */
data class NotificationReaction(val packageName: String, val vip: Vip?, val keyword: Keyword?)

/**
 * How many notifications each app has waiting, for drip badges and the notification weather,
 * and a stream of reactions to new ones. Counts keep only package names. For reactions the
 * title and text of a new notification are matched in memory against your VIP names and a
 * short keyword list, then dropped: nothing from a message is stored or sent anywhere.
 */
object NotificationCounts {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    private val _reactions = MutableSharedFlow<NotificationReaction>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val reactions: SharedFlow<NotificationReaction> = _reactions.asSharedFlow()

    internal fun react(reaction: NotificationReaction) {
        _reactions.tryEmit(reaction)
    }

    internal fun publish(active: Array<StatusBarNotification>?) {
        _counts.value = active.orEmpty()
            .filter { runCatching { it.isClearable && !it.isOngoing && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }.getOrDefault(false) }
            .groupingBy { it.packageName }
            .eachCount()
    }

    internal fun clear() {
        _counts.value = emptyMap()
    }

    /** Sets the counts directly, for previews and tests. */
    internal fun show(counts: Map<String, Int>) {
        _counts.value = counts
    }

    fun hasAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    /** Opens the system screen where the user lets Aether see notification counts. */
    fun openAccessSettings(context: Context) {
        // Android 11+ can open Aether's own switch directly; older versions (or a phone without
        // that screen) get the list of apps with notification access.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val component = ComponentName(context, NotificationListener::class.java).flattenToString()
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(detail) }.isSuccess) return
        }
        val list = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(list) }
    }
}

/** One notification as Aether's notification center shows it. Held in memory only, never stored or sent. */
data class NotificationCard(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val time: Long,
    val clearable: Boolean,
    val autoCancel: Boolean,
    val intent: PendingIntent?,
)

/**
 * The live list behind Aether's own notification center. While notification access is on,
 * the listener keeps it in step with the system shade. Cards live in memory: closing the app
 * forgets them, and nothing is written to disk or sent anywhere.
 */
object NotificationCenter {
    private val _cards = MutableStateFlow<List<NotificationCard>>(emptyList())
    val cards: StateFlow<List<NotificationCard>> = _cards.asStateFlow()

    @Volatile
    internal var listener: java.lang.ref.WeakReference<NotificationListener>? = null

    internal fun publish(active: Array<StatusBarNotification>?, own: String) {
        // Another app's notification can hold anything, and reading its extras can throw (a
        // class only that app knows, a broken bundle). One bad card is skipped, not fatal.
        _cards.value = active.orEmpty()
            .mapNotNull { sbn -> runCatching { cardOf(sbn, own) }.getOrNull() }
            .sortedByDescending { it.time }
    }

    private fun cardOf(sbn: StatusBarNotification, own: String): NotificationCard? {
        val n = sbn.notification ?: return null
        if (sbn.packageName == own || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = n.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().take(200)
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty().take(1200)
        if (title.isBlank() && text.isBlank()) return null
        return NotificationCard(
            key = sbn.key ?: return null,
            packageName = sbn.packageName ?: return null,
            title = title,
            text = text,
            time = sbn.postTime,
            clearable = sbn.isClearable,
            autoCancel = n.flags and Notification.FLAG_AUTO_CANCEL != 0,
            intent = n.contentIntent,
        )
    }

    /** Puts cards up directly, for previews and tests. */
    internal fun show(cards: List<NotificationCard>) {
        _cards.value = cards.sortedByDescending { it.time }
    }

    internal fun clear() {
        _cards.value = emptyList()
    }

    /** Opens what the notification points at, like tapping it in the shade. */
    fun open(context: Context, card: NotificationCard): Boolean {
        val pi = card.intent ?: return false
        val ok = runCatching {
            val options = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= 36) {
                options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS)
            } else if (Build.VERSION.SDK_INT >= 34) {
                @Suppress("DEPRECATION")
                options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            }
            pi.send(context, 0, null, null, null, null, options.toBundle())
        }.isSuccess
        if (ok && card.autoCancel) dismiss(card)
        return ok
    }

    /** Swipes one notification away, everywhere. */
    fun dismiss(card: NotificationCard) {
        if (!card.clearable) return
        _cards.value = _cards.value.filter { it.key != card.key }
        runCatching { listener?.get()?.cancelNotification(card.key) }
    }

    /** Clears every notification that can be cleared. */
    fun clearAll() {
        _cards.value = _cards.value.filter { !it.clearable }
        runCatching { listener?.get()?.cancelAllNotifications() }
    }
}

class NotificationListener : NotificationListenerService() {
    /** Keys already reacted to, so an updated notification doesn't fire twice. */
    private val seen = LinkedHashSet<String>()

    override fun onListenerConnected() {
        NotificationCenter.listener = java.lang.ref.WeakReference(this)
        refresh()
    }

    // The listener runs inside the launcher, so anything thrown here would close home too.

    override fun onListenerDisconnected() {
        NotificationCounts.clear()
        NotificationCenter.clear()
        NotificationCenter.listener = null
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
        if (sbn != null) runCatching { react(sbn) }
    }

    private fun react(sbn: StatusBarNotification) {
        val n = sbn.notification
        if (!sbn.isClearable || sbn.isOngoing || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.packageName == packageName) return
        val id = sbn.key + ":" + n.`when`
        if (!seen.add(id)) return
        if (seen.size > 64) seen.remove(seen.first())
        // Read in memory only; never stored.
        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().take(200)
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().take(600)
        val vips = Prefs(applicationContext).vips()
        val vip = vips.firstOrNull { v -> v.name.isNotBlank() && title.contains(v.name.trim(), ignoreCase = true) }
        val keyword = Keyword.find("$title $text")
        NotificationCounts.react(NotificationReaction(sbn.packageName, vip, keyword))
    }

    private fun refresh() {
        val active = runCatching { activeNotifications }.getOrNull()
        runCatching { NotificationCounts.publish(active) }
        runCatching { NotificationCenter.publish(active, packageName) }
    }
}
