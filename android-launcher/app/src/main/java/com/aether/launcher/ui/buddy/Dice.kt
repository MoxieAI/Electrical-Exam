package com.aether.launcher.ui.buddy

import kotlin.random.Random

/**
 * Where the buddies' free will gets its luck. On a phone every roll is fresh; a test can fix
 * [seed] so a buddy's choices come out the same on every run.
 */
internal object Dice {
    @Volatile
    var seed: Long? = null
    private var rolls = 0L

    fun roll(): Random = seed?.let { Random(it + rolls++) } ?: Random(System.nanoTime())

    /** Back to fresh luck, and the roll count from zero. */
    fun reset(seed: Long? = null) {
        this.seed = seed
        rolls = 0L
    }
}
