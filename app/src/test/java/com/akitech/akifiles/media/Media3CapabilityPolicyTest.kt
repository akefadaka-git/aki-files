package com.akitech.akifiles.media

import org.junit.Assert.assertEquals
import org.junit.Test

class Media3CapabilityPolicyTest {
    @Test
    fun audioMimeExposesOnlyImplementedTransportCapabilities() {
        val source = MediaSource(
            id = "audio-1",
            contentUri = "content://media/audio/1",
            displayName = "track.mp3",
            mimeType = "audio/mpeg"
        )
        assertEquals(
            setOf(MediaCapability.SEEK, MediaCapability.PLAYBACK_SPEED),
            Media3CapabilityPolicy.forSource(source)
        )
    }

    @Test
    fun videoExtensionFallbackExposesOnlyImplementedTransportCapabilities() {
        val source = MediaSource(
            id = "video-1",
            contentUri = "content://media/video/1/movie.mkv",
            displayName = "movie.mkv",
            mimeType = null
        )
        assertEquals(
            setOf(MediaCapability.SEEK, MediaCapability.PLAYBACK_SPEED),
            Media3CapabilityPolicy.forSource(source)
        )
    }

    @Test
    fun imageAndUnknownSourcesDoNotExposePlaybackControls() {
        val image = MediaSource(
            id = "image-1",
            contentUri = "content://media/images/1",
            displayName = "photo.jpg",
            mimeType = "image/jpeg"
        )
        val unknown = MediaSource(
            id = "other-1",
            contentUri = "content://media/files/1",
            displayName = "payload.bin",
            mimeType = null
        )
        assertEquals(emptySet<MediaCapability>(), Media3CapabilityPolicy.forSource(image))
        assertEquals(emptySet<MediaCapability>(), Media3CapabilityPolicy.forSource(unknown))
    }
}
