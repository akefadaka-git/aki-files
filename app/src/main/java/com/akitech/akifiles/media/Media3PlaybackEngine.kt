package com.akitech.akifiles.media

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Media3 implementation of the host-neutral playback contracts.
 *
 * The host owns URI permission acquisition and lifetime. This adapter accepts
 * only content URIs and never resolves a path or copies media into app storage.
 * It deliberately does not claim background playback: that requires the host's
 * MediaSessionService integration rather than a UI-owned ExoPlayer instance.
 */
class Media3PlaybackEngine(context: Context) : MediaPlaybackEngine {
    private val appContext = context.applicationContext

    override fun capabilitiesFor(source: MediaSource): Set<MediaCapability> =
        Media3CapabilityPolicy.forSource(source)

    override fun createSession(): MediaPlaybackSession {
        checkMainThread()
        return Media3PlaybackSession(ExoPlayer.Builder(appContext).build())
    }
}

private class Media3PlaybackSession(
    private val player: ExoPlayer
) : MediaPlaybackSession {
    private var listener: MediaPlaybackListener? = null
    private var closed = false

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = publish()
        override fun onPlayerError(error: PlaybackException) = publish()
    }

    init {
        player.addListener(playerListener)
    }

    override fun setListener(listener: MediaPlaybackListener?) {
        checkUsable()
        this.listener = listener
        listener?.onPlaybackChanged(snapshot())
    }

    override fun prepare(source: MediaSource, autoPlay: Boolean) {
        checkUsable()
        val uri = Uri.parse(source.contentUri)
        require(uri.scheme.equals("content", ignoreCase = true)) {
            "Media playback requires a host-granted content URI."
        }
        val item = MediaItem.Builder()
            .setUri(uri)
            .setMimeType(source.mimeType)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(source.displayName)
                    .build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        if (autoPlay) player.play() else player.pause()
        publish()
    }

    override fun play() {
        checkUsable()
        player.play()
    }

    override fun pause() {
        checkUsable()
        player.pause()
    }

    override fun seekTo(positionMs: Long) {
        checkUsable()
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    override fun setPlaybackSpeed(speed: Float) {
        checkUsable()
        require(speed.isFinite() && speed > 0f) { "Playback speed must be finite and positive." }
        player.setPlaybackSpeed(speed)
    }

    override fun snapshot(): MediaPlaybackSnapshot {
        checkUsable()
        val duration = player.duration.takeIf { it >= 0L }
        val status = when {
            player.playerError != null -> MediaPlaybackStatus.ERROR
            player.playbackState == Player.STATE_BUFFERING -> MediaPlaybackStatus.BUFFERING
            player.playbackState == Player.STATE_ENDED -> MediaPlaybackStatus.ENDED
            player.playbackState == Player.STATE_READY && player.isPlaying -> MediaPlaybackStatus.PLAYING
            player.playbackState == Player.STATE_READY -> MediaPlaybackStatus.PAUSED
            else -> MediaPlaybackStatus.IDLE
        }
        return MediaPlaybackSnapshot(
            status = status,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            playbackSpeed = player.playbackParameters.speed,
            errorMessage = player.playerError?.message
        )
    }

    override fun close() {
        if (closed) return
        checkMainThread()
        closed = true
        listener = null
        player.removeListener(playerListener)
        player.release()
    }

    private fun publish() {
        if (!closed) listener?.onPlaybackChanged(snapshot())
    }

    private fun checkUsable() {
        checkMainThread()
        check(!closed) { "Playback session is already closed." }
    }
}

internal object Media3CapabilityPolicy {
    private val audioExtensions = setOf("aac", "flac", "m4a", "mp3", "ogg", "opus", "wav", "wma")
    private val videoExtensions = setOf("3gp", "avi", "mkv", "mov", "mp4", "mpeg", "mpg", "webm")

    fun forSource(source: MediaSource): Set<MediaCapability> {
        val mime = source.mimeType?.substringBefore(';')?.trim()?.lowercase()
        // Keep this policy JVM-testable: android.net.Uri is a framework stub in
        // local unit tests and Uri.parse() is not implemented by the test runtime.
        val uriPath = source.contentUri.substringBefore('?').substringBefore('#')
        val uriFileName = uriPath.substringAfterLast('/')
        val displayExtension = source.displayName.substringAfterLast('.', "").lowercase()
        val uriExtension = uriFileName.substringAfterLast('.', "").lowercase()
        val extension = displayExtension.ifBlank { uriExtension }
        val audioOrVideo = mime?.startsWith("audio/") == true ||
            mime?.startsWith("video/") == true ||
            extension in audioExtensions ||
            extension in videoExtensions
        return if (audioOrVideo) {
            setOf(MediaCapability.SEEK, MediaCapability.PLAYBACK_SPEED)
        } else {
            emptySet()
        }
    }
}

private fun checkMainThread() {
    check(Looper.myLooper() == Looper.getMainLooper()) {
        "Media3 playback sessions must be accessed on the main thread."
    }
}
