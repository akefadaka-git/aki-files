package com.akitech.akifiles.vault

/**
 * User-selectable foreground inactivity window. Android Keystore remains the
 * cryptographic authority and its authentication window is never extended here.
 */
object VaultSecurityPolicy {
    const val DEFAULT_AUTO_LOCK_SECONDS = 30
    private val supportedAutoLockSeconds = setOf(5, 15, 30)

    fun normalizeAutoLockSeconds(requestedSeconds: Int): Int =
        supportedAutoLockSeconds.firstOrNull { it >= requestedSeconds.coerceAtLeast(1) }
            ?: DEFAULT_AUTO_LOCK_SECONDS
}
