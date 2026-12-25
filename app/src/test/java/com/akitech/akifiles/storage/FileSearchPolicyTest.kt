package com.akitech.akifiles.storage

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSearchPolicyTest {
    @Test
    fun activeBrowserFilterIsBypassedWhileSearching() {
        assertFalse(FileSearchPolicy.shouldApplyBrowserFilter("report"))
        assertFalse(FileSearchPolicy.shouldApplyBrowserFilter("  photo "))
        assertTrue(FileSearchPolicy.shouldApplyBrowserFilter(""))
        assertTrue(FileSearchPolicy.shouldApplyBrowserFilter("   "))
    }

    @Test
    fun searchMatchesFileAndFolderNamesCaseInsensitively() {
        assertTrue(FileSearchPolicy.matchesName("Quarterly Report.pdf", "report"))
        assertTrue(FileSearchPolicy.matchesName("Photos", "PHOTOS"))
        assertFalse(FileSearchPolicy.matchesName("Music", "report"))
    }

    @Test
    fun blankSearchKeepsAllNames() {
        assertTrue(FileSearchPolicy.matchesName("anything.bin", ""))
        assertTrue(FileSearchPolicy.matchesName(null, ""))
    }
}
