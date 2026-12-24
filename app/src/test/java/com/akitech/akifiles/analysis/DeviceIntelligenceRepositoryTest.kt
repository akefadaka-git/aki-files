package com.akitech.akifiles.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceIntelligenceRepositoryTest {
    @Test
    fun usageRankingIsDescendingAndDeterministicForTies() {
        val items = listOf(
            AppUsageItem("pkg.z", "Zulu", 10_000L),
            AppUsageItem("pkg.b", "Beta", 20_000L),
            AppUsageItem("pkg.a", "Alpha", 20_000L),
            AppUsageItem("pkg.c", "Charlie", 1_000L)
        )

        assertEquals(
            listOf("pkg.a", "pkg.b", "pkg.z", "pkg.c"),
            DeviceIntelligenceRepository.rankUsage(items).map { it.packageName }
        )
    }

    @Test
    fun usedRamNeverBecomesNegativeWhenAndroidReportsMoreAvailableThanTotal() {
        val snapshot = DeviceIntelligenceSnapshot(
            capturedAtMillis = 100L,
            totalRamBytes = 100L,
            availableRamBytes = 120L,
            lowMemory = false,
            appProcessPssBytes = 1L,
            uptimeMillis = 1L,
            usageAccessGranted = false,
            usageWindowStartMillis = 0L,
            usageWindowEndMillis = 100L,
            appUsage = emptyList(),
            usageUnavailableReason = "Permission required"
        )

        assertEquals(0L, snapshot.usedRamBytes)
    }
}
