package com.aether.launcher.ui.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppRepository
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.data.DrawerLayout
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.TextFont
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.ui.theme.clockPreviewFamily
import com.aether.launcher.ui.theme.clockScale
import com.aether.launcher.ui.theme.textFamily
import androidx.compose.ui.text.font.FontFamily
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.components.chromeBrush
import com.aether.launcher.ui.components.drawMaterialSwatch
import com.aether.launcher.ui.components.rimColor
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.mix
import com.aether.launcher.ui.theme.ChromeMaterial
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.materialFor
import com.aether.launcher.ui.theme.paletteFor

private val TitleStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val SectionStyle = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
private val BodyStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
private val HintStyle = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.5.sp)

/** Glass bottom sheet that springs up from a long-press on empty home space. */
@Composable
fun SettingsSheet(
    open: Boolean,
    settings: LauncherSettings,
    isDefault: Boolean,
    accent: Color,
    onChange: (LauncherSettings) -> Unit,
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
    notificationAccess: Boolean = false,
    swipeApp: AppInfo? = null,
    onClearSwipeApp: () -> Unit = {},
) {
    val context = LocalContext.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(
            if (open) 1f else 0f,
            if (open) spring(dampingRatio = 0.8f, stiffness = 280f) else spring(dampingRatio = 1f, stiffness = 500f),
        )
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!open && !visible) return
    BackHandler(enabled = open) { onDismiss() }

    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.8f).dp
    val hour = remember { currentHour() }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.5f * progress.value.coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .graphicsLayer { translationY = (1f - progress.value) * size.height }
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF21C2034), Color(0xF70E1020))))
                .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                // Taps inside the panel must not reach the dismissing scrim.
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.35f)),
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(GlyphType.SPARKLE, accent, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                BasicText("Make it yours", style = TitleStyle)
            }

            Section("PRESETS")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Preset.entries.forEach { preset ->
                    PresetCard(preset, preset.matches(settings), accent) { onChange(preset.applyTo(settings)) }
                }
            }

            Section("MATERIAL")
            Chips {
                IconMaterial.entries.forEach { m ->
                    Chip(m.label, settings.material == m, accent, material = materialFor(m)) {
                        onChange(settings.copy(material = m))
                    }
                }
            }

            Section("BACKGROUND")
            Chips {
                ThemeMode.entries.forEach { mode ->
                    Chip(mode.label, settings.theme == mode, accent, swatch = paletteFor(mode, hour)) {
                        onChange(settings.copy(theme = mode))
                    }
                }
            }

            Section("CLOCK FONT")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ClockFont.entries.forEach { font ->
                    FontCard(font, settings.clockFont == font, accent) { onChange(settings.copy(clockFont = font)) }
                }
            }
            settings.clockFont.living?.let { living ->
                Spacer(Modifier.height(8.dp))
                BasicText("Living font: $living", style = HintStyle.copy(color = accent))
            }

            Section("CLOCK STYLE")
            Chips {
                ClockStyle.entries.forEach { style ->
                    Chip(style.label, settings.clockStyle == style, accent) { onChange(settings.copy(clockStyle = style)) }
                }
            }

            Section("TEXT FONT")
            Chips {
                TextFont.entries.forEach { font ->
                    Chip(font.label, settings.textFont == font, accent, fontFamily = remember(font) { textFamily(font) }) {
                        onChange(settings.copy(textFont = font))
                    }
                }
            }

            Section("ICON ANIMATION")
            Chips {
                IconMotion.entries.forEach { motion ->
                    Chip(motion.label, settings.iconMotion == motion, accent) { onChange(settings.copy(iconMotion = motion)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Toggle("Living icons", "Icons become a tiny animation of what the app does: a shutter, a beat, a chat", settings.livingIcons, accent) {
                onChange(settings.copy(livingIcons = it))
            }

            Section("TOUCH EFFECT")
            Chips {
                TouchFx.entries.forEach { fx ->
                    Chip(fx.label, settings.touchFx == fx, accent) { onChange(settings.copy(touchFx = fx)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Toggle("Crits and combos", "1 tap in 100 is a critical hit. Tap fast for a combo; every 10 starts Fever mode", settings.crits, accent) {
                onChange(settings.copy(crits = it))
            }
            Toggle("Rich haptics", "Each tap effect has its own vibration", settings.richHaptics, accent) {
                onChange(settings.copy(richHaptics = it))
            }

            Section("SCREEN OVERLAY")
            Chips {
                ScreenFx.entries.forEach { fx ->
                    Chip(fx.label, settings.screenFx == fx, accent) { onChange(settings.copy(screenFx = fx)) }
                }
            }

            Section("OVERLAYS")
            Toggle("Drips", "Liquid metal runs off the icons and drops", settings.drips, accent) {
                onChange(settings.copy(drips = it))
            }
            Toggle("Sparkles", "Little stars twinkle on the tiles", settings.sparkles, accent) {
                onChange(settings.copy(sparkles = it))
            }
            Toggle("Neon glow", "Bloom around the rims (a halo on original icons)", settings.glowRings, accent) {
                onChange(settings.copy(glowRings = it))
            }

            Section("HOME SCREEN")
            BasicText("Layers to the left of home", style = BodyStyle)
            Spacer(Modifier.height(8.dp))
            Chips {
                (1..AppRepository.MAX_LAYERS).forEach { n ->
                    Chip("$n", settings.layers == n, accent) { onChange(settings.copy(layers = n)) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText("Swipe left opens", style = BodyStyle)
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        swipeApp?.label ?: "Nothing yet. Long-press any app and tap Swipe app",
                        style = if (swipeApp != null) HintStyle.copy(color = accent) else HintStyle,
                    )
                }
                if (swipeApp != null) SmallButton("Clear", accent, onClearSwipeApp)
            }

            Section("APP DRAWER")
            Chips {
                DrawerLayout.entries.forEach { layout ->
                    Chip(layout.label, settings.drawerLayout == layout, accent) { onChange(settings.copy(drawerLayout = layout)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            BasicText("Every layout has an A–Z rail on the right: slide along it to jump.", style = HintStyle)

            Section("NOTIFICATIONS")
            Toggle(
                "Notification weather",
                "Clouds, rain and storms as unread notifications pile up, drips on app icons, a rainbow when you clear them",
                settings.notificationFx,
                accent,
            ) { onChange(settings.copy(notificationFx = it)) }
            if (settings.notificationFx) {
                Spacer(Modifier.height(4.dp))
                if (notificationAccess) {
                    BasicText("Notification access is on ✓", style = HintStyle.copy(color = accent))
                } else {
                    SmallButton("Allow notification access", accent) { NotificationCounts.openAccessSettings(context) }
                }
                Spacer(Modifier.height(6.dp))
                BasicText("Aether only counts notifications per app. It never reads what they say.", style = HintStyle)
            }

            Section("BUDDY")
            Toggle("Drip", "A chrome blob on your dock. Tap it, throw it, let it nap", settings.buddy, accent) {
                onChange(settings.copy(buddy = it))
            }

            Section("EXTRAS")
            Toggle("Tilt parallax", "Sky and icons shift as you tilt the phone", settings.parallax, accent) {
                onChange(settings.copy(parallax = it))
            }
            Toggle("Finger trails", "Leave sparkles behind as you swipe", settings.trails, accent) {
                onChange(settings.copy(trails = it))
            }
            Toggle("App labels", "Names under home screen icons", settings.showLabels, accent) {
                onChange(settings.copy(showLabels = it))
            }

            Section("SHARE YOUR SETUP")
            ShareCode(settings, accent, onChange)

            Spacer(Modifier.height(18.dp))
            Pressable(onClick = onSetDefault, burstColor = accent, pressedScale = 0.97f, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isDefault) Color.White.copy(alpha = 0.07f) else accent.copy(alpha = 0.25f))
                        .border(1.dp, if (isDefault) Color.White.copy(alpha = 0.12f) else accent, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    BasicText(
                        if (isDefault) "Aether is your home screen ✓  (change)" else "Set Aether as home screen",
                        style = BodyStyle,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            BasicText(
                "Tips: swipe right for your layers, swipe left to open your swipe app. " +
                    "Long-press an app for quick actions. Slide a finger along the dock. " +
                    "Press Home on the home screen to send a shockwave. Tap with two fingers to call Drip over; " +
                    "tap Drip three times fast for a flip.",
                style = HintStyle,
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(22.dp))
    BasicText(title, style = SectionStyle)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun Chip(
    label: String,
    selected: Boolean,
    accent: Color,
    swatch: Palette? = null,
    material: ChromeMaterial? = null,
    fontFamily: FontFamily? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val background by animateColorAsState(if (selected) accent.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.07f), label = "chipBg")
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.14f), label = "chipBorder")
    Pressable(onClick = onClick, burstColor = accent) {
        Row(
            Modifier
                .clip(shape)
                .background(background)
                .border(1.dp, border, shape)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (swatch != null) {
                Box(
                    Modifier.size(14.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(swatch.glow1, swatch.skyBottom, swatch.glow3))),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (material != null) {
                Canvas(Modifier.size(14.dp)) { drawMaterialSwatch(material) }
                Spacer(Modifier.width(8.dp))
            }
            BasicText(
                label,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    fontFamily = fontFamily,
                ),
            )
        }
    }
}

@Composable
private fun Toggle(label: String, description: String, checked: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val knob by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "knob",
    )
    Pressable(onClick = { onToggle(!checked) }, burstColor = accent, pressedScale = 0.98f, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(label, style = BodyStyle)
                Spacer(Modifier.height(2.dp))
                BasicText(description, style = HintStyle)
            }
            Canvas(Modifier.size(width = 46.dp, height = 26.dp)) {
                val k = knob.coerceIn(0f, 1f)
                drawRoundRect(lerp(Color.White.copy(alpha = 0.18f), accent, k), cornerRadius = CornerRadius(size.height / 2f))
                val r = size.height / 2f - 3.dp.toPx()
                val x = mix(size.height / 2f, size.width - size.height / 2f, knob)
                // The knob stretches a little mid-flight.
                drawCircle(Color.White, radius = r * (1f + 0.4f * k * (1f - k)), center = Offset(x, size.height / 2f))
            }
        }
    }
}

/** A little live preview tile for a preset: its metal on its tile, with the preset's name. */
@Composable
private fun PresetCard(preset: Preset, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val material = materialFor(preset.material) ?: return
    val time = LocalAnimTime.current
    val shape = RoundedCornerShape(18.dp)
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.12f), label = "presetBorder")
    Pressable(onClick = onClick, burstColor = material.rim ?: accent) {
        Column(
            Modifier
                .width(92.dp)
                .clip(shape)
                .background(Color.White.copy(alpha = if (selected) 0.12f else 0.05f))
                .border(if (selected) 1.5.dp else 1.dp, border, shape)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(48.dp)) {
                val t = time.value
                val corner = CornerRadius(size.minDimension * 0.28f)
                drawRoundRect(Brush.verticalGradient(listOf(material.tileTop, material.tileBottom)), cornerRadius = corner)
                val inset = size.minDimension * 0.24f
                drawCircle(
                    chromeBrush(material, size.width, size.height, t, Offset.Zero, preset.ordinal.toFloat()),
                    radius = size.minDimension / 2f - inset,
                )
                drawRoundRect(
                    rimColor(material, Color(0xFF5CFFD0), t, preset.ordinal.toFloat()),
                    cornerRadius = corner,
                    style = Stroke(1.5.dp.toPx()),
                )
            }
            Spacer(Modifier.height(8.dp))
            BasicText(
                preset.label.uppercase(),
                style = TextStyle(color = material.label, fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Medium),
            )
        }
    }
}

/** "12:34" set in a clock face, with its name; living faces get a small LIVE tag. */
@Composable
private fun FontCard(font: ClockFont, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.12f), label = "fontBorder")
    val family = remember(font) { clockPreviewFamily(font) }
    Pressable(onClick = onClick, burstColor = accent) {
        Column(
            Modifier
                .width(104.dp)
                .clip(shape)
                .background(Color.White.copy(alpha = if (selected) 0.12f else 0.05f))
                .border(if (selected) 1.5.dp else 1.dp, border, shape)
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                BasicText(
                    "12:34",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 30.sp * clockScale(font),
                        fontFamily = family,
                        fontWeight = if (family == null) FontWeight.Light else FontWeight.Normal,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(font.label.uppercase(), style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp, letterSpacing = 0.6.sp))
                if (font.living != null) {
                    Spacer(Modifier.width(4.dp))
                    BasicText(
                        "LIVE",
                        style = TextStyle(color = Color(0xFF111318), fontSize = 7.sp, fontWeight = FontWeight.Black),
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(accent).padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/** Shows the code for the current look, copies it, and applies one from the clipboard. */
@Composable
private fun ShareCode(settings: LauncherSettings, accent: Color, onChange: (LauncherSettings) -> Unit) {
    val context = LocalContext.current
    val code = remember(settings) { SetupCode.encode(settings) }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    BasicText(code, style = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp))
    Spacer(Modifier.height(4.dp))
    BasicText("Send this to a friend; they paste it here to get your exact look.", style = HintStyle)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SmallButton("Copy code", accent) {
            clipboard?.setPrimaryClip(ClipData.newPlainText("Setup code", code))
            toast("Code copied")
        }
        SmallButton("Paste a code", accent) {
            val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
            val decoded = text?.let(SetupCode::decode)
            if (decoded == null) {
                toast("No setup code on the clipboard")
            } else {
                // A code carries the look; keep this phone's own layout choices.
                onChange(decoded.copy(drawerLayout = settings.drawerLayout, layers = settings.layers, livingIcons = settings.livingIcons))
                toast("Look applied")
            }
        }
    }
}

@Composable
private fun SmallButton(label: String, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Pressable(onClick = onClick, burstColor = accent, pressedScale = 0.95f) {
        BasicText(
            label,
            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier
                .clip(shape)
                .background(accent.copy(alpha = 0.22f))
                .border(1.dp, accent.copy(alpha = 0.7f), shape)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}
