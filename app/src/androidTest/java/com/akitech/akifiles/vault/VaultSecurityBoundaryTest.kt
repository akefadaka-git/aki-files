package com.akitech.akifiles.vault

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(AndroidJUnit4::class)
class VaultSecurityBoundaryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun deleteWithoutRecentAuthenticationLeavesCiphertextUntouched() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = storage.import(ByteArrayInputStream("private".toByteArray())).getOrThrow()
        val encrypted = java.io.File(context.noBackupFilesDir, "aki-vault/$id.akv")
        assertTrue(encrypted.isFile)

        keys.authorized = false
        val result = storage.delete(id)

        assertTrue(result.isFailure)
        assertTrue("Denied deletion must preserve the encrypted item", encrypted.isFile)
        keys.authorized = true
        storage.delete(id).getOrThrow()
        assertFalse(encrypted.exists())
    }

    @Test
    fun invalidatedKeyFailsClosedWithoutReleasingPlaintextOrDeletingCiphertext() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = storage.import(ByteArrayInputStream("never release".toByteArray())).getOrThrow()
        val encrypted = java.io.File(context.noBackupFilesDir, "aki-vault/$id.akv")
        val output = ByteArrayOutputStream()
        keys.invalidated = true

        val export = storage.export(id, output)
        val deletion = storage.delete(id)

        assertTrue(export.isFailure)
        assertEquals("No plaintext may escape a failed decrypt", 0, output.size())
        assertTrue(deletion.isFailure)
        assertTrue("Key loss must not silently destroy the only encrypted copy", encrypted.isFile)
    }

    @Test
    fun vaultCiphertextUsesPrivateNoBackupDirectoryAndOpaqueItemNames() = runBlocking {
        val storage = VaultStorage(context, MutableTestKeyProvider())
        val id = storage.import(ByteArrayInputStream("metadata".toByteArray())).getOrThrow()
        val root = java.io.File(context.noBackupFilesDir, "aki-vault")
        val encrypted = java.io.File(root, "$id.akv")

        assertTrue(root.canonicalPath.startsWith(context.noBackupFilesDir.canonicalPath))
        assertTrue(encrypted.isFile)
        assertTrue(id.matches(Regex("[a-fA-F0-9-]{36}")))
        assertFalse(encrypted.name.contains("metadata"))
        storage.delete(id).getOrThrow()
    }

    @Test
    fun logicalDeletionRemovesVaultDirectoryEntry() = runBlocking {
        val storage = VaultStorage(context, MutableTestKeyProvider())
        val id = storage.import(ByteArrayInputStream(byteArrayOf(1, 2, 3))).getOrThrow()
        val encrypted = java.io.File(context.noBackupFilesDir, "aki-vault/$id.akv")

        storage.delete(id).getOrThrow()

        assertFalse(encrypted.exists())
    }
}

private class MutableTestKeyProvider : VaultKeyProvider {
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    var authorized = true
    var invalidated = false

    override fun getOrCreateKey(): SecretKey {
        if (invalidated) throw UnrecoverableKeyException("Test key invalidation")
        return key
    }

    override fun requireAuthorized() {
        if (!authorized) throw SecurityException("Authentication window expired")
        getOrCreateKey()
    }
}
