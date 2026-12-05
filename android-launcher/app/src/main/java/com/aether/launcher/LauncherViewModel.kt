package com.aether.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppRepository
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

    init {
        reload(delayMs = 0)
        repo.startWatching { packageName ->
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
