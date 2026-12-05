package com.aether.launcher.data

// Enum order is part of the share-code format: only ever add entries at the end.

/** What every icon is made of. Everything except [ORIGINAL] turns the app's glyph into metal on a dark tile. */
enum class IconMaterial(val label: String) {
    LIQUID_CHROME("Liquid Chrome"),
    DRIP_GOLD("Drip Gold"),
    HOLO("Holo"),
    TOXIC("Toxic"),
    ICE("Ice"),
    OBSIDIAN("Obsidian"),
    ORIGINAL("Original icons"),
    BUBBLEGUM("Bubblegum"),
    MOLTEN("Molten"),
    ROSE_GOLD("Rose Gold"),
    VOLT("Volt"),
    GALAXY("Galaxy"),
    RGB("RGB"),
    LASER("Laser"),
    GLITTER("Glitter"),
    PLASMA("Plasma"),
    LAVA("Lava"),
    PEARL("Pearl"),
    CARBON("Carbon"),
}

/** The tile each icon sits on. */
enum class IconShape(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    SOFT("Soft square"),
    SHARP("Sharp"),
    BLOB("Blob"),
    PILL("Pill"),
    HEXAGON("Hexagon"),
    DROP("Drop"),
    DIAMOND("Diamond"),
    NONE("No tile"),
}

/** Effects stacked on every icon. Any number can be on at once. */
enum class IconFx(val label: String) {
    HALO("Halo"),
    RGB_RIM("RGB rim"),
    LIGHTNING("Lightning"),
    GLITTER("Glitter"),
    STARDUST("Stardust"),
    GALAXY("Galaxy swirl"),
    LASER_SCAN("Laser scan"),
    LASER_TRACE("Laser trace"),
    SATURN("Saturn ring"),
    PULSE("Sonar pulse"),
    SHINE("Shine sweep"),
    HOLOGRAM("Hologram"),
    BUBBLES("Bubbles"),
    FROST("Frost"),
    SCANLINES("Scanlines"),
    EMBERS("Embers"),
    FIRE("Fire"),
    SMOKE("Smoke"),
    RAIN("Rain on glass"),
    CRACKED("Cracked glass"),
    HEARTS("Hearts"),
    CROWN("Crown"),
    EXTRUDE("3D depth"),
    SNOWCAP("Snow cap"),
}

/** How icon labels are drawn. */
enum class IconLabel(val label: String) {
    AUTO("Match material"),
    PLAIN("Plain"),
    CHROME("Chrome"),
    NEON("Neon"),
    RAINBOW("Rainbow"),
    BOLD("Bold caps"),
}

/** The bar the dock apps sit on. */
enum class DockStyle(val label: String) {
    GLASS("Glass bar"),
    CHROME_PILL("Chrome pill"),
    FLOATING("Floating"),
    INVISIBLE("Invisible"),
    MELTING("Melting"),
}

/**
 * A themed rig that fills every touch slot (tap, double-tap, hold-and-release, trail, crit
 * and the cursor under your finger) with matching effects and vibrations. [NONE] uses the
 * plain tap style instead.
 */
enum class ClickPack(val label: String, val blurb: String) {
    NONE("Tap style only", ""),
    CROWN_RIG("Crown Rig", "a chrome crown drops on every tap; crits rain coins"),
    NIGHT_BUNNY("Night Bunny", "skull-bows, bats and a pink-black heart blast"),
    LIQUID_CHROME("Liquid Chrome", "crown splashes and mercury beads"),
    VOLT("Volt", "spark arcs; hold and release for a lightning strike"),
    BUBBLEGUM("Bubblegum", "bubble pops and a gum bubble that bursts"),
    FROST("Frost", "ice cracks, flakes and shattering shards"),
    MOLTEN("Molten", "ember pops and lava eruptions"),
    HOLO_Y2K("Holo Y2K", "rainbow star pops and a prism beam"),
    CARTOON("Cartoon", "POW! BAM! dust clouds and dizzy stars"),
    MEME("Meme", "BONK, bass boom and the bruh freeze"),
    JOB_SITE("Job Site", "breaker flips, nail-gun pops and copper sparks"),
    COSMIC("Cosmic", "mini portals, comets and a supernova"),
    LUXURY("Luxury", "diamond glints and champagne pops"),
    PHYSICS("Physics", "jelly wobbles, bouncing balls and shockwaves"),
}

