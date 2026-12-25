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

        composeRule.onNodeWithText("Your storage, clearly organized").assertIsDisplayed()
        composeRule.onNodeWithText("No storage locations are available yet. Refresh discovery or review Android storage access.").assertIsDisplayed()
        composeRule.onNodeWithText("Storage analysis is not available yet").assertIsDisplayed()
        composeRule.onNodeWithText("QUICK ACCESS").performScrollTo().assertIsDisplayed()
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
