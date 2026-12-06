package com.aether.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.aether.launcher.ui.os.osStatusBarPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aether.launcher.ui.buddy.buddyPlatform
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.system.NowPlaying
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.stagger
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.Palette
import kotlin.math.abs
import kotlin.math.sin

private const val COLUMNS = 4

@Composable
fun HomeLayer(
    pages: List<List<AppInfo>>,
    dock: List<AppInfo>,
    settings: LauncherSettings,
    palette: State<Palette>,
    pager: HomePager,
    swipeApp: AppInfo?,
    isDefault: Boolean,
    showSwipeHint: Boolean,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect, Int?) -> Unit,
    onSetDefault: () -> Unit,
    onOpenDrawer: () -> Unit,
    onTimeTap: () -> Unit,
    onDateTap: () -> Unit,
    modifier: Modifier = Modifier,
    onDockPositioned: (LayoutCoordinates) -> Unit = {},
    nowPlaying: NowPlaying? = null,
    weather: com.aether.launcher.data.WeatherNow? = null,
    widgets: @Composable () -> Unit = {},
    focusEndsAt: Long = 0L,
    focusMelted: Int = 0,
    onFocusTap: () -> Unit = {},
    onEndFocus: () -> Unit = {},
) {
    val look = LocalIconLook.current
    val material = look.material ?: Materials.LiquidChrome
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .osStatusBarPadding()
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 10.dp),
        ) {
            AnimatedVisibility(
                visible = !isDefault,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                DefaultLauncherChip(accent = palette.value.accent, onClick = onSetDefault)
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                pages.forEachIndexed { index, apps ->
                    key(index) {
                        // Only pages on (or sliding onto) the screen are composed.
                        val near by remember(pager) { derivedStateOf { abs(pager.value - index) < 1.02f } }
                        if (near) {
                            Box(Modifier.fillMaxSize().pageLayer(pager, index, settings.pageFx)) {
                                if (index == 0) {
                                    Column(Modifier.fillMaxSize()) {
                                        ClockWidget(
                                            accent = { palette.value.accent },
                                            font = settings.clockFont,
                                            face = settings.clockFace,
                                            style = settings.clockStyle,
                                            onTimeTap = onTimeTap,
                                            onDateTap = onDateTap,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).buddyPlatform("clock"),
                                            drippingColon = settings.drippingColon,
                                        )
                                        NowPlayingChip(nowPlaying, { palette.value.accent }, Modifier.padding(horizontal = 24.dp))
                                        if (weather != null) {
                                            com.aether.launcher.ui.fx.WeatherChip(weather, palette.value.accent, Modifier.padding(start = 24.dp, top = 6.dp))
                                        }
                                        // Added widgets fill the space between the clock and the apps, scrolling if there are many.
                                        // Only scrollable when they overflow: otherwise this empty sky would swallow the
                                        // swipe up to the drawer and the pull down to notifications.
                                        val widgetScroll = rememberScrollState()
                                        Box(
                                            Modifier.weight(1f).fillMaxWidth()
                                                .verticalScroll(widgetScroll, enabled = widgetScroll.maxValue > 0)
                                                .padding(top = 10.dp),
                                        ) { widgets() }
                                        AppGrid(apps, 0, settings, appear, onLaunch, onLongPress)
                                    }
                                } else {
                                    LayerPage(index, apps, settings, appear, onLaunch, onLongPress)
                                }
                            }
                        }
                    }
                }
            }
            if (pages.size > 1) {
                PageDots(pager, { palette.value.accent }, material, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
            }
            FocusPuddle(focusEndsAt, focusMelted, onFocusTap, onEndFocus, Modifier.padding(top = 6.dp))
            // Room for Drip to sit on the dock without covering the dots or the bottom row.
            Spacer(Modifier.height(if (settings.buddy) 30.dp else 12.dp))
            if (showSwipeHint) SwipeHint(onOpenDrawer)
            Dock(dock, settings, appear, { app, r -> onLaunch(app, r) }, { app, r -> onLongPress(app, r, null) }, onPositioned = onDockPositioned)
        }
        SwipeOpenEdge(pager, swipeApp, look.material, { palette.value.accent })
    }
}

@Composable
private fun LayerPage(
    index: Int,
    apps: List<AppInfo>,
    settings: LauncherSettings,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect, Int?) -> Unit,
) {
    val family = LocalTextFamily.current
    Column(Modifier.fillMaxSize().padding(top = 18.dp)) {
        Row(Modifier.padding(horizontal = 26.dp), verticalAlignment = Alignment.Bottom) {
            BasicText(
                "Layer $index",
                style = TextStyle(color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = family, shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 10f)),
            )
            Spacer(Modifier.width(10.dp))
            BasicText(
                if (apps.size == 1) "1 app" else "${apps.size} apps",
                style = LabelStyle.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f), fontFamily = family),
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        if (apps.isEmpty()) {
            BasicText(
                "Swipe up, long-press any app and tap Pin. It lands on this layer.",
                style = LabelStyle.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), fontFamily = family),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
            )
        } else {
            AppGrid(apps, index, settings, appear, onLaunch, onLongPress)
        }
    }
}

@Composable
private fun AppGrid(
    apps: List<AppInfo>,
    page: Int,
    settings: LauncherSettings,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect, Int?) -> Unit,
) {
    if (apps.isEmpty()) {
        BasicText(
            "Swipe up, long-press an app and tap Pin to put it here",
            style = LabelStyle.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        )
        return
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (page == 0) 16.dp else 14.dp),
    ) {
        apps.chunked(COLUMNS).forEachIndexed { row, rowApps ->
            // Rows on the main page double as ledges buddies can climb onto.
            val ledge = if (page == 0 && rowApps.size >= 2) Modifier.buddyPlatform("row$row") else Modifier
            Row(Modifier.fillMaxWidth().then(ledge)) {
                for (col in 0 until COLUMNS) {
                    val app = rowApps.getOrNull(col)
                    val index = row * COLUMNS + col
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (app != null) key(app.key) {
                            AppIcon(
                                app = app,
                                phase = iconPhase(settings.iconMotion, row, col, index),
                                showLabel = settings.showLabels,
                                appear = { stagger(appear(), index) },
                                onClick = { onLaunch(app, it) },
                                onLongClick = { onLongPress(app, it, page) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Wave: phase falls along the diagonal so a ripple rolls across the grid. Others: scattered. */
fun iconPhase(motion: IconMotion, row: Int, col: Int, index: Int): Float =
    if (motion == IconMotion.WAVE) -(row + col) * 0.55f else index * 3.236f

@Composable
private fun SwipeHint(onClick: () -> Unit) {
    val time = LocalAnimTime.current
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), pressedScale = 0.95f) {
        Column(
            Modifier.graphicsLayer { translationY = -abs(sin(time.value * 2.4f)) * 6.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Glyph(GlyphType.CHEVRON_UP, Color.White.copy(alpha = 0.85f), Modifier.size(18.dp))
            BasicText("Swipe up for apps", style = LabelStyle.copy(color = Color.White.copy(alpha = 0.75f)))
        }
    }
}

@Composable
private fun DefaultLauncherChip(accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Pressable(onClick = onClick, burstColor = accent, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        Row(
            Modifier
                .clip(shape)
                .background(Color.White.copy(alpha = 0.13f))
                .border(1.dp, Brush.horizontalGradient(listOf(accent, Color.White.copy(alpha = 0.2f))), shape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(GlyphType.SPARKLE, accent, Modifier.size(14.dp))
            Spacer(Modifier.width(8.dp))
            BasicText(
                "Make Aether your home screen",
                style = LabelStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
