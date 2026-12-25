package com.akitech.akifiles.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class WelcomeLanguageTest {
    @Test
    fun defaultsToEnglishWhenNoPreferenceExists() {
        assertEquals(WelcomeLanguage.ENGLISH, WelcomeLanguage.fromPreference(null))
    }

    @Test
    fun restoresSavedAmharicSelection() {
        assertEquals(WelcomeLanguage.AMHARIC, WelcomeLanguage.fromPreference("am"))
    }

    @Test
    fun unknownPreferenceFallsBackSafely() {
        assertEquals(WelcomeLanguage.ENGLISH, WelcomeLanguage.fromPreference("xx"))
    }
}
