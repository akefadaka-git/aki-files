package com.akitech.akifiles.vault

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class VaultStorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun importExport_roundTripsLargePayload() = runBlocking {
        val payload = ByteArray(768 * 1024) { index -> (index * 31).toByte() }
        val storage = VaultStorage(context)
        val id = storage.import(ByteArrayInputStream(payload)).getOrThrow()
        val restored = ByteArrayOutputStream()

        storage.export(id, restored).getOrThrow()

        assertArrayEquals(payload, restored.toByteArray())
        assertTrue(storage.delete(id).isSuccess)
    }

    @Test
    fun export_rejectsTamperedCiphertextWithoutReleasingPlaintext() = runBlocking {
        val payload = "confidential vault payload".toByteArray()
        val storage = VaultStorage(context)
        val id = storage.import(ByteArrayInputStream(payload)).getOrThrow()
        val encrypted = java.io.File(context.noBackupFilesDir, "aki-vault/" + id + ".akv")
        val bytes = encrypted.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        encrypted.writeBytes(bytes)
        val output = ByteArrayOutputStream()

        val result = storage.export(id, output)

        assertTrue(result.isFailure)
        assertTrue(output.size() == 0)
        assertFalse(storage.delete(id).isFailure)
    }

    @Test
    fun import_rejectsDuplicateIdentifiers() = runBlocking {
        val storage = VaultStorage(context)
        val id = UUID.randomUUID().toString()
        storage.import(ByteArrayInputStream(byteArrayOf(1, 2, 3)), id).getOrThrow()

        val duplicate = storage.import(ByteArrayInputStream(byteArrayOf(4, 5, 6)), id)

        assertTrue(duplicate.isFailure)
        storage.delete(id).getOrThrow()
    }
}
