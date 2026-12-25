package com.akitech.akifiles.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionAuthorizationPolicyTest {
    @Test
    fun trustedSystemAndAppControllersAreEligible() {
        assertTrue(MediaSessionAuthorizationPolicy.isAllowed(isTrusted = true))
    }

    @Test
    fun untrustedControllersAreRejectedBeforeMetadataOrTransportAccess() {
        assertFalse(MediaSessionAuthorizationPolicy.isAllowed(isTrusted = false))
    }
}
