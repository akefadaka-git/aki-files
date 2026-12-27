package com.akitech.akifiles.ui

internal enum class BackNavigationAction {
    DISMISS_OVERLAY,
    CLEAR_SELECTION,
    EXIT_GLOBAL_DISCOVERY,
    EXIT_STATISTICS,
    NAVIGATE_UP,
    CANCEL_FILE_PICKER,
    RETURN_TO_STORAGE_HOME,
    EXIT_APP
}

internal fun resolveBackNavigationAction(
    overlayOpen: Boolean,
    selectionActive: Boolean,
    globalDiscoveryVisible: Boolean,
    statisticsVisible: Boolean,
    hasParentFolder: Boolean,
    filePickerActive: Boolean,
    storageRootOpen: Boolean
): BackNavigationAction = when {
    overlayOpen -> BackNavigationAction.DISMISS_OVERLAY
    selectionActive -> BackNavigationAction.CLEAR_SELECTION
    globalDiscoveryVisible -> BackNavigationAction.EXIT_GLOBAL_DISCOVERY
    statisticsVisible -> BackNavigationAction.EXIT_STATISTICS
    hasParentFolder -> BackNavigationAction.NAVIGATE_UP
    filePickerActive -> BackNavigationAction.CANCEL_FILE_PICKER
    storageRootOpen -> BackNavigationAction.RETURN_TO_STORAGE_HOME
    else -> BackNavigationAction.EXIT_APP
}
