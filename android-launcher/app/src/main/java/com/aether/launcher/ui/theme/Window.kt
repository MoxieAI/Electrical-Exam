package com.aether.launcher.ui.theme

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * The size of the window Aether draws in, in dp. It follows the window itself (rotation,
 * a foldable opening, split screen) rather than the phone's configuration. In the moment
 * before the window has a size, it falls back to the screen size, so a sheet sized from it
 * never starts out 0 tall.
 */
@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun windowSizeDp(): DpSize {
    val px = LocalWindowInfo.current.containerSize
    val conf = LocalConfiguration.current
    return with(LocalDensity.current) {
        DpSize(
            if (px.width > 0) px.width.toDp() else conf.screenWidthDp.dp,
            if (px.height > 0) px.height.toDp() else conf.screenHeightDp.dp,
        )
    }
}
