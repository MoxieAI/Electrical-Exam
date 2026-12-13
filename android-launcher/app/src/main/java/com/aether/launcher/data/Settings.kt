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
    HEART("Heart"),
    STAR("Star"),
    PUMPKIN("Pumpkin"),
    LANTERN("Lantern"),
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
    ARCANE("Arcane tower"),
    RADAR("Radar ops"),
    BLUEPRINT("Blueprint math"),
    SPARKLE("Magical sparkle"),
    SILK("Pink silk"),
    SHATTER("Shatter"),
    TOON("Toon sunburst"),
    ZINE("Punk zine"),
    GOTHIC("Gothic night"),
    HARVEST("Pumpkin patch"),
    HOLI("Holi colors"),
    VALENTINE("Valentine hearts"),
    WINTER_NIGHT("Christmas eve"),
    DIWALI("Diwali night"),
    HANUKKAH("Hanukkah lights"),
    KWANZAA("Kwanzaa kinara"),
    LUNAR("Lunar lanterns"),
    // The world tour: places and things, painted from scratch.
    DINER("Snack bar"),
    SKIES("Blue skies"),
    HIGHWAY("Night drive"),
    SAFARI("Safari sunset"),
    ORRERY("Solar system"),
    STARGAZE("Constellations"),
    DUNES("Desert pyramids"),
    ATLAS("Explorer's map"),
    CIRCUIT("Circuit board"),
    FOREST("Forest glade"),
    REEF("Coral reef"),
    DINO("Dino valley"),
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
    SPELL("Spell circle"),
    TARGET("Target lock"),
    EQUATION("Equations"),
    WAND("Magic wand"),
    BOWS("Bows and hearts"),
    SLASH("Claw slash"),
    BOING("Boing!"),
    SPRAY("Spray splat"),
    BAT_SWARM("Bat swarm"),
    PUMPKIN("Jack-o'-lantern"),
    GULAL("Color burst"),
    KISS("Kiss"),
    GIFT("Gift pop"),
    RANGOLI("Rangoli bloom"),
    DREIDEL("Dreidel spin"),
    DRUM("Drum beat"),
    FIRECRACKER("Firecrackers"),
    SNACKS("Snack pop"),
    PAPER_PLANES("Paper planes"),
    NITRO("Nitro burst"),
    PAWS("Paw prints"),
    PLANETS("Mini planets"),
    CONSTELLATION("Constellation"),
    SAND("Sand burst"),
    PIN_DROP("Map pin"),
    CIRCUIT("Circuit pulse"),
    LEAVES("Leaf swirl"),
    FISH("Fish dart"),
    STOMP("Dino stomp"),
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
    CINZEL_DECORATIVE("Spellbook"),
    UNIFRAKTUR("Blackletter"),
    BLACK_OPS("Black Ops"),
    MAJOR_MONO("Major Mono"),
    CHERRY_BOMB("Cherry Bomb"),
    PACIFICO("Pacifico"),
    RUBIK_GLITCH("Glitch"),
    BANGERS("Bangers"),
    LUCKIEST_GUY("Luckiest Guy"),
    PERMANENT_MARKER("Marker"),
    METAL_MANIA("Metal Mania"),
    PIRATA_ONE("Pirata"),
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
    UNCIAL_ANTIQUA("Uncial (wizard)"),
    STARDOS_STENCIL("Stencil (military)"),
    SHARE_TECH_MONO("Terminal (math)"),
    SNIGLET("Sniglet (magic)"),
    QUICKSAND("Quicksand (girly)"),
    BEBAS_NEUE("Bebas (edgy)"),
    CHEWY("Chewy (cartoon)"),
    SPECIAL_ELITE("Typewriter (punk)"),
    GRENZE_GOTISCH("Gotisch (goth)"),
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
    RUNES("Floating runes"),
    HUD("Tactical HUD"),
    FORMULAS("Formulas"),
    SPARKLES("Magic sparkles"),
    BOWS("Falling bows"),
    CRACKED("Cracked glass"),
    ACTION_LINES("Action lines"),
    SPRAY_PAINT("Spray paint"),
    BATS("Bats and fog"),
    GHOSTS("Ghosts"),
    COLOR_POWDER("Color powder"),
    CANDY_HEARTS("Candy hearts"),
    STRING_LIGHTS("String lights"),
    FIREWORKS("Fireworks"),
    GELT("Dreidels and gelt"),
    KENTE("Kente ribbons"),
    SKY_LANTERNS("Sky lanterns"),
    SPRINKLES("Falling sprinkles"),
    CLOUDS("Drifting clouds"),
    LIGHT_TRAILS("Light trails"),
    BUTTERFLIES("Butterflies"),
    ASTEROIDS("Asteroid belt"),
    CONSTELLATIONS("Constellations"),
    SANDSTORM("Blowing sand"),
    ROUTES("Map routes"),
    DATA_PULSES("Data pulses"),
    FALLING_LEAVES("Falling leaves"),
    FISH_SCHOOL("Fish school"),
    PTEROS("Gliding pteros"),
}

/**
 * Who lives on your dock. Every buddy shares the same brain and physics (naps, hops,
 * melts, catches taps); each has its own body and a quirk tied to the phone.
 */
/** The buddy series from the Blueprint, plus our own originals. */
enum class BuddySeries(val label: String) {
    CHROME_CREW("Chrome Crew"),
    AFTER_HOURS("After Hours"),
    SNACK_PACK("Snack Pack"),
    Y2K_RELICS("Y2K Relics"),
    CRITTERS("Critters"),
    MYTHICS("Mythics"),
    SPACE_STATION("Space Station"),
    JOB_SITE("Job Site"),
    LOCKER_ROOM("Locker Room"),
    SPOOKY_SEASON("Spooky Season"),
    MEME_LORDS("Meme Lords"),
    ORIGINALS("Originals"),
    WORLD_TOUR("World Tour"),
}

