package com.akitech.akifiles.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** M1 dashboard UX regression coverage for first-run and scan-in-progress states. */
@RunWith(AndroidJUnit4::class)
class UniversalStorageDashboardM1Test {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun firstRunDashboardExplainsEmptyStorageAndAvailableActions() {
        composeRule.setContent {
            MaterialTheme {
                AppDashboardPage(
                    onNavigate = {},
                    locations = emptyList(),
                    statistics = null,
                    loading = false,
                    onRefresh = {},
                    onOpenCategory = {},
                    onOpenStorageAnalysis = {},
                    onOpenStorageLocation = {},
                    onOpenRecentFile = {},
                    onOpenWithFile = {}
                )
            }
        }

        composeRule.onNodeWithText("AKI FILES").assertIsDisplayed()
        composeRule.onNodeWithText("No storage devices discovered").assertIsDisplayed()
        composeRule.onNodeWithText("Open Storage to grant access or add a folder.").assertIsDisplayed()
        composeRule.onNodeWithText("Analysis not run yet").assertIsDisplayed()
        composeRule.onNodeWithText("BROWSE FILES").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun dashboardClearlyLabelsActiveStorageScan() {
        composeRule.setContent {
            MaterialTheme {
                AppDashboardPage(
                    onNavigate = {},
                    locations = emptyList(),
                    statistics = null,
                    loading = true,
                    onRefresh = {},
                    onOpenCategory = {},
                    onOpenStorageAnalysis = {},
                    onOpenStorageLocation = {},
                    onOpenRecentFile = {},
                    onOpenWithFile = {}
                )
            }
        }

        composeRule.onNodeWithText("Scanning accessible storage…").assertIsDisplayed()
    }
}
