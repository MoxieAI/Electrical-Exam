package com.aether.launcher.data

import android.content.ComponentName
import android.content.pm.ShortcutInfo
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** One launchable activity, for one user profile (personal or work). */
@Immutable
data class AppInfo(
    /** Stable id: "package/class#userSerial". Used to persist the home and dock layout. */
    val key: String,
    val label: String,
    val packageName: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    /**
     * The app's glyph alone on a transparent background (its themed-icon or foreground layer),
     * used as a mask to pour chrome into. Null when the icon has no separable glyph; those
     * apps show their real icon framed in a chrome tile instead.
     */
    val glyph: ImageBitmap?,
    /** Vibrant color sampled from the icon; drives its glow ring and tap particles. */
    val accent: Color,
    val canUninstall: Boolean,
    /** What the app is for; picks its animated scene in cover flow and living icons. */
    val kind: AppKind = AppKind.OTHER,
)

/** An app shortcut ("New message", "Scan QR code", ...) shown in the long-press menu. */
@Immutable
data class ShortcutItem(
    val info: ShortcutInfo,
    val label: String,
    val icon: ImageBitmap?,
)
