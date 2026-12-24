package com.akitech.akifiles.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationStateTest {
    @Test
    fun startsAtStorageHome() {
        assertEquals(AppDestination.STORAGE, AppNavigationState.initial().current)
    }

    @Test
    fun navigationPushesTypedDestinationsAndAvoidsDuplicateTopEntries() {
        val dashboard = AppNavigationState.initial().navigate(AppDestination.DASHBOARD)
        assertEquals(listOf(AppDestination.STORAGE, AppDestination.DASHBOARD), dashboard.backStack)
        assertEquals(dashboard, dashboard.navigate(AppDestination.DASHBOARD))
    }

    @Test
    fun popRestoresPreviousDestination() {
        val state = AppNavigationState.initial()
            .navigate(AppDestination.DASHBOARD)
            .navigate(AppDestination.SETTINGS)
        assertEquals(AppDestination.DASHBOARD, state.pop().current)
    }

    @Test
    fun returnToStorageDropsNestedTopLevelRoutes() {
        val state = AppNavigationState.initial()
            .navigate(AppDestination.DASHBOARD)
            .navigate(AppDestination.SETTINGS)
        assertEquals(listOf(AppDestination.STORAGE), state.returnToStorage().backStack)
    }

    @Test
    fun restoreIgnoresUnknownRoutesAndFallsBackForEmptyState() {
        assertEquals(
            listOf(AppDestination.STORAGE, AppDestination.VAULT),
            AppNavigationState.restore(listOf("storage", "unknown", "vault")).backStack
        )
        assertEquals(AppDestination.STORAGE, AppNavigationState.restore(emptyList()).current)
        assertEquals(
            listOf(AppDestination.STORAGE, AppDestination.VAULT),
            AppNavigationState.restore(listOf("vault")).backStack
        )
    }

    @Test
    fun routeIdentifiersAreStableAndDistinct() {
        val routes = AppDestination.values().map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }
}
