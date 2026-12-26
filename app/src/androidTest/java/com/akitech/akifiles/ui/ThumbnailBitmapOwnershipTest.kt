package com.akitech.akifiles.ui

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThumbnailBitmapOwnershipTest {
    @Test
    fun successfulDecodeTransfersBitmapOwnershipToCaller() {
        val expected = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)

        val actual = kotlinx.coroutines.runBlocking {
            decodeThumbnailWithOwnership { expected }
        }

        assertSame(expected, actual)
        assertFalse(expected.isRecycled)
        expected.recycle()
    }

    @Test
    fun nullDecodeReturnsNull() {
        val actual = kotlinx.coroutines.runBlocking {
            decodeThumbnailWithOwnership { null }
        }

        assertNull(actual)
    }

    @Test
    fun bitmapProducedAfterCancellationIsRecycledInsteadOfAbandoned() {
        val decoderStarted = CountDownLatch(1)
        val allowDecoderToFinish = CountDownLatch(1)
        val decoderFinished = CountDownLatch(1)
        val producedBitmap = AtomicReference<Bitmap?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        scope.launch {
            try {
                decodeThumbnailWithOwnership {
                    decoderStarted.countDown()
                    var released = false
                    while (!released) {
                        try {
                            allowDecoderToFinish.await()
                            released = true
                        } catch (_: InterruptedException) {
                            // Model a blocking platform decoder that completes despite cancellation.
                        }
                    }
                    Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                        .also { producedBitmap.set(it) }
                }
            } catch (_: CancellationException) {
                // Expected: the caller was cancelled while the blocking decoder was running.
            } finally {
                decoderFinished.countDown()
            }
        }.also { job ->
            assertTrue(decoderStarted.await(5, TimeUnit.SECONDS))
            job.cancel()
            allowDecoderToFinish.countDown()
            assertTrue(decoderFinished.await(10, TimeUnit.SECONDS))
        }

        val bitmap = producedBitmap.get()
        assertNotNull(bitmap)
        assertTrue("Bitmap must be recycled when cancellation prevents ownership transfer", bitmap!!.isRecycled)
        scope.cancel()
    }
}
