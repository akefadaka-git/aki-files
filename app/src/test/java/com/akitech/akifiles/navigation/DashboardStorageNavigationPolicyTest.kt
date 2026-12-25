package com.akitech.akifiles.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardStorageNavigationPolicyTest {
    @Test
    fun opensTheExactMountedReadableRootDirectly() {
        assertEquals(
            DashboardStorageAction.OPEN_ROOT,
            DashboardStorageNavigationPolicy.resolve(
                hasRoot = true, hasRootUri = true, mounted = true, needsUserGrant = false,
                isInternal = true, requiresAllFilesAccess = true, allFilesAccessGranted = true
            )
        )
    }

    @Test
    fun requestsFolderSelectionForUnavailableExternalLocation() {
        assertEquals(
            DashboardStorageAction.PICK_FOLDER,
            DashboardStorageNavigationPolicy.resolve(
                hasRoot = false, hasRootUri = false, mounted = false, needsUserGrant = true,
                isInternal = false, requiresAllFilesAccess = true, allFilesAccessGranted = false
            )
        )
    }

    @Test
    fun requestsAndroidAllFilesAccessForLockedInternalStorage() {
        assertEquals(
            DashboardStorageAction.REQUEST_ALL_FILES_ACCESS,
            DashboardStorageNavigationPolicy.resolve(
                hasRoot = true, hasRootUri = true, mounted = true, needsUserGrant = true,
                isInternal = true, requiresAllFilesAccess = true, allFilesAccessGranted = false
            )
        )
    }
}
