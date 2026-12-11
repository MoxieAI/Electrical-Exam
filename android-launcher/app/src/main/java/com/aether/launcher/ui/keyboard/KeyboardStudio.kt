package com.aether.launcher.ui.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Chrome Keys' own settings page, with a keyboard to try it on. */
object KeyboardStudio {
    /** The keyboard's gear asked for this page; the launcher opens it and clears this. */
    var requested by mutableStateOf(false)
}
