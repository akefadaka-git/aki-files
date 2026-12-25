package com.akitech.akifiles.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ActivityInfo
import android.media.audiofx.Visualizer
import android.media.audiofx.Equalizer
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import com.akitech.akifiles.MainActivity
import com.akitech.akifiles.media.MusicPlaybackService
import com.akitech.akifiles.media.Media3PlaybackEngine
import com.akitech.akifiles.media.MediaPlaybackStatus
import com.akitech.akifiles.storage.BuiltInViewer
import com.akitech.akifiles.storage.FileOpenRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutionException

@UnstableApi
@Composable
fun MediaPlayerDialog(
    document: DocumentFile,
    isVideo: Boolean,
    onDismiss: () -> Unit,
    onEnterPictureInPicture: () -> Unit = {},
    isInPictureInPictureMode: Boolean = false
) {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    // Video is hosted in the Activity window, so system Back must explicitly close it.
    BackHandler(enabled = isVideo && !isInPictureInPictureMode) {
        controller?.stop()
        controller?.clearMediaItems()
        context.stopService(Intent(context, MusicPlaybackService::class.java))
        onDismiss()
    }
    var connectionError by remember { mutableStateOf<String?>(null) }
    var playbackError by remember(document.uri) { mutableStateOf<String?>(null) }
    var currentTrackName by remember(document.uri) { mutableStateOf(document.name ?: if (isVideo) "Video" else "Audio track") }
    var localQueueNames by remember(document.uri) { mutableStateOf(emptyList<String>()) }
    var isPlaying by remember { mutableStateOf(false) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableStateOf(1f) }
    var repeatEnabled by remember { mutableStateOf(false) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var timerMenu by remember { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableStateOf(0) }
    var availableTracks by remember { mutableStateOf(emptyList<Tracks.Group>()) }
    var audioMenuExpanded by remember { mutableStateOf(false) }
    var subtitleMenuExpanded by remember { mutableStateOf(false) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }
    var playlistMenuExpanded by remember { mutableStateOf(false) }
    var resizeMenuExpanded by remember { mutableStateOf(false) }
    var videoResizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var fullScreen by remember { mutableStateOf(false) }
    var originalOrientation by remember { mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) }
    var originalSystemUiVisibility by remember { mutableIntStateOf(0) }
    var equalizerEffect by remember { mutableStateOf<Equalizer?>(null) }
    var equalizerPresets by remember { mutableStateOf(emptyList<Pair<Short, String>>()) }
    var equalizerError by remember { mutableStateOf<String?>(null) }
    var equalizerMenuExpanded by remember { mutableStateOf(false) }
    var waveform by remember { mutableStateOf(ByteArray(0)) }
    var visualizerError by remember { mutableStateOf<String?>(null) }
    var hasAudioPermission by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPermission = granted
        if (!granted) visualizerError = "Microphone permission is needed for live playback visualization. No audio is recorded or saved."
    }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val player = controller
        if (uri != null && player != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val extension = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()
            val subtitleMime = when (extension) {
                "srt" -> "application/x-subrip"
                "vtt" -> "text/vtt"
                "ass", "ssa" -> "text/x-ssa"
                else -> context.contentResolver.getType(uri) ?: "text/vtt"
            }
            runCatching {
                val current = player.currentMediaItem ?: error("No video is currently loaded.")
                val currentIndex = player.currentMediaItemIndex
                val currentPosition = player.currentPosition
                val subtitle = MediaItem.SubtitleConfiguration.Builder(uri)
                    .setMimeType(subtitleMime)
                    .setLanguage("und")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                val updated = current.buildUpon().setSubtitleConfigurations(listOf(subtitle)).build()
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setSelectTextByDefault(true)
                    .build()
                player.replaceMediaItem(currentIndex, updated)
                player.prepare()
                player.seekTo(currentIndex, currentPosition)
                player.play()
            }.onFailure { playbackError = it.message ?: "Could not attach this subtitle file." }
        }
    }

    DisposableEffect(context) {
        // Remove legacy URI-keyed resume records written by earlier versions.
        context.getSharedPreferences("aki_media_resume", Context.MODE_PRIVATE).edit().clear().apply()
        val serviceIntent = Intent(context, MusicPlaybackService::class.java)
        val future = try {
            context.startService(serviceIntent)
            val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
            MediaController.Builder(context, token).buildAsync()
        } catch (error: Exception) {
            connectionError = error.message ?: "The playback service could not start."
            null
        }
        future?.let { pending ->
            pending.addListener({
                try {
                    controller = pending.get()
                } catch (error: Exception) {
                    connectionError = (error.cause ?: error).message ?: "Could not connect to the playback service."
                }
            }, context.mainExecutor)
        }
        onDispose {
            // Also cover system Back / parent dismissal, not only the close icon.
            if (isVideo) {
                controller?.stop()
                controller?.clearMediaItems()
                context.stopService(Intent(context, MusicPlaybackService::class.java))
            }
            if (future != null) MediaController.releaseFuture(future)
            controller = null
        }
    }

    LaunchedEffect(controller, document.uri) {
        val player = controller ?: return@LaunchedEffect
        val currentUri = player.currentMediaItem?.localConfiguration?.uri
        if (currentUri != document.uri) {
            val expectedViewer = if (isVideo) BuiltInViewer.VIDEO else BuiltInViewer.AUDIO
            val queue = withContext(Dispatchers.IO) {
                val siblings = runCatching {
                    document.parentFile?.listFiles()
                        ?.filter { !it.isDirectory && FileOpenRouter.resolve(it.type, it.name).viewer == expectedViewer }
                        ?.sortedBy { it.name.orEmpty().lowercase() }
                }.getOrNull()
                siblings?.takeIf { files -> files.any { it.uri == document.uri } } ?: listOf(document)
            }
            // Session-facing metadata is deliberately generic. Original filenames remain
            // inside this local UI only and are never published to lock-screen/system surfaces.
            localQueueNames = queue.map { it.name ?: if (isVideo) "Video" else "Audio track" }
            val mediaItems = queue.mapIndexed { index, item ->
                val metadata = MediaMetadata.Builder()
                    .setTitle("Media")
                    .setDisplayTitle("Media")
                    .setArtist("AKI FILES")
                    .build()
                MediaItem.Builder()
                    .setMediaId("aki-session-item-" + index)
                    .setUri(item.uri)
                    .setMediaMetadata(metadata)
                    .build()
            }
            val startIndex = queue.indexOfFirst { it.uri == document.uri }.coerceAtLeast(0)
            // Do not persist source URIs or resume keys for media sessions.
            player.setMediaItems(mediaItems, startIndex, 0L)
            player.prepare()
            player.play()
        } else if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
            player.play()
        }
        currentTrackName = localQueueNames.getOrNull(player.currentMediaItemIndex) ?: (document.name ?: "Media")
        repeatEnabled = player.repeatMode == Player.REPEAT_MODE_ONE
        shuffleEnabled = player.shuffleModeEnabled
    }

    // The contract session wraps the connected MediaController; it never owns
    // or releases the service's ExoPlayer.
    val playbackEngine = remember(context) { Media3PlaybackEngine(context) }
    DisposableEffect(controller, playbackEngine) {
        val activeController = controller
        if (activeController == null) return@DisposableEffect onDispose { }
        val playbackSession = playbackEngine.createSession(activeController)
        playbackSession.setListener { snapshot ->
            isPlaying = snapshot.status == MediaPlaybackStatus.PLAYING
            position = snapshot.positionMs
            duration = snapshot.durationMs ?: 0L
            if (snapshot.status == MediaPlaybackStatus.ERROR) {
                playbackError = snapshot.errorMessage ?: "This media format could not be played on this device."
            }
        }
        onDispose { playbackSession.close() }
    }

    DisposableEffect(controller) {
        val player = controller
        if (player == null) return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.message ?: "This media format could not be played on this device."
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                duration = player.duration.coerceAtLeast(0L)
            }
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                duration = player.duration.coerceAtLeast(0L)
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentTrackName = localQueueNames.getOrNull(player.currentMediaItemIndex) ?: "Media"
            }
            override fun onRepeatModeChanged(repeatMode: Int) {
                repeatEnabled = repeatMode == Player.REPEAT_MODE_ONE
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                shuffleEnabled = shuffleModeEnabled
            }
            override fun onTracksChanged(tracks: Tracks) {
                availableTracks = tracks.groups.filter { it.isSupported }
            }
        }
        player.addListener(listener)
        isPlaying = player.isPlaying
        duration = player.duration.coerceAtLeast(0L)
        availableTracks = player.currentTracks.groups.filter { it.isSupported }
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(controller) {
        while (true) {
            val player = controller
            if (player != null && !seeking) {
                position = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.coerceAtLeast(0L)
                // Session progress remains in memory; source URI identifiers are not written to disk.
            }
            delay(1000)
        }
    }

    LaunchedEffect(controller, sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            controller?.pause()
            sleepTimerMinutes = 0
        }
    }

    DisposableEffect(controller, isVideo, hasAudioPermission) {
        val player = controller
        if (isVideo || !hasAudioPermission || player == null) return@DisposableEffect onDispose { }
        var visualizer: Visualizer? = null
        fun attachToSession(sessionId: Int) {
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
            visualizer = null
            if (sessionId == C.AUDIO_SESSION_ID_UNSET) {
                visualizerError = "Waiting for the active audio session."
                return
            }
            try {
                visualizer = Visualizer(sessionId).apply {
                    captureSize = Visualizer.getCaptureSizeRange()[1]
                    setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(effect: Visualizer, bytes: ByteArray, samplingRate: Int) {
                            waveform = bytes.copyOf()
                        }
                        override fun onFftDataCapture(effect: Visualizer, fft: ByteArray, samplingRate: Int) = Unit
                    }, Visualizer.getMaxCaptureRate() / 2, true, false)
                    enabled = true
                }
                visualizerError = null
            } catch (error: Exception) {
                visualizerError = error.message ?: "Live waveform capture is unavailable on this device."
            }
        }
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachToSession(audioSessionId)
            }
        }
        player.addListener(listener)
        attachToSession(player.audioSessionId)
        onDispose {
            player.removeListener(listener)
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
        }
    }

    DisposableEffect(controller, isVideo) {
        val player = controller
        if (isVideo || player == null) return@DisposableEffect onDispose { }
        var effect: Equalizer? = null
        fun attachEqualizer(sessionId: Int) {
            runCatching { effect?.release() }
            effect = null
            equalizerEffect = null
            equalizerPresets = emptyList()
            if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
            try {
                val created = Equalizer(0, sessionId)
                created.enabled = true
                effect = created
                equalizerEffect = created
                equalizerPresets = (0 until created.numberOfPresets.toInt()).map { index ->
                    index.toShort() to created.getPresetName(index.toShort())
                }
                equalizerError = null
            } catch (error: Exception) {
                equalizerError = error.message ?: "The device audio equalizer is unavailable."
            }
        }
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachEqualizer(audioSessionId)
            }
        }
        player.addListener(listener)
        attachEqualizer(player.audioSessionId)
        onDispose {
            player.removeListener(listener)
            runCatching { effect?.release() }
            if (equalizerEffect === effect) equalizerEffect = null
        }
    }

    val waveformColor = MaterialTheme.colorScheme.primary

    val videoSurface: @Composable () -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize().pointerInput(controller, duration) {
                detectTapGestures(onDoubleTap = { offset ->
                    val player = controller ?: return@detectTapGestures
                    val target = if (offset.x < size.width / 2f) {
                        (player.currentPosition - 10_000L).coerceAtLeast(0L)
                    } else {
                        (player.currentPosition + 10_000L).coerceAtMost(player.duration.coerceAtLeast(0L))
                    }
                    player.seekTo(target)
                })
            },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = false
                        player = controller
                        setResizeMode(videoResizeMode)
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update = {
                    it.player = controller
                    it.setResizeMode(videoResizeMode)
                }
            )
        }
    }

    val playerContent: @Composable () -> Unit = {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        currentTrackName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    if (isVideo) {
                        IconButton(onClick = {
                            val videoSize = controller?.videoSize
                            val activity = context.findActivity() as? MainActivity
                            if (activity != null) activity.enterVideoPictureInPicture(videoSize?.width ?: 0, videoSize?.height ?: 0)
                            else onEnterPictureInPicture()
                        }) {
                            Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Play video over other apps")
                        }
                    }
                    IconButton(onClick = {
                        if (isVideo) {
                            // Video dismissal is a close operation, not a handoff to background audio.
                            controller?.stop()
                            controller?.clearMediaItems()
                            context.stopService(Intent(context, MusicPlaybackService::class.java))
                        }
                        onDismiss()
                    }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = if (isVideo) "Close video and stop playback" else "Close player; audio playback continues in background"
                        )
                    }
                }

                if (controller == null) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator()
                            Text(connectionError ?: "Connecting to playback…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else if (isVideo) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        videoSurface()
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Audio waveform", tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp))
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(currentTrackName, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp).padding(vertical = 12.dp)) {
                            val data = waveform
                            val count = 64
                            val gap = size.width / (count * 2f)
                            val stroke = gap * 0.72f
                            for (i in 0 until count) {
                                val sampleIndex = if (data.isNotEmpty()) i * data.size / count else 0
                                val sample = if (data.isNotEmpty()) (data[sampleIndex].toInt() and 0xff) else 128
                                val amplitude = if (data.isNotEmpty()) kotlin.math.abs(sample - 128) / 128f else 0.06f
                                val barHeight = (size.height * (0.08f + amplitude * 0.88f)).coerceAtLeast(4f)
                                val x = gap + i * gap * 2f
                                drawLine(
                                    color = waveformColor,
                                    start = Offset(x, (size.height - barHeight) / 2f),
                                    end = Offset(x, (size.height + barHeight) / 2f),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        if (!hasAudioPermission) {
                            OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                                Text("Enable live waveform")
                            }
                        }
                        visualizerError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }

                if (!isVideo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            TextButton(onClick = { equalizerMenuExpanded = true }) { Text("Equalizer") }
                            DropdownMenu(expanded = equalizerMenuExpanded, onDismissRequest = { equalizerMenuExpanded = false }) {
                                if (equalizerPresets.isEmpty()) {
                                    DropdownMenuItem(text = { Text("No device presets available") }, onClick = { equalizerMenuExpanded = false })
                                }
                                equalizerPresets.forEach { (preset, name) ->
                                    DropdownMenuItem(text = { Text(name) }, onClick = {
                                        runCatching { equalizerEffect?.usePreset(preset) }
                                            .onFailure { equalizerError = it.message ?: "Could not apply this preset." }
                                        equalizerMenuExpanded = false
                                    })
                                }
                            }
                        }
                        Box {
                            TextButton(onClick = { playlistMenuExpanded = true }) { Text("Playlist") }
                            DropdownMenu(expanded = playlistMenuExpanded, onDismissRequest = { playlistMenuExpanded = false }) {
                                val player = controller
                                if (player == null || player.mediaItemCount == 0) {
                                    DropdownMenuItem(text = { Text("Playlist is empty") }, onClick = { playlistMenuExpanded = false })
                                } else {
                                    repeat(player.mediaItemCount) { itemIndex ->
                                        val title = player.getMediaItemAt(itemIndex).mediaMetadata.title?.toString()
                                            ?: "Media ${itemIndex + 1}"
                                        DropdownMenuItem(
                                            text = { Text(if (itemIndex == player.currentMediaItemIndex) "▶ $title" else title) },
                                            onClick = {
                                                player.seekToDefaultPosition(itemIndex)
                                                player.play()
                                                playlistMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    equalizerError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Slider(
                        value = (if (seeking) seekPosition else position).toFloat().coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                        onValueChange = {
                            seeking = true
                            seekPosition = it.toLong()
                        },
                        onValueChangeFinished = {
                            controller?.seekTo(seekPosition.coerceIn(0L, duration.coerceAtLeast(0L)))
                            position = seekPosition
                            seeking = false
                        },
                        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                        enabled = duration > 0L && controller != null
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatPlaybackTime(if (seeking) seekPosition else position), style = MaterialTheme.typography.labelSmall)
                        Text(formatPlaybackTime(duration), style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (isVideo) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            TextButton(onClick = { audioMenuExpanded = true }) { Text("Audio track") }
                            DropdownMenu(expanded = audioMenuExpanded, onDismissRequest = { audioMenuExpanded = false }) {
                                val player = controller
                                val groups = availableTracks.filter { it.type == C.TRACK_TYPE_AUDIO }
                                if (groups.isEmpty()) DropdownMenuItem(text = { Text("No alternate audio tracks") }, onClick = { audioMenuExpanded = false })
                                groups.forEach { group ->
                                    repeat(group.length) { trackIndex ->
                                        val format = group.getTrackFormat(trackIndex)
                                        val title = listOfNotNull(format.label, format.language, format.channelCount.takeIf { it > 0 }?.let { "$it ch" })
                                            .distinct().joinToString(" • ").ifBlank { "Audio ${trackIndex + 1}" }
                                        DropdownMenuItem(
                                            text = { Text(title) },
                                            enabled = group.isTrackSupported(trackIndex),
                                            onClick = {
                                                player?.let {
                                                    it.trackSelectionParameters = it.trackSelectionParameters.buildUpon()
                                                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                                        .build()
                                                }
                                                audioMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            TextButton(onClick = { subtitleMenuExpanded = true }) { Text("Subtitles") }
                            DropdownMenu(expanded = subtitleMenuExpanded, onDismissRequest = { subtitleMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Off") }, onClick = {
                                    controller?.let {
                                        it.trackSelectionParameters = it.trackSelectionParameters.buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                                    }
                                    subtitleMenuExpanded = false
                                })
                                availableTracks.filter { it.type == C.TRACK_TYPE_TEXT }.forEach { group ->
                                    repeat(group.length) { trackIndex ->
                                        val format = group.getTrackFormat(trackIndex)
                                        val title = listOfNotNull(format.label, format.language)
                                            .distinct().joinToString(" • ").ifBlank { "Subtitle ${trackIndex + 1}" }
                                        DropdownMenuItem(
                                            text = { Text(title) },
                                            enabled = group.isTrackSupported(trackIndex),
                                            onClick = {
                                                controller?.let {
                                                    it.trackSelectionParameters = it.trackSelectionParameters.buildUpon()
                                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                                        .build()
                                                }
                                                subtitleMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                                DropdownMenuItem(text = { Text("Load external subtitle…") }, onClick = {
                                    subtitleMenuExpanded = false
                                    subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/x-ssa", "application/x-ass", "text/plain", "application/octet-stream"))
                                })
                            }
                        }
                        Box {
                            TextButton(onClick = { qualityMenuExpanded = true }) { Text("Quality") }
                            DropdownMenu(expanded = qualityMenuExpanded, onDismissRequest = { qualityMenuExpanded = false }) {
                                availableTracks.filter { it.type == C.TRACK_TYPE_VIDEO }.forEach { group ->
                                    repeat(group.length) { trackIndex ->
                                        val format = group.getTrackFormat(trackIndex)
                                        val title = if (format.height > 0) "${format.height}p" else format.label ?: "Video ${trackIndex + 1}"
                                        DropdownMenuItem(
                                            text = { Text(title) },
                                            enabled = group.isTrackSupported(trackIndex),
                                            onClick = {
                                                controller?.let {
                                                    it.trackSelectionParameters = it.trackSelectionParameters.buildUpon()
                                                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                                        .build()
                                                }
                                                qualityMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            TextButton(onClick = { resizeMenuExpanded = true }) { Text("Aspect") }
                            DropdownMenu(expanded = resizeMenuExpanded, onDismissRequest = { resizeMenuExpanded = false }) {
                                listOf(
                                    "Fit" to AspectRatioFrameLayout.RESIZE_MODE_FIT,
                                    "Crop" to AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                                    "Stretch" to AspectRatioFrameLayout.RESIZE_MODE_FILL
                                ).forEach { (label, mode) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        videoResizeMode = mode
                                        resizeMenuExpanded = false
                                    })
                                }
                            }
                        }
                        TextButton(onClick = {
                            val activity = context.findActivity()
                            if (activity != null) {
                                if (!fullScreen) {
                                    originalOrientation = activity.requestedOrientation
                                    originalSystemUiVisibility = activity.window.decorView.systemUiVisibility
                                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                    activity.window.decorView.systemUiVisibility = (
                                        android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                                            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                                            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                        )
                                } else {
                                    activity.requestedOrientation = originalOrientation
                                    activity.window.decorView.systemUiVisibility = originalSystemUiVisibility
                                }
                                fullScreen = !fullScreen
                            }
                        }) { Text(if (fullScreen) "Exit full screen" else "Full screen") }
                        TextButton(onClick = { playlistMenuExpanded = true }) { Text("Playlist") }
                        DropdownMenu(expanded = playlistMenuExpanded, onDismissRequest = { playlistMenuExpanded = false }) {
                            val player = controller
                            if (player == null || player.mediaItemCount == 0) {
                                DropdownMenuItem(text = { Text("Playlist is empty") }, onClick = { playlistMenuExpanded = false })
                            } else {
                                repeat(player.mediaItemCount) { itemIndex ->
                                    val title = player.getMediaItemAt(itemIndex).mediaMetadata.title?.toString()
                                        ?: "Media ${itemIndex + 1}"
                                    DropdownMenuItem(
                                        text = { Text(if (itemIndex == player.currentMediaItemIndex) "▶ $title" else title) },
                                        onClick = {
                                            player.seekToDefaultPosition(itemIndex)
                                            player.play()
                                            playlistMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { controller?.seekToPreviousMediaItem() },
                        enabled = controller?.hasPreviousMediaItem() == true) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track")
                    }
                    IconButton(onClick = { controller?.seekTo(((controller?.currentPosition ?: 0L) - 10_000L).coerceAtLeast(0L)) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Back 10 seconds")
                    }
                    IconButton(onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() }) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = {
                        val player = controller ?: return@IconButton
                        val end = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                        player.seekTo((player.currentPosition + 10_000L).coerceAtMost(end))
                    }) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds")
                    }
                    IconButton(onClick = { controller?.seekToNextMediaItem() },
                        enabled = controller?.hasNextMediaItem() == true) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next track")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        repeatEnabled = !repeatEnabled
                        controller?.repeatMode = if (repeatEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    }) {
                        Icon(Icons.Filled.Repeat, contentDescription = if (repeatEnabled) "Repeat one enabled" else "Enable repeat one",
                            tint = if (repeatEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        shuffleEnabled = !shuffleEnabled
                        controller?.shuffleModeEnabled = shuffleEnabled
                    }) {
                        Icon(Icons.Filled.Shuffle, contentDescription = if (shuffleEnabled) "Shuffle enabled" else "Enable shuffle",
                            tint = if (shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box {
                        IconButton(onClick = { speedMenu = true }) { Icon(Icons.Filled.Speed, contentDescription = "Playback speed") }
                        DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { value ->
                                DropdownMenuItem(text = { Text("${value}×") }, onClick = {
                                    speed = value
                                    controller?.setPlaybackSpeed(value)
                                    speedMenu = false
                                })
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { timerMenu = true }) { Icon(Icons.Filled.Timer, contentDescription = "Sleep timer") }
                        DropdownMenu(expanded = timerMenu, onDismissRequest = { timerMenu = false }) {
                            listOf(0, 15, 30, 45, 60).forEach { minutes ->
                                DropdownMenuItem(text = { Text(if (minutes == 0) "Sleep timer off" else "$minutes minutes") }, onClick = {
                                    sleepTimerMinutes = minutes
                                    timerMenu = false
                                })
                            }
                        }
                    }
                }

                playbackError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Text(
                    if (isVideo) "Double-tap left/right to seek • PiP • audio/subtitle tracks • quality • aspect ratio • playlist"
                    else "Background playback stays active after closing this player. Use the media notification or lock-screen controls.",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (isVideo) {
        // PiP gets the video surface only; the full control layout would squeeze it
        // into a small column and can make the picture appear to be audio-only.
        if (isInPictureInPictureMode) {
            videoSurface()
        } else {
            Box(modifier = Modifier.fillMaxSize()) { playerContent() }
        }
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            playerContent()
        }
    }
    DisposableEffect(context, fullScreen) {
        onDispose {
            if (fullScreen) {
                val activity = context.findActivity()
                activity?.requestedOrientation = originalOrientation
                activity?.window?.decorView?.systemUiVisibility = originalSystemUiVisibility
            }
        }
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
