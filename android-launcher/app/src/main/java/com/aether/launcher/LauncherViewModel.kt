package com.aether.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.launcher.data.AppInfo
import com.aether.launcher.data.AppRepository
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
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
    private val favoriteKeys = MutableStateFlow(savedFavorites.orEmpty())
    private val dockKeys = MutableStateFlow(prefs.dock().orEmpty())

    override val favorites: StateFlow<List<AppInfo>> = combine(_apps, favoriteKeys, ::resolve)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    override val dock: StateFlow<List<AppInfo>> = combine(_apps, dockKeys, ::resolve)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _settings = MutableStateFlow(prefs.loadSettings())
    override val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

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
                favoriteKeys.value = home
                prefs.setDock(dock)
                prefs.setFavorites(home)
                layoutSeeded = true
            }
        }
    }

    override fun toggleFavorite(app: AppInfo): String? {
        val keys = favoriteKeys.value
        val updated = when {
            app.key in keys -> keys - app.key
            keys.size >= AppRepository.MAX_HOME -> return "Home screen is full. Unpin an app first."
            else -> keys + app.key
        }
        favoriteKeys.value = updated
        prefs.setFavorites(updated)
        return null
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
