package com.aether.launcher.ui.buddy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * What makes a buddy feel alive between the big moments: faces it pulls, little signs over
 * its head, idle fidgets, breathing and leaning, watching your finger, and being petted.
 * Like the rest of the buddy, all of it is state stepped once a frame and drawn from that.
 */

/** A face the buddy pulls for a moment, over its usual one. */
internal enum class Face { LOVE, BLISS, DIZZY, GRUMPY, SURPRISED, GIGGLE, YAWN }

/** A little sign over its head. */
internal enum class Emote { HEARTS, EXCLAIM, QUESTION, SWEAT, ANGER, STARS, SPARKLE, WAVE }

/** Small things it does when nothing else is going on, and how long each takes. */
internal enum class Fidget(val seconds: Float, val weight: Int) {
    GLANCE(1.8f, 5),
    STRETCH(1.8f, 3),
    YAWN(2.2f, 1),
    WIGGLE(0.9f, 3),
    BOUNCE(0.9f, 3),
    WAVE(1.6f, 2),
    SIT(3.2f, 2),
    TAP_FOOT(2.0f, 2),
    PEEK(1.4f, 2),
    /** A wind-up, then achoo. */
    SNEEZE(1.7f, 1),
    /** A shake from head to toe, like a wet dog. */
    SHAKE(1.0f, 2),
    /** A little spin on the spot. */
    TWIRL(0.9f, 2),
    /** Eyes closed, swaying to a tune only it can hear. */
    HUM(3.2f, 2),
}

/** Shows [face] for [seconds] (a stronger face wins over a weaker one still running). */
internal fun BuddyState.pull(face: Face, seconds: Float) {
    this.face = face
    faceLeft = maxOf(if (this.face == face) faceLeft else 0f, seconds)
}

/** Pops [emote] over its head for [seconds]. */
internal fun BuddyState.pop(emote: Emote, seconds: Float = 1.4f) {
    if (this.emote != emote || emoteLeft < 0.3f) {
        this.emote = emote
        emoteTotal = seconds
        emoteLeft = seconds
    } else {
        emoteLeft = maxOf(emoteLeft, seconds * 0.7f)
    }
}

/** The face to draw right now, if it's pulling one. */
internal fun BuddyState.currentFace(): Face? = when {
    face != null && faceLeft > 0f -> face
    fidget == Fidget.YAWN && fidgetT in 0.3f..1.7f -> Face.YAWN
    fidget == Fidget.HUM -> Face.BLISS
    fidget == Fidget.SNEEZE && fidgetT in 0.5f..1.05f -> Face.SURPRISED
    fidget == Fidget.SNEEZE && fidgetT > 1.05f -> Face.GIGGLE
    petting -> Face.BLISS
    else -> null
}

/** Picks the next idle fidget. [sleepy] makes yawns likely; [r] is the buddy's own random. */
internal fun nextFidget(r: kotlin.random.Random, sleepy: Boolean): Fidget {
    if (sleepy && r.nextFloat() < 0.4f) return Fidget.YAWN
    val total = Fidget.entries.sumOf { it.weight }
    var pick = r.nextInt(total)
    for (f in Fidget.entries) {
        pick -= f.weight
        if (pick < 0) return f
    }
    return Fidget.GLANCE
}

/** Steps the alive layer: faces and emotes wear off, fidgets start and end. */
internal fun stepAlive(s: BuddyState, dt: Float, idle: Boolean, napping: Boolean, sleepyHour: Boolean) {
    s.faceLeft -= dt
    if (s.faceLeft <= 0f) s.face = null
    s.emoteLeft -= dt
    if (s.emoteLeft <= 0f) s.emote = null
    s.giggle = (s.giggle - dt).coerceAtLeast(0f)
    s.pokeWindow -= dt
    if (s.pokeWindow <= 0f) s.pokeStreak = 0

    val f = s.fidget
    if (f != null) {
        s.fidgetT += dt
        if (s.fidgetT >= f.seconds || !idle || napping) {
            s.fidget = null
            s.fidgetIn = 3.5f + s.random.nextFloat() * 5f
        }
        if (f == Fidget.WAVE && s.fidgetT < dt * 1.5f) s.pop(Emote.WAVE, f.seconds)
        if (f == Fidget.SIT && s.fidgetT < dt * 1.5f) s.squashV += 3f
        if (f == Fidget.SNEEZE && s.fidgetT >= 1.05f && s.fidgetT - dt < 1.05f) {
            s.squashV += 9f
            s.say = "achoo!"
            s.sayLeft = 1.1f
        }
        if (f == Fidget.SHAKE && s.fidgetT < dt * 1.5f) s.pop(Emote.SWEAT, f.seconds)
    } else if (idle && !napping) {
        s.fidgetIn -= dt
        if (s.fidgetIn <= 0f) {
            s.fidget = nextFidget(s.random, sleepyHour)
            s.fidgetT = 0f
        }
    }
}

