package com.akitech.akifiles

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIdentityTest {
    @Test
    fun productIdentityMatchesFrozenBaseline() {
        assertEquals("AKI FILES", AppIdentity.NAME)
        assertEquals(
            "Your Files. Your Privacy. Your Intelligence.",
            AppIdentity.TAGLINE
        )
    }
}
