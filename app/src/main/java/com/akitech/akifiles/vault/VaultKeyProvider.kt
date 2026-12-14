package com.akitech.akifiles.vault

import javax.crypto.SecretKey

/** Supplies the vault encryption key and enforces recent user authentication. */
internal interface VaultKeyProvider {
    fun getOrCreateKey(): SecretKey
    fun requireAuthorized()
}
