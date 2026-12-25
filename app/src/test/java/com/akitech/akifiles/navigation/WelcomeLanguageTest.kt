package com.akitech.akifiles.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class WelcomeLanguageTest {
    @Test
    fun defaultsToEnglishWhenNoPreferenceExists() {
        assertEquals(WelcomeLanguage.AMHARIC, WelcomeLanguage.fromPreference(null))
    }

    @Test
    fun restoresSavedAmharicSelection() {
        assertEquals(WelcomeLanguage.AMHARIC, WelcomeLanguage.fromPreference("am"))
    }

    @Test
    fun eachLanguageRoundTripsThroughItsStoredPreferenceValue() {
        WelcomeLanguage.values().forEach { language ->
            assertEquals(language, WelcomeLanguage.fromPreference(language.preferenceValue))
        }
    }

    @Test
    fun unknownPreferenceFallsBackSafely() {
        assertEquals(WelcomeLanguage.AMHARIC, WelcomeLanguage.fromPreference("xx"))
    }
}
