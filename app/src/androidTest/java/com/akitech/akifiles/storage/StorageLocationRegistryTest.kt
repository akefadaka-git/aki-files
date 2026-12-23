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

    @Test fun api28And29VolumesWithoutDirectoryAreRepresentedAsSafGrantPlaceholders() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) return
        val manager = context.getSystemService(android.content.Context.STORAGE_SERVICE) as android.os.storage.StorageManager
        val locations = StorageLocationRegistry.discover(context)

        manager.storageVolumes.filterNot { it.isPrimary }.forEachIndexed { index, volume ->
            val identity = volume.uuid?.takeIf { it.isNotBlank() } ?: "slot-$index"
            val placeholder = locations.firstOrNull { it.id == "volume-unresolved:$identity" }
            assertNotNull("API 28-29 secondary volumes must be represented without inventing a filesystem path", placeholder)
            assertTrue(placeholder!!.needsUserGrant)
            assertTrue(placeholder.root == null)
            assertTrue(placeholder.rootUri == null)
        }
    }

    @Test fun registryDoesNotDuplicateStorageLocationIds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locations = StorageLocationRegistry.discover(context)
        assertEquals(locations.size, locations.map { it.id }.distinct().size)
    }
}
