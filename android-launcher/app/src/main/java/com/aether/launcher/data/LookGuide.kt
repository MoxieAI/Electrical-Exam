package com.aether.launcher.data

import java.util.Calendar

/**
 * The look guide: type what you want in plain words and Aether works out the settings.
 * "make it gold", "cozy", "pixel axolotl", "focus 25", "hide games till 5", "open music".
 *
 * There's no AI model and no server behind this. It's a few hundred rules that know every
 * material, theme, preset, effect, font, buddy and art style by name, plus colors and vibes,
 * so it runs instantly and offline, and it says exactly what it changed.
 */
object LookGuide {
    sealed interface Action {
        data class Focus(val minutes: Int) : Action
        data class Open(val query: String) : Action
        data object EndFocus : Action
    }

    data class Result(
        /** The new settings, or null if nothing about the look changed. */
        val settings: LauncherSettings?,
        /** What changed, in words, for the reply. */
        val changes: List<String>,
        val action: Action? = null,
    ) {
        val understood: Boolean get() = settings != null || action != null
        val reply: String
            get() = when {
                !understood -> "Not sure what you mean. Try \"make it gold\", \"cozy\", \"pixel frog\", \"focus 25\" or \"open music\""
                changes.isEmpty() -> ""
                else -> changes.joinToString(", ").replaceFirstChar { it.uppercase() }
            }
    }

    val examples = listOf("make it gold", "wizard", "goth", "magical girl", "cozy night", "cute pink", "cyberpunk", "punk", "pixel frog", "calmer", "no sparkles", "focus 25", "hide games till 5", "surprise me")

