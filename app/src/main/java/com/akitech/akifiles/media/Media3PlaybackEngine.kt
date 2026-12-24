package com.akitech.akifiles.media

import android.content.Context
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import java.net.URI

/**
 * Media3 implementation of the host-neutral playback contracts.
 *
 * The host owns URI permission acquisition and lifetime. This adapter accepts
 * only content URIs and never resolves a path or copies media into app storage.
 * Background playback remains owned by the host MediaSessionService.
 */
class Media3PlaybackEngine(context: Context) : MediaPlaybackEngine {
    private val appContext = context.applicationContext

    override fun capabilitiesFor(source: MediaSource): Set<MediaCapability> =
        Media3CapabilityPolicy.forSource(source)

    override fun createSession(): MediaPlaybackSession {
        checkMainThread()
        return Media3PlaybackSession(ExoPlayerPort(ExoPlayer.Builder(appContext).build()))
    }

    fun createSession(controller: MediaController): MediaPlaybackSession {
        checkMainThread()
        return Media3PlaybackSession(ControllerMedia3PlayerPort(controller), releasePlayerOnClose = false)
    }
}

/** Narrow seam around Media3 so session lifecycle and state mapping are deterministic in JVM tests. */
internal interface Media3PlayerPort {
    val playbackState: Int
    val isPlaying: Boolean
    val duration: Long
    val currentPosition: Long
    val playbackParameters: PlaybackParameters
    val playerError: PlaybackException?
    fun addListener(listener: Player.Listener)
    fun removeListener(listener: Player.Listener)
    fun setMediaItem(uri: String, mimeType: String?, title: String)
    fun prepare()
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setPlaybackSpeed(speed: Float)
    fun release()
}

private class ExoPlayerPort(private val player: ExoPlayer) : Media3PlayerPort {
    override val playbackState: Int get() = player.playbackState
    override val isPlaying: Boolean get() = player.isPlaying
    override val duration: Long get() = player.duration
    override val currentPosition: Long get() = player.currentPosition
    override val playbackParameters: PlaybackParameters get() = player.playbackParameters
    override val playerError: PlaybackException? get() = player.playerError
    override fun addListener(listener: Player.Listener) = player.addListener(listener)
    override fun removeListener(listener: Player.Listener) = player.removeListener(listener)
    override fun setMediaItem(uri: String, mimeType: String?, title: String) {
        val item = MediaItem.Builder()
            .setUri(uri)
            .setMimeType(mimeType)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
            .build()
        player.setMediaItem(item)
    }
    override fun prepare() = player.prepare()
    override fun play() = player.play()
    override fun pause() = player.pause()
    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    override fun setPlaybackSpeed(speed: Float) = player.setPlaybackSpeed(speed)
    override fun release() = player.release()
}

internal class ControllerMedia3PlayerPort(private val controller: MediaController) : Media3PlayerPort {
    override val playbackState: Int get() = controller.playbackState
    override val isPlaying: Boolean get() = controller.isPlaying
    override val duration: Long get() = controller.duration
    override val currentPosition: Long get() = controller.currentPosition
    override val playbackParameters: PlaybackParameters get() = controller.playbackParameters
    override val playerError: PlaybackException? get() = controller.playerError
    override fun addListener(listener: Player.Listener) = controller.addListener(listener)
    override fun removeListener(listener: Player.Listener) = controller.removeListener(listener)
    override fun setMediaItem(uri: String, mimeType: String?, title: String) {
        val item = MediaItem.Builder().setUri(uri).setMimeType(mimeType)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build()).build()
        controller.setMediaItem(item)
    }
    override fun prepare() = controller.prepare()
    override fun play() = controller.play()
    override fun pause() = controller.pause()
    override fun seekTo(positionMs: Long) = controller.seekTo(positionMs)
    override fun setPlaybackSpeed(speed: Float) = controller.setPlaybackSpeed(speed)
    override fun release() = Unit
}

internal class Media3PlaybackSession(
    private val player: Media3PlayerPort,
    private val assertMainThread: () -> Unit = ::checkMainThread,
    private val releasePlayerOnClose: Boolean = true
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
        val uri = runCatching { URI(source.contentUri) }.getOrElse {
            throw IllegalArgumentException("Media playback requires a valid host-granted content URI.", it)
        }
        require(uri.scheme.equals("content", ignoreCase = true)) {
            "Media playback requires a host-granted content URI."
        }
        player.setMediaItem(source.contentUri, source.mimeType, if (source.scope == MediaSourceScope.PRIVATE_VAULT) "Private media" else source.displayName)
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
        assertMainThread()
        closed = true
        listener = null
        player.removeListener(playerListener)
        if (releasePlayerOnClose) player.release()
    }

    private fun publish() {
        if (!closed) listener?.onPlaybackChanged(snapshot())
    }

    private fun checkUsable() {
        assertMainThread()
        check(!closed) { "Playback session is already closed." }
    }
}

internal object Media3CapabilityPolicy {
    private val audioExtensions = setOf("aac", "flac", "m4a", "mp3", "ogg", "opus", "wav", "wma")
    private val videoExtensions = setOf("3gp", "avi", "mkv", "mov", "mp4", "mpeg", "mpg", "webm")

    fun forSource(source: MediaSource): Set<MediaCapability> {
        val mime = source.mimeType?.substringBefore(';')?.trim()?.lowercase()
        // Keep this policy JVM-testable: android.net.Uri is a framework stub in local unit tests.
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
