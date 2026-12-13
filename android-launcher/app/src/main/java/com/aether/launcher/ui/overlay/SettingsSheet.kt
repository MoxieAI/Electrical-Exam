package com.aether.launcher.ui.overlay

import com.aether.launcher.ui.theme.roundSafe
import com.aether.launcher.ui.theme.themed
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppRepository
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.BuddySeries
import com.aether.launcher.data.BuddyVoice
import com.aether.launcher.data.CardEnter
import com.aether.launcher.data.CardExit
import com.aether.launcher.data.CardFill
import com.aether.launcher.data.CardIcon
import com.aether.launcher.data.CardIdle
import com.aether.launcher.data.CardLook
import com.aether.launcher.data.CardText
import com.aether.launcher.data.CardTint
import com.aether.launcher.data.Freedom
import com.aether.launcher.data.Personality
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.data.DockStyle
import com.aether.launcher.data.DrawerLayout
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconLabel
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Motes
import com.aether.launcher.data.Sky
import com.aether.launcher.data.WeatherSource
import com.aether.launcher.data.clearOverWallpaper
import com.aether.launcher.data.nothingOverWallpaper
import com.aether.launcher.data.toggleOverlay
import com.aether.launcher.data.Preset
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.PageFx
import com.aether.launcher.data.CardSkin
import com.aether.launcher.data.SetupCode
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.Vip
import com.aether.launcher.data.surprise
import com.aether.launcher.ui.buddy.BuddyPortrait
import com.aether.launcher.system.AetherAccessService
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.system.SystemActions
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
import com.aether.launcher.ui.theme.clockPreviewFamily
import com.aether.launcher.ui.theme.faceFamily
import com.aether.launcher.ui.theme.facePreviewFamily
import com.aether.launcher.ui.theme.livingBlurb
import com.aether.launcher.data.Faces
import com.aether.launcher.data.Season
import com.aether.launcher.ui.theme.clockScale
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.materialFor
import com.aether.launcher.ui.theme.paletteFor
import com.aether.launcher.ui.theme.textFamily
import com.aether.launcher.ui.theme.windowSizeDp
import kotlin.math.roundToInt
import kotlin.math.sin
import com.aether.launcher.ui.theme.clampTo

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
    vips: List<Vip> = emptyList(),
    onVipsChange: (List<Vip>) -> Unit = {},
    focusUntil: Long = 0L,
    focusCount: Int = 0,
    onFocus: (minutes: Int?) -> Unit = {},
    weatherCity: String = "",
    weatherNow: com.aether.launcher.data.WeatherNow? = null,
    onWeatherCity: (String) -> Unit = {},
    onUseLocation: () -> Unit = {},
    customTapSet: Boolean = false,
    onPickTapSound: () -> Unit = {},
    widgets: List<Pair<Int, String>> = emptyList(),
    onAddWidget: () -> Unit = {},
    onRemoveWidget: (Int) -> Unit = {},
    onMoveWidget: (Int, Int) -> Unit = { _, _ -> },
    onLiveWallpaper: () -> Unit = {},
    onLookAction: (com.aether.launcher.data.LookGuide.Action) -> Unit = {},
    onShareCard: () -> Unit = {},
    onScanPicture: () -> Unit = {},
    onImportText: (String) -> Unit = {},
    onClearTapSound: () -> Unit = {},
    onSaveChime: () -> Unit = {},
    onOpenOs: () -> Unit = {},
    onKeyboard: () -> Unit = {},
    onPower: () -> Unit = {},
    onCustomizeControls: () -> Unit = {},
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

    val maxHeight = windowSizeDp().height * 0.8f
    val hour = remember { currentHour() }
    var library by remember { mutableStateOf<LibraryTarget?>(null) }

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
                BasicText("Make it yours", style = TitleStyle.themed)
            }

            Section("LOOK GUIDE")
            LookGuideBox(settings, accent, onChange, onLookAction)

            Section("WORLDS")
            BasicText(
                "A whole world in one tap: sky, fonts, overlays, tap and swipe effects, page turns and a buddy who lives there.",
                style = HintStyle.themed,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Preset.entries.filter { it.isWorld }.forEach { world ->
                    WorldCard(world, world.matches(settings), accent, hour) { onChange(world.applyTo(settings)) }
                }
            }

            Section("PRESETS")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Preset.entries.filter { !it.isWorld }.forEach { preset ->
                    PresetCard(preset, preset.matches(settings), accent) { onChange(preset.applyTo(settings)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmallButton("Surprise me", accent) { onChange(settings.surprise()) }
                Spacer(Modifier.width(10.dp))
                BasicText("Rolls a random look. Tap again until one sticks.", style = HintStyle.themed)
            }

            Section("MATERIAL")
            Chips {
                IconMaterial.entries.forEach { m ->
                    Chip(m.label, settings.material == m, accent, material = materialFor(m)) {
                        onChange(settings.copy(material = m))
                    }
                }
            }

            Section("ICON SHAPE")
            Chips {
                IconShape.entries.forEach { shape ->
                    Chip(shape.label, settings.iconShape == shape, accent) { onChange(settings.copy(iconShape = shape)) }
                }
            }

            Section("ICON EFFECTS")
            BasicText("Stack as many as you like. Tap again to take one off.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                IconFx.entries.forEach { fx ->
                    val on = fx in settings.iconFx
                    Chip(fx.label, on, accent) {
                        onChange(settings.copy(iconFx = if (on) settings.iconFx - fx else settings.iconFx + fx))
                    }
                }
            }
            if (settings.iconFx.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                SmallButton("Clear effects", accent) { onChange(settings.copy(iconFx = emptySet())) }
            }

            Section("LABELS")
            Chips {
                IconLabel.entries.forEach { label ->
                    Chip(label.label, settings.labelStyle == label, accent) { onChange(settings.copy(labelStyle = label)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Chips {
                listOf("Small", "Medium", "Large").forEachIndexed { i, name ->
                    Chip(name, settings.labelSize == i, accent) { onChange(settings.copy(labelSize = i)) }
                }
            }

            Section("MOOD")
            MoodDial(settings.mood, accent) { onChange(settings.copy(mood = it)) }
            Spacer(Modifier.height(6.dp))
            BasicText("One dial for everything: how far icons move and how big taps go.", style = HintStyle.themed)

            Section("BACKGROUND")
            Chips {
                ThemeMode.entries.forEach { mode ->
                    Chip(mode.label, settings.theme == mode, accent, swatch = paletteFor(mode, hour)) {
                        onChange(settings.copy(theme = mode))
                    }
                }
            }
            if (settings.theme == ThemeMode.WALLPAPER) {
                Spacer(Modifier.height(12.dp))
                BasicText("On your wallpaper", style = BodyStyle.themed)
                Spacer(Modifier.height(4.dp))
                BasicText("Pick what floats over your photo, up to two at once, or nothing at all. Tap one again to take it off.", style = HintStyle.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    Chip("Nothing, just my wallpaper", settings.nothingOverWallpaper, accent) { onChange(settings.clearOverWallpaper()) }
                    Chip("Floating dots", settings.motes == Motes.ON, accent) {
                        onChange(settings.copy(motes = if (settings.motes == Motes.ON) Motes.OFF else Motes.ON))
                    }
                    ScreenFx.entries.filter { it != ScreenFx.NONE }.forEach { fx ->
                        Chip(fx.label, settings.screenFx == fx || settings.screenFx2 == fx, accent) { onChange(settings.toggleOverlay(fx)) }
                    }
                }
            }

            Section("CLOCK FONT")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LibraryCard(accent) { library = LibraryTarget(text = false) }
                if (settings.clockFace.isNotEmpty()) FaceCard(settings.clockFace, true, accent) { library = LibraryTarget(text = false) }
                ClockFont.entries.forEach { font ->
                    FontCard(font, settings.clockFace.isEmpty() && settings.clockFont == font, accent) { onChange(settings.copy(clockFont = font, clockFace = "")) }
                }
            }
            livingBlurb(settings.clockFont, settings.clockFace)?.let { living ->
                Spacer(Modifier.height(8.dp))
                BasicText("Living font: $living", style = HintStyle.themed.copy(color = accent))
            }
            Spacer(Modifier.height(10.dp))
            BasicText("Seasonal fonts from Google Fonts, 122 of them built in:", style = HintStyle.themed)
            Spacer(Modifier.height(6.dp))
            Chips {
                Season.entries.forEach { season ->
                    Chip(season.label, false, accent) { library = LibraryTarget(text = false, season = season) }
                }
            }

            Section("CLOCK STYLE")
            Chips {
                ClockStyle.entries.forEach { style ->
                    Chip(style.label, settings.clockStyle == style, accent) { onChange(settings.copy(clockStyle = style)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Toggle("Dripping colon", "The colon drips like a faucet, once a second", settings.drippingColon, accent) {
                onChange(settings.copy(drippingColon = it))
            }

            Section("TEXT FONT")
            Chips {
                if (settings.textFace.isNotEmpty()) {
                    Chip(Faces.label(settings.textFace), true, accent, fontFamily = remember(settings.textFace) { faceFamily(settings.textFace, context.filesDir) }) {
                        library = LibraryTarget(text = true)
                    }
                }
                TextFont.entries.forEach { font ->
                    Chip(font.label, settings.textFace.isEmpty() && settings.textFont == font, accent, fontFamily = remember(font) { textFamily(font) }) {
                        onChange(settings.copy(textFont = font, textFace = ""))
                    }
                }
                Chip("More fonts…", false, accent) { library = LibraryTarget(text = true) }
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

            Section("CLICK PACK")
            Chips {
                ClickPack.entries.forEach { pack ->
                    Chip(pack.label, settings.clickPack == pack, accent) { onChange(settings.copy(clickPack = pack)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            BasicText(
                if (settings.clickPack == ClickPack.NONE) {
                    "A pack fills every tap: single, double, hold-and-release, trail and crits, each with its own buzz."
                } else {
                    "${settings.clickPack.label}: ${settings.clickPack.blurb}. Hold anywhere to charge, let go to blast; double-tap for its second move."
                },
                style = HintStyle.themed.copy(color = if (settings.clickPack == ClickPack.NONE) HintStyle.color else accent),
            )

            Section("SCREEN OVERLAY")
            Chips {
                ScreenFx.entries.forEach { fx ->
                    Chip(fx.label, settings.screenFx == fx, accent) { onChange(settings.copy(screenFx = fx)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            BasicText("Stack a second one", style = BodyStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                ScreenFx.entries.forEach { fx ->
                    Chip(fx.label, settings.screenFx2 == fx, accent) { onChange(settings.copy(screenFx2 = fx)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Toggle(
                "Over everything",
                "Overlays draw on top of icons, the dock and the app drawer too, not just the sky",
                settings.overlayFront,
                accent,
            ) { onChange(settings.copy(overlayFront = it)) }
            Spacer(Modifier.height(12.dp))
            BasicText("Floating dots", style = BodyStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                Motes.entries.forEach { m -> Chip(m.label, settings.motes == m, accent) { onChange(settings.copy(motes = m)) } }
            }

            Section("FINGER TRAIL")
            BasicText("What follows your finger when you drag or swipe. Match uses your tap effect.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                TrailFx.entries.forEach { trail ->
                    Chip(trail.label, settings.trailFx == trail, accent) { onChange(settings.copy(trailFx = trail)) }
                }
            }
            if (!settings.trails) {
                Spacer(Modifier.height(6.dp))
                BasicText("Finger trails are switched off in Extras below. Switch them on to see these.", style = HintStyle.themed.copy(color = accent))
            }

            Section("PAGE TURN")
            BasicText("How home pages change when you swipe between them.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                PageFx.entries.forEach { page ->
                    Chip(page.label, settings.pageFx == page, accent) { onChange(settings.copy(pageFx = page)) }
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
            Toggle("Use shine", "Apps you open a lot polish up and gleam; ones you ignore for weeks tarnish", settings.useShine, accent) {
                onChange(settings.copy(useShine = it))
            }
            Toggle("Gravity", "Tilt the phone and the icons slide, like they sit in liquid", settings.gravity, accent) {
                onChange(settings.copy(gravity = it))
            }

            Section("DOCK")
            Chips {
                DockStyle.entries.forEach { dock ->
                    Chip(dock.label, settings.dockStyle == dock, accent) { onChange(settings.copy(dockStyle = dock)) }
                }
            }

            Section("AETHER OS")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "Aether's own status bar, control center, app switcher and boot, plus which system access it has and why.",
                    style = HintStyle.themed,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                SmallButton("Open", accent, onOpenOs)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "Power mode: the whole phone's colors, status bar icons, motion, screen, Private DNS, radio switches, apps and restart, after a one-time unlock.",
                    style = HintStyle.themed,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                SmallButton("Power", accent, onPower)
            }
            Spacer(Modifier.height(8.dp))
            Toggle("Aether status bar", "Time, alerts, network and battery in the world's font", settings.statusBar, accent) { onChange(settings.copy(statusBar = it)) }
            Toggle("Control center", "Controls in the notification center and the right of the status bar", settings.controlCenter, accent) { onChange(settings.copy(controlCenter = it)) }
            if (settings.controlCenter) {
                Toggle("Split the pull-down", "Right half pulls the control center, left half notifications", settings.splitPullDown, accent) { onChange(settings.copy(splitPullDown = it)) }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        "Pick its tiles and their order, shape, color and background, and what else it shows.",
                        style = HintStyle.themed,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    SmallButton("Customize", accent, onCustomizeControls)
                }
            }
            Toggle("App switcher", "Hold the status bar to see recent apps", settings.appSwitcher, accent) { onChange(settings.copy(appSwitcher = it)) }
            Toggle("Boot animation", "Plays when Aether starts fresh", settings.bootIntro, accent) { onChange(settings.copy(bootIntro = it)) }
            Toggle("Double-tap to lock", "Two taps on empty space. Needs system actions", settings.doubleTapLock, accent) { onChange(settings.copy(doubleTapLock = it)) }

            Section("HOME SCREEN")
            BasicText("Layers to the left of home", style = BodyStyle.themed)
            Spacer(Modifier.height(8.dp))
            Chips {
                (1..AppRepository.MAX_LAYERS).forEach { n ->
                    Chip("$n", settings.layers == n, accent) { onChange(settings.copy(layers = n)) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText("Swipe left opens", style = BodyStyle.themed)
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        swipeApp?.label ?: "Nothing yet. Long-press any app and tap Swipe app",
                        style = if (swipeApp != null) HintStyle.copy(color = accent) else HintStyle,
                    )
                }
                if (swipeApp != null) SmallButton("Clear", accent, onClearSwipeApp)
            }

            Section("FOCUS PUDDLE")
            BasicText(
                if (focusCount == 0) {
                    "Long-press any distracting app and tap Focus puddle. During focus those apps melt into a puddle above the dock and won't open with a tap."
                } else {
                    "$focusCount app${if (focusCount == 1) "" else "s"} will melt into the puddle. Long-press an app and tap Open to use it anyway."
                },
                style = HintStyle.themed,
            )
            Spacer(Modifier.height(8.dp))
            Chips {
                listOf(25, 50, 90).forEach { m ->
                    Chip("$m min", false, accent) { onFocus(m) }
                }
                if (focusUntil > 0L) Chip("End focus", true, accent) { onFocus(null) }
            }

            Section("APP DRAWER")
            Chips {
                DrawerLayout.entries.forEach { layout ->
                    Chip(layout.label, settings.drawerLayout == layout, accent) { onChange(settings.copy(drawerLayout = layout)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            BasicText("Every layout has an A–Z rail on the right: slide along it to jump.", style = HintStyle.themed)

            Section("NOTIFICATIONS")
            Toggle(
                "Aether notification center",
                "Pull down on home for a themed panel: swipe a card away, tap to open, clear all with a bang. Off uses the phone's shade",
                settings.notificationCenter,
                accent,
            ) { onChange(settings.copy(notificationCenter = it)) }
            if (settings.notificationCenter) {
                Spacer(Modifier.height(4.dp))
                BasicText("Card style", style = BodyStyle.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    CardSkin.entries.forEach { skin ->
                        Chip(skin.label, settings.cardSkin == skin, accent) { onChange(settings.copy(cardSkin = skin)) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CardLookEditor(settings, accent, onChange)
                Spacer(Modifier.height(6.dp))
                // Notification weather shows its own access button just below.
                if (!notificationAccess && !settings.notificationFx) {
                    SmallButton("Allow notification access", accent) { NotificationCounts.openAccessSettings(context) }
                    Spacer(Modifier.height(6.dp))
                }
            }
            Toggle(
                "Notification drips",
                "Drips on app icons and a pool of liquid metal that rises as unread notifications pile up. For rain and thunder from your unread pile, pick My notifications under Weather",
                settings.notificationFx,
                accent,
            ) { onChange(settings.copy(notificationFx = it)) }
            if (settings.notificationFx) {
                Spacer(Modifier.height(4.dp))
                if (notificationAccess) {
                    BasicText("Notification access is on ✓", style = HintStyle.themed.copy(color = accent))
                } else {
                    SmallButton("Allow notification access", accent) { NotificationCounts.openAccessSettings(context) }
                }
            }
            Toggle(
                "Message reactions",
                "Messages from your VIPs get their own color and effect; words like \"congrats\" or \"lol\" set off confetti or laughs",
                settings.messageReactions,
                accent,
            ) { onChange(settings.copy(messageReactions = it)) }
            if (settings.messageReactions) {
                Spacer(Modifier.height(6.dp))
                VipEditor(vips, accent, onVipsChange)
            }
            Spacer(Modifier.height(8.dp))
            BasicText(
                if (settings.messageReactions) {
                    "Aether counts notifications per app. For reactions it checks the title and text in memory, " +
                        "the moment they arrive, for your VIP names and a few words. Nothing is saved or sent anywhere."
                } else {
                    "Aether only counts notifications per app. It never reads what they say."
                },
                style = HintStyle.themed,
            )

            Toggle(
                "Vibe from the song",
                "While music plays, the sky takes the album art's color, a now-playing chip sits under the clock and your buddy dances",
                settings.vibeFromSong,
                accent,
            ) { onChange(settings.copy(vibeFromSong = it)) }

            Section("PHONE REACTIONS")
            Toggle(
                "React to the phone",
                "A bolt when you plug in, fireworks at 100%, curtains on unlock, a comet for new apps, a tumble when you shake it",
                settings.phoneReactions,
                accent,
            ) { onChange(settings.copy(phoneReactions = it)) }

            Section("BUDDY")
            Toggle("Buddy", "A little friend on your dock. Tap it, throw it, let it nap", settings.buddy, accent) {
                onChange(settings.copy(buddy = it))
            }
            if (settings.buddy) {
                // 88 buddies in their series, one swipeable row each; rows only draw what's on screen.
                BuddySeries.entries.forEach { series ->
                    val members = BuddySpecies.entries.filter { it.series == series }
                    if (members.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        BasicText("${series.label.uppercase()}  ·  ${members.size}", style = HintStyle.themed.copy(letterSpacing = 1.sp))
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(members, key = { it.name }) { sp ->
                                BuddyCard(sp.label, settings.buddySpecies == sp, accent, onClick = { onChange(settings.copy(buddySpecies = sp)) }) {
                                    BuddyPortrait(sp, settings.buddyArt)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                BasicText("${settings.buddySpecies.label}: ${settings.buddySpecies.quirk}", style = HintStyle.themed.copy(color = accent))
                Spacer(Modifier.height(12.dp))
                BasicText("Drawn as", style = BodyStyle.themed)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BuddyArt.entries, key = { it.name }) { art ->
                        BuddyCard(art.label, settings.buddyArt == art, accent, onClick = { onChange(settings.copy(buddyArt = art)) }) {
                            BuddyPortrait(settings.buddySpecies, art)
                        }
                    }
                }
                BuddyLifeSettings(settings, accent, onChange)
            }

            Section("WEATHER")
            Toggle(
                "Weather on screen",
                "Rain down the glass, thunder, snow, fog, sunshine and frost, and the buddies grab umbrellas and beanies. Off, it never rains on your screen",
                settings.weatherFx,
                accent,
            ) { onChange(settings.copy(weatherFx = it)) }
            if (settings.weatherFx) {
                Spacer(Modifier.height(4.dp))
                BasicText("Comes from", style = BodyStyle.themed)
                Spacer(Modifier.height(8.dp))
                Chips {
                    WeatherSource.entries.forEach { src ->
                        Chip(src.label, settings.weatherSource == src, accent) { onChange(settings.copy(weatherSource = src)) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                BasicText(settings.weatherSource.hint, style = HintStyle.themed)
                Spacer(Modifier.height(8.dp))
            }
            if (settings.weatherFx && settings.weatherSource == WeatherSource.PICK) {
                Chips {
                    Sky.entries.forEach { sky ->
                        Chip(pickLabel(sky), settings.pickedSky == sky, accent) { onChange(settings.copy(pickedSky = sky)) }
                    }
                }
            }
            if (settings.weatherFx && settings.weatherSource == WeatherSource.NOTIFICATIONS && !notificationAccess) {
                SmallButton("Allow notification access", accent) { NotificationCounts.openAccessSettings(context) }
            }
            if (settings.weatherFx && settings.weatherSource == WeatherSource.REAL) {
                var cityDraft by remember(weatherCity) { mutableStateOf(weatherCity) }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = cityDraft,
                        onValueChange = { cityDraft = it.take(60) },
                        singleLine = true,
                        textStyle = BodyStyle.themed,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            if (cityDraft.isEmpty()) BasicText(if (weatherCity.isEmpty()) "Using your location. Or type a city" else "City", style = HintStyle.themed)
                            inner()
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                    SmallButton("Set", accent) { onWeatherCity(cityDraft) }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallButton("Use my location", accent, onUseLocation)
                    Spacer(Modifier.width(10.dp))
                    BasicText(
                        weatherNow?.let { "Now: ${it.tempC.roundSafe()}° ${it.sky.label.lowercase()}${if (it.place.isNotBlank()) " in ${it.place}" else ""}" } ?: "Waiting for the forecast",
                        style = HintStyle.themed,
                    )
                }
                Spacer(Modifier.height(4.dp))
                BasicText(
                    "Forecast from Open-Meteo (free, no account). Your location is rounded to about a kilometer and only sent to Open-Meteo, every 30 minutes at most.",
                    style = HintStyle.themed,
                )
            }

            Section("SOUND AND BEAT")
            Toggle(
                "Sounds",
                "Tiny synth sounds for taps (they change with the click pack), launches, the drawer and the buddies. Silent on silent",
                settings.sounds,
                accent,
            ) { onChange(settings.copy(sounds = it)) }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallButton(if (customTapSet) "Change tap sound" else "Pick a tap sound", accent, onPickTapSound)
                if (customTapSet) SmallButton("Use the synth tap", accent, onClearTapSound)
            }
            Spacer(Modifier.height(10.dp))
            SmallButton("Save the Aether chime as a notification sound", accent, onSaveChime)
            Spacer(Modifier.height(6.dp))
            Toggle(
                "Beat sync",
                "Buddies dance and the home screen pulses to the real beat of what's playing. Android asks for the audio permission for this; Aether only measures the loudness of what's playing (never the mic), in memory",
                settings.beatSync,
                accent,
            ) { onChange(settings.copy(beatSync = it)) }
            Toggle(
                "Quiet hours",
                "11 pm to 7 am and during Do Not Disturb: no sounds, no surprises, and the buddies sleep",
                settings.quietHours,
                accent,
            ) { onChange(settings.copy(quietHours = it)) }

            Section("WIDGETS AND WALLPAPER")
            BasicText("Widgets from your other apps sit on the first page, between the clock and your apps.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            for ((id, name) in widgets) {
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(name, style = BodyStyle.themed, modifier = Modifier.weight(1f))
                    SmallButton("Up", accent) { onMoveWidget(id, -1) }
                    Spacer(Modifier.width(6.dp))
                    SmallButton("Remove", accent) { onRemoveWidget(id) }
                }
            }
            Spacer(Modifier.height(6.dp))
            SmallButton("Add a widget", accent, onAddWidget)
            Spacer(Modifier.height(12.dp))
            BasicText("Aether sky is a live wallpaper: your theme, the weather and your buddy, behind any app or on the lock screen. Aether also has two widgets for other home screens: your buddy, and a lava lamp that fills with your battery.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            SmallButton("Set Aether sky as wallpaper", accent, onLiveWallpaper)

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

            Section("BEYOND THE HOME SCREEN")
            Toggle(
                "Effects over other apps",
                "Your tap effect bursts on whatever you tap in any app and a hold bursts bigger. Aether only learns where the button is, never what it says. Nothing on the lock screen, in password fields or on keyboards",
                settings.fxOverApps,
                accent,
            ) { onChange(settings.copy(fxOverApps = it)) }
            if (settings.fxOverApps) {
                Toggle(
                    "Swipe trail when you scroll",
                    "Your swipe trail runs the way you scrolled, as far as the page moved. Android never tells other apps where a finger is, so it follows the scroll, not your exact fingertip. Turn your swipe trail off to turn this off everywhere",
                    settings.appTrails && settings.trailFx != com.aether.launcher.data.TrailFx.OFF,
                    accent,
                ) { onChange(settings.copy(appTrails = it, trailFx = if (it && settings.trailFx == com.aether.launcher.data.TrailFx.OFF) com.aether.launcher.data.TrailFx.MATCH else settings.trailFx)) }
                Spacer(Modifier.height(4.dp))
                if (AetherAccessService.enabled(context)) {
                    BasicText("Aether's accessibility switch is on ✓", style = HintStyle.themed.copy(color = accent))
                } else {
                    SmallButton("Turn on Aether in Accessibility", accent) { openSystem(context, android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                    Spacer(Modifier.height(6.dp))
                    BasicText(
                        "Look for Aether system actions and effects under Downloaded apps. If its switch is greyed out (Android 13 and up, for apps installed outside the Play Store): open Aether's App info, tap ⋮ at the top and choose Allow restricted settings, then try again.",
                        style = HintStyle.themed,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            BasicText("Lock screen", style = BodyStyle.themed)
            Spacer(Modifier.height(2.dp))
            BasicText(
                "Your phone's own lock, with your world behind it: the sky, the weather, your overlays, and your buddy napping at night, charging with the phone, hopping for a new notification and cheering when you unlock. The clock, PIN, fingerprint and notifications stay the phone's own.",
                style = HintStyle.themed,
            )
            Spacer(Modifier.height(8.dp))
            val onLock = remember { SystemActions.wallpaperOnLock(context) }
            if (onLock) {
                BasicText("Aether sky is on your lock screen ✓", style = HintStyle.themed.copy(color = accent))
                Spacer(Modifier.height(6.dp))
            }
            SmallButton(if (onLock) "Set it again" else "Put it on the lock screen", accent, onLiveWallpaper)
            Spacer(Modifier.height(6.dp))
            BasicText("In the preview, tap Set wallpaper and pick Lock screen, or Home and lock screen.", style = HintStyle.themed)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText("Chrome Keys keyboard", style = BodyStyle.themed)
                    Spacer(Modifier.height(2.dp))
                    BasicText("Spell check, glide typing, letter styles and your buddy on the keys, in your world's look in every app", style = HintStyle.themed)
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton("Make it yours", accent, onKeyboard)
                SmallButton("Turn on", accent) { openSystem(context, android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS) }
                SmallButton("Switch keyboard", accent) {
                    context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)?.showInputMethodPicker()
                }
            }
            Spacer(Modifier.height(14.dp))
            BasicText("Nightstand", style = BodyStyle.themed)
            Spacer(Modifier.height(2.dp))
            BasicText("A dim clock, tonight's moon, your next alarm and a sleeping buddy while the phone charges. Pick Aether Nightstand as the screen saver.", style = HintStyle.themed)
            Spacer(Modifier.height(8.dp))
            SmallButton("Screen saver settings", accent) { openSystem(context, android.provider.Settings.ACTION_DREAM_SETTINGS) }

            Section("SHARE YOUR SETUP")
            ShareCode(settings, accent, onImportText, onShareCard, onScanPicture)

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
                        style = BodyStyle.themed,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            BasicText(
                "Tips: swipe right for your layers, swipe left to open your swipe app. " +
                    "Long-press an app for quick actions. Slide a finger along the dock. " +
                    "Press Home on the home screen to send a shockwave. Tap with two fingers to call your buddy over; " +
                    "tap it three times fast for a flip. Pinch in for the drawer, out for settings. " +
                    "Hold anywhere with a click pack on to charge a blast.",
                style = HintStyle.themed,
            )
            Spacer(Modifier.height(10.dp))
        }
        library?.let { target ->
            FontLibrary(target, settings, accent, onChange) { library = null }
        }
    }
}

/** The weather picker's words: "Clear" reads as sunny by day and starry by night. */
private fun pickLabel(sky: Sky): String = when (sky) {
    Sky.CLEAR -> "Clear skies"
    Sky.STORM -> "Thunderstorm"
    else -> sky.label
}

/**
 * How notification cards look and move on top of their style, with a card that shows it: its
 * color, how see-through it is, text and icon; how cards come in, move and go; what they react to.
 */
@Composable
private fun CardLookEditor(settings: LauncherSettings, accent: Color, onChange: (LauncherSettings) -> Unit) {
    val look = settings.cardLook
    fun set(next: CardLook) = onChange(settings.copy(cardLook = next))
    CardLookPreview(cardSkinFor(settings.cardSkin, settings.theme), accent, look)
    Spacer(Modifier.height(10.dp))
    BasicText("Card color", style = BodyStyle.themed)
    Spacer(Modifier.height(8.dp))
    Chips {
        CardTint.entries.forEach { t ->
            val dot = when (t) {
                CardTint.OWN -> null
                CardTint.APP -> Brush.sweepGradient(listOf(Color(0xFFFF6F9C), Color(0xFFFFE066), Color(0xFF3DDBB0), Color(0xFF4F8DFF), Color(0xFFFF6F9C)))
                else -> t.argb?.let { SolidColor(Color(it)) }
            }
            Chip(t.label, look.tint == t, accent, dot = dot) { set(look.copy(tint = t)) }
        }
    }
    CardChoice("See-through", CardFill.entries, look.fill, { it.label }, accent) { set(look.copy(fill = it)) }
    CardChoice("Text size", CardText.entries, look.text, { it.label }, accent) { set(look.copy(text = it)) }
    CardChoice("App icon", CardIcon.entries, look.icon, { it.label }, accent) { set(look.copy(icon = it)) }
    CardChoice("Coming in", CardEnter.entries, look.enter, { it.label }, accent) { set(look.copy(enter = it)) }
    CardChoice("While open", CardIdle.entries, look.idle, { it.label }, accent) { set(look.copy(idle = it)) }
    CardChoice("Swiped away", CardExit.entries, look.exit, { it.label }, accent) { set(look.copy(exit = it)) }
    Toggle("Glow", "A soft glow around each card in its color", look.glow, accent) { set(look.copy(glow = it)) }
    Toggle("Lean with the phone", "Cards tilt as you tilt the phone", look.tilt, accent) { set(look.copy(tilt = it)) }
    Toggle("Older ones fade", "Notifications from hours ago step back, so new ones stand out", look.age, accent) { set(look.copy(age = it)) }
    Toggle("New ones shine", "A notification that just came in flashes its color and catches the light", look.shine, accent) { set(look.copy(shine = it)) }
}

/** A labelled row of chips for one card setting. */
@Composable
private fun <T> CardChoice(title: String, options: List<T>, selected: T, label: (T) -> String, accent: Color, onPick: (T) -> Unit) {
    Spacer(Modifier.height(10.dp))
    BasicText(title, style = BodyStyle.themed)
    Spacer(Modifier.height(8.dp))
    Chips {
        options.forEach { o -> Chip(label(o), o == selected, accent) { onPick(o) } }
    }
}

@Composable
internal fun Section(title: String) {
    Spacer(Modifier.height(22.dp))
    BasicText(title, style = SectionStyle.themed)
    Spacer(Modifier.height(10.dp))
}

@Composable
internal fun Chips(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
internal fun Chip(
    label: String,
    selected: Boolean,
    accent: Color,
    swatch: Palette? = null,
    material: ChromeMaterial? = null,
    fontFamily: FontFamily? = null,
    dot: Brush? = null,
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
            if (dot != null) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(dot).border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape))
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
internal fun Toggle(label: String, description: String, checked: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val knob by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "knob",
    )
    Pressable(onClick = { onToggle(!checked) }, burstColor = accent, pressedScale = 0.98f, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(label, style = BodyStyle.themed)
                Spacer(Modifier.height(2.dp))
                BasicText(description, style = HintStyle.themed)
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

/** A buddy standing on a little card with its name, for the species and art pickers. */
@Composable
private fun BuddyCard(label: String, selected: Boolean, accent: Color, onClick: () -> Unit, portrait: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.12f), label = "buddyBorder")
    Pressable(onClick = onClick, burstColor = accent) {
        Column(
            Modifier
                .width(84.dp)
                .clip(shape)
                .background(Color.White.copy(alpha = if (selected) 0.12f else 0.05f))
                .border(if (selected) 1.5.dp else 1.dp, border, shape)
                .padding(top = 6.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            portrait()
            Spacer(Modifier.height(4.dp))
            BasicText(
                label.uppercase(),
                style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.Medium).themed,
                maxLines = 1,
            )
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
                style = TextStyle(color = material.label, fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Medium).themed,
            )
        }
    }
}

/** "12:34" set in a clock face, with its name; living faces get a small LIVE tag. */
/** Opens the font library: every Google font, seasonal shelves and your own files. */
@Composable
private fun LibraryCard(accent: Color, onClick: () -> Unit) {
    Column(
        Modifier
            .size(width = 104.dp, height = 92.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.12f))))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .semantics { contentDescription = "Font library" },
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Glyph(GlyphType.FONT, Color.White, Modifier.size(28.dp))
        BasicText("Font library\n1,950 fonts", style = HintStyle.copy(color = Color.White, fontSize = 11.5.sp, lineHeight = 14.sp).themed)
    }
}

/** The library face the clock wears now. */
@Composable
private fun FaceCard(face: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val context = LocalContext.current
    val family = remember(face) { facePreviewFamily(face, context.filesDir) }
    Column(
        Modifier
            .size(width = 104.dp, height = 92.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (selected) 0.16f else 0.06f))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            "12:45",
            style = TextStyle(color = Color.White, fontSize = 30.sp * clockScale(ClockFont.CLASSIC, face), fontFamily = family),
            maxLines = 1,
        )
        BasicText(Faces.label(face), style = HintStyle.copy(color = Color.White, fontSize = 11.sp).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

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
                BasicText(font.label.uppercase(), style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp, letterSpacing = 0.6.sp).themed)
                if (font.living != null) {
                    Spacer(Modifier.width(4.dp))
                    BasicText(
                        "LIVE",
                        style = TextStyle(color = Color(0xFF111318), fontSize = 7.sp, fontWeight = FontWeight.Black).themed,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(accent).padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/** Shows the code for the current look, copies it, and applies one from the clipboard. */
@Composable
private fun ShareCode(settings: LauncherSettings, accent: Color, onImportText: (String) -> Unit, onShareCard: () -> Unit, onScanPicture: () -> Unit) {
    val context = LocalContext.current
    val code = remember(settings) { SetupCode.encode(settings) }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    BasicText(code, style = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp).themed)
    Spacer(Modifier.height(4.dp))
    BasicText("Send this to a friend; they paste it here, open the link, or scan the card's QR to get your look. They can take all of it or just one part.", style = HintStyle.themed)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SmallButton("Copy code", accent) {
            clipboard?.setPrimaryClip(ClipData.newPlainText("Setup code", code))
            toast("Code copied")
        }
        SmallButton("Paste a code", accent) {
            val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
            if (text != null && com.aether.launcher.data.Social.find(text) != null) onImportText(text) else toast("No Aether code on the clipboard")
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SmallButton("Share a card", accent, onShareCard)
        SmallButton("Scan a picture", accent, onScanPicture)
    }
}

internal fun openSystem(context: android.content.Context, action: String) {
    runCatching { context.startActivity(android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, "Couldn't open that settings page", Toast.LENGTH_SHORT).show() }
}

/** A slider from calm to chaos; drag or tap anywhere along it. */
@Composable
private fun MoodDial(value: Float, accent: Color, onChange: (Float) -> Unit) {
    val time = LocalAnimTime.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(Unit) {
                    detectTapGestures { change(snapMood(it.x / size.width)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { c, _ -> change(snapMood(c.position.x / size.width)) }
                },
        ) {
            val h = 8.dp.toPx()
            val y = size.height / 2f
            val calm = Color(0xFF6FD3FF)
            val chaos = Color(0xFFFF4D8D)
            drawRoundRect(
                Brush.horizontalGradient(listOf(calm, accent, chaos)),
                topLeft = Offset(0f, y - h / 2f),
                size = androidx.compose.ui.geometry.Size(size.width, h),
                cornerRadius = CornerRadius(h / 2f),
                alpha = 0.85f,
            )
            val x = current.coerceIn(0f, 1f) * size.width
            // The knob trembles more the closer it is to chaos.
            val shake = sin(time.value * 40f) * current * current * 2.5.dp.toPx()
            val r = 12.dp.toPx()
            drawCircle(Color.Black.copy(alpha = 0.3f), radius = r + 2.dp.toPx(), center = Offset(x.clampTo(r, size.width - r) + shake, y + 2.dp.toPx()))
            drawCircle(Color.White, radius = r, center = Offset(x.clampTo(r, size.width - r) + shake, y))
            drawCircle(lerp(calm, chaos, current), radius = r * 0.45f, center = Offset(x.clampTo(r, size.width - r) + shake, y))
        }
        Row(Modifier.fillMaxWidth()) {
            BasicText("Calm", style = HintStyle.themed)
            Spacer(Modifier.weight(1f))
            BasicText(
                when {
                    value < 0.2f -> "Zen"
                    value < 0.45f -> "Chill"
                    value < 0.65f -> "Lively"
                    value < 0.85f -> "Hyped"
                    else -> "Chaos"
                },
                style = HintStyle.themed.copy(color = accent, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.weight(1f))
            BasicText("Chaos", style = HintStyle.themed)
        }
    }
}

/** Snaps to the steps a setup code can carry, so a shared look matches exactly. */
private fun snapMood(x: Float): Float = (x.coerceIn(0f, 1f) * SetupCode.MOOD_STEPS).roundSafe() / SetupCode.MOOD_STEPS.toFloat()

private val VipColors = listOf(0xFFFF4D8D, 0xFF5CFFD0, 0xFFFFC21A, 0xFF8C6CFF, 0xFF4DB8FF, 0xFFFF7A00, 0xFFFFFFFF, 0xFF7CFF4D)

/**
 * Contact signatures: type a name as it shows in your messages, then tap its dot to change
 * the color and its effect to change what plays when they text.
 */
@Composable
private fun VipEditor(vips: List<Vip>, accent: Color, onChange: (List<Vip>) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth()) {
        BasicText("VIPs", style = BodyStyle.themed)
        Spacer(Modifier.height(2.dp))
        BasicText("Names as they appear in your message notifications.", style = HintStyle.themed)
        Spacer(Modifier.height(8.dp))
        vips.forEachIndexed { i, vip ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Pressable(onClick = {
                    val next = VipColors[(VipColors.indexOf(vip.color).coerceAtLeast(-1) + 1).mod(VipColors.size)]
                    onChange(vips.toMutableList().also { it[i] = vip.copy(color = next) })
                }, burstColor = Color(vip.color)) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Color(vip.color)).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
                }
                Spacer(Modifier.width(10.dp))
                BasicText(vip.name, style = BodyStyle.themed, modifier = Modifier.weight(1f))
                Chip(vip.fx.label, true, Color(vip.color)) {
                    val next = TouchFx.entries[(vip.fx.ordinal + 1).mod(TouchFx.entries.size)]
                    onChange(vips.toMutableList().also { it[i] = vip.copy(fx = next) })
                }
                Spacer(Modifier.width(6.dp))
                Pressable(onClick = { onChange(vips.filterIndexed { j, _ -> j != i }) }, burstColor = accent) {
                    BasicText("✕", style = BodyStyle.themed.copy(color = Color.White.copy(alpha = 0.6f)), modifier = Modifier.padding(8.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (name.isEmpty()) BasicText("Add a name…", style = BodyStyle.themed.copy(color = Color.White.copy(alpha = 0.4f)))
                BasicTextField(
                    name,
                    { name = it.take(40) },
                    singleLine = true,
                    textStyle = BodyStyle.themed,
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(10.dp))
            SmallButton("Add", accent) {
                val trimmed = name.trim().replace("|", "")
                if (trimmed.isNotEmpty() && vips.none { it.name.equals(trimmed, ignoreCase = true) }) {
                    val color = VipColors[vips.size.mod(VipColors.size)]
                    onChange(vips + Vip(trimmed, color, TouchFx.HEARTS))
                }
                name = ""
            }
        }
    }
}

@Composable
internal fun SmallButton(label: String, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Pressable(onClick = onClick, burstColor = accent, pressedScale = 0.95f) {
        BasicText(
            label,
            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed,
            modifier = Modifier
                .clip(shape)
                .background(accent.copy(alpha = 0.22f))
                .border(1.dp, accent.copy(alpha = 0.7f), shape)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

/** Personality, freedom, the crew and voices: how the buddies live when you aren't poking them. */
@Composable
private fun BuddyLifeSettings(settings: LauncherSettings, accent: Color, onChange: (LauncherSettings) -> Unit) {
    Spacer(Modifier.height(10.dp))
    Toggle(
        "Buddy life",
        "They get bored, sleepy and hungry, pick their own things to do, go on adventures while you're away and grow up",
        settings.buddyLife,
        accent,
    ) { onChange(settings.copy(buddyLife = it)) }
    if (!settings.buddyLife) return
    Spacer(Modifier.height(6.dp))
    BasicText("Personality", style = BodyStyle.themed)
    Spacer(Modifier.height(8.dp))
    Chips {
        Personality.entries.forEach { p ->
            Chip(p.label, settings.personality == p, accent) { onChange(settings.copy(personality = p)) }
        }
    }
    Spacer(Modifier.height(6.dp))
    BasicText("${settings.personality.label}: ${settings.personality.blurb}", style = HintStyle.themed.copy(color = accent))
    Spacer(Modifier.height(14.dp))
    BasicText("Freedom", style = BodyStyle.themed)
    Spacer(Modifier.height(8.dp))
    Chips {
        Freedom.entries.forEach { f ->
            Chip(f.label, settings.freedom == f, accent) { onChange(settings.copy(freedom = f)) }
        }
    }
    Spacer(Modifier.height(6.dp))
    BasicText(settings.freedom.blurb.replaceFirstChar { it.uppercase() }, style = HintStyle.themed)
    Spacer(Modifier.height(14.dp))
    BasicText("Voice", style = BodyStyle.themed)
    Spacer(Modifier.height(8.dp))
    Chips {
        BuddyVoice.entries.forEach { v ->
            Chip(v.label, settings.voice == v, accent) { onChange(settings.copy(voice = v)) }
        }
    }
    Spacer(Modifier.height(4.dp))
    BasicText("Heard only with Sounds on, and never on silent or during quiet hours", style = HintStyle.themed)
    for (slot in 2..3) {
        val current = if (slot == 2) settings.crew2 else settings.crew3
        Spacer(Modifier.height(14.dp))
        BasicText(if (slot == 2) "Second buddy" else "Third buddy", style = BodyStyle.themed)
        Spacer(Modifier.height(2.dp))
        BasicText(
            if (current == null) "Crews play tag, high-five, gossip and nap in a pile" else "${current.label}: ${current.quirk}",
            style = HintStyle.themed,
        )
        Spacer(Modifier.height(8.dp))
        val options = listOf<BuddySpecies?>(null) + BuddySpecies.entries.filter { it != settings.buddySpecies }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options, key = { it?.name ?: "none" }) { sp ->
                BuddyCard(sp?.label ?: "Nobody", current == sp, accent, onClick = {
                    onChange(if (slot == 2) settings.copy(crew2 = sp) else settings.copy(crew3 = sp))
                }) {
                    if (sp == null) Spacer(Modifier.size(56.dp, 64.dp)) else BuddyPortrait(sp, settings.buddyArt)
                }
            }
        }
    }
}
