package com.aether.launcher.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.Preset
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.fx.HudPaint
import com.aether.launcher.ui.fx.MathPaint
import com.aether.launcher.ui.fx.TAU_F
import com.aether.launcher.ui.fx.batShape
import com.aether.launcher.ui.fx.crescentShape
import com.aether.launcher.ui.fx.drawBow
import com.aether.launcher.ui.fx.drawDrips
import com.aether.launcher.ui.fx.drawLabel
import com.aether.launcher.ui.fx.drawRune
import com.aether.launcher.ui.fx.heartShape
import com.aether.launcher.ui.fx.splatShape
import com.aether.launcher.ui.fx.star5Path
import com.aether.launcher.ui.fx.twinklePath
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.clockPreviewFamily
import com.aether.launcher.ui.theme.facePreviewFamily
import androidx.compose.ui.platform.LocalContext
import com.aether.launcher.ui.fx.CandyHeartColors
import com.aether.launcher.ui.fx.HoliColors
import com.aether.launcher.ui.fx.candyHeart
import com.aether.launcher.ui.fx.diya
import com.aether.launcher.ui.fx.firecracker
import com.aether.launcher.ui.fx.ghost
import com.aether.launcher.ui.fx.glow
import com.aether.launcher.ui.fx.kinara
import com.aether.launcher.ui.fx.kiss
import com.aether.launcher.ui.fx.menorah
import com.aether.launcher.ui.fx.pumpkin
import com.aether.launcher.ui.fx.rangoli
import com.aether.launcher.ui.fx.redLantern
import com.aether.launcher.ui.fx.xmasTree
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.radialBrush
import kotlin.math.cos
import kotlin.math.sin

/**
 * A themed world as a little postcard: its sky, a live emblem (a turning spell circle, a radar
 * sweep, bats crossing a moon...) and its name set in its own clock font.
 */
@Composable
internal fun WorldCard(preset: Preset, selected: Boolean, accent: Color, hour: Float, onClick: () -> Unit) {
    val time = LocalAnimTime.current
    val palette = remember(preset, hour.toInt()) { paletteFor(preset.theme, hour) }
    val filesDir = LocalContext.current.filesDir
    val family = remember(preset) { if (preset.face.isNotEmpty()) facePreviewFamily(preset.face, filesDir) else clockPreviewFamily(preset.clockFont) }
    val shape = RoundedCornerShape(20.dp)
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.14f), label = "worldBorder")
    Pressable(onClick = onClick, burstColor = palette.accent) {
        Column(
            Modifier
                .width(132.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(palette.skyTop, palette.skyBottom)))
                .border(if (selected) 2.dp else 1.dp, border, shape),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.fillMaxWidth().height(84.dp)) {
                drawEmblem(preset, time.value, palette.accent, palette.glow1, palette.glow3)
            }
            Box(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
                BasicText(
                    preset.label,
                    style = TextStyle(color = Color.White, fontSize = 17.sp, fontFamily = family, textAlign = TextAlign.Center),
                    maxLines = 1,
                    // Wide faces (the mono math font, blackletter) shrink to fit the card.
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 17.sp),
                )
            }
        }
    }
}

