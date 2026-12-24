package com.akitech.akifiles.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.akitech.akifiles.navigation.AppDestination
import com.akitech.akifiles.navigation.AppNavigationState

/**
 * Hosts the current typed destination and gives each route a stable composition
 * identity. The app owns and saves the navigation stack across process recreation.
 */
@Composable
internal fun AppNavHost(
    navigationState: AppNavigationState,
    content: @Composable (AppDestination) -> Unit
) {
    key(navigationState.current.route) {
        content(navigationState.current)
    }
}
