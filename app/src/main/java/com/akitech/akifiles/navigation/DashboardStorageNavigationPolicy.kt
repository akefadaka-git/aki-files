package com.akitech.akifiles.navigation

enum class DashboardStorageAction {
    OPEN_ROOT,
    REQUEST_ALL_FILES_ACCESS,
    PICK_FOLDER
}

/**
 * Selects the safe next action for a dashboard storage-location tap.
 * A root is opened directly only when it is mounted and already readable.
 */
object DashboardStorageNavigationPolicy {
    fun resolve(
        hasRoot: Boolean,
        hasRootUri: Boolean,
        mounted: Boolean,
        needsUserGrant: Boolean,
        isInternal: Boolean,
        requiresAllFilesAccess: Boolean,
        allFilesAccessGranted: Boolean
    ): DashboardStorageAction = when {
        hasRoot && hasRootUri && mounted && !needsUserGrant -> DashboardStorageAction.OPEN_ROOT
        !isInternal && (!hasRoot || needsUserGrant || !mounted) -> DashboardStorageAction.PICK_FOLDER
        requiresAllFilesAccess && !allFilesAccessGranted -> DashboardStorageAction.REQUEST_ALL_FILES_ACCESS
        else -> DashboardStorageAction.PICK_FOLDER
    }
}
