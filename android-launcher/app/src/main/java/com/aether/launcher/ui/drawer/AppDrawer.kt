package com.aether.launcher.ui.drawer

import com.aether.launcher.ui.theme.themed
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aether.launcher.data.DrawerLayout
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.Materials
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.components.AppIcon
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.components.LabelStyle
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.home.iconPhase
import com.aether.launcher.ui.theme.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val COLUMNS = 4

/** Drawer openness, 0 (closed) .. 1 (open), shared by the home swipe and the drawer itself. */
@Stable
class DrawerController(private val scope: CoroutineScope) {
    private val anim = Animatable(0f)
    val value: Float get() = anim.value

    /** Where the drawer is heading. Stays put during a drag, so gestures are not cut off. */
    var isOpen by mutableStateOf(false)
        private set

    /** Finger travel, in px, that maps to a full open. */
    var rangePx = 1600f

    /** [deltaPx] is a vertical finger delta; negative (upward) opens. */
    fun dragBy(deltaPx: Float) {
        scope.launch { anim.snapTo((anim.value - deltaPx / rangePx).coerceIn(0f, 1f)) }
    }

    /** Queued behind the drag's last steps, so it decides from where the finger let go. */
    fun settle(velocityPx: Float) {
        scope.launch {
            val open = when {
                velocityPx < -1000f -> true
                velocityPx > 1000f -> false
                isOpen -> anim.value > 0.7f
                else -> anim.value > 0.25f
            }
            animateTo(open, -velocityPx / rangePx)
        }
    }

    fun open() = animateTo(true, 0f)
    fun close() = animateTo(false, 0f)

    fun snapClosed() {
        isOpen = false
        scope.launch { anim.snapTo(0f) }
    }

    private fun animateTo(open: Boolean, velocity: Float) {
        isOpen = open
        scope.launch {
            anim.animateTo(
                if (open) 1f else 0f,
                spring(dampingRatio = if (open) 0.78f else 1f, stiffness = 320f),
                initialVelocity = velocity,
            )
        }
    }
}

/**
 * Full app list over a blurred home screen. Rows fly in with a stagger as it opens; search
 * filters with animated reflow; pulling down at the top of the list closes it.
 */
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    drawer: DrawerController,
    settings: LauncherSettings,
    palette: State<Palette>,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
    onOpenSettings: () -> Unit,
    onLayoutChange: (DrawerLayout) -> Unit = {},
) {
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val results = remember(apps, query) { filterApps(apps, query) }
    val grid = rememberLazyGridState()
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val nested = remember(drawer) { DrawerNestedScroll(drawer) }
    val headerDrag = rememberDraggableState { drawer.dragBy(it) }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val carousel = remember { CarouselState(scope) }
    val layout = settings.drawerLayout
    val material = LocalIconLook.current.material ?: Materials.LiquidChrome
    val showRail = query.isEmpty() && results.size > 12
    LaunchedEffect(query, layout) { if (query.isNotEmpty()) carousel.scrollTo(0) }

    BackHandler(enabled = drawer.isOpen) {
        if (query.isNotEmpty()) search.clearText() else drawer.close()
    }
    LaunchedEffect(drawer.isOpen) {
        if (!drawer.isOpen) {
            focus.clearFocus()
            keyboard?.hide()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = drawer.value
                translationY = (1f - p.coerceIn(0f, 1f)) * size.height * 0.22f
                alpha = (p * 1.6f).coerceIn(0f, 1f)
            }
            .drawBehind {
                val pal = palette.value
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            lerp(Color.Black, pal.skyTop, 0.5f).copy(alpha = 0.8f),
                            lerp(Color.Black, pal.skyBottom, 0.35f).copy(alpha = 0.9f),
                        ),
                    ),
                )
            }
            // Claim touches so they never fall through to the home screen underneath.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false) } },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .draggable(headerDrag, Orientation.Vertical, onDragStopped = { drawer.settle(it) })
                    .padding(top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
                Spacer(Modifier.height(14.dp))
                SearchBar(
                    state = search,
                    onGo = { results.firstOrNull()?.let { onLaunch(it, null) } },
                    onSettings = onOpenSettings,
                    onLayout = { onLayoutChange(DrawerLayout.entries[(layout.ordinal + 1) % DrawerLayout.entries.size]) },
                    accent = palette.value.accent,
                )
            }
            if (results.isEmpty()) {
                BasicText(
                    "No apps match “$query”",
                    style = LabelStyle.themed.copy(fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                )
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when (layout) {
                    DrawerLayout.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(COLUMNS),
                            state = grid,
                            modifier = Modifier.fillMaxSize().nestedScroll(nested),
                            contentPadding = PaddingValues(start = 8.dp, end = if (showRail) 30.dp else 8.dp, top = 14.dp, bottom = bottomInset + 24.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            itemsIndexed(results, key = { _, app -> app.key }) { index, app ->
                                Box(Modifier.animateItem(), contentAlignment = Alignment.TopCenter) {
                                    AppIcon(
                                        app = app,
                                        phase = iconPhase(settings.iconMotion, index / COLUMNS, index % COLUMNS, index),
                                        showLabel = true,
                                        appear = { rowAppear(drawer.value, index, grid) },
                                        onClick = { onLaunch(app, it) },
                                        onLongClick = { onLongPress(app, it) },
                                    )
                                }
                            }
                        }
                    }
                    DrawerLayout.COVER_FLOW -> CoverFlow(
                        apps = results,
                        state = carousel,
                        appear = { drawer.value },
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                        onPull = { drawer.dragBy(it) },
                        onPullEnd = { drawer.settle(it) },
                        modifier = Modifier.padding(end = if (showRail) 22.dp else 0.dp, bottom = bottomInset),
                    )
                    DrawerLayout.LIST -> DrawerList(
                        apps = results,
                        state = list,
                        nested = nested,
                        appear = { drawer.value },
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                        contentPadding = PaddingValues(end = if (showRail) 26.dp else 0.dp, top = 8.dp, bottom = bottomInset + 24.dp),
                    )
                    DrawerLayout.ORBIT -> OrbitDrawer(
                        apps = results,
                        state = carousel,
                        appear = { drawer.value },
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                        onPull = { drawer.dragBy(it) },
                        onPullEnd = { drawer.settle(it) },
                        accent = palette.value.accent,
                        modifier = Modifier.padding(end = if (showRail) 22.dp else 0.dp, bottom = bottomInset),
                    )
                    DrawerLayout.WHEEL -> JukeboxWheel(
                        apps = results,
                        state = carousel,
                        appear = { drawer.value },
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                        onPull = { drawer.dragBy(it) },
                        onPullEnd = { drawer.settle(it) },
                        modifier = Modifier.padding(end = if (showRail) 22.dp else 0.dp, bottom = bottomInset),
                    )
                }
                if (showRail) {
                    AlphabetRail(
                        apps = results,
                        material = material,
                        accent = palette.value.accent,
                        onLetter = { letter ->
                            indexForLetter(results, letter)?.let { i ->
                                when (layout) {
                                    DrawerLayout.GRID -> scope.launch { grid.scrollToItem(i) }
                                    DrawerLayout.LIST -> scope.launch { list.scrollToItem(i) }
                                    else -> carousel.scrollTo(i)
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(top = 6.dp, bottom = bottomInset + 16.dp, end = 2.dp),
                    )
                }
            }
        }
    }
}

