package com.akitech.akifiles.vault

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec

/** AKV1 + 12-byte nonce + ciphertext + 128-bit GCM authentication tag. */
internal object VaultFileCipher {
    private val MAGIC = byteArrayOf(0x41, 0x4b, 0x56, 0x31)
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val BUFFER_BYTES = 64 * 1024

    fun encrypt(input: InputStream, output: OutputStream, itemId: String, keyProvider: VaultKeyProvider = VaultKeyStore) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        // Android Keystore generates the IV when randomized encryption is required.
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
        val nonce = cipher.iv ?: throw IllegalStateException("Android Keystore did not provide a GCM nonce.")
        require(nonce.size == NONCE_BYTES) { "Android Keystore returned an unsupported GCM nonce length." }
        cipher.updateAAD(itemId.toByteArray(Charsets.UTF_8))
        val header = DataOutputStream(output)
        header.write(MAGIC)
        header.write(nonce)
        header.flush()
        CipherOutputStream(output, cipher).use { encrypted ->
            input.use { source -> source.copyTo(encrypted, BUFFER_BYTES) }
        }
    }

    fun decrypt(input: InputStream, output: OutputStream, itemId: String, keyProvider: VaultKeyProvider = VaultKeyStore) {
        val header = DataInputStream(input)
        val magic = ByteArray(MAGIC.size)
        header.readFully(magic)
        require(magic.contentEquals(MAGIC)) { "Unsupported or damaged AKI vault file." }
        val nonce = ByteArray(NONCE_BYTES)
        header.readFully(nonce)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, VaultKeyStore.getOrCreateKey(), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(itemId.toByteArray(Charsets.UTF_8))
        }
        CipherInputStream(header, cipher).use { decrypted -> decrypted.copyTo(output, BUFFER_BYTES) }
        output.flush()
    }
}