/** Where its eyes go during a fidget, or null to leave them be. */
internal fun fidgetLook(s: BuddyState): Offset? = when (s.fidget) {
    Fidget.GLANCE -> Offset(if (s.fidgetT < 0.9f) -0.9f else 0.9f, -0.1f)
    Fidget.PEEK -> Offset(0f, -0.9f)
    Fidget.STRETCH -> Offset(0f, -0.6f)
    Fidget.SNEEZE -> if (s.fidgetT < 1.05f) Offset(0f, -0.8f) else null
    else -> null
}

/**
 * The idle body language, as a pose on top of whatever else is going on: breathing, a lazy
 * sway, leaning with the phone's tilt, the current fidget, being petted and giggling.
 */
internal fun alivePose(s: BuddyState, t: Float, tiltX: Float): Pose {
    var dx = 0f
    var dy = 0f
    var rot = sin(t * 0.9f + s.phase) * 2.2f + tiltX * 9f
    var sx = 1f
    var sy = 1f
    val k = s.fidgetT
    when (s.fidget) {
        Fidget.STRETCH -> {
            val e = sin((k / Fidget.STRETCH.seconds).coerceIn(0f, 1f) * PI.toFloat())
            sy += 0.17f * e
            sx -= 0.07f * e
            rot += 4f * sin(k * 3f) * e
        }
        Fidget.YAWN -> {
            val e = sin((k / Fidget.YAWN.seconds).coerceIn(0f, 1f) * PI.toFloat())
            sy += 0.08f * e
            rot -= 6f * e
        }
        Fidget.WIGGLE -> {
            val e = 1f - k / Fidget.WIGGLE.seconds
            rot += 11f * sin(k * 22f) * e
        }
        Fidget.BOUNCE -> {
            dy -= 0.3f * abs(sin(k / Fidget.BOUNCE.seconds * 2f * PI.toFloat()))
        }
        Fidget.WAVE -> rot += 7f * sin(k * 9f)
        Fidget.SIT -> {
            val e = (minOf(k, Fidget.SIT.seconds - k) / 0.35f).coerceIn(0f, 1f)
            sy -= 0.13f * e
            sx += 0.08f * e
        }
        Fidget.TAP_FOOT -> dy -= 0.05f * abs(sin(k * 12f))
        Fidget.PEEK -> {
            val e = sin((k / Fidget.PEEK.seconds).coerceIn(0f, 1f) * PI.toFloat())
            sy += 0.1f * e
            dy -= 0.06f * e
        }
        Fidget.SNEEZE -> {
            if (k < 1.05f) {
                // Ah... ah... head tipping back, a shiver building.
                val e = (k / 1.05f).coerceIn(0f, 1f)
                sy += 0.1f * e
                rot -= 7f * e * s.facing
                dx += 0.03f * sin(k * 50f) * e
            } else {
                // CHOO: snapped forward and squashed.
                val e = 1f - ((k - 1.05f) / 0.65f).coerceIn(0f, 1f)
                rot += 12f * e * s.facing
                sy -= 0.12f * e
                sx += 0.08f * e
            }
        }
        Fidget.SHAKE -> {
            val e = sin((k / Fidget.SHAKE.seconds).coerceIn(0f, 1f) * PI.toFloat())
            rot += 14f * sin(k * 46f) * e
            sx += 0.05f * sin(k * 46f + 1f) * e
        }
        Fidget.TWIRL -> {
            val e = (k / Fidget.TWIRL.seconds).coerceIn(0f, 1f)
            sx *= kotlin.math.cos(e * 2f * PI.toFloat())
            dy -= 0.18f * sin(e * PI.toFloat())
        }
        Fidget.HUM -> {
            rot += 6f * sin(k * 2.6f)
            dy -= 0.05f * abs(sin(k * 2.6f))
        }
        Fidget.GLANCE, null -> Unit
    }
    if (s.petting) {
        // Melting into the pets: squished, swaying under your finger.
        sx += 0.07f + 0.03f * sin(t * 11f)
        sy -= 0.08f + 0.03f * sin(t * 11f)
        rot += s.petLean * 9f
    }
    if (s.giggle > 0f) {
        dx += 0.06f * sin(t * 40f) * (s.giggle / 1.2f).coerceAtMost(1f)
        sy += 0.04f * abs(sin(t * 20f))
    }
    if (s.face == Face.GRUMPY && s.faceLeft > 0f) rot += -s.facing * 6f
    if (s.face == Face.DIZZY && s.faceLeft > 0f) rot += 9f * sin(t * 6f)
    return Pose(dx, dy, rot, sx, sy)
}