private fun DrawScope.drawEmblem(preset: Preset, t: Float, accent: Color, glow1: Color, glow3: Color) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.height * 0.36f
    val px = 1.dp.toPx()
    when (preset) {
        Preset.WIZARD -> {
            drawCircle(radialBrush(listOf(accent.copy(alpha = 0.45f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
            rotate(t * 24f, c) {
                drawCircle(accent, r, c, alpha = 0.9f, style = Stroke(1.4f * px))
                drawCircle(accent, r * 0.72f, c, alpha = 0.6f, style = Stroke(px))
                for (i in 0 until 8) {
                    val a = i / 8f * TAU_F
                    val p = Offset(c.x + cos(a) * r * 0.86f, c.y + sin(a) * r * 0.86f)
                    drawRune(i * 2, p, r * 0.2f, accent, 0.95f, 1.2f * px)
                }
            }
            rotate(-t * 40f, c) { drawPath(star5Path(c, r * 0.6f, 0.38f), accent, alpha = 0.75f, style = Stroke(1.2f * px)) }
        }
        Preset.MILITARY -> {
            val green = Color(0xFF7CFF6A)
            for (k in 1..3) drawCircle(green, r * k / 3f, c, alpha = 0.4f, style = Stroke(px))
            drawLine(green.copy(alpha = 0.3f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), px)
            drawLine(green.copy(alpha = 0.3f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), px)
            val a = (t * 1.6f) % TAU_F
            drawArc(
                Brush.sweepGradient(listOf(Color.Transparent, green.copy(alpha = 0.55f)), c),
                startAngle = Math.toDegrees(a.toDouble()).toFloat() - 60f, sweepAngle = 60f, useCenter = true,
                topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2f, r * 2f),
            )
            val blip = Offset(c.x + r * 0.5f, c.y - r * 0.3f)
            drawCircle(green, 2.5f * px, blip, alpha = 0.5f + 0.5f * sin(t * 5f))
            drawLabel("GRID 7-K", 6 * px, 12 * px, 8 * px, green, 0.8f, HudPaint)
        }
        Preset.MATH -> {
            val chalk = Color.White
            val step = 12 * px
            var x = (t * 6f * px) % step
            while (x < size.width) { drawLine(chalk.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), px * 0.6f); x += step }
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0..40) {
                val u = i / 40f
                val px2 = size.width * 0.1f + u * size.width * 0.8f
                val py = c.y - sin(u * TAU_F * 1.5f + t * 2f) * r * 0.6f
                if (i == 0) path.moveTo(px2, py) else path.lineTo(px2, py)
            }
            drawPath(path, accent, style = Stroke(1.6f * px, cap = StrokeCap.Round))
            drawLabel("∫ sin x dx", c.x, size.height - 8 * px, 11 * px, chalk, 0.85f, MathPaint)
            drawLabel("π", size.width * 0.18f, 18 * px, 14 * px, chalk, 0.7f, MathPaint)
        }
        Preset.MAGICAL_GIRL -> {
            drawPath(crescentShape(Offset(c.x - r * 0.2f, c.y), r * 0.75f), Color(0xFFFFE27A), alpha = 0.9f)
            rotate(t * 30f, Offset(c.x + r * 0.55f, c.y + r * 0.1f)) {
                drawPath(star5Path(Offset(c.x + r * 0.55f, c.y + r * 0.1f), r * 0.42f), Color(0xFFFF8BD0))
            }
            for (i in 0 until 5) {
                val ph = (t * 0.7f + i * 0.21f) % 1f
                val p = Offset(size.width * (0.12f + 0.19f * i), size.height * (0.2f + 0.6f * ((i * 37) % 10) / 10f))
                drawPath(twinklePath(p, (3f + 4f * sin(ph * TAU_F).coerceAtLeast(0f)) * px), Color.White, alpha = 0.9f)
            }
        }
        Preset.GIRLY -> {
            drawBow(Offset(c.x, c.y - r * 0.1f), r * 0.75f, Color(0xFFFF9EC7), 1f)
            for (i in 0 until 4) {
                val ph = (t * 0.25f + i * 0.25f) % 1f
                val p = Offset(size.width * (0.15f + 0.23f * i), size.height * (1f - ph))
                drawPath(heartShape(p, 5f * px), glow1, alpha = (1f - ph) * 0.9f)
            }
        }
        Preset.EDGY -> {
            val red = Color(0xFFFF2A3D)
            drawCircle(red.copy(alpha = 0.25f), r * 1.1f, c)
            for (k in 0 until 3) {
                val ox = (k - 1) * r * 0.42f
                val tear = 0.6f + 0.4f * sin(t * 3f + k)
                drawLine(red, Offset(c.x + ox - r * 0.5f, c.y - r * 0.9f), Offset(c.x + ox - r * 0.5f + r * tear, c.y - r * 0.9f + r * 1.8f * tear), 3f * px, StrokeCap.Round)
            }
            val crack = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.75f, 0f); lineTo(size.width * 0.68f, size.height * 0.3f); lineTo(size.width * 0.8f, size.height * 0.5f)
                lineTo(size.width * 0.7f, size.height)
            }
            drawPath(crack, Color.White, alpha = 0.55f, style = Stroke(px))
        }
        Preset.CARTOON -> {
            for (i in 0 until 16) {
                val a = i / 16f * TAU_F + t * 0.4f
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(c.x + cos(a) * r * 1.1f, c.y + sin(a) * r * 1.1f), Offset(c.x + cos(a) * size.width, c.y + sin(a) * size.width), 2f * px)
            }
            val s = 1f + 0.08f * sin(t * 6f)
            drawPath(star5Path(c, r * 1.05f * s, 0.6f, 0.1f), Color(0xFFFFE04A))
            drawPath(star5Path(c, r * 1.05f * s, 0.6f, 0.1f), Color.Black, style = Stroke(2.5f * px))
            drawLabel("POW!", c.x, c.y + 5 * px, 15 * px, Color(0xFFFF3B5C), 1f, MathPaint)
        }
        Preset.PUNK -> {
            val pink = Color(0xFFFF2EA8)
            drawPath(splatShape(Offset(c.x - r * 0.4f, c.y), r * 0.8f, 7), Color(0xFFB6FF2E), alpha = 0.9f)
            drawDrips(Offset(c.x - r * 0.4f, c.y), r * 0.8f, 7, r * (0.6f + 0.4f * ((t * 0.3f) % 1f)), Color(0xFFB6FF2E), 0.9f)
            drawPath(splatShape(Offset(c.x + r * 0.7f, c.y - r * 0.2f), r * 0.5f, 3), pink, alpha = 0.9f)
            drawLine(Color.White, Offset(c.x - r * 1.4f, c.y + r * 0.9f), Offset(c.x + r * 1.4f, c.y - r * 0.9f), 2.5f * px, StrokeCap.Round)
        }
        Preset.GOTH -> {
            val moon = Offset(c.x + r * 0.6f, c.y - r * 0.2f)
            drawCircle(radialBrush(listOf(Color(0xFFEDE7F6), Color(0xFFB9A6D8)), moon, r * 0.75f), r * 0.75f, moon)
            for (i in 0 until 3) {
                val ph = (t * 0.18f + i * 0.33f) % 1f
                val x = size.width * (1.1f - ph * 1.2f)
                val y = size.height * (0.25f + 0.2f * i) + sin(ph * 12f + i) * 4 * px
                drawPath(batShape(x, y, (7f - i) * px, sin(t * 14f + i * 2f)), Color(0xFF07040C))
            }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, glow3.copy(alpha = 0.4f)), startY = size.height * 0.6f), topLeft = Offset(0f, size.height * 0.6f))
        }
        Preset.HALLOWEEN -> {
            val light = (0.65f + 0.35f * sin(t * 19f) * sin(t * 5f)).coerceIn(0.2f, 1f)
            pumpkin(Offset(c.x - r * 0.35f, c.y + r * 0.25f), r * 0.75f, light, 1f, 1)
            ghost(Offset(c.x + r * 0.9f, c.y - r * 0.35f + sin(t * 1.6f) * r * 0.18f), r * 0.38f, t, 0.9f)
        }
        Preset.HOLI -> {
            for (i in 0 until 5) {
                val a = i / 5f * TAU_F + t * 0.5f
                val pulse = 0.8f + 0.2f * sin(t * 2f + i)
                glow(c + Offset(cos(a), sin(a) * 0.6f) * r * 0.7f, r * 0.9f * pulse, HoliColors[i], 0.75f)
            }
            for (i in 0 until 14) {
                val a = i * 0.9f + t * 0.3f
                drawCircle(HoliColors[i.mod(HoliColors.size)], (1.2f + i % 3) * px, c + Offset(cos(a), sin(a)) * r * (1.1f + 0.2f * sin(t + i)))
            }
        }
        Preset.VALENTINES -> {
            val beat = 1f + 0.08f * sin(t * 4.2f).coerceAtLeast(0f)
            candyHeart(Offset(c.x - r * 0.25f, c.y), r * 0.9f * beat, CandyHeartColors[0], "BE MINE", 1f)
            rotate(-18f, Offset(c.x + r * 1.05f, c.y - r * 0.4f)) { kiss(Offset(c.x + r * 1.05f, c.y - r * 0.4f), r * 0.42f, Color(0xFFE0103C), 0.95f) }
        }
        Preset.CHRISTMAS -> {
            xmasTree(Offset(c.x, c.y + r * 1.05f), r * 1.85f, t, 1f)
            for (i in 0 until 10) {
                val ph = (t * 0.15f + i * 0.1f) % 1f
                drawCircle(Color.White, (1f + i % 2) * px, Offset(size.width * ((i * 0.37f) % 1f), size.height * ph), alpha = 0.8f)
            }
        }
        Preset.DIWALI -> {
            rangoli(c, r * 1.25f, t * 12f, 1f, listOf(Color(0xFFFF3D7F), Color(0xFFFFB020), Color(0xFF7A3BFF), Color(0xFF16C5B0)), 0.4f)
            diya(Offset(c.x - r * 0.15f, c.y + r * 0.35f), r * 0.55f, t, 1f)
        }
        Preset.HANUKKAH -> menorah(Offset(c.x, c.y + r * 0.55f), r * 2.6f, ((t / 0.8f).toInt() % 10).coerceAtMost(8), t, 1f)
        Preset.KWANZAA -> kinara(Offset(c.x, c.y + r * 0.75f), r * 2.5f, ((t / 0.8f).toInt() % 9).coerceAtMost(7), t, 1f)
        Preset.LUNAR_NEW_YEAR -> {
            redLantern(Offset(c.x - r * 0.4f, 0f), r * 0.55f, sin(t * 1.4f) * 8f, 0.8f + 0.2f * sin(t * 3f), 1f, mark = "\u798F")
            rotate(30f, Offset(c.x + r * 0.9f, c.y + r * 0.3f)) { firecracker(Offset(c.x + r * 0.9f, c.y + r * 0.3f), r * 0.35f, t, 1f) }
        }
        else -> Unit
    }
}
