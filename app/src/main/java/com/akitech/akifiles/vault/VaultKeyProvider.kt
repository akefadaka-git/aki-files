package com.akitech.akifiles.vault

import javax.crypto.SecretKey

/** Supplies versioned vault keys and enforces recent user authentication. */
internal interface VaultKeyProvider {
    fun getOrCreateKey(): SecretKey
    fun getExistingKey(): SecretKey? = getOrCreateKey()
    fun getLegacyKey(): SecretKey? = null
    fun deleteLegacyKey() = Unit
    fun requireAuthorized()
}
