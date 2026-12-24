package com.akitech.akifiles

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @Test
    fun applicationIdentityIsAvailableOnDevice() {
        assertEquals("AKI FILES", AppIdentity.NAME)
    }

    @Test
    fun mainActivitySurvivesRepeatedRecreationAndBackgroundTransitions() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            repeat(3) {
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
                scenario.recreate()
                scenario.onActivity { activity ->
                    assertFalse("MainActivity finished after recreation", activity.isFinishing)
                }
                assertEquals(androidx.lifecycle.Lifecycle.State.RESUMED, scenario.state)
            }
        }
    }

    @Test
    fun mainActivityLaunchesAndRemainsResumed() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse("MainActivity unexpectedly finished during cold launch", activity.isFinishing)
            }
            assertEquals(androidx.lifecycle.Lifecycle.State.RESUMED, scenario.state)
        }
    }
}
