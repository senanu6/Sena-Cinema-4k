package com.example.player

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.AspectMode
import com.example.data.local.BufferProfile
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

class SenaPlayerHandle(val exoPlayer: ExoPlayer) {
    fun getTracks(trackType: Int): List<SelectableTrack> {
        val currentTracks: Tracks = exoPlayer.currentTracks
        val list = mutableListOf<SelectableTrack>()
        currentTracks.groups.forEachIndexed { groupIdx, group ->
            if (group.type == trackType) {
                for (trackIdx in 0 until group.length) {
                    val format = group.getTrackFormat(trackIdx)
                    val lang = format.language?.uppercase().orEmpty()
                    val label = format.label?.takeIf { it.isNotBlank() }
                        ?: buildString {
                            if (lang.isNotEmpty()) append(lang) else append("Track ${list.size + 1}")
                            if (trackType == C.TRACK_TYPE_AUDIO && format.channelCount > 0) {
                                append(" (${format.channelCount}ch)")
                            }
                        }
                    list.add(
                        SelectableTrack(
                            groupIndex = groupIdx,
                            trackIndex = trackIdx,
                            label = label,
                            language = lang,
                            isSelected = group.isTrackSelected(trackIdx),
                            trackType = trackType,
                        )
                    )
                }
            }
        }
        return list
    }

    fun selectTrack(track: SelectableTrack) {
        val groups = exoPlayer.currentTracks.groups
        if (track.groupIndex !in groups.indices) return
        val mediaGroup = groups[track.groupIndex].mediaTrackGroup
        val params = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(track.trackType, false)
            .setOverrideForType(TrackSelectionOverride(mediaGroup, listOf(track.trackIndex)))
            .build()
        exoPlayer.trackSelectionParameters = params
    }

    fun disableSubtitles() {
        val params = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        exoPlayer.trackSelectionParameters = params
    }
}

@OptIn(UnstableApi::class)
fun createConfiguredExoPlayer(
    context: Context,
    okHttpClient: OkHttpClient,
    bufferProfile: String,
    userAgent: String,
): ExoPlayer {
    val (minBuf, maxBuf, startBuf, rebuf) = when (bufferProfile) {
        BufferProfile.LOW_LATENCY -> listOf(3_000, 12_000, 1_000, 1_500)
        BufferProfile.STABLE -> listOf(15_000, 60_000, 4_000, 6_000)
        else -> listOf(8_000, 30_000, 2_000, 3_000)
    }
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(minBuf, maxBuf, startBuf, rebuf)
        .build()

    val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent(userAgent.ifBlank { "SenaStream3/3.0 (Android TV)" })
    val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
    val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .setLoadControl(loadControl)
        .build()
}

