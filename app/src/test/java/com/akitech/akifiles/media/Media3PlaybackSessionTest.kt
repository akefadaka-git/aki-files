package com.akitech.akifiles.media

import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class Media3PlaybackSessionTest {
    private fun session(player: FakeMedia3PlayerPort = FakeMedia3PlayerPort()) =
        Media3PlaybackSession(player, assertMainThread = {}).also { }

    private fun source(uri: String = "content://media/external/video/42") = MediaSource(
        id = "source-42",
        contentUri = uri,
        displayName = "sample.mp4",
        mimeType = "video/mp4",
        scope = MediaSourceScope.SESSION_ONLY
    )

    @Test
    fun prepareSetsMediaItemAndPreparesWithoutAutoplayByDefault() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)

        session.prepare(source())

        assertEquals("content://media/external/video/42", player.capturedUri)
        assertEquals("video/mp4", player.capturedMimeType)
        assertEquals("sample.mp4", player.capturedTitle)
        assertEquals(1, player.prepareCalls)
        assertEquals(1, player.pauseCalls)
        assertEquals(0, player.playCalls)
    }

    @Test
    fun prepareCanAutoplayAndRejectsNonContentUris() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)

        session.prepare(source(), autoPlay = true)
        assertEquals(1, player.playCalls)
        assertEquals(0, player.pauseCalls)

        assertThrows(IllegalArgumentException::class.java) {
            session.prepare(source("file:///private/video.mp4"))
        }
        assertEquals(1, player.prepareCalls)
    }

    @Test
    fun playPauseAndSeekUpdateTransportState() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)
        session.prepare(source())
        player.playbackState = Player.STATE_READY

        session.play()
        assertTrue(player.isPlaying)
        assertEquals(MediaPlaybackStatus.PLAYING, session.snapshot().status)

        session.pause()
        assertFalse(player.isPlaying)
        assertEquals(MediaPlaybackStatus.PAUSED, session.snapshot().status)

        session.seekTo(-25L)
        assertEquals(0L, player.seekPosition)
        session.seekTo(12_345L)
        assertEquals(12_345L, player.seekPosition)
    }

    @Test
    fun playbackSpeedAcceptsPositiveFiniteValuesAndRejectsInvalidValues() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)

        session.setPlaybackSpeed(1.5f)
        assertEquals(1.5f, player.playbackParameters.speed, 0.001f)

        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                session.setPlaybackSpeed(invalid)
            }
        }
        assertEquals(1.5f, player.playbackParameters.speed, 0.001f)
    }

    @Test
    fun playbackErrorsArePublishedInSnapshotAndListener() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)
        val received = mutableListOf<MediaPlaybackSnapshot>()
        session.setListener { received += it }

        val error = PlaybackException(
            "simulated decoder failure",
            null,
            PlaybackException.ERROR_CODE_DECODING_FAILED
        )
        player.playerError = error
        player.emitError(error)

        assertEquals(MediaPlaybackStatus.ERROR, session.snapshot().status)
        assertEquals("simulated decoder failure", session.snapshot().errorMessage)
        assertEquals(MediaPlaybackStatus.ERROR, received.last().status)
        assertEquals("simulated decoder failure", received.last().errorMessage)
    }

    @Test
    fun privateVaultTitleIsRedactedBeforeItReachesTheSharedSession() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)
        session.prepare(source().copy(
            displayName = "confidential-recording.mp3",
            scope = MediaSourceScope.PRIVATE_VAULT
        ))
        assertEquals("Private media", player.capturedTitle)
        session.close()
    }

    @Test
    fun closingControllerBackedSessionDetachesWithoutReleasingServicePlayer() {
        val player = FakeMedia3PlayerPort()
        val session = Media3PlaybackSession(
            player,
            assertMainThread = {},
            releasePlayerOnClose = false
        )
        var notifications = 0
        session.setListener { notifications++ }
        session.close()
        session.close()
        player.emitState(Player.STATE_READY)
        assertEquals(0, player.releaseCalls)
        assertEquals(0, player.listenerCount)
        assertEquals(1, notifications)
        assertThrows(IllegalStateException::class.java) { session.snapshot() }
    }

    @Test
    fun closeReleasesPlayerOnceRemovesListenerAndRejectsFurtherUse() {
        val player = FakeMedia3PlayerPort()
        val session = session(player)
        var notifications = 0
        session.setListener { notifications++ }

        session.close()
        session.close()
        player.emitState(Player.STATE_READY)

        assertEquals(1, player.releaseCalls)
        assertEquals(0, player.listenerCount)
        assertEquals(1, notifications)
        assertThrows(IllegalStateException::class.java) { session.snapshot() }
        assertThrows(IllegalStateException::class.java) { session.play() }
    }

    private class FakeMedia3PlayerPort : Media3PlayerPort {
        override var playbackState: Int = Player.STATE_IDLE
        override var isPlaying: Boolean = false
        override var duration: Long = 60_000L
        override var currentPosition: Long = 0L
        override var playbackParameters: PlaybackParameters = PlaybackParameters(1f)
        override var playerError: PlaybackException? = null

        var capturedUri: String? = null
        var capturedMimeType: String? = null
        var capturedTitle: String? = null
        var prepareCalls = 0
        var playCalls = 0
        var pauseCalls = 0
        var seekPosition = -1L
        var releaseCalls = 0
        private val listeners = mutableListOf<Player.Listener>()
        val listenerCount: Int get() = listeners.size

        override fun addListener(listener: Player.Listener) { listeners += listener }
        override fun removeListener(listener: Player.Listener) { listeners -= listener }
        override fun setMediaItem(uri: String, mimeType: String?, title: String) {
            capturedUri = uri
            capturedMimeType = mimeType
            capturedTitle = title
        }
        override fun prepare() { prepareCalls++ }
        override fun play() { playCalls++; isPlaying = true }
        override fun pause() { pauseCalls++; isPlaying = false }
        override fun seekTo(positionMs: Long) { seekPosition = positionMs; currentPosition = positionMs }
        override fun setPlaybackSpeed(speed: Float) { playbackParameters = PlaybackParameters(speed) }
        override fun release() { releaseCalls++ }

        fun emitState(state: Int) {
            playbackState = state
            listeners.toList().forEach { it.onPlaybackStateChanged(state) }
        }

        fun emitError(error: PlaybackException) {
            listeners.toList().forEach { it.onPlayerError(error) }
        }
    }
}