// ---------------------------------------------------------------------------------------
// Faces

/** Draws one of the pulled faces, centered on the face position, in [ink]. */
internal fun DrawScope.drawMoodFace(face: Face, d: Float, r: Float, t: Float, ink: Color) {
    val eyeDx = r * 0.4f
    val eyeY = -r * 0.08f
    val stroke = Stroke(2f * d, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val blush = Color(0xFFFF7AB6)
    when (face) {
        Face.LOVE -> {
            for (side in listOf(-1f, 1f)) {
                val beat = 1f + 0.12f * abs(sin(t * 7f))
                drawPath(heart(Offset(side * eyeDx, eyeY), r * 0.17f * beat), Color(0xFFFF3D7F))
            }
            drawArc(ink, 10f, 160f, false, topLeft = Offset(-r * 0.2f, r * 0.02f), size = Size(r * 0.4f, r * 0.3f), style = stroke)
            cheeks(r, blush, 0.55f)
        }
        Face.BLISS -> {
            // ^ ^ and a soft smile.
            for (side in listOf(-1f, 1f)) drawArc(ink, 200f, 140f, false, topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.06f), size = Size(r * 0.3f, r * 0.26f), style = stroke)
            drawArc(ink, 15f, 150f, false, topLeft = Offset(-r * 0.17f, r * 0.04f), size = Size(r * 0.34f, r * 0.24f), style = stroke)
            cheeks(r, blush, 0.6f)
        }
        Face.DIZZY -> {
            for (side in listOf(-1f, 1f)) spiral(Offset(side * eyeDx, eyeY), r * 0.17f, t * 9f * side, ink, d)
            val wobble = Path().apply {
                moveTo(-r * 0.2f, r * 0.2f)
                for (i in 1..4) lineTo(-r * 0.2f + i * r * 0.1f, r * (if (i % 2 == 0) 0.2f else 0.28f))
            }
            drawPath(wobble, ink, style = stroke)
        }
        Face.GRUMPY -> {
            for (side in listOf(-1f, 1f)) {
                // Angry brows over flat eyes.
                drawLine(ink, Offset(side * (eyeDx + r * 0.16f), eyeY - r * 0.3f), Offset(side * (eyeDx - r * 0.14f), eyeY - r * 0.18f), strokeWidth = 2.2f * d, cap = StrokeCap.Round)
                drawOval(ink, topLeft = Offset(side * eyeDx - r * 0.13f, eyeY - r * 0.05f), size = Size(r * 0.26f, r * 0.14f))
            }
            drawArc(ink, 200f, 140f, false, topLeft = Offset(-r * 0.15f, r * 0.2f), size = Size(r * 0.3f, r * 0.2f), style = stroke)
        }
        Face.SURPRISED -> {
            for (side in listOf(-1f, 1f)) {
                drawCircle(ink, r * 0.2f, Offset(side * eyeDx, eyeY))
                drawCircle(if (ink.luminanceGuess() > 0.5f) Color(0xFF15161A) else Color.White, r * 0.08f, Offset(side * eyeDx + r * 0.05f, eyeY - r * 0.06f))
            }
            drawOval(ink, topLeft = Offset(-r * 0.1f, r * 0.12f), size = Size(r * 0.2f, r * 0.26f))
        }
        Face.GIGGLE -> {
            // > < and a big open laugh.
            for (side in listOf(-1f, 1f)) {
                val c = Offset(side * eyeDx, eyeY)
                val p = Path().apply {
                    moveTo(c.x - side * r * 0.12f, c.y - r * 0.12f)
                    lineTo(c.x + side * r * 0.1f, c.y)
                    lineTo(c.x - side * r * 0.12f, c.y + r * 0.12f)
                }
                drawPath(p, ink, style = stroke)
            }
            drawArc(ink, 0f, 180f, true, topLeft = Offset(-r * 0.2f, r * 0.02f), size = Size(r * 0.4f, r * 0.34f))
            drawArc(Color(0xFFFF6B8A), 30f, 120f, true, topLeft = Offset(-r * 0.12f, r * 0.16f), size = Size(r * 0.24f, r * 0.18f))
            cheeks(r, blush, 0.6f)
        }
        Face.YAWN -> {
            for (side in listOf(-1f, 1f)) drawArc(ink, 20f, 140f, false, topLeft = Offset(side * eyeDx - r * 0.15f, eyeY - r * 0.12f), size = Size(r * 0.3f, r * 0.22f), style = stroke)
            val open = 0.7f + 0.3f * sin(t * 3f)
            drawOval(ink, topLeft = Offset(-r * 0.13f, r * 0.08f), size = Size(r * 0.26f, r * 0.34f * open))
        }
    }
}

