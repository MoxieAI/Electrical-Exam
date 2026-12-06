package com.aether.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.motion.LocalTilt
import com.aether.launcher.ui.motion.rememberAnimationTime
import com.aether.launcher.ui.motion.rememberTilt
import com.aether.launcher.ui.theme.IconLook
import com.aether.launcher.ui.theme.LocalIconLook
import com.aether.launcher.ui.theme.LocalTextFamily
import com.aether.launcher.ui.theme.textFamily

/**
 * The shared look for surfaces outside the home screen (the nightstand and the keyboard):
 * the same animation clock, material, motion and font, so everything matches.
 */
@Composable
fun AetherLook(settings: LauncherSettings, tilt: Boolean = false, content: @Composable () -> Unit) {
    val time = rememberAnimationTime()
    val look = remember(settings) { IconLook.from(settings) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val family = remember(settings.textFont, settings.textFace) { textFamily(settings.textFont, settings.textFace, context.filesDir) }
    val tiltState = if (tilt) rememberTilt(true) else remember { mutableStateOf(Offset.Zero) }
    CompositionLocalProvider(
        LocalAnimTime provides time,
        LocalTilt provides tiltState,
        LocalIconLook provides look,
        LocalTextFamily provides family,
        content = content,
    )
}
