package com.akitech.akifiles.vault

import org.junit.Assert.assertEquals
import org.junit.Test

class VaultSecurityPolicyTest {
    @Test
    fun defaultAndSupportedTimeoutsAreStable() {
        assertEquals(30, VaultSecurityPolicy.DEFAULT_AUTO_LOCK_SECONDS)
        assertEquals(5, VaultSecurityPolicy.normalizeAutoLockSeconds(5))
        assertEquals(15, VaultSecurityPolicy.normalizeAutoLockSeconds(15))
        assertEquals(30, VaultSecurityPolicy.normalizeAutoLockSeconds(30))
    }

    @Test
    fun unsupportedTimeoutsRoundUpToTheNextSupportedSecureWindow() {
        assertEquals(5, VaultSecurityPolicy.normalizeAutoLockSeconds(1))
        assertEquals(15, VaultSecurityPolicy.normalizeAutoLockSeconds(10))
        assertEquals(30, VaultSecurityPolicy.normalizeAutoLockSeconds(16))
        assertEquals(30, VaultSecurityPolicy.normalizeAutoLockSeconds(45))
        assertEquals(30, VaultSecurityPolicy.normalizeAutoLockSeconds(Int.MAX_VALUE))
    }
}
