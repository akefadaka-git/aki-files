package com.akitech.akifiles.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageLocationRegistryTest {
    @Test fun discoversInternalSharedStorageAsASeparateLocation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locations = StorageLocationRegistry.discover(context)
        val internal = locations.firstOrNull { it.kind == StorageLocationKind.INTERNAL }

        assertNotNull("Internal shared storage must be discoverable even before access is granted", internal)
        assertFalse("The internal location must have a stable identity", internal!!.id.isBlank())
        assertTrue("The internal volume must be represented even if Android requires access approval", internal.rootUri != null)
    }

    @Test fun registryDoesNotDuplicateStorageLocationIds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locations = StorageLocationRegistry.discover(context)
        assertEquals(locations.size, locations.map { it.id }.distinct().size)
    }
}
