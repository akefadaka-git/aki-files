package com.akitech.akifiles.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppStringsTest {
    @Test
    fun amharicNavigationCopyUsesKaznaForVault() {
        assertEquals("ካዝና", AppStrings.forLanguage(WelcomeLanguage.AMHARIC).vault)
    }

    @Test
    fun englishNavigationCopyRemainsAvailable() {
        val strings = AppStrings.forLanguage(WelcomeLanguage.ENGLISH)
        assertEquals("Dashboard", strings.dashboard)
        assertEquals("Vault", strings.vault)
        assertEquals("Settings", strings.settings)
    }

    @Test
    fun amharicIsTheApplicationDefault() {
        assertEquals(AppStrings.Amharic, AppStrings.forLanguage(WelcomeLanguage.fromPreference(null)))
    }
}
