package com.aether.launcher.ui.home

import com.aether.launcher.ui.theme.themed
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import com.aether.launcher.system.WidgetHost
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.theme.windowSizeDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The widgets you've added, stacked on the first page. */
@Composable
fun HostedWidgets(host: WidgetHost, modifier: Modifier = Modifier) {
    if (host.ids.isEmpty()) return
    val d = LocalDensity.current.density
    val screenW = windowSizeDp().width.value.toInt() - 32
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (id in host.ids) {
            key(id) {
                val info = remember(id) { host.info(id) }
                if (info != null) {
                    val h = ((maxOf(info.minHeight, info.minResizeHeight) / d) + 16f).coerceIn(80f, 240f)
                    AndroidView(
                        factory = { ctx ->
                            host.createView(ctx, id).apply {
                                setPadding(0, 0, 0, 0)
                                if (Build.VERSION.SDK_INT >= 31) {
                                    updateAppWidgetSize(Bundle(), listOf(SizeF(screenW.toFloat(), h)))
                                } else {
                                    @Suppress("DEPRECATION")
                                    updateAppWidgetSize(null, screenW, h.toInt(), screenW, h.toInt())
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(h.dp).clip(RoundedCornerShape(22.dp)),
                    )
                }
            }
        }
    }
}

private val Title = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
private val Group = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
private val Body = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
private val Hint = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)

/** Every widget on the phone, grouped by app. Tap one to add it to the first page. */
@Composable
fun WidgetPicker(open: Boolean, host: WidgetHost, accent: Color, onPick: (AppWidgetProviderInfo) -> Unit, onDismiss: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(if (open) 1f else 0f, if (open) spring(dampingRatio = 0.85f, stiffness = 320f) else spring(dampingRatio = 1f, stiffness = 520f))
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!open && !visible) return
    BackHandler(enabled = open) { onDismiss() }
    val groups by produceState(emptyList<Pair<String, List<AppWidgetProviderInfo>>>(), open) {
        if (open) value = withContext(Dispatchers.IO) {
            host.providers().groupBy { host.appLabel(it) }.toList().sortedBy { it.first.lowercase() }
        }
    }
    val maxHeight = windowSizeDp().height * 0.8f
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
                .background(Brush.verticalGradient(listOf(Color(0xF2232037), Color(0xF7100E20))))
                .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
            Spacer(Modifier.height(14.dp))
            BasicText("Add a widget", style = Title.themed)
            BasicText("It goes on your first page, above the apps. Remove it in Settings.", style = Hint.themed)
            Spacer(Modifier.height(12.dp))
            if (groups.isEmpty()) BasicText("Looking for widgets…", style = Hint.themed)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((app, list) in groups) {
                    item(key = "h-$app") { BasicText(app.uppercase(), style = Group.themed, modifier = Modifier.padding(top = 10.dp)) }
                    items(list, key = { it.provider.flattenToString() }) { info -> PickerRow(host, info, accent) { onPick(info) } }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(host: WidgetHost, info: AppWidgetProviderInfo, accent: Color, onClick: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val preview by produceState<ImageBitmap?>(null, info) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val dpi = resources.displayMetrics.densityDpi
                val dr = info.loadPreviewImage(context, dpi) ?: info.loadIcon(context, dpi)
                val px = with(density) { 64.dp.roundToPx() }
                val w = dr.intrinsicWidth.coerceAtLeast(1)
                val h = dr.intrinsicHeight.coerceAtLeast(1)
                val k = px / maxOf(w, h).toFloat()
                dr.toBitmap((w * k).toInt().coerceAtLeast(1), (h * k).toInt().coerceAtLeast(1)).asImageBitmap()
            }.getOrNull()
        }
    }
    val cellsW = ((info.minWidth / density.density + 30f) / 70f).toInt().coerceIn(1, 5)
    val cellsH = ((info.minHeight / density.density + 30f) / 70f).toInt().coerceIn(1, 5)
    val shape = RoundedCornerShape(16.dp)
    Pressable(onClick = onClick, burstColor = accent, pressedScale = 0.97f) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.1f), shape).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.05f)), contentAlignment = Alignment.Center) {
                preview?.let { Image(it, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(host.label(info), style = Body.themed)
                BasicText("$cellsW × $cellsH", style = Hint.themed)
            }
        }
    }
}
