package io.appfactory.packstride

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.appfactory.packstride.ui.AppRoot
import io.appfactory.packstride.ui.theme.PackStrideTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PackStrideUiFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun darkTheme_rendersAndNavigatesBetweenTabsAndProToggle() {
        composeRule.setContent {
            PackStrideTheme(darkTheme = true, dynamicColor = false) {
                AppRoot()
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("3-Season Overnight Hike").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Tools in Free tier -> shows Pro Gate
        composeRule.onNodeWithTag("nav_toolbox").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()

        // Navigate to Settings and toggle Pro Preview ON
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Free Tier Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pro Preview Active").assertIsDisplayed()

        // Return to Tools -> Airline Validator is unlocked
        composeRule.onNodeWithTag("nav_toolbox").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Lufthansa (LH)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Lufthansa (LH)").assertIsDisplayed()

        // Downgrade Pro -> Free -> gracefully re-locks without losing trip data
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Free Tier Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_toolbox").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()
    }
}
