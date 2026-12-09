package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Transferências", context.getString(R.string.app_name))
    }

    @Test
    fun `app launches past splash onboarding dashboard conference and settings without crashing`() {
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithTag("onboarding_continue_button").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("onboarding_continue_button")
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("dashboard_go_conference_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_go_conference_btn")
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("screen_conference").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitUntil(timeoutMillis = 4_000L) {
            composeRule.onAllNodesWithTag("screen_reports").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitUntil(timeoutMillis = 4_000L) {
            composeRule.onAllNodesWithTag("screen_history").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 4_000L) {
            composeRule.onAllNodesWithTag("open_sound_settings_btn").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("open_sound_settings_btn")
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 4_000L) {
            composeRule.onAllNodesWithTag("test_beep_not_found_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("test_beep_not_found_btn")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("sound_settings_back_btn").performClick()
    }
}
