package com.akitech.akifiles

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.media3.common.util.UnstableApi
import com.akitech.akifiles.ui.AkiFilesApp
import com.akitech.akifiles.ui.theme.AkiFilesTheme

@UnstableApi
class MainActivity : ComponentActivity() {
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
