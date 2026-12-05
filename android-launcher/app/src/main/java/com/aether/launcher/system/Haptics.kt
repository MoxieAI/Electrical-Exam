package com.aether.launcher.system

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import android.os.VibratorManager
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
        val v = vibrator ?: return
        if (!v.hasVibrator() || style == TouchFx.NONE) return
        val effect = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) composed(v, style, crit) else null)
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
                TouchFx.NONE -> return null
            }
        }
        if (!v.areAllPrimitivesSupported(*steps.map { it.first }.distinct().toIntArray())) return null
        val c = VibrationEffect.startComposition()
        steps.forEach { (p, s, delay) -> c.addPrimitive(p, s, delay) }
        return c.compose()
    }

    private fun fallback(crit: Boolean): VibrationEffect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(if (crit) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK)
        } else {
            VibrationEffect.createOneShot(if (crit) 40L else 12L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
}
