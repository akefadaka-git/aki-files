package com.akitech.akifiles.vault

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import java.security.KeyFactory
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Non-exportable AES-256 key that requires recent strong user authentication. */
internal object VaultKeyStore : VaultKeyProvider {
    private const val STORE = "AndroidKeyStore"
    private const val ALIAS = "com.akitech.akifiles.vault.master.v1"
    const val AUTHENTICATION_WINDOW_SECONDS = 30

    @Synchronized
    override fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { existing ->
            val info = KeyFactory.getInstance(existing.algorithm, STORE)
                .getKeySpec(existing, KeyInfo::class.java)
            check(info.isUserAuthenticationRequired) {
                "An older vault key must be securely migrated before biometric protection can be enabled."
            }
            return existing
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
        generator.init(buildKeySpec())
        return generator.generateKey()
    }

    /** Exposes the immutable policy spec for tests without requiring a configured lock screen. */
    internal fun buildKeySpec(): KeyGenParameterSpec {
        val builder = KeyGenParameterSpec.Builder(
            ALIAS,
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


    }

    /** Performs a real Keystore operation so destructive actions are also auth-gated. */
    override fun requireAuthorized() {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.doFinal(byteArrayOf())
    }

    @Synchronized
    fun deleteKey() {
        val store = KeyStore.getInstance(STORE).apply { load(null) }
        if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
    }
}
