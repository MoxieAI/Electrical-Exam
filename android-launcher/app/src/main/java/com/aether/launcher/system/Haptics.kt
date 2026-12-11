package com.aether.launcher.system

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import android.os.VibratorManager
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.TouchFx

/**
 * A small haptic language: each tap style has its own feel, built from Android's haptic
 * primitives where the phone supports them (Android 11+). Chrome drops are a soft double
 * tick, sparks a sharp triple click, hearts a heartbeat, embers a rising crackle, and a
 * critical hit lands with a heavy thud. Plays with touch-feedback attributes, so the
 * system's "touch vibration" setting still applies.
 */
class Haptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tap(style: TouchFx, crit: Boolean) {
        if (style == TouchFx.NONE) return
        play(crit) { v -> composed(v, style, crit) }
    }

    /**
     * A click pack's feel for one slot ([slot] is SLOT_TAP, SLOT_DOUBLE, SLOT_RELEASE or
     * SLOT_CHARGE from the touch layer). Each pack borrows the feel of its closest tap style,
     * doubles it for a double-tap, and lands a release with a thud sized to the blast.
     */
    fun pack(pack: ClickPack, slot: Int, crit: Boolean) {
        if (pack == ClickPack.NONE) return
        play(crit) { v -> composedPack(v, pack, slot, crit) }
    }

    private inline fun play(crit: Boolean, build: (Vibrator) -> VibrationEffect?) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) build(v) else null)
            ?: fallback(crit)
        // Vibration is a nicety: never let a vendor quirk crash a tap.
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect)
            }
        } catch (_: RuntimeException) {
        }
    }

    // Only primitive ids (plain numbers) are read here; effectOf() checks for Android 11 before using them.
    @SuppressLint("InlinedApi")
    private fun composed(v: Vibrator, style: TouchFx, crit: Boolean): VibrationEffect? {
        val tick = Composition.PRIMITIVE_TICK
        val click = Composition.PRIMITIVE_CLICK
        val rise = Composition.PRIMITIVE_QUICK_RISE
        val thud = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Composition.PRIMITIVE_THUD else click
        val low = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Composition.PRIMITIVE_LOW_TICK else tick
        // (primitive, strength, delay before it in ms)
        val steps: List<Triple<Int, Float, Int>> = if (crit) {
            listOf(Triple(thud, 1f, 0), Triple(click, 0.8f, 70), Triple(tick, 0.5f, 60))
        } else {
            when (style) {
                TouchFx.CHROME -> listOf(Triple(tick, 0.7f, 0), Triple(tick, 0.4f, 55))
                TouchFx.SPARKS -> listOf(Triple(click, 0.6f, 0), Triple(click, 0.45f, 35), Triple(click, 0.3f, 35))
                TouchFx.RIPPLE -> listOf(Triple(rise, 0.35f, 0))
                TouchFx.CONFETTI -> listOf(Triple(tick, 0.5f, 0), Triple(tick, 0.4f, 25), Triple(tick, 0.3f, 25), Triple(tick, 0.2f, 25))
                TouchFx.STARDUST -> listOf(Triple(low, 0.6f, 0), Triple(low, 0.35f, 70))
                TouchFx.BUBBLES -> listOf(Triple(low, 0.8f, 0), Triple(tick, 0.3f, 90))
                TouchFx.SNOWFLAKES -> listOf(Triple(tick, 0.25f, 0), Triple(tick, 0.15f, 45))
                TouchFx.EMBERS -> listOf(Triple(rise, 0.45f, 0), Triple(tick, 0.4f, 20))
                TouchFx.HEARTS -> listOf(Triple(thud, 0.6f, 0), Triple(thud, 0.4f, 140))
                TouchFx.COINS, TouchFx.DIAMONDS -> listOf(Triple(click, 0.5f, 0), Triple(tick, 0.4f, 60))
                TouchFx.PETALS -> listOf(Triple(tick, 0.2f, 0), Triple(tick, 0.15f, 80))
                TouchFx.PIXELS -> listOf(Triple(tick, 0.6f, 0), Triple(tick, 0.6f, 30), Triple(tick, 0.6f, 30))
                TouchFx.LIGHTNING -> listOf(Triple(click, 0.9f, 0), Triple(click, 0.5f, 25))
                TouchFx.NOTES -> listOf(Triple(tick, 0.5f, 0), Triple(tick, 0.5f, 120), Triple(tick, 0.7f, 120))
                TouchFx.PORTAL -> listOf(Triple(rise, 0.5f, 0), Triple(low, 0.5f, 40))
                TouchFx.COMIC -> listOf(Triple(thud, 0.7f, 0))
                // A rising hum, then the circle locks.
                TouchFx.SPELL -> listOf(Triple(rise, 0.5f, 0), Triple(click, 0.6f, 90))
                // Two quick ticks as the brackets close, a hard click on lock.
                TouchFx.TARGET -> listOf(Triple(tick, 0.5f, 0), Triple(tick, 0.5f, 50), Triple(click, 1f, 70))
                TouchFx.EQUATION -> listOf(Triple(tick, 0.4f, 0), Triple(tick, 0.4f, 40), Triple(tick, 0.4f, 40), Triple(click, 0.5f, 40))
                TouchFx.WAND -> listOf(Triple(rise, 0.45f, 0), Triple(tick, 0.5f, 40), Triple(tick, 0.3f, 60))
                TouchFx.BOWS -> listOf(Triple(low, 0.5f, 0), Triple(tick, 0.3f, 80))
                TouchFx.SLASH -> listOf(Triple(click, 0.8f, 0), Triple(click, 0.7f, 40), Triple(click, 0.6f, 40))
                TouchFx.BOING -> listOf(Triple(thud, 0.6f, 0), Triple(low, 0.5f, 90), Triple(low, 0.3f, 90))
                TouchFx.SPRAY -> listOf(Triple(tick, 0.3f, 0), Triple(tick, 0.3f, 20), Triple(tick, 0.3f, 20), Triple(thud, 0.5f, 30))
                TouchFx.BAT_SWARM -> listOf(Triple(tick, 0.4f, 0), Triple(tick, 0.4f, 35), Triple(tick, 0.4f, 35), Triple(tick, 0.4f, 35))
                // The lid pops off the pumpkin, then a cackle of ticks.
                TouchFx.PUMPKIN -> listOf(Triple(thud, 0.7f, 0), Triple(tick, 0.4f, 70), Triple(tick, 0.3f, 50), Triple(tick, 0.2f, 50))
                TouchFx.GULAL -> listOf(Triple(rise, 0.5f, 0), Triple(tick, 0.3f, 30), Triple(tick, 0.25f, 25), Triple(tick, 0.2f, 25))
                // Mwah: a soft press and a little pop.
                TouchFx.KISS -> listOf(Triple(low, 0.6f, 0), Triple(click, 0.4f, 110))
                TouchFx.GIFT -> listOf(Triple(tick, 0.4f, 0), Triple(tick, 0.4f, 40), Triple(click, 0.8f, 60))
                TouchFx.RANGOLI -> listOf(Triple(low, 0.4f, 0), Triple(low, 0.4f, 45), Triple(low, 0.4f, 45), Triple(tick, 0.5f, 45))
                TouchFx.DREIDEL -> listOf(Triple(rise, 0.5f, 0), Triple(tick, 0.4f, 50), Triple(tick, 0.35f, 60), Triple(tick, 0.3f, 80), Triple(thud, 0.4f, 100))
                // Doom-ka-tak.
                TouchFx.DRUM -> listOf(Triple(thud, 0.9f, 0), Triple(click, 0.5f, 120), Triple(click, 0.6f, 80))
                TouchFx.FIRECRACKER -> listOf(Triple(click, 0.7f, 0), Triple(click, 0.6f, 30), Triple(click, 0.8f, 25), Triple(click, 0.5f, 35), Triple(click, 0.7f, 25))
                // The world tour.
                TouchFx.SNACKS -> listOf(Triple(click, 0.5f, 0), Triple(tick, 0.35f, 50))
                TouchFx.PAPER_PLANES -> listOf(Triple(rise, 0.35f, 0), Triple(tick, 0.2f, 70))
                TouchFx.NITRO -> listOf(Triple(rise, 0.6f, 0), Triple(click, 0.9f, 40))
                TouchFx.PAWS -> listOf(Triple(low, 0.4f, 0), Triple(low, 0.4f, 90), Triple(low, 0.4f, 90))
                TouchFx.PLANETS -> listOf(Triple(low, 0.5f, 0), Triple(rise, 0.3f, 60))
                TouchFx.CONSTELLATION -> listOf(Triple(tick, 0.3f, 0), Triple(tick, 0.3f, 60), Triple(tick, 0.3f, 60), Triple(tick, 0.4f, 60))
                TouchFx.SAND -> listOf(Triple(tick, 0.25f, 0), Triple(tick, 0.2f, 20), Triple(tick, 0.15f, 20))
                TouchFx.PIN_DROP -> listOf(Triple(thud, 0.6f, 0), Triple(low, 0.3f, 90))
                TouchFx.CIRCUIT -> listOf(Triple(tick, 0.5f, 0), Triple(tick, 0.5f, 25), Triple(click, 0.4f, 40))
                TouchFx.LEAVES -> listOf(Triple(tick, 0.2f, 0), Triple(tick, 0.15f, 70))
                TouchFx.FISH -> listOf(Triple(rise, 0.3f, 0), Triple(tick, 0.25f, 40))
                TouchFx.STOMP -> listOf(Triple(thud, 1f, 0), Triple(low, 0.4f, 80))
                TouchFx.NONE -> return null
            }
        }
        return effectOf(v, steps)
    }

    // Only primitive ids (plain numbers) are read here; effectOf() checks for Android 11 before using them.
    @SuppressLint("InlinedApi")
    private fun composedPack(v: Vibrator, pack: ClickPack, slot: Int, crit: Boolean): VibrationEffect? {
        val tick = Composition.PRIMITIVE_TICK
        val click = Composition.PRIMITIVE_CLICK
        val rise = Composition.PRIMITIVE_QUICK_RISE
        val fall = Composition.PRIMITIVE_QUICK_FALL
        val thud = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Composition.PRIMITIVE_THUD else click
        val spin = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Composition.PRIMITIVE_SPIN else rise
        val low = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Composition.PRIMITIVE_LOW_TICK else tick
        val steps: List<Triple<Int, Float, Int>> = when (slot) {
            3 -> listOf(Triple(low, 0.35f, 0)) // charge filling
            2 -> when (pack) {
                // The release: each pack lands differently.
                ClickPack.VOLT, ClickPack.JOB_SITE -> listOf(Triple(click, 1f, 0), Triple(click, 0.7f, 30), Triple(thud, 1f, 30), Triple(tick, 0.5f, 60))
                ClickPack.MEME -> listOf(Triple(thud, 1f, 0), Triple(thud, 0.9f, 90), Triple(thud, 0.6f, 90))
                ClickPack.COSMIC -> listOf(Triple(rise, 0.8f, 0), Triple(thud, 1f, 40), Triple(spin, 0.6f, 60))
                ClickPack.BUBBLEGUM -> listOf(Triple(rise, 0.5f, 0), Triple(click, 1f, 300))
                ClickPack.FROST -> listOf(Triple(click, 1f, 0), Triple(tick, 0.6f, 25), Triple(tick, 0.4f, 25), Triple(tick, 0.3f, 25))
                ClickPack.PHYSICS -> listOf(Triple(thud, 1f, 0), Triple(thud, 0.6f, 160), Triple(thud, 0.35f, 120), Triple(thud, 0.2f, 90))
                else -> listOf(Triple(thud, 1f, 0), Triple(click, 0.8f, 70), Triple(tick, 0.5f, 60))
            }
            else -> {
                val one = when (pack) {
                    ClickPack.CROWN_RIG, ClickPack.LUXURY -> listOf(Triple(click, 0.5f, 0), Triple(tick, 0.4f, 60))
                    ClickPack.NIGHT_BUNNY -> listOf(Triple(thud, 0.6f, 0), Triple(thud, 0.4f, 140))
                    ClickPack.LIQUID_CHROME -> listOf(Triple(tick, 0.7f, 0), Triple(tick, 0.4f, 55))
                    ClickPack.VOLT, ClickPack.JOB_SITE -> listOf(Triple(click, 0.6f, 0), Triple(click, 0.45f, 35), Triple(click, 0.3f, 35))
                    ClickPack.BUBBLEGUM -> listOf(Triple(low, 0.8f, 0), Triple(tick, 0.3f, 90))
                    ClickPack.FROST -> listOf(Triple(tick, 0.25f, 0), Triple(tick, 0.15f, 45))
                    ClickPack.MOLTEN -> listOf(Triple(rise, 0.45f, 0), Triple(tick, 0.4f, 20))
                    ClickPack.HOLO_Y2K, ClickPack.COSMIC -> listOf(Triple(low, 0.6f, 0), Triple(low, 0.35f, 70))
                    ClickPack.CARTOON -> listOf(Triple(fall, 0.6f, 0), Triple(click, 0.8f, 10))
                    ClickPack.MEME -> listOf(Triple(thud, 0.8f, 0))
                    ClickPack.PHYSICS -> listOf(Triple(thud, 0.5f, 0), Triple(thud, 0.25f, 120))
                    ClickPack.NONE -> return null
                }
                if (crit) listOf(Triple(thud, 1f, 0)) + one else if (slot == 1) one + one.map { (p, s, _) -> Triple(p, s, 40) }.take(2) else one
            }
        }
        return effectOf(v, steps)
    }

    /** Builds [steps] (primitive, strength, delay ms) into one effect, or null where the phone can't play them all. */
    private fun effectOf(v: Vibrator, steps: List<Triple<Int, Float, Int>>): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || steps.isEmpty()) return null
        if (!v.areAllPrimitivesSupported(*steps.map { it.first }.distinct().toIntArray())) return null
        val c = VibrationEffect.startComposition()
        steps.forEach { (p, s, delay) -> c.addPrimitive(p, s.coerceIn(0f, 1f), delay.coerceAtLeast(0)) }
        return c.compose()
    }

    private fun fallback(crit: Boolean): VibrationEffect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(if (crit) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK)
        } else {
            VibrationEffect.createOneShot(if (crit) 40L else 12L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
}
