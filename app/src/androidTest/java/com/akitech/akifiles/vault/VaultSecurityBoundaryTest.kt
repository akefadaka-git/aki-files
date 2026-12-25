package com.akitech.akifiles.vault

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@RunWith(AndroidJUnit4::class)
class VaultSecurityBoundaryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun deleteWithoutRecentAuthenticationLeavesCiphertextUntouched() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = storage.import(ByteArrayInputStream("private".toByteArray())).getOrThrow()
        val encrypted = File(context.noBackupFilesDir, "aki-vault/$id.akv")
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
    fun importWithoutRecentAuthenticationIsDeniedBeforeCiphertextIsCommitted() = runBlocking {
        val keys = MutableTestKeyProvider().apply { authorized = false }
        val storage = VaultStorage(context, keys)

        val result = storage.import(ByteArrayInputStream("must remain outside vault".toByteArray()))

        assertTrue("Import must require a current authentication grant", result.isFailure)
        assertTrue("Denied import must not create a visible vault item", storage.listItems().isEmpty())
        assertTrue("Denied import must not leave a committed ciphertext file",
            File(context.noBackupFilesDir, "aki-vault").listFiles().orEmpty().none { it.name.endsWith(".akv") })
    }

    @Test
    fun invalidatedKeyFailsClosedWithoutReleasingPlaintextOrDeletingCiphertext() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = storage.import(ByteArrayInputStream("never release".toByteArray())).getOrThrow()
        val encrypted = File(context.noBackupFilesDir, "aki-vault/$id.akv")
        val output = ByteArrayOutputStream()
        keys.invalidated = true

        val export = storage.export(id, output)
        val deletion = storage.delete(id)

        assertTrue(export.isFailure)
        assertEquals(0, output.size())
        assertTrue(deletion.isFailure)
        assertTrue("Key loss must not silently destroy the only encrypted copy", encrypted.isFile)
    }

    @Test
    fun vaultCiphertextUsesPrivateNoBackupDirectoryAndOpaqueItemNames() = runBlocking {
        val storage = VaultStorage(context, MutableTestKeyProvider())
        val id = storage.import(ByteArrayInputStream("metadata".toByteArray())).getOrThrow()
        val root = File(context.noBackupFilesDir, "aki-vault")
        val encrypted = File(root, "$id.akv")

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
        val encrypted = File(context.noBackupFilesDir, "aki-vault/$id.akv")

        storage.delete(id).getOrThrow()

        assertFalse(encrypted.exists())
    }

    @Test
    fun migrationRetainsLegacyBackupAndKeyWhenBackupDeletionFails() = runBlocking {
        val keys = MutableTestKeyProvider()
        val id = "e6b1b24a-4a6a-4dd3-90c2-7f24f7d7a004"
        val storage = VaultStorage(context, keys) { false }
        val root = File(context.noBackupFilesDir, "aki-vault")
        val original = File(root, "$id.akv")
        val backup = File(root, ".$id.akv.legacy.bak")
        writeLegacyCiphertext(original, id, "preserve this original".toByteArray(), keys.legacyFixtureKey)

        val result = storage.migrateLegacyItems()

        assertTrue("Migration must fail when backup deletion fails", result.isFailure)
        assertTrue("Legacy backup must remain available", backup.isFile)
        assertTrue("Authenticated replacement must remain installed", original.isFile)
        assertTrue("Backup presence must keep legacy migration visible", storage.hasLegacyItems())
        assertTrue("Legacy key must remain available to decrypt the backup", keys.getLegacyKey() != null)
        assertFalse("Legacy key must not be retired", keys.legacyKeyDeleted)
        assertTrue("Test backup cleanup", backup.delete())
        assertTrue("Test replacement cleanup", original.delete())
    }

    @Test
    fun legacyMigrationReencryptsAndIsIdempotent() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = "e6b1b24a-4a6a-4dd3-90c2-7f24f7d7a001"
        val payload = ByteArray(128 * 1024) { (it * 17).toByte() }
        val legacyFile = File(context.noBackupFilesDir, "aki-vault/$id.akv")
        writeLegacyCiphertext(legacyFile, id, payload, keys.legacyFixtureKey)

        val first = storage.migrateLegacyItems().getOrThrow()
        val restored = ByteArrayOutputStream()
        storage.export(id, restored).getOrThrow()
        val second = storage.migrateLegacyItems().getOrThrow()

        assertEquals(1, first.migrated)
        assertArrayEquals(payload, restored.toByteArray())
        assertEquals(0, second.migrated)
        assertFalse(storage.hasLegacyItems())
        assertTrue("Remove this test's migrated fixture", legacyFile.delete())
    }

    @Test
    fun missingCurrentKeyDoesNotCreateReplacementForExistingCiphertext() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = storage.import(ByteArrayInputStream("must survive key loss".toByteArray())).getOrThrow()
        val encrypted = File(context.noBackupFilesDir, "aki-vault/$id.akv")
        val before = encrypted.readBytes()
        val output = ByteArrayOutputStream()
        keys.missing = true
        val createsBefore = keys.keyCreations

        val preflight = runCatching { storage.prepareAuthenticationKey() }
        val export = storage.export(id, output)
        val deletion = storage.delete(id)

        assertTrue(preflight.isFailure)
        assertTrue(export.isFailure)
        assertTrue(deletion.isFailure)
        assertEquals(0, output.size())
        assertEquals(createsBefore, keys.keyCreations)
        assertArrayEquals(before, encrypted.readBytes())
    }

    @Test
    fun interruptedMigrationRestoresLegacyBackupWhenReplacementIsCorrupt() = runBlocking {
        val keys = MutableTestKeyProvider()
        val storage = VaultStorage(context, keys)
        val id = "e6b1b24a-4a6a-4dd3-90c2-7f24f7d7a003"
        val root = File(context.noBackupFilesDir, "aki-vault")
        val target = File(root, "$id.akv")
        val backup = File(root, ".$id.akv.legacy.bak")
        val payload = "recover original legacy ciphertext".toByteArray()
        writeLegacyCiphertext(backup, id, payload, keys.legacyFixtureKey)
        target.writeBytes(byteArrayOf(0x41, 0x4b, 0x56, 0x32, 0x01))

        val report = storage.migrateLegacyItems().getOrThrow()
        val restored = ByteArrayOutputStream()
        storage.export(id, restored).getOrThrow()

        assertEquals(1, report.migrated)
        assertArrayEquals(payload, restored.toByteArray())
        assertFalse(backup.exists())
        assertTrue(target.isFile)
        assertTrue("Remove this test's recovered fixture", target.delete())
    }

    @Test
    fun unavailableLegacyKeyPreservesOriginalCiphertext() = runBlocking {
        val keys = MutableTestKeyProvider().apply { legacyAvailable = false }
        val storage = VaultStorage(context, keys)
        val id = "e6b1b24a-4a6a-4dd3-90c2-7f24f7d7a002"
        val file = File(context.noBackupFilesDir, "aki-vault/$id.akv")
        writeLegacyCiphertext(file, id, "legacy".toByteArray(), keys.legacyFixtureKey)
        val before = file.readBytes()

        val result = storage.migrateLegacyItems()

        assertTrue(result.isFailure)
        assertArrayEquals(before, file.readBytes())
        assertTrue(storage.hasLegacyItems())
        assertTrue("Remove this test's unavailable-key fixture", file.delete())
    }

    private fun writeLegacyCiphertext(file: File, id: String, payload: ByteArray, key: SecretKey) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(id.toByteArray(Charsets.UTF_8))
        DataOutputStream(file.outputStream()).use { output ->
            output.write(byteArrayOf(0x41, 0x4b, 0x56, 0x31))
            output.write(cipher.iv)
            output.write(cipher.doFinal(payload))
        }
    }
}

private class MutableTestKeyProvider : VaultKeyProvider {
    private val currentKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    val legacyFixtureKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    var authorized = true
    var invalidated = false
    var missing = false
    var keyCreations = 0
    var legacyAvailable = true
    var legacyKeyDeleted = false

    override fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        keyCreations++
        missing = false
        return currentKey
    }

    override fun getExistingKey(): SecretKey? {
        if (invalidated) throw UnrecoverableKeyException("Test key invalidation")
        return if (missing) null else currentKey
    }

    override fun getLegacyKey(): SecretKey? = if (legacyAvailable && !legacyKeyDeleted) legacyFixtureKey else null

    override fun deleteLegacyKey() { legacyKeyDeleted = true }

    override fun requireAuthorized() {
        if (!authorized) throw SecurityException("Authentication window expired")
        getExistingKey() ?: throw UnrecoverableKeyException("Test vault key is missing")
    }
}