/** Visible rows rise in one after another while the drawer opens. */
private fun rowAppear(progress: Float, index: Int, grid: LazyGridState): Float {
    val row = ((index - grid.firstVisibleItemIndex) / COLUMNS).coerceIn(0, 5)
    return ((progress - row * 0.06f) / 0.7f).coerceIn(0f, 1f)
}

private fun filterApps(apps: List<AppInfo>, query: String): List<AppInfo> {
    val q = query.trim()
    if (q.isEmpty()) return apps
    return apps
        .filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
        .sortedBy { if (it.label.startsWith(q, ignoreCase = true)) 0 else 1 }
}

@Composable
private fun SearchBar(
    state: TextFieldState,
    onGo: () -> Unit,
    onSettings: () -> Unit,
    onLayout: () -> Unit,
    accent: Color,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .height(48.dp)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(GlyphType.SEARCH, Color.White.copy(alpha = 0.75f), Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.text.isEmpty()) {
                    BasicText("Search apps", style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 16.sp).themed)
                }
                BasicTextField(
                    state = state,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp).themed,
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    onKeyboardAction = { onGo() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.text.isNotEmpty()) {
                Pressable(onClick = { state.clearText() }) {
                    Glyph(GlyphType.CLOSE, Color.White.copy(alpha = 0.8f), Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Pressable(onClick = onLayout, burstColor = accent) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).semantics { contentDescription = "Change layout" },
                contentAlignment = Alignment.Center,
            ) {
                Glyph(GlyphType.LAYOUT, Color.White, Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Pressable(onClick = onSettings, burstColor = accent) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(GlyphType.GEAR, Color.White, Modifier.size(20.dp))
            }
        }
    }
}

/**
 * Lets the list and the drawer share one gesture: pulling down past the top of the list
 * drags the drawer closed, and pushing back up re-opens it before the list scrolls.
 */
private class DrawerNestedScroll(private val drawer: DrawerController) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y < 0f && drawer.value < 0.999f && drawer.value > 0f) {
            drawer.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            drawer.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (drawer.value < 0.999f) {
            drawer.settle(available.y)
            return available
        }
        return Velocity.Zero
    }
}
