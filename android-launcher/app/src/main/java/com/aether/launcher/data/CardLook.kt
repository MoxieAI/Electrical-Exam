package com.aether.launcher.data

/** How notification cards come in when the center opens. */
enum class CardEnter(val label: String) {
    DROP("Drop in"),
    POP("Pop"),
    SLIDE("Slide in"),
    FLIP("Flip"),
    SWING("Swing down"),
    ZOOM("Zoom"),
    FADE("Fade"),
}

/** What cards do while the center is open. */
enum class CardIdle(val label: String) {
    STILL("Still"),
    FLOAT("Float"),
    BREATHE("Breathe"),
    SWAY("Sway"),
    SHIMMER("Shimmer"),
    PULSE("Glow pulse"),
}

/** How a card goes when you swipe it away or clear them all. [AUTO] picks one that suits the card style. */
enum class CardExit(val label: String) {
    AUTO("Match the style"),
    FLING("Fling"),
    SHATTER("Shatter"),
    BURN("Burn up"),
    POOF("Poof"),
    CONFETTI("Confetti"),
    SPARKS("Sparkle away"),
    FOLD("Fold away"),
}

/** The color washed over cards: the style's own, each app's own color, or one you pick. */
enum class CardTint(val label: String, val argb: Long?) {
    OWN("Style's own", null),
    APP("App colors", null),
    OCEAN("Ocean", 0xFF4F8DFF),
    MINT("Mint", 0xFF3DDBB0),
    ROSE("Rose", 0xFFFF6F9C),
    SUNSET("Sunset", 0xFFFF9547),
    VIOLET("Violet", 0xFFA77BFF),
    LEMON("Lemon", 0xFFFFE066),
}

/** How much of the world shows through a card. */
enum class CardFill(val label: String, val alpha: Float) {
    SOLID("Solid", 1f),
    SOFT("Soft", 0.82f),
    SHEER("Sheer", 0.6f),
}

/** How big the words on a card are. */
enum class CardText(val label: String, val scale: Float) {
    SMALL("Small", 0.9f),
    NORMAL("Normal", 1f),
    LARGE("Large", 1.15f),
}

/** The app's icon on a card. */
enum class CardIcon(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    HIDDEN("Hidden"),
}

/**
 * How notification cards look and move, on top of their style: color, see-through, text size and
 * icon; how they come in, move while open and go away; and what makes them react: a glow in their
 * color, leaning as you tilt the phone, older ones fading, and new ones catching the light.
 * Kept on the phone, never in share codes.
 */
data class CardLook(
    val enter: CardEnter = CardEnter.DROP,
    val idle: CardIdle = CardIdle.FLOAT,
    val exit: CardExit = CardExit.AUTO,
    val tint: CardTint = CardTint.OWN,
    val fill: CardFill = CardFill.SOLID,
    val text: CardText = CardText.NORMAL,
    val icon: CardIcon = CardIcon.ROUNDED,
    /** A soft glow around each card in its color. */
    val glow: Boolean = false,
    /** Cards lean as you tilt the phone. */
    val tilt: Boolean = true,
    /** Older notifications fade back a little, so new ones stand out. */
    val age: Boolean = false,
    /** New notifications catch the light as they arrive. */
    val shine: Boolean = true,
) {
    fun encode(): String = listOf(
        "enter" to enter.name,
        "idle" to idle.name,
        "exit" to exit.name,
        "tint" to tint.name,
        "fill" to fill.name,
        "text" to text.name,
        "icon" to icon.name,
        "glow" to glow.toString(),
        "tilt" to tilt.toString(),
        "age" to age.toString(),
        "shine" to shine.toString(),
    ).joinToString(";") { (k, v) -> "$k=$v" }

    companion object {
        fun decode(raw: String?): CardLook {
            if (raw.isNullOrBlank()) return CardLook()
            val m = raw.split(';').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else part.substring(0, i) to part.substring(i + 1)
            }.toMap()
            val d = CardLook()
            fun bool(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
            return CardLook(
                enter = enumOr(m["enter"], d.enter),
                idle = enumOr(m["idle"], d.idle),
                exit = enumOr(m["exit"], d.exit),
                tint = enumOr(m["tint"], d.tint),
                fill = enumOr(m["fill"], d.fill),
                text = enumOr(m["text"], d.text),
                icon = enumOr(m["icon"], d.icon),
                glow = bool("glow", d.glow),
                tilt = bool("tilt", d.tilt),
                age = bool("age", d.age),
                shine = bool("shine", d.shine),
            )
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}

/** The way a card in [skin] goes when its exit is [CardExit.AUTO]: burnt scrolls, shattered glass, confetti tags. */
fun exitFor(exit: CardExit, skin: CardSkin): CardExit = if (exit != CardExit.AUTO) exit else when (skin) {
    CardSkin.SCROLL, CardSkin.DOSSIER, CardSkin.GOTHIC -> CardExit.BURN
    CardSkin.GLASS, CardSkin.AUTO, CardSkin.SHARD -> CardExit.SHATTER
    CardSkin.SPARKLE, CardSkin.POWDER, CardSkin.GIFT_TAG, CardSkin.KENTE, CardSkin.RED_ENVELOPE -> CardExit.CONFETTI
    CardSkin.SATIN, CardSkin.RANGOLI, CardSkin.STARLIT -> CardExit.SPARKS
    CardSkin.COMIC, CardSkin.TOMBSTONE -> CardExit.POOF
    CardSkin.GRAPH, CardSkin.ZINE, CardSkin.LOVE_LETTER -> CardExit.FOLD
}
