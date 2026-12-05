package com.aether.launcher.ui.overlay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.ui.components.ChromeTile
import com.aether.launcher.ui.components.drawMaterialSwatch
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.materialFor

/**
 * Gives one app its own material: the long-press menu's Style. A live preview of the icon
 * sits on top, every material below it, and "Match the rest" clears the override.
 */
@Composable
fun AppStylePicker(
    app: AppInfo?,
    current: IconMaterial?,
    onPick: (AppInfo, IconMaterial?) -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep the last app around while the card slides away.
    var shown by remember { mutableStateOf<AppInfo?>(null) }
    if (app != null) shown = app
    var preview by remember(app) { mutableStateOf(current) }
    val visible = app != null
    if (visible) BackHandler(onBack = onDismiss)
    val family = LocalTextFamily.current
    val text = TextStyle(color = Color.White, fontSize = 13.sp, fontFamily = family)

    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
    }
    AnimatedVisibility(
        visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = Modifier.fillMaxSize(),
    ) {
        val target = shown ?: return@AnimatedVisibility
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xF0101116))
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val material = preview?.let { materialFor(it) } ?: LocalIconLook.current.material ?: Materials.LiquidChrome
                ChromeTile(target, material, phase = 0f, modifier = Modifier.size(76.dp))
                Spacer(Modifier.height(10.dp))
                BasicText("Style for ${target.label}", style = text.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StyleChip("Match the rest", preview == null, null, text) { preview = null }
                    IconMaterial.entries.forEach { m ->
                        StyleChip(m.label, preview == m, m, text) { preview = m }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    BasicText(
                        "Cancel",
                        style = text.copy(color = Color(0xFFB8BEC7)),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onDismiss).padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        "Apply",
                        style = text.copy(color = Color.Black, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE8ECF2))
                            .clickable { onPick(target, preview) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleChip(label: String, selected: Boolean, material: IconMaterial?, text: TextStyle, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color(0x33FFFFFF) else Color(0x14FFFFFF))
            .border(1.dp, if (selected) Color.White else Color(0x22FFFFFF), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val m = material?.let { materialFor(it) }
        if (m != null) {
            Canvas(Modifier.size(14.dp)) { drawMaterialSwatch(m) }
            Spacer(Modifier.width(6.dp))
        }
        BasicText(label, style = text)
    }
}
