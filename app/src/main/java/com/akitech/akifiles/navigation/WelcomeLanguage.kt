package com.akitech.akifiles.navigation

enum class WelcomeLanguage(val preferenceValue: String) {
    ENGLISH("en"),
    AMHARIC("am");

    companion object {
        fun fromPreference(value: String?): WelcomeLanguage =
            values().firstOrNull { it.preferenceValue == value } ?: ENGLISH
    }
}
