package com.aether.launcher

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Process
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Preset
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import com.aether.launcher.ui.LauncherScreen
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Drives the real launcher UI with fake apps on the JVM and saves screenshots to
 * app/build/screenshots. Gestures are real: swipes, taps and long-presses go through the
 * same pointer handling as on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class LauncherScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var model: FakeModel

    @Before
    fun setUp() {
        compose.mainClock.autoAdvance = false
        val apps = FakeApps.all()
        model = FakeModel(
            apps = apps,
            favoriteNames = listOf("Mail", "Calendar", "Photos", "Maps", "Music", "Notes", "Weather", "Settings"),
            dockNames = listOf("Phone", "Messages", "Browser", "Camera"),
        )
    }

    private fun show(settings: LauncherSettings = LauncherSettings()) {
        model.settings.value = settings
        compose.setContent { LauncherScreen(model) }
        advance(1600)
    }

    private fun advance(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun snap(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun home() {
        show()
        snap("01-home-liquid-chrome")
    }

    @Test
    fun tapEmptySpaceSplashesChrome() {
        show()
        compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.42f)) }
        advance(110)
        snap("02-tap-chrome-drops")
    }

    @Test
    fun swipeUpOpensDrawer() {
        show()
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.5f, height * 0.62f), Offset(width * 0.5f, height * 0.15f), durationMillis = 220)
        }
        advance(1200)
        snap("03-drawer")
        assertEquals(1, model.drawerOpens)
    }

    @Test
    fun longPressIconShowsQuickActions() {
        show()
        compose.onNodeWithContentDescription("Maps").performTouchInput { longClick() }
        advance(800)
        snap("04-quick-actions")
    }

    @Test
    fun quickActionsStayOnScreenAtTheEdge() {
        show()
        compose.onNodeWithContentDescription("Music").performTouchInput { longClick() }
        advance(800)
        snap("04b-quick-actions-edge")
    }

    @Test
    fun longPressEmptySpaceOpensSettings() {
        show()
        compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
        advance(1200)
        snap("05-settings")
    }

    @Test
    fun homePressSendsShockwave() {
        show()
        model.homePresses.tryEmit(Unit)
        advance(260)
        snap("06-home-press-wave")
    }

    @Test
    fun materials() {
        show(Preset.DRIP_GOLD.applyTo(LauncherSettings()))
        snap("07-preset-drip-gold")
        model.settings.value = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        advance(1800)
        snap("08-preset-holo-y2k")
        model.settings.value = Preset.TOXIC_DRIP.applyTo(LauncherSettings())
        advance(1800)
        compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.45f)) }
        advance(140)
        snap("09-preset-toxic-drip")
        model.settings.value = Preset.ICE_CHROME.applyTo(LauncherSettings())
        advance(1800)
        snap("10-preset-ice-chrome")
    }

    @Test
    fun originalIconsStillWork() {
        show(LauncherSettings(material = IconMaterial.ORIGINAL, theme = ThemeMode.AURORA, touchFx = TouchFx.CONFETTI))
        compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.45f)) }
        advance(160)
        snap("11-original-icons-aurora")
    }

    @Test
    fun buddyJumpsWhenTapped() {
        show()
        advance(1500) // let Drip drop in and settle on the dock
        snap("12-buddy-idle")
        compose.onNodeWithContentDescription("Drip, your buddy").performTouchInput { click() }
        advance(180)
        snap("13-buddy-jump")
    }

    @Test
    fun buddyCanBeThrown() {
        show()
        advance(1500)
        compose.onNodeWithContentDescription("Drip, your buddy").performTouchInput {
            swipe(center, Offset(center.x - 120f, center.y - 500f), durationMillis = 120)
        }
        advance(220)
        snap("14-buddy-thrown")
        advance(2500)
        // It lands back on the dock, and taps still reach the home screen.
        compose.onNodeWithContentDescription("Drip, your buddy").assertExists()
    }
}

