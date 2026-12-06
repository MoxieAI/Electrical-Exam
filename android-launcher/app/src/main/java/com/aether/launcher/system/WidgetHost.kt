package com.aether.launcher.system

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.edit

/**
 * Hosts other apps' home-screen widgets on Aether's first page. Adding one follows Android's
 * steps: ask for an id, get permission to bind it (a system dialog the first time for each
 * app), let the widget set itself up if it wants to, then keep its id. Removing deletes it.
 */
class WidgetHost private constructor(context: Context) {
    private val app = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(app)
    private val host = AppWidgetHost(app, HOST_ID)
    private val prefs = app.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    /** Widget ids on the home screen, top to bottom. */
    val ids = mutableStateListOf<Int>().apply { addAll(load()) }

    private var pending = -1

    sealed interface Next {
        /** Show the system's "allow Aether to create widgets" dialog. */
        data class Bind(val intent: Intent) : Next
        /** The widget wants to be set up first: call [configure] from the activity. */
        data class Configure(val id: Int) : Next
        data object Added : Next
        data class Failed(val why: String) : Next
    }

    fun start() { runCatching { host.startListening() } }
    fun stop() { runCatching { host.stopListening() } }

    fun providers(): List<AppWidgetProviderInfo> = runCatching { manager.installedProviders }.getOrDefault(emptyList())
        .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }

    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    fun label(info: AppWidgetProviderInfo): String = runCatching { info.loadLabel(app.packageManager) }.getOrNull() ?: info.provider.className.substringAfterLast('.')

    fun appLabel(info: AppWidgetProviderInfo): String = runCatching {
        app.packageManager.getApplicationLabel(app.packageManager.getApplicationInfo(info.provider.packageName, 0)).toString()
    }.getOrDefault(info.provider.packageName)

    fun createView(context: Context, id: Int): AppWidgetHostView = host.createView(context, id, info(id))

    /** Starts adding the widget from [info]. */
    fun begin(info: AppWidgetProviderInfo): Next {
        cancel()
        val id = runCatching { host.allocateAppWidgetId() }.getOrElse { return Next.Failed("Couldn't make room for that widget") }
        pending = id
        val bound = runCatching { manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) }.getOrDefault(false)
        if (bound) return afterBind()
        return Next.Bind(
            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
        )
    }

    /** The bind dialog closed. */
    fun bound(ok: Boolean): Next = if (ok && pending != -1) afterBind() else {
        cancel()
        Next.Failed("Widget not added")
    }

    private fun afterBind(): Next {
        val id = pending
        val info = info(id) ?: return Next.Failed("That widget isn't available").also { cancel() }
        val optional = Build.VERSION.SDK_INT >= 31 && (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
        return if (info.configure != null && !optional) Next.Configure(id) else add(id)
    }

    /** Opens the widget's own setup screen; the result comes back to the activity. */
    fun configure(activity: Activity, id: Int): Boolean = runCatching {
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, REQUEST_CONFIGURE, null)
        true
    }.getOrDefault(false)

    /** The widget's setup screen closed. */
    fun configured(ok: Boolean): Next = if (ok && pending != -1) add(pending) else {
        cancel()
        Next.Failed("Widget not added")
    }

    private fun add(id: Int): Next {
        pending = -1
        if (id !in ids) ids.add(id)
        save()
        return Next.Added
    }

    fun cancel() {
        if (pending != -1) runCatching { host.deleteAppWidgetId(pending) }
        pending = -1
    }

    fun remove(id: Int) {
        ids.remove(id)
        runCatching { host.deleteAppWidgetId(id) }
        save()
    }

    fun move(id: Int, by: Int) {
        val i = ids.indexOf(id)
        if (i < 0) return
        val j = (i + by).coerceIn(0, ids.lastIndex)
        if (i == j) return
        ids.removeAt(i)
        ids.add(j, id)
        save()
    }

    private fun load(): List<Int> = prefs.getString(KEY, "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }

    private fun save() = prefs.edit { putString(KEY, ids.joinToString(",")) }

    companion object {
        const val HOST_ID = 0x4E7
        const val REQUEST_CONFIGURE = 0x4E8
        private const val KEY = "ids"

        // Holds only the application context (see [app]), which lives as long as the process: no leak.
        @SuppressLint("StaticFieldLeak")
        @Volatile private var instance: WidgetHost? = null

        fun get(context: Context): WidgetHost = instance ?: synchronized(this) {
            instance ?: WidgetHost(context).also { instance = it }
        }
    }
}
