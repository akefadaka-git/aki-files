package com.akitech.akifiles.navigation

/**
 * Central application copy for the persistent shell.
 * Keep feature-page copy in this catalog as each feature is migrated to the
 * same language contract; do not infer language from the device locale.
 */
data class AppStrings private constructor(
    val dashboard: String,
    val storage: String,
    val analysis: String,
    val vault: String,
    val fileShare: String,
    val settings: String,
    val help: String,
    val about: String,
    val workspaceTagline: String,
    val privacyFooter: String,
    val openNavigation: String,
    val languageLabel: String
) {
    companion object {
        val Amharic = AppStrings(
            dashboard = "ዳሽቦርድ",
            storage = "ማከማቻ",
            analysis = "ትንተና",
            vault = "ካዝና",
            fileShare = "ፋይል ማጋራት",
            settings = "ቅንብሮች",
            help = "እገዛ",
            about = "ስለ AKI FILES",
            workspaceTagline = "የግልነት ቅድሚያ የሚሰጥ የፋይል ሥራ ቦታ",
            privacyFooter = "በመሣሪያዎ ላይ ብቻ · ግላዊነት በንድፍ",
            openNavigation = "የአሰሳ ምናሌን ክፈት",
            languageLabel = "ቋንቋ"
        )

        val English = AppStrings(
            dashboard = "Dashboard",
            storage = "Storage",
            analysis = "Analysis",
            vault = "Vault",
            fileShare = "File Share",
            settings = "Settings",
            help = "Help",
            about = "About AKI FILES",
            workspaceTagline = "Private-first file workspace",
            privacyFooter = "LOCAL-FIRST · PRIVATE BY DESIGN",
            openNavigation = "Open navigation",
            languageLabel = "Language"
        )

        fun forLanguage(language: WelcomeLanguage): AppStrings =
            if (language == WelcomeLanguage.AMHARIC) Amharic else English
    }
}
