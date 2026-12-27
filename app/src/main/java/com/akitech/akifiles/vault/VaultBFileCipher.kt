package com.akitech.akifiles.vault

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec

/** Separate AKV3 envelope; does not modify the AKV1/AKV2 codec. */
internal object VaultBFileCipher {
    private val MAGIC = byteArrayOf(0x41, 0x4b, 0x56, 0x33)
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private fun aad(vaultId: String, itemId: String) =
        "AKV3|${java.util.UUID.fromString(vaultId)}|${java.util.UUID.fromString(itemId)}".toByteArray(Charsets.UTF_8)

    fun encrypt(input: InputStream, output: OutputStream, vaultId: String, itemId: String, key: Key) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val nonce = cipher.iv ?: error("Keystore did not provide a GCM nonce.")
        require(nonce.size == NONCE_BYTES)
        cipher.updateAAD(aad(vaultId, itemId))
        DataOutputStream(output).apply { write(MAGIC); write(nonce); flush() }
        // CipherOutputStream must finalize GCM, but must not close the caller-owned file
        // descriptor: VaultBStorage still needs to fsync it before verification/promotion.
        val nonClosing = object : FilterOutputStream(output) {
            override fun close() { flush() }
        }
        CipherOutputStream(nonClosing, cipher).use { encrypted ->
            input.use { it.copyTo(encrypted, 64 * 1024) }
        }
        output.flush()
    }

    fun decrypt(input: InputStream, output: OutputStream, vaultId: String, itemId: String, key: Key) {
        val header = DataInputStream(input)
        val magic = ByteArray(MAGIC.size)
        header.readFully(magic)
        require(magic.contentEquals(MAGIC)) { "Unsupported VAULT-B envelope." }
        val nonce = ByteArray(NONCE_BYTES)
        header.readFully(nonce)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(aad(vaultId, itemId))
        }
        CipherInputStream(header, cipher).use { it.copyTo(output, 64 * 1024) }
        output.flush()
    }
}
