package com.akitech.akifiles.ui

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.documentfile.provider.DocumentFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression coverage for the existing built-in still-image viewer.
 * Uses an isolated Compose test host so the application's MainActivity
 * content setup cannot conflict with the test's content.
 */
@RunWith(AndroidJUnit4::class)
class ImageViewerRegressionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var imageFile: File

    @Before
    fun createTestImage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        imageFile = File(context.cacheDir, "image-regression.png")
        val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        try {
            imageFile.outputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            }
        } finally {
            bitmap.recycle()
        }
    }

    @After
    fun removeTestImage() {
        imageFile.delete()
    }

    @Test
    fun existingImageViewerDecodesAndDisplaysSelectedImage() {
        val document = DocumentFile.fromFile(imageFile)
        composeRule.setContent {
            MaterialTheme {
                ImageViewerDialog(
                    images = listOf(document),
                    startIndex = 0,
                    onDismiss = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasContentDescription("image-regression.png"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeRule.onAllNodes(hasContentDescription("image-regression.png"))
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithText("1 / 1").fetchSemanticsNode()
    }
}
