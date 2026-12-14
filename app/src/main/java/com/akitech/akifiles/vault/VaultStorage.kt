package com.akitech.akifiles.vault

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/** App-private no-backup encrypted storage with atomic imports and authenticated exports. */
class VaultStorage internal constructor(
    context: Context,
    private val keyProvider: VaultKeyProvider
) {
    constructor(context: Context) : this(context, VaultKeyStore)

    private val root = File(context.applicationContext.noBackupFilesDir, "aki-vault").apply {
        if (!exists() && !mkdirs()) throw IOException("Could not create the private vault directory.")
        if (!isDirectory) throw IOException("The private vault path is not a directory.")
    }

    suspend fun import(input: InputStream, itemId: String = UUID.randomUUID().toString()): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = validateId(itemId)
                val target = File(root, id + ".akv")
                check(!target.exists()) { "A vault item with this identifier already exists." }
                val temp = File(root, "." + id + "." + UUID.randomUUID() + ".tmp")
                try {
                    input.use { source -> temp.outputStream().use { encrypted -> VaultFileCipher.encrypt(source, encrypted, id, keyProvider) } }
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
            runCatching {
                val source = encryptedFile(itemId)
                val staging = File(root, ".export-" + UUID.randomUUID() + ".tmp")
                try {
                    source.inputStream().use { encrypted ->
                        staging.outputStream().use { plaintext -> VaultFileCipher.decrypt(encrypted, plaintext, validateId(itemId), keyProvider) }
                    }
                    // Release plaintext only after the GCM authentication tag has passed.
                    staging.inputStream().use { plaintext ->
                        plaintext.copyTo(output)
                    }
                    output.flush()
                    Unit
                } finally {
                    staging.delete()
                }
            }
        }

    suspend fun delete(itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            keyProvider.requireAuthorized()
            val file = encryptedFile(itemId)
            if (!file.delete()) throw IOException("The encrypted vault item could not be deleted.")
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
