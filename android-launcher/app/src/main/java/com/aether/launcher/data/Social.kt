package com.aether.launcher.data

import kotlin.random.Random

/**
 * Social without a server. Everything travels as a short code inside a message, a link or a
 * QR picture, and is checked on the phone that opens it:
 *
 *  - `DRIP-…` a whole look (see [SetupCode]).
 *  - `VISIT-…` your buddy, as it is right now. A friend opens it and your buddy hangs out on
 *    their home screen for two hours, and goes in their card collection.
 *  - `GIFT-…` a fit and/or some Chrome Beads, taken out of your closet when you make it.
 *    Each phone can open a given gift once.
 *
 * Links look like `aether://visit/VISIT-…`; any text containing a code works too.
 */
object Social {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    const val VISIT_HOURS = 2

    /** 64 names a visiting buddy can go by. Yours is fixed per install. */
    val names = listOf(
        "Pip", "Mochi", "Bean", "Nova", "Ziggy", "Pixel", "Clover", "Taco", "Juno", "Biscuit", "Echo", "Waffles",
        "Sprout", "Comet", "Noodle", "Peaches", "Orbit", "Mango", "Jelly", "Rocket", "Sunny", "Pebble", "Dot", "Fizz",
        "Marbles", "Nugget", "Olive", "Pickle", "Quill", "Rumi", "Sprinkles", "Tofu", "Ume", "Velvet", "Wisp", "Yuzu",
        "Ziti", "Acorn", "Bloop", "Cosmo", "Dumpling", "Ember", "Fable", "Gizmo", "Honey", "Indigo", "Jinx", "Kiwi",
        "Lumen", "Miso", "Nimbus", "Opal", "Pudding", "Quasar", "Ripple", "Saffron", "Tinsel", "Umbra", "Vesper", "Whisk",
        "Xeno", "Yoyo", "Zephyr", "Boop",
    )

    data class Visit(
        val species: BuddySpecies,
        val art: BuddyArt,
        val personality: Personality,
        val stage: Int,
        val fit: Fit?,
        val nameIndex: Int,
    ) {
        val name: String get() = names[nameIndex.coerceIn(0, names.lastIndex)]
        fun visitor(now: Long) = Visitor(species, art, personality, "$name the ${species.label}", now + VISIT_HOURS * 3_600_000L)
    }

    data class Gift(val fit: Fit?, val beads: Int, val nonce: Long) {
        val label: String
            get() = listOfNotNull(fit?.label?.lowercase()?.let { "a $it" }, if (beads > 0) "$beads Chrome Beads" else null).joinToString(" and ")
    }

    sealed interface Found {
        val code: String
        data class Look(override val code: String, val settings: LauncherSettings) : Found
        data class BuddyVisit(override val code: String, val visit: Visit) : Found
        data class BuddyGift(override val code: String, val gift: Gift) : Found
    }

    // ---- encoding ----------------------------------------------------------------------------

    fun visitCode(v: Visit): String {
        val p = Packer()
        p.put(1, 4)
        p.put(v.species.ordinal.toLong(), 8)
        p.put(v.art.ordinal.toLong(), 5)
        p.put(v.personality.ordinal.toLong(), 4)
        p.put(v.stage.coerceIn(0, 3).toLong(), 2)
        p.put(((v.fit?.ordinal ?: -1) + 1).toLong(), 6)
        p.put(v.nameIndex.coerceIn(0, 63).toLong(), 6)
        return "VISIT-" + p.finish()
    }

    fun giftCode(g: Gift): String {
        val p = Packer()
        p.put(1, 4)
        p.put(((g.fit?.ordinal ?: -1) + 1).toLong(), 6)
        p.put(g.beads.coerceIn(0, 255).toLong(), 8)
        p.put(g.nonce and 0x3FFFFFFFL, 30)
        return "GIFT-" + p.finish()
    }

    fun newGift(fit: Fit?, beads: Int, random: Random = Random.Default) = Gift(fit, beads.coerceIn(0, 255), random.nextLong(1, 1L shl 30))

    fun link(code: String): String {
        val kind = when {
            code.startsWith("VISIT-") -> "visit"
            code.startsWith("GIFT-") -> "gift"
            else -> "look"
        }
        return "aether://$kind/$code"
    }

    // ---- decoding ----------------------------------------------------------------------------

    private val CODE = Regex("\\b(DRIP|VISIT|GIFT)-([0-9A-Za-z]{2,}(?:-[0-9A-Za-z]+)*)", RegexOption.IGNORE_CASE)

    /** The first code anywhere in [text] (a link, a message, a QR's contents), if it checks out. */
    fun find(text: String): Found? {
        for (m in CODE.findAll(text)) {
            val kind = m.groupValues[1].uppercase()
            val body = m.groupValues[2]
            val code = "$kind-${body.uppercase()}"
            when (kind) {
                "DRIP" -> SetupCode.decode(code)?.let { return Found.Look(code, it) }
                "VISIT" -> decodeVisit(body)?.let { return Found.BuddyVisit(code, it) }
                "GIFT" -> decodeGift(body)?.let { return Found.BuddyGift(canonical("GIFT", body), it) }
            }
        }
        return null
    }

