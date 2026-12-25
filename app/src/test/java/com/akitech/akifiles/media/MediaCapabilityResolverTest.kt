package com.akitech.akifiles.media

import com.akitech.akifiles.storage.FileOpenRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCapabilityResolverTest {
    private fun resolve(mime: String?, name: String?) =
        MediaCapabilityResolver.resolve(FileOpenRouter.resolve(mime, name), name)

    @Test
    fun keepsStillImageCapabilitiesAndDoesNotClaimAnimation() {
        val media = resolve("image/jpeg", "photo.jpg")
        assertEquals(MediaKind.STILL_IMAGE, media.kind)
        assertTrue(media.supports(MediaCapability.ZOOM))
        assertTrue(media.supports(MediaCapability.PAN))
        assertTrue(media.supports(MediaCapability.ROTATE))
        assertFalse(media.supports(MediaCapability.ANIMATION_PLAYBACK))
        assertFalse(media.animationFormat)
    }

    @Test
    fun identifiesGifAsAnimatedImageWithFrameControls() {
        val byExtension = resolve(null, "animation.GIF")
        val byMime = resolve("image/gif", "animation.bin")
        listOf(byExtension, byMime).forEach { media ->
            assertEquals(MediaKind.ANIMATED_IMAGE, media.kind)
            assertTrue(media.animationFormat)
            assertTrue(media.supports(MediaCapability.ANIMATION_PLAYBACK))
            assertTrue(media.supports(MediaCapability.FRAME_STEP))
            assertTrue(media.supports(MediaCapability.ZOOM))
        }
    }

    @Test
    fun videoCapabilitiesAreDistinctFromAudioCapabilities() {
        val video = resolve("video/mp4", "clip.mp4")
        assertEquals(MediaKind.VIDEO, video.kind)
        assertTrue(video.supports(MediaCapability.SUBTITLES))
        assertTrue(video.supports(MediaCapability.AUDIO_TRACKS))
        assertTrue(video.supports(MediaCapability.ASPECT_RATIO))
        assertFalse(video.supports(MediaCapability.BACKGROUND_PLAYBACK))

        val audio = resolve("audio/mpeg", "track.mp3")
        assertEquals(MediaKind.AUDIO, audio.kind)
        assertTrue(audio.supports(MediaCapability.BACKGROUND_PLAYBACK))
        assertTrue(audio.supports(MediaCapability.QUEUE))
        assertTrue(audio.supports(MediaCapability.SLEEP_TIMER))
        assertFalse(audio.supports(MediaCapability.SUBTITLES))
    }

    @Test
    fun documentAndUnknownFormatsOnlyExposeSafeCommonActions() {
        val pdf = resolve("application/pdf", "manual.pdf")
        assertEquals(MediaKind.DOCUMENT, pdf.kind)
        assertFalse(pdf.supports(MediaCapability.PLAYBACK_SPEED))

        val unknown = resolve(null, "opaque.custom")
        assertEquals(MediaKind.OTHER, unknown.kind)
        assertTrue(unknown.supports(MediaCapability.OPEN_WITH))
        assertFalse(unknown.supports(MediaCapability.SEEK))
    }

    @Test
    fun explicitMimeRouteRemainsAuthoritativeForClassification() {
        val media = resolve("text/plain", "misleading.gif")
        assertEquals(MediaKind.DOCUMENT, media.kind)
        assertFalse(media.animationFormat)
    }
}