/** Background look. [AUTO] blends through dawn, day, sunset and night with the real clock. */
enum class ThemeMode(val label: String) {
    GRAPHITE("Graphite"),
    AUTO("Time of day"),
    AURORA("Aurora"),
    SUNSET("Sunset"),
    OCEAN("Ocean"),
    NEON("Neon"),
    WALLPAPER("My wallpaper"),
    CANDY("Candy"),
    EMBER("Ember"),
    GRID("Y2K grid"),
    GALAXY("Galaxy"),
    LIQUID("Liquid chrome"),
    WARP("Starfield warp"),
    LAVA_LAMP("Lava lamp"),
    RGB("RGB wave"),
    MATRIX("Code rain"),
}

/** Idle animation every app icon plays. */
enum class IconMotion(val label: String) {
    WAVE("Wave"),
    FLOAT("Float"),
    BREATHE("Breathe"),
    WOBBLE("Wobble"),
    ORBIT("Orbit"),
    JELLY("Jelly"),
    NONE("Still"),
    BOUNCE("Bounce"),
    SWING("Swing"),
    SPIN("Coin spin"),
    GLITCH("Glitch"),
    MELT("Melt"),
    HEARTBEAT("Heartbeat"),
    SHAKE("Shake"),
    TILT("3D tilt"),
    DANCE("Dance"),
}

/** Effect drawn wherever a finger touches the screen. */
enum class TouchFx(val label: String) {
    CHROME("Chrome drops"),
    SPARKS("Sparks"),
    RIPPLE("Ripple"),
    CONFETTI("Confetti"),
    STARDUST("Stardust"),
    NONE("Off"),
    BUBBLES("Bubbles"),
    SNOWFLAKES("Snowflakes"),
    EMBERS("Embers"),
    HEARTS("Hearts"),
    COINS("Gold coins"),
    PETALS("Rose petals"),
    PIXELS("Pixel dust"),
    LIGHTNING("Lightning"),
    DIAMONDS("Diamonds"),
    NOTES("Music notes"),
    PORTAL("Portal"),
    COMIC("POW!"),
}

/**
 * Display fonts for the clock. "Living" fonts have axes wired to the phone:
 * Climate Crisis melts as the battery drains, Tilt Prism turns as you tilt the phone,
 * Unbounded gets bolder as it charges, Honk morphs slowly, Workbench glows while charging.
 */
enum class ClockFont(val label: String, val living: String? = null) {
    CLASSIC("Classic"),
    CLIMATE_CRISIS("Climate Crisis", "melts as battery drains"),
    TILT_PRISM("Tilt Prism", "turns as you tilt"),
    RUBIK_WET_PAINT("Wet Paint"),
    RUBIK_BUBBLES("Bubbles"),
    CREEPSTER("Creepster"),
    SYNCOPATE("Syncopate"),
    HONK("Honk", "morphs and shines"),
    KALNIA_GLAZE("Kalnia Glaze"),
    WORKBENCH("Workbench", "scanlines, glows when charging"),
    MONOTON("Monoton"),
    ORBITRON("Orbitron"),
    UNBOUNDED("Unbounded", "bolder as it charges"),
}

/** Text font for labels, the date line, search and settings. */
enum class TextFont(val label: String) {
    SYSTEM("System"),
    SPACE_GROTESK("Space Grotesk"),
    SYNE("Syne"),
    OUTFIT("Outfit"),
    FREDOKA("Fredoka"),
    CHAKRA_PETCH("Chakra Petch"),
    EXO_2("Exo 2"),
    MANROPE("Manrope"),
    SORA("Sora"),
    LEXEND("Lexend"),
    RAJDHANI("Rajdhani"),
}