/** Every buddy. Order is part of the share-code format: only ever add at the end. */
enum class BuddySpecies(val label: String, val quirk: String, val series: BuddySeries) {
    DRIP("Drip", "a chrome droplet that melts into a puddle and reforms somewhere new", BuddySeries.CHROME_CREW),
    VOLT("Volt", "crackles with sparks, glows on the charger and fizzles at low battery", BuddySeries.CHROME_CREW),
    MERC("Merc", "a chrome cat with orbiting beads who naps on the dock", BuddySeries.CHROME_CREW),
    GLITCHY("Glitchy", "a pixel ghost that phases through icons and tears now and then", BuddySeries.CHROME_CREW),
    LIL_CROWN("Lil Crown", "struts the dock and fixes his crown; cheers at inbox zero", BuddySeries.CHROME_CREW),
    BUBBS("Bubbs", "blows bubbles and swells up when messages pile in", BuddySeries.CHROME_CREW),
    LUNA("Luna", "shows tonight's real moon phase", BuddySeries.SPACE_STATION),
    ROCK("Rock", "does absolutely nothing; will be the best-seller", BuddySeries.MEME_LORDS),
    KIT("Kit", "a kitsune who grows a tail for every unread notification, up to 9", BuddySeries.MYTHICS),
    BOBA("Boba", "one tapioca pearl per 10% battery", BuddySeries.SNACK_PACK),
    BENNY("Benny", "a breaker panel who trips when 20 notifications stack up", BuddySeries.JOB_SITE),
    NIGHT_BUNNY("Night Bunny", "goth-cute bunny with a bow and a skull clip", BuddySeries.ORIGINALS),
    FROSTY("Frosty", "a penguin who skates the dock and frosts your icons when it's cold out", BuddySeries.CHROME_CREW),
    MAGMA("Magma", "a lava slug with a glowing trail", BuddySeries.CHROME_CREW),
    ZORP("Zorp", "a tiny UFO that beams up apps you never open", BuddySeries.CHROME_CREW),
    TOXIE("Toxie", "a toxic frog who tongue-catches flies and burps at inbox zero", BuddySeries.CHROME_CREW),
    DISCO("Disco", "a mirror ball that spins and throws light spots while music plays", BuddySeries.AFTER_HOURS),
    SPARKY("Sparky", "a walking outlet who plugs into the app you open", BuddySeries.AFTER_HOURS),
    KOI("Koi", "swims through the air and ripples where you tap", BuddySeries.AFTER_HOURS),
    SWEEP("Sweep", "a robot vacuum that sweeps cleared notifications into a pile", BuddySeries.AFTER_HOURS),
    MOTH("Moth", "night only; flutters around your most-used app", BuddySeries.AFTER_HOURS),
    GUMMY("Gummy", "a gummy bear that squishes and jiggles when flung", BuddySeries.AFTER_HOURS),
    SNAIL_MAIL("Snail Mail", "slowly carries new mail to the mail icon", BuddySeries.AFTER_HOURS),
    NIMBUS("Nimbus", "a cloud that rains when it's really raining and suntans when it's hot", BuddySeries.AFTER_HOURS),
    PIXIE("Pixie", "a Y2K butterfly that leaves glitter trails", BuddySeries.AFTER_HOURS),
    DRONE("Drone", "scans the screen and delivers your downloads", BuddySeries.AFTER_HOURS),
    POPCORN("Popcorn", "pops a kernel for every notification", BuddySeries.SNACK_PACK),
    TOASTY("Toasty", "a toaster with legs; toast pops when a text lands", BuddySeries.SNACK_PACK),
    RAMEN("Ramen", "its steam is your battery level", BuddySeries.SNACK_PACK),
    SPRINKLES("Sprinkles", "a donut that rolls along the dock", BuddySeries.SNACK_PACK),
    WIGGLES("Wiggles", "a gummy worm that wiggles and peeks out", BuddySeries.SNACK_PACK),
    YOLK("Yolk", "an egg that cracks a little more every day of your streak", BuddySeries.SNACK_PACK),
    BEAN("Bean", "a coffee cup that fills in the morning and gets jittery after 3pm", BuddySeries.SNACK_PACK),
    DILL("Dill", "a pickle who makes a sour face at spam", BuddySeries.SNACK_PACK),
    MAKI("Maki", "a sushi roll that rides the dock like a conveyor belt", BuddySeries.SNACK_PACK),
    FLIP("Flip", "a flip phone that snaps open when a call comes in", BuddySeries.Y2K_RELICS),
    DISC("Disc", "an iridescent CD that skips when the Wi-Fi drops", BuddySeries.Y2K_RELICS),
    FLOPPY("Floppy", "saves your setup with a chunky click", BuddySeries.Y2K_RELICS),
    TAPE("Tape", "a cassette whose reels turn while music plays", BuddySeries.Y2K_RELICS),
    DIAL_UP("Dial-Up", "an old modem that screeches when the Wi-Fi comes back", BuddySeries.Y2K_RELICS),
    LAVA("Lava", "a lava lamp whose blobs rise with your battery", BuddySeries.Y2K_RELICS),
    CURSOR("Cursor", "a mouse pointer that turns into an hourglass while charging", BuddySeries.Y2K_RELICS),
    PAGER("Pager", "beeps and shows your unread count", BuddySeries.Y2K_RELICS),
    POCKET_PET("Pocket Pet", "an egg-shaped console with its own tiny pet inside", BuddySeries.Y2K_RELICS),
    POP_UP("Pop-Up", "an old pop-up window that closes itself with an X", BuddySeries.Y2K_RELICS),
    AXO("Axo", "an axolotl whose gills regrow while you charge", BuddySeries.CRITTERS),
    CAPY("Capy", "a capybara who soaks in the notification pool, completely unbothered", BuddySeries.CRITTERS),
    BANDIT("Bandit", "a raccoon who hides your most-ignored app in a trash can", BuddySeries.CRITTERS),
    SLO("Slo", "a sloth who barely moves", BuddySeries.CRITTERS),
    WHEELS("Wheels", "a hamster whose wheel spins faster while charging", BuddySeries.CRITTERS),
    INKY("Inky", "an octopus who holds eight things at once", BuddySeries.CRITTERS),
    GLO("Glo", "a jellyfish that glows brighter at night", BuddySeries.CRITTERS),
    BUZZ("Buzz", "a bee who pollinates your most-used apps so they shine", BuddySeries.CRITTERS),
    HONK("Honk", "a goose; pure chaos", BuddySeries.CRITTERS),
    COO("Coo", "a pigeon who delivers messages to the right app", BuddySeries.CRITTERS),
    MOCHI("Mochi", "a puppy who fetches the app you search for", BuddySeries.CRITTERS),
    FANG("Fang", "a bat who hangs upside down at night", BuddySeries.CRITTERS),
    HOARD("Hoard", "a mini dragon sleeping on a gold pile", BuddySeries.MYTHICS),
    BLAZE("Blaze", "a phoenix that burns out at 1% and is reborn when you plug in", BuddySeries.MYTHICS),
    BOULDER("Boulder", "a chrome golem who guards your hidden apps", BuddySeries.MYTHICS),
    WISP("Wisp", "a floating flame that follows your finger", BuddySeries.MYTHICS),
    KRAKEN("Kraken", "tentacles that drag notifications down", BuddySeries.MYTHICS),
    YETI("Yeti", "a snow beast who leaves footprints in the snow", BuddySeries.MYTHICS),
    PRISM("Prism", "a holo unicorn who shoots a rainbow at inbox zero", BuddySeries.MYTHICS),
    ASTRO("Astro", "an astronaut floating in zero-g, tethered to the dock", BuddySeries.SPACE_STATION),
    VOID("Void", "a black hole that swallows the notifications you clear", BuddySeries.SPACE_STATION),
    STREAK("Streak", "a comet that streaks across when a new app installs", BuddySeries.SPACE_STATION),
    RINGO("Ringo", "Saturn; its rings orbit like a loading bar", BuddySeries.SPACE_STATION),
    PING("Ping", "a satellite that beeps and blinks", BuddySeries.SPACE_STATION),
    MULTIMETER_MIKE("Multimeter Mike", "reads your battery like voltage", BuddySeries.JOB_SITE),
    WIRE_NUT("Wire Nut", "a twisty cap that twists apps together", BuddySeries.JOB_SITE),
    HARD_HAT_HANK("Hard Hat Hank", "a safety inspector with a clipboard", BuddySeries.JOB_SITE),
    CONDUIT("Conduit", "a conduit snake that slithers along the run", BuddySeries.JOB_SITE),
    BULB("Bulb", "a lightbulb that lights up with ideas", BuddySeries.JOB_SITE),
    LINEBACKER("Linebacker", "tackles spam notifications off the screen", BuddySeries.LOCKER_ROOM),
    PINNER("Pinner", "a wrestler who pins a notification for a 3-count", BuddySeries.LOCKER_ROOM),
    HOOPER("Hooper", "dunks cleared notifications into a hoop", BuddySeries.LOCKER_ROOM),
    GYM_RAT("Gym Rat", "lifts heavier the more you move", BuddySeries.LOCKER_ROOM),
    THE_REF("The Ref", "throws a flag when you've been on too long", BuddySeries.LOCKER_ROOM),
    SHEETS("Sheets", "a bedsheet ghost who says boo when you unlock at night", BuddySeries.SPOOKY_SEASON),
    JACK("Jack", "a pumpkin that glows brighter as it gets darker", BuddySeries.SPOOKY_SEASON),
    BONES("Bones", "a skeleton who falls apart when you shake the phone", BuddySeries.SPOOKY_SEASON),
    WICK("Wick", "a candle that melts as the battery drops", BuddySeries.SPOOKY_SEASON),
    LOAF("Loaf", "a cat in loaf form who blinks once every few minutes", BuddySeries.MEME_LORDS),
    NANA("Nana", "a banana, for scale", BuddySeries.MEME_LORDS),
    LEFTY("Lefty", "a sock looking for its pair", BuddySeries.MEME_LORDS),
    QUACK("Quack", "a rubber duck who nods while you type", BuddySeries.MEME_LORDS),
    SHROOM("Shroom", "grows taller the longer you leave your phone alone", BuddySeries.MEME_LORDS),
    JETT("Jett", "a little prop plane whose propeller never stops", BuddySeries.WORLD_TOUR),
    REVS("Revs", "a race car whose engine revs while you charge", BuddySeries.WORLD_TOUR),
    ROAR("Roar", "a lion cub whose mane fluffs up when the battery is full", BuddySeries.WORLD_TOUR),
    SCARAB("Scarab", "a golden beetle that rolls a little sun", BuddySeries.WORLD_TOUR),
    ATLAS("Atlas", "a little globe that never stops spinning", BuddySeries.WORLD_TOUR),
    CHIP("Chip", "a microchip whose lights blink while it thinks", BuddySeries.WORLD_TOUR),
    SPROUT("Sprout", "a seedling that sways in the breeze", BuddySeries.WORLD_TOUR),
    FINN("Finn", "a fish who blows bubbles", BuddySeries.WORLD_TOUR),
    REX("Rex", "a tiny dinosaur with a big stomp", BuddySeries.WORLD_TOUR),
    STELLA("Stella", "a star who shines brighter at night", BuddySeries.WORLD_TOUR),
}

