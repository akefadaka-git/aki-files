package com.akitech.akifiles.media

import com.akitech.akifiles.storage.BuiltInViewer
import com.akitech.akifiles.storage.FileOpenRoute

/**
 * UI- and player-neutral description of the media presented to a host.
 *
 * This model intentionally describes capabilities, not promises about codecs.
 * Runtime renderer/decoder support must still be verified by the playback engine.
 */
enum class MediaKind {
    STILL_IMAGE,
    ANIMATED_IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    OTHER
}

enum class MediaCapability {
    ZOOM,
    PAN,
    ROTATE,
    SLIDESHOW,
    ANIMATION_PLAYBACK,
    FRAME_STEP,
    SEEK,
    PLAYBACK_SPEED,
    ASPECT_RATIO,
    AUDIO_TRACKS,
    SUBTITLES,
    BACKGROUND_PLAYBACK,
    QUEUE,
    REPEAT,
    SHUFFLE,
    SLEEP_TIMER,
    EQUALIZER_IF_SUPPORTED,
    METADATA,
    SHARE,
    OPEN_WITH
}

data class MediaDescriptor(
    val kind: MediaKind,
    val mimeType: String?,
    val extension: String?,
    val capabilities: Set<MediaCapability>,
    /** True only when animation is inherent in the recognized format. */
    val animationFormat: Boolean = false
) {
    fun supports(capability: MediaCapability): Boolean = capability in capabilities
}

object MediaCapabilityResolver {
    private val stillImageCapabilities = setOf(
        MediaCapability.ZOOM,
        MediaCapability.PAN,
        MediaCapability.ROTATE,
        MediaCapability.SLIDESHOW,
        MediaCapability.METADATA,
        MediaCapability.SHARE,
        MediaCapability.OPEN_WITH
    )

    private val animatedImageCapabilities = stillImageCapabilities + setOf(
        MediaCapability.ANIMATION_PLAYBACK,
        MediaCapability.FRAME_STEP
    )

    private val videoCapabilities = setOf(
        MediaCapability.SEEK,
        MediaCapability.PLAYBACK_SPEED,
        MediaCapability.ASPECT_RATIO,
        MediaCapability.AUDIO_TRACKS,
        MediaCapability.SUBTITLES,
        MediaCapability.METADATA,
        MediaCapability.SHARE,
        MediaCapability.OPEN_WITH
    )

    private val audioCapabilities = setOf(
        MediaCapability.SEEK,
        MediaCapability.PLAYBACK_SPEED,
        MediaCapability.BACKGROUND_PLAYBACK,
        MediaCapability.QUEUE,
        MediaCapability.REPEAT,
        MediaCapability.SHUFFLE,
        MediaCapability.SLEEP_TIMER,
        MediaCapability.EQUALIZER_IF_SUPPORTED,
        MediaCapability.METADATA,
        MediaCapability.SHARE,
        MediaCapability.OPEN_WITH
    )

    private val documentCapabilities = setOf(
        MediaCapability.METADATA,
        MediaCapability.SHARE,
        MediaCapability.OPEN_WITH
    )

    /**
     * Adapts the established file-open route into a richer media capability
     * descriptor. The route remains authoritative for existing open behavior.
     */
    fun resolve(route: FileOpenRoute, displayName: String?): MediaDescriptor {
        val extension = displayName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }

        val isGif = extension == "gif" || route.effectiveMimeType == "image/gif"
        val kind = when (route.viewer) {
            BuiltInViewer.IMAGE -> if (isGif) MediaKind.ANIMATED_IMAGE else MediaKind.STILL_IMAGE
            BuiltInViewer.VIDEO -> MediaKind.VIDEO
            BuiltInViewer.AUDIO -> MediaKind.AUDIO
            BuiltInViewer.PDF, BuiltInViewer.TEXT -> MediaKind.DOCUMENT
            BuiltInViewer.EXTERNAL_APP -> MediaKind.OTHER
        }

        val capabilities = when (kind) {
            MediaKind.STILL_IMAGE -> stillImageCapabilities
            MediaKind.ANIMATED_IMAGE -> animatedImageCapabilities
            MediaKind.VIDEO -> videoCapabilities
            MediaKind.AUDIO -> audioCapabilities
            MediaKind.DOCUMENT -> documentCapabilities
            MediaKind.OTHER -> setOf(MediaCapability.METADATA, MediaCapability.SHARE, MediaCapability.OPEN_WITH)
        }

        return MediaDescriptor(
            kind = kind,
            mimeType = route.effectiveMimeType,
            extension = extension,
            capabilities = capabilities,
            animationFormat = kind == MediaKind.ANIMATED_IMAGE
        )
    }
}
