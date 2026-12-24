package com.akitech.akifiles.vault

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class VaultMigrationReport(val migrated: Int, val remaining: Int)

data class VaultItem(val id: String, val encryptedSize: Long, val modifiedAt: Long)

/** Discards authenticated plaintext without retaining it in memory or on disk. */
private object DiscardOutputStream : OutputStream() {
    override fun write(value: Int) = Unit

    override fun write(buffer: ByteArray, offset: Int, length: Int) {
        if (offset < 0 || length < 0 || length > buffer.size - offset) {
            throw IndexOutOfBoundsException("Invalid byte range.")
        }
    }
}

/** App-private no-backup encrypted storage with authenticated, resumable legacy migration. */
class VaultStorage internal constructor(
    context: Context,
    private val keyProvider: VaultKeyProvider,
    private val deleteLegacyBackup: (File) -> Boolean = { it.delete() }
) {
    constructor(context: Context) : this(context, VaultKeyStore)

    private companion object {
        /** Serializes export against deletion/migration across VaultStorage instances. */
        val operationLock = Any()
    }

    private val root = File(context.applicationContext.noBackupFilesDir, "aki-vault").apply {
        if (!exists() && !mkdirs()) throw IOException("Could not create the private vault directory.")
        if (!isDirectory) throw IOException("The private vault path is not a directory.")
    }

    suspend fun import(input: InputStream, itemId: String = UUID.randomUUID().toString()): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                keyProvider.requireAuthorized()
                val id = validateId(itemId)
                val target = File(root, "$id.akv")
                check(!target.exists()) { "A vault item with this identifier already exists." }
                if (root.listFiles().orEmpty().any { it.name.endsWith(".akv") } &&
                    keyProvider.getExistingKey() == null
                ) {
                    throw IOException("The vault key is unavailable. Existing encrypted items were preserved.")
                }
                val temp = File(root, ".$id.${UUID.randomUUID()}.tmp")
                try {
                    input.use { source -> temp.outputStream().use { encrypted -> VaultFileCipher.encrypt(source, encrypted, id, keyProvider) } }
                    // Authenticate and verify the complete ciphertext before making the item visible.
                    temp.inputStream().use { encrypted ->
                        VaultFileCipher.decrypt(encrypted, DiscardOutputStream, id, keyProvider)
                    }
                    if (!temp.renameTo(target)) throw IOException("Could not commit the encrypted vault item.")
                    id
                } catch (error: Exception) {
                    temp.delete()
                    throw error
                }
            }
        }

    suspend fun export(itemId: String, output: OutputStream): Result<Unit> =
        withContext(Dispatchers.IO) {
            synchronized(operationLock) {
                runCatching {
                    keyProvider.requireAuthorized()
                    val id = validateId(itemId)
                    val source = encryptedFile(id)

                    // GCM decryption can emit plaintext before its final tag is checked.
                    // Authenticate the complete, app-private ciphertext first, then stream
                    // a second read directly to the caller. This avoids plaintext staging.
                    source.inputStream().use { encrypted ->
                        VaultFileCipher.decrypt(encrypted, DiscardOutputStream, id, keyProvider)
                    }
                    source.inputStream().use { encrypted ->
                        VaultFileCipher.decrypt(encrypted, output, id, keyProvider)
                    }
                    output.flush()
                    Unit
                }
            }
        }

    suspend fun delete(itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        synchronized(operationLock) {
            runCatching {
                keyProvider.requireAuthorized()
                val file = encryptedFile(itemId)
                if (!file.delete()) throw IOException("The encrypted vault item could not be deleted.")
            }
        }
    }

    /** Lists opaque encrypted entries only; original names and plaintext metadata are never exposed. */
    fun listItems(): List<VaultItem> = root.listFiles().orEmpty()
        .asSequence()
        .filter { it.isFile && it.name.endsWith(".akv") && !it.name.endsWith(".akv.legacy.bak") }
        .mapNotNull { file ->
            val id = file.name.removeSuffix(".akv")
            if (runCatching { validateId(id) }.isSuccess) {
                VaultItem(id, file.length(), file.lastModified())
            } else null
        }
        .sortedByDescending { it.modifiedAt }
        .toList()

    fun hasLegacyItems(): Boolean = root.listFiles().orEmpty().any { file ->
        file.isFile && (file.name.endsWith(".akv.legacy.bak") ||
            (file.name.endsWith(".akv") && runCatching {
                file.inputStream().use { VaultFileCipher.isLegacy(it) }
            }.getOrDefault(false)))
    }

    /** Prepare the auth-bound key without replacing a missing key for existing AKV2 data. */
    fun prepareAuthenticationKey() {
        val currentCiphertextExists = root.listFiles().orEmpty().any { file ->
            file.isFile && file.name.endsWith(".akv") && runCatching {
                file.inputStream().use { VaultFileCipher.isCurrent(it) }
            }.getOrDefault(false)
        }
        if (currentCiphertextExists && keyProvider.getExistingKey() == null) {
            throw IOException("The vault key is unavailable. Existing encrypted data has been preserved; a replacement key was not created.")
        }
        keyProvider.getOrCreateKey()
    }

    /**
     * Must be called only after the user explicitly confirms migration and completes
     * the current-key authentication prompt. AKV1 originals remain recoverable until
     * each authenticated AKV2 replacement has been atomically installed.
     */
    suspend fun migrateLegacyItems(): Result<VaultMigrationReport> = withContext(Dispatchers.IO) {
        synchronized(operationLock) {
            runCatching {
            keyProvider.requireAuthorized()
            recoverInterruptedMigrations()
            val legacyFiles = root.listFiles().orEmpty().filter { file ->
                file.isFile && file.name.endsWith(".akv") &&
                    runCatching { file.inputStream().use { VaultFileCipher.isLegacy(it) } }.getOrDefault(false)
            }
            if (legacyFiles.isEmpty()) return@runCatching VaultMigrationReport(0, 0)
            if (keyProvider.getLegacyKey() == null) {
                throw IOException("The legacy vault key is unavailable. Original encrypted items have been preserved.")
            }
            keyProvider.getOrCreateKey()
            var migrated = 0
            legacyFiles.forEach { original ->
                val id = validateId(original.name.removeSuffix(".akv"))
                val plainTemp = File(root, ".migration-$id-${UUID.randomUUID()}.plain.tmp")
                val encryptedTemp = File(root, ".migration-$id-${UUID.randomUUID()}.akv.tmp")
                val backup = File(root, ".$id.akv.legacy.bak")
                try {
                    appendJournal("START	$id")
                    original.inputStream().use { encrypted ->
                        plainTemp.outputStream().use { plaintext ->
                            VaultFileCipher.decrypt(encrypted, plaintext, id, keyProvider)
                        }
                    }
                    plainTemp.inputStream().use { plaintext ->
                        encryptedTemp.outputStream().use { encrypted ->
                            VaultFileCipher.encrypt(plaintext, encrypted, id, keyProvider)
                        }
                    }
                    if (!original.renameTo(backup)) throw IOException("Could not stage the legacy vault item for migration.")
                    if (!encryptedTemp.renameTo(original)) {
                        backup.renameTo(original)
                        throw IOException("Could not install the authenticated replacement. The original item was restored.")
                    }
                    // If cleanup is interrupted, startup migration recovery removes this backup
                    // only after verifying that the replacement path already exists.
                    if (!deleteLegacyBackup(backup)) {
                        throw IOException("The legacy migration backup could not be deleted; the legacy key was retained.")
                    }
                    appendJournal("COMPLETE	$id")
                    migrated++
                } finally {
                    plainTemp.delete()
                    encryptedTemp.delete()
                }
            }
            val remaining = countLegacyArtifacts()
            if (remaining == 0) keyProvider.deleteLegacyKey()
            VaultMigrationReport(migrated, remaining)
            }
        }
    }

    private fun recoverInterruptedMigrations() {
        root.listFiles().orEmpty().filter { it.name.endsWith(".akv.legacy.bak") }.forEach { backup ->
            val targetName = backup.name.removePrefix(".").removeSuffix(".legacy.bak")
            val target = File(root, targetName)
            val id = validateId(target.name.removeSuffix(".akv"))
            // A path existing is not proof that the replacement was completely installed.
            // Verify the AKV2 header and GCM tag before discarding the only legacy copy.
            if (target.isFile && isAuthenticatedCurrentFile(target, id)) {
                if (!deleteLegacyBackup(backup)) {
                    throw IOException("Could not remove the verified legacy migration backup; the legacy key was retained.")
                }
            } else {
                val damagedTarget = File(root, ".migration-$id-${UUID.randomUUID()}.invalid")
                if (target.exists() && !target.renameTo(damagedTarget)) {
                    throw IOException("Could not preserve the incomplete migration target; legacy backup retained.")
                }
                if (!backup.renameTo(target)) {
                    if (damagedTarget.exists()) damagedTarget.renameTo(target)
                    throw IOException("Could not restore the original legacy vault item; backup retained.")
                }
                damagedTarget.delete()
            }
        }
        root.listFiles().orEmpty()
            .filter { it.name.startsWith(".migration-") && it.name.endsWith(".tmp") }
            .forEach { it.delete() }
    }

    private fun isAuthenticatedCurrentFile(file: File, itemId: String): Boolean = runCatching {
        file.inputStream().use { encrypted ->
            if (!VaultFileCipher.isCurrent(encrypted)) return@runCatching false
        }
        file.inputStream().use { encrypted ->
            VaultFileCipher.decrypt(encrypted, DiscardOutputStream, itemId, keyProvider)
        }
        true
    }.getOrDefault(false)

    /** Counts both legacy ciphertext and staged legacy backups before key retirement. */
    private fun countLegacyArtifacts(): Int = root.listFiles().orEmpty().count { file ->
        file.isFile && (file.name.endsWith(".akv.legacy.bak") ||
            (file.name.endsWith(".akv") && runCatching {
                file.inputStream().use { VaultFileCipher.isLegacy(it) }
            }.getOrDefault(false)))
    }

    private fun appendJournal(entry: String) {
        val journal = File(root, "migration-v2.journal")
        FileOutputStream(journal, true).use { stream ->
            stream.write((entry + "\n").toByteArray(Charsets.UTF_8))
            stream.fd.sync()
        }
    }

    private fun encryptedFile(itemId: String): File {
        val file = File(root, validateId(itemId) + ".akv")
        if (!file.isFile) throw IOException("Vault item not found.")
        return file
    }

    private fun validateId(value: String): String {
        require(value.matches(Regex("[a-fA-F0-9-]{36}"))) { "Invalid vault item identifier." }
        return value
    }
}
