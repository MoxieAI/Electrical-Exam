package com.aether.launcher

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aether.launcher.data.CardSkin
import com.aether.launcher.ui.overlay.drawSkin
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Crashes seen on real phones, kept from coming back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CrashGuardTest {
    /**
     * 0.10.0 crashed opening the notification center on the Holi card: a notification's key can
     * hash to a negative number, and a negative number % 6 picked color -5.
     */
    @Test
    fun everyNotificationCardDrawsForAnyNotification() {
        val bitmap = ImageBitmap(360, 140)
        val canvas = Canvas(bitmap)
        val scope = CanvasDrawScope()
        val seeds = listOf(Int.MIN_VALUE, -2_000_000_011, -5, -1, 0, 7, 11, Int.MAX_VALUE)
        CardSkin.entries.forEach { skin ->
            seeds.forEach { seed ->
                scope.draw(Density(2f), LayoutDirection.Ltr, canvas, Size(360f, 140f)) { drawSkin(skin, Color(0xFF7CF6FF), seed) }
            }
        }
    }

    /** Every list picked from in turn (colors, words, glyphs) is picked with mod, which is never negative. */
    @Test
    fun noListIsIndexedWithARemainderThatCanGoNegative() {
        val risky = Regex("""(\b[A-Za-z_][\w.]*)\[[^\[\]\n]+ % \1\.size\]""")
        val found = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                if (risky.containsMatchIn(line) && !line.contains("+ ${risky.find(line)!!.groupValues[1]}.size)")) "${f.name}:${i + 1}: ${line.trim()}" else null
            }
        }.toList()
        assertTrue(found.joinToString("\n"), found.isEmpty())
    }
}
