package com.aether.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppRepository
import com.aether.launcher.data.AppUsage
import com.aether.launcher.data.IconMaterial
import com.aether.launcher.data.Vip
import com.aether.launcher.system.PhoneEvent
import com.aether.launcher.system.PhoneEventKind
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.NotificationCounts
import com.aether.launcher.system.SystemActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application), LauncherModel {
    private val repo = AppRepository(application)
    private val prefs = Prefs(application)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    override val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val savedFavorites = prefs.favorites()
    private var layoutSeeded = savedFavorites != null
    private val savedLayers = prefs.layers()
    private var layersSeeded = savedLayers != null

    // [0] = main page, then one list per layer to the left (all MAX_LAYERS kept, even hidden ones).
    private val pageKeys = MutableStateFlow(
        listOf(savedFavorites.orEmpty()) + (savedLayers ?: List(AppRepository.MAX_LAYERS) { emptyList() }),
    )
    private val dockKeys = MutableStateFlow(prefs.dock().orEmpty())

    private val _settings = MutableStateFlow(prefs.loadSettings())
    override val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    override val pages: StateFlow<List<List<AppInfo>>> =
        combine(_apps, pageKeys, _settings) { apps, keys, s ->
            keys.take(1 + s.layers).map { resolve(apps, it) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    override val dock: StateFlow<List<AppInfo>> = combine(_apps, dockKeys, ::resolve)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val swipeKey = MutableStateFlow(prefs.swipeApp)
    override val swipeApp: StateFlow<AppInfo?> = combine(_apps, swipeKey) { apps, key ->
        key?.let { k -> apps.firstOrNull { it.key == k } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override val notifications: StateFlow<Map<String, Int>> = NotificationCounts.counts
    private val _notificationAccess = MutableStateFlow(NotificationCounts.hasAccess(application))
    override val notificationAccess: StateFlow<Boolean> = _notificationAccess.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(SystemActions.isDefaultLauncher(application))
    override val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _showSwipeHint = MutableStateFlow(!prefs.drawerOpenedOnce)
    override val showSwipeHint: StateFlow<Boolean> = _showSwipeHint.asStateFlow()

    private val _homePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val homePresses: SharedFlow<Unit> = _homePresses.asSharedFlow()

    private var loadJob: Job? = null
    private var pendingInstall: String? = null

    private val _packageEvents = MutableSharedFlow<PhoneEvent>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val packageEvents: SharedFlow<PhoneEvent> = _packageEvents.asSharedFlow()

    private val _appMaterials = MutableStateFlow(prefs.appMaterials())
    override val appMaterials: StateFlow<Map<String, IconMaterial>> = _appMaterials.asStateFlow()

    private val usage = MutableStateFlow(prefs.usage())
    override val shine: StateFlow<Map<String, Float>> = combine(_apps, usage) { apps, u -> computeShine(apps, u) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _vips = MutableStateFlow(prefs.vips())
    override val vips: StateFlow<List<Vip>> = _vips.asStateFlow()

    override fun setVips(list: List<Vip>) {
        _vips.value = list
        prefs.setVips(list)
    }

    private val _focusApps = MutableStateFlow(prefs.focusApps())
    override val focusApps: StateFlow<Set<String>> = _focusApps.asStateFlow()

    override fun toggleFocusApp(app: AppInfo) {
        val set = _focusApps.value.let { if (app.key in it) it - app.key else it + app.key }
        _focusApps.value = set
        prefs.setFocusApps(set)
    }

    private val _focusUntil = MutableStateFlow(prefs.focusUntil.takeIf { it > System.currentTimeMillis() } ?: 0L)
    override val focusUntil: StateFlow<Long> = _focusUntil.asStateFlow()

    override fun setFocus(minutes: Int?) {
        val until = if (minutes == null) 0L else System.currentTimeMillis() + minutes * 60_000L
        _focusUntil.value = until
        prefs.focusUntil = until
    }

    private val systemRecents = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val hiddenRecents = MutableStateFlow(prefs.hiddenRecents())

    override val recents: StateFlow<List<RecentApp>> =
        combine(_apps, usage, systemRecents, hiddenRecents) { apps, u, sys, hidden -> recentApps(apps, u, sys, hidden) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    override fun forgetRecent(key: String?) {
        val map = hiddenRecents.value.toMutableMap()
        map[key ?: ALL_RECENTS] = System.currentTimeMillis()
        // Once everything is cleared, the per-app entries before it don't matter.
        if (key == null) map.keys.retainAll(setOf(ALL_RECENTS))
        hiddenRecents.value = map
        prefs.setHiddenRecents(map)
    }

    override fun addSystemRecents(byPackage: Map<String, Long>) {
        systemRecents.value = byPackage
    }

    override fun setAppMaterial(app: AppInfo, material: IconMaterial?) {
        val map = _appMaterials.value.toMutableMap()
        if (material == null) map.remove(app.key) else map[app.key] = material
        _appMaterials.value = map
        prefs.setAppMaterials(map)
    }

    override fun onAppLaunched(app: AppInfo) {
        val map = usage.value.toMutableMap()
        val old = map[app.key]
        map[app.key] = AppUsage((old?.launches ?: 0) + 1, System.currentTimeMillis())
        usage.value = map
        prefs.setUsage(map)
    }

    companion object {
        const val ALL_RECENTS = "*"

        /**
         * The app switcher's list: apps opened from Aether, plus apps usage access saw in front,
         * newest first, minus ones you swiped away (until they're opened again).
         */
        fun recentApps(apps: List<AppInfo>, usage: Map<String, AppUsage>, system: Map<String, Long>, hidden: Map<String, Long>, max: Int = 16): List<RecentApp> {
            val times = HashMap<String, Long>()
            usage.forEach { (k, u) -> times[k] = u.lastMillis }
            if (system.isNotEmpty()) {
                // A package with several launchable activities counts once, on its first entry.
                val firstByPackage = apps.groupBy { it.packageName }.mapValues { it.value.first() }
                system.forEach { (pkg, t) ->
                    val app = firstByPackage[pkg] ?: return@forEach
                    if (t > (times[app.key] ?: 0L)) times[app.key] = t
                }
            }
            val all = hidden[ALL_RECENTS] ?: 0L
            return apps.mapNotNull { a ->
                val t = times[a.key] ?: return@mapNotNull null
                if (t <= all || t <= (hidden[a.key] ?: 0L)) null else RecentApp(a, t)
            }.sortedByDescending { it.lastMillis }.take(max)
        }
    }

    /**
     * Your most-used apps (opened in the last few days) gleam, the more the brighter. Once
     * tracking has run for two weeks, apps you haven't opened in three weeks tarnish.
     */
    private fun computeShine(apps: List<AppInfo>, u: Map<String, AppUsage>): Map<String, Float> {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val max = u.values.maxOfOrNull { it.launches } ?: 0
        val tracking = now - prefs.usageSince > 14 * day
        val out = HashMap<String, Float>()
        for (app in apps) {
            val use = u[app.key]
            when {
                use != null && now - use.lastMillis < 3 * day && max > 0 && use.launches * 4 >= max ->
                    out[app.key] = 0.4f + 0.6f * use.launches / max.toFloat()
                tracking && (use == null || now - use.lastMillis > 21 * day) -> out[app.key] = -0.7f
            }
        }
        return out
    }

    init {
        // The Google Fonts index, so share codes can carry library fonts.
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.aether.launcher.system.FontFiles.loadIndex(application) } }
        reload(delayMs = 0)
        if (prefs.usageSince == 0L) prefs.usageSince = System.currentTimeMillis()
        repo.startWatching { packageName, change ->
            // Removed: name it now, while it's still in the list.
            if (change < 0) {
                val label = _apps.value.firstOrNull { it.packageName == packageName }?.label
                if (label != null) _packageEvents.tryEmit(PhoneEvent(PhoneEventKind.UNINSTALL, label))
            }
            if (change > 0 && packageName != null) pendingInstall = packageName
            repo.invalidate(packageName)
            reload(delayMs = 250)
        }
    }

    private fun reload(delayMs: Long) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (delayMs > 0) delay(delayMs)
            val list = repo.loadApps()
            _apps.value = list
            pendingInstall?.let { pkg ->
                list.firstOrNull { it.packageName == pkg }?.let { _packageEvents.tryEmit(PhoneEvent(PhoneEventKind.INSTALL, it.label)) }
                pendingInstall = null
            }
            if (!layoutSeeded && list.isNotEmpty()) {
                val (dock, home) = repo.defaultLayout(list)
                dockKeys.value = dock
                setPage(0, home)
                prefs.setDock(dock)
                layoutSeeded = true
            }
            if (!layersSeeded && list.isNotEmpty()) {
                val taken = (pageKeys.value[0] + dockKeys.value).toSet()
                val layers = repo.defaultLayers(list, taken, AppRepository.MAX_LAYERS)
                pageKeys.value = listOf(pageKeys.value[0]) + layers
                prefs.setLayers(layers)
                layersSeeded = true
            }
        }
    }

    private fun capacity(page: Int) = if (page == 0) AppRepository.MAX_HOME else AppRepository.MAX_LAYER

    private fun pageName(page: Int) = if (page == 0) "Home" else "Layer $page"

    private fun setPage(page: Int, keys: List<String>) {
        pageKeys.value = pageKeys.value.toMutableList().also { it[page] = keys }
        if (page == 0) prefs.setFavorites(keys) else prefs.setLayers(pageKeys.value.drop(1))
    }

    override fun togglePin(app: AppInfo, page: Int): String? {
        val keys = pageKeys.value.getOrNull(page) ?: return "That page doesn't exist."
        val updated = when {
            app.key in keys -> keys - app.key
            keys.size >= capacity(page) -> return "${pageName(page)} is full. Unpin an app first."
            else -> keys + app.key
        }
        setPage(page, updated)
        return null
    }

    override fun moveToPage(app: AppInfo, from: Int, to: Int): String? {
        if (from == to) return null
        val target = pageKeys.value.getOrNull(to) ?: return "That page doesn't exist."
        if (app.key in target) {
            setPage(from, pageKeys.value[from] - app.key)
            return "Already on ${pageName(to)}"
        }
        if (target.size >= capacity(to)) return "${pageName(to)} is full."
        setPage(from, pageKeys.value[from] - app.key)
        setPage(to, target + app.key)
        return "Moved to ${pageName(to)}"
    }

    override fun setSwipeApp(app: AppInfo?) {
        swipeKey.value = app?.key
        prefs.swipeApp = app?.key
    }

    override fun shouldAskForHome(): Boolean {
        if (prefs.askedForHome || _isDefaultLauncher.value) return false
        prefs.askedForHome = true
        return true
    }

    override fun toggleDock(app: AppInfo): String? {
        val keys = dockKeys.value
        val updated = when {
            app.key in keys -> keys - app.key
            keys.size >= AppRepository.MAX_DOCK -> return "The dock holds ${AppRepository.MAX_DOCK} apps. Undock one first."
            else -> keys + app.key
        }
        dockKeys.value = updated
        prefs.setDock(updated)
        return null
    }

    override fun updateSettings(settings: LauncherSettings) {
        _settings.value = settings
        prefs.saveSettings(settings)
    }

    fun onHomePressed() {
        _homePresses.tryEmit(Unit)
    }

    override fun onResumed() {
        _isDefaultLauncher.value = SystemActions.isDefaultLauncher(getApplication())
        _notificationAccess.value = NotificationCounts.hasAccess(getApplication())
    }

    override fun onDrawerOpened() {
        if (_showSwipeHint.value) {
            _showSwipeHint.value = false
            prefs.drawerOpenedOnce = true
        }
    }

    override fun onCleared() {
        repo.stopWatching()
    }

    private fun resolve(apps: List<AppInfo>, keys: List<String>): List<AppInfo> {
        val byKey = apps.associateBy { it.key }
        return keys.mapNotNull { byKey[it] }
    }
}
