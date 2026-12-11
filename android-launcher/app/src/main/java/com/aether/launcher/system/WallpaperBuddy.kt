package com.aether.launcher.system

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * What the buddy on Aether's live wallpaper does, worked out from what the phone says: locked or
 * not, charging, how many notifications are waiting, and the hour. It has no Android in it, so
 * the rules can be tested on their own.
 *
 * Behind the phone's real lock screen the buddy keeps to the middle, away from the corner
 * shortcuts, and strolls slower. It naps from midnight to six, sits by its charger while the
 * phone charges, hops when a new notification lands, and cheers twice when you unlock.
 */
class WallpaperBuddy {
    /** One frame of the buddy. */
    data class Pose(
        /** Where it stands, 0..1 across the screen. */
        val x: Float,
        val facing: Float,
        val walking: Boolean,
        /** 0..1, how high off the ground. */
        val hop: Float,
        val napping: Boolean,
        val charging: Boolean,
        /** Above zero, the happy face. */
        val happy: Float,
    )

    /** True while the phone's own lock screen is up. */
    var locked: Boolean = false
        private set

    private var count = -1
    private var hopAt = -100f
    private var cheerAt = -100f
    private var phase = 0f
    private var swing = ROAM
    private var lastT = Float.NaN

    /** Tells the buddy what the phone is doing. Cheap: call it about once a second. */
    fun observe(t: Float, locked: Boolean, notifications: Int) {
        if (this.locked && !locked) cheerAt = t
        if (count >= 0 && notifications > count) hopAt = t
        count = notifications
        this.locked = locked
    }

    /** A tap near the buddy. */
    fun tap(t: Float) {
        hopAt = t
    }

    /** True for a few seconds after an unlock. */
    fun cheering(t: Float): Boolean = t - cheerAt in 0f..CHEER

    /** The buddy at time [t] (seconds), at [hour] of the day, with the phone [charging] or not. */
    fun frame(t: Float, hour: Float, charging: Boolean): Pose {
        // Walk on a phase that moves at the current speed, so locking or unlocking changes the
        // pace and the range smoothly instead of teleporting the buddy.
        val dt = if (lastT.isNaN()) 0f else (t - lastT).coerceIn(0f, 0.25f)
        lastT = t
        val cheer = cheering(t)
        val sleepy = hour < 6f && !cheer
        val still = sleepy || charging
        val speed = when {
            still -> 0f
            locked -> 0.045f
            else -> 0.09f
        }
        phase += dt * speed
        val target = if (locked) LOCKED_ROAM else ROAM
        swing += (target - swing) * (dt * 2f).coerceAtMost(1f)
        val moving = cos(phase)
        val h = hop(t)
        return Pose(
            x = 0.5f + swing * sin(phase),
            facing = if (moving >= 0f) 1f else -1f,
            walking = !still && abs(moving) > 0.15f && h == 0f,
            hop = h,
            napping = sleepy && h == 0f,
            charging = charging,
            happy = if (cheer) 1f else if (h > 0f) 0.6f else 0f,
        )
    }

    /** One hop after a tap or a notification; two quick ones when you unlock. */
    private fun hop(t: Float): Float {
        val c = t - cheerAt
        if (c in 0f..1.2f) return sin((c % 0.6f) / 0.6f * PI.toFloat()).coerceAtLeast(0f)
        val j = t - hopAt
        return if (j in 0f..0.6f) sin(j / 0.6f * PI.toFloat()) else 0f
    }

    companion object {
        /** How far the buddy wanders from the middle, as a share of the width. */
        const val ROAM = 0.36f
        const val LOCKED_ROAM = 0.2f
        /** Seconds the unlock cheer lasts. */
        const val CHEER = 2.5f
    }
}
