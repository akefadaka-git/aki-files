package com.akitech.akifiles.vault

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class VaultStorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun productionAesKeyMetadataCanBeReadThroughAndroidKeyStoreSecretKeyFactory() {
        val key = VaultKeyStore.getOrCreateKey()

        assertTrue("The production vault key must be AES", key.algorithm.equals("AES", ignoreCase = true))
        assertTrue("The existing production key must remain discoverable", VaultKeyStore.getExistingKey() != null)
    }

    @Test
    fun productionVaultKeyRequiresRecentUserAuthentication() {
        val spec = VaultKeyStore.buildKeySpec()

        assertTrue(spec.isUserAuthenticationRequired)
        assertTrue(spec.userAuthenticationValidityDurationSeconds > 0)
    }

    @Test
    fun api28And29UseSecureDeviceCredentialInsteadOfBiometricForTimedKeystoreKeys() {
        assertTrue(VaultBiometricAuthenticator.requiresDeviceCredentialConfirmation(28))
        assertTrue(VaultBiometricAuthenticator.requiresDeviceCredentialConfirmation(29))
        assertFalse(VaultBiometricAuthenticator.requiresDeviceCredentialConfirmation(30))
    }

    @Test
    fun importExport_roundTripsLargePayload() = runBlocking {
        val payload = ByteArray(768 * 1024) { index -> (index * 31).toByte() }
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val id = storage.import(ByteArrayInputStream(payload)).getOrThrow()
        val restored = ByteArrayOutputStream()

        storage.export(id, restored).getOrThrow()

        assertArrayEquals(payload, restored.toByteArray())
        assertNoPlaintextExportStaging()
        assertTrue(storage.delete(id).isSuccess)
    }

    @Test
    fun listItems_returnsOpaqueEncryptedEntriesOnly() = runBlocking {
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val originalName = "private-personal-document.txt"
        val id = storage.import(ByteArrayInputStream(originalName.toByteArray())).getOrThrow()

        val items = storage.listItems()
        val listed = items.single { it.id == id }

        assertTrue(listed.encryptedSize > 0L)
        assertTrue(listed.id.matches(Regex("[a-fA-F0-9-]{36}")))
        assertFalse(listed.id.contains(originalName))
        storage.delete(id).getOrThrow()
    }

    @Test
    fun export_rejectsTamperedCiphertextWithoutReleasingPlaintext() = runBlocking {
        val payload = "confidential vault payload".toByteArray()
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val id = storage.import(ByteArrayInputStream(payload)).getOrThrow()
        val encrypted = java.io.File(context.noBackupFilesDir, "aki-vault/" + id + ".akv")
        val bytes = encrypted.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        encrypted.writeBytes(bytes)
        val output = ByteArrayOutputStream()

        val result = storage.export(id, output)

        assertTrue(result.isFailure)
        assertTrue(output.size() == 0)
        assertNoPlaintextExportStaging()
        assertFalse(storage.delete(id).isFailure)
    }

    private fun assertNoPlaintextExportStaging() {
        val directory = java.io.File(context.noBackupFilesDir, "aki-vault")
        assertTrue(directory.listFiles().orEmpty().none { it.name.startsWith(".export-") })
    }

    @Test
    fun import_rejectsDuplicateIdentifiers() = runBlocking {
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val id = UUID.randomUUID().toString()
        storage.import(ByteArrayInputStream(byteArrayOf(1, 2, 3)), id).getOrThrow()

        val duplicate = storage.import(ByteArrayInputStream(byteArrayOf(4, 5, 6)), id)

        assertTrue(duplicate.isFailure)
        storage.delete(id).getOrThrow()
    }
    @Test
    fun export_doesNotCloseCallerOwnedOutputStream() = runBlocking {
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val id = storage.import(ByteArrayInputStream(byteArrayOf(7, 8, 9))).getOrThrow()
        var closed = false
        val output = object : java.io.ByteArrayOutputStream() {
            override fun close() {
                closed = true
                super.close()
            }
        }

        storage.export(id, output).getOrThrow()

        assertFalse(closed)
        assertArrayEquals(byteArrayOf(7, 8, 9), output.toByteArray())
        storage.delete(id).getOrThrow()
    }

    @Test
    fun export_rejectsCiphertextMovedToAnotherItemIdentifier() = runBlocking {
        val storage = VaultStorage(context, TestVaultKeyProvider())
        val first = storage.import(ByteArrayInputStream("first".toByteArray())).getOrThrow()
        val second = storage.import(ByteArrayInputStream("second".toByteArray())).getOrThrow()
        val directory = java.io.File(context.noBackupFilesDir, "aki-vault")
        val firstFile = java.io.File(directory, "$first.akv")
        val secondFile = java.io.File(directory, "$second.akv")
        val firstBytes = firstFile.readBytes()
        val secondBytes = secondFile.readBytes()
        firstFile.writeBytes(secondBytes)
        secondFile.writeBytes(firstBytes)
        val output = ByteArrayOutputStream()

        val result = storage.export(first, output)

        assertTrue(result.isFailure)
        assertTrue(output.size() == 0)
        storage.delete(first).getOrThrow()
        storage.delete(second).getOrThrow()
    }

}

private class TestVaultKeyProvider : VaultKeyProvider {
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    override fun getOrCreateKey() = key

    override fun requireAuthorized() = Unit
}
