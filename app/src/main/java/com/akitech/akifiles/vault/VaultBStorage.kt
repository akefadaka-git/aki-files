package com.akitech.akifiles.vault

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Additive VAULT-B namespace; never opens the legacy aki-vault directory. */
internal class VaultBStorage(context: Context, vaultId: String, private val keys: KeyAccess = AndroidKeyAccess) {
    val vaultId: String = UUID.fromString(vaultId).toString().also {
        require(it == vaultId) { "VAULT-B vault ID must be a canonical UUID." }
    }

    internal interface KeyAccess {
        fun existing(vaultId: String): Key?
        fun authorize(vaultId: String)
    }
    private object AndroidKeyAccess : KeyAccess {
        override fun existing(vaultId: String): Key? = VaultBKeyStore.getExistingKey(vaultId)
        override fun authorize(vaultId: String) = VaultBKeyStore.requireAuthorized(vaultId)
    }
    private val lock = locks.computeIfAbsent(this.vaultId) { Any() }
    private val root = File(context.applicationContext.noBackupFilesDir, "aki-vault-v3/$vaultId").apply {
        if (!exists() && !mkdirs()) throw IOException("Could not create VAULT-B storage.")
        if (!isDirectory) throw IOException("VAULT-B path is not a directory.")
    }
    private val journal = File(root, ".transactions")

    /** Caller retains source; this operation only creates a new encrypted destination. */
    fun put(itemId: String = UUID.randomUUID().toString(), source: InputStream): Result<String> = synchronized(lock) {
        runCatching {
            val id = canonicalId(itemId)
            keys.authorize(vaultId)
            val key = keys.existing(vaultId) ?: throw IOException("VAULT-B key unavailable; source unchanged.")
            recoverLocked(key)
            check(!File(root, "$id.akv3").exists()) { "VAULT-B item already exists." }
            check(id !in readJournalStates()) { "VAULT-B item identifier has already been used." }
            val target = File(root, "$id.akv3")
            val pending = File(root, ".$id.pending")
            append("START\t$id")
            try {
                FileOutputStream(pending).use { out ->
                    VaultBFileCipher.encrypt(source, out, vaultId, id, key)
                    out.fd.sync()
                }
                verify(pending, id, key)
                if (!pending.renameTo(target)) throw IOException("Could not promote verified ciphertext.")
                append("COMPLETE\t$id")
                id
            } catch (failure: Exception) {
                pending.delete()
                throw failure
            }
        }
    }

    /** Authenticates complete ciphertext before exposing a second streaming read. */
    fun export(itemId: String, output: OutputStream): Result<Unit> = synchronized(lock) {
        runCatching {
            val id = canonicalId(itemId)
            keys.authorize(vaultId)
            val key = keys.existing(vaultId) ?: throw IOException("VAULT-B key unavailable; ciphertext preserved.")
            val file = File(root, "$id.akv3")
            if (!file.isFile) throw IOException("VAULT-B item does not exist.")
            verify(file, id, key)
            file.inputStream().use { VaultBFileCipher.decrypt(it, output, vaultId, id, key) }
            output.flush()
            Unit
        }
    }

    fun listItems(): List<String> = root.listFiles().orEmpty()
        .filter { it.isFile && it.name.endsWith(".akv3") }.map { it.name.removeSuffix(".akv3") }.sorted()

    /** Idempotent after process death; missing key causes no recovery mutation. */
    fun recover(): Result<Unit> = synchronized(lock) {
        runCatching {
            val key = keys.existing(vaultId) ?: throw IOException("VAULT-B key unavailable; no recovery changes made.")
            recoverLocked(key)
        }
    }

    private fun recoverLocked(key: Key) {
        // Parse and validate the complete journal before performing any filesystem mutation.
        val states = readJournalStates()
        states.forEach { (id, events) ->
            if (events == listOf("START")) {
                val target = File(root, "$id.akv3")
                val pending = File(root, ".$id.pending")
                if (target.isFile) {
                    try {
                        verify(target, id, key)
                        append("COMPLETE\t$id")
                        pending.delete()
                    } catch (failure: Exception) {
                        val quarantine = File(root, ".$id.invalid")
                        if (!target.renameTo(quarantine)) throw IOException("Could not quarantine invalid destination.")
                        pending.delete()
                        append("ABORT\t$id")
                        throw IOException("Invalid destination quarantined; source remains untouched.", failure)
                    }
                } else {
                    pending.delete()
                    append("ABORT\t$id")
                }
            }
        }
        root.listFiles().orEmpty().filter { it.isFile && it.name.matches(Regex("\\.[0-9a-fA-F-]{36}\\.pending")) }
            .forEach { it.delete() }
    }

    private fun readJournalStates(): Map<String, List<String>> {
        if (!journal.isFile) return emptyMap()
        val states = linkedMapOf<String, MutableList<String>>()
        journal.forEachLine(Charsets.UTF_8) { line ->
            val fields = line.split('\t')
            if (fields.size != 2) throw IOException("Malformed VAULT-B journal record.")
            val event = fields[0]
            val id = canonicalId(fields[1])
            val history = states.getOrPut(id) { mutableListOf() }
            when (history.size) {
                0 -> if (event != "START") throw IOException("VAULT-B journal must begin with START.")
                1 -> if (event != "COMPLETE" && event != "ABORT") throw IOException("Invalid VAULT-B journal transition.")
                else -> throw IOException("VAULT-B journal contains a terminal transaction.")
            }
            history += event
        }
        return states.mapValues { it.value.toList() }
    }

    private fun canonicalId(value: String): String {
        val normalized = try {
            UUID.fromString(value).toString()
        } catch (failure: IllegalArgumentException) {
            throw IOException("Invalid VAULT-B identifier.", failure)
        }
        if (normalized != value) throw IOException("VAULT-B identifier is not canonical.")
        return normalized
    }

    private fun verify(file: File, id: String, key: Key) {
        file.inputStream().use { VaultBFileCipher.decrypt(it, discard, vaultId, id, key) }
    }
    private fun append(record: String) {
        FileOutputStream(journal, true).use { it.write((record + "\n").toByteArray(Charsets.UTF_8)); it.fd.sync() }
    }
    private companion object {
        val locks = ConcurrentHashMap<String, Any>()
        val discard = object : OutputStream() {
            override fun write(value: Int) = Unit
            override fun write(buffer: ByteArray, offset: Int, length: Int) {
                if (offset < 0 || length < 0 || length > buffer.size - offset) throw IndexOutOfBoundsException()
            }
        }
    }
}