    internal fun decodeVisit(body: String): Visit? {
        val r = Reader.of(body, 4 + 8 + 5 + 4 + 2 + 6 + 6) ?: return null
        if (r.take(4) != 1L) return null
        val species = BuddySpecies.entries.getOrNull(r.take(8).toInt()) ?: return null
        val art = BuddyArt.entries.getOrNull(r.take(5).toInt()) ?: return null
        val personality = Personality.entries.getOrNull(r.take(4).toInt()) ?: return null
        val stage = r.take(2).toInt()
        val fitN = r.take(6).toInt()
        val fit = if (fitN == 0) null else Fit.entries.getOrNull(fitN - 1) ?: return null
        val name = r.take(6).toInt()
        return Visit(species, art, personality, stage, fit, name)
    }

    internal fun decodeGift(body: String): Gift? {
        val r = Reader.of(body, 4 + 6 + 8 + 30) ?: return null
        if (r.take(4) != 1L) return null
        val fitN = r.take(6).toInt()
        val fit = if (fitN == 0) null else Fit.entries.getOrNull(fitN - 1) ?: return null
        val beads = r.take(8).toInt()
        val nonce = r.take(30)
        if (fit == null && beads == 0) return null
        return Gift(fit, beads, nonce)
    }

    private fun canonical(kind: String, body: String) = "$kind-" + clean(body).chunked(4).joinToString("-")

    private fun clean(body: String) = body.uppercase().replace("-", "").map {
        when (it) { 'I', 'L' -> '1'; 'O' -> '0'; else -> it }
    }.joinToString("")

    /** Packs fields into bits, adds an 8-bit checksum and writes base32 in groups of four. */
    private class Packer {
        private var bits = 0L
        private var count = 0
        fun put(value: Long, width: Int) {
            require(value in 0 until (1L shl width)) { "$value doesn't fit in $width bits" }
            bits = (bits shl width) or value
            count += width
        }
        fun finish(): String {
            put(checksum(bits, count).toLong(), 8)
            val chars = (count + 4) / 5
            val padded = bits shl (chars * 5 - count)
            val sb = StringBuilder()
            for (i in chars - 1 downTo 0) sb.append(ALPHABET[((padded ushr (i * 5)) and 31).toInt()])
            return sb.chunked(4).joinToString("-")
        }
    }

    private class Reader(private val bits: Long, private var left: Int) {
        fun take(width: Int): Long {
            left -= width
            return (bits ushr left) and ((1L shl width) - 1)
        }

        companion object {
            fun of(body: String, payload: Int): Reader? {
                val text = clean(body)
                val total = payload + 8
                val chars = (total + 4) / 5
                if (text.length != chars) return null
                var v = 0L
                for (c in text) {
                    val i = ALPHABET.indexOf(c)
                    if (i < 0) return null
                    v = (v shl 5) or i.toLong()
                }
                val all = v ushr (chars * 5 - total)
                val sum = (all and 0xFF).toInt()
                val data = all ushr 8
                if (checksum(data, payload) != sum) return null
                return Reader(data, payload)
            }
        }
    }

    private fun checksum(bits: Long, count: Int): Int {
        var c = 0xA7
        var i = count
        while (i > 0) {
            val w = minOf(8, i)
            i -= w
            c = ((c * 31) + ((bits ushr i) and ((1L shl w) - 1)).toInt() + 17) and 0xFF
        }
        return c
    }
}

/** Part of a shared look, so you can take a friend's icons without their whole world. */
enum class LookLayer(val label: String, val blurb: String) {
    ALL("Everything", "their whole look; your layout and behavior stay yours"),
    ICONS("Just the icons", "material, shape, effects, motion, labels, taps and click pack"),
    WORLD("Just the world", "sky, overlays, clock, fonts, dock, swipes and mood"),
    BUDDY("Just the buddy", "species, art style, personality, crew and voice"),
    ;

    fun apply(into: LauncherSettings, from: LauncherSettings): LauncherSettings = when (this) {
        ALL -> BUDDY.apply(WORLD.apply(ICONS.apply(into, from), from), from)
        ICONS -> into.copy(
            material = from.material, iconShape = from.iconShape, iconFx = from.iconFx, iconMotion = from.iconMotion,
            labelStyle = from.labelStyle, labelSize = from.labelSize, showLabels = from.showLabels, touchFx = from.touchFx,
            clickPack = from.clickPack, drips = from.drips, sparkles = from.sparkles, glowRings = from.glowRings,
        )
        WORLD -> into.copy(
            theme = from.theme, screenFx = from.screenFx, clockFont = from.clockFont, clockStyle = from.clockStyle,
            textFont = from.textFont, dockStyle = from.dockStyle, mood = from.mood, drippingColon = from.drippingColon,
            screenFx2 = from.screenFx2, overlayFront = from.overlayFront, trailFx = from.trailFx, pageFx = from.pageFx,
            cardSkin = from.cardSkin, clockFace = from.clockFace, textFace = from.textFace,
        )
        BUDDY -> into.copy(
            buddySpecies = from.buddySpecies, buddyArt = from.buddyArt, personality = from.personality, freedom = from.freedom,
            crew2 = from.crew2, crew3 = from.crew3, voice = from.voice, buddy = true,
        )
    }
}
