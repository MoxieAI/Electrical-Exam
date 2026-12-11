package com.aether.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aether.launcher.system.AetherWidgets
import com.aether.launcher.system.Inbox
import com.aether.launcher.system.WidgetHost
import com.aether.launcher.ui.LauncherScreen
import com.aether.launcher.ui.keyboard.KeyboardStudio

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent { LauncherScreen(viewModel) }
        if (savedInstanceState == null) {
            Inbox.from(intent)?.let { Inbox.incoming.value = it }
            opens(intent)
        }
    }

    /** Chrome Keys' gear asks for its settings. */
    private fun opens(intent: Intent): Boolean {
        if (intent.getStringExtra(EXTRA_OPEN) != OPEN_KEYBOARD) return false
        intent.removeExtra(EXTRA_OPEN)
        KeyboardStudio.requested = true
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Inbox.from(intent)?.let {
            Inbox.incoming.value = it
            return
        }
        if (opens(intent)) return
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }

    override fun onStart() {
        super.onStart()
        WidgetHost.get(this).start()
    }

    override fun onStop() {
        WidgetHost.get(this).stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
        // Aether's own widgets on other home screens pick up the buddy's latest mood.
        window.decorView.postDelayed({ AetherWidgets.refreshAll(this) }, 1500L)
    }

    /** A hosted widget's own setup screen closed. */
    @Deprecated("AppWidgetHost only reports configuration through onActivityResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetHost.REQUEST_CONFIGURE) WidgetHost.get(this).configured(resultCode == RESULT_OK)
    }

    companion object {
        /** An extra naming a page to open: [OPEN_KEYBOARD]. */
        const val EXTRA_OPEN = "com.aether.launcher.extra.OPEN"
        const val OPEN_KEYBOARD = "keyboard"
    }
}
