package com.akitech.akifiles.storage

/** Search is intentionally broader than the active browser filter: matching files and folders stay visible. */
object FileSearchPolicy {
    fun shouldApplyBrowserFilter(query: String): Boolean = query.isBlank()

    fun matchesName(displayName: String?, query: String): Boolean =
        query.isBlank() || displayName.orEmpty().contains(query.trim(), ignoreCase = true)
}
