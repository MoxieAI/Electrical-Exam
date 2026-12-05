package com.aether.launcher.data

/**
 * Fits: little outfits a buddy can wear. Some are found on adventures, the rest are bought
 * with Chrome Beads, which you earn by using the launcher. Nothing is random or paid.
 */
enum class Fit(val label: String, val beads: Int) {
    PARTY_HAT("Party hat", 20),
    SHADES("Shades", 25),
    BEANIE("Beanie", 25),
    HARD_HAT("Hard hat", 30),
    CROWN("Tiny crown", 60),
    HEADPHONES("Headphones", 40),
    BOW("Bow", 20),
    HALO("Halo", 50),
    COWBOY("Cowboy hat", 35),
    FLOWERS("Flower crown", 30),
    CAP("Cap", 20),
    SANTA("Santa hat", 30),
    WITCH("Witch hat", 35),
    SCARF("Scarf", 25),
    TOP_HAT("Top hat", 45),
    PROPELLER("Propeller cap", 40),
    /** Weather only: held up when it's raining. */
    UMBRELLA("Umbrella", 0),
}
