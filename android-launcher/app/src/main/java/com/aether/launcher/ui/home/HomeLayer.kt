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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMotion
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.stagger
import com.aether.launcher.ui.theme.Palette
import kotlin.math.abs
import kotlin.math.sin

private const val COLUMNS = 4

@Composable
fun HomeLayer(
    favorites: List<AppInfo>,
    dock: List<AppInfo>,
    settings: LauncherSettings,
    palette: State<Palette>,
    isDefault: Boolean,
    showSwipeHint: Boolean,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    onSetDefault: () -> Unit,
    onOpenDrawer: () -> Unit,
    onTimeTap: () -> Unit,
    onDateTap: () -> Unit,
    modifier: Modifier = Modifier,
    onDockPositioned: (LayoutCoordinates) -> Unit = {},
) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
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
        ClockWidget(
            accent = { palette.value.accent },
            onTimeTap = onTimeTap,
            onDateTap = onDateTap,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
        Spacer(Modifier.weight(1f))
        FavoritesGrid(favorites, settings, appear, onLaunch, onLongPress)
        // Room for Drip to sit on the dock without covering the bottom row.
        Spacer(Modifier.height(if (settings.buddy) 32.dp else 18.dp))
        if (showSwipeHint) SwipeHint(onOpenDrawer)
        Dock(dock, settings, appear, onLaunch, onLongPress, onPositioned = onDockPositioned)
    }
}

@Composable
private fun FavoritesGrid(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    appear: () -> Float,
    onLaunch: (AppInfo, Rect) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        apps.chunked(COLUMNS).forEachIndexed { row, rowApps ->
            Row(Modifier.fillMaxWidth()) {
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
                                onLongClick = { onLongPress(app, it) },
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
