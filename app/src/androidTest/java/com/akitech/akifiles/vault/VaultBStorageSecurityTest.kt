package com.akitech.akifiles.vault

import android.security.keystore.KeyInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.Key
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import java.util.UUID
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

@RunWith(AndroidJUnit4::class)
class VaultBStorageSecurityTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val createdVaults = mutableListOf<String>()
    private val auxiliaryFiles = mutableListOf<File>()
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @After
    fun cleanVaultBFixtures() {
        createdVaults.forEach { vaultRoot(it).deleteRecursively() }
        auxiliaryFiles.forEach { it.delete() }
    }

    @Test
    fun putAndExportRoundTripPublishesOnlyVerifiedCiphertext() {
        val id = newVaultId()
        val itemId = UUID.randomUUID().toString()
        val storage = storage(id)
        val payload = ByteArray(256 * 1024) { (it * 37).toByte() }
        val source = File(context.cacheDir, "vault-b-source-$itemId.bin")
        auxiliaryFiles += source
        source.writeBytes(payload)
        val encryptedId = storage.put(itemId, source.inputStream()).getOrThrow()

        assertEquals(itemId, encryptedId)
        assertArrayEquals("Source file must remain byte-for-byte unchanged", payload, source.readBytes())
        val root = vaultRoot(id)
        assertTrue(File(root, "$itemId.akv3").isFile)
        assertFalse(File(root, ".$itemId.pending").exists())
        assertEquals(listOf("START\t$itemId", "COMPLETE\t$itemId"), File(root, ".transactions").readLines())

        val restored = ByteArrayOutputStream()
        storage.export(itemId, restored).getOrThrow()
        assertArrayEquals(payload, restored.toByteArray())
        source.delete()
    }

    @Test
    fun tamperedGcmTagFailsBeforeAnyPlaintextIsReleased() {
        val id = newVaultId()
        val itemId = UUID.randomUUID().toString()
        val storage = storage(id)
        val payload = ByteArray(512 * 1024) { (it * 13).toByte() }
        storage.put(itemId, ByteArrayInputStream(payload)).getOrThrow()
        val ciphertext = File(vaultRoot(id), "$itemId.akv3")
        val damaged = ciphertext.readBytes()
        damaged[damaged.lastIndex] = (damaged.last().toInt() xor 0x40).toByte()
        ciphertext.writeBytes(damaged)
        val output = ByteArrayOutputStream()

        val result = storage.export(itemId, output)

        assertTrue("A modified GCM tag must be rejected", result.isFailure)
        assertEquals("No plaintext may reach the caller", 0, output.size())
        assertTrue("Rejected ciphertext must remain available for recovery", ciphertext.isFile)
    }

    @Test
    fun ciphertextSubstitutionAcrossItemIdentifiersIsRejectedWithoutPlaintext() {
        val id = newVaultId()
        val firstId = UUID.randomUUID().toString()
        val secondId = UUID.randomUUID().toString()
        val storage = storage(id)
        storage.put(firstId, ByteArrayInputStream("first secret".toByteArray())).getOrThrow()
        storage.put(secondId, ByteArrayInputStream("second secret".toByteArray())).getOrThrow()
        val root = vaultRoot(id)
        val first = File(root, "$firstId.akv3")
        val second = File(root, "$secondId.akv3")
        val bytes = first.readBytes()
        first.writeBytes(second.readBytes())
        second.writeBytes(bytes)
        val output = ByteArrayOutputStream()

        val result = storage.export(firstId, output)

        assertTrue(result.isFailure)
        assertEquals(0, output.size())
    }

    @Test
    fun interruptedAfterPromotionRecoveryVerifiesAndCompletesTransaction() {
        val id = newVaultId()
        val itemId = UUID.randomUUID().toString()
        val storage = storage(id)
        val root = vaultRoot(id)
        val payload = "verified promoted generation".toByteArray()
        val target = File(root, "$itemId.akv3")
        VaultBFileCipher.encrypt(ByteArrayInputStream(payload), target.outputStream(), id, itemId, key)
        val stalePending = File(root, ".$itemId.pending").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        File(root, ".transactions").writeText("START\t$itemId\n")

        storage.recover().getOrThrow()

        assertFalse(stalePending.exists())
        assertEquals(listOf("START\t$itemId", "COMPLETE\t$itemId"), File(root, ".transactions").readLines())
        val output = ByteArrayOutputStream()
        storage.export(itemId, output).getOrThrow()
        assertArrayEquals(payload, output.toByteArray())
    }

    @Test
    fun interruptedBeforePromotionDiscardsPendingAndRecordsAbort() {
        val id = newVaultId()
        val itemId = UUID.randomUUID().toString()
        val storage = storage(id)
        val root = vaultRoot(id)
        val pending = File(root, ".$itemId.pending").apply { writeBytes(byteArrayOf(0x41, 0x4b, 0x56)) }
        File(root, ".transactions").writeText("START\t$itemId\n")

        storage.recover().getOrThrow()

        assertFalse(File(root, "$itemId.akv3").exists())
        assertFalse(pending.exists())
        assertEquals(listOf("START\t$itemId", "ABORT\t$itemId"), File(root, ".transactions").readLines())
        assertTrue(storage.listItems().isEmpty())
    }

    @Test
    fun malformedJournalPathTraversalIsRejectedBeforeFilesystemMutation() {
        val id = newVaultId()
        val storage = storage(id)
        val root = vaultRoot(id)
        val outside = File(root.parentFile, "outside.akv3").apply { writeBytes("sentinel".toByteArray()) }
        val before = outside.readBytes()
        val journal = File(root, ".transactions")
        journal.writeText("START\t../outside\n")
        val journalBefore = journal.readBytes()

        val result = storage.recover()

        assertTrue("Non-UUID journal identifiers must fail closed", result.isFailure)
        assertArrayEquals(before, outside.readBytes())
        assertArrayEquals(journalBefore, journal.readBytes())
    }

    @Test
    fun malformedJournalEventOrTransitionFailsClosed() {
        val id = newVaultId()
        val storage = storage(id)
        val root = vaultRoot(id)
        val itemId = UUID.randomUUID().toString()
        val pending = File(root, ".$itemId.pending").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val journal = File(root, ".transactions")
        journal.writeText("COMPLETE\t$itemId\n")
        val before = pending.readBytes()

        val result = storage.recover()

        assertTrue(result.isFailure)
        assertArrayEquals(before, pending.readBytes())
        assertEquals("COMPLETE\t$itemId\n", journal.readText())
    }

    @Test
    fun missingOrInvalidatedKeyLeavesJournalAndPendingCiphertextUntouched() {
        val id = newVaultId()
        val itemId = UUID.randomUUID().toString()
        val missing = TestKeyAccess(null)
        val storage = storage(id, missing)
        val root = vaultRoot(id)
        val pending = File(root, ".$itemId.pending").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val journal = File(root, ".transactions").apply { writeText("START\t$itemId\n") }
        val journalBefore = journal.readBytes()
        val pendingBefore = pending.readBytes()

        assertTrue(storage.recover().isFailure)
        assertArrayEquals(journalBefore, journal.readBytes())
        assertArrayEquals(pendingBefore, pending.readBytes())

        val invalidated = TestKeyAccess(key).apply { invalidated = true }
        val invalidatedStorage = storage(id, invalidated)
        assertTrue(invalidatedStorage.recover().isFailure)
        assertArrayEquals(journalBefore, journal.readBytes())
        assertArrayEquals(pendingBefore, pending.readBytes())
    }

    @Test
    fun deniedAuthorizationDoesNotCreateJournalOrCiphertextAndDoesNotChangeSource() {
        val id = newVaultId()
        val access = TestKeyAccess(key).apply { authorizationDenied = true }
        val storage = storage(id, access)
        val itemId = UUID.randomUUID().toString()
        val payload = "caller-owned source".toByteArray()
        val source = File(context.cacheDir, "vault-b-denied-$itemId.bin").apply { writeBytes(payload) }
        auxiliaryFiles += source

        val result = storage.put(itemId, source.inputStream())

        assertTrue(result.isFailure)
        assertArrayEquals(payload, source.readBytes())
        assertFalse(File(vaultRoot(id), ".transactions").exists())
        assertTrue(storage.listItems().isEmpty())
        source.delete()
    }

    @Test
    fun vaultBNeverReadsOrMutatesLegacyVaultNamespace() {
        val id = newVaultId()
        val legacyRoot = File(context.noBackupFilesDir, "aki-vault").apply { mkdirs() }
        val legacyFile = File(legacyRoot, "legacy-preservation-fixture.akv").apply {
            writeBytes(byteArrayOf(0x41, 0x4b, 0x56, 0x32, 9, 8, 7))
        }
        auxiliaryFiles += legacyFile
        val before = legacyFile.readBytes()
        val storage = storage(id)
        val itemId = UUID.randomUUID().toString()

        storage.put(itemId, ByteArrayInputStream("new namespace only".toByteArray())).getOrThrow()
        val output = ByteArrayOutputStream()
        storage.export(itemId, output).getOrThrow()

        assertArrayEquals(before, legacyFile.readBytes())
        assertTrue(legacyFile.isFile)
    }

    @Test
    fun productionVaultBKeystoreKeyHasExpectedAuthenticationPolicy() {
        val id = newVaultId()
        val key = VaultBKeyStore.createKey(id)
        try {
            val info = SecretKeyFactory.getInstance(key.algorithm, "AndroidKeyStore")
                .getKeySpec(key, KeyInfo::class.java) as KeyInfo
            assertEquals("AES", key.algorithm.uppercase())
            assertEquals(256, info.keySize)
            assertTrue("VAULT-B keys must require user authentication", info.isUserAuthenticationRequired)
            assertNotNull(VaultBKeyStore.getExistingKey(id))
        } finally {
            KeyStore.getInstance("AndroidKeyStore").apply {
                load(null)
                deleteEntry("com.akitech.akifiles.vault.v3.$id")
            }
        }
    }

    @Test
    fun missingProductionVaultBKeyIsNotRecreatedByAuthorization() {
        val id = newVaultId()
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "com.akitech.akifiles.vault.v3.$id"
        assertFalse(store.containsAlias(alias))

        val result = runCatching { VaultBKeyStore.requireAuthorized(id) }

        assertTrue(result.isFailure)
        assertFalse(KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.containsAlias(alias))
    }

    private fun storage(id: String, access: TestKeyAccess = TestKeyAccess(key)) =
        VaultBStorage(context, id, access)

    private fun newVaultId(): String = UUID.randomUUID().toString().also { createdVaults += it }

    private fun vaultRoot(id: String) = File(context.noBackupFilesDir, "aki-vault-v3/$id")

    private class TestKeyAccess(private val material: Key?) : VaultBStorage.KeyAccess {
        var authorizationDenied = false
        var invalidated = false

        override fun existing(vaultId: String): Key? {
            if (invalidated) throw UnrecoverableKeyException("Simulated invalidated VAULT-B key.")
            return material
        }

        override fun authorize(vaultId: String) {
            if (authorizationDenied) throw SecurityException("Simulated authentication denial.")
            if (invalidated) throw UnrecoverableKeyException("Simulated invalidated VAULT-B key.")
            if (material == null) throw IOException("VAULT-B key is missing.")
        }
    }
}