private fun Color.luminanceGuess() = 0.2126f * red + 0.7152f * green + 0.0722f * blue

private fun DrawScope.cheeks(r: Float, c: Color, alpha: Float) {
    for (side in listOf(-1f, 1f)) drawOval(c.copy(alpha = alpha), topLeft = Offset(side * r * 0.62f - r * 0.15f, r * 0.1f), size = Size(r * 0.3f, r * 0.16f))
}

private fun DrawScope.spiral(c: Offset, r: Float, turn: Float, ink: Color, d: Float) {
    val p = Path()
    val steps = 22
    for (i in 0..steps) {
        val k = i / steps.toFloat()
        val a = turn + k * 4f * PI.toFloat()
        val pt = c + Offset(cos(a), sin(a)) * (r * k)
        if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
    }
    drawPath(p, ink, style = Stroke(1.5f * d, cap = StrokeCap.Round))
}

internal fun heart(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.4f, c.y - r * 0.1f, c.x - r * 0.7f, c.y - r * 1.1f, c.x, c.y - r * 0.35f)
    cubicTo(c.x + r * 0.7f, c.y - r * 1.1f, c.x + r * 1.4f, c.y - r * 0.1f, c.x, c.y + r * 0.9f)
    close()
}

// ---------------------------------------------------------------------------------------
// Emotes, drawn in the buddy layer above its head.

