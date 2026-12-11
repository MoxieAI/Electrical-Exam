package com.aether.launcher

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.ui.LauncherScreen
import com.aether.launcher.ui.buddy.Dice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Hold the buddy and the command ring opens over it, whatever free will had it doing: skating,
 * hopping, mid-trick in the air, near either edge of the screen. Each seed gives the buddy
 * different whims; these include every one that used to lose the ring (the buddy hopped out
 * from under the finger, or the ring's end bubble opened under it and letting go picked it).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class BuddyHoldTest(private val seed: Long) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "seed {0}")
        fun seeds() = listOf(1L, 2L, 5L, 11L, 13L, 18L, 21L, 28L, 33L, 38L).map { arrayOf<Any>(it) }
    }

    @get:Rule
    val compose = createComposeRule()

    private fun advance(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    @Test
    fun holdingAlwaysOpensTheRing() {
        Dice.reset(seed)
        com.aether.launcher.ui.theme.fixedHour = 14f
        try {
            compose.mainClock.autoAdvance = false
            com.aether.launcher.ui.os.BootState.played = true
            val model = FakeModel(apps = FakeApps.all(), pageNames = listOf(listOf("Mail", "Calendar", "Photos")), dockNames = listOf("Phone", "Messages", "Browser", "Camera"))
            model.settings.value = LauncherSettings(quietHours = false)
            compose.setContent { LauncherScreen(model) }
            advance(1600)
            advance(2500)
            val buddy = compose.onNodeWithContentDescription("your buddy", substring = true)
            fun command(label: String) {
                val before = buddy.fetchSemanticsNode().boundsInRoot
                buddy.performTouchInput { down(center) }
                advance(700)
                buddy.performTouchInput { up() }
                advance(400)
                val n = compose.onAllNodesWithContentDescription("$label command").fetchSemanticsNodes().size
                if (n != 1) {
                    throw AssertionError("seed $seed: no ring for $label; the buddy was at $before, then ${buddy.fetchSemanticsNode().boundsInRoot}")
                }
                compose.onNodeWithContentDescription("$label command").performClick()
                advance(400)
            }
            command("Sit")
            advance(800)
            command("Speak")
            advance(300)
            command("Roll")
            advance(5200)
            command("Trick")
            advance(1300)
            command("Nap")
            advance(1500)
            // A tap calls the nap off and leaves no ring behind.
            buddy.performClick()
            advance(800)
            compose.onAllNodesWithContentDescription("Sit command").assertCountEquals(0)
        } finally {
            com.aether.launcher.ui.theme.fixedHour = null
            Dice.reset()
        }
    }
}
