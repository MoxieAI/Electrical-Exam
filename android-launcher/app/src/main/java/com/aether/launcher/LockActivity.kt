package com.aether.launcher

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Prefs
import com.aether.launcher.system.NotificationCenter
import com.aether.launcher.ui.AetherLook
import com.aether.launcher.ui.lock.LockScreen

/**
 * Aether's lock screen, shown over the phone's own lock when the screen goes off (Aether's
 * accessibility service brings it up; see [com.aether.launcher.system.AetherAccessService]).
 * It never replaces the phone's lock: swiping up asks Android to dismiss its lock, which shows
 * the PIN, pattern or fingerprint prompt when there is one. Back does nothing here, so the
 * only way past is the phone's own. Unlocking any other way (a fingerprint on the sensor, a
 * face) closes it too.
 */
class LockActivity : ComponentActivity() {
    private var settings by mutableStateOf(LauncherSettings())
    private var resets by mutableIntStateOf(0)
    private var closing = false

    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) close()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        showOverLock()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 34) overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
        // Back never skips the phone's lock.
        onBackPressedDispatcher.addCallback(this) { resets++ }
        // Sent only by the system, when the phone's own lock lets you in.
        ContextCompat.registerReceiver(this, unlocked, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_EXPORTED)
        settings = Prefs(this).loadSettings()
        setContent {
            AetherLook(settings) {
                LockScreen(settings, onUnlock = ::unlock, onCamera = ::camera, resets = resets)
            }
        }
    }

    /** Brought up again while it was still here (another screen-off): fresh settings, slid back down. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        settings = Prefs(this).loadSettings()
        resets++
    }

    @Suppress("DEPRECATION")
    private fun showOverLock() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
    }

    /**
     * Past the lock: the phone's own lock asks for your PIN or fingerprint if it has one. Once
     * you're in, [open] (an app whose bubble you tapped) opens. Backing out of the phone's
     * prompt slides Aether's lock screen back down.
     */
    internal fun unlock(open: String?) {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard?.isKeyguardLocked != true) {
            open?.let(::openApp)
            close()
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    open?.let(::openApp)
                    close()
                }

                override fun onDismissCancelled() {
                    resets++
                }

                override fun onDismissError() {
                    resets++
                }
            },
        )
    }

    /** The camera; over the lock, the phone's locked camera, which can't see your photos. */
    internal fun camera() {
        val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val action = if (locked) MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        runCatching { startActivity(Intent(action)) }
    }

    /** The app's newest notification if it has one, otherwise the app itself. */
    private fun openApp(pkg: String) {
        val card = NotificationCenter.cards.value.filter { it.packageName == pkg }.maxByOrNull { it.time }
        if (card != null && NotificationCenter.open(this, card)) return
        packageManager.getLaunchIntentForPackage(pkg)?.let { runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    private fun close() {
        if (closing) return
        closing = true
        finish()
        if (Build.VERSION.SDK_INT < 34) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlocked) }
        super.onDestroy()
    }

    companion object {
        /** On a call, or ringing: the phone's call screen stays in front, so no lock screen. */
        fun inCall(context: Context): Boolean {
            val mode = context.getSystemService(AudioManager::class.java)?.mode ?: return false
            return mode != AudioManager.MODE_NORMAL
        }

        /** Brings the lock screen up, unless a call is on. Returns true if it was asked to show. */
        fun show(context: Context): Boolean {
            if (inCall(context)) return false
            val intent = Intent(context, LockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            return runCatching { context.startActivity(intent) }.isSuccess
        }
    }
}