/** How the clock's letters move. */
enum class ClockStyle(val label: String) {
    ROLL("Roll"),
    CHROME("Chrome sweep"),
    DRIP("Drip-in"),
    NEON("Neon flicker"),
    JELLY("Jelly"),
    SPLIT_FLAP("Split-flap"),
    RAINBOW("Rainbow wave"),
    GLITCH("Glitch"),
    EXTRUDE("3D extrude"),
    BOUNCE("Kinetic bounce"),
    FIRE("Fire"),
    ICE("Ice"),
    TYPEWRITER("Typewriter"),
}

/** A layer of weather-like particles over the background. */
enum class ScreenFx(val label: String) {
    NONE("None"),
    GLITTER("Glitter fall"),
    CHROME_RAIN("Chrome rain"),
    SNOW("Snow"),
    BUBBLES("Bubbles"),
    EMBERS("Embers"),
    SCANLINES("Scanlines"),
    STARDUST("Stardust"),
    FIREFLIES("Fireflies"),
    PETALS("Rose petals"),
    LASERS("Laser show"),
    LIGHTNING("Lightning storm"),
    CODE_RAIN("Code rain"),
    HEARTS("Hearts"),
    AURORA("Aurora curtains"),
    METEORS("Meteor shower"),
    FILM_GRAIN("Film grain"),
    CONFETTI("Confetti"),
    RGB_GLOW("RGB edge glow"),
}

/**
 * Who lives on your dock. Every buddy shares the same brain and physics (naps, hops,
 * melts, catches taps); each has its own body and a quirk tied to the phone.
 */
enum class BuddySpecies(val label: String, val quirk: String) {
    DRIP("Drip", "a chrome droplet that melts when ignored"),
    VOLT("Volt", "crackles with sparks, buzzes when you charge"),
    MERC("Merc", "liquid mercury with orbiting beads"),
    GLITCHY("Glitchy", "a little RGB glitch that tears now and then"),
    LIL_CROWN("Lil Crown", "royalty, crown and all"),
    BUBBS("Bubbs", "a soap bubble that blows tiny bubbles"),
    LUNA("Luna", "shows tonight's real moon phase"),
    ROCK("Rock", "a pet rock with a sprout"),
    KIT("Kit", "grows a tail for every unread notification"),
    BOBA("Boba", "a milk tea with one pearl per 10% battery"),
    BENNY("Benny", "a breaker panel; his switch trips when you poke him"),
    NIGHT_BUNNY("Night Bunny", "goth-cute bunny with a bow and a skull clip"),
}

/** How the buddy is drawn. */
enum class BuddyArt(val label: String) {
    CHROME("Chrome 3D"),
    FLAT("Flat cartoon"),
    PIXEL("Pixel"),
    NEON("Neon outline"),
    SKETCH("Sketch"),
    CLAY("Clay"),
    HOLO("Hologram"),
}

/** How the app drawer lays apps out. Every layout has the A–Z rail on the right. */
enum class DrawerLayout(val label: String) {
    GRID("Grid"),
    COVER_FLOW("Cover flow"),
    WHEEL("Jukebox wheel"),
    LIST("List"),
    ORBIT("Orbit"),
}

