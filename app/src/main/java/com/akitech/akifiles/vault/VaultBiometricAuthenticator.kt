package com.akitech.akifiles.vault

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity

/**
 * API 30+ uses the authentication-type-aware Keystore policy and BiometricPrompt.
 * API 28-29 use secure device-credential confirmation because legacy timed
 * Keystore keys are authorized by lock-screen authentication, not biometrics.
 */
class VaultBiometricAuthenticator(private val activity: FragmentActivity) {
    fun authenticate(onResult: (Result<Unit>) -> Unit) {
        try {
            VaultStorage(activity).prepareAuthenticationKey()
        } catch (error: Exception) {
            onResult(Result.failure(error))
            return
        }
        if (requiresDeviceCredentialConfirmation(Build.VERSION.SDK_INT)) {
            authenticateWithDeviceCredential(onResult)
        } else {
            authenticateWithBiometricPrompt(onResult)
        }
    }

    private fun authenticateWithDeviceCredential(onResult: (Result<Unit>) -> Unit) {
        val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!keyguard.isDeviceSecure) {
            onResult(Result.failure(IllegalStateException(
                "Set a secure device PIN, password, or pattern before unlocking the vault."
            )))
            return
        }
        val intent = keyguard.createConfirmDeviceCredentialIntent(
            "Unlock AKI FILES vault",
            "Confirm your device credential to authorize encrypted vault access"
        )
        if (intent == null) {
            onResult(Result.failure(IllegalStateException(
                "Secure device-credential confirmation is unavailable."
            )))
            return
        }
        synchronized(VaultBiometricAuthenticator::class.java) {
            pendingCredentialResult = onResult
        }
        try {
            activity.startActivityForResult(intent, CREDENTIAL_REQUEST_CODE)
        } catch (error: Exception) {
            synchronized(VaultBiometricAuthenticator::class.java) { pendingCredentialResult = null }
            onResult(Result.failure(error))
        }
    }

    private fun authenticateWithBiometricPrompt(onResult: (Result<Unit>) -> Unit) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                runCatching { VaultKeyStore.requireAuthorized() }
                    .fold(
                        onSuccess = { onResult(Result.success(Unit)) },
                        onFailure = { onResult(Result.failure(it)) }
                    )
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onResult(Result.failure(IllegalStateException(errString.toString())))
            }
            override fun onAuthenticationFailed() {
                // A non-matching biometric is recoverable; the system prompt remains active.
            }
        }
        val prompt = BiometricPrompt(activity, activity.mainExecutor, callback)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock AKI FILES vault")
            .setSubtitle("Verify your identity to access encrypted files")
            .setAllowedAuthenticators(
                androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        try {
            prompt.authenticate(builder.build())
        } catch (error: Exception) {
            onResult(Result.failure(error))
        }
    }

    companion object {
        private const val CREDENTIAL_REQUEST_CODE = 0xA713
        private var pendingCredentialResult: ((Result<Unit>) -> Unit)? = null

        internal fun requiresDeviceCredentialConfirmation(apiLevel: Int): Boolean =
            apiLevel < Build.VERSION_CODES.R

        @JvmStatic
        fun dispatchCredentialResult(requestCode: Int, resultCode: Int): Boolean {
            if (requestCode != CREDENTIAL_REQUEST_CODE) return false
            val callback = synchronized(VaultBiometricAuthenticator::class.java) {
                pendingCredentialResult.also { pendingCredentialResult = null }
            } ?: return true
            if (resultCode != Activity.RESULT_OK) {
                callback(Result.failure(IllegalStateException("Device authentication was cancelled.")))
                return true
            }
            runCatching { VaultKeyStore.requireAuthorized() }
                .fold(
                    onSuccess = { callback(Result.success(Unit)) },
                    onFailure = { callback(Result.failure(it)) }
                )
            return true
        }
    }
}
