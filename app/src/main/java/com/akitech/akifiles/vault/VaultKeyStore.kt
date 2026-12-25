package com.akitech.akifiles.vault

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import javax.crypto.SecretKeyFactory
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Versioned non-exportable AES-256 keys; v2 requires recent strong user authentication. */
internal object VaultKeyStore : VaultKeyProvider {
    private const val STORE = "AndroidKeyStore"
    private const val LEGACY_ALIAS = "com.akitech.akifiles.vault.master.v1"
    private const val CURRENT_ALIAS = "com.akitech.akifiles.vault.master.v2"
    const val AUTHENTICATION_WINDOW_SECONDS = 30

    @Synchronized
    override fun getExistingKey(): SecretKey? {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        val existing = store.getKey(CURRENT_ALIAS, null) as? SecretKey ?: return null
        val info = SecretKeyFactory.getInstance(existing.algorithm, STORE)
            .getKeySpec(existing, KeyInfo::class.java) as KeyInfo
        check(info.isUserAuthenticationRequired()) {
            "The current vault key does not enforce user authentication."
        }
        return existing
    }

    @Synchronized
    override fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        generator.init(buildKeySpec())
        return generator.generateKey()
    }

    @Synchronized
    override fun getLegacyKey(): SecretKey? {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        return store.getKey(LEGACY_ALIAS, null) as? SecretKey
    }

    @Synchronized
    override fun deleteLegacyKey() {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        if (store.containsAlias(LEGACY_ALIAS)) store.deleteEntry(LEGACY_ALIAS)
    }

    internal fun buildKeySpec(): KeyGenParameterSpec {
        val builder = KeyGenParameterSpec.Builder(
            CURRENT_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                AUTHENTICATION_WINDOW_SECONDS,
                KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
            )
        } else {
            builder.setUserAuthenticationValidityDurationSeconds(AUTHENTICATION_WINDOW_SECONDS)
        }
        return builder.build()
    }

    /** Performs a real Keystore operation; never creates a replacement key during authorization. */
    override fun requireAuthorized() {
        val key = getExistingKey()
            ?: throw IllegalStateException("The vault key is unavailable. Encrypted data has been preserved.")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.doFinal(byteArrayOf())
    }
}