data class LauncherSettings(
    val material: IconMaterial = IconMaterial.LIQUID_CHROME,
    val theme: ThemeMode = ThemeMode.GRAPHITE,
    val iconMotion: IconMotion = IconMotion.WAVE,
    val touchFx: TouchFx = TouchFx.CHROME,
    val drips: Boolean = true,
    val sparkles: Boolean = true,
    val glowRings: Boolean = true,
    val buddy: Boolean = true,
    val parallax: Boolean = true,
    val trails: Boolean = true,
    val showLabels: Boolean = true,
    val clockFont: ClockFont = ClockFont.CLIMATE_CRISIS,
    val textFont: TextFont = TextFont.SPACE_GROTESK,
    val clockStyle: ClockStyle = ClockStyle.CHROME,
    val screenFx: ScreenFx = ScreenFx.GLITTER,
    /** One tap in a hundred is a critical hit; fast taps build a combo that ends in Fever mode. */
    val crits: Boolean = true,
    /** Unread notifications show as drips, a rising pool and the weather. Needs notification access. */
    val notificationFx: Boolean = true,
    /** Each tap style has its own vibration pattern. */
    val richHaptics: Boolean = true,
    val drawerLayout: DrawerLayout = DrawerLayout.GRID,
    /** Extra home pages to the left of the main one, each with its own apps. */
    val layers: Int = 3,
    /** Icons become a small animation of what the app does (a shutter, a beat, a chat). */
    val livingIcons: Boolean = false,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val iconFx: Set<IconFx> = emptySet(),
    val labelStyle: IconLabel = IconLabel.AUTO,
    /** 0 small, 1 medium, 2 large. */
    val labelSize: Int = 1,
    /** One dial from calm (0) to chaos (1) that scales every animation and effect. */
    val mood: Float = 0.5f,
    val clickPack: ClickPack = ClickPack.NONE,
    val dockStyle: DockStyle = DockStyle.GLASS,
    /** Apps you use a lot polish up and gleam; ones you haven't opened in weeks tarnish. */
    val useShine: Boolean = true,
    /** The clock's colon drips like a faucet. */
    val drippingColon: Boolean = false,
    /** Tilting the phone slides the icons, like they're sitting in liquid. */
    val gravity: Boolean = false,
    /** The home screen reacts to the phone: charging, 100%, unlock, installs, headphones, shakes. */
    val phoneReactions: Boolean = true,
    /** Notifications from your VIPs and messages with words like "congrats" set off effects. Read in memory only. */
    val messageReactions: Boolean = true,
    val buddySpecies: BuddySpecies = BuddySpecies.DRIP,
    val buddyArt: BuddyArt = BuddyArt.CHROME,
    /** While music plays, the theme takes the album art's color and a now-playing chip appears. */
    val vibeFromSong: Boolean = true,
)

/**
 * The ten looks from the idea book plus six more. A preset sets the material, shape,
 * background, motion, icon effects, taps, click pack, dock, fonts and overlays together; it
 * leaves layout and behavior choices alone.
 */
