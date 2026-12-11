package com.aether.launcher.system

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import androidx.compose.ui.geometry.Offset
import com.aether.launcher.data.JournalStore
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
import com.aether.launcher.data.shownWeather
import com.aether.launcher.data.wantsRealWeather
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.fx.SkyAssets
import com.aether.launcher.ui.fx.drawSky
import com.aether.launcher.ui.fx.drawWeather
import com.aether.launcher.ui.fx.moteAmount
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Aether as a live wallpaper: the same animated sky, your theme, the real weather if it's on,
 * and your buddy strolling along the bottom, so it carries on behind any launcher and on the
 * lock screen. Tap near the buddy and it jumps. Pick "Aether sky" in the wallpaper picker.
 */
class AetherWallpaper : WallpaperService() {
    override fun onCreateEngine(): Engine = SkyEngine()

    private inner class SkyEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val sky = SkyAssets()
        private val seeds = Random(23).let { r -> List(90) { FloatArray(4) { r.nextFloat() } } }
        private val start = SystemClock.uptimeMillis()
        private var visible = false
        private var settings = LauncherSettings()
        private var stage = 1
        private var weather: com.aether.launcher.data.WeatherNow? = null
        private var loadedAt = 0L
        private var pan = 0f
        private var jumpAt = -10f
        private var width = 1
        private var height = 1
        private val frame = Runnable { drawFrame() }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                load()
                drawFrame()
            } else {
                handler.removeCallbacks(frame)
            }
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
        }

        private fun buddyX(t: Float) = width * (0.5f + 0.36f * sin(t * 0.09f))

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val t = (SystemClock.uptimeMillis() - start) / 1000f
                val d = resources.displayMetrics.density
                if (abs(event.x - buddyX(t)) < 50f * d && event.y > height * 0.78f) jumpAt = t
            }
        }

        private fun drawFrame() {
            handler.removeCallbacks(frame)
            if (!visible) return
            if (SystemClock.uptimeMillis() - loadedAt > 60_000L) load()
            val holder = surfaceHolder
            val canvas = runCatching { holder.lockCanvas() }.getOrNull() ?: return
            try {
                val t = (SystemClock.uptimeMillis() - start) / 1000f
                val d = resources.displayMetrics.density
                val s = settings
                val palette = paletteFor(s.theme, currentHour())
                val material = IconLook.from(s).material ?: Materials.LiquidChrome
                OffScreen.draw(canvas, width, height, d) {
                    drawSky(sky, t, palette, Offset(pan, 0f), moteAmount(s.motes, palette))
                    weather?.let { drawWeather(it, t, seeds) }
                    if (s.buddy) {
                        val x = buddyX(t)
                        val moving = cos(t * 0.09f)
                        val jt = t - jumpAt
                        val hop = if (jt in 0f..0.6f) sin(jt / 0.6f * Math.PI.toFloat()) * 60f * d else 0f
                        drawBuddyAt(
                            s.buddySpecies, s.buddyArt, material, x, height - 64f * d - hop, t, palette.accent,
                            scale = 1.3f, walking = abs(moving) > 0.15f && hop == 0f, facing = if (moving >= 0f) 1f else -1f,
                            napping = currentHour() < 6f, stage = stage,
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
