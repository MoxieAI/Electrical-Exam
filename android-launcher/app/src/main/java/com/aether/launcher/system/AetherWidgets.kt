package com.aether.launcher.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.BatteryManager
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import com.aether.launcher.MainActivity
import com.aether.launcher.R
import com.aether.launcher.data.Growth
import com.aether.launcher.data.JournalStore
import com.aether.launcher.data.Prefs
import com.aether.launcher.ui.buddy.OffScreen
import com.aether.launcher.ui.buddy.drawBuddyAt
import com.aether.launcher.ui.buddy.drawLavaLamp
import com.aether.launcher.ui.buddy.label
import com.aether.launcher.ui.buddy.widgetCard
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.Materials
import com.aether.launcher.ui.theme.currentHour
import com.aether.launcher.ui.theme.paletteFor

/**
 * Aether's own home-screen widgets, for any launcher: the Buddy House (your buddy, its mood
 * and streak) and a lava lamp that fills with your battery. Both are drawn by the same code
 * as the app into a bitmap; they refresh every half hour and whenever Aether is opened.
 */
object AetherWidgets {
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        runCatching {
            BuddyWidget.update(context, mgr, mgr.getAppWidgetIds(ComponentName(context, BuddyWidget::class.java)))
            LavaWidget.update(context, mgr, mgr.getAppWidgetIds(ComponentName(context, LavaWidget::class.java)))
        }
    }

    internal fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    internal fun push(context: Context, mgr: AppWidgetManager, ids: IntArray, render: (Int, Int) -> Bitmap) {
        for (id in ids) {
            val opts = mgr.getAppWidgetOptions(id)
            val d = context.resources.displayMetrics.density
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160).coerceIn(80, 400)
            val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160).coerceIn(80, 400)
            // Keep bitmaps small: widgets travel over IPC.
            val k = minOf(d, 2.2f)
            val bmp = render((wDp * k).toInt(), (hDp * k).toInt())
            val views = RemoteViews(context.packageName, R.layout.widget_image).apply {
                setImageViewBitmap(R.id.widget_image, bmp)
                setOnClickPendingIntent(R.id.widget_image, openApp(context))
            }
            mgr.updateAppWidget(id, views)
        }
    }
}

class BuddyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = update(context, appWidgetManager, appWidgetIds)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle?) =
        update(context, appWidgetManager, intArrayOf(appWidgetId))

    companion object {
        fun update(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val s = Prefs(context).loadSettings()
            val j = JournalStore.load(context)
            val p = paletteFor(s.theme, currentHour())
            val m = IconLook.from(s).material ?: Materials.LiquidChrome
            AetherWidgets.push(context, mgr, ids) { w, h ->
                val k = w / 160f
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                    OffScreen.draw(bmp, k) {
                        widgetCard(p)
                        val dd = density
                        drawBuddyAt(s.buddySpecies, s.buddyArt, m, size.width / 2f, size.height - 34f * dd, 3f, p.accent, scale = 1.2f, stage = j.stage, fit = j.worn, napping = currentHour() < 6f)
                        label(s.buddySpecies.label, 12f * dd, 20f * dd, 13f, Color.White)
                        label("${Growth.stageNames[j.stage]} · feels ${j.needs.mood.lowercase()}", 12f * dd, 34f * dd, 9.5f, Color.White.copy(alpha = 0.7f), bold = false)
                        label("${j.streak} day streak · ${j.beads} beads", size.width / 2f, size.height - 12f * dd, 9.5f, p.accent, center = true)
                    }
                }
            }
        }
    }
}

class LavaWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = update(context, appWidgetManager, appWidgetIds)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle?) =
        update(context, appWidgetManager, intArrayOf(appWidgetId))

    companion object {
        fun update(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val bm = context.getSystemService(BatteryManager::class.java)
            val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 50
            val charging = bm?.isCharging == true
            val p = paletteFor(Prefs(context).loadSettings().theme, currentHour())
            AetherWidgets.push(context, mgr, ids) { w, h ->
                val k = w / 160f
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                    OffScreen.draw(bmp, k) {
                        widgetCard(p)
                        val dd = density
                        val wax = when {
                            level <= 15 -> Color(0xFFFF4A3D)
                            charging -> Color(0xFF5CFF8A)
                            else -> Color(0xFFFF7A2B)
                        }
                        drawLavaLamp(size.width * 0.34f, 14f * dd, size.height - 14f * dd, size.width * 0.36f, level / 100f, (System.currentTimeMillis() % 100_000L) / 1000f, wax, Color(0xFF2A1F45))
                        label("$level%", size.width * 0.62f, size.height * 0.5f, 26f, Color.White)
                        label(if (charging) "charging" else "battery", size.width * 0.62f, size.height * 0.5f + 16f * dd, 10f, Color.White.copy(alpha = 0.7f), bold = false)
                    }
                }
            }
        }
    }
}
