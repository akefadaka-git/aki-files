package com.akitech.akifiles.vault

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec

/** AKV2 uses the authentication-bound key; AKV1 remains readable only with the legacy key. */
internal object VaultFileCipher {
    private val MAGIC_V1 = byteArrayOf(0x41, 0x4b, 0x56, 0x31)
    private val MAGIC_V2 = byteArrayOf(0x41, 0x4b, 0x56, 0x32)
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val BUFFER_BYTES = 64 * 1024

    fun isLegacy(input: InputStream): Boolean {
        val magic = ByteArray(MAGIC_V1.size)
        DataInputStream(input).use { it.readFully(magic) }
        return magic.contentEquals(MAGIC_V1)
    }

    fun isCurrent(input: InputStream): Boolean {
        val magic = ByteArray(MAGIC_V2.size)
        DataInputStream(input).use { it.readFully(magic) }
        return magic.contentEquals(MAGIC_V2)
    }

    fun encrypt(input: InputStream, output: OutputStream, itemId: String, keyProvider: VaultKeyProvider = VaultKeyStore) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
        val nonce = cipher.iv ?: throw IllegalStateException("Android Keystore did not provide a GCM nonce.")
        require(nonce.size == NONCE_BYTES) { "Android Keystore returned an unsupported GCM nonce length." }
        cipher.updateAAD(itemId.toByteArray(Charsets.UTF_8))
        val header = DataOutputStream(output)
        header.write(MAGIC_V2)
        header.write(nonce)
        header.flush()
        CipherOutputStream(output, cipher).use { encrypted ->
            input.use { source -> source.copyTo(encrypted, BUFFER_BYTES) }
        }
    }

    fun decrypt(input: InputStream, output: OutputStream, itemId: String, keyProvider: VaultKeyProvider = VaultKeyStore) {
        val header = DataInputStream(input)
        val magic = ByteArray(MAGIC_V1.size)
        header.readFully(magic)
        val key = when {
            magic.contentEquals(MAGIC_V1) -> keyProvider.getLegacyKey()
                ?: throw IllegalStateException("The legacy vault key is unavailable. Encrypted data has been preserved.")
            magic.contentEquals(MAGIC_V2) -> keyProvider.getExistingKey()
                ?: throw IllegalStateException("The vault key is unavailable. Encrypted data has been preserved.")
            else -> throw IllegalArgumentException("Unsupported or damaged AKI vault file.")
        }
        val nonce = ByteArray(NONCE_BYTES)
        header.readFully(nonce)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(itemId.toByteArray(Charsets.UTF_8))
        }
        CipherInputStream(header, cipher).use { decrypted -> decrypted.copyTo(output, BUFFER_BYTES) }
        output.flush()
    }
}
