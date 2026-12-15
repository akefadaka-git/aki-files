package com.akitech.akifiles

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.media3.common.util.UnstableApi
import com.akitech.akifiles.ui.AkiFilesApp
import com.akitech.akifiles.ui.theme.AkiFilesTheme
import com.akitech.akifiles.vault.VaultBiometricAuthenticator
import com.akitech.akifiles.vault.VaultSession

@UnstableApi
class MainActivity : FragmentActivity() {
    override fun onStop() {
        VaultSession.lock()
        super.onStop()
    }

    @Deprecated("Deprecated by Android; required for API 28-29 Keyguard confirmation.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        VaultBiometricAuthenticator.dispatchCredentialResult(requestCode, resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AkiFilesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AkiFilesApp()
                }
            }
        }
    }
}