enum class Preset(
    val label: String,
    val material: IconMaterial,
    val theme: ThemeMode,
    val motion: IconMotion,
    val touchFx: TouchFx,
    val clockFont: ClockFont,
    val textFont: TextFont,
    val clockStyle: ClockStyle,
    val screenFx: ScreenFx,
    val drips: Boolean = true,
    val sparkles: Boolean = true,
    val shape: IconShape = IconShape.SQUIRCLE,
    val fx: Set<IconFx> = emptySet(),
    val pack: ClickPack = ClickPack.NONE,
    val dock: DockStyle = DockStyle.GLASS,
) {
    LIQUID_CHROME(
        "Liquid Chrome", IconMaterial.LIQUID_CHROME, ThemeMode.GRAPHITE, IconMotion.WAVE, TouchFx.CHROME,
        ClockFont.CLIMATE_CRISIS, TextFont.SPACE_GROTESK, ClockStyle.CHROME, ScreenFx.GLITTER,
        pack = ClickPack.LIQUID_CHROME, dock = DockStyle.CHROME_PILL,
    ),
    DRIP_GOLD(
        "Drip Gold", IconMaterial.DRIP_GOLD, ThemeMode.GRAPHITE, IconMotion.FLOAT, TouchFx.CHROME,
        ClockFont.RUBIK_WET_PAINT, TextFont.SYNE, ClockStyle.DRIP, ScreenFx.GLITTER,
        fx = setOf(IconFx.CROWN, IconFx.SHINE), pack = ClickPack.CROWN_RIG, dock = DockStyle.MELTING,
    ),
    HOLO_Y2K(
        "Holo Y2K", IconMaterial.HOLO, ThemeMode.AURORA, IconMotion.ORBIT, TouchFx.STARDUST,
        ClockFont.MONOTON, TextFont.OUTFIT, ClockStyle.RAINBOW, ScreenFx.GLITTER, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.HOLOGRAM, IconFx.STARDUST), pack = ClickPack.HOLO_Y2K, dock = DockStyle.FLOATING,
    ),
    BUBBLEGUM(
        "Bubblegum", IconMaterial.BUBBLEGUM, ThemeMode.CANDY, IconMotion.JELLY, TouchFx.BUBBLES,
        ClockFont.RUBIK_BUBBLES, TextFont.FREDOKA, ClockStyle.JELLY, ScreenFx.BUBBLES, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.BUBBLES), pack = ClickPack.BUBBLEGUM, dock = DockStyle.CHROME_PILL,
    ),
    TOXIC_DRIP(
        "Toxic Drip", IconMaterial.TOXIC, ThemeMode.GRID, IconMotion.JELLY, TouchFx.CHROME,
        ClockFont.CREEPSTER, TextFont.CHAKRA_PETCH, ClockStyle.GLITCH, ScreenFx.CHROME_RAIN,
        shape = IconShape.DROP, fx = setOf(IconFx.SMOKE), pack = ClickPack.LIQUID_CHROME, dock = DockStyle.MELTING,
    ),
    ICE_CHROME(
        "Ice Chrome", IconMaterial.ICE, ThemeMode.OCEAN, IconMotion.BREATHE, TouchFx.SNOWFLAKES,
        ClockFont.TILT_PRISM, TextFont.EXO_2, ClockStyle.ICE, ScreenFx.SNOW, drips = false,
        shape = IconShape.HEXAGON, fx = setOf(IconFx.FROST, IconFx.SNOWCAP), pack = ClickPack.FROST,
    ),
    OBSIDIAN(
        "Obsidian", IconMaterial.OBSIDIAN, ThemeMode.GRAPHITE, IconMotion.NONE, TouchFx.SPARKS,
        ClockFont.SYNCOPATE, TextFont.MANROPE, ClockStyle.ROLL, ScreenFx.NONE, drips = false, sparkles = false,
        shape = IconShape.SHARP, fx = setOf(IconFx.SHINE), pack = ClickPack.LUXURY, dock = DockStyle.INVISIBLE,
    ),
    MOLTEN(
        "Molten", IconMaterial.MOLTEN, ThemeMode.EMBER, IconMotion.FLOAT, TouchFx.EMBERS,
        ClockFont.HONK, TextFont.SORA, ClockStyle.FIRE, ScreenFx.EMBERS,
        fx = setOf(IconFx.EMBERS, IconFx.FIRE), pack = ClickPack.MOLTEN, dock = DockStyle.MELTING,
    ),
    ROSE_GOLD(
        "Rose Gold", IconMaterial.ROSE_GOLD, ThemeMode.CANDY, IconMotion.BREATHE, TouchFx.HEARTS,
        ClockFont.KALNIA_GLAZE, TextFont.LEXEND, ClockStyle.ROLL, ScreenFx.PETALS, drips = false,
        shape = IconShape.SOFT, fx = setOf(IconFx.HEARTS, IconFx.GLITTER), pack = ClickPack.LUXURY,
    ),
    VOLT(
        "Volt", IconMaterial.VOLT, ThemeMode.GRID, IconMotion.WOBBLE, TouchFx.SPARKS,
        ClockFont.WORKBENCH, TextFont.RAJDHANI, ClockStyle.NEON, ScreenFx.SCANLINES,
        fx = setOf(IconFx.LIGHTNING, IconFx.SCANLINES), pack = ClickPack.VOLT, dock = DockStyle.FLOATING,
    ),
    GALAXY_BRAIN(
        "Galaxy Brain", IconMaterial.GALAXY, ThemeMode.GALAXY, IconMotion.FLOAT, TouchFx.STARDUST,
        ClockFont.ORBITRON, TextFont.SORA, ClockStyle.CHROME, ScreenFx.METEORS, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.GALAXY, IconFx.STARDUST, IconFx.SATURN), pack = ClickPack.COSMIC, dock = DockStyle.FLOATING,
    ),
    RGB_GAMER(
        "RGB Gamer", IconMaterial.RGB, ThemeMode.RGB, IconMotion.DANCE, TouchFx.PIXELS,
        ClockFont.ORBITRON, TextFont.CHAKRA_PETCH, ClockStyle.RAINBOW, ScreenFx.RGB_GLOW, drips = false, sparkles = false,
        shape = IconShape.SHARP, fx = setOf(IconFx.RGB_RIM, IconFx.LIGHTNING), pack = ClickPack.VOLT, dock = DockStyle.GLASS,
    ),
    LASER_SHOW(
        "Laser Show", IconMaterial.LASER, ThemeMode.WARP, IconMotion.TILT, TouchFx.LIGHTNING,
        ClockFont.MONOTON, TextFont.RAJDHANI, ClockStyle.NEON, ScreenFx.LASERS, drips = false, sparkles = false,
        shape = IconShape.NONE, fx = setOf(IconFx.LASER_SCAN, IconFx.LASER_TRACE, IconFx.PULSE), pack = ClickPack.VOLT, dock = DockStyle.INVISIBLE,
    ),
    ANGEL(
        "Angel", IconMaterial.PEARL, ThemeMode.AUTO, IconMotion.FLOAT, TouchFx.STARDUST,
        ClockFont.KALNIA_GLAZE, TextFont.OUTFIT, ClockStyle.CHROME, ScreenFx.STARDUST, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.HALO, IconFx.GLITTER), pack = ClickPack.HOLO_Y2K, dock = DockStyle.FLOATING,
    ),
    LAVA_LAMP(
        "Lava Lamp", IconMaterial.LAVA, ThemeMode.LAVA_LAMP, IconMotion.MELT, TouchFx.EMBERS,
        ClockFont.RUBIK_BUBBLES, TextFont.FREDOKA, ClockStyle.BOUNCE, ScreenFx.EMBERS,
        shape = IconShape.BLOB, fx = setOf(IconFx.SMOKE), pack = ClickPack.MOLTEN, dock = DockStyle.MELTING,
    ),
    CYBER_PLASMA(
        "Cyber Plasma", IconMaterial.PLASMA, ThemeMode.MATRIX, IconMotion.GLITCH, TouchFx.PIXELS,
        ClockFont.WORKBENCH, TextFont.EXO_2, ClockStyle.GLITCH, ScreenFx.CODE_RAIN, drips = false,
        shape = IconShape.HEXAGON, fx = setOf(IconFx.HOLOGRAM, IconFx.LASER_SCAN), pack = ClickPack.COSMIC, dock = DockStyle.GLASS,
    ),
    ;

    fun applyTo(s: LauncherSettings) = s.copy(
        material = material, theme = theme, iconMotion = motion, touchFx = touchFx, drips = drips, sparkles = sparkles,
        clockFont = clockFont, textFont = textFont, clockStyle = clockStyle, screenFx = screenFx,
        iconShape = shape, iconFx = fx, clickPack = pack, dockStyle = dock,
    )

    fun matches(s: LauncherSettings) = s.material == material && s.theme == theme && s.iconMotion == motion &&
        s.touchFx == touchFx && s.clockFont == clockFont && s.screenFx == screenFx && s.iconShape == shape &&
        s.iconFx == fx && s.clickPack == pack
}