/** How the buddy is drawn: the same rig under 21 render styles. Only ever add at the end. */
enum class BuddyArt(val label: String) {
    CHROME("Liquid chrome"),
    FLAT("Flat cartoon"),
    PIXEL("Pixel 8-bit"),
    NEON("Neon line"),
    SKETCH("Sticker doodle"),
    CLAY("Claymation"),
    HOLO("Holo card"),
    INFLATED("Inflated Y2K"),
    FELT("Felt plushie"),
    CROCHET("Crochet"),
    RUBBER_HOSE("Rubber hose"),
    CHIBI("Chibi anime"),
    LOW_POLY("Low-poly vapor"),
    GUMMY("Gummy glass"),
    GRAFFITI("Graffiti"),
    ORIGAMI("Origami"),
    ASCII("ASCII terminal"),
    STAINED_GLASS("Stained glass"),
    TATTOO("Tattoo flash"),
    HALFTONE("Comic halftone"),
    SHADOW("Shadow"),
}

/** The buddy's personality: a preset of trait weights the brain uses to choose what to do. */
enum class Personality(val label: String, val blurb: String) {
    HYPE_MAN("Hype Man", "celebrates everything"),
    ROASTER("Roaster", "gentle roasts"),
    ZEN_MONK("Zen Monk", "calm; breathes with you"),
    DRAMA_QUEEN("Drama Queen", "faints at 5% battery"),
    COACH("Coach", "pep talks and streaks"),
    CONSPIRACY("Conspiracy Guy", "suspicious of the calendar"),
    BUTLER("Butler", "formal and tidy"),
    CHAOS_GREMLIN("Chaos Gremlin", "knocks things over, apologizes"),
    SHY("Shy", "hides when you look"),
    GRANDPA("Grandpa", "slow, wise, naps a lot"),
}

