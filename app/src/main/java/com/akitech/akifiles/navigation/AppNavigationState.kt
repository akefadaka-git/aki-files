package com.akitech.akifiles.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * Typed top-level navigation state. Only stable route identifiers are saved,
 * never screen instances, Android objects, or transient storage references.
 */
data class AppNavigationState private constructor(
    val backStack: List<AppDestination>
) {
    val current: AppDestination
        get() = backStack.last()

    fun navigate(destination: AppDestination): AppNavigationState =
        if (current == destination) this else copy(backStack = backStack + destination)

    fun pop(): AppNavigationState =
        if (backStack.size > 1) copy(backStack = backStack.dropLast(1)) else this

    fun returnToStorage(): AppNavigationState {
        val storageIndex = backStack.indexOfLast { it == AppDestination.STORAGE }
        return if (storageIndex >= 0) {
            copy(backStack = backStack.take(storageIndex + 1))
        } else {
            initial()
        }
    }

    companion object {
        fun initial(): AppNavigationState = AppNavigationState(listOf(AppDestination.STORAGE))

        fun restore(routes: List<String>): AppNavigationState {
            val restored = routes.mapNotNull(AppDestination::fromRoute)
                .fold(mutableListOf<AppDestination>()) { stack, destination ->
                    if (stack.lastOrNull() != destination) stack.add(destination)
                    stack
                }
            if (restored.isEmpty()) return initial()
            if (restored.first() != AppDestination.STORAGE) restored.add(0, AppDestination.STORAGE)
            return AppNavigationState(restored)
        }

        val Saver: Saver<AppNavigationState, List<String>> = listSaver<AppNavigationState, String>(
            save = { state -> state.backStack.map(AppDestination::route) },
            restore = { routes -> restore(routes) }
        )
    }
}
