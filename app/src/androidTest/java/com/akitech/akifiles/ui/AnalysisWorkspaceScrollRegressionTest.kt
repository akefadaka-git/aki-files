package com.akitech.akifiles.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guards the Analysis DEVICE branch against nested vertical scroll containers.
 * The workspace owns scrolling; the embedded device page must remain
 * non-scrollable while still rendering its complete content in that viewport.
 */
@RunWith(AndroidJUnit4::class)
class AnalysisWorkspaceScrollRegressionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun embeddedDeviceIntelligenceRendersInsideScrollableAnalysisWorkspace() {
        composeRule.setContent {
            MaterialTheme {
                AnalysisWorkspacePage(
                    contentPadding = PaddingValues(),
                    locations = emptyList(),
                    currentFolder = null,
                    onOpenFile = {},
                    onOpenStorage = {}
                )
            }
        }

        composeRule.onNodeWithText("ANALYSIS WORKSPACE").assertIsDisplayed()
        composeRule.onNodeWithText("DEVICE INTELLIGENCE").assertExists()
        composeRule.onNodeWithText("Your device, measured").assertExists()
    }
}
