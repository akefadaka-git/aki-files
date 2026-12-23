package com.akitech.akifiles.media

import java.io.InputStream

/**
 * Host-neutral media source contract shared by AKI FILES and the future
 * standalone AKI Media Player. Content is addressed by a granted URI, never
 * by assuming a filesystem path.
 */
enum class MediaSourceScope {
    /** User-authorized content that may appear in the public media library. */
    PUBLIC_LIBRARY,
    /** A one-session handoff such as Android Sharesheet content. */
    SESSION_ONLY,
    /** Private Vault content; never indexed or persisted by default. */
    PRIVATE_VAULT
}

data class MediaSource(
    val id: String,
    val contentUri: String,
    val displayName: String,
    val mimeType: String?,
    val scope: MediaSourceScope = MediaSourceScope.SESSION_ONLY
) {
    init {
        require(id.isNotBlank()) { "Media source id must not be blank." }
        require(contentUri.isNotBlank()) { "Media source URI must not be blank." }
        require(displayName.isNotBlank()) { "Media source display name must not be blank." }
    }
}

/** Central privacy policy used by host adapters before indexing or persistence. */
object MediaSourcePolicy {
    fun isPubliclyIndexable(source: MediaSource): Boolean =
        source.scope == MediaSourceScope.PUBLIC_LIBRARY

    fun isPersistable(source: MediaSource): Boolean =
        source.scope == MediaSourceScope.PUBLIC_LIBRARY

    fun publicIndex(sources: Iterable<MediaSource>): List<MediaSource> =
        sources.filter(::isPubliclyIndexable)

    fun persistableQueue(sources: Iterable<MediaSource>): List<MediaSource> =
        sources.filter(::isPersistable)
}

/**
 * Implemented by each host:
 * - AKI FILES adapts SAF/content URIs and performs explicit Vault handoff.
 * - Standalone AKI Media Player adapts its user-authorized local library.
 *
 * The returned stream is owned by the caller and must be closed by it.
 */
interface MediaSourceProvider {
    fun query(query: MediaSourceQuery = MediaSourceQuery()): List<MediaSource>
    fun openStream(source: MediaSource): InputStream
}

data class MediaSourceQuery(
    val mimePrefix: String? = null,
    val searchText: String? = null
)

interface MediaQueueRepository {
    /** Implementations must persist only MediaSourcePolicy.persistableQueue items. */
    fun load(queueId: String): List<MediaSource>
    fun save(queueId: String, sources: List<MediaSource>)
}

enum class MediaPlaybackStatus {
    IDLE,
    BUFFERING,
    READY,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

data class MediaPlaybackSnapshot(
    val status: MediaPlaybackStatus = MediaPlaybackStatus.IDLE,
    val positionMs: Long = 0L,
    val durationMs: Long? = null,
    val playbackSpeed: Float = 1f,
    val errorMessage: String? = null
)

fun interface MediaPlaybackListener {
    fun onPlaybackChanged(snapshot: MediaPlaybackSnapshot)
}

/**
 * UI-neutral transport contract. Implementations may wrap Media3, a future
 * standalone engine, or a platform decoder without exposing engine classes
 * to either host application.
 */
interface MediaPlaybackSession : AutoCloseable {
    fun setListener(listener: MediaPlaybackListener?)
    fun prepare(source: MediaSource, autoPlay: Boolean = false)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setPlaybackSpeed(speed: Float)
    fun snapshot(): MediaPlaybackSnapshot
    override fun close()
}

interface MediaPlaybackEngine {
    fun capabilitiesFor(source: MediaSource): Set<MediaCapability>
    fun createSession(): MediaPlaybackSession
}
