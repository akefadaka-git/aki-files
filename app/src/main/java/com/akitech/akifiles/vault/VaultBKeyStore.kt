package com.akitech.akifiles.vault

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

/** Additive VAULT-B keys. Never accesses the AKV1/AKV2 aliases. */
internal object VaultBKeyStore {
    private const val STORE = "AndroidKeyStore"
    private const val PREFIX = "com.akitech.akifiles.vault.v3."
    private const val AUTH_SECONDS = 30
    private fun alias(vaultId: String) = PREFIX + java.util.UUID.fromString(vaultId).toString()

    @Synchronized fun getExistingKey(vaultId: String): SecretKey? {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        val key = store.getKey(alias(vaultId), null) as? SecretKey ?: return null
        val info = SecretKeyFactory.getInstance(key.algorithm, STORE).getKeySpec(key, KeyInfo::class.java) as KeyInfo
        check(info.isUserAuthenticationRequired()) { "VAULT-B key authentication policy is invalid." }
        return key
    }

    /** Only for a new vault before any ciphertext exists. */
    @Synchronized fun createKey(vaultId: String): SecretKey {
        getExistingKey(vaultId)?.let { return it }
        val builder = KeyGenParameterSpec.Builder(alias(vaultId), KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).setUserAuthenticationRequired(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(AUTH_SECONDS, KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL)
        } else builder.setUserAuthenticationValidityDurationSeconds(AUTH_SECONDS)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).run { init(builder.build()); generateKey() }
    }

    /** Real Keystore operation; never creates a missing key. */
    fun requireAuthorized(vaultId: String) {
        val key = getExistingKey(vaultId) ?: throw IllegalStateException("VAULT-B key unavailable; ciphertext preserved.")
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key); doFinal(byteArrayOf()) }
    }
}