    fun interpret(text: String, s: LauncherSettings, now: Calendar = Calendar.getInstance()): Result {
        val clean = text.lowercase().replace(Regex("[^a-z0-9:' ]"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return Result(null, emptyList())

        // Commands that aren't about the look.
        command(clean, now)?.let { return Result(null, emptyList(), it) }

        var out = s
        val changes = mutableListOf<String>()
        for (clause in clean.split(Regex(" and | but | with | plus |;|,| then "))) {
            val c = " ${clause.trim()} "
            if (c.isBlank()) continue
            out = look(c, out, changes)
        }
        return if (changes.isEmpty()) Result(null, emptyList()) else Result(out, changes)
    }

    // ---- commands -------------------------------------------------------------------------

    private fun command(t: String, now: Calendar): Action? {
        Regex("^(?:open|launch|start|run) (.+)$").find(t)?.let { return Action.Open(it.groupValues[1].trim()) }
        if (Regex("^(?:stop|end|cancel) focus").containsMatchIn(t) || t == "unfocus") return Action.EndFocus

        // "focus 25", "focus for 2 hours", "focus 90m"
        Regex("^focus(?: mode)?(?: for)? (\\d{1,3}) ?(h|hr|hrs|hour|hours|m|min|mins|minute|minutes)?$").find(t)?.let { m ->
            val n = m.groupValues[1].toInt()
            val hours = m.groupValues[2].startsWith("h")
            return Action.Focus((if (hours) n * 60 else n).coerceIn(1, 12 * 60))
        }
        // "focus until 5", "hide games till 5pm", "no social until 17:30", "lock distractions til noon"
        Regex("^(?:focus|hide|no|lock|block|melt)\\b.*?\\b(?:until|till|til|to) (.+)$").find(t)?.let { m ->
            val minutes = minutesUntil(m.groupValues[1].trim(), now) ?: return null
            return Action.Focus(minutes.coerceIn(1, 16 * 60))
        }
        if (t == "focus" || t == "focus mode") return Action.Focus(25)
        return null
    }

    /** Minutes from [now] until a time like "5", "5pm", "17:30", "noon", "midnight". */
    internal fun minutesUntil(when_: String, now: Calendar): Int? {
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val target = when (when_) {
            "noon", "midday", "lunch" -> 12 * 60
            "midnight" -> 24 * 60
            "tonight" -> 20 * 60
            "morning", "tomorrow" -> 24 * 60 + 8 * 60
            else -> {
                val m = Regex("^(\\d{1,2})(?::(\\d{2}))? ?(am|pm|a|p)?(?: o'?clock)?$").find(when_) ?: return null
                var h = m.groupValues[1].toInt()
                val min = m.groupValues[2].ifEmpty { "0" }.toInt()
                val ap = m.groupValues[3]
                if (h > 24 || min > 59) return null
                when {
                    ap.startsWith("p") && h < 12 -> h += 12
                    ap.startsWith("a") && h == 12 -> h = 0
                    ap.isEmpty() && h in 1..11 -> {
                        // "till 5" means the next 5 o'clock that's coming up.
                        if (h * 60 + min <= nowMin) h += 12
                    }
                }
                h * 60 + min
            }
        }
        var diff = target - nowMin
        while (diff <= 0) diff += if (diff <= -12 * 60) 24 * 60 else 12 * 60
        return diff
    }

    // ---- the look ----------------------------------------------------------------------------

    private fun has(t: String, vararg words: String) = words.any { w -> t.contains(" $w ") || t.contains(" ${w}s ") }

    private fun look(t: String, start: LauncherSettings, changes: MutableList<String>): LauncherSettings {
        var s = start
        val before = changes.size

        if (has(t, "surprise me", "random", "shuffle", "anything", "whatever")) {
            s = s.surprise()
            changes += "a surprise look"
            return s
        }
        if (has(t, "reset", "default", "defaults", "original look")) {
            val d = LauncherSettings()
            s = Preset.LIQUID_CHROME.applyTo(s).copy(mood = d.mood)
            changes += "back to Liquid Chrome"
            return s
        }

        // Turning things off and on. Words used here are crossed out for the rest.
        var t2 = t
        val off = has(t, "no", "off", "hide", "without", "stop", "disable", "remove", "less")
        val on = has(t, "on", "show", "more", "add", "enable", "turn on", "bring back")
        fun toggle(vararg words: String, apply: (Boolean) -> LauncherSettings, name: String) {
            if (has(t, *words) && (off || on)) {
                val value = !off
                s = apply(value)
                changes += "$name ${if (value) "on" else "off"}"
                for (w in words) t2 = t2.replace(" $w ", " ").replace(" ${w}s ", " ")
            }
        }
        toggle("sparkle", "sparkles", apply = { s.copy(sparkles = it) }, name = "sparkles")
        toggle("drip", "drips", apply = { s.copy(drips = it) }, name = "drips")
        toggle("label", "labels", "names", apply = { s.copy(showLabels = it) }, name = "labels")
        toggle("sound", "sounds", "noise", apply = { s.copy(sounds = it) }, name = "sounds")
        toggle("trail", "trails", apply = { s.copy(trails = it) }, name = "finger trails")
        toggle("weather", "rain", "thunder", apply = { s.copy(weatherFx = it, weatherSource = if (it) WeatherSource.REAL else s.weatherSource) }, name = "real weather")
        toggle("parallax", "tilt", apply = { s.copy(parallax = it) }, name = "tilt parallax")
        if (has(t, "buddy", "pet", "buddies") && (has(t, "no", "hide", "off", "remove", "without", "bye") && !has(t, "style"))) {
            s = s.copy(buddy = false); changes += "buddy hidden"
        }
        if (has(t, "mute", "silent", "shh")) { s = s.copy(sounds = false); changes += "sounds off" }
        if (has(t, "overlay", "effects", "particles", "bubbles", "dots", "floaties") && off) {
            s = s.copy(screenFx = ScreenFx.NONE, screenFx2 = ScreenFx.NONE, motes = Motes.OFF); changes += "screen effects off"
        }

        // The mood dial.
        when {
            has(t, "calm", "calmer", "chill", "chiller", "relax", "relaxed", "quiet", "quieter", "simple", "simpler", "minimal", "clean", "subtle", "less busy", "tone it down") -> {
                s = s.copy(mood = (s.mood - 0.25f).coerceAtLeast(0.07f)); changes += "calmer"
            }
            has(t, "chaos", "chaotic", "crazy", "wild", "wilder", "louder", "extra", "hype", "more energy", "go off", "turn it up", "max") -> {
                s = s.copy(mood = (s.mood + 0.25f).coerceAtMost(1f)); changes += "wilder"
            }
        }

        // The buddy first, so "neon frog" or "lava buddy" don't also read as a vibe.
        val buddyContext = has(t, "buddy", "pet", "buddies", "friend", "mascot", "as my", "character")
        val species = BuddySpecies.entries.sortedByDescending { spoken(it.name, it.label).first().length }.firstOrNull { sp ->
            val names = spoken(sp.name, sp.label)
            names.any { has(t2, it) } && (buddyContext || names.none { lookWord(it) })
        } ?: speciesAlias(t2)
        val art = BuddyArt.entries.sortedByDescending { it.label.length }.firstOrNull { a ->
            spoken(a.name, a.label).any { has(t2, it) } && (species != null || buddyContext || has(t2, "style", "art", "drawn", "drawing"))
        }
        if (species != null) {
            s = s.copy(buddySpecies = species, buddy = true); changes += "${species.label} as your buddy"
            for (w in spoken(species.name, species.label)) t2 = t2.replace(" $w ", " ")
        }
        if (art != null) {
            s = s.copy(buddyArt = art); changes += "${art.label.lowercase()} buddy art"
            for (w in spoken(art.name, art.label)) t2 = t2.replace(" $w ", " ")
        }
        val buddyChanges = changes.size

        // Whole looks by name: presets first, since "drip gold" should mean the whole look.
        Preset.entries.firstOrNull { has(t2, it.label.lowercase()) }?.let {
            s = it.applyTo(s); changes += "${it.label} look"
        }

        // Vibes: a preset plus a nudge.
        if (changes.size == buddyChanges) vibe(t2)?.let { (preset, extra, name) ->
            s = extra(preset?.applyTo(s) ?: s); changes += name
        }

        // Parts by name when the sentence says which part.
        if (has(t2, "clock", "time", "font")) ClockFont.entries.sortedByDescending { it.label.length }.firstOrNull { has(t2, it.label.lowercase()) }?.let {
            s = s.copy(clockFont = it); changes += "${it.label} clock"
        }
        if (has(t2, "dock")) DockStyle.entries.firstOrNull { has(t2, it.label.lowercase()) }?.let { s = s.copy(dockStyle = it); changes += "${it.label.lowercase()} dock" }
        if (has(t2, "tap", "taps", "touch", "click", "clicks")) TouchFx.entries.firstOrNull { it != TouchFx.NONE && has(t2, it.label.lowercase()) }?.let {
            s = s.copy(touchFx = it); changes += "${it.label.lowercase()} taps"
        }
        if (has(t2, "icon", "icons", "shape", "shapes")) IconShape.entries.firstOrNull { has(t2, it.label.lowercase()) }?.let {
            s = s.copy(iconShape = it); changes += "${it.label.lowercase()} icons"
        }
        if (has(t2, "background", "sky", "wallpaper", "theme", "backdrop")) ThemeMode.entries.firstOrNull { has(t2, it.label.lowercase()) }?.let {
            s = s.copy(theme = it); changes += "${it.label} sky"
        }
        if (has(t2, "falling", "overlay", "screen", "weather")) ScreenFx.entries.firstOrNull { it != ScreenFx.NONE && has(t2, it.label.lowercase()) }?.let {
            s = s.copy(screenFx = it); changes += it.label.lowercase()
        }

        // Plain colors, and materials or themes named on their own.
        if (changes.size == buddyChanges) color(t2)?.let { (m, theme, name) ->
            s = s.copy(material = m, theme = theme ?: s.theme); changes += name
        }
        if (changes.size == buddyChanges) IconMaterial.entries.sortedByDescending { it.label.length }.firstOrNull { it != IconMaterial.ORIGINAL && has(t2, it.label.lowercase()) }?.let {
            s = s.copy(material = it); changes += "${it.label} icons"
        }
        if (changes.size == buddyChanges) ThemeMode.entries.firstOrNull { it != ThemeMode.WALLPAPER && has(t2, it.label.lowercase()) }?.let {
            s = s.copy(theme = it); changes += "${it.label} sky"
        }
        if (changes.size == buddyChanges && has(t2, "my wallpaper", "real wallpaper", "photo")) { s = s.copy(theme = ThemeMode.WALLPAPER); changes += "your wallpaper behind it all" }
        if (changes.size == buddyChanges) ScreenFx.entries.firstOrNull { it != ScreenFx.NONE && has(t2, it.label.lowercase()) }?.let {
            s = s.copy(screenFx = it); changes += it.label.lowercase()
        }
        return s
    }

    /** How someone would type an enum value: its label and its name with spaces ("lil crown"). */
    private fun spoken(name: String, label: String) = listOf(label.lowercase(), name.lowercase().replace('_', ' ')).distinct()

    /** Words that also name a look (a material, theme, preset, effect, color or vibe). */
    private fun lookWord(w: String): Boolean {
        val t = " $w "
        return vibe(t) != null || color(t) != null ||
            IconMaterial.entries.any { it.label.lowercase() == w } || ThemeMode.entries.any { it.label.lowercase() == w } ||
            ScreenFx.entries.any { it.label.lowercase() == w } || Preset.entries.any { it.label.lowercase() == w }
    }

    private data class Vibe(val preset: Preset?, val extra: (LauncherSettings) -> LauncherSettings, val name: String)

    private fun vibe(t: String): Vibe? = when {
        // The themed worlds come first, so "magical girl" beats "magic" and "goth" beats "spooky".
        has(t, "magical girl", "magic girl", "magical girls", "henshin", "sparkly", "transformation") -> Vibe(Preset.MAGICAL_GIRL, { it }, "magical girl: sparkle sky, wand taps and a moon buddy")
        has(t, "wizard", "wizards", "magic", "magical", "spell", "spells", "sorcery", "sorcerer", "mage", "arcane", "fantasy", "potion") -> Vibe(Preset.WIZARD, { it }, "wizard: spell circles, runes and portals")
        has(t, "goth", "gothic", "vampire", "vampires", "bats", "victorian", "darkwave", "crypt") -> Vibe(Preset.GOTH, { it }, "goth: moonlit cathedral and bats")
        has(t, "military", "army", "tactical", "camo", "soldier", "combat", "navy", "special ops", "mil spec") -> Vibe(Preset.MILITARY, { it }, "military: radar, HUD and stencil type")
        has(t, "math", "maths", "nerd", "nerdy", "geek", "geeky", "science", "calculus", "algebra", "physics nerd") -> Vibe(Preset.MATH, { it }, "math lab: blueprint grid and live graphs")
        has(t, "girly", "girlie", "princess", "coquette", "bows", "feminine", "pink silk", "dollhouse") -> Vibe(Preset.GIRLY, { it }, "girly: pink silk, bows and hearts")
        has(t, "edgy", "emo", "edgelord", "angsty", "shattered", "broken glass", "scene kid") -> Vibe(Preset.EDGY, { it }, "edgy: shattered glass and claw slashes")
        has(t, "cartoon", "cartoons", "toon", "toons", "comic book", "comics", "animated", "saturday morning") -> Vibe(Preset.CARTOON, { it }, "cartoon: toon sky, action lines and boings")
        has(t, "punk", "punk rock", "grunge", "rebel", "anarchy", "graffiti", "skater", "zine", "diy") -> Vibe(Preset.PUNK, { it }, "punk: zine collage and spray paint")
        // The seasonal worlds, before the general vibes ("christmas" beats "winter", "valentine" beats "love").
        has(t, "halloween", "pumpkin", "pumpkins", "jack o lantern", "jack-o-lantern", "trick or treat", "spooky season", "haunted", "samhain") -> Vibe(Preset.HALLOWEEN, { it }, "Halloween: pumpkin patch, ghosts and a witch on the moon")
        has(t, "holi", "festival of colors", "festival of colours", "gulal", "color powder", "colour powder") -> Vibe(Preset.HOLI, { it }, "Holi: color powder everywhere")
        has(t, "valentine", "valentines", "valentine's", "galentine", "galentines", "cupid", "be mine") -> Vibe(Preset.VALENTINES, { it }, "Valentine's: hearts, kisses and cupid's arrows")
        has(t, "christmas", "xmas", "santa", "festive", "noel", "christmas eve", "holly jolly") -> Vibe(Preset.CHRISTMAS, { it }, "Christmas eve: a lit tree, presents and string lights")
        has(t, "diwali", "deepavali", "deepawali", "diya", "diyas", "rangoli", "festival of lights") -> Vibe(Preset.DIWALI, { it }, "Diwali: diyas, rangoli and fireworks")
        has(t, "hanukkah", "chanukah", "hanukah", "chanukkah", "menorah", "dreidel", "gelt") -> Vibe(Preset.HANUKKAH, { it }, "Hanukkah: menorah lights and gelt")
        has(t, "kwanzaa", "kinara", "kente", "umoja", "harambee") -> Vibe(Preset.KWANZAA, { it }, "Kwanzaa: kinara candles and kente")
        has(t, "lunar new year", "chinese new year", "spring festival", "tet", "seollal", "red envelope", "red envelopes", "year of the dragon", "lantern festival") -> Vibe(Preset.LUNAR_NEW_YEAR, { it }, "Lunar New Year: red lanterns, firecrackers and a dragon")
        // The world tour.
        has(t, "food", "foodie", "snack", "snacks", "donut", "doughnut", "pizza", "diner", "dessert", "candy", "burger", "fries", "yummy", "hungry") ->
            Vibe(Preset.SNACK_BAR, { it }, "snack bar: donuts, sprinkles and treats")
        has(t, "plane", "airplane", "aviation", "pilot", "jet", "airport", "flight", "paper plane") -> Vibe(Preset.JET_SET, { it }, "jet set: blue skies and paper planes")
        has(t, "car", "racing", "race car", "racecar", "street racing", "drift", "drifting", "night drive", "road trip", "highway", "motorsport") ->
            Vibe(Preset.NIGHT_DRIVE, { it }, "night drive: city lights and nitro taps")
        has(t, "animal", "safari", "wildlife", "zoo", "lion", "elephant", "giraffe", "savanna", "savannah") -> Vibe(Preset.SAFARI, { it }, "safari: savanna sunset and paw prints")
        has(t, "planet", "solar system", "orbit", "saturn", "jupiter", "mars", "astronomy") -> Vibe(Preset.PLANETARY, { it }, "planetary: the solar system turning")
        has(t, "stargazing", "stargazer", "constellation", "zodiac", "astrology", "night sky", "telescope", "starry") -> Vibe(Preset.STARGAZER, { it }, "stargazer: constellations over a camp hill")
        has(t, "pyramid", "egypt", "egyptian", "pharaoh", "sphinx", "desert", "dunes", "ancient") -> Vibe(Preset.PYRAMIDS, { it }, "pyramids: desert dunes and sand bursts")
        has(t, "geography", "map", "explorer", "exploring", "globe", "world map", "travel", "traveler", "traveller", "wanderlust") ->
            Vibe(Preset.EXPLORER, { it }, "explorer: a map, a compass and pins")
        has(t, "tech", "technology", "circuit", "circuit board", "computer", "motherboard", "engineer", "engineering", "electronics") ->
            Vibe(Preset.TECH, { it }, "tech: a circuit board with data racing through")
        has(t, "nature", "forest", "woods", "trees", "plant", "leaves", "earthy", "outdoors", "hiking", "cottagecore") -> Vibe(Preset.NATURE, { it }, "nature: a forest glade and falling leaves")
        has(t, "reef", "coral", "coral reef", "underwater", "aquarium", "scuba", "snorkel") -> Vibe(Preset.REEF, { it }, "reef: coral, kelp and schools of fish")
        has(t, "dino", "dinosaur", "jurassic", "prehistoric", "t rex", "trex", "raptor") -> Vibe(Preset.DINO, { it }, "dino valley: volcanoes and stomps")
        has(t, "cozy", "cosy", "warm", "hygge", "comfy") -> Vibe(Preset.LAVA_LAMP, { it.copy(mood = 0.35f, screenFx = ScreenFx.FIREFLIES) }, "cozy: lava lamp and fireflies")
        has(t, "cute", "kawaii", "adorable", "sweet") -> Vibe(Preset.BUBBLEGUM, { it.copy(buddyArt = BuddyArt.CHIBI) }, "cute: bubblegum and chibi buddy")
        has(t, "spooky", "creepy", "witchy") -> Vibe(Preset.TOXIC_DRIP, { it.copy(clockFont = ClockFont.CREEPSTER, buddySpecies = BuddySpecies.NIGHT_BUNNY, screenFx = ScreenFx.FIREFLIES) }, "spooky: toxic drip and Night Bunny")
        has(t, "cyberpunk", "cyber", "hacker", "matrix", "techy") -> Vibe(Preset.CYBER_PLASMA, { it }, "cyberpunk: code rain and plasma")
        has(t, "gamer", "gaming", "rgb", "esports") -> Vibe(Preset.RGB_GAMER, { it }, "gamer: RGB everything")
        has(t, "luxury", "luxe", "rich", "boss", "fancy", "expensive", "bougie", "drip") -> Vibe(Preset.DRIP_GOLD, { it }, "luxury: drip gold")
        has(t, "winter", "icy", "frozen", "snowy", "holiday", "cold") -> Vibe(Preset.ICE_CHROME, { it.copy(screenFx = ScreenFx.SNOW) }, "winter: ice chrome and snow")
        has(t, "summer", "beach", "ocean", "sea", "tropical", "vacation") -> Vibe(null, { it.copy(theme = ThemeMode.OCEAN, material = IconMaterial.ICE, screenFx = ScreenFx.BUBBLES, touchFx = TouchFx.BUBBLES) }, "summer: ocean and bubbles")
        has(t, "romantic", "love", "soft girl", "pretty") -> Vibe(Preset.ROSE_GOLD, { it }, "romantic: rose gold and petals")
        has(t, "space", "cosmic", "stars", "astronaut", "nasa") -> Vibe(Preset.GALAXY_BRAIN, { it }, "space: galaxy and meteors")
        has(t, "party", "rave", "club", "concert", "festival") -> Vibe(Preset.LASER_SHOW, { it.copy(mood = 0.85f) }, "party: laser show")
        has(t, "angel", "heavenly", "dreamy", "ethereal", "clouds") -> Vibe(Preset.ANGEL, { it }, "dreamy: pearl and stardust")
        has(t, "retro", "y2k", "2000s", "vaporwave", "nostalgic") -> Vibe(Preset.HOLO_Y2K, { it }, "Y2K: holo and orbiting icons")
        has(t, "electric", "energy", "neon", "loud") -> Vibe(Preset.VOLT, { it }, "electric: volt and scanlines")
        has(t, "fire", "hot", "spicy", "lava", "volcano") -> Vibe(Preset.MOLTEN, { it }, "hot: molten and embers")
        has(t, "dark", "sleek", "serious", "professional", "work", "stealth", "night mode") -> Vibe(Preset.OBSIDIAN, { it.copy(mood = 0.2f) }, "sleek: obsidian, calm")
        has(t, "toxic", "slime", "radioactive") -> Vibe(Preset.TOXIC_DRIP, { it }, "toxic drip")
        has(t, "chrome", "liquid", "metal", "silver", "mirror") -> Vibe(Preset.LIQUID_CHROME, { it }, "liquid chrome")
        else -> null
    }

    private fun color(t: String): Triple<IconMaterial, ThemeMode?, String>? = when {
        has(t, "rose gold", "rosegold") -> Triple(IconMaterial.ROSE_GOLD, ThemeMode.CANDY, "rose gold icons")
        has(t, "gold", "golden", "yellow gold") -> Triple(IconMaterial.DRIP_GOLD, null, "gold icons")
        has(t, "pink", "bubblegum", "magenta") -> Triple(IconMaterial.BUBBLEGUM, ThemeMode.CANDY, "pink icons on a candy sky")
        has(t, "blue", "ice", "cyan", "teal") -> Triple(IconMaterial.ICE, ThemeMode.OCEAN, "icy blue icons on an ocean sky")
        has(t, "red", "crimson", "orange") -> Triple(IconMaterial.MOLTEN, ThemeMode.EMBER, "molten icons on an ember sky")
        has(t, "green", "lime") -> Triple(IconMaterial.TOXIC, ThemeMode.MATRIX, "toxic green icons")
        has(t, "purple", "violet", "lilac", "lavender") -> Triple(IconMaterial.GALAXY, ThemeMode.AURORA, "galaxy purple icons under an aurora")
        has(t, "black", "dark", "obsidian") -> Triple(IconMaterial.OBSIDIAN, ThemeMode.GRAPHITE, "obsidian icons on graphite")
        has(t, "white", "pearl", "light", "bright") -> Triple(IconMaterial.PEARL, ThemeMode.AUTO, "pearl icons, sky follows the time")
        has(t, "rainbow", "colorful", "colourful") -> Triple(IconMaterial.RGB, ThemeMode.RGB, "rainbow everything")
        has(t, "yellow", "electric") -> Triple(IconMaterial.VOLT, null, "volt yellow icons")
        has(t, "glitter", "sparkly", "shiny") -> Triple(IconMaterial.GLITTER, null, "glitter icons")
        has(t, "carbon", "grey", "gray") -> Triple(IconMaterial.CARBON, ThemeMode.GRAPHITE, "carbon icons")
        else -> null
    }

    private fun speciesAlias(t: String): BuddySpecies? {
        val aliases = mapOf(
            "frog" to "TOXIE", "cat" to "MERC", "kitty" to "MERC", "fox" to "KIT", "kitsune" to "KIT", "bunny" to "NIGHT_BUNNY",
            "rabbit" to "NIGHT_BUNNY", "ghost" to "GLITCHY", "penguin" to "FROSTY", "ufo" to "ZORP", "alien" to "ZORP",
            "fish" to "KOI", "droplet" to "DRIP", "drop" to "DRIP", "moon" to "LUNA", "rock" to "ROCK", "pet rock" to "ROCK",
            "slug" to "MAGMA", "disco ball" to "DISCO", "toast" to "TOASTY", "toaster" to "TOASTY", "axolotl" to "AXO",
            "boba" to "BOBA", "bubble tea" to "BOBA",
        )
        val key = aliases.keys.sortedByDescending { it.length }.firstOrNull { has(t, it) } ?: return null
        return BuddySpecies.entries.firstOrNull { it.name == aliases[key] }
    }
}
