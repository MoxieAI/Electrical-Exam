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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppKind
import com.aether.launcher.data.Activity
import com.aether.launcher.data.Adventure
import com.aether.launcher.data.BuddyArt
import com.aether.launcher.data.BuddyJournal
import com.aether.launcher.data.Fit
import com.aether.launcher.data.Needs
import com.aether.launcher.data.Personality
import com.aether.launcher.ui.buddy.BuddyHouse
import com.aether.launcher.ui.buddy.previewLife
import com.aether.launcher.data.BuddySpecies
import com.aether.launcher.data.ClickPack
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.ClockStyle
import com.aether.launcher.data.DockStyle
import com.aether.launcher.data.DrawerLayout
import com.aether.launcher.data.IconFx
import com.aether.launcher.data.IconLabel
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.IconShape
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.TrailFx
import com.aether.launcher.data.Preset
import com.aether.launcher.data.keysFor
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.TouchFx
import com.aether.launcher.data.Vip
import com.aether.launcher.system.Dictionary
import com.aether.launcher.system.Keyword
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.system.NotificationReaction
import com.aether.launcher.system.NowPlaying
import com.aether.launcher.system.PhoneEvent
import com.aether.launcher.system.PhoneEventKind
import com.aether.launcher.ui.AetherLook
import com.aether.launcher.ui.LauncherScreen
import com.aether.launcher.ui.buddy.BuddyPortrait
import com.aether.launcher.ui.home.ClockWidget
import com.aether.launcher.ui.home.Dock
import com.aether.launcher.ui.home.NowPlayingChip
import com.aether.launcher.ui.keyboard.ChromeKeyboard
import com.aether.launcher.ui.keyboard.Caps
import com.aether.launcher.ui.overlay.KeyboardStudioPage
import com.aether.launcher.ui.overlay.CardBurst
import com.aether.launcher.ui.overlay.CardLookPreview
import com.aether.launcher.ui.overlay.drawBurst
import com.aether.launcher.ui.overlay.drawSkin
import com.aether.launcher.ui.keyboard.FieldKind
import com.aether.launcher.ui.keyboard.GlideTyping
import com.aether.launcher.ui.keyboard.KeyboardState
import com.aether.launcher.ui.keyboard.LetterStyle
import com.aether.launcher.ui.keyboard.Lexicon
import com.aether.launcher.ui.keyboard.PracticeField
import com.aether.launcher.ui.keyboard.Speller
import com.aether.launcher.ui.keyboard.Typing
import com.aether.launcher.ui.nightstand.NightstandScreen
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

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
        // The buddies' free will rolls the same dice every run, so each picture comes out the same.
        com.aether.launcher.ui.buddy.Dice.reset(seed = 42L)
        compose.mainClock.autoAdvance = false
        // The boot animation has its own test; everywhere else, start on the home screen.
        com.aether.launcher.ui.os.BootState.played = true
        val apps = FakeApps.all()
        model = FakeModel(
            apps = apps,
            pageNames = listOf(
                listOf("Mail", "Calendar", "Photos", "Maps", "Music", "Notes", "Weather", "Settings"),
                listOf("Podcasts", "Games", "Books", "News", "Translate", "Store", "Clock"),
                listOf("Wallet", "Fitness", "Files", "Calculator", "Contacts"),
                emptyList(),
            ),
            dockNames = listOf("Phone", "Messages", "Browser", "Camera"),
        )
    }

    @After
    fun tearDown() {
        com.aether.launcher.ui.buddy.Dice.reset()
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
        compose.onNodeWithContentDescription("Drip, your buddy", substring = true).performTouchInput { click() }
        advance(180)
        snap("13-buddy-jump")
    }

    @Test
    fun buddyCanBeThrown() {
        show()
        advance(1500)
        compose.onNodeWithContentDescription("Drip, your buddy", substring = true).performTouchInput {
            swipe(center, Offset(center.x - 120f, center.y - 500f), durationMillis = 120)
        }
        advance(220)
        snap("14-buddy-thrown")
        advance(2500)
        // It lands back on the dock, and taps still reach the home screen.
        compose.onNodeWithContentDescription("Drip, your buddy", substring = true).assertExists()
    }

    @Test
    fun swipeRightGoesThroughTheLayers() {
        show()
        compose.onRoot().performTouchInput {
            down(Offset(width * 0.15f, height * 0.45f))
            moveBy(Offset(width * 0.22f, 0f), delayMillis = 30)
            moveBy(Offset(width * 0.22f, 0f), delayMillis = 30)
        }
        advance(48)
        snap("15-layers-mid-swipe")
        compose.onRoot().performTouchInput {
            moveBy(Offset(width * 0.2f, 0f), delayMillis = 30)
            up()
        }
        advance(1200)
        snap("16-layer-1")
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.15f, height * 0.45f), Offset(width * 0.85f, height * 0.45f), durationMillis = 200)
        }
        advance(1200)
        snap("17-layer-2")
        // Home goes back to the main page.
        model.homePresses.tryEmit(Unit)
        advance(1200)
        compose.onNodeWithContentDescription("Maps").assertExists()
    }

    @Test
    fun swipeLeftOpensTheSwipeApp() {
        model.swipeApp.value = model.apps.value.first { it.label == "Camera" }
        show()
        compose.onRoot().performTouchInput {
            down(Offset(width * 0.85f, height * 0.45f))
            moveBy(Offset(-width * 0.25f, 0f), delayMillis = 30)
            moveBy(Offset(-width * 0.25f, 0f), delayMillis = 30)
            moveBy(Offset(-width * 0.2f, 0f), delayMillis = 30)
        }
        advance(64)
        snap("18-swipe-to-open")
        compose.onRoot().performTouchInput { up() }
        advance(90)
        snap("18b-swipe-released")
        advance(600)
        // The page springs back home after opening the app.
        compose.onAllNodesWithContentDescription("Maps")[0].assertIsDisplayed()
    }

    private fun openDrawer() {
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.5f, height * 0.62f), Offset(width * 0.5f, height * 0.15f), durationMillis = 220)
        }
        advance(1400)
    }

    @Test
    fun coverFlowDrawer() {
        show(LauncherSettings(drawerLayout = DrawerLayout.COVER_FLOW))
        openDrawer()
        snap("19-cover-flow")
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.7f, height * 0.4f), Offset(width * 0.25f, height * 0.4f), durationMillis = 300)
        }
        advance(1500)
        snap("20-cover-flow-scrolled")
    }

    @Test
    fun jukeboxWheelDrawer() {
        show(Preset.MOLTEN.applyTo(LauncherSettings()).copy(drawerLayout = DrawerLayout.WHEEL))
        openDrawer()
        snap("21-jukebox-wheel")
    }

    @Test
    fun alphabetRailJumps() {
        show()
        openDrawer()
        compose.onNodeWithContentDescription("Jump to letter").performTouchInput {
            down(Offset(width / 2f, height * (16.5f / 27f)))
            moveBy(Offset(0f, 2f), delayMillis = 30)
        }
        advance(300)
        snap("22-alphabet-rail")
        compose.onNodeWithContentDescription("Jump to letter").performTouchInput { up() }
        advance(300)
        // Home and the drawer both show Photos now.
        compose.onAllNodesWithContentDescription("Photos").assertCountEquals(2)
    }

    @Test
    fun morePresets() {
        show(Preset.BUBBLEGUM.applyTo(LauncherSettings()))
        snap("23-preset-bubblegum")
        model.settings.value = Preset.MOLTEN.applyTo(LauncherSettings())
        advance(1800)
        snap("24-preset-molten")
        model.settings.value = Preset.ROSE_GOLD.applyTo(LauncherSettings())
        advance(1800)
        snap("25-preset-rose-gold")
        model.settings.value = Preset.VOLT.applyTo(LauncherSettings())
        advance(1800)
        snap("26-preset-volt")
    }

    @Test
    fun notificationWeather() {
        show()
        model.notifications.value = mapOf(
            "com.example.mail" to 4, "com.example.messages" to 12, "com.example.calendar" to 1,
            "com.example.photos" to 2, "com.example.phone" to 3,
        )
        advance(3200)
        snap("27-notification-storm")
        assertEquals(22, model.notifications.value.values.sum())
    }

    @Test
    fun livingIcons() {
        show(LauncherSettings(livingIcons = true))
        snap("28-living-icons")
    }

    @Test
    fun fastTapsBuildACombo() {
        show()
        repeat(10) {
            compose.onRoot().performTouchInput { click(Offset(width * (0.3f + 0.04f * it), height * 0.42f)) }
            advance(90)
        }
        advance(120)
        snap("29-combo-fever")
    }

    @Test
    fun settingsShowFonts() {
        show()
        compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
        advance(1200)
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.45f), durationMillis = 300)
        }
        advance(1200)
        snap("30-settings-fonts")
    }

    @Test
    fun newPresets() {
        val shots = listOf(
            Preset.GALAXY_BRAIN to "31-preset-galaxy-brain",
            Preset.RGB_GAMER to "32-preset-rgb-gamer",
            Preset.LASER_SHOW to "33-preset-laser-show",
            Preset.ANGEL to "34-preset-angel",
            Preset.LAVA_LAMP to "35-preset-lava-lamp",
            Preset.CYBER_PLASMA to "36-preset-cyber-plasma",
        )
        show(shots.first().first.applyTo(LauncherSettings()))
        shots.forEachIndexed { i, (preset, name) ->
            if (i > 0) {
                model.settings.value = preset.applyTo(LauncherSettings())
                advance(1800)
            }
            snap(name)
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun clockStyles() {
        val settings = LauncherSettings(clockFont = ClockFont.CLASSIC)
        compose.setContent {
            AetherLook(settings) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF1B1F3A), Color(0xFF07080F))))
                        .padding(vertical = 12.dp),
                ) {
                    NowPlayingChip(NowPlaying("Mercury Hearts", "The Drips", Color(0xFFFF4D8D), true), { Color.White }, Modifier.padding(horizontal = 24.dp))
                    listOf(
                        ClockStyle.SPLIT_FLAP, ClockStyle.RAINBOW, ClockStyle.GLITCH, ClockStyle.EXTRUDE,
                        ClockStyle.FIRE, ClockStyle.ICE, ClockStyle.TYPEWRITER,
                    ).forEach { style ->
                        BasicText(style.label.uppercase(), style = TextStyle(color = Color.White.copy(alpha = 0.6f)), modifier = Modifier.padding(start = 24.dp, top = 8.dp))
                        ClockWidget({ Color(0xFF5CFFD0) }, settings.clockFont, style, {}, {}, Modifier.padding(horizontal = 24.dp), drippingColon = style == ClockStyle.ICE)
                    }
                }
            }
        }
        advance(1700)
        snap("37-clock-styles")
    }

    @Test
    @Config(qualifiers = "w411dp-h1000dp-xhdpi")
    fun dockStyles() {
        val dockApps = listOf("Phone", "Messages", "Browser", "Camera").map { n -> FakeApps.all().first { it.label == n } }
        compose.setContent {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF2B3A67), Color(0xFF0B0E1C)))),
            ) {
                DockStyle.entries.forEach { style ->
                    val settings = Preset.DRIP_GOLD.applyTo(LauncherSettings()).copy(dockStyle = style, buddy = false)
                    AetherLook(settings) {
                        BasicText(style.label.uppercase(), style = TextStyle(color = Color.White.copy(alpha = 0.6f)), modifier = Modifier.padding(start = 24.dp, top = 22.dp, bottom = 6.dp))
                        Dock(dockApps, settings, { 1f }, { _, _ -> }, { _, _ -> })
                    }
                }
            }
        }
        advance(1800)
        snap("38-dock-styles")
    }

    @Test
    fun iconStudio() {
        show(
            LauncherSettings(
                material = IconMaterial.PLASMA, iconShape = IconShape.HEXAGON, labelStyle = IconLabel.NEON,
                iconFx = setOf(IconFx.HALO, IconFx.LIGHTNING, IconFx.STARDUST, IconFx.SATURN),
                theme = ThemeMode.GALAXY, dockStyle = DockStyle.CHROME_PILL,
            ),
        )
        snap("39-icon-studio-hex-halo-lightning")
        model.settings.value = LauncherSettings(
            material = IconMaterial.ORIGINAL, iconShape = IconShape.CIRCLE, labelStyle = IconLabel.RAINBOW,
            iconFx = setOf(IconFx.RGB_RIM, IconFx.GLITTER, IconFx.CROWN), theme = ThemeMode.RGB,
        )
        advance(1800)
        snap("40-original-icons-rgb-crown")
    }

    @Test
    @Config(qualifiers = "w411dp-h1560dp-xhdpi")
    fun buddies() {
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF2A2F45), Color(0xFF0C0D14))))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                ) {
                    BasicText("ALL ${BuddySpecies.entries.size} BUDDIES", style = TextStyle(color = Color.White.copy(alpha = 0.6f)))
                    PortraitGrid(BuddySpecies.entries.map { Triple(it.label, it, BuddyArt.CHROME) }, small = true)
                }
            }
        }
        advance(900)
        snap("41-buddies")
    }

    @Test
    @Config(qualifiers = "w411dp-h1060dp-xhdpi")
    fun buddyArtStyles() {
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF2A2F45), Color(0xFF0C0D14))))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                ) {
                    BasicText("${BuddyArt.entries.size} ART STYLES", style = TextStyle(color = Color.White.copy(alpha = 0.6f)))
                    PortraitGrid(
                        BuddyArt.entries.mapIndexed { i, art ->
                            val who = listOf(BuddySpecies.DRIP, BuddySpecies.KIT, BuddySpecies.TOASTY, BuddySpecies.AXO, BuddySpecies.HONK, BuddySpecies.JACK, BuddySpecies.LAVA)[i % 7]
                            Triple(art.label, who, art)
                        },
                        small = true,
                    )
                }
            }
        }
        advance(900)
        snap("42-buddy-art")
    }

    @Test
    @Config(qualifiers = "w411dp-h1180dp-xhdpi")
    fun buddyActivities() {
        val cast = listOf(BuddySpecies.DRIP, BuddySpecies.KIT, BuddySpecies.TOASTY, BuddySpecies.AXO, BuddySpecies.CAPY, BuddySpecies.NIGHT_BUNNY, BuddySpecies.HONK)
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF2A2F45), Color(0xFF0C0D14))))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                ) {
                    BasicText("${Activity.entries.size} THINGS TO DO", style = TextStyle(color = Color.White.copy(alpha = 0.6f)))
                    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Activity.entries.forEachIndexed { i, a ->
                            Column(Modifier.width(65.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(64.dp, 74.dp), contentAlignment = Alignment.BottomCenter) {
                                    Box(Modifier.graphicsLayer { scaleX = 0.92f; scaleY = 0.92f; transformOrigin = TransformOrigin(0.5f, 1f) }) {
                                        BuddyPortrait(cast[i % cast.size], BuddyArt.CHROME, activity = a)
                                    }
                                }
                                BasicText(a.label, style = TextStyle(color = Color.White, fontSize = 8.sp), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        advance(2600)
        snap("43-buddy-activities")
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun buddyHouse() {
        val now = System.currentTimeMillis()
        val journal = BuddyJournal(
            needs = Needs(energy = 0.7f, fun_ = 0.25f, social = 0.55f, curiosity = 0.8f, tidy = 0.4f, snack = 0.9f),
            xp = 640, beads = 47, streak = 6, bestStreak = 11,
            owned = setOf(Fit.SHADES, Fit.BEANIE, Fit.CROWN), worn = Fit.CROWN,
            log = listOf(
                Adventure(now - 3_600_000L, "the Wi-Fi router", "made a new friend", "a tiny key"),
                Adventure(now - 90_000_000L, "a ramen stand", "learned a dance", "12 chrome beads", beads = 12),
            ),
            memory = listOf(now - 600_000L to "You opened Music", now - 7_200_000L to "Day 6 in a row together", now - 9_000_000L to "Got a tiny crown"),
            cards = mapOf(BuddySpecies.DRIP to now, BuddySpecies.KIT to now, BuddySpecies.AXO to now, BuddySpecies.TOASTY to now, BuddySpecies.LAVA to now),
            trinkets = listOf("a tiny key", "a pressed flower", "a lucky penny"),
        )
        val life = previewLife(journal)
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A2F45), Color(0xFF0C0D14))))) {
                    BuddyHouse(
                        open = true, life = life, species = BuddySpecies.DRIP, art = BuddyArt.CHROME, personality = Personality.HYPE_MAN,
                        accent = Color(0xFF5CFFD0), habitLabel = "Music", onDismiss = {}, onToast = {},
                    )
                }
            }
        }
        advance(1500)
        snap("44-buddy-house")
    }

    @Composable
    private fun PortraitGrid(items: List<Triple<String, BuddySpecies, BuddyArt>>, small: Boolean = false) {
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(if (small) 2.dp else 4.dp), verticalArrangement = Arrangement.spacedBy(if (small) 2.dp else 6.dp)) {
            items.forEach { (label, species, art) ->
                Column(Modifier.width(if (small) 65.dp else 88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(if (small) 64.dp else 84.dp, if (small) 78.dp else 98.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.graphicsLayer { val k = if (small) 1.05f else 1.4f; scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0.5f, 1f) }) { BuddyPortrait(species, art) }
                    }
                    BasicText(label, style = TextStyle(color = Color.White, fontSize = if (small) 9.sp else 11.sp), maxLines = 1)
                }
            }
        }
    }

    /** Chrome Keys over a practice field, with the real word list when [words] is set, and other ways to say words when [ways] is. */
    private fun chromeKeys(state: KeyboardState, kind: FieldKind, words: Boolean = false, ways: Boolean = false): PracticeField {
        val field = PracticeField()
        val typing = Typing(state, field)
        if (words) {
            val lexicon = Lexicon.read(File("src/main/assets/words/en.txt").inputStream())
            typing.speller = Speller(lexicon)
            typing.glider = GlideTyping(lexicon)
        }
        if (ways) typing.thesaurus = com.aether.launcher.ui.keyboard.Thesaurus.read(File("src/main/assets/words/ways.txt").inputStream())
        typing.start("", 0, 0, kind)
        compose.setContent {
            AetherLook(state.settings) {
                Box(Modifier.fillMaxSize().background(Color(0xFF30344A)), contentAlignment = Alignment.BottomCenter) {
                    ChromeKeyboard(state, typing, onKeys = { state.keys = it })
                }
            }
        }
        advance(600)
        return field
    }

    private fun tapKeys(vararg keys: String, gap: Long = 60) = keys.forEach {
        compose.onNodeWithContentDescription(it).performTouchInput { click() }
        advance(gap)
    }

    @Test
    fun chromeKeysKeyboard() {
        val state = KeyboardState().apply { settings = Preset.HOLO_Y2K.applyTo(LauncherSettings()); enterLabel = "Send" }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE), words = true)
        tapKeys("l", "o", "l", "Space")
        assertEquals("lol ", field.text)
        // Backspace into the word: it's underlined again, ready to fix.
        tapKeys("Delete")
        assertEquals("lol", field.text)
        assertEquals(0, field.composeStart)
        tapKeys("Space", "t", "e", "h")
        advance(120)
        // The strip offers the fix in the middle; a space takes it.
        compose.onNodeWithContentDescription("Suggestion the").assertExists()
        snap("43-chrome-keys-strip")
        tapKeys("Space")
        assertEquals("lol the ", field.text)
        // Backspace right after a fix puts your spelling back.
        tapKeys("Delete")
        assertEquals("lol teh", field.text)
    }

    @Test
    fun chromeKeysGlideTyping() {
        val state = KeyboardState().apply {
            settings = Preset.HOLO_Y2K.applyTo(LauncherSettings()).copy(trailFx = TrailFx.NEON)
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE), words = true)
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        fun center(key: String) = compose.onNodeWithContentDescription(key).fetchSemanticsNode().boundsInRoot.center
        val path = "hello".map { center(it.toString()) }
        compose.onRoot().performTouchInput {
            down(path[0] - root.topLeft)
            for (i in 1 until path.size) {
                val from = path[i - 1]
                val to = path[i]
                for (k in 1..6) {
                    moveTo(from + (to - from) * (k / 6f) - root.topLeft)
                    advanceEventTime(14)
                }
            }
        }
        advance(16)
        // The trail is the one you picked for swipes (neon here), drawn on the keys.
        snap("43a-chrome-keys-glide")
        compose.onRoot().performTouchInput { up() }
        advance(120)
        assertEquals("hello", field.text)
        compose.onNodeWithContentDescription("Suggestion hello").assertExists()
        // The next word gets its space for you.
        tapKeys("t", "h", "e", "r", "e")
        assertEquals("hello there", field.text)
    }

    @Test
    fun chromeKeysWearTheWorldWithTheBuddyOnTheKeys() {
        val state = KeyboardState().apply { settings = Preset.REEF.applyTo(LauncherSettings()); enterLabel = "Send" }
        val field = chromeKeys(state, FieldKind())
        // Type fast: the buddy hops key to key. (The first letter of a sentence is a capital.)
        tapKeys("H", "e", "y", gap = 90)
        // Shift stretches it, delete makes it chomp, enter flips it.
        tapKeys("Shift", "Delete", gap = 120)
        tapKeys("Enter", gap = 300)
        assertEquals("He\n", field.text)
        // Hold a key: the bubble shows its letter while the buddy sits on it.
        // (A new line starts a sentence, so it's a capital.)
        compose.onNodeWithContentDescription("G").performTouchInput { down(center) }
        advance(400)
        snap("43b-chrome-keys-reef")
        compose.onNodeWithContentDescription("G").performTouchInput { up() }
        advance(60)
        assertEquals("He\nG", field.text)
        // Quiet for a while: it wanders home and naps on the space bar.
        advance(22_000)
        snap("43c-chrome-keys-nap")
    }

    @Test
    fun chromeKeysShowNothingInPasswordFields() {
        val state = KeyboardState().apply { settings = Preset.DINO.applyTo(LauncherSettings()); private = true }
        val field = chromeKeys(state, FieldKind(suggest = false, autocorrect = false, caps = Caps.NONE, private = true), words = true)
        compose.onNodeWithContentDescription("p").performTouchInput { down(center) }
        advance(300)
        // No bubble, no hop, no strip: the buddy keeps its eyes shut on the space bar.
        snap("43d-chrome-keys-password")
        compose.onNodeWithContentDescription("p").performTouchInput { up() }
        advance(60)
        assertEquals("p", field.text)
        // Nothing underlined, nothing to learn.
        assertEquals(-1, field.composeStart)
    }

    @Test
    fun keyboardStudio() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        Dictionary.get(context) { }
        repeat(400) { if (Dictionary.loaded == null) Thread.sleep(25) }
        assertNotNull("the word list loads from the app's assets", Dictionary.loaded)
        val settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        compose.setContent {
            AetherLook(settings) { KeyboardStudioPage(open = true, settings = settings, accent = Color(0xFF7CF6FF), onDismiss = {}) }
        }
        advance(900)
        // Every look choice is right there, with the keyboard itself to try them on.
        compose.onNodeWithText("Key shape").assertExists()
        compose.onNodeWithText("Pill").reveal().performClick()
        compose.onNodeWithText("Candy").reveal().performClick()
        advance(300)
        // A letter style from the keyboard's own Aa button, then type in it.
        compose.onNodeWithContentDescription("Letter styles").performClick()
        advance(200)
        // (It scrolls in the strip, so it is tapped through its click action.)
        compose.onNodeWithContentDescription("Letter style Script").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        advance(200)
        tapKeys("H", "e", "y", "Space", "y", "o", "u")
        advance(200)
        snap("43e-chrome-keys-studio")
        assertEquals(LetterStyle.SCRIPT.apply("Hey you"), compose.onNodeWithContentDescription("Practice field").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(""))
        // Saved for the keyboard in other apps.
        val saved = com.aether.launcher.data.Prefs(context).keyboard()
        assertEquals(com.aether.launcher.data.KeyShape.PILL, saved.shape)
        assertEquals(com.aether.launcher.data.KeyColors.CANDY, saved.colors)
        assertEquals(LetterStyle.SCRIPT, saved.letterStyle)
        // Other ways to say it: fancier words first.
        compose.onNodeWithText("Fancier first").reveal().performClick()
        advance(300)
        compose.onNodeWithText("Other ways to say it").assertExists()
        snap("94c-keyboard-studio-other-ways")
        assertEquals(com.aether.launcher.data.WordWays.FANCIER, com.aether.launcher.data.Prefs(context).keyboard().ways)
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun keyboardLooksGalleryAndYourOwnColors() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.aether.launcher.data.Prefs(context)
        prefs.setKeyboard(com.aether.launcher.data.KeyboardSettings(height = 115))
        val settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        compose.setContent {
            AetherLook(settings) { KeyboardStudioPage(open = true, settings = settings, accent = Color(0xFF7CF6FF), onDismiss = {}) }
        }
        advance(900)
        // Whole looks, as little keyboards: one tap wears it, and your size stays yours.
        compose.onNodeWithText("Snow").performClick()
        advance(400)
        var saved = prefs.keyboard()
        assertTrue(com.aether.launcher.data.KeyLook.SNOW.matches(saved))
        assertEquals(115, saved.height)
        snap("54-keyboard-looks")
        // Any world, too.
        compose.onNodeWithText("Liquid Chrome").reveal().performClick()
        advance(300)
        saved = prefs.keyboard()
        assertEquals(Preset.entries.first(), saved.world)
        assertEquals(com.aether.launcher.data.KeyColors.WORLD, saved.colors)
        // Your own colors: start from a look, then change the letters.
        compose.onNodeWithText("Hot sauce").reveal().performClick()
        advance(300)
        compose.onNodeWithText("My own colors").reveal().performClick()
        advance(300)
        compose.onNodeWithText("Letter color").reveal().performClick()
        advance(200)
        compose.onNodeWithContentDescription("Color Yellow").reveal().performClick()
        advance(300)
        assertEquals(0xFFFFD83B.toInt(), prefs.keyboard().custom.text)
        // Slide along the hue bar: the letters turn a new color.
        compose.onNodeWithContentDescription("Hue").reveal().performTouchInput { click(Offset(width * 0.62f, height / 2f)) }
        advance(300)
        val hue = FloatArray(3).also { android.graphics.Color.colorToHSV(prefs.keyboard().custom.text, it) }
        assertEquals(223f, hue[0], 4f)
        compose.onNodeWithText("Key color").reveal().performClick()
        advance(200)
        compose.onNodeWithContentDescription("Color Cream").reveal().performClick()
        advance(300)
        assertEquals(0xFFFFF1D6.toInt(), prefs.keyboard().custom.key)
        compose.onNodeWithContentDescription("Color Cream").reveal()
        advance(300)
        snap("54a-keyboard-own-colors")
    }

    @Test
    fun chromeKeysWearALookOrAWorld() {
        val home = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        val state = KeyboardState().apply {
            settings = home
            keys = com.aether.launcher.data.KeyLook.SYNTHWAVE.applyTo(com.aether.launcher.data.KeyboardSettings())
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        tapKeys("n", "e", "o", "n", gap = 90)
        assertEquals("neon", field.text)
        compose.onNodeWithContentDescription("k").performTouchInput { down(center) }
        advance(200)
        snap("55-chrome-keys-synthwave")
        compose.onNodeWithContentDescription("k").performTouchInput { up() }
        advance(100)
        // A light look: the words in the strip go dark so they still read.
        state.keys = com.aether.launcher.data.KeyLook.SNOW.applyTo(state.keys)
        advance(400)
        snap("55a-chrome-keys-snow")
        // A world the keyboard wears while home stays as it is.
        state.keys = Preset.HALLOWEEN.keysFor(state.keys)
        advance(600)
        tapKeys("b", "o", "o", gap = 90)
        assertEquals("neonkboo", field.text)
        snap("55b-chrome-keys-wear-a-world")
    }

    @Test
    fun chromeKeysWearEveryLookWorldAndBackdrop() {
        val state = KeyboardState().apply { settings = Preset.HOLO_Y2K.applyTo(LauncherSettings()) }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val base = com.aether.launcher.data.KeyboardSettings()
        val all = com.aether.launcher.data.KeyLook.entries.map { it.applyTo(base) } +
            Preset.entries.map { it.keysFor(base) } +
            com.aether.launcher.data.KeyBackdrop.entries.flatMap { b -> com.aether.launcher.data.KeyColors.entries.map { c -> base.copy(backdrop = b, colors = c) } } +
            com.aether.launcher.data.KeyShape.entries.map { base.copy(shape = it, colors = com.aether.launcher.data.KeyColors.CUSTOM) } +
            com.aether.launcher.data.KeyHand.entries.flatMap { h -> listOf(70, 150).map { base.copy(hand = h, height = it, letterSize = if (it > 100) 140 else 80) } }
        // Every one draws, moves and types.
        all.forEachIndexed { i, keys ->
            state.keys = keys
            advance(70)
            if (i % 9 == 0) tapKeys("a", gap = 30)
        }
        assertEquals("a".repeat((all.size + 8) / 9), field.text)
    }

    @Test
    fun chromeKeysGiantAndOneHanded() {
        val state = KeyboardState().apply {
            settings = Preset.REEF.applyTo(LauncherSettings())
            keys = com.aether.launcher.data.KeyboardSettings(height = 150, letterSize = 140, hand = com.aether.launcher.data.KeyHand.RIGHT)
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        tapKeys("h", "i", gap = 90)
        assertEquals("hi", field.text)
        // The keys sit on the right; the buttons on the left swap sides or go back to full width.
        val q = compose.onNodeWithContentDescription("q").fetchSemanticsNode().boundsInRoot
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("keys moved right", q.left > root.width * 0.15f)
        snap("56-chrome-keys-giant-one-handed")
        compose.onNodeWithContentDescription("Move keyboard to the other side").performClick()
        advance(300)
        assertEquals(com.aether.launcher.data.KeyHand.LEFT, state.keys.hand)
        tapKeys("Space", "y", "o", gap = 90)
        assertEquals("hi yo", field.text)
        compose.onNodeWithContentDescription("Full width keyboard").performClick()
        advance(300)
        assertEquals(com.aether.launcher.data.KeyHand.BOTH, state.keys.hand)
        assertTrue(compose.onNodeWithContentDescription("q").fetchSemanticsNode().boundsInRoot.left < root.width * 0.05f)
    }

    @Test
    fun chromeKeysWithYourPhotoBehindThem() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        // A made-up photo: a sunset sky with a sun and two hills.
        val photo = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(photo).apply {
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, 1200f, android.graphics.Color.rgb(255, 120, 90), android.graphics.Color.rgb(70, 40, 140), android.graphics.Shader.TileMode.CLAMP)
            drawRect(0f, 0f, 1600f, 1200f, paint)
            paint.shader = null
            paint.color = android.graphics.Color.rgb(255, 214, 120)
            drawCircle(800f, 640f, 200f, paint)
            paint.color = android.graphics.Color.rgb(40, 30, 70)
            drawCircle(300f, 1300f, 600f, paint)
            drawCircle(1350f, 1350f, 650f, paint)
        }
        val src = File(context.cacheDir, "sunset.png").apply { outputStream().use { photo.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        assertTrue(com.aether.launcher.system.KeyPhoto.save(context, android.net.Uri.fromFile(src)))
        val state = KeyboardState().apply {
            settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
            keys = com.aether.launcher.data.KeyboardSettings(
                backdrop = com.aether.launcher.data.KeyBackdrop.PHOTO,
                colors = com.aether.launcher.data.KeyColors.GLASS,
                shape = com.aether.launcher.data.KeyShape.BUBBLE,
                photoDim = 20,
                photoStamp = 1L,
            )
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        // The photo loads off the main thread.
        repeat(30) {
            advance(40)
            Thread.sleep(20)
        }
        tapKeys("s", "u", "n", gap = 90)
        assertEquals("sun", field.text)
        advance(500)
        snap("56a-chrome-keys-photo")
        com.aether.launcher.system.KeyPhoto.clear(context)
    }

    @Test
    fun chromeKeysMoveTheirOwnWay() {
        val state = KeyboardState().apply {
            settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
            keys = com.aether.launcher.data.KeyLook.ARCADE_CABINET.applyTo(com.aether.launcher.data.KeyboardSettings())
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val g = compose.onNodeWithContentDescription("g")
        fun hold(ms: Long, name: String) {
            g.performTouchInput { down(center) }
            advance(ms)
            snap(name)
            g.performTouchInput { up() }
            advance(900)
        }
        // Pop up: the key jumps toward your finger, bigger, over the keys around it.
        hold(120, "57-chrome-keys-pop")
        // Jelly: it squashes wide and low under your finger.
        state.keys = com.aether.launcher.data.KeyLook.LAVENDER.applyTo(com.aether.launcher.data.KeyboardSettings())
        advance(200)
        hold(70, "57a-chrome-keys-jelly")
        // Light up: it glows, and the light spills onto the keys around it.
        state.keys = com.aether.launcher.data.KeyLook.SYNTHWAVE.applyTo(com.aether.launcher.data.KeyboardSettings())
        advance(200)
        hold(120, "57b-chrome-keys-light-up")
        // Wave: a wave rolls out across the keys.
        state.keys = com.aether.launcher.data.KeyLook.OCEAN_BREEZE.applyTo(com.aether.launcher.data.KeyboardSettings())
        advance(200)
        tapKeys("g", gap = 140)
        snap("57c-chrome-keys-wave")
        assertEquals("gggg", field.text)
    }

    @Test
    fun chromeKeysRiseInAndLightUpAsYouType() {
        val state = KeyboardState().apply {
            settings = Preset.REEF.applyTo(LauncherSettings())
            keys = com.aether.launcher.data.KeyLook.MOONLIT.applyTo(com.aether.launcher.data.KeyboardSettings())
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        // The keyboard comes up: the keys rise in, row by row.
        state.opened++
        advance(150)
        snap("58-chrome-keys-rise-in")
        advance(1000)
        // Typing fast, the light behind the keys follows your finger and livens up.
        tapKeys("n", "i", "g", "h", "t", "s", gap = 70)
        assertEquals("nights", field.text)
        snap("58a-chrome-keys-living-light")
    }

    @Test
    fun chromeKeysSitLikeThePhoneKeyboard() {
        val state = KeyboardState().apply { settings = Preset.HOLO_Y2K.applyTo(LauncherSettings()) }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val dp = compose.density.density
        fun box(name: String) = compose.onNodeWithContentDescription(name).fetchSemanticsNode().boundsInRoot
        // The phone keyboard's measures: 44dp keys on 54dp rows, and no number row: the digits wait on the top row.
        val q = box("q")
        assertEquals(44f, q.height / dp, 1.5f)
        assertEquals(54f, (box("a").top - q.top) / dp, 1f)
        assertTrue("the middle row sits in half a key", box("a").left - q.left > q.width * 0.3f)
        compose.onNodeWithContentDescription("1").assertDoesNotExist()
        // Along the bottom: ?123, comma, emoji, a wide space, period, enter.
        val bottom = listOf("Symbols", ",", "Emoji", "Space", ".", "Enter").map { box(it) }
        assertEquals(bottom.sortedBy { it.left }, bottom)
        assertTrue("a wide space bar", bottom[3].width > bottom[1].width * 3.5f)
        snap("66-chrome-keys-phone-layout")
        // The phone's two pages of symbols, digits along the top of the first.
        tapKeys("Symbols")
        snap("66a-chrome-keys-symbols")
        tapKeys("1", "2", "More symbols")
        snap("66b-chrome-keys-more-symbols")
        tapKeys("π", "Back to symbols", "7")
        // A space after symbols goes back to the letters, like the phone keyboard.
        tapKeys("Space", "h", "i")
        assertEquals("12π7 hi", field.text)
        // A number field opens on the number pad.
        state.page = com.aether.launcher.ui.keyboard.KeyPage.NUMBERS
        advance(300)
        tapKeys("4", "2")
        assertEquals("12π7 hi42", field.text)
        snap("66c-chrome-keys-number-pad")
        // An email field puts @ next to the space; a web address, a slash.
        state.page = com.aether.launcher.ui.keyboard.KeyPage.LETTERS
        state.mode = com.aether.launcher.ui.keyboard.FieldMode.EMAIL
        advance(300)
        assertTrue(box("@").left < box("Space").left)
        state.mode = com.aether.launcher.ui.keyboard.FieldMode.URL
        advance(300)
        compose.onNodeWithContentDescription("/").assertExists()
        // Lifted higher when asked.
        state.mode = com.aether.launcher.ui.keyboard.FieldMode.TEXT
        val low = box("Space").bottom
        state.keys = state.keys.copy(lift = 24)
        advance(300)
        assertEquals(24f, (low - box("Space").bottom) / dp, 1f)
    }

    @Test
    fun chromeKeysEmoji() {
        val saved = mutableListOf<com.aether.launcher.ui.keyboard.EmojiMemory>()
        val state = KeyboardState().apply {
            settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
            onEmoji = { saved += it }
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val keysTop = compose.onNodeWithContentDescription("All tools").fetchSemanticsNode().boundsInRoot.top
        tapKeys("h", "i", "Emoji", gap = 300)
        assertEquals(com.aether.launcher.ui.keyboard.Panel.EMOJI, state.panel)
        // Like the phone keyboard's, the emoji stand taller than the keys.
        val panelTop = compose.onNodeWithContentDescription("Back to keys").fetchSemanticsNode().boundsInRoot.top
        assertTrue("the emoji rise over the keys", keysTop - panelTop > 90f * compose.density.density)
        snap("67-chrome-keys-emoji")
        compose.onNodeWithContentDescription("grinning face").performClick()
        advance(200)
        assertEquals("hi😀", field.text)
        assertEquals(listOf("😀"), state.emoji.recents)
        assertEquals(listOf("😀"), saved.last().recents)
        // Hold one with skin tones for the choices; the pick is remembered for next time.
        compose.onNodeWithContentDescription("People & Body").performClick()
        advance(300)
        val wave = compose.onNodeWithContentDescription("waving hand")
        wave.performTouchInput { down(center) }
        advance(700)
        wave.performTouchInput { up() }
        advance(300)
        snap("67a-chrome-keys-skin-tones")
        compose.onNodeWithContentDescription("waving hand, skin tone 3").performClick()
        advance(300)
        assertEquals("hi😀👋🏽", field.text)
        assertEquals("👋🏽", state.emoji.tones["👋"])
        assertEquals(listOf("👋🏽", "😀"), state.emoji.recents)
        // Search: the keys come back to spell it, and what fits shows above them as you go.
        compose.onNodeWithContentDescription("Search emoji").performClick()
        advance(300)
        tapKeys("c", "a", "t", gap = 90)
        assertEquals("cat", state.search)
        val strip = compose.onNodeWithContentDescription("Search for emoji").fetchSemanticsNode().boundsInRoot
        assertTrue("the keys sit under the search", compose.onNodeWithContentDescription("t").fetchSemanticsNode().boundsInRoot.top > strip.bottom)
        assertEquals("hi😀👋🏽", field.text)
        snap("67b-chrome-keys-emoji-search")
        compose.onNodeWithContentDescription("cat face").performClick()
        advance(200)
        assertEquals("hi😀👋🏽🐱", field.text)
        // Enter shows them all.
        tapKeys("Enter", gap = 300)
        assertEquals("cat", state.filter)
        assertEquals(com.aether.launcher.ui.keyboard.Panel.EMOJI, state.panel)
        compose.onNodeWithContentDescription("Clear search").assertExists()
        // ABC goes back to the letters.
        compose.onNodeWithContentDescription("Letters").performClick()
        advance(300)
        assertEquals(com.aether.launcher.ui.keyboard.Panel.KEYS, state.panel)
        tapKeys("Delete")
        assertEquals("hi😀👋🏽", field.text)
    }

    @Test
    fun chromeKeysGifsStickersAndEmoticons() {
        val state = KeyboardState().apply { settings = Preset.REEF.applyTo(LauncherSettings()) }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val got = mutableListOf<Pair<File, String>>()
        field.onImage = { file, mime ->
            got += file to mime
            com.aether.launcher.ui.keyboard.Sent.IN_APP
        }
        tapKeys("Emoji", gap = 300)
        // The tabs along the bottom, like the phone keyboard's.
        compose.onNodeWithContentDescription("GIFs").performClick()
        advance(600)
        snap("68-chrome-keys-gifs")
        compose.onAllNodesWithContentDescription("Hi! GIF", substring = true)[0].performClick()
        settle({ "notice ${state.notice}" }) { got.isNotEmpty() && state.notice == null }
        val (gif, mime) = got.single()
        assertEquals("image/gif", mime)
        assertEquals("GIF89a", String(gif.readBytes().copyOfRange(0, 6), Charsets.US_ASCII))
        compose.onNodeWithContentDescription("Stickers").performClick()
        advance(600)
        snap("68a-chrome-keys-stickers")
        compose.onNodeWithContentDescription("Hi! sticker").performClick()
        settle({ "notice ${state.notice}" }) { got.size == 2 && state.notice == null }
        assertEquals("image/png", got[1].second)
        // An app that won't take pictures: it's copied instead, and the keyboard says so.
        field.onImage = { _, _ -> com.aether.launcher.ui.keyboard.Sent.COPIED }
        compose.onNodeWithContentDescription("Hi! sticker").performClick()
        settle({ "notice ${state.notice}" }) { state.notice?.startsWith("This app") == true }
        // The message goes by itself after a few seconds.
        advance(4200)
        assertEquals(null, state.notice)
        compose.onNodeWithContentDescription("Emoticons").performClick()
        advance(400)
        snap("68b-chrome-keys-emoticons")
        compose.onNodeWithContentDescription(":-D").performClick()
        advance(200)
        assertEquals(":-D", field.text)
        assertEquals(":-D", state.emoji.faces.first())
    }

    @Test
    fun chromeKeysClipboardAndTools() {
        val state = KeyboardState().apply { settings = Preset.HOLO_Y2K.applyTo(LauncherSettings()) }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        val now = System.currentTimeMillis()
        state.clips = listOf(
            com.aether.launcher.ui.keyboard.Clip("Meet at the Zorblax cafe at 7", now - 10_000L, hidden = false),
            com.aether.launcher.ui.keyboard.Clip("hunter2", now - 120_000L, hidden = true),
            com.aether.launcher.ui.keyboard.Clip("https://example.com/menu", now - 30 * 60_000L, hidden = false),
        )
        advance(300)
        // Just copied: it waits on the tool row, ready to paste.
        snap("69-chrome-keys-paste-chip")
        compose.onNodeWithContentDescription("Paste Meet at the Zorblax cafe at 7").performClick()
        advance(300)
        assertEquals("Meet at the Zorblax cafe at 7", field.text)
        compose.onNodeWithContentDescription("Paste Meet at the Zorblax cafe at 7").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clipboard").performClick()
        advance(400)
        snap("69a-chrome-keys-clipboard")
        compose.onNodeWithContentDescription("Paste https://example.com/menu").performClick()
        advance(200)
        assertEquals("Meet at the Zorblax cafe at 7https://example.com/menu", field.text)
        compose.onAllNodesWithContentDescription("Remove copy")[1].performClick()
        advance(200)
        compose.onNodeWithContentDescription("Paste hidden copy").assertDoesNotExist()
        assertEquals(2, state.clips.size)
        // Every tool in one place: turning the number row on.
        compose.onNodeWithContentDescription("Back to keys").performClick()
        advance(300)
        compose.onNodeWithContentDescription("All tools").performClick()
        advance(400)
        snap("69b-chrome-keys-all-tools")
        compose.onNodeWithContentDescription("Number row, off").performClick()
        advance(300)
        assertTrue(state.keys.numberRow)
        compose.onNodeWithContentDescription("Back to keys").performClick()
        advance(400)
        compose.onNodeWithContentDescription("1").assertExists()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-xhdpi")
    fun chromeKeysLeaveTheAppInViewSideways() {
        val state = KeyboardState().apply {
            settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
            keys = com.aether.launcher.data.KeyboardSettings(height = 150)
        }
        val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
        tapKeys("o", "k", gap = 90)
        assertEquals("ok", field.text)
        // Even at Giant, the keys and the strip leave the app in view on a sideways phone.
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val dp = compose.density.density
        val strip = com.aether.launcher.ui.keyboard.STRIP_SIDEWAYS * dp
        val q = compose.onNodeWithContentDescription("q").fetchSemanticsNode().boundsInRoot
        val share = com.aether.launcher.ui.keyboard.SIDEWAYS_SHARE
        assertTrue("keyboard starts low enough: ${q.top - strip} of ${root.height}", q.top - strip >= root.height * (1f - share) - 2f * dp)
        assertTrue("keys big enough to hit: ${q.height / dp}dp", q.height / dp > 32f)
        snap("59-chrome-keys-sideways")
    }

    @Test
    @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun keyboardStudioMotionAndPosition() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        compose.setContent {
            AetherLook(settings) { KeyboardStudioPage(open = true, settings = settings, accent = Color(0xFF7CF6FF), onDismiss = {}) }
        }
        advance(900)
        compose.onNodeWithText("Pop up").reveal().performClick()
        advance(300)
        compose.onNodeWithText("A little higher").reveal().performClick()
        advance(300)
        compose.onNodeWithText("Key motion").reveal()
        advance(300)
        snap("57d-keyboard-studio-motion")
        compose.onNodeWithText("Living background").reveal().performClick()
        advance(300)
        val saved = com.aether.launcher.data.Prefs(context).keyboard()
        assertEquals(com.aether.launcher.data.KeyMotion.POP, saved.motion)
        assertEquals(12, saved.lift)
        assertFalse(saved.living)
    }

    /**
     * Scrolls the page until this node is in the middle of it. (performScrollTo waits on a
     * running clock; here the clock is stepped by hand.)
     */
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.reveal(): androidx.compose.ui.test.SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        var page = node.parent
        while (page != null && androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange !in page.config) page = page.parent
        val scroller = page ?: return this
        // (Bounds in the root are clipped to the page, so a node out of view has none: use where it really sits.)
        val dy = node.positionInRoot.y + node.size.height / 2f - scroller.boundsInRoot.center.y
        compose.runOnUiThread { scroller.config[androidx.compose.ui.semantics.SemanticsActions.ScrollBy].action?.invoke(0f, dy) }
        advance(700)
        return this
    }

    /** Steps the clock until [done] holds; Power mode's work runs on background threads. */
    private fun settle(why: () -> String = { "" }, done: () -> Boolean) {
        val until = System.currentTimeMillis() + 15_000L
        while (System.currentTimeMillis() < until) {
            if (done()) return
            advance(40)
            Thread.sleep(20)
        }
        assertTrue("timed out waiting. ${why()}", done())
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun powerPageLocked() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        com.aether.launcher.system.Power.testShell = null
        val settings = Preset.entries.first().applyTo(LauncherSettings())
        compose.setContent {
            AetherLook(settings) {
                com.aether.launcher.ui.overlay.PowerPage(open = true, apps = FakeApps.all(), worldColor = Color(0xFFFF4FD8), accent = Color(0xFF7CF6FF), onDismiss = {})
            }
        }
        settle { compose.onAllNodesWithText("Shizuku isn't installed yet.").fetchSemanticsNodes().isNotEmpty() }
        advance(1000)
        compose.onNodeWithText("Locked: Aether has an app's usual rights").assertExists()
        compose.onNodeWithText("Get Shizuku").assertExists()
        compose.onNodeWithText("adb shell pm grant ${app.packageName} android.permission.WRITE_SECURE_SETTINGS").assertExists()
        compose.onNodeWithText("Use root").assertExists()
        // Shizuku's setup, step by step.
        compose.onNodeWithText("Turn on Developer options").assertExists()
        compose.onNodeWithText("Let Aether in").assertExists()
        advance(600)
        snap("46-power-locked")
        // Locked parts say so and change nothing.
        compose.onNodeWithText("Paint the phone with my world").performClick()
        advance(200)
        compose.onNodeWithContentDescription("Power message").assertExists()
        assertNull(android.provider.Settings.Secure.getString(app.contentResolver, com.aether.launcher.system.PhoneLook.THEME))
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun powerPageAfterARestart() {
        // Unlocked once from a computer, but Shizuku stopped when the phone restarted.
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        com.aether.launcher.system.Power.testShell = null
        val settings = Preset.entries.first().applyTo(LauncherSettings())
        compose.setContent {
            AetherLook(settings) {
                com.aether.launcher.ui.overlay.PowerPage(open = true, apps = FakeApps.all(), worldColor = Color(0xFFFF4FD8), accent = Color(0xFF7CF6FF), onDismiss = {})
            }
        }
        settle { compose.onAllNodesWithText("Phone-wide settings unlocked").fetchSemanticsNodes().isNotEmpty() }
        advance(1000)
        compose.onNodeWithText("Shizuku stopped? Start it again").assertExists()
        compose.onNodeWithText("Start Shizuku").assertExists()
        // The computer's command already did its job, so it isn't offered again.
        compose.onAllNodesWithText("One command from a computer").assertCountEquals(0)
        advance(600)
        snap("46c-power-restart")
    }

    @Test
    @Config(qualifiers = "w411dp-h4300dp-xhdpi")
    fun powerPageUnlocked() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        val shell = FakeShell(app) {
            if (it == com.aether.launcher.system.PowerCommands.FROZEN) com.aether.launcher.system.ShellResult(0, "package:com.zorblax.game") else com.aether.launcher.system.ShellResult(0, "")
        }
        com.aether.launcher.system.Power.testShell = shell
        try {
            val settings = Preset.entries.first().applyTo(LauncherSettings())
            compose.setContent {
                AetherLook(settings) {
                    com.aether.launcher.ui.overlay.PowerPage(open = true, apps = FakeApps.all(), worldColor = Color(0xFFFF4FD8), accent = Color(0xFF7CF6FF), onDismiss = {})
                }
            }
            settle { compose.onAllNodesWithText("Full control through Shizuku").fetchSemanticsNodes().isNotEmpty() }
            settle { compose.onAllNodesWithText("Unfreeze").fetchSemanticsNodes().isNotEmpty() }
            // Let the page finish sliding in: a tap on something still moving is let go, as on a phone.
            advance(1000)

            // Paint the whole phone with the world's color.
            compose.onNodeWithText("Paint the phone with my world").performClick()
            val cr = app.contentResolver
            settle({ "paint=${com.aether.launcher.data.Prefs(app).paintPhone} colors=${android.provider.Settings.Secure.getString(cr, com.aether.launcher.system.PhoneLook.THEME)}" }) { com.aether.launcher.system.PhoneLook.paintedColor(android.provider.Settings.Secure.getString(cr, com.aether.launcher.system.PhoneLook.THEME)) == 0xFFFF4FD8.toInt() }
            settle { compose.onAllNodesWithText("Expressive").fetchSemanticsNodes().isNotEmpty() }
            // Hide the alarm icon from Android's status bar.
            compose.onNodeWithText("Alarm").performClick()
            settle { com.aether.launcher.system.PhoneLook.BarIcon.ALARM in com.aether.launcher.system.PhoneLook.hiddenIcons(app) }
            // One-tap setup runs every step.
            compose.onNodeWithText("Set it all up").performClick()
            settle { compose.onAllNodesWithText("All set").fetchSemanticsNodes().isNotEmpty() }
            assertTrue(shell.ran.contains("appops set ${app.packageName} GET_USAGE_STATS allow"))
            // Find an app to stop or freeze.
            compose.onNodeWithContentDescription("Find an app").performTextInput("Gam")
            advance(300)
            compose.onNodeWithText("Freeze").assertExists()
            advance(600)
            snap("46a-power-unlocked")

            // Bedtime: choose what it does, and start it by hand.
            compose.onNodeWithText("Hold pop-ups").performClick()
            settle { com.aether.launcher.system.Bedtime.plan(app).quiet }
            compose.onNodeWithText("Start bedtime now").performClick()
            settle { com.aether.launcher.system.Bedtime.active(app) }
            assertEquals(1, android.provider.Settings.Secure.getInt(cr, "night_display_activated", 0))
            assertEquals(0, android.provider.Settings.Global.getInt(cr, "heads_up_notifications_enabled", 1))
            settle { compose.onAllNodesWithText("End bedtime now").fetchSemanticsNodes().isNotEmpty() }
            advance(600)
            snap("46b-power-bedtime")
            compose.onNodeWithText("End bedtime now").performClick()
            settle { !com.aether.launcher.system.Bedtime.active(app) }
            // The page reflows once it reads the phone again: let it settle before the next tap.
            settle { compose.onAllNodesWithText("Start bedtime now").fetchSemanticsNodes().isNotEmpty() }
            advance(600)
            assertEquals(0, android.provider.Settings.Secure.getInt(cr, "night_display_activated", -1))
            assertEquals(1, android.provider.Settings.Global.getInt(cr, "heads_up_notifications_enabled", -1))

            // Restarting asks first, and Cancel means nothing happens.
            compose.onNodeWithText("Restart").performClick()
            advance(300)
            compose.onNodeWithText("Restart?").assertExists()
            compose.onNodeWithText("Cancel").performClick()
            advance(300)
            assertFalse(shell.ran.any { it.startsWith("svc power") })
            // Radios flip in place through the shell.
            // (The last "Bluetooth" is the switch; the first is its status bar icon.)
            compose.onAllNodesWithText("Bluetooth").onLast().performClick()
            settle { shell.ran.any { it.startsWith("cmd bluetooth_manager") } }
        } finally {
            com.aether.launcher.system.Power.testShell = null
            com.aether.launcher.data.Prefs(app).paintPhone = false
        }
    }

    @Test
    fun swipeTrailOverOtherApps() {
        // The case from the field: a Circuit tap effect with the trail set to match taps,
        // scrolling a chat in another app.
        val settings = LauncherSettings(touchFx = TouchFx.CIRCUIT, trailFx = TrailFx.MATCH)
        val fx = com.aether.launcher.ui.fx.TouchFxState(2f).apply {
            style = settings.touchFx
            trailFx = com.aether.launcher.ui.fx.swipeRibbon(settings.trailFx, settings.touchFx)
            shadow = true
        }
        assertEquals(TrailFx.TRACE, fx.trailFx)
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFFF4F5F8))) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    repeat(14) { i ->
                        Box(
                            Modifier.padding(vertical = 6.dp).fillMaxWidth(if (i % 2 == 0) 0.7f else 0.55f).height(44.dp)
                                .background(if (i % 3 == 0) Color(0xFF4A7BFF) else Color(0xFFE2E5EC), RoundedCornerShape(16.dp)),
                        )
                    }
                }
                com.aether.launcher.ui.fx.TouchFxLayer(fx, Modifier.fillMaxSize())
            }
        }
        advance(100)
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val stroke = com.aether.launcher.system.ScrollStroke(2f)
        var t = 0L
        repeat(5) {
            stroke.scrolled(root.left, root.top + 200f, root.right, root.bottom - 100f, 0, 110, t)
            repeat(6) {
                compose.runOnIdle { stroke.step(t)?.let { p -> fx.trail(p, Color(0xFF2EFFB0)) } }
                advance(16)
                t += 16
            }
        }
        snap("45-swipe-trail-over-apps")
    }

    @Test
    fun nightstand() {
        val settings = LauncherSettings(clockFont = ClockFont.CLASSIC, clockStyle = ClockStyle.CHROME)
        compose.setContent { AetherLook(settings) { NightstandScreen(settings) } }
        advance(1500)
        snap("44-nightstand")
    }

    @Test
    fun focusPuddleMeltsDistractingApps() {
        val apps = FakeApps.all()
        model.focusApps.value = listOf("Photos", "Music", "Games").map { n -> apps.first { it.label == n }.key }.toSet()
        model.focusUntil.value = System.currentTimeMillis() + 25 * 60_000L
        show()
        advance(1400)
        snap("45-focus-puddle")
        compose.onNodeWithContentDescription("Photos").performTouchInput { click() }
        advance(100)
        assertTrue(ShadowToast.getTextOfLatestToast().toString().contains("focus puddle"))
    }

    @Test
    fun clickPackChargesAndBlasts() {
        show(LauncherSettings(clickPack = ClickPack.VOLT))
        compose.onRoot().performTouchInput { down(Offset(width * 0.5f, height * 0.42f)) }
        advance(1250)
        snap("46-pack-volt-charging")
        compose.onRoot().performTouchInput { up() }
        advance(160)
        snap("47-pack-volt-strike")
    }

    @Test
    fun phoneAndMessageReactions() {
        show()
        model.packageEvents.tryEmit(PhoneEvent(PhoneEventKind.INSTALL, "Translate"))
        advance(380)
        snap("48-install-comet")
        advance(2500)
        NotificationCounts.react(NotificationReaction("com.example.messages", Vip("Sam", 0xFFFF4D8DL, TouchFx.HEARTS), Keyword.PARTY))
        advance(600)
        snap("49-vip-message-party")
    }

    @Test
    fun listAndOrbitDrawers() {
        show(LauncherSettings(drawerLayout = DrawerLayout.LIST))
        openDrawer()
        snap("50-drawer-list")
    }

    @Test
    fun orbitDrawer() {
        show(Preset.GALAXY_BRAIN.applyTo(LauncherSettings()).copy(drawerLayout = DrawerLayout.ORBIT))
        openDrawer()
        snap("51-drawer-orbit")
    }

    @Test
    fun settingsShowStudioPacksAndBuddies() {
        show()
        compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
        advance(1200)
        repeat(4) {
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.3f), durationMillis = 300)
            }
            advance(900)
        }
        snap("52-settings-packs-dock")
        repeat(1) {
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.3f), durationMillis = 300)
            }
            advance(900)
        }
        snap("53-settings-reactions-buddy")
    }

    @Test
    fun lookGuideUnderstandsPlainWords() {
        show()
        compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
        advance(1200)
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("cozy and pixel frog")
        compose.onAllNodes(hasSetTextAction())[0].performImeAction()
        advance(1500)
        val s = model.settings.value
        org.junit.Assert.assertEquals(com.aether.launcher.data.ThemeMode.LAVA_LAMP, s.theme)
        org.junit.Assert.assertEquals(BuddySpecies.TOXIE, s.buddySpecies)
        org.junit.Assert.assertEquals(BuddyArt.PIXEL, s.buddyArt)
        snap("62-look-guide")
    }

    @Test
    fun codesFromLinksOpenTheImportSheet() {
        show()
        val theirs = com.aether.launcher.data.Preset.ROSE_GOLD.applyTo(LauncherSettings()).copy(buddySpecies = BuddySpecies.AXO, buddyArt = BuddyArt.CLAY)
        com.aether.launcher.system.Inbox.incoming.value = "look at my setup " + com.aether.launcher.data.Social.link(com.aether.launcher.data.SetupCode.encode(theirs))
        advance(1500)
        snap("63-import-look")
        // Take just the buddy: the icons stay as they were.
        compose.onAllNodesWithText("Take")[3].performClick()
        advance(800)
        org.junit.Assert.assertEquals(BuddySpecies.AXO, model.settings.value.buddySpecies)
        org.junit.Assert.assertEquals(LauncherSettings().material, model.settings.value.material)

        val visit = com.aether.launcher.data.Social.Visit(BuddySpecies.KIT, BuddyArt.FELT, Personality.entries[1], 2, Fit.HEADPHONES, 12)
        com.aether.launcher.system.Inbox.incoming.value = com.aether.launcher.data.Social.visitCode(visit)
        advance(1500)
        snap("64-import-visit")
    }

    @Test
    fun buddyHouseFriends() {
        val journal = BuddyJournal(xp = 300, beads = 47, owned = setOf(Fit.SHADES, Fit.BEANIE, Fit.CROWN, Fit.HEADPHONES), worn = Fit.CROWN)
        val life = previewLife(journal)
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A2F45), Color(0xFF0C0D14))))) {
                    BuddyHouse(
                        open = true, life = life, species = BuddySpecies.DRIP, art = BuddyArt.CHROME, personality = Personality.HYPE_MAN,
                        accent = Color(0xFF5CFFD0), habitLabel = null, onDismiss = {}, onToast = {},
                        extra = { com.aether.launcher.ui.overlay.FriendsPanel(life, Color(0xFF5CFFD0), onInvite = {}, onGift = {}, onToast = {}) },
                    )
                }
            }
        }
        advance(1500)
        repeat(4) {
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.5f, height * 0.9f), Offset(width * 0.5f, height * 0.3f), durationMillis = 250) }
            advance(700)
        }
        snap("65-buddy-friends")
    }

    private val worlds get() = Preset.entries.filter { it.isWorld }

    private fun half(): Bitmap {
        val full = compose.onRoot().captureToImage().asAndroidBitmap()
        return Bitmap.createScaledBitmap(full, full.width / 2, full.height / 2, true)
    }

    @Test
    fun themedWorlds() {
        val tiles = mutableListOf<Bitmap>()
        show(worlds.first().applyTo(LauncherSettings()))
        worlds.forEachIndexed { i, w ->
            if (i > 0) {
                model.settings.value = w.applyTo(LauncherSettings())
                advance(1800)
            }
            compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.42f)) }
            advance(150)
            snap("70-world-${w.name.lowercase().replace('_', '-')}")
            tiles += half()
        }
        val nine = worlds.count { it.season == null }
        saveGrid("70-worlds", tiles.take(nine), 3)
        saveGrid("70b-seasonal-worlds", tiles.drop(nine), 4)
    }

    /** Drags a wavy line to the right without letting go, so the trail and the page turn both show. */
    private fun dragMidSwipe() {
        compose.onRoot().performTouchInput {
            down(Offset(width * 0.1f, height * 0.5f))
            moveBy(Offset(width * 0.06f, 0f), delayMillis = 16)
            repeat(7) { k -> moveBy(Offset(width * 0.055f, (if (k % 2 == 0) -1f else 1f) * height * 0.02f), delayMillis = 16) }
        }
        advance(32)
    }

    private fun releaseBackHome() {
        compose.onRoot().performTouchInput {
            repeat(4) { moveBy(Offset(-width * 0.12f, 0f), delayMillis = 40) }
            up()
        }
        advance(1600)
    }

    @Test
    fun worldSwipesShowTrailsAndPageTurns() {
        val tiles = mutableListOf<Bitmap>()
        show(worlds.first().applyTo(LauncherSettings()))
        worlds.forEachIndexed { i, w ->
            if (i > 0) {
                model.settings.value = w.applyTo(LauncherSettings())
                advance(1800)
            }
            dragMidSwipe()
            snap("71-swipe-${w.name.lowercase().replace('_', '-')}")
            tiles += half()
            releaseBackHome()
        }
        val nine = worlds.count { it.season == null }
        saveGrid("71-world-swipes", tiles.take(nine), 3)
        saveGrid("71b-seasonal-swipes", tiles.drop(nine), 4)
    }

    @Test
    fun moreTrailsAndPageTurns() {
        val pairs = listOf(
            com.aether.launcher.data.TrailFx.COMET to com.aether.launcher.data.PageFx.SLIDE,
            com.aether.launcher.data.TrailFx.NEON to com.aether.launcher.data.PageFx.CUBE,
            com.aether.launcher.data.TrailFx.RAINBOW to com.aether.launcher.data.PageFx.FLIP,
            com.aether.launcher.data.TrailFx.FIRE to com.aether.launcher.data.PageFx.STACK,
            com.aether.launcher.data.TrailFx.LIGHTNING to com.aether.launcher.data.PageFx.ZOOM,
            com.aether.launcher.data.TrailFx.MATCH to com.aether.launcher.data.PageFx.ACCORDION,
        )
        val tiles = mutableListOf<Bitmap>()
        show(LauncherSettings(trailFx = pairs.first().first, pageFx = pairs.first().second))
        pairs.forEachIndexed { i, (trail, page) ->
            if (i > 0) {
                model.settings.value = LauncherSettings(trailFx = trail, pageFx = page)
                advance(600)
            }
            dragMidSwipe()
            tiles += half()
            releaseBackHome()
        }
        saveGrid("72-trails-and-page-turns", tiles, 3)
    }

    private fun seedNotifications() {
        val now = System.currentTimeMillis()
        com.aether.launcher.system.NotificationCenter.show(
            listOf(
                com.aether.launcher.system.NotificationCard("1", "com.example.messages", "Maya", "are you coming tonight?? we saved you a seat", now - 60_000L, true, true, null),
                com.aether.launcher.system.NotificationCard("2", "com.example.mail", "Weekly digest", "Your three most-read stories and a recipe for later", now - 25 * 60_000L, true, true, null),
                com.aether.launcher.system.NotificationCard("3", "com.example.calendar", "Dentist in 30 min", "Main St clinic, room 4", now - 2 * 3_600_000L, false, false, null),
                com.aether.launcher.system.NotificationCard("4", "com.example.music", "Now playing", "Night Drive by Neon Coast", now - 3 * 3_600_000L, false, false, null),
                com.aether.launcher.system.NotificationCard("5", "com.example.photos", "New memories", "Your trip from last summer", now - 26 * 3_600_000L, true, true, null),
            ),
        )
    }

    /** Pulls down on the left half (the notification center; the right half is the control center). */
    private fun pullDown() {
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.3f, height * 0.62f), durationMillis = 260)
        }
        advance(1100)
    }

    @Test
    fun notificationCenterSkins() {
        seedNotifications()
        try {
            val looks = listOf(LauncherSettings()) + worlds.map { it.applyTo(LauncherSettings()) }
            val tiles = mutableListOf<Bitmap>()
            show(looks.first())
            looks.forEachIndexed { i, look ->
                if (i > 0) {
                    model.settings.value = look
                    advance(1600)
                }
                pullDown()
                compose.onNodeWithContentDescription("Notification center").assertExists()
                if (i == 0) snap("73-notification-center")
                if (i == 1) snap("73b-notification-center-wizard")
                tiles += half()
                model.homePresses.tryEmit(Unit)
                advance(1200)
            }
            saveGrid("74-notification-skins", tiles.take(10), 5)
            saveGrid("74b-seasonal-notification-skins", tiles.drop(10), 4)
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    @Test
    fun notificationCardsSwipeAway() {
        seedNotifications()
        try {
            show(Preset.PUNK.applyTo(LauncherSettings()))
            pullDown()
            compose.onNodeWithText("Maya").performTouchInput {
                down(center)
                repeat(5) { moveBy(Offset(60f, 0f), delayMillis = 16) }
            }
            advance(48)
            snap("75-notification-swipe")
            compose.onNodeWithText("Maya").performTouchInput {
                repeat(6) { moveBy(Offset(90f, 0f), delayMillis = 16) }
                up()
            }
            advance(900)
            assertEquals(4, com.aether.launcher.system.NotificationCenter.cards.value.size)
            // The calendar reminder can't be cleared: Clear all leaves it and the music card.
            compose.onNodeWithText("Clear all").performClick()
            advance(1600)
            snap("76-notification-cleared")
            assertEquals(2, com.aether.launcher.system.NotificationCenter.cards.value.size)
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    /**
     * 0.10.0 crashed opening the notification center on the Holi world: real notification keys
     * (like "0|com.example.chat|12|null|10234") often hash below zero, and the card's colors were
     * picked with a remainder that went negative. Thirty of them here, scrolled to the end.
     */
    @Test
    fun notificationCenterOpensAndScrollsWithRealKeys() {
        val now = System.currentTimeMillis()
        val cards = (0 until 30).map { i ->
            com.aether.launcher.system.NotificationCard(
                "0|com.example.chat$i|${1000 + i * 37}|null|${10_000 + i}", "com.example.chat$i", "Friend $i", "message number $i",
                now - i * 60_000L, true, true, null,
            )
        }
        assertTrue("some keys hash below zero", cards.any { it.key.hashCode() < 0 })
        com.aether.launcher.system.NotificationCenter.show(cards)
        try {
            show(Preset.HOLI.applyTo(LauncherSettings()))
            pullDown()
            compose.onNodeWithContentDescription("Notification center").assertExists()
            compose.onNodeWithText("Friend 0").assertExists()
            // Scroll the list to its end with long, quick swipes up: running out of cards mid-swipe keeps it open.
            fun swipeUp() = compose.onRoot().performTouchInput { swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.15f), durationMillis = 180) }
            var swipes = 0
            while (compose.onAllNodesWithText("Friend 29").fetchSemanticsNodes().isEmpty() && swipes < 8) {
                swipeUp()
                advance(700)
                swipes++
                compose.onNodeWithContentDescription("Notification center").assertExists()
            }
            compose.onNodeWithText("Friend 29").assertExists()
            snap("73c-notification-center-holi-scrolled")
            // At the end, a fresh swipe up puts it away.
            swipeUp()
            advance(900)
            assertTrue(compose.onAllNodesWithContentDescription("Notification center").fetchSemanticsNodes().isEmpty())
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    @Test
    fun settingsShowWorlds() {
        show()
        compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
        advance(1200)
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.62f), durationMillis = 300)
        }
        advance(1200)
        snap("77-settings-worlds")
        compose.onNodeWithText("Wizard").performClick()
        advance(1200)
        assertEquals(ThemeMode.ARCANE, model.settings.value.theme)
        assertEquals(BuddySpecies.WISP, model.settings.value.buddySpecies)
        snap("77b-settings-wizard-picked")
    }


    // ---- Aether OS ----

    private fun tapStatusBar(x: Float) {
        compose.onNodeWithContentDescription("Status bar", substring = true).performTouchInput { click(Offset(width * x, height / 2f)) }
        advance(1100)
    }

    @Test
    fun powerTilesOpenPowerModeUntilItsUnlocked() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        com.aether.launcher.system.Power.testShell = null
        fun openControls() {
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.8f, height * 0.3f), Offset(width * 0.8f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onNodeWithText("Controls").performClick()
            advance(1100)
        }
        show()
        openControls()
        compose.onAllNodesWithText("Needs Power", useUnmergedTree = true).assertCountEquals(3)
        compose.onNodeWithContentDescription("Grayscale", useUnmergedTree = true).performScrollTo().performClick()
        advance(1200)
        // Locked: the tile says so and opens the Power page, where the unlock is.
        compose.onNodeWithText("Locked: Aether has an app's usual rights").assertExists()
        assertEquals(0, android.provider.Settings.Secure.getInt(app.contentResolver, "accessibility_display_daltonizer_enabled", 0))
        model.homePresses.tryEmit(Unit)
        advance(1000)

        // Unlocked: the same tiles flip the phone's own settings in place.
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        openControls()
        compose.onNodeWithContentDescription("Night light", useUnmergedTree = true).performScrollTo().performClick()
        settle { android.provider.Settings.Secure.getInt(app.contentResolver, "night_display_activated", 0) == 1 }
        compose.onNodeWithContentDescription("Block ads", useUnmergedTree = true).performScrollTo().performClick()
        settle { com.aether.launcher.system.PhoneLook.dns(app) == com.aether.launcher.system.PhoneLook.Dns.BLOCK_ADS }
        compose.onAllNodesWithText("Locked: Aether has an app's usual rights").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun controlCenterCustomizing() {
        var look by mutableStateOf(com.aether.launcher.data.ControlLook())
        var editing by mutableStateOf(false)
        val settings = Preset.HOLO_Y2K.applyTo(LauncherSettings())
        val status = com.aether.launcher.system.DeviceStatus(net = com.aether.launcher.system.Net.WIFI, wifi = true, bluetooth = true, hasTorch = true, location = true)
        compose.setContent {
            AetherLook(settings) {
                Box(Modifier.fillMaxSize().background(Color(0xFF30344A))) {
                    com.aether.launcher.ui.os.ControlCenter(
                        open = true, status = status, battery = com.aether.launcher.system.BatteryState(76, false), nowPlaying = null,
                        systemActions = false, accent = Color(0xFF7CF6FF), sky = com.aether.launcher.ui.theme.paletteFor(settings.theme, 12f),
                        onTile = { _, _ -> }, onBrightness = {}, onBrightnessLocked = {}, onAutoBrightness = {}, onVolume = { _, _ -> },
                        onMedia = {}, onOpenSong = {}, onButton = {}, onClose = {}, clock = "9:41",
                        look = look, onLook = { look = it }, editing = editing, onEditing = { editing = it },
                    )
                }
            }
        }
        advance(1200)
        fun tiles() = com.aether.launcher.ui.os.shownTiles(look)
        val wifiTile = com.aether.launcher.ui.os.OsTile.WIFI
        compose.onNodeWithContentDescription("Edit control center").performClick()
        advance(800)
        assertTrue(editing)
        snap("93-control-center-edit")
        // Take Wi-Fi out: it waits with the tiles you can add, and comes back at the end.
        compose.onNodeWithContentDescription("Remove Wi-Fi").performClick()
        advance(400)
        assertFalse(wifiTile in tiles())
        compose.onNodeWithContentDescription("Add Wi-Fi").reveal().performClick()
        advance(400)
        assertEquals(wifiTile, tiles().last())
        // Moved with TalkBack's actions…
        val earlier = compose.onNodeWithContentDescription("Wi-Fi").fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move earlier" }
        compose.runOnUiThread { earlier.action() }
        advance(400)
        assertEquals(tiles().size - 2, tiles().indexOf(wifiTile))
        // …or held and dragged to the front.
        compose.onNodeWithContentDescription("Done editing").reveal() // (back up to the top)
        val from = compose.onNodeWithContentDescription("Wi-Fi").fetchSemanticsNode().boundsInRoot.center
        val to = compose.onNodeWithContentDescription(tiles().first().label).fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { down(from) }
        advance(800)
        compose.onRoot().performTouchInput { moveTo(Offset((from.x + to.x) / 2f, (from.y + to.y) / 2f)) }
        advance(60)
        compose.onRoot().performTouchInput { moveTo(to) }
        advance(400)
        snap("93a-control-center-drag")
        compose.onRoot().performTouchInput { up() }
        advance(600)
        assertEquals(wifiTile, tiles().first())
        // How it looks.
        compose.onNodeWithContentDescription("Tile shape Circle").reveal().performClick()
        compose.onNodeWithContentDescription("5 tiles across").reveal().performClick()
        compose.onNodeWithContentDescription("Tile color Rose").reveal().performClick()
        compose.onNodeWithContentDescription("Background Color glow").reveal().performClick()
        compose.onNodeWithContentDescription("Show music").reveal().performClick()
        compose.onNodeWithContentDescription("Show clock").reveal().performClick()
        advance(400)
        assertEquals(com.aether.launcher.data.TileShape.CIRCLE, look.shape)
        assertEquals(5, look.columns)
        assertEquals(com.aether.launcher.data.TileColor.ROSE, look.color)
        assertEquals(com.aether.launcher.data.ControlBackdrop.GLOW, look.backdrop)
        assertFalse(look.media || look.clock)
        snap("93b-control-center-options")
        compose.onNodeWithContentDescription("Done editing").reveal().performClick()
        advance(1200)
        assertFalse(editing)
        compose.onAllNodesWithContentDescription("Next").assertCountEquals(0)
        compose.onNodeWithText("9:41").assertDoesNotExist()
        snap("93c-control-center-custom")
        assertEquals(look, com.aether.launcher.data.ControlLook.decode(look.encode()))
        // Wide tiles with their names inside, like a phone's quick settings.
        look = look.copy(shape = com.aether.launcher.data.TileShape.WIDE, color = com.aether.launcher.data.TileColor.WORLD, backdrop = com.aether.launcher.data.ControlBackdrop.WORLD, clock = true, media = true)
        advance(1200)
        snap("93d-control-center-wide")
        // Back to the usual.
        compose.onNodeWithContentDescription("Edit control center").performClick()
        advance(600)
        compose.onNodeWithContentDescription("Reset control center").reveal().performClick()
        advance(400)
        assertEquals(com.aether.launcher.data.ControlLook(), look)
    }

    @Test
    fun statusBarAndControlCenter() {
        seedNotifications()
        try {
            show()
            compose.onNodeWithContentDescription("Status bar", substring = true).assertExists()
            snap("80-status-bar")
            // Like before 0.6, a pull anywhere opens the notification center, the right half too.
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.8f, height * 0.3f), Offset(width * 0.8f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Notification center").assertExists()
            compose.onAllNodesWithContentDescription("Aether settings").assertCountEquals(0)
            snap("80b-pull-down-anywhere")
            // Its Controls button opens the control center.
            compose.onNodeWithText("Controls").performClick()
            advance(1100)
            compose.onNodeWithContentDescription("Aether settings").assertExists()
            compose.onAllNodesWithContentDescription("Notification center").assertCountEquals(0)
            snap("81-control-center")
            model.homePresses.tryEmit(Unit)
            advance(1000)
            compose.onAllNodesWithContentDescription("Aether settings").assertCountEquals(0)

            // Pulling down again on the open notification center does the same.
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.3f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Notification center").performTouchInput {
                swipe(Offset(width * 0.3f, height * 0.5f), Offset(width * 0.3f, height * 0.5f + 140f * compose.density.density), durationMillis = 300)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Aether settings").assertExists()
            model.homePresses.tryEmit(Unit)
            advance(1000)

            // Most pulls start on the cards: once the list is at its top, the pull goes to the panel.
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.3f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Notification center").assertExists()
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.4f, height * 0.5f), Offset(width * 0.4f, height * 0.5f + 160f * compose.density.density), durationMillis = 320)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Aether settings").assertExists()
            compose.onAllNodesWithContentDescription("Notification center").assertCountEquals(0)
            model.homePresses.tryEmit(Unit)
            advance(1000)

            // A tap on empty space below the cards still puts the panel away.
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.3f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.9f)) }
            advance(1000)
            compose.onAllNodesWithContentDescription("Notification center").assertCountEquals(0)

            // Split the pull-down, and the right half pulls the control center straight away.
            model.settings.value = model.settings.value.copy(splitPullDown = true)
            advance(400)
            compose.onRoot().performTouchInput {
                swipe(Offset(width * 0.8f, height * 0.3f), Offset(width * 0.8f, height * 0.62f), durationMillis = 260)
            }
            advance(1100)
            compose.onNodeWithContentDescription("Aether settings").assertExists()
            compose.onAllNodesWithContentDescription("Notification center").assertCountEquals(0)
            model.homePresses.tryEmit(Unit)
            advance(1000)

            // In a world, the control center wears its font and accent.
            model.settings.value = Preset.HALLOWEEN.applyTo(LauncherSettings())
            advance(1600)
            tapStatusBar(0.85f)
            compose.onNodeWithContentDescription("Aether settings").assertExists()
            snap("81b-control-center-halloween")
            // The left of the status bar is the notification center.
            tapStatusBar(0.15f)
            compose.onNodeWithContentDescription("Notification center").assertExists()
            compose.onAllNodesWithContentDescription("Aether settings").assertCountEquals(0)
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    @Test
    fun appSwitcherCarousel() {
        show()
        compose.onNodeWithContentDescription("Status bar", substring = true).performTouchInput { longClick() }
        advance(1200)
        compose.onNodeWithText("Recent apps").assertExists()
        snap("82-app-switcher")
        val first = model.recents.value.first().app
        val card = compose.onNodeWithContentDescription("${first.label}, opened", substring = true)
        card.performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, -70f), delayMillis = 16) }
        }
        advance(48)
        snap("82b-app-switcher-flick")
        card.performTouchInput {
            repeat(4) { moveBy(Offset(0f, -90f), delayMillis = 16) }
            up()
        }
        advance(900)
        assertTrue(model.recents.value.none { it.app.key == first.key })
        assertEquals(4, model.recents.value.size)
        compose.onNodeWithText("Clear all").performClick()
        advance(1800)
        assertTrue(model.recents.value.isEmpty())
        compose.onNodeWithText("Nothing here yet").assertExists()
        snap("82c-app-switcher-empty")
    }

    @Test
    fun systemHubAndAccessDisclosure() {
        show()
        tapStatusBar(0.85f)
        // The buttons sit under the tiles and sliders; scroll the panel down to them. (The scroll
        // helper needs a free-running clock, and this test steps its clock by hand.)
        compose.onAllNodes(hasScrollAction() and hasAnyDescendant(hasContentDescription("Aether OS")))
            .onLast()
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 4000f) }
        advance(800)
        compose.onNodeWithContentDescription("Aether OS").performClick()
        advance(1000)
        compose.onNodeWithText("SYSTEM ACCESS").assertExists()
        compose.onNodeWithText("Usage access").assertExists()
        snap("83-system-hub")
        compose.onNodeWithText("Done").performClick()
        advance(800)
        // System actions are off in the test, so Lock explains itself before sending you anywhere.
        tapStatusBar(0.85f)
        // A tile that can't act here says so instead of closing the panel.
        compose.onNodeWithContentDescription("Torch").performClick()
        advance(300)
        assertEquals("This phone's torch can't be reached", ShadowToast.getTextOfLatestToast())
        compose.onNodeWithContentDescription("Aether settings").assertExists()
        compose.onNodeWithContentDescription("Lock").performClick()
        advance(800)
        compose.onNodeWithText("Turn on system actions?").assertExists()
        snap("84-access-disclosure")
        compose.onNodeWithText("Not now").performClick()
        advance(600)
        compose.onAllNodesWithText("Turn on system actions?").assertCountEquals(0)
    }

    @Test
    fun doubleTapToLockAsksForSystemActions() {
        show(LauncherSettings(doubleTapLock = true))
        compose.onRoot().performTouchInput { doubleClick(Offset(width * 0.5f, height * 0.42f)) }
        advance(800)
        compose.onNodeWithText("Turn on system actions?").assertExists()
    }

    @Test
    fun doubleTapDoesNothingWhenOff() {
        show()
        compose.onRoot().performTouchInput { doubleClick(Offset(width * 0.5f, height * 0.42f)) }
        advance(800)
        compose.onAllNodesWithText("Turn on system actions?").assertCountEquals(0)
    }

    @Test
    fun bootPlaysOnceThenHome() {
        com.aether.launcher.ui.os.BootState.played = false
        show()
        compose.onNodeWithContentDescription("Aether OS is starting", substring = true).assertExists()
        advance(900)
        compose.onAllNodesWithContentDescription("Aether OS is starting", substring = true).assertCountEquals(0)
        assertTrue(com.aether.launcher.ui.os.BootState.played)
    }

    @Test
    fun bootAnimationFrames() {
        var p by androidx.compose.runtime.mutableFloatStateOf(0f)
        compose.setContent { com.aether.launcher.ui.os.BootScreen({ p }, Color(0xFF7AE0FF)) }
        val tiles = mutableListOf<Bitmap>()
        listOf(0.1f, 0.3f, 0.6f, 0.88f).forEach {
            p = it
            advance(50)
            tiles += half()
        }
        saveGrid("85-boot", tiles, 4)
    }

    @Test
    fun fontLibrarySheet() {
        compose.setContent {
            com.aether.launcher.ui.overlay.FontLibrary(
                com.aether.launcher.ui.overlay.LibraryTarget(text = false, season = com.aether.launcher.data.Season.HALLOWEEN),
                LauncherSettings(),
                Color(0xFFFF8A3D),
                {},
            ) {}
        }
        // The Google Fonts index loads off the main thread; wait for it like a person would.
        val deadline = System.currentTimeMillis() + 15_000
        while (!com.aether.launcher.data.GoogleFonts.loaded && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
            advance(16)
        }
        assertTrue("the font index loads", com.aether.launcher.data.GoogleFonts.loaded)
        advance(1200)
        val hint = compose.onAllNodes(androidx.compose.ui.test.hasText(" fonts. ", substring = true))
            .fetchSemanticsNodes().single().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString()
        val count = Regex("""(\d+) fonts\.""").find(hint)?.groupValues?.get(1)?.toInt() ?: error("unexpected hint: $hint")
        assertTrue("the Halloween shelf has fonts ($hint)", count >= 20)
        snap("86-font-library-halloween")
    }


    // ---- Buddies, alive ----

    @Test
    fun buddyMoodsAndEmotes() {
        val faces = com.aether.launcher.ui.buddy.Face.entries
        val emotes = com.aether.launcher.ui.buddy.Emote.entries
        val looks = listOf(BuddySpecies.DRIP, BuddySpecies.entries[5], BuddySpecies.entries[12], BuddySpecies.entries[20], BuddySpecies.entries[31], BuddySpecies.entries[44], BuddySpecies.entries[60], BuddySpecies.entries[70])
        compose.setContent {
            Box(Modifier.background(Color(0xFF1B1830)).padding(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    faces.forEachIndexed { i, face ->
                        val emote = emotes[i % emotes.size]
                        val species = looks[i % looks.size]
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.foundation.Canvas(Modifier.size(90.dp, 100.dp)) {
                                val state = com.aether.launcher.ui.buddy.BuddyState().apply {
                                    x = 0f
                                    this.face = face
                                    faceLeft = 9f
                                }
                                translate(size.width / 2f - 28.dp.toPx(), size.height - 70.dp.toPx()) {
                                    with(com.aether.launcher.ui.buddy.BuddyPreview) { draw(state, species, Size(56.dp.toPx(), 64.dp.toPx())) }
                                }
                                with(com.aether.launcher.ui.buddy.BuddyPreview) { emote(emote, Offset(size.width / 2f, size.height - 6.dp.toPx() - 50.dp.toPx())) }
                            }
                            BasicText("${face.name.lowercase()} · ${emote.name.lowercase()}", style = TextStyle(color = Color.White, fontSize = 10.sp))
                        }
                    }
                }
            }
        }
        advance(400)
        snap("87-buddy-moods")
    }

    @Test
    fun pettingTheBuddy() = atHour(14f) {
        show(LauncherSettings(quietHours = false))
        advance(2500)
        val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
        val shots = mutableListOf<Bitmap>()
        // Small strokes back and forth around where the finger landed, like a real rub: they
        // stay inside the touch slop, so the buddy must not read them as a hold or a pick-up.
        buddy.performTouchInput {
            down(center)
            repeat(6) { i -> moveBy(Offset(if (i % 2 == 0) 28f else -28f, 0f), delayMillis = 80) }
        }
        advance(160)
        shots += aroundBuddy(buddy)
        buddy.performTouchInput { moveBy(Offset(28f, 0f), delayMillis = 80) }
        advance(160)
        shots += aroundBuddy(buddy)
        buddy.performTouchInput { up() }
        advance(500)
        shots += aroundBuddy(buddy)
        saveGrid("88-buddy-petting", shots, 3)
        // Still on the dock: petting didn't pick it up, throw it or open its house.
        buddy.assertExists()
        compose.onAllNodesWithText("Buddy House", substring = true).assertCountEquals(0)
    }

    @Test
    fun buddyWatchesYourFinger() = atHour(14f) {
        show(LauncherSettings(quietHours = false))
        advance(2500)
        val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
        val px = compose.density.density
        val b = buddy.getBoundsInRoot()
        val home = Offset((b.left + b.right).value / 2f * px, b.bottom.value * px)
        // A finger comes to rest about 100 dp from the buddy, mid-swipe (so it isn't a long-press).
        val start = home + Offset(150f * px, -60f * px)
        compose.onRoot().performTouchInput {
            down(start)
            repeat(3) { moveBy(Offset(-16f * px, 0f), delayMillis = 40) }
        }
        val finger = start + Offset(-48f * px, 0f)
        // A fixed frame that holds the buddy and the finger, with the finger marked.
        val screen = compose.onRoot().captureToImage().asAndroidBitmap()
        // Kept on screen wherever the buddy happened to land.
        val fw = (320f * px).toInt()
        val fh = (170f * px).toInt()
        val fl = (home.x - 110f * px).toInt().coerceIn(0, screen.width - fw)
        val ft = (home.y - 150f * px).toInt().coerceIn(0, screen.height - fh)
        val frame = android.graphics.Rect(fl, ft, fl + fw, ft + fh)
        val shots = mutableListOf<Bitmap>()
        fun shot() {
            val full = compose.onRoot().captureToImage().asAndroidBitmap()
            val crop = Bitmap.createBitmap(full, frame.left, frame.top, frame.width(), frame.height()).copy(Bitmap.Config.ARGB_8888, true)
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f * px
                color = android.graphics.Color.argb(200, 255, 255, 255)
            }
            Canvas(crop).drawCircle(finger.x - frame.left, finger.y - frame.top, 18f * px, ring)
            shots += crop
        }
        advance(300)
        shot() // eyes on the finger
        advance(700)
        shot() // "?"
        advance(1500)
        shot() // hopped over to see
        saveGrid("89-buddy-watching", shots, 3)
        compose.onRoot().performTouchInput { up() }
        advance(300)
        buddy.assertExists()
    }

    @Test
    fun buddyCommandRing() = atHour(14f) {
        show(LauncherSettings(quietHours = false))
        advance(2500)
        val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
        val px = compose.density.density
        val b = buddy.getBoundsInRoot()
        val at = Offset((b.left + b.right).value / 2f * px, (b.top + b.bottom).value / 2f * px)
        val shots = mutableListOf<Bitmap>()
        // Hold it still: the ring fans out over it, with no move needed to notice the hold.
        compose.onRoot().performTouchInput { down(at) }
        advance(250)
        compose.onAllNodesWithContentDescription("Sit command").assertCountEquals(0)
        advance(450)
        compose.onNodeWithContentDescription("Sit command").assertExists()
        shots += ringBand(at.y)
        advance(500)
        shots += ringBand(at.y)
        // Slide onto Dance: it lights up. Let go to give it.
        val dance = compose.onNodeWithContentDescription("Dance command").getBoundsInRoot()
        val target = Offset((dance.left + dance.right).value / 2f * px, (dance.top + dance.bottom).value / 2f * px)
        compose.onRoot().performTouchInput { moveTo(target, delayMillis = 120) }
        advance(200)
        shots += ringBand(at.y)
        compose.onRoot().performTouchInput { up() }
        advance(300)
        compose.onAllNodesWithContentDescription("Sit command").assertCountEquals(0)
        saveGrid("90-buddy-command-ring", shots, 3)

        // The dance: side steps, a body roll, a spin, pumps and jumps, with notes.
        val moves = mutableListOf<Bitmap>()
        repeat(9) {
            advance(if (it == 0) 500 else 1300)
            moves += aroundBuddy(buddy)
        }
        saveGrid("91-buddy-dance", moves, 3)
    }

    @Test
    fun buddyCommands() = atHour(14f) {
        show(LauncherSettings(quietHours = false))
        advance(2500)
        val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
        val shots = mutableListOf<Bitmap>()
        fun command(label: String) {
            // Hold, let go in place (the ring stays up), then tap the command.
            buddy.performTouchInput { down(center) }
            advance(700)
            buddy.performTouchInput { up() }
            advance(400)
            compose.onNodeWithContentDescription("$label command").performClick()
            advance(400)
        }
        command("Sit")
        advance(800)
        shots += aroundBuddy(buddy)
        command("Speak")
        advance(300)
        shots += aroundBuddy(buddy)
        command("Roll")
        advance(500)
        shots += aroundBuddy(buddy)
        advance(700)
        shots += aroundBuddy(buddy)
        advance(4000)
        command("Trick")
        repeat(5) {
            advance(260)
            shots += aroundBuddy(buddy)
        }
        command("Nap")
        advance(1500)
        shots += aroundBuddy(buddy)
        saveGrid("92-buddy-commands", shots, 5)
        // A tap calls the nap off; the ring never stays open behind it.
        buddy.performClick()
        advance(800)
        compose.onAllNodesWithContentDescription("Sit command").assertCountEquals(0)
        buddy.assertExists()
    }

    /**
     * The system can take a touch away mid-gesture (a navigation swipe, a call coming in). That
     * is no tap and no throw: the buddy doesn't hop, one you were carrying just drops back down
     * instead of hanging in the air, and it still listens afterwards.
     */
    @Test
    fun aCancelledTouchLetsGoOfTheBuddy() = atHour(14f) {
        // Asleep, so it stays put on its own and any hop below is the touch's doing.
        show(LauncherSettings(quietHours = false, freedom = com.aether.launcher.data.Freedom.ASLEEP))
        advance(2500)
        val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
        val px = compose.density.density
        fun bottom() = buddy.fetchSemanticsNode().boundsInRoot.bottom
        // A press taken away is not a tap, so no hop (a tap sends it about 90 dp up by now).
        val standing = bottom()
        buddy.performTouchInput { down(center) }
        advance(100)
        buddy.performTouchInput { cancel() }
        advance(150)
        org.junit.Assert.assertTrue("hopped from $standing to ${bottom()}", standing - bottom() < 40f * px)
        advance(400)
        // Picked up and carried 60 dp up (too low for any shelf to catch it on the way down).
        buddy.performTouchInput {
            down(center)
            moveBy(Offset(0f, -60f * px), delayMillis = 100)
        }
        advance(150)
        val carried = bottom()
        buddy.performTouchInput { cancel() }
        advance(700)
        org.junit.Assert.assertTrue("still hanging at $carried, now ${bottom()}", bottom() - carried > 40f * px)
        // And it still takes commands.
        buddy.performTouchInput { down(center) }
        advance(700)
        buddy.performTouchInput { up() }
        advance(300)
        compose.onNodeWithContentDescription("Sit command").performClick()
        advance(300)
        compose.onAllNodesWithContentDescription("Sit command").assertCountEquals(0)
    }

    /**
     * Every look, every menu: each preset opens the drawer, settings, the notification center,
     * the control center and the buddy's command ring, frames ticking the whole time. Any
     * throw is a crash on a real phone.
     */
    @Test
    fun everyLookEveryMenu() = atHour(20f) {
        seedNotifications()
        try {
            show(LauncherSettings(quietHours = false))
            for (preset in Preset.entries) {
                model.settings.value = preset.applyTo(LauncherSettings(quietHours = false))
                advance(700)
                compose.onRoot().performTouchInput {
                    swipe(Offset(width * 0.5f, height * 0.85f), Offset(width * 0.5f, height * 0.3f), durationMillis = 300)
                }
                advance(700)
                model.homePresses.tryEmit(Unit)
                advance(600)
                compose.onRoot().performTouchInput { longClick(Offset(width * 0.5f, height * 0.4f)) }
                advance(700)
                model.homePresses.tryEmit(Unit)
                advance(600)
                compose.onRoot().performTouchInput {
                    swipe(Offset(width * 0.7f, height * 0.3f), Offset(width * 0.7f, height * 0.62f), durationMillis = 260)
                }
                advance(700)
                compose.onNodeWithContentDescription("Notification center").assertExists()
                compose.onNodeWithText("Controls").performClick()
                advance(700)
                compose.onNodeWithContentDescription("Aether settings").assertExists()
                model.homePresses.tryEmit(Unit)
                advance(600)
                val buddy = compose.onAllNodesWithContentDescription("your buddy", substring = true)
                if (buddy.fetchSemanticsNodes().isNotEmpty()) {
                    // The buddy has a will of its own (it may be off on an adventure or mid-leap
                    // off screen), so give it a few tries, as a person would.
                    val root0 = compose.onRoot().fetchSemanticsNode().boundsInRoot
                    for (attempt in 0 until 5) {
                        val at = buddy.fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.center
                        if (at == null || !root0.contains(at)) {
                            advance(1500)
                            continue
                        }
                        buddy[0].performTouchInput { down(center) }
                        advance(700)
                        buddy[0].performTouchInput { up() }
                        advance(300)
                        if (compose.onAllNodesWithContentDescription("Dance command").fetchSemanticsNodes().isNotEmpty()) break
                        advance(1200)
                    }
                    if (compose.onAllNodesWithContentDescription("Dance command").fetchSemanticsNodes().isEmpty()) {
                        val b = buddy.fetchSemanticsNodes().map { it.boundsInRoot }
                        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
                        val nodes = compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("", substring = true)).fetchSemanticsNodes()
                            .map { (it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { emptyList() }.joinToString()) + " @" + it.boundsInRoot }
                        throw AssertionError("No ring in ${preset.name}: buddies at $b, root $root\n" + nodes.joinToString("\n"))
                    }
                    compose.onNodeWithContentDescription("Dance command").performClick()
                    advance(900)
                }
            }
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    /** A full-width band of home over the buddy, tall enough for the command ring. */
    private fun ringBand(buddyY: Float): Bitmap {
        val full = compose.onRoot().captureToImage().asAndroidBitmap()
        val px = compose.density.density
        val h = (300 * px).toInt()
        val top = (buddyY - 250f * px).toInt().coerceIn(0, full.height - h)
        return Bitmap.createBitmap(full, 0, top, full.width, h)
    }

    private fun atHour(hour: Float, body: () -> Unit) {
        com.aether.launcher.ui.theme.fixedHour = hour
        try {
            body()
        } finally {
            com.aether.launcher.ui.theme.fixedHour = null
        }
    }

    /** A crop around the buddy, with room above it for faces, hearts and speech. */
    private fun aroundBuddy(node: androidx.compose.ui.test.SemanticsNodeInteraction): Bitmap {
        val full = compose.onRoot().captureToImage().asAndroidBitmap()
        val b = node.getBoundsInRoot()
        val px = compose.density.density
        val w = (170 * px).toInt()
        val h = (150 * px).toInt()
        val cx = (b.left + b.right).value / 2f * px
        val left = (cx - w / 2f).toInt().coerceIn(0, full.width - w)
        val top = (b.bottom.value * px - h * 0.86f).toInt().coerceIn(0, full.height - h)
        return Bitmap.createBitmap(full, left, top, w, h)
    }

    /** The bottom of the screen, where the buddy sits on the dock, at half size. */
    private fun bottomStrip(): Bitmap {
        val full = compose.onRoot().captureToImage().asAndroidBitmap()
        val top = (full.height * 0.74f).toInt()
        val strip = Bitmap.createBitmap(full, 0, top, full.width, full.height - top)
        return Bitmap.createScaledBitmap(strip, strip.width / 2, strip.height / 2, true)
    }

    // 0.15.1: other ways to say the word you just typed.

    @Test
    fun chromeKeysOtherWaysToSayIt() {
        val state = KeyboardState().apply { settings = Preset.ROSE_GOLD.applyTo(LauncherSettings()); enterLabel = "Send" }
        val field = chromeKeys(state, FieldKind(), words = true, ways = true)
        tapKeys("H", "e", "l", "l", "o", "Space")
        advance(200)
        assertEquals("Hello ", field.text)
        // Other ways to say it wait in the strip, cased like the word.
        compose.onNodeWithContentDescription("Other ways to say Hello").assertExists()
        compose.onNodeWithContentDescription("Hello, in your text").assertExists()
        snap("94-chrome-keys-other-ways")
        compose.onNodeWithContentDescription("Say Hey instead").performClick()
        advance(200)
        assertEquals("Hey ", field.text)
        // Your word stays first, so you can swap back.
        compose.onNodeWithContentDescription("Say Hello instead").assertExists()
        compose.onNodeWithContentDescription("Hey, in your text").assertExists()
        snap("94a-chrome-keys-swapped")
        // Hidden: the toolbar is back until the next word.
        compose.onNodeWithContentDescription("Hide other ways").performClick()
        advance(200)
        compose.onNodeWithContentDescription("Keyboard settings").assertExists()
        // Fancier first: the advanced words lead.
        state.keys = state.keys.copy(ways = com.aether.launcher.data.WordWays.FANCIER)
        tapKeys("i", "t", "Space", "w", "a", "s", "Space", "g", "o", "o", "d", "Space")
        advance(200)
        assertEquals("Hey it was good ", field.text)
        compose.onNodeWithContentDescription("Say excellent instead").assertExists()
        snap("94b-chrome-keys-fancier-ways")
        compose.onNodeWithContentDescription("Say splendid instead").performClick()
        advance(100)
        tapKeys(".")
        assertEquals("Hey it was splendid. ", field.text)
    }

    // 0.15: GIFs from the internet, and notification cards with looks, motion and ways to go.

    @Test
    fun chromeKeysInternetGifs() {
        val frames = List(4) { f -> IntArray(48 * 32) { i -> android.graphics.Color.HSVToColor(floatArrayOf((i % 48 * 7f + f * 40f) % 360f, 0.6f, 1f)) } }
        val pic = com.aether.launcher.ui.keyboard.GifWriter.bytes(frames, 48, 32, 120)
        val asked = java.util.Collections.synchronizedList(mutableListOf<String>())
        val real = com.aether.launcher.ui.keyboard.WebGifs.get
        com.aether.launcher.ui.keyboard.WebGifs.get = { url ->
            asked += url
            val made = madeUpGifs.indexOfFirst { url == "https://media.example/w${it.first}.gif" }
            when {
                // The first page: made-up GIFs of all shapes, as the trending ones would come.
                url.startsWith("https://tenor.googleapis.com/v2/featured?") && "pos=" !in url -> trendingJson().toByteArray()
                url.startsWith("https://tenor.googleapis.com/") -> KeysAndCardsTest.TENOR_JSON.toByteArray()
                made >= 0 -> madeUpGif(madeUpGifs[made])
                url == "https://media.example/t1.gif" -> madeUpGif(Triple("HELLO", 160, 116))
                else -> pic
            }
        }
        try {
            val saved = mutableListOf<String>()
            val state = KeyboardState().apply {
                settings = Preset.REEF.applyTo(LauncherSettings())
                onGifKey = { saved += it }
            }
            val field = chromeKeys(state, FieldKind(caps = Caps.NONE))
            val got = mutableListOf<Pair<File, String>>()
            field.onImage = { file, mime ->
                got += file to mime
                com.aether.launcher.ui.keyboard.Sent.IN_APP
            }
            tapKeys("Emoji", gap = 300)
            compose.onNodeWithContentDescription("GIFs").performClick()
            advance(600)
            // No key yet: your buddy's GIFs, with how to get GIFs from the internet first.
            compose.onNodeWithText("GIFs from the internet").assertExists()
            snap("79-chrome-keys-gif-key")
            // Nothing that looks like a key is copied: it says what to do.
            compose.onNodeWithContentDescription("Paste your GIF key").performClick()
            advance(200)
            assertEquals("Copy your Tenor or GIPHY key first, then tap Paste key", state.notice)
            val clipboard = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
                .getSystemService(android.content.ClipboardManager::class.java)
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("key", KeysAndCardsTest.TENOR_KEY))
            compose.onNodeWithContentDescription("Paste your GIF key").performClick()
            advance(200)
            assertEquals(KeysAndCardsTest.TENOR_KEY, state.gifKey)
            assertEquals(listOf(KeysAndCardsTest.TENOR_KEY), saved)
            settle({ "asked $asked" }) { compose.onAllNodesWithContentDescription("Cat waving hello").fetchSemanticsNodes().isNotEmpty() }
            assertTrue(asked.first(), asked.first().contains("/v2/featured?"))
            // The first screenful of pictures, once they've come and the notice has gone.
            settle({ "asked $asked" }) { madeUpGifs.take(3).all { (word) -> "https://media.example/w$word.gif" in asked } }
            settle({ "notice ${state.notice}" }) { state.notice == null }
            advance(300)
            snap("79a-chrome-keys-internet-gifs")
            // The credit at the end, and no more pages asked for than there are.
            val grid = androidx.compose.ui.test.hasScrollToIndexAction() and androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasContentDescription("LOL"))
            compose.onNode(grid).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollToIndex) { it(madeUpGifs.size + 1) }
            advance(300)
            compose.onNodeWithText("Powered by Tenor").assertExists()
            assertTrue("asked ${asked.size} times", asked.size < 20)
            compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction() and androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("Powered by Tenor")))
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollToIndex) { it(0) }
            advance(300)
            // Tap one: the bigger one is fetched and sent.
            compose.onNodeWithContentDescription("Cat waving hello").performClick()
            settle({ "notice ${state.notice}" }) { got.isNotEmpty() && state.notice == null }
            assertEquals("image/gif", got.single().second)
            assertTrue(asked.contains("https://media.example/m1.gif"))
            // Searching asks Tenor.
            compose.onNodeWithContentDescription("Search Tenor").performClick()
            advance(300)
            tapKeys("c", "a", "t", gap = 90)
            compose.onNodeWithText("Enter searches Tenor for “cat”").assertExists()
            tapKeys("Enter", gap = 300)
            settle({ "asked $asked" }) { asked.any { "/v2/search?" in it && "q=cat" in it } }
            compose.onNodeWithContentDescription("Clear search").performClick()
            advance(300)
            // Your key, at the end of the tabs: take it away and your buddy's GIFs are back.
            compose.onNode(androidx.compose.ui.test.hasScrollToIndexAction() and androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasContentDescription("Trending")))
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollToIndex) { it(com.aether.launcher.ui.keyboard.WEB_TABS.lastIndex) }
            advance(300)
            compose.onNodeWithContentDescription("Key").performClick()
            advance(300)
            compose.onNodeWithContentDescription("Remove your GIF key").performClick()
            advance(300)
            assertEquals("", state.gifKey)
            assertEquals("", saved.last())
            compose.onNodeWithText("GIFs from the internet").assertExists()
        } finally {
            com.aether.launcher.ui.keyboard.WebGifs.get = real
        }
    }

    /** Made-up trending GIFs for the screen test: a word, and how wide and tall. */
    private val madeUpGifs = listOf(
        Triple("LOL", 160, 120), Triple("YAY!", 150, 150), Triple("OMG", 160, 100), Triple("HI!", 150, 140),
        Triple("NOPE", 160, 120), Triple("WOW", 140, 160), Triple("HUGS", 160, 110), Triple("BYE!", 150, 130),
    )

    /** Tenor's answer for the first page: the cat from the API test, then the made-up ones. */
    private fun trendingJson(): String {
        val made = madeUpGifs.joinToString(",") { (word, w, h) ->
            """{"id":"w$word","content_description":"$word","media_formats":{""" +
                """"tinygif":{"url":"https://media.example/w$word.gif","dims":[$w,$h]},""" +
                """"mediumgif":{"url":"https://media.example/w$word.gif","dims":[$w,$h]}}}"""
        }
        return """{"results":[
            {"id":"111","content_description":"Cat waving hello","media_formats":{
              "tinygif":{"url":"https://media.example/t1.gif","dims":[220,160]},
              "mediumgif":{"url":"https://media.example/m1.gif","dims":[498,362]}}},
            $made],"next":""}"""
    }

    /** A made-up GIF: [word] bouncing on a color of its own, over four frames. */
    private fun madeUpGif(gif: Triple<String, Int, Int>): ByteArray {
        val (word, w, h) = gif
        val hue = (word.hashCode() and 0xFFFF) % 360f
        val frames = List(4) { f ->
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.42f, 1f)))
            val blob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.HSVToColor(floatArrayOf((hue + 36f) % 360f, 0.62f, 0.96f)) }
            canvas.drawCircle(w * 0.16f, h * (0.8f - f * 0.03f), h * 0.3f, blob)
            canvas.drawCircle(w * 0.88f, h * (0.18f + f * 0.03f), h * 0.24f, blob)
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = minOf(h * 0.34f, w * 1.5f / word.length.coerceAtLeast(1))
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            val y = h / 2f - (text.descent() + text.ascent()) / 2f - (if (f % 2 == 0) h * 0.05f else 0f)
            val shade = Paint(text).apply { color = android.graphics.Color.argb(90, 0, 0, 0) }
            canvas.drawText(word, w / 2f + 3f, y + 3f, shade)
            canvas.drawText(word, w / 2f, y, text)
            IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        }
        return com.aether.launcher.ui.keyboard.GifWriter.bytes(frames, w, h, 160)
    }

    @Test
    fun notificationCardLooksAndWaysToGo() {
        seedNotifications()
        try {
            val look = com.aether.launcher.data.CardLook(
                tint = com.aether.launcher.data.CardTint.ROSE,
                fill = com.aether.launcher.data.CardFill.SOFT,
                text = com.aether.launcher.data.CardText.LARGE,
                icon = com.aether.launcher.data.CardIcon.CIRCLE,
                idle = com.aether.launcher.data.CardIdle.PULSE,
                exit = com.aether.launcher.data.CardExit.SHATTER,
                glow = true,
                age = true,
            )
            show(LauncherSettings(cardLook = look))
            pullDown()
            snap("77-notification-card-look")
            compose.onNodeWithText("Maya").performTouchInput {
                down(center)
                repeat(8) { moveBy(Offset(90f, 0f), delayMillis = 16) }
                up()
            }
            advance(260)
            snap("77a-notification-shatter")
            advance(1300)
            assertEquals(4, com.aether.launcher.system.NotificationCenter.cards.value.size)
            // Clear all: each one burns up in turn; the reminder that can't be cleared stays.
            model.settings.value = LauncherSettings(cardLook = look.copy(exit = com.aether.launcher.data.CardExit.BURN))
            advance(400)
            compose.onNodeWithText("Clear all").performClick()
            advance(650)
            snap("77b-notification-burn")
            advance(1600)
            assertEquals(2, com.aether.launcher.system.NotificationCenter.cards.value.size)
        } finally {
            com.aether.launcher.system.NotificationCenter.clear()
        }
    }

    @Test
    fun notificationCardWaysToGo() {
        val kinds = com.aether.launcher.data.CardExit.entries.filter { it != com.aether.launcher.data.CardExit.AUTO && it != com.aether.launcher.data.CardExit.FLING }
        val card = cardPicture()
        compose.setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFF15171F)).padding(8.dp)) {
                kinds.forEach { kind ->
                    BasicText(kind.label, style = TextStyle(color = Color.White, fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp))
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().weight(1f)) {
                        // Three moments of each, early to late, each kept to its own square.
                        momentsOf(kind).forEach { p ->
                            androidx.compose.foundation.Canvas(Modifier.weight(1f).fillMaxSize().padding(3.dp).clipToBounds()) {
                                val r = androidx.compose.ui.geometry.Rect(Offset(size.width * 0.08f, size.height * 0.3f), Size(size.width * 0.84f, size.height * 0.36f))
                                drawBurst(CardBurst(kind, r, card, Color(0xFFFF6F9C), seed = 7), r, p)
                            }
                        }
                    }
                }
            }
        }
        advance(100)
        snap("78-notification-ways-to-go")
    }

    /** When to look at each way to go, as shares of its effect. */
    private fun momentsOf(kind: com.aether.launcher.data.CardExit) = when (kind) {
        com.aether.launcher.data.CardExit.SHATTER -> listOf(0.03f, 0.1f, 0.2f)
        com.aether.launcher.data.CardExit.BURN -> listOf(0.25f, 0.5f, 0.75f)
        com.aether.launcher.data.CardExit.POOF -> listOf(0.12f, 0.3f, 0.55f)
        com.aether.launcher.data.CardExit.CONFETTI -> listOf(0.06f, 0.15f, 0.3f)
        com.aether.launcher.data.CardExit.SPARKS -> listOf(0.15f, 0.4f, 0.7f)
        else -> listOf(0.2f, 0.5f, 0.8f)
    }

    /** A sparkly card with an icon and lines of text, as the bursts would get it. */
    private fun cardPicture(): androidx.compose.ui.graphics.ImageBitmap {
        val img = androidx.compose.ui.graphics.ImageBitmap(360, 110)
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
            androidx.compose.ui.unit.Density(2f),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.graphics.Canvas(img),
            Size(360f, 110f),
        ) {
            drawSkin(com.aether.launcher.data.CardSkin.SPARKLE, Color(0xFFFF6F9C), 7)
            drawCircle(Color.White.copy(alpha = 0.9f), 20f, Offset(44f, 55f))
            val bar = androidx.compose.ui.geometry.CornerRadius(6f)
            drawRoundRect(Color.White, Offset(80f, 30f), Size(130f, 13f), bar)
            drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(80f, 54f), Size(230f, 10f), bar)
            drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(80f, 72f), Size(180f, 10f), bar)
        }
        return img
    }

    @Test
    fun cardLookPreviewPlaysAndComesBack() {
        compose.setContent {
            AetherLook(LauncherSettings()) {
                Box(Modifier.fillMaxSize().background(Color(0xFF22252F)).padding(16.dp)) {
                    CardLookPreview(
                        com.aether.launcher.data.CardSkin.GLASS,
                        Color(0xFF4F8DFF),
                        com.aether.launcher.data.CardLook(exit = com.aether.launcher.data.CardExit.CONFETTI, glow = true),
                    )
                }
            }
        }
        advance(1200)
        compose.onNodeWithContentDescription("Notification from messages: Sam").assertExists()
        compose.onNodeWithText("Play: swipe it away").performClick()
        advance(300)
        compose.onNodeWithText("Coming back…").assertExists()
        advance(1600)
        compose.onNodeWithText("Play: swipe it away").assertExists()
        compose.onNodeWithContentDescription("Notification from messages: Sam").assertExists()
    }

    private fun saveGrid(name: String, tiles: List<Bitmap>, columns: Int) {
        val w = tiles.first().width
        val h = tiles.first().height
        val rows = (tiles.size + columns - 1) / columns
        val out = Bitmap.createBitmap(w * columns, h * rows, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(android.graphics.Color.BLACK)
        tiles.forEachIndexed { i, b -> canvas.drawBitmap(b, (i % columns * w).toFloat(), (i / columns * h).toFloat(), null) }
        val dir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

internal class FakeModel(
    apps: List<AppInfo>,
    pageNames: List<List<String>>,
    dockNames: List<String>,
) : LauncherModel {
    override val apps = MutableStateFlow(apps)
    override val pages = MutableStateFlow(pageNames.map { names -> names.map { n -> apps.first { it.label == n } } })
    override val dock = MutableStateFlow(dockNames.map { n -> apps.first { it.label == n } })
    override val settings = MutableStateFlow(LauncherSettings())
    override val isDefaultLauncher = MutableStateFlow(true)
    override val showSwipeHint = MutableStateFlow(true)
    override val swipeApp = MutableStateFlow<AppInfo?>(null)
    override val notifications = MutableStateFlow<Map<String, Int>>(emptyMap())
    override val notificationAccess = MutableStateFlow(true)
    override val homePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val packageEvents = MutableSharedFlow<PhoneEvent>(extraBufferCapacity = 2)
    override val focusApps = MutableStateFlow<Set<String>>(emptySet())
    override val focusUntil = MutableStateFlow(0L)
    override val recents = MutableStateFlow(
        listOf("Music", "Maps", "Messages", "Photos", "Mail").mapIndexed { i, n ->
            RecentApp(apps.first { it.label == n }, System.currentTimeMillis() - (i * 7 + 2) * 60_000L)
        },
    )
    var drawerOpens = 0

    override fun forgetRecent(key: String?) {
        recents.value = if (key == null) emptyList() else recents.value.filter { it.app.key != key }
    }

    override fun toggleFocusApp(app: AppInfo) {
        focusApps.value = focusApps.value.let { if (app.key in it) it - app.key else it + app.key }
    }

    override fun setFocus(minutes: Int?) {
        focusUntil.value = if (minutes == null) 0L else System.currentTimeMillis() + minutes * 60_000L
    }

    override fun togglePin(app: AppInfo, page: Int): String? {
        pages.value = pages.value.mapIndexed { i, list -> if (i != page) list else if (app in list) list - app else list + app }
        return null
    }

    override fun moveToPage(app: AppInfo, from: Int, to: Int): String? {
        pages.value = pages.value.mapIndexed { i, list ->
            when (i) {
                from -> list - app
                to -> list + app
                else -> list
            }
        }
        return null
    }

    override fun setSwipeApp(app: AppInfo?) {
        swipeApp.value = app
    }

    override fun shouldAskForHome() = false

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
internal object FakeApps {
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
            kind = AppKind.guess(pkg, label),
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
