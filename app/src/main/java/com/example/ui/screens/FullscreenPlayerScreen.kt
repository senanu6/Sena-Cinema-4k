package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import com.example.data.local.AspectMode
import com.example.data.local.ChannelEntity
import com.example.data.local.PlayerPreferences
import com.example.player.SelectableTrack
import com.example.player.SenaPlayerHandle
import com.example.player.SenaPlayerView
import com.example.player.StreamDiagnostics
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.LiveBadge
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.formatDurationMs
import com.example.ui.viewmodel.FullscreenMediaRequest
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

@Composable
fun FullscreenPlayerScreen(
    request: FullscreenMediaRequest,
    channels: List<ChannelEntity>,
    preferences: PlayerPreferences,
    okHttpClient: OkHttpClient,
    onClose: () -> Unit,
    onZapChannel: (Int) -> Unit,
    onSwitchChannel: (ChannelEntity) -> Unit,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onRequestPip: () -> Unit,
    onOpenNumberPad: () -> Unit,
) {
    BackHandler { onClose() }

    var showHud by remember { mutableStateOf(true) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(preferences.showDiagnosticsDefault) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var playWhenReady by remember { mutableStateOf(true) }
    var aspectMode by remember { mutableStateOf(preferences.defaultAspectMode) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var diagnostics by remember { mutableStateOf(StreamDiagnostics()) }
    var playerHandle by remember { mutableStateOf<SenaPlayerHandle?>(null) }
    var posMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durMs by remember { mutableLongStateOf(0L) }
    var interactionTick by remember { mutableLongStateOf(0L) }

    val rootFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    LaunchedEffect(showHud, interactionTick, showChannelDrawer, isLocked) {
        if (showHud && !showChannelDrawer && !isLocked) {
            delay(5_000L)
            showHud = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    request.isLive &&
                    !showChannelDrawer &&
                    !showTrackDialog &&
                    !isLocked
                ) {
                    when (event.key) {
                        Key.DirectionUp, Key.ChannelUp, Key.PageUp -> {
                            onZapChannel(1)
                            showHud = true
                            interactionTick++
                            true
                        }
                        Key.DirectionDown, Key.ChannelDown, Key.PageDown -> {
                            onZapChannel(-1)
                            showHud = true
                            interactionTick++
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                showHud = !showHud
                interactionTick++
            },
    ) {
        SenaPlayerView(
            streamUrl = request.streamUrl,
            okHttpClient = okHttpClient,
            bufferProfile = preferences.bufferProfile,
            aspectMode = aspectMode,
            isMuted = isMuted,
            playWhenReady = playWhenReady,
            playbackSpeed = playbackSpeed,
            startPositionMs = request.startPositionMs,
            onHandleReady = { playerHandle = it },
            onDiagnosticsUpdate = { diagnostics = it },
            onPlayingStateChange = { isPlaying = it },
            onProgressTick = { pos, dur ->
                posMs = pos
                durMs = dur
                if (!request.isLive && pos > 5_000L && dur > 0L) {
                    onSaveProgress(pos, dur)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Real-Time Stream Diagnostics ("Stats for Nerds") Overlay
        AnimatedVisibility(
            visible = showDiagnostics,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 72.dp, end = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(235.dp)
                    .background(Color(0xD807090F), RoundedCornerShape(14.dp))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("STREAM DIAGNOSTICS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                DiagLine("Protocol", diagnostics.protocolLabel + if (diagnostics.isEncryptedTransport) " (TLS)" else " (HTTP)")
                DiagLine("Resolution", diagnostics.resolutionText)
                DiagLine("Video", "${diagnostics.videoCodec} • ${if (diagnostics.frameRate > 0) "${diagnostics.frameRate.toInt()} fps" else "—"}")
                DiagLine("Bitrate", diagnostics.bitrateText)
                DiagLine("Audio", "${diagnostics.audioCodec} ${if (diagnostics.audioChannels > 0) "${diagnostics.audioChannels}ch" else ""}")
                DiagLine("Buffer", "${diagnostics.bufferedMs / 1000}s (${diagnostics.bufferedPercent}%)")
                DiagLine("Dropped", "${diagnostics.droppedFrames} frames")
            }
        }

        // Main Cinema HUD
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Scrim Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xDD07090F), Color.Transparent)))
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (!isLocked) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("player_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (request.isLive) LiveBadge()
                                ResolutionBadge(diagnostics.qualityBadge)
                                Text(
                                    text = request.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${request.subtitle}  •  ${diagnostics.bitrateText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showDiagnostics = !showDiagnostics; interactionTick++ }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Diagnostics", tint = if (showDiagnostics) ElectricCyan else TextPrimary)
                        }
                        IconButton(onClick = { showTrackDialog = true; interactionTick++ }) {
                            Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio and subtitles", tint = TextPrimary)
                        }
                        IconButton(onClick = {
                            aspectMode = when (aspectMode) {
                                AspectMode.FIT -> AspectMode.FILL
                                AspectMode.FILL -> AspectMode.ZOOM
                                else -> AspectMode.FIT
                            }
                            interactionTick++
                        }) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect ratio", tint = TextPrimary)
                        }
                        IconButton(onClick = onRequestPip) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in picture", tint = TextPrimary)
                        }
                        IconButton(onClick = { isLocked = !isLocked; interactionTick++ }) {
                            Icon(if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = if (isLocked) LuminousAmber else TextPrimary)
                        }
                    }
                }

                // Bottom Controls Bar
                if (!isLocked) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE07090F))))
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!request.isLive && durMs > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(formatDurationMs(posMs), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Slider(
                                    value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                                    onValueChange = {
                                        posMs = it.toLong()
                                        playerHandle?.exoPlayer?.seekTo(it.toLong())
                                        interactionTick++
                                    },
                                    valueRange = 0f..durMs.toFloat().coerceAtLeast(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan,
                                        activeTrackColor = ElectricCyan,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(formatDurationMs(durMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (request.isLive) {
                                    IconButton(onClick = { onZapChannel(-1); interactionTick++ }) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Previous channel", tint = TextPrimary)
                                    }
                                }
                                IconButton(
                                    onClick = { playWhenReady = !playWhenReady; interactionTick++ },
                                    modifier = Modifier
                                        .background(ElectricCyanGlow, RoundedCornerShape(24.dp))
                                        .testTag("player_play_pause"),
                                ) {
                                    Icon(
                                        if (playWhenReady) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play pause",
                                        tint = ElectricCyan,
                                    )
                                }
                                if (request.isLive) {
                                    IconButton(onClick = { onZapChannel(1); interactionTick++ }) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Next channel", tint = TextPrimary)
                                    }
                                }
                                IconButton(onClick = { isMuted = !isMuted; interactionTick++ }) {
                                    Icon(
                                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = "Mute",
                                        tint = TextPrimary,
                                    )
                                }
                                if (!request.isLive) {
                                    IconButton(onClick = {
                                        playbackSpeed = when (playbackSpeed) {
                                            1f -> 1.25f
                                            1.25f -> 1.5f
                                            1.5f -> 2f
                                            else -> 1f
                                        }
                                        interactionTick++
                                    }) {
                                        Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", tint = ElectricCyan)
                                    }
                                    Text("${playbackSpeed}x", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Aspect: $aspectMode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalEmerald,
                                )
                                if (request.isLive) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("player_keypad_button")
                                            .tvFocusable(
                                                shape = RoundedCornerShape(10.dp),
                                                onClick = {
                                                    onOpenNumberPad()
                                                    interactionTick++
                                                },
                                            )
                                            .background(ObsidianCard.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.Dialpad, contentDescription = "Enter channel number", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Text("123", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .tvFocusable(
                                                shape = RoundedCornerShape(10.dp),
                                                onClick = { showChannelDrawer = !showChannelDrawer },
                                            )
                                            .background(ObsidianCard.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.FormatListBulleted, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Text("Channels", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Zap Channel Drawer
        AnimatedVisibility(
            visible = showChannelDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            LazyColumn(
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight()
                    .background(Color(0xEE0D111A))
                    .border(1.dp, ObsidianBorder)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Text(
                        "QUICK ZAP CHANNELS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(6.dp),
                    )
                }
                items(channels, key = { it.id }) { ch ->
                    val current = ch.id == request.channelId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = current,
                                onClick = {
                                    onSwitchChannel(ch)
                                    showChannelDrawer = false
                                },
                            )
                            .background(if (current) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChannelLogoAvatar(ch.name, ch.logoUrl, ch.accentHex, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                            Text("CH ${ch.number} • ${ch.groupTitle}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        ResolutionBadge(ch.resolutionBadge)
                    }
                }
            }
        }
    }

    if (showTrackDialog) {
        val audioTracks = remember(playerHandle, showTrackDialog) {
            playerHandle?.getTracks(C.TRACK_TYPE_AUDIO).orEmpty()
        }
        val textTracks = remember(playerHandle, showTrackDialog) {
            playerHandle?.getTracks(C.TRACK_TYPE_TEXT).orEmpty()
        }
        TrackSelectionDialog(
            audioTracks = audioTracks,
            subtitleTracks = textTracks,
            onSelectTrack = { playerHandle?.selectTrack(it); showTrackDialog = false },
            onDisableSubtitles = { playerHandle?.disableSubtitles(); showTrackDialog = false },
            onDismiss = { showTrackDialog = false },
        )
    }
}

@Composable
private fun DiagLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

@Composable
private fun TrackSelectionDialog(
    audioTracks: List<SelectableTrack>,
    subtitleTracks: List<SelectableTrack>,
    onSelectTrack: (SelectableTrack) -> Unit,
    onDisableSubtitles: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Audio & Subtitles", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AUDIO TRACKS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                if (audioTracks.isEmpty()) {
                    Text("Default stream audio", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    audioTracks.forEach { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(8.dp),
                                    selected = tr.isSelected,
                                    onClick = { onSelectTrack(tr) },
                                )
                                .background(if (tr.isSelected) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(tr.label, color = if (tr.isSelected) ElectricCyan else TextPrimary)
                            if (tr.isSelected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("SUBTITLES", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                TextButton(onClick = onDisableSubtitles) {
                    Text("Off", color = TextSecondary)
                }
                subtitleTracks.forEach { tr ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusable(
                                shape = RoundedCornerShape(8.dp),
                                selected = tr.isSelected,
                                onClick = { onSelectTrack(tr) },
                            )
                            .background(if (tr.isSelected) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tr.label, color = if (tr.isSelected) ElectricCyan else TextPrimary)
                        if (tr.isSelected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = ElectricCyan) }
        },
    )
}
