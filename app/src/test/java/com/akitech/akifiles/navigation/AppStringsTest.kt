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
    fun languageNamesAreAvailableForBothCatalogs() {
        assertEquals("English", AppStrings.Amharic.englishLanguage)
        assertEquals("አማርኛ", AppStrings.Amharic.amharicLanguage)
        assertEquals("English", AppStrings.English.englishLanguage)
        assertEquals("Amharic", AppStrings.English.amharicLanguage)
    }

    @Test
    fun everyTopLevelDestinationHasLocalizedTitleAndDescription() {
        WelcomeLanguage.values().forEach { language ->
            val strings = AppStrings.forLanguage(language)
            AppDestination.values().forEach { destination ->
                assertEquals(false, strings.destinationTitle(destination).isBlank())
                assertEquals(false, strings.destinationDescription(destination).isBlank())
            }
        }
        assertEquals("ካዝና", AppStrings.Amharic.destinationTitle(AppDestination.VAULT))
        assertEquals("Vault", AppStrings.English.destinationTitle(AppDestination.VAULT))
    }

    @Test
    fun everyFeatureAndDialogKeyHasBothTranslations() {
        listOf(AppStrings.Amharic, AppStrings.English).forEach { strings ->
            AppCopyKey.values().forEach { key ->
                assertEquals("Missing ${key.name} in ${if (strings == AppStrings.Amharic) "Amharic" else "English"}",
                    false, strings.text(key).isBlank())
            }
        }
    }

    @Test
    fun settingsOptionsAreLocalizedAndStable() {
        assertEquals("ዝርዝር", AppStrings.Amharic.optionLabel("LIST"))
        assertEquals("List", AppStrings.English.optionLabel("LIST"))
        assertEquals("እጅግ ትልቅ", AppStrings.Amharic.optionLabel("EXTRA_LARGE"))
        assertEquals("Extra large", AppStrings.English.optionLabel("EXTRA_LARGE"))
    }

    @Test
    fun amharicVaultCountUsesCurrentItemCount() {
        assertEquals("3 የተመሰጠሩ ንጥሎች በካዝና ውስጥ ተቀምጠዋል。",
            AppStrings.Amharic.text(AppCopyKey.VAULT_ITEMS_COUNT).replace("{count}", "3"))
    }

    @Test
    fun amharicIsTheApplicationDefault() {
        assertEquals(AppStrings.Amharic, AppStrings.forLanguage(WelcomeLanguage.fromPreference(null)))
    }
}
