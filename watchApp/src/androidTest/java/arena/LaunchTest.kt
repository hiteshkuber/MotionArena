package arena

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchTest {
    @get:Rule val rule = createAndroidComposeRule<arena.watch.MainActivity>()

    @Test
    fun launch() {
        rule.onNodeWithText("MOTION ARENA").assertExists()
    }
}
