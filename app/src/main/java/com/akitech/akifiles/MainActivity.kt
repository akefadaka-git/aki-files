package com.akitech.akifiles

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.content.res.Configuration
import android.util.Rational
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.media3.common.util.UnstableApi
import com.akitech.akifiles.ui.AkiFilesApp
import com.akitech.akifiles.ui.theme.AkiFilesTheme
import com.akitech.akifiles.vault.VaultBiometricAuthenticator
import com.akitech.akifiles.vault.VaultSession

@UnstableApi
class MainActivity : FragmentActivity() {
    private val pictureInPictureMode = mutableStateOf(false)
    private var enteredPictureInPictureDuringLifetime = false

    fun enterVideoPictureInPicture(videoWidth: Int = 0, videoHeight: Int = 0) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val requestedRatio = if (videoWidth > 0 && videoHeight > 0) {
                videoWidth.toFloat() / videoHeight.toFloat()
            } else {
                16f / 9f
            }
            val safeRatio = requestedRatio.coerceIn(1f / 2.39f, 2.39f)
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational((safeRatio * 1000).toInt().coerceAtLeast(1), 1000))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pictureInPictureMode.value = isInPictureInPictureMode
        if (isInPictureInPictureMode) enteredPictureInPictureDuringLifetime = true
    }

    override fun onStop() {
        VaultSession.lock()
        super.onStop()
    }

    override fun onDestroy() {
        // Dismissing the PiP task must terminate the video session, not leave its
        // foreground MediaSessionService playing audio after the picture is gone.
        if (isFinishing && enteredPictureInPictureDuringLifetime) {
            stopService(Intent(this, com.akitech.akifiles.media.MusicPlaybackService::class.java))
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated by Android; required for API 28-29 Keyguard confirmation.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        VaultBiometricAuthenticator.dispatchCredentialResult(requestCode, resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            AkiFilesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AkiFilesApp(isInPictureInPictureMode = pictureInPictureMode.value)
                }
            }
        }
    }
}
