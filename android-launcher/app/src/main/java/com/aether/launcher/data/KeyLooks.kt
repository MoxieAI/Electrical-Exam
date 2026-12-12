package com.aether.launcher.data

/** Groups the designed looks are shown in. */
enum class LookGroup(val label: String) {
    CLEAN("Clean and simple"),
    BOLD("Bold and bright"),
    CUTE("Soft and cute"),
    DARK("Dark and moody"),
    RETRO("Throwback"),
    NATURE("Outdoors"),
}

/**
 * A whole keyboard look in one tap: key shape, colors, what's behind the keys, the letters' font,
 * what bursts on a key, the sound it makes and how the keys move. Anything can be changed after; your typing
 * settings, letter style, size and buddy are left alone.
 */
enum class KeyLook(
    val label: String,
    val group: LookGroup,
    val shape: KeyShape,
    val colors: KeyCustom,
    val backdrop: KeyBackdrop,
    val font: TextFont,
    val effect: TouchFx,
    val sound: KeySound,
    val motion: KeyMotion,
) {
    SNOW("Snow", LookGroup.CLEAN, KeyShape.SOFT, paint(0xFFFFFFFF, 0xFF1E2128, 0xFFD9DCE3, 0xFFE4E8EE), KeyBackdrop.COLOR, TextFont.MANROPE, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.SPRING),
    STONE("Stone", LookGroup.CLEAN, KeyShape.ROUND, paint(0xFF3A3D44, 0xFFF2F2F2, 0xFF555963, 0xFF202227), KeyBackdrop.COLOR, TextFont.LEXEND, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.SPRING),
    PAPER_AND_INK("Paper and ink", LookGroup.CLEAN, KeyShape.SQUARE, paint(0xFFFBF8F1, 0xFF262321, 0xFFD8D0C2, 0xFFE6DDCB), KeyBackdrop.COLOR, TextFont.SPECIAL_ELITE, TouchFx.RIPPLE, KeySound.TYPEWRITER, KeyMotion.SPRING),
    FROSTED("Frosted", LookGroup.CLEAN, KeyShape.OUTLINE, paint(0x33FFFFFF, 0xFFFFFFFF, 0xCCFFFFFF, 0xFF1B2333), KeyBackdrop.AURORA, TextFont.OUTFIT, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.GLOW),
    MINIMAL("Minimal", LookGroup.CLEAN, KeyShape.FLAT, paint(0x00000000, 0xFFEDEDED, 0x00000000, 0xFF0E0E10), KeyBackdrop.COLOR, TextFont.SPACE_GROTESK, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.GLOW),
    SLATE("Slate blue", LookGroup.CLEAN, KeyShape.SOFT, paint(0xFF2B3A55, 0xFFE6EEFF, 0xFF4A6390, 0xFF151D2C), KeyBackdrop.COLOR, TextFont.SORA, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.SPRING),

    HOT_SAUCE("Hot sauce", LookGroup.BOLD, KeyShape.PILL, paint(0xFFD01D13, 0xFFFFFFFF, 0xFFFFB199, 0xFF2A0A08), KeyBackdrop.COLOR, TextFont.BEBAS_NEUE, TouchFx.EMBERS, KeySound.POP, KeyMotion.POP),
    ELECTRIC("Electric", LookGroup.BOLD, KeyShape.ROUND, paint(0xFF1435FF, 0xFFFFFFFF, 0xFF7CE0FF, 0xFF050A2E), KeyBackdrop.COLOR, TextFont.EXO_2, TouchFx.LIGHTNING, KeySound.ARCADE, KeyMotion.GLOW),
    HIGHLIGHTER("Highlighter", LookGroup.BOLD, KeyShape.SOFT, paint(0xFFE8FF3A, 0xFF1A1A1A, 0xFFFFFFFF, 0xFF111111), KeyBackdrop.COLOR, TextFont.RAJDHANI, TouchFx.SPARKS, KeySound.CLACKY, KeyMotion.POP),
    GRAPE_SODA("Grape soda", LookGroup.BOLD, KeyShape.BUBBLE, paint(0xFF7A2EE6, 0xFFFFFFFF, 0xFFE1C7FF, 0xFF1C0838), KeyBackdrop.COLOR, TextFont.FREDOKA, TouchFx.BUBBLES, KeySound.BUBBLE, KeyMotion.JELLY),
    TANGERINE("Tangerine", LookGroup.BOLD, KeyShape.PILL, paint(0xFFFF8A1F, 0xFF2A1400, 0xFFFFD5A8, 0xFF2B1302), KeyBackdrop.COLOR, TextFont.OUTFIT, TouchFx.CONFETTI, KeySound.POP, KeyMotion.POP),
    RACING("Racing stripe", LookGroup.BOLD, KeyShape.SQUARE, paint(0xFF111111, 0xFFFFD400, 0xFFFFD400, 0xFF000000), KeyBackdrop.COLOR, TextFont.CHAKRA_PETCH, TouchFx.NITRO, KeySound.CLACKY, KeyMotion.WAVE),

    BUBBLE_TEA("Bubble tea", LookGroup.CUTE, KeyShape.BUBBLE, paint(0xFFF3D9C3, 0xFF5B3A29, 0xFFFFFFFF, 0xFFD8B99E), KeyBackdrop.COLOR, TextFont.FREDOKA, TouchFx.BUBBLES, KeySound.BUBBLE, KeyMotion.JELLY),
    STRAWBERRY_MILK("Strawberry milk", LookGroup.CUTE, KeyShape.PILL, paint(0xFFFFD3E1, 0xFF8A2C4F, 0xFFFFFFFF, 0xFFFFB3CB), KeyBackdrop.COLOR, TextFont.SNIGLET, TouchFx.HEARTS, KeySound.POP, KeyMotion.JELLY),
    MINT_CHIP("Mint chip", LookGroup.CUTE, KeyShape.ROUND, paint(0xFFCFF5E3, 0xFF1F4D3A, 0xFFFFFFFF, 0xFF8FD9B6), KeyBackdrop.COLOR, TextFont.QUICKSAND, TouchFx.LEAVES, KeySound.DRIP, KeyMotion.SPRING),
    LAVENDER("Lavender", LookGroup.CUTE, KeyShape.BUBBLE, paint(0xFFE7DBFF, 0xFF4B3780, 0xFFFFFFFF, 0xFFC3B0F5), KeyBackdrop.COLOR, TextFont.SNIGLET, TouchFx.STARDUST, KeySound.BUBBLE, KeyMotion.JELLY),
    CLOUD_NINE("Cloud nine", LookGroup.CUTE, KeyShape.PILL, paint(0xFFFFFFFF, 0xFF3E4C80, 0xFFDCE6FF, 0xFFB9D3FF), KeyBackdrop.COLOR, TextFont.QUICKSAND, TouchFx.BUBBLES, KeySound.TICK, KeyMotion.WAVE),
    PEACH("Peach", LookGroup.CUTE, KeyShape.SOFT, paint(0xFFFFE1CC, 0xFF8A3E1C, 0xFFFFFFFF, 0xFFFFBE98), KeyBackdrop.COLOR, TextFont.CHEWY, TouchFx.BOWS, KeySound.POP, KeyMotion.JELLY),

    MIDNIGHT_OIL("Midnight oil", LookGroup.DARK, KeyShape.ROUND, paint(0xFF15161B, 0xFFB9BEC9, 0xFF2A2D36, 0xFF000000), KeyBackdrop.COLOR, TextFont.MANROPE, TouchFx.RIPPLE, KeySound.TICK, KeyMotion.GLOW),
    SYNTHWAVE("Synthwave", LookGroup.DARK, KeyShape.OUTLINE, paint(0xFF1A0A2E, 0xFFFF5EDB, 0xFF00E5FF, 0xFF12002A), KeyBackdrop.STARS, TextFont.EXO_2, TouchFx.PORTAL, KeySound.ARCADE, KeyMotion.GLOW),
    HACKER("Hacker", LookGroup.DARK, KeyShape.SQUARE, paint(0xFF001A08, 0xFF39FF6A, 0xFF0D6B2A, 0xFF000000), KeyBackdrop.COLOR, TextFont.SHARE_TECH_MONO, TouchFx.PIXELS, KeySound.CLACKY, KeyMotion.GLOW),
    GOTHIC("Gothic", LookGroup.DARK, KeyShape.SQUARE, paint(0xFF1A1014, 0xFFE7D6C9, 0xFF6B1F2E, 0xFF0A0507), KeyBackdrop.COLOR, TextFont.GRENZE_GOTISCH, TouchFx.BAT_SWARM, KeySound.WOOD, KeyMotion.SPRING),
    DEEP_SEA("Deep sea", LookGroup.DARK, KeyShape.ROUND, paint(0xFF06263A, 0xFF8FE9FF, 0xFF0F5A7A, 0xFF020F18), KeyBackdrop.COLOR, TextFont.SORA, TouchFx.FISH, KeySound.BUBBLE, KeyMotion.WAVE),
    MOONLIT("Moonlit", LookGroup.DARK, KeyShape.BUBBLE, paint(0xFF1B1240, 0xFFE9E1FF, 0xFF8C6BFF, 0xFF06031A), KeyBackdrop.STARS, TextFont.SPACE_GROTESK, TouchFx.CONSTELLATION, KeySound.DRIP, KeyMotion.GLOW),

    WRITERS_DESK("Writer's desk", LookGroup.RETRO, KeyShape.ROUND, paint(0xFF2A2A2A, 0xFFF4EEDC, 0xFF8A8A8A, 0xFF4A3B2C), KeyBackdrop.COLOR, TextFont.SPECIAL_ELITE, TouchFx.NONE, KeySound.TYPEWRITER, KeyMotion.SPRING),
    ARCADE_CABINET("Arcade cabinet", LookGroup.RETRO, KeyShape.SQUARE, paint(0xFF111133, 0xFFFFE14D, 0xFFFF3DA5, 0xFF000014), KeyBackdrop.COLOR, TextFont.RAJDHANI, TouchFx.PIXELS, KeySound.ARCADE, KeyMotion.POP),
    PEA_GREEN("Pea green pocket", LookGroup.RETRO, KeyShape.SOFT, paint(0xFF8BAC0F, 0xFF0F380F, 0xFF306230, 0xFF9BBC0F), KeyBackdrop.COLOR, TextFont.SHARE_TECH_MONO, TouchFx.PIXELS, KeySound.ARCADE, KeyMotion.POP),
    LOUNGE("70s lounge", LookGroup.RETRO, KeyShape.PILL, paint(0xFFA34C12, 0xFFFFF1D6, 0xFFF2C14E, 0xFF5A2E14), KeyBackdrop.COLOR, TextFont.CHEWY, TouchFx.NOTES, KeySound.WOOD, KeyMotion.JELLY),
    OLD_TERMINAL("Old terminal", LookGroup.RETRO, KeyShape.FLAT, paint(0x00000000, 0xFFFFB000, 0x00000000, 0xFF120B00), KeyBackdrop.COLOR, TextFont.SHARE_TECH_MONO, TouchFx.PIXELS, KeySound.CLACKY, KeyMotion.GLOW),
    VAPOR("Vapor", LookGroup.RETRO, KeyShape.BUBBLE, paint(0xFFFF9DE6, 0xFF3B1E6E, 0xFF7EF9FF, 0xFF2B1A5C), KeyBackdrop.COLOR, TextFont.OUTFIT, TouchFx.DIAMONDS, KeySound.BUBBLE, KeyMotion.WAVE),

    FOREST_FLOOR("Forest floor", LookGroup.NATURE, KeyShape.ROUND, paint(0xFF2F4A2A, 0xFFE8F3D6, 0xFF7FA35A, 0xFF14210F), KeyBackdrop.COLOR, TextFont.LEXEND, TouchFx.LEAVES, KeySound.WOOD, KeyMotion.WAVE),
    DESERT("Desert", LookGroup.NATURE, KeyShape.SOFT, paint(0xFFE9C79A, 0xFF5A3A1A, 0xFFFFF0D9, 0xFF7A4E2A), KeyBackdrop.COLOR, TextFont.OUTFIT, TouchFx.SAND, KeySound.WOOD, KeyMotion.SPRING),
    OCEAN_BREEZE("Ocean breeze", LookGroup.NATURE, KeyShape.PILL, paint(0xFF156C8A, 0xFFFFFFFF, 0xFFBDF2FF, 0xFF0A4C6B), KeyBackdrop.COLOR, TextFont.QUICKSAND, TouchFx.BUBBLES, KeySound.DRIP, KeyMotion.WAVE),
    BLOSSOM("Cherry blossom", LookGroup.NATURE, KeyShape.BUBBLE, paint(0xFFFFE4EC, 0xFF9C3D5E, 0xFFFFFFFF, 0xFF4A2633), KeyBackdrop.COLOR, TextFont.SNIGLET, TouchFx.PETALS, KeySound.TICK, KeyMotion.JELLY),
    NORTHERN_LIGHTS("Northern lights", LookGroup.NATURE, KeyShape.OUTLINE, paint(0x22FFFFFF, 0xFFFFFFFF, 0xFF7CFFB2, 0xFF061A1F), KeyBackdrop.AURORA, TextFont.SORA, TouchFx.STARDUST, KeySound.DRIP, KeyMotion.GLOW),
    VOLCANO("Volcano", LookGroup.NATURE, KeyShape.ROUND, paint(0xFF2A0E08, 0xFFFFB27A, 0xFFFF4E1A, 0xFF120402), KeyBackdrop.COLOR, TextFont.BEBAS_NEUE, TouchFx.EMBERS, KeySound.POP, KeyMotion.POP),
    ;

    /** [k] wearing this look: the look's own keys, colors, backdrop, font, effect and sound. */
    fun applyTo(k: KeyboardSettings): KeyboardSettings = k.copy(
        world = null,
        shape = shape,
        colors = KeyColors.CUSTOM,
        custom = colors,
        backdrop = backdrop,
        font = font,
        keyEffect = effect,
        soundPack = sound,
        motion = motion,
    )

    fun matches(k: KeyboardSettings): Boolean =
        k.world == null && k.shape == shape && k.colors == KeyColors.CUSTOM && k.custom == colors && k.backdrop == backdrop && k.font == font
}

/** [k] wearing a whole world: its keys, sky, overlay, font and tap effect, whatever home wears. */
fun Preset.keysFor(k: KeyboardSettings): KeyboardSettings = k.copy(
    world = this,
    shape = KeyShape.MATCH,
    colors = KeyColors.WORLD,
    backdrop = KeyBackdrop.WORLD,
    font = null,
    keyEffect = null,
    motion = null,
)

/** A random keyboard look: one of the designed looks or a world. */
fun KeyboardSettings.shuffled(random: kotlin.random.Random = kotlin.random.Random.Default): KeyboardSettings {
    val worlds = Preset.entries
    val looks = KeyLook.entries
    val pick = random.nextInt(worlds.size + looks.size)
    return if (pick < looks.size) looks[pick].applyTo(this) else worlds[pick - looks.size].keysFor(this)
}

private fun paint(key: Long, text: Long, rim: Long, back: Long) = KeyCustom(key.toInt(), text.toInt(), rim.toInt(), back.toInt())
