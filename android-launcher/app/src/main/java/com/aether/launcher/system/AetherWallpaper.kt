package com.aether.launcher.system

import android.app.KeyguardManager
import android.app.WallpaperColors
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.aether.launcher.data.JournalStore
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
import com.aether.launcher.data.ScreenFx
import com.aether.launcher.data.ThemeMode
import com.aether.launcher.data.WeatherNow
import com.aether.launcher.data.shownWeather
import com.aether.launcher.data.wantsRealWeather
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.drawScreenFx
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.drawWeather
import com.aether.launcher.ui.fx.moteAmount
import com.aether.launcher.ui.fx.overlaySeeds
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Palette
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.paletteFor
import kotlin.math.abs
import kotlin.random.Random

/**
 * The sky the wallpaper paints: your theme's, except for "your wallpaper", which would have
 * nothing under it here, so that one gets the sky for the time of day.
 */
internal fun wallpaperSky(theme: ThemeMode, hour: Float): Palette {
    val p = paletteFor(theme, hour)
    return if (p.wallpaper > 0.5f) paletteFor(ThemeMode.AUTO, hour) else p
}

/** The overlays drawn behind the lock screen: your one or two picks, never the same twice. */
internal fun lockOverlays(s: LauncherSettings): List<ScreenFx> =
    listOf(s.screenFx, s.screenFx2).filter { it != ScreenFx.NONE }.distinct()

/**
 * Aether as a live wallpaper: the same animated sky, your theme, the real weather if it's on,
 * and your buddy strolling along the bottom, behind any launcher and behind the phone's own
 * lock screen. Tap near the buddy and it jumps. Pick "Aether sky" in the wallpaper picker.
 *
 * Behind the lock screen your world's overlays fall too, and the buddy minds the phone (see
 * [WallpaperBuddy]): it naps at night, sits by its charger, hops for a new notification and
 * cheers when you unlock. The lock itself, its clock, PIN, fingerprint and notifications, stay
 * the phone's own; Aether only paints what's behind them. The world's colours are handed to the
 * phone too, so a lock-screen clock that follows the wallpaper picks them up.
 */
class AetherWallpaper : WallpaperService() {
    override fun onCreateEngine(): Engine = SkyEngine()

    private inner class SkyEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val sky = SkyAssets()
        private val seeds = Random(23).let { r -> List(90) { FloatArray(4) { r.nextFloat() } } }
        private val fxSeeds = overlaySeeds()
        private val start = SystemClock.uptimeMillis()
        private val buddy = WallpaperBuddy()
        private var visible = false
        private var settings = LauncherSettings()
        private var stage = 1
        private var weather: WeatherNow? = null
        private var loadedAt = 0L
        private var checkedAt = 0L
        private var charging = false
        private var battery = 100
        private var colorsFor: ThemeMode? = null
        private var pan = 0f
        private var width = 1
        private var height = 1
        private val frame = Runnable { drawFrame() }

        /** Unlocking: told straight away, so the cheer comes as the lock opens, not a second later. */
        private val unlocked = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                checkPhone()
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            runCatching {
                ContextCompat.registerReceiver(this@AetherWallpaper, unlocked, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED)
            }
        }

        override fun onDestroy() {
            handler.removeCallbacks(frame)
            runCatching { unregisterReceiver(unlocked) }
            super.onDestroy()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                checkPhone()
                load()
                drawFrame()
            } else {
                handler.removeCallbacks(frame)
            }
        }

        private fun now() = (SystemClock.uptimeMillis() - start) / 1000f

        /** Locked or not, charging, the battery and the notification count: about once a second. */
        private fun checkPhone() {
            checkedAt = SystemClock.uptimeMillis()
            val locked = !isPreview && runCatching {
                getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
            }.getOrDefault(false)
            runCatching {
                val bm = getSystemService(BatteryManager::class.java)
                charging = bm?.isCharging == true
                battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: battery
            }
            buddy.observe(now(), locked, NotificationCounts.counts.value.values.sum())
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) {
            // Home screens that page their wallpaper slide the sky a little.
            pan = xOffset * 2f - 1f
        }

        /** Settings, the buddy's stage and the cached weather: read when shown and once a minute, not every frame. */
        private fun load() {
            settings = Prefs(this@AetherWallpaper).loadSettings()
            stage = JournalStore.load(this@AetherWallpaper).stage
            val real = if (wantsRealWeather(settings)) WeatherRepo(this@AetherWallpaper).cached() else null
            weather = shownWeather(settings, real, currentHour().toInt())
            loadedAt = SystemClock.uptimeMillis()
            // A new theme gives the phone new colours. Only while the lock screen is up: the
            // phone may restyle itself from them, and that shouldn't land in the middle of an app.
            if (colorsFor == null) {
                colorsFor = settings.theme
            } else if (colorsFor != settings.theme && buddy.locked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                colorsFor = settings.theme
                runCatching { notifyColorsChanged() }
            }
        }

        /** The world's colours for the phone: the accent leads, then the glow and the sky. Steady through the day. */
        @RequiresApi(Build.VERSION_CODES.O_MR1)
        override fun onComputeColors(): WallpaperColors {
            val p = wallpaperSky(colorsFor ?: settings.theme, 12f)
            return WallpaperColors(
                android.graphics.Color.valueOf(p.accent.toArgb()),
                android.graphics.Color.valueOf(p.glow1.toArgb()),
                android.graphics.Color.valueOf(p.skyBottom.toArgb()),
            )
        }

        private var lastPose: WallpaperBuddy.Pose? = null

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val d = resources.displayMetrics.density
                val x = (lastPose?.x ?: 0.5f) * width
                if (abs(event.x - x) < 50f * d && event.y > height * 0.78f) buddy.tap(now())
            }
        }

        private fun drawFrame() {
            handler.removeCallbacks(frame)
            if (!visible) return
            if (SystemClock.uptimeMillis() - checkedAt > 1_000L) checkPhone()
            if (SystemClock.uptimeMillis() - loadedAt > 60_000L) load()
            val holder = surfaceHolder
            val canvas = runCatching { holder.lockCanvas() }.getOrNull() ?: return
            try {
                val t = now()
                val d = resources.displayMetrics.density
                val s = settings
                val hour = currentHour()
                val palette = wallpaperSky(s.theme, hour)
                val material = IconLook.from(s).material ?: Materials.LiquidChrome
                val pose = buddy.frame(t, hour, charging)
                lastPose = pose
                OffScreen.draw(canvas, width, height, d) {
                    drawSky(sky, t, palette, Offset(pan, 0f), moteAmount(s.motes, palette))
                    weather?.let { drawWeather(it, t, seeds) }
                    // Over the home screen Aether draws its own overlays (and other launchers
                    // shouldn't get them unasked); behind the lock they're the world's.
                    if (buddy.locked) lockOverlays(s).forEach { drawScreenFx(it, fxSeeds, t, palette, material) }
                    if (s.buddy) {
                        drawBuddyAt(
                            s.buddySpecies, s.buddyArt, material, pose.x * width, height - 64f * d - pose.hop * 60f * d, t, palette.accent,
                            scale = 1.3f, walking = pose.walking, facing = pose.facing,
                            napping = pose.napping, charging = pose.charging, battery = battery, stage = stage, happy = pose.happy,
                        )
                    }
                }
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
            // About 30 frames a second while visible; nothing at all when it isn't.
            handler.postDelayed(frame, 33L)
        }
    }
}