/** How far the buddies may wander: the user's leash on their free will. */
enum class Freedom(val label: String, val blurb: String) {
    FREE_ROAM("Free roam", "climb the icons, sit on the clock, go on adventures"),
    CHILL("Chill", "stay on the dock and do their own thing"),
    STAY_HOME("Stay home", "stay in one spot (drop them where you like)"),
    ASLEEP("Asleep", "nap until you call them"),
}

/** How the buddies sound when sounds are on. */
enum class BuddyVoice(val label: String) {
    BEEPS("Beeps"),
    GIBBERISH("Gibberish"),
    WHISTLES("Whistles"),
    SILENT("Silent"),
}

/** How the app drawer lays apps out. Every layout has the A–Z rail on the right. */
enum class DrawerLayout(val label: String) {
    GRID("Grid"),
    COVER_FLOW("Cover flow"),
    WHEEL("Jukebox wheel"),
    LIST("List"),
    ORBIT("Orbit"),
}

/** What a dragging finger leaves behind. [MATCH] follows the tap style. */
enum class TrailFx(val label: String) {
    MATCH("Match taps"),
    OFF("Off"),
    COMET("Comet"),
    NEON("Neon ribbon"),
    RAINBOW("Rainbow ribbon"),
    FIRE("Fire"),
    LIGHTNING("Lightning"),
    MAGIC("Magic dust"),
    RUNES("Rune trail"),
    TRACERS("Tracers"),
    CHALK("Chalk"),
    SPRAY("Spray paint"),
    INK("Ink brush"),
    BATS("Bat swarm"),
    HEARTS("Heart string"),
    SLASH("Blade slash"),
    ECTO("Ectoplasm"),
    SPLASH("Color splash"),
    CUPID("Cupid's ribbon"),
    CANDY_CANE("Candy cane"),
    SPARKLER("Sparkler"),
    STARLIGHT("Starlight"),
    KENTE("Kente weave"),
    DRAGON("Dragon"),
    SPRINKLE("Sprinkles"),
    CONTRAIL("Contrail"),
    SKID("Tire tracks"),
    PAWS("Paw prints"),
    MOONS("Little moons"),
    STAR_LINE("Star line"),
    SAND("Sand trail"),
    ROUTE("Dotted route"),
    TRACE("Circuit trace"),
    VINE("Vine"),
    BUBBLE_STREAM("Bubble stream"),
    TRACKS("Dino tracks"),
}

/** How home pages turn when you swipe between them. */
enum class PageFx(val label: String) {
    SLIDE("Slide"),
    CUBE("Cube"),
    FLIP("Card flip"),
    STACK("Card stack"),
    ZOOM("Zoom"),
    PORTAL("Portal"),
    ROTATE("Wheel"),
    ACCORDION("Accordion"),
    MELT("Melt"),
    GLITCH("Glitch"),
    DOOR("Creaky door"),
    SPIN("Pinwheel"),
    HEART("Heart reveal"),
    CURTAIN("Curtain drop"),
}

/** The look of cards in the notification center. [AUTO] follows the sky. */
enum class CardSkin(val label: String) {
    AUTO("Match the world"),
    GLASS("Glass"),
    SCROLL("Spell scroll"),
    DOSSIER("Field dossier"),
    GRAPH("Graph paper"),
    SPARKLE("Sparkle"),
    SATIN("Satin"),
    SHARD("Shard"),
    COMIC("Comic panel"),
    ZINE("Zine cutout"),
    GOTHIC("Gothic"),
    TOMBSTONE("Tombstone"),
    POWDER("Color splash"),
    LOVE_LETTER("Love letter"),
    GIFT_TAG("Gift tag"),
    RANGOLI("Rangoli"),
    STARLIT("Blue and silver"),
    KENTE("Kente"),
    RED_ENVELOPE("Red envelope"),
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
    val personality: Personality = Personality.HYPE_MAN,
    val freedom: Freedom = Freedom.FREE_ROAM,
    /** Up to two more buddies who live with the main one; null leaves the slot empty. */
    val crew2: BuddySpecies? = null,
    val crew3: BuddySpecies? = null,
    val voice: BuddyVoice = BuddyVoice.GIBBERISH,
    /** Buddies decide what to do on their own: needs, activities, adventures and rare moments. */
    val buddyLife: Boolean = true,
    /** Tiny synth sounds for taps, launches and the buddies. Off by default; muted when the phone is on silent. */
    val sounds: Boolean = false,
    /** Weather on the screen: rain on the glass, thunder, snow, frost, heat shimmer. Where it comes from is [weatherSource]. */
    val weatherFx: Boolean = false,
    /** With the audio permission, the buddy dances and the home screen pulses to the real beat. */
    val beatSync: Boolean = false,
    /** 11 pm to 7 am and whenever Do Not Disturb is on: no sounds, no surprises, buddies sleep. */
    val quietHours: Boolean = true,
    /** A second overlay stacked on the first. */
    val screenFx2: ScreenFx = ScreenFx.NONE,
    /** Overlays draw over everything, icons and app drawer included, instead of behind the icons. */
    val overlayFront: Boolean = false,
    val trailFx: TrailFx = TrailFx.MATCH,
    val pageFx: PageFx = PageFx.SLIDE,
    /** Pulling down on the home screen opens Aether's own notification center instead of the system shade. */
    val notificationCenter: Boolean = true,
    val cardSkin: CardSkin = CardSkin.AUTO,
    /** How the cards look and move on top of their style. Kept on the phone, never in share codes. */
    val cardLook: CardLook = CardLook(),
    /** A Google font, or one you imported, that replaces [clockFont]; empty uses [clockFont]. See [Faces]. */
    val clockFace: String = "",
    /** The same for [textFont]. */
    val textFace: String = "",

