package io.appfactory.packstride

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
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
    fun proGate_unlocksViaSubscriptionScreenAndRelocksInDeveloperPreview() {
        composeRule.setContent {
            PackStrideTheme(darkTheme = true, dynamicColor = false) {
                AppRoot()
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("3-Season Overnight Hike").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("topbar_tier_badge").assertTextEquals("FREE")

        // Navigate to Tools in Free tier -> shows Pro Gate
        composeRule.onNodeWithTag("nav_toolbox").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()

        // Tap Pro Gate button -> opens SubscriptionScreen -> activate Pro plan -> navigate back
        composeRule.onNodeWithTag("btn_unlock_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Subscription & Plan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Subscription & Plan").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_activate_pro_plan").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("ACTIVE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_subscription_back").performClick()

        // Back on Toolbox -> TopAppBar shows PRO and Airline Validator is unlocked
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Lufthansa (LH)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("topbar_tier_badge").assertTextEquals("PRO")
        composeRule.onNodeWithText("Lufthansa (LH)").assertIsDisplayed()

        // Navigate to Settings -> expand Developer Preview -> toggle switch_pro_preview off
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("section_developer_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("section_developer_preview").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("switch_pro_preview").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Free Tier Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Free Tier Active").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_tier_badge").assertTextEquals("FREE")

        // Return to Toolbox -> Pro Gate re-locked cleanly
        composeRule.onNodeWithTag("nav_toolbox").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_rendersAtLargeFontScaleAndOpensSubscriptionAndPrivacyDialogs() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.5f),
            ) {
                PackStrideTheme(darkTheme = false, dynamicColor = false) {
                    AppRoot()
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("3-Season Overnight Hike").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("App Preferences").fetchSemanticsNodes().isNotEmpty()
        }

        // Open SubscriptionScreen from Settings at 1.5x font scale
        composeRule.onNodeWithTag("btn_manage_plan").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Subscription & Plan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Subscription & Plan").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_subscription_back").performClick()

        // Open Privacy Policy dialog from Settings at 1.5x font scale
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithTag("btn_privacy_policy").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_privacy_policy").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Offline-First Guarantee").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Offline-First Guarantee").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Offline-First Guarantee").fetchSemanticsNodes().isEmpty()
        }
    }
}
