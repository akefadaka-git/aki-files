package com.akitech.akifiles.ui

import com.akitech.akifiles.navigation.AppDestination

import org.junit.Assert.assertEquals
import org.junit.Test

class BackNavigationPolicyTest {
    @Test fun storageHomeIsTheInitialDestination() {
        assertEquals(AppDestination.STORAGE, initialAppDestination())
    }

    private fun action(
        overlay: Boolean = false,
        selection: Boolean = false,
        discovery: Boolean = false,
        statistics: Boolean = false,
        parent: Boolean = false,
        storageRoot: Boolean = false
    ) = resolveBackNavigationAction(overlay, selection, discovery, statistics, parent, storageRoot)

    @Test fun overlayIsDismissedBeforeOtherNavigation() {
        assertEquals(BackNavigationAction.DISMISS_OVERLAY, action(overlay = true, selection = true, parent = true))
    }

    @Test fun selectionIsClearedBeforeLeavingFolder() {
        assertEquals(BackNavigationAction.CLEAR_SELECTION, action(selection = true, parent = true))
    }

    @Test fun discoveryAndStatisticsReturnBeforeFolderNavigation() {
        assertEquals(BackNavigationAction.EXIT_GLOBAL_DISCOVERY, action(discovery = true, parent = true))
        assertEquals(BackNavigationAction.EXIT_STATISTICS, action(statistics = true, parent = true))
    }

    @Test fun nestedFolderNavigatesToParent() {
        assertEquals(BackNavigationAction.NAVIGATE_UP, action(parent = true, storageRoot = true))
    }

    @Test fun storageRootReturnsToStorageHomeBeforeAppExit() {
        assertEquals(BackNavigationAction.RETURN_TO_STORAGE_HOME, action(storageRoot = true))
    }

    @Test fun onlyAppRootAllowsSystemExit() {
        assertEquals(BackNavigationAction.EXIT_APP, action())
    }
}
