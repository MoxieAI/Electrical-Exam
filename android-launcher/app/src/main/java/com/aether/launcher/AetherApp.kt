package com.aether.launcher

import android.app.Application
import com.aether.launcher.system.CrashLog

class AetherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // First, so a crash anywhere (home, notifications, widgets) leaves a report behind.
        CrashLog.install(this)
    }
}