    // ---- Aether OS: device-level, never in share codes ----
    /** Aether's own status bar on the home screen: time, alerts, network, sound and battery in the theme. */
    val statusBar: Boolean = true,
    /** Aether's own control center: the Controls button in the notification center and the right of the status bar. */
    val controlCenter: Boolean = true,
    /** Which tiles the control center shows and how it looks. */
    val controlLook: ControlLook = ControlLook(),
    /**
     * Split the pull-down like a phone's shade: the right half opens the control center, the
     * left half the notifications. Off, pulling down anywhere opens the notifications.
     */
    val splitPullDown: Boolean = false,
    /** Hold the status bar (or Recents in the control center) for Aether's app switcher. */
    val appSwitcher: Boolean = true,
    /** A short boot animation when the launcher starts fresh. */
    val bootIntro: Boolean = true,
    /** Double-tap empty space on home to lock the phone. Needs Aether's accessibility service. */
    val doubleTapLock: Boolean = false,
    /** Where the weather on the screen comes from: the real sky, one you pick, or your unread pile. */
    val weatherSource: WeatherSource = WeatherSource.REAL,
    /** The weather you picked, when [weatherSource] is [WeatherSource.PICK]. */
    val pickedSky: Sky = Sky.RAIN,
    /** The little lights that drift up the screen. */
    val motes: Motes = Motes.AUTO,
    /** Your tap effect bursts over other apps too. Needs Aether's accessibility switch. */
    val fxOverApps: Boolean = false,
    /** With [fxOverApps], scrolling in other apps draws your swipe trail too. */
    val appTrails: Boolean = true,
)

/** Nothing drifts over the wallpaper: no overlays and no floating dots. */
val LauncherSettings.nothingOverWallpaper: Boolean
    get() = screenFx == ScreenFx.NONE && screenFx2 == ScreenFx.NONE && motes != Motes.ON

/** Takes every overlay and the floating dots off, leaving just the wallpaper. */
fun LauncherSettings.clearOverWallpaper(): LauncherSettings = copy(screenFx = ScreenFx.NONE, screenFx2 = ScreenFx.NONE, motes = Motes.OFF)

/**
 * Turns one overlay on or off across the two overlay slots: off if it's showing, else into
 * the first free slot, else in place of the second one.
 */
fun LauncherSettings.toggleOverlay(fx: ScreenFx): LauncherSettings = when {
    fx == ScreenFx.NONE -> this
    screenFx == fx -> copy(screenFx = screenFx2, screenFx2 = ScreenFx.NONE)
    screenFx2 == fx -> copy(screenFx2 = ScreenFx.NONE)
    screenFx == ScreenFx.NONE -> copy(screenFx = fx)
    else -> copy(screenFx2 = fx)
}

/** Where the rain, thunder, snow and sun on the screen come from. */
enum class WeatherSource(val label: String, val hint: String) {
    REAL("Real weather", "What it's doing outside right now. It only rains on the screen when it's raining where you are"),
    PICK("I'll pick", "The same weather all the time, whatever it's doing outside"),
    NOTIFICATIONS("My notifications", "Clouds with a few unread, rain past 5, thunder past 20 and a rainbow when you clear them all"),
}