@OptIn(UnstableApi::class)
@Composable
fun SenaPlayerView(
    streamUrl: String,
    okHttpClient: OkHttpClient,
    modifier: Modifier = Modifier,
    bufferProfile: String = BufferProfile.BALANCED,
    aspectMode: String = AspectMode.FIT,
    userAgent: String = "SenaStream3/3.0 (Android TV)",
    isMuted: Boolean = false,
    playWhenReady: Boolean = true,
    playbackSpeed: Float = 1f,
    startPositionMs: Long = 0L,
    showMinimalError: Boolean = false,
    onDiagnosticsUpdate: ((StreamDiagnostics) -> Unit)? = null,
    onProgressTick: ((positionMs: Long, durationMs: Long) -> Unit)? = null,
    onPlayingStateChange: ((isPlaying: Boolean) -> Unit)? = null,
    onHandleReady: ((SenaPlayerHandle) -> Unit)? = null,
    onStreamEnded: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    val exoPlayer = remember(bufferProfile) {
        createConfiguredExoPlayer(context, okHttpClient, bufferProfile, userAgent)
    }
    val handle = remember(exoPlayer) { SenaPlayerHandle(exoPlayer) }

    LaunchedEffect(handle) {
        onHandleReady?.invoke(handle)
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
    }

    LaunchedEffect(playWhenReady) {
        exoPlayer.playWhenReady = playWhenReady
    }

    LaunchedEffect(streamUrl, retryCounter) {
        errorMessage = null
        if (streamUrl.isBlank()) {
            exoPlayer.stop()
            isBuffering = false
            return@LaunchedEffect
        }
        isBuffering = true
        val mediaItem = MediaItem.fromUri(streamUrl)
        exoPlayer.setMediaItem(mediaItem)
        if (startPositionMs > 0L) {
            exoPlayer.seekTo(startPositionMs)
        }
        exoPlayer.playWhenReady = playWhenReady
        exoPlayer.prepare()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    onStreamEnded?.invoke()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                onPlayingStateChange?.invoke(isPlaying)
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "Network timeout connecting to stream"
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                        "Stream server returned an error response"
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                        "Hardware decoder unavailable for this stream"
                    else -> error.localizedMessage ?: "Unable to play stream"
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                onDiagnosticsUpdate?.invoke(readDiagnostics(exoPlayer, streamUrl))
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (playWhenReady) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Real-time diagnostics & watch progress ticker
    LaunchedEffect(exoPlayer, streamUrl, onDiagnosticsUpdate != null, onProgressTick != null) {
        while (true) {
            delay(1_200L)
            if (onDiagnosticsUpdate != null) {
                onDiagnosticsUpdate(readDiagnostics(exoPlayer, streamUrl))
            }
            if (onProgressTick != null && exoPlayer.isPlaying) {
                val dur = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0L
                onProgressTick(exoPlayer.currentPosition.coerceAtLeast(0L), dur)
            }
        }
    }

    val resizeMode = when (aspectMode) {
        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    Box(modifier = modifier.background(ObsidianVoid)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    setShutterBackgroundColor(android.graphics.Color.parseColor("#07090F"))
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                if (view.resizeMode != resizeMode) {
                    view.resizeMode = resizeMode
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedVisibility(
            visible = isBuffering && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0x9907090F), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = ElectricCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    if (!showMinimalError) {
                        Text(
                            text = "Tuning stream…",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD07090F))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Stream error",
                        tint = LiveCrimson,
                        modifier = Modifier.size(if (showMinimalError) 24.dp else 36.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (showMinimalError) "Stream offline" else errorMessage.orEmpty(),
                        style = if (showMinimalError) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = TextSecondary,
                    )
                    if (!showMinimalError) {
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { retryCounter++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = TextOnCyan,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reconnect")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun readDiagnostics(player: ExoPlayer, streamUrl: String): StreamDiagnostics {
    val vFormat = player.videoFormat
    val aFormat = player.audioFormat
    val vSize = player.videoSize
    val counters = player.videoDecoderCounters
    val protocol = when {
        streamUrl.contains(".m3u8", true) -> "HLS"
        streamUrl.contains(".mpd", true) -> "DASH"
        streamUrl.contains(".ts", true) -> "MPEG-TS"
        streamUrl.contains(".mp4", true) -> "MP4"
        streamUrl.startsWith("rtmp", true) -> "RTMP"
        else -> "STREAM"
    }
    return StreamDiagnostics(
        width = if (vSize.width > 0) vSize.width else (vFormat?.width ?: 0).coerceAtLeast(0),
        height = if (vSize.height > 0) vSize.height else (vFormat?.height ?: 0).coerceAtLeast(0),
        frameRate = vFormat?.frameRate?.takeIf { it > 0f } ?: 0f,
        videoBitrateKbps = ((vFormat?.bitrate ?: 0) / 1000).coerceAtLeast(0),
        videoCodec = vFormat?.sampleMimeType?.substringAfter("/")?.uppercase() ?: "—",
        audioCodec = aFormat?.sampleMimeType?.substringAfter("/")?.uppercase() ?: "—",
        audioChannels = (aFormat?.channelCount ?: 0).coerceAtLeast(0),
        audioSampleRateHz = (aFormat?.sampleRate ?: 0).coerceAtLeast(0),
        bufferedMs = player.totalBufferedDuration.coerceAtLeast(0L),
        bufferedPercent = player.bufferedPercentage.coerceIn(0, 100),
        droppedFrames = counters?.droppedBufferCount ?: 0,
        protocolLabel = protocol,
        isEncryptedTransport = streamUrl.startsWith("https://", true),
    )
}
