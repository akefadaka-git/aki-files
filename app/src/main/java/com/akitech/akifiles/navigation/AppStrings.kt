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
    val languageLabel: String,
    val englishLanguage: String,
    val amharicLanguage: String
) {

    fun destinationTitle(destination: AppDestination): String = when (destination) {
        AppDestination.DASHBOARD -> dashboard
        AppDestination.STORAGE -> storage
        AppDestination.ANALYSIS -> analysis
        AppDestination.VAULT -> vault
        AppDestination.FILE_SHARE -> fileShare
        AppDestination.SETTINGS -> settings
        AppDestination.HELP -> help
    }

    fun destinationDescription(destination: AppDestination): String = when (destination) {
        AppDestination.DASHBOARD -> if (this == Amharic) "የሥራ ቦታዎን አጠቃላይ ሁኔታ ይመልከቱ" else "Your workspace overview"
        AppDestination.STORAGE -> if (this == Amharic) "ፋይሎችንና አቃፊዎችን ያስሱ" else "Browse files and folders"
        AppDestination.ANALYSIS -> if (this == Amharic) "የማከማቻዎን ሁኔታ ይረዱ" else "Understand your storage"
        AppDestination.VAULT -> if (this == Amharic) "የግል ፋይሎችን ይጠብቁ" else "Protected private files"
        AppDestination.FILE_SHARE -> if (this == Amharic) "ፋይሎችን ይላኩና ይቀበሉ" else "Send and receive files"
        AppDestination.SETTINGS -> if (this == Amharic) "የመተግበሪያውን ተሞክሮ ያስተዳድሩ" else "Control your app experience"
        AppDestination.HELP -> if (this == Amharic) "መመሪያና ድጋፍ" else "Guides and support"
    }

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
            languageLabel = "ቋንቋ",
            englishLanguage = "English",
            amharicLanguage = "አማርኛ"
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
            languageLabel = "Language",
            englishLanguage = "English",
            amharicLanguage = "Amharic"
        )

        fun forLanguage(language: WelcomeLanguage): AppStrings =
            if (language == WelcomeLanguage.AMHARIC) Amharic else English
    }
}