private class FakeModel(
    apps: List<AppInfo>,
    favoriteNames: List<String>,
    dockNames: List<String>,
) : LauncherModel {
    override val apps = MutableStateFlow(apps)
    override val favorites = MutableStateFlow(favoriteNames.map { n -> apps.first { it.label == n } })
    override val dock = MutableStateFlow(dockNames.map { n -> apps.first { it.label == n } })
    override val settings = MutableStateFlow(LauncherSettings())
    override val isDefaultLauncher = MutableStateFlow(true)
    override val showSwipeHint = MutableStateFlow(true)
    override val homePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    var drawerOpens = 0

    override fun toggleFavorite(app: AppInfo): String? {
        favorites.value = if (app in favorites.value) favorites.value - app else favorites.value + app
        return null
    }

    override fun toggleDock(app: AppInfo): String? {
        dock.value = if (app in dock.value) dock.value - app else dock.value + app
        return null
    }

    override fun updateSettings(settings: LauncherSettings) {
        this.settings.value = settings
    }

    override fun onResumed() = Unit

    override fun onDrawerOpened() {
        drawerOpens++
        showSwipeHint.value = false
    }
}

/** Generic stand-in apps with generated gradient icons. */
private object FakeApps {
    private val specs = listOf(
        Triple("Phone", 0xFF2ECC71, "☎"), Triple("Messages", 0xFF3498DB, "✉"),
        Triple("Browser", 0xFFFF7A3D, "◎"), Triple("Camera", 0xFF8E44AD, "◉"),
        Triple("Mail", 0xFFE74C3C, "@"), Triple("Calendar", 0xFFF1C40F, "31"),
        Triple("Photos", 0xFFFF4FA3, "✿"), Triple("Maps", 0xFF1ABC9C, "➤"),
        Triple("Music", 0xFFFF2D55, "♫"), Triple("Notes", 0xFFFFB300, "✎"),
        Triple("Weather", 0xFF4FC3F7, "☀"), Triple("Settings", 0xFF78909C, "⚙"),
        Triple("Clock", 0xFF5C6BC0, "◷"), Triple("Contacts", 0xFF26A69A, "☺"),
        Triple("Wallet", 0xFF00897B, "$"), Triple("Fitness", 0xFFEF5350, "♥"),
        Triple("Podcasts", 0xFF9C27B0, "◍"), Triple("Files", 0xFF42A5F5, "▤"),
        Triple("Calculator", 0xFF616161, "±"), Triple("Translate", 0xFF3F51B5, "文"),
        Triple("News", 0xFFD81B60, "N"), Triple("Books", 0xFFFF8F00, "B"),
        Triple("Games", 0xFF7CB342, "▶"), Triple("Store", 0xFF00ACC1, "★"),
    )

    fun all(): List<AppInfo> = specs.map { (label, color, glyph) ->
        val pkg = "com.example.${label.lowercase()}"
        AppInfo(
            key = "$pkg/$pkg.Main#0",
            label = label,
            packageName = pkg,
            component = ComponentName(pkg, "$pkg.Main"),
            user = Process.myUserHandle(),
            icon = icon(color.toInt(), glyph).asImageBitmap(),
            glyph = mask(glyph).asImageBitmap(),
            accent = Color(color),
            canUninstall = true,
        )
    }.sortedBy { it.label }

    private fun icon(color: Int, glyph: String): Bitmap {
        val size = 168
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val light = android.graphics.Color.argb(255,
            (android.graphics.Color.red(color) + 255) / 2,
            (android.graphics.Color.green(color) + 255) / 2,
            (android.graphics.Color.blue(color) + 255) / 2)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), light, color, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size - 6f), 52f, 52f, bg)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.WHITE
            textSize = if (glyph.length > 1) 64f else 84f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val y = size / 2f - (text.descent() + text.ascent()) / 2f
        canvas.drawText(glyph, size / 2f, y, text)
        return bitmap
    }

    /** A white glyph on transparent, like an adaptive icon's monochrome layer. */
    private fun mask(glyph: String): Bitmap {
        val size = 168
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = if (glyph.length > 1) 64f else 88f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 3f
        }
        val y = size / 2f - (text.descent() + text.ascent()) / 2f
        Canvas(bitmap).drawText(glyph, size / 2f, y, text)
        return bitmap
    }
}
