package com.akitech.akifiles.vault

import android.os.Build
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity

/**
 * Initializes the auth-bound Keystore key before prompting, then grants the
 * Keystore's short authentication window only after a successful system prompt.
 *
 * VaultStorage independently enforces that window through Android Keystore;
 * callers must not treat this callback as a substitute for that enforcement.
 */
class VaultBiometricAuthenticator(private val activity: FragmentActivity) {
    fun authenticate(onResult: (Result<Unit>) -> Unit) {
        try {
            // The key must exist before the OS records the user's authentication.
            VaultStorage(activity).prepareAuthenticationKey()
        } catch (error: Exception) {
            onResult(Result.failure(error))
            return
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onResult(Result.success(Unit))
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

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                builder.setAllowedAuthenticators(
                    androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                builder.setDeviceCredentialAllowed(true)
            }
            else -> {
                builder.setAllowedAuthenticators(
                    androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                )
            }
        }

        try {
            prompt.authenticate(builder.build())
        } catch (error: Exception) {
            onResult(Result.failure(error))
        }
    }
}
