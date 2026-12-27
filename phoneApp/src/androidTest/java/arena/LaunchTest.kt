package arena

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchTest {
    @get:Rule val rule = createAndroidComposeRule<arena.phone.MainActivity>()

    @Test
    fun launch() {
        rule.waitUntil(12000) {
            rule.onAllNodesWithText("Fight", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Phone Test Mode").performScrollTo().performClick()
        rule.onNodeWithText("Start match").performClick()
        rule.waitForIdle()
        if (rule.onAllNodesWithText("I’m ready").fetchSemanticsNodes().isNotEmpty())
            rule.onNodeWithText("I’m ready").performScrollTo().performClick()
        rule.onNodeWithText("Jab").assertExists()
        rule.onNodeWithText("Ⅱ  Pause").performClick()
        rule.onNodeWithText("Resume").assertExists()
    }
}