/** Draws [e] with [left] of [total] seconds to go, anchored at [at] (just above the head). */
internal fun DrawScope.drawEmote(e: Emote, left: Float, total: Float, t: Float, at: Offset, d: Float) {
    val age = (total - left).coerceAtLeast(0f)
    val pop = (age / 0.18f).coerceIn(0f, 1f).let { 1f + 0.35f * sin(it * PI.toFloat()) } * (age / 0.12f).coerceIn(0f, 1f)
    val fade = (left / 0.3f).coerceIn(0f, 1f)
    when (e) {
        Emote.HEARTS -> for (i in 0 until 3) {
            val k = ((age * 0.9f + i / 3f) % 1f)
            val p = at + Offset((i - 1) * 9f * d + sin(age * 4f + i) * 4f * d, -k * 26f * d)
            val a = sin(k * PI.toFloat()) * fade
            drawPath(heart(p, (4f + 2f * (1 - k)) * d), Color(0xFFFF3D7F).copy(alpha = a))
        }
        Emote.EXCLAIM -> {
            val c = at + Offset(10f * d, -6f * d)
            val s = pop * d
            bubble(c, 11f * s, fade)
            drawRoundRect(Color(0xFFFF4D5E).copy(alpha = fade), topLeft = Offset(c.x - 2f * s, c.y - 7f * s), size = Size(4f * s, 9f * s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * s))
            drawCircle(Color(0xFFFF4D5E).copy(alpha = fade), 2.2f * s, Offset(c.x, c.y + 5.5f * s))
        }
        Emote.QUESTION -> {
            val c = at + Offset(10f * d, -6f * d)
            val s = pop * d
            bubble(c, 11f * s, fade)
            rotate(sin(t * 5f) * 10f, c) {
                val p = Path().apply {
                    moveTo(c.x - 4f * s, c.y - 3.5f * s)
                    cubicTo(c.x - 4f * s, c.y - 9f * s, c.x + 5f * s, c.y - 9f * s, c.x + 4.5f * s, c.y - 3.5f * s)
                    cubicTo(c.x + 4f * s, c.y - 0.5f * s, c.x, c.y - 0.5f * s, c.x, c.y + 2.5f * s)
                }
                drawPath(p, Color(0xFF6E5BFF).copy(alpha = fade), style = Stroke(2.4f * s, cap = StrokeCap.Round))
                drawCircle(Color(0xFF6E5BFF).copy(alpha = fade), 1.6f * s, Offset(c.x, c.y + 6f * s))
            }
        }
        Emote.SWEAT -> {
            val k = (age * 1.4f) % 1f
            val c = at + Offset(14f * d, 8f * d + k * 10f * d)
            val p = Path().apply {
                moveTo(c.x, c.y - 6f * d)
                cubicTo(c.x + 5f * d, c.y, c.x + 4f * d, c.y + 5f * d, c.x, c.y + 5f * d)
                cubicTo(c.x - 4f * d, c.y + 5f * d, c.x - 5f * d, c.y, c.x, c.y - 6f * d)
                close()
            }
            drawPath(p, Color(0xFF7AD0FF).copy(alpha = 0.9f * fade * (1f - k * 0.6f)))
            drawCircle(Color.White.copy(alpha = 0.8f * fade), 1.2f * d, c + Offset(-1.5f * d, 1f * d))
        }
        Emote.ANGER -> {
            val c = at + Offset(13f * d, -2f * d)
            val s = (pop + 0.12f * abs(sin(t * 10f))) * d
            for (q in 0 until 4) rotate(q * 90f, c) {
                drawArc(Color(0xFFFF3B3B).copy(alpha = fade), 180f, 90f, false, topLeft = Offset(c.x + 1.5f * s, c.y + 1.5f * s), size = Size(7f * s, 7f * s), style = Stroke(2.2f * s, cap = StrokeCap.Round))
            }
        }
        Emote.STARS -> for (i in 0 until 3) {
            val a = t * 4f + i * 2f * PI.toFloat() / 3f
            val p = at + Offset(cos(a) * 16f * d, 12f * d + sin(a) * 4f * d)
            star(p, (3.4f + if (sin(a) > 0f) 1f else 0f) * d, Color(0xFFFFD84A).copy(alpha = fade))
        }
        Emote.SPARKLE -> for (i in 0 until 4) {
            val k = ((age * 1.3f + i / 4f) % 1f)
            val a = i * PI.toFloat() / 2f + 0.6f
            val p = at + Offset(cos(a) * (8f + 10f * k) * d, 10f * d + sin(a) * (8f + 10f * k) * d)
            star(p, 3f * d * sin(k * PI.toFloat()), Color(0xFFFFF2A8).copy(alpha = fade))
        }
        Emote.WAVE -> {
            // Little motion marks beside the head, like a hand waving.
            val c = at + Offset(16f * d, 8f * d)
            for (i in 0 until 3) {
                val rr = (5f + i * 4f) * d
                val a = 0.85f - i * 0.25f
                drawArc(
                    Color.White.copy(alpha = a * fade * (0.6f + 0.4f * sin(t * 9f - i))), -50f, 100f, false,
                    topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2f, rr * 2f), style = Stroke(1.6f * d, cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun DrawScope.bubble(c: Offset, r: Float, alpha: Float) {
    drawCircle(Color.White.copy(alpha = 0.95f * alpha), r, c)
    val tail = Path().apply {
        moveTo(c.x - r * 0.5f, c.y + r * 0.7f)
        lineTo(c.x - r * 0.95f, c.y + r * 1.3f)
        lineTo(c.x - r * 0.05f, c.y + r * 0.9f)
        close()
    }
    drawPath(tail, Color.White.copy(alpha = 0.95f * alpha))
}

private fun DrawScope.star(c: Offset, r: Float, color: Color) {
    if (r <= 0f) return
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/** Draws a buddy and its emotes outside the home screen, for previews and the picture tests. */
internal object BuddyPreview {
    fun DrawScope.draw(state: BuddyState, species: com.aether.launcher.data.BuddySpecies, box: Size) {
        val m = com.aether.launcher.ui.theme.Materials.LiquidChrome
        inset(0f, 0f, size.width - box.width, size.height - box.height) {
            drawBuddy(state, m, 1.3f, Offset.Zero, m.rim ?: Color(0xFF5CFFD0), napping = false, charging = false, look = BuddyLook(species, com.aether.launcher.data.BuddyArt.CHROME))
        }
    }

    fun DrawScope.emote(e: Emote, at: Offset) = drawEmote(e, 1.0f, 1.6f, 1.3f, at, density)
}
