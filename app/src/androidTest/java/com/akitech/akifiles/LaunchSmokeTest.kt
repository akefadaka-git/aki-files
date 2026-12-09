package com.akitech.akifiles

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals

@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @Test
    fun applicationIdentityIsAvailableOnDevice() {
        assertEquals("AKI FILES", AppIdentity.NAME)
    }
}
