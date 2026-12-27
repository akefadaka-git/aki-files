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
        picker: Boolean = false,
        storageRoot: Boolean = false
    ) = resolveBackNavigationAction(overlay, selection, discovery, statistics, parent, picker, storageRoot)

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

    @Test fun nestedFolderBackNavigatesToParentBeforeCancellingPicker() {
        assertEquals(BackNavigationAction.NAVIGATE_UP, action(parent = true, picker = true, storageRoot = true))
    }

    @Test fun pickerBackCancelsAtStorageRootAndStorageHome() {
        assertEquals(BackNavigationAction.CANCEL_FILE_PICKER, action(picker = true, storageRoot = true))
        assertEquals(BackNavigationAction.CANCEL_FILE_PICKER, action(picker = true))
    }

    @Test fun activeSelectionIsClearedBeforePickerCancellation() {
        assertEquals(BackNavigationAction.CLEAR_SELECTION, action(selection = true, picker = true, storageRoot = true))
    }

    @Test fun storageRootReturnsToStorageHomeBeforeAppExit() {
        assertEquals(BackNavigationAction.RETURN_TO_STORAGE_HOME, action(storageRoot = true))
    }

    @Test fun onlyAppRootAllowsSystemExit() {
        assertEquals(BackNavigationAction.EXIT_APP, action())
    }
}