/**
 * A random look: material, shape, background, motion, taps, click pack, fonts, clock, dock,
 * overlays, up to three icon effects and the buddy. Layout and behavior choices stay put.
 */
fun LauncherSettings.surprise(random: kotlin.random.Random = kotlin.random.Random.Default): LauncherSettings {
    val fxCount = random.nextInt(0, 4)
    return copy(
        material = IconMaterial.entries.filter { it != IconMaterial.ORIGINAL }.random(random),
        theme = ThemeMode.entries.random(random),
        iconMotion = IconMotion.entries.random(random),
        touchFx = TouchFx.entries.random(random),
        clockFont = ClockFont.entries.random(random),
        textFont = TextFont.entries.random(random),
        clockStyle = ClockStyle.entries.random(random),
        screenFx = ScreenFx.entries.random(random),
        iconShape = IconShape.entries.random(random),
        iconFx = IconFx.entries.shuffled(random).take(fxCount).toSet(),
        labelStyle = IconLabel.entries.random(random),
        clickPack = ClickPack.entries.random(random),
        dockStyle = DockStyle.entries.random(random),
        buddySpecies = BuddySpecies.entries.random(random),
        buddyArt = BuddyArt.entries.random(random),
        drips = random.nextBoolean(),
        sparkles = random.nextBoolean(),
        mood = random.nextInt(4, 13) / SetupCode.MOOD_STEPS.toFloat(),
    )
}
