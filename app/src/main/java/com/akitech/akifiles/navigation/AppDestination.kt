package com.akitech.akifiles.navigation

enum class AppDestination(
    val route: String,
    val title: String,
    val description: String
) {
    DASHBOARD("dashboard", "Dashboard", "Your workspace overview"),
    STORAGE("storage", "Storage", "Browse files and folders"),
    ANALYSIS("analysis", "Analysis", "Understand your storage"),
    VAULT("vault", "Vault", "Protected private files"),
    FILE_SHARE("file-share", "File Share", "Send and receive files"),
    SETTINGS("settings", "Settings & Configuration", "Control your app experience"),
    HELP("help", "Help", "Guides and support");

    companion object {
        fun fromRoute(route: String): AppDestination? =
            values().firstOrNull { it.route == route }
    }
}
