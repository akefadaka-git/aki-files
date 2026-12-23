package com.akitech.akifiles.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceIntelligenceFormattingTest {
    @Test
    fun uptimeFormattingUsesDaysHoursAndMinutes() {
        assertEquals("2d 3h 4m", formatIntelligenceDuration(2L * 86_400_000L + 3L * 3_600_000L + 4L * 60_000L))
        assertEquals("5h 6m", formatIntelligenceDuration(5L * 3_600_000L + 6L * 60_000L))
        assertEquals("7m", formatIntelligenceDuration(7L * 60_000L))
    }

    @Test
    fun byteFormattingUsesBinaryUnits() {
        assertEquals("512 B", formatIntelligenceBytes(512L))
        assertEquals("1.0 KB", formatIntelligenceBytes(1024L))
        assertEquals("1.0 MB", formatIntelligenceBytes(1024L * 1024L))
    }

    @Test
    fun negativeDurationIsClampedToZero() {
        assertEquals("0m", formatIntelligenceDuration(-1L))
    }
}