/** The near layer of the sky: little lights drifting up the screen. */
enum class Motes(val label: String) {
    /** On over Aether's skies, off over your own wallpaper. */
    AUTO("Match the background"),
    OFF("None"),
    ON("Always"),
}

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
    /** The themed worlds also move in a buddy and set the trail, page turn and a second overlay. */
    val buddy: BuddySpecies? = null,
    val art: BuddyArt? = null,
    val screenFx2: ScreenFx = ScreenFx.NONE,
    val trail: TrailFx = TrailFx.MATCH,
    val page: PageFx = PageFx.SLIDE,
    /** The seasonal worlds wear fonts from the font library (see [Faces]). */
    val face: String = "",
    val textFace: String = "",
    /** The Google Fonts season a world comes from, if any. */
    val season: Season? = null,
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

    // ---- The nine themed worlds ----
    WIZARD(
        "Wizard", IconMaterial.GALAXY, ThemeMode.ARCANE, IconMotion.FLOAT, TouchFx.SPELL,
        ClockFont.CINZEL_DECORATIVE, TextFont.UNCIAL_ANTIQUA, ClockStyle.CHROME, ScreenFx.RUNES, drips = false,
        shape = IconShape.HEXAGON, fx = setOf(IconFx.HALO, IconFx.STARDUST), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.WISP, art = BuddyArt.STAINED_GLASS, screenFx2 = ScreenFx.FIREFLIES, trail = TrailFx.RUNES, page = PageFx.PORTAL,
    ),
    MILITARY(
        "Military", IconMaterial.CARBON, ThemeMode.RADAR, IconMotion.NONE, TouchFx.TARGET,
        ClockFont.BLACK_OPS, TextFont.STARDOS_STENCIL, ClockStyle.SPLIT_FLAP, ScreenFx.HUD, drips = false, sparkles = false,
        shape = IconShape.SHARP, fx = setOf(IconFx.PULSE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.DRONE, art = BuddyArt.LOW_POLY, trail = TrailFx.TRACERS, page = PageFx.STACK,
    ),
    MATH(
        "Math Lab", IconMaterial.ICE, ThemeMode.BLUEPRINT, IconMotion.ORBIT, TouchFx.EQUATION,
        ClockFont.MAJOR_MONO, TextFont.SHARE_TECH_MONO, ClockStyle.TYPEWRITER, ScreenFx.FORMULAS, drips = false,
        shape = IconShape.DIAMOND, fx = setOf(IconFx.LASER_TRACE, IconFx.SATURN), dock = DockStyle.GLASS,
        buddy = BuddySpecies.PRISM, art = BuddyArt.SKETCH, trail = TrailFx.CHALK, page = PageFx.CUBE,
    ),
    MAGICAL_GIRL(
        "Magical Girl", IconMaterial.PEARL, ThemeMode.SPARKLE, IconMotion.FLOAT, TouchFx.WAND,
        ClockFont.CHERRY_BOMB, TextFont.SNIGLET, ClockStyle.RAINBOW, ScreenFx.SPARKLES, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.HALO, IconFx.GLITTER, IconFx.HEARTS), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.LUNA, art = BuddyArt.CHIBI, screenFx2 = ScreenFx.HEARTS, trail = TrailFx.MAGIC, page = PageFx.FLIP,
    ),
    GIRLY(
        "Pink Silk", IconMaterial.ROSE_GOLD, ThemeMode.SILK, IconMotion.BREATHE, TouchFx.BOWS,
        ClockFont.PACIFICO, TextFont.QUICKSAND, ClockStyle.ROLL, ScreenFx.BOWS, drips = false,
        shape = IconShape.SOFT, fx = setOf(IconFx.HEARTS, IconFx.SHINE), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.MOCHI, art = BuddyArt.FELT, screenFx2 = ScreenFx.GLITTER, trail = TrailFx.HEARTS, page = PageFx.ZOOM,
    ),
    EDGY(
        "Edgy", IconMaterial.OBSIDIAN, ThemeMode.SHATTER, IconMotion.GLITCH, TouchFx.SLASH,
        ClockFont.RUBIK_GLITCH, TextFont.BEBAS_NEUE, ClockStyle.GLITCH, ScreenFx.CRACKED, drips = false, sparkles = false,
        shape = IconShape.SHARP, fx = setOf(IconFx.CRACKED, IconFx.LIGHTNING), dock = DockStyle.INVISIBLE,
        buddy = BuddySpecies.FANG, art = BuddyArt.TATTOO, screenFx2 = ScreenFx.FILM_GRAIN, trail = TrailFx.SLASH, page = PageFx.GLITCH,
    ),
    CARTOON(
        "Cartoon", IconMaterial.BUBBLEGUM, ThemeMode.TOON, IconMotion.BOUNCE, TouchFx.BOING,
        ClockFont.BANGERS, TextFont.CHEWY, ClockStyle.BOUNCE, ScreenFx.ACTION_LINES, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.EXTRUDE), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.BEAN, art = BuddyArt.RUBBER_HOSE, trail = TrailFx.INK, page = PageFx.ACCORDION,
    ),
    PUNK(
        "Punk", IconMaterial.TOXIC, ThemeMode.ZINE, IconMotion.SHAKE, TouchFx.SPRAY,
        ClockFont.PERMANENT_MARKER, TextFont.SPECIAL_ELITE, ClockStyle.GLITCH, ScreenFx.SPRAY_PAINT,
        shape = IconShape.PILL, fx = setOf(IconFx.CRACKED), dock = DockStyle.MELTING,
        buddy = BuddySpecies.BANDIT, art = BuddyArt.GRAFFITI, screenFx2 = ScreenFx.FILM_GRAIN, trail = TrailFx.SPRAY, page = PageFx.MELT,
    ),
    GOTH(
        "Goth", IconMaterial.PLASMA, ThemeMode.GOTHIC, IconMotion.SWING, TouchFx.BAT_SWARM,
        ClockFont.UNIFRAKTUR, TextFont.GRENZE_GOTISCH, ClockStyle.DRIP, ScreenFx.BATS,
        shape = IconShape.DROP, fx = setOf(IconFx.SMOKE), dock = DockStyle.MELTING,
        buddy = BuddySpecies.VOID, art = BuddyArt.SHADOW, trail = TrailFx.BATS, page = PageFx.ROTATE,
    ),

    // ---- The eight seasonal worlds, one for each seasonal collection on Google Fonts ----
    HALLOWEEN(
        "Halloween", IconMaterial.MOLTEN, ThemeMode.HARVEST, IconMotion.SWING, TouchFx.PUMPKIN,
        ClockFont.CREEPSTER, TextFont.CHEWY, ClockStyle.FIRE, ScreenFx.GHOSTS,
        shape = IconShape.PUMPKIN, fx = setOf(IconFx.SMOKE, IconFx.EMBERS), dock = DockStyle.MELTING,
        buddy = BuddySpecies.JACK, art = BuddyArt.CLAY, screenFx2 = ScreenFx.BATS, trail = TrailFx.ECTO, page = PageFx.DOOR,
        face = "Nosifer", textFace = "Mystery Quest", season = Season.HALLOWEEN,
    ),
    HOLI(
        "Holi", IconMaterial.HOLO, ThemeMode.HOLI, IconMotion.DANCE, TouchFx.GULAL,
        ClockFont.CHERRY_BOMB, TextFont.FREDOKA, ClockStyle.RAINBOW, ScreenFx.COLOR_POWDER, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.GLITTER), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.PRISM, art = BuddyArt.GUMMY, screenFx2 = ScreenFx.CONFETTI, trail = TrailFx.SPLASH, page = PageFx.SPIN,
        face = "Shrikhand", textFace = "Coiny", season = Season.HOLI,
    ),
    VALENTINES(
        "Valentine's", IconMaterial.ROSE_GOLD, ThemeMode.VALENTINE, IconMotion.HEARTBEAT, TouchFx.KISS,
        ClockFont.PACIFICO, TextFont.QUICKSAND, ClockStyle.ROLL, ScreenFx.CANDY_HEARTS, drips = false,
        shape = IconShape.HEART, fx = setOf(IconFx.HEARTS, IconFx.SHINE), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.COO, art = BuddyArt.CHIBI, screenFx2 = ScreenFx.PETALS, trail = TrailFx.CUPID, page = PageFx.HEART,
        face = "Love Light", textFace = "Courgette", season = Season.VALENTINES,
    ),
    CHRISTMAS(
        "Christmas", IconMaterial.DRIP_GOLD, ThemeMode.WINTER_NIGHT, IconMotion.SWING, TouchFx.GIFT,
        ClockFont.CINZEL_DECORATIVE, TextFont.FREDOKA, ClockStyle.ICE, ScreenFx.SNOW, drips = false,
        shape = IconShape.STAR, fx = setOf(IconFx.SNOWCAP, IconFx.GLITTER), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.YETI, art = BuddyArt.CROCHET, screenFx2 = ScreenFx.STRING_LIGHTS, trail = TrailFx.CANDY_CANE, page = PageFx.CURTAIN,
        face = "Mountains of Christmas", textFace = "Merienda", season = Season.CHRISTMAS,
    ),
    DIWALI(
        "Diwali", IconMaterial.DRIP_GOLD, ThemeMode.DIWALI, IconMotion.FLOAT, TouchFx.RANGOLI,
        ClockFont.KALNIA_GLAZE, TextFont.LEXEND, ClockStyle.CHROME, ScreenFx.FIREWORKS, drips = false,
        shape = IconShape.DIAMOND, fx = setOf(IconFx.HALO, IconFx.EMBERS), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.WICK, art = BuddyArt.STAINED_GLASS, screenFx2 = ScreenFx.SKY_LANTERNS, trail = TrailFx.SPARKLER, page = PageFx.PORTAL,
        face = "Rozha One", textFace = "Alkatra", season = Season.DIWALI,
    ),
    HANUKKAH(
        "Hanukkah", IconMaterial.ICE, ThemeMode.HANUKKAH, IconMotion.FLOAT, TouchFx.DREIDEL,
        ClockFont.SYNCOPATE, TextFont.QUICKSAND, ClockStyle.ROLL, ScreenFx.GELT, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.HALO, IconFx.STARDUST), dock = DockStyle.GLASS,
        buddy = BuddySpecies.BULB, art = BuddyArt.NEON, screenFx2 = ScreenFx.SNOW, trail = TrailFx.STARLIGHT, page = PageFx.FLIP,
        face = "Calistoga", textFace = "Varela Round", season = Season.HANUKKAH,
    ),
    KWANZAA(
        "Kwanzaa", IconMaterial.OBSIDIAN, ThemeMode.KWANZAA, IconMotion.DANCE, TouchFx.DRUM,
        ClockFont.BLACK_OPS, TextFont.OUTFIT, ClockStyle.BOUNCE, ScreenFx.KENTE, drips = false,
        shape = IconShape.SQUIRCLE, fx = setOf(IconFx.HALO, IconFx.SHINE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.CAPY, art = BuddyArt.FELT, screenFx2 = ScreenFx.EMBERS, trail = TrailFx.KENTE, page = PageFx.STACK,
        face = "Sankofa Display", textFace = "Savate", season = Season.KWANZAA,
    ),
    LUNAR_NEW_YEAR(
        "Lunar New Year", IconMaterial.MOLTEN, ThemeMode.LUNAR, IconMotion.SWING, TouchFx.FIRECRACKER,
        ClockFont.PIRATA_ONE, TextFont.SORA, ClockStyle.FIRE, ScreenFx.SKY_LANTERNS, drips = false,
        shape = IconShape.LANTERN, fx = setOf(IconFx.SHINE, IconFx.EMBERS), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.HOARD, art = BuddyArt.FLAT, screenFx2 = ScreenFx.FIREWORKS, trail = TrailFx.DRAGON, page = PageFx.CURTAIN,
        face = "Ma Shan Zheng", textFace = "Grandiflora One", season = Season.LUNAR_NEW_YEAR,
    ),

    // ---- The world tour: food, flight, cars, animals, planets, stars, pyramids, maps, tech, nature, the reef and dinosaurs ----
    SNACK_BAR(
        "Snack Bar", IconMaterial.BUBBLEGUM, ThemeMode.DINER, IconMotion.JELLY, TouchFx.SNACKS,
        ClockFont.RUBIK_BUBBLES, TextFont.FREDOKA, ClockStyle.BOUNCE, ScreenFx.SPRINKLES, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.SHINE), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.SPRINKLES, art = BuddyArt.INFLATED, screenFx2 = ScreenFx.CONFETTI, trail = TrailFx.SPRINKLE, page = PageFx.STACK,
        face = "Bagel Fat One", textFace = "DynaPuff",
    ),
    JET_SET(
        "Jet Set", IconMaterial.PEARL, ThemeMode.SKIES, IconMotion.FLOAT, TouchFx.PAPER_PLANES,
        ClockFont.SYNCOPATE, TextFont.OUTFIT, ClockStyle.ROLL, ScreenFx.CLOUDS, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.SHINE), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.JETT, art = BuddyArt.ORIGAMI, trail = TrailFx.CONTRAIL, page = PageFx.ZOOM,
        face = "Tilt Warp", textFace = "Varela Round",
    ),
    NIGHT_DRIVE(
        "Night Drive", IconMaterial.CARBON, ThemeMode.HIGHWAY, IconMotion.TILT, TouchFx.NITRO,
        ClockFont.BLACK_OPS, TextFont.BEBAS_NEUE, ClockStyle.SPLIT_FLAP, ScreenFx.LIGHT_TRAILS, drips = false, sparkles = false,
        shape = IconShape.SHARP, fx = setOf(IconFx.SHINE, IconFx.LASER_SCAN), dock = DockStyle.GLASS,
        buddy = BuddySpecies.REVS, art = BuddyArt.FLAT, screenFx2 = ScreenFx.RGB_GLOW, trail = TrailFx.SKID, page = PageFx.SLIDE,
        face = "Road Rage", textFace = "",
    ),
    SAFARI(
        "Safari", IconMaterial.DRIP_GOLD, ThemeMode.SAFARI, IconMotion.SWING, TouchFx.PAWS,
        ClockFont.LUCKIEST_GUY, TextFont.FREDOKA, ClockStyle.BOUNCE, ScreenFx.BUTTERFLIES, drips = false,
        shape = IconShape.SOFT, fx = setOf(IconFx.SHINE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.ROAR, art = BuddyArt.FELT, screenFx2 = ScreenFx.FIREFLIES, trail = TrailFx.PAWS, page = PageFx.ACCORDION,
        face = "Zen Tokyo Zoo", textFace = "",
    ),
    PLANETARY(
        "Planetary", IconMaterial.GALAXY, ThemeMode.ORRERY, IconMotion.ORBIT, TouchFx.PLANETS,
        ClockFont.ORBITRON, TextFont.SORA, ClockStyle.CHROME, ScreenFx.ASTEROIDS, drips = false,
        shape = IconShape.CIRCLE, fx = setOf(IconFx.SATURN, IconFx.GALAXY), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.RINGO, art = BuddyArt.HOLO, screenFx2 = ScreenFx.STARDUST, trail = TrailFx.MOONS, page = PageFx.ROTATE,
        face = "Rubik Moonrocks", textFace = "",
    ),
    STARGAZER(
        "Stargazer", IconMaterial.ICE, ThemeMode.STARGAZE, IconMotion.BREATHE, TouchFx.CONSTELLATION,
        ClockFont.SYNCOPATE, TextFont.QUICKSAND, ClockStyle.CHROME, ScreenFx.CONSTELLATIONS, drips = false,
        shape = IconShape.STAR, fx = setOf(IconFx.STARDUST, IconFx.HALO), dock = DockStyle.INVISIBLE,
        buddy = BuddySpecies.STELLA, art = BuddyArt.NEON, screenFx2 = ScreenFx.METEORS, trail = TrailFx.STAR_LINE, page = PageFx.FLIP,
        face = "Codystar", textFace = "",
    ),
    PYRAMIDS(
        "Pyramids", IconMaterial.DRIP_GOLD, ThemeMode.DUNES, IconMotion.FLOAT, TouchFx.SAND,
        ClockFont.CINZEL_DECORATIVE, TextFont.MANROPE, ClockStyle.CHROME, ScreenFx.SANDSTORM, drips = false,
        shape = IconShape.DIAMOND, fx = setOf(IconFx.SHINE, IconFx.HALO), dock = DockStyle.GLASS,
        buddy = BuddySpecies.SCARAB, art = BuddyArt.FLAT, trail = TrailFx.SAND, page = PageFx.DOOR,
        face = "Diplomata SC", textFace = "Almendra",
    ),
    EXPLORER(
        "Explorer", IconMaterial.PEARL, ThemeMode.ATLAS, IconMotion.WAVE, TouchFx.PIN_DROP,
        ClockFont.PIRATA_ONE, TextFont.OUTFIT, ClockStyle.TYPEWRITER, ScreenFx.ROUTES, drips = false,
        shape = IconShape.SQUIRCLE, fx = setOf(IconFx.PULSE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.ATLAS, art = BuddyArt.SKETCH, trail = TrailFx.ROUTE, page = PageFx.FLIP,
        face = "Trade Winds", textFace = "Merienda",
    ),
    TECH(
        "Circuit", IconMaterial.VOLT, ThemeMode.CIRCUIT, IconMotion.GLITCH, TouchFx.CIRCUIT,
        ClockFont.WORKBENCH, TextFont.SHARE_TECH_MONO, ClockStyle.GLITCH, ScreenFx.DATA_PULSES, drips = false, sparkles = false,
        shape = IconShape.HEXAGON, fx = setOf(IconFx.SCANLINES, IconFx.LASER_TRACE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.CHIP, art = BuddyArt.LOW_POLY, screenFx2 = ScreenFx.HUD, trail = TrailFx.TRACE, page = PageFx.GLITCH,
        face = "Asimovian", textFace = "",
    ),
    NATURE(
        "Nature", IconMaterial.TOXIC, ThemeMode.FOREST, IconMotion.SWING, TouchFx.LEAVES,
        ClockFont.HONK, TextFont.LEXEND, ClockStyle.ROLL, ScreenFx.FALLING_LEAVES, drips = false,
        shape = IconShape.DROP, fx = setOf(IconFx.SHINE), dock = DockStyle.GLASS,
        buddy = BuddySpecies.SPROUT, art = BuddyArt.CLAY, screenFx2 = ScreenFx.FIREFLIES, trail = TrailFx.VINE, page = PageFx.CURTAIN,
        face = "Caveat Brush", textFace = "",
    ),
    REEF(
        "Reef", IconMaterial.ICE, ThemeMode.REEF, IconMotion.FLOAT, TouchFx.FISH,
        ClockFont.RUBIK_BUBBLES, TextFont.QUICKSAND, ClockStyle.JELLY, ScreenFx.FISH_SCHOOL, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.BUBBLES), dock = DockStyle.FLOATING,
        buddy = BuddySpecies.FINN, art = BuddyArt.GUMMY, screenFx2 = ScreenFx.BUBBLES, trail = TrailFx.BUBBLE_STREAM, page = PageFx.MELT,
        face = "Rubik Puddles", textFace = "Varela Round",
    ),
    DINO(
        "Dino Valley", IconMaterial.MOLTEN, ThemeMode.DINO, IconMotion.BOUNCE, TouchFx.STOMP,
        ClockFont.BANGERS, TextFont.CHEWY, ClockStyle.BOUNCE, ScreenFx.PTEROS, drips = false,
        shape = IconShape.BLOB, fx = setOf(IconFx.SMOKE), dock = DockStyle.CHROME_PILL,
        buddy = BuddySpecies.REX, art = BuddyArt.CLAY, screenFx2 = ScreenFx.EMBERS, trail = TrailFx.TRACKS, page = PageFx.STACK,
        face = "Rubik Beastly", textFace = "Freckle Face",
    ),
    ;

    /** One of the themed or seasonal worlds (they bring a buddy along). */
    val isWorld get() = buddy != null

    fun applyTo(s: LauncherSettings) = s.copy(
        material = material, theme = theme, iconMotion = motion, touchFx = touchFx, drips = drips, sparkles = sparkles,
        clockFont = clockFont, textFont = textFont, clockStyle = clockStyle, screenFx = screenFx,
        iconShape = shape, iconFx = fx, clickPack = pack, dockStyle = dock,
        screenFx2 = screenFx2, trailFx = trail, pageFx = page,
        buddySpecies = buddy ?: s.buddySpecies, buddyArt = art ?: s.buddyArt,
        clockFace = face, textFace = textFace,
    )

    fun matches(s: LauncherSettings) = s.material == material && s.theme == theme && s.iconMotion == motion &&
        s.touchFx == touchFx && s.clockFont == clockFont && s.screenFx == screenFx && s.iconShape == shape &&
        s.iconFx == fx && s.clickPack == pack && s.clockFace == face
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
        screenFx2 = if (random.nextInt(3) == 0) ScreenFx.entries.random(random) else ScreenFx.NONE,
        trailFx = TrailFx.entries.random(random),
        pageFx = PageFx.entries.random(random),
        drips = random.nextBoolean(),
        sparkles = random.nextBoolean(),
        mood = random.nextInt(4, 13) / SetupCode.MOOD_STEPS.toFloat(),
    )
}
