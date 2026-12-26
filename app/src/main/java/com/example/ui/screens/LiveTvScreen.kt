package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlayerPreferences
import com.example.player.SenaPlayerView
import com.example.player.StreamDiagnostics
import com.example.ui.components.BroadcastProgressBar
import com.example.ui.components.CatchupBadge
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.LiveBadge
import com.example.ui.components.LockedBadge
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.formatEpochTime
import okhttp3.OkHttpClient

@Composable
fun LiveTvScreen(
    channels: List<ChannelEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    selectedChannelId: Long?,
    preferences: PlayerPreferences,
    okHttpClient: OkHttpClient,
    isWideScreen: Boolean,
    onSelectChannel: (Long) -> Unit,
    onOpenFullscreen: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onZapPreview: (Int) -> Unit,
    onOpenNumberPad: () -> Unit,
    isMediaActive: Boolean = true,
    restoreFocusTrigger: Int = 0,
    initialCategory: String? = null,
    onCategoryChanged: (String) -> Unit = {},
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val categories = remember(channels) {
        val dynamic = channels.map { it.groupTitle }.distinct().sorted()
        listOf("All", "Favorites", "Recent") + dynamic
    }
    var selectedCategory by rememberSaveable(initialCategory) {
        mutableStateOf(initialCategory?.takeIf { it.isNotBlank() } ?: "All")
    }
    var previewMuted by remember { mutableStateOf(false) }
    var diagnostics by remember { mutableStateOf(StreamDiagnostics()) }
    val channelListState = rememberLazyListState()
    val channelFocusRequesters = remember { mutableStateMapOf<Long, FocusRequester>() }
    var lastFocusedChannelId by remember { mutableStateOf<Long?>(null) }

    fun requesterForChannel(id: Long): FocusRequester =
        channelFocusRequesters.getOrPut(id) { FocusRequester() }

    val filteredChannels = remember(channels, selectedCategory) {
        when (selectedCategory) {
            "All" -> channels
            "Favorites" -> channels.filter { it.isFavorite }
            "Recent" -> channels.filter { it.lastWatchedAt > 0L }.sortedByDescending { it.lastWatchedAt }
            else -> channels.filter { it.groupTitle == selectedCategory }
        }
    }

    val activeChannel = remember(channels, filteredChannels, selectedChannelId) {
        channels.firstOrNull { it.id == selectedChannelId } ?: filteredChannels.firstOrNull()
    }

    LaunchedEffect(restoreFocusTrigger) {
        if (restoreFocusTrigger > 0 && isMediaActive) {
            val targetId = selectedChannelId ?: lastFocusedChannelId ?: activeChannel?.id
            if (targetId != null) {
                val targetIndex = filteredChannels.indexOfFirst { it.id == targetId }
                if (targetIndex >= 0) {
                    runCatching { channelListState.animateScrollToItem(targetIndex) }
                }
                kotlinx.coroutines.delay(60)
                runCatching { channelFocusRequesters[targetId]?.requestFocus() }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        if (isWideScreen) {
            // TiviMate-beats-Smarters 3-pane Broadcast Layout
            Row(modifier = Modifier.fillMaxSize()) {
                // Pane 1: Categories Rail
                LazyColumn(
                    modifier = Modifier
                        .width(176.dp)
                        .fillMaxHeight()
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorderSubtle)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item {
                        Text(
                            text = "CATEGORIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    items(categories) { category ->
                        val count = when (category) {
                            "All" -> channels.size
                            "Favorites" -> channels.count { it.isFavorite }
                            "Recent" -> channels.count { it.lastWatchedAt > 0L }
                            else -> channels.count { it.groupTitle == category }
                        }
                        val selected = selectedCategory == category
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = selected,
                                    focusScale = 1.02f,
                                    idleBorderColor = Color.Transparent,
                                    onClick = {
                                        selectedCategory = category
                                        onCategoryChanged(category)
                                    },
                                )
                                .background(
                                    if (selected) ElectricCyanGlow else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ElectricCyan else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ElectricCyan else TextSecondary,
                            )
                        }
                    }
                }

                // Pane 2: Channel List
                LazyColumn(
                    state = channelListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredChannels, key = { it.id }) { ch ->
                        val nowProg = findCurrentProg(epgByChannel[ch.epgChannelId])
                        ChannelRowCard(
                            channel = ch,
                            nowProgram = nowProg,
                            isSelected = activeChannel?.id == ch.id,
                            focusRequester = requesterForChannel(ch.id),
                            onFocused = { lastFocusedChannelId = ch.id },
                            onSelect = {
                                lastFocusedChannelId = ch.id
                                onCommandSelected("ch_${ch.id}")
                                if (activeChannel?.id == ch.id) {
                                    onOpenFullscreen(ch)
                                } else {
                                    onSelectChannel(ch.id)
                                }
                            },
                            onToggleFavorite = { onToggleFavorite(ch) },
                        )
                    }
                }

                // Pane 3: Live Preview & EPG Panel
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .background(ObsidianSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (activeChannel != null) {
                        PreviewPaneContent(
                            channel = activeChannel,
                            epgList = epgByChannel[activeChannel.epgChannelId].orEmpty(),
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            isMuted = previewMuted,
                            isMediaActive = isMediaActive,
                            diagnostics = diagnostics,
                            onToggleMute = { previewMuted = !previewMuted },
                            onDiagnostics = { diagnostics = it },
                            onOpenFullscreen = { onOpenFullscreen(activeChannel) },
                            onToggleFavorite = { onToggleFavorite(activeChannel) },
                            onZapPreview = onZapPreview,
                            onOpenNumberPad = onOpenNumberPad,
                        )
                    }
                }
            }
        } else {
            // Compact portrait layout: Preview Top + Category Chips + Channel List
            Column(modifier = Modifier.fillMaxSize()) {
                if (activeChannel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    ) {
                        if (isMediaActive) {
                            SenaPlayerView(
                                streamUrl = activeChannel.streamUrl,
                                okHttpClient = okHttpClient,
                                bufferProfile = preferences.bufferProfile,
                                aspectMode = preferences.defaultAspectMode,
                                isMuted = previewMuted,
                                onDiagnosticsUpdate = { diagnostics = it },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid))
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color(0xAA07090F))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeChannel.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${diagnostics.qualityBadge} • ${diagnostics.bitrateText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = onOpenNumberPad,
                                    modifier = Modifier.testTag("live_compact_keypad_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Dialpad,
                                        contentDescription = "Enter channel number",
                                        tint = ElectricCyan,
                                    )
                                }
                                IconButton(onClick = { onZapPreview(-1) }) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Previous channel",
                                        tint = TextPrimary,
                                    )
                                }
                                IconButton(onClick = { onZapPreview(1) }) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Next channel",
                                        tint = TextPrimary,
                                    )
                                }
                                IconButton(onClick = { previewMuted = !previewMuted }) {
                                    Icon(
                                        if (previewMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = "Toggle mute",
                                        tint = TextPrimary,
                                    )
                                }
                                IconButton(onClick = { onOpenFullscreen(activeChannel) }) {
                                    Icon(
                                        Icons.Rounded.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = ElectricCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories) { category ->
                        val selected = selectedCategory == category
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(24.dp),
                                    selected = selected,
                                    onClick = {
                                        selectedCategory = category
                                        onCategoryChanged(category)
                                    },
                                )
                                .background(
                                    if (selected) ElectricCyanGlow else ObsidianCard,
                                    RoundedCornerShape(24.dp),
                                )
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ElectricCyan else TextSecondary,
                            )
                        }
                    }
                }

                LazyColumn(
                    state = channelListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredChannels, key = { it.id }) { ch ->
                        val nowProg = findCurrentProg(epgByChannel[ch.epgChannelId])
                        ChannelRowCard(
                            channel = ch,
                            nowProgram = nowProg,
                            isSelected = activeChannel?.id == ch.id,
                            focusRequester = requesterForChannel(ch.id),
                            onFocused = { lastFocusedChannelId = ch.id },
                            onSelect = {
                                lastFocusedChannelId = ch.id
                                onCommandSelected("ch_${ch.id}")
                                onSelectChannel(ch.id)
                            },
                            onToggleFavorite = { onToggleFavorite(ch) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPaneContent(
    channel: ChannelEntity,
    epgList: List<EpgProgramEntity>,
    preferences: PlayerPreferences,
    okHttpClient: OkHttpClient,
    isMuted: Boolean,
    isMediaActive: Boolean,
    diagnostics: StreamDiagnostics,
    onToggleMute: () -> Unit,
    onDiagnostics: (StreamDiagnostics) -> Unit,
    onOpenFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onZapPreview: (Int) -> Unit,
    onOpenNumberPad: () -> Unit,
) {
    val now = System.currentTimeMillis()
    val current = findCurrentProg(epgList)
    val upcoming = epgList.filter { it.startEpochMs > now }.take(3)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
    ) {
        if (isMediaActive) {
            SenaPlayerView(
                streamUrl = channel.streamUrl,
                okHttpClient = okHttpClient,
                bufferProfile = preferences.bufferProfile,
                aspectMode = preferences.defaultAspectMode,
                isMuted = isMuted,
                onDiagnosticsUpdate = onDiagnostics,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid))
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LiveBadge()
            ResolutionBadge(diagnostics.qualityBadge)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .background(Color(0x9907090F), RoundedCornerShape(10.dp)),
        ) {
            IconButton(onClick = onToggleMute) {
                Icon(
                    if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "Mute toggle",
                    tint = TextPrimary,
                )
            }
            IconButton(
                onClick = onOpenFullscreen,
                modifier = Modifier.testTag("live_preview_fullscreen"),
            ) {
                Icon(
                    Icons.Rounded.Fullscreen,
                    contentDescription = "Open fullscreen",
                    tint = ElectricCyan,
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ChannelLogoAvatar(channel.name, channel.logoUrl, channel.accentHex, size = 46.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = "CH ${channel.number} • ${diagnostics.protocolLabel} • ${diagnostics.resolutionText} • ${diagnostics.bitrateText}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Toggle favorite",
                tint = if (channel.isFavorite) LiveCrimson else TextSecondary,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onOpenFullscreen,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("live_watch_fullscreen_button"),
        ) {
            Icon(Icons.Rounded.Fullscreen, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Watch Fullscreen", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .height(48.dp)
                .testTag("live_keypad_button")
                .tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    onClick = onOpenNumberPad,
                )
                .background(ObsidianCard, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Rounded.Dialpad,
                    contentDescription = "Enter channel number",
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                )
                Text("123", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
        }
        IconButton(
            onClick = { onZapPreview(-1) },
            modifier = Modifier
                .background(ObsidianCard, RoundedCornerShape(12.dp))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp)),
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Previous channel",
                tint = TextPrimary,
            )
        }
        IconButton(
            onClick = { onZapPreview(1) },
            modifier = Modifier
                .background(ObsidianCard, RoundedCornerShape(12.dp))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp)),
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Next channel",
                tint = TextPrimary,
            )
        }
    }

    if (current != null) {
        val progress = if (current.endEpochMs > current.startEpochMs) {
            ((now - current.startEpochMs).toFloat() / (current.endEpochMs - current.startEpochMs).toFloat()).coerceIn(0f, 1f)
        } else 0.5f
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianCard, RoundedCornerShape(12.dp))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                Text(
                    "${formatEpochTime(current.startEpochMs, preferences.use24HourClock)} – ${formatEpochTime(current.endEpochMs, preferences.use24HourClock)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Text(current.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            if (current.description.isNotBlank()) {
                Text(
                    current.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BroadcastProgressBar(progress = progress)
        }
    }

    if (upcoming.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("UP NEXT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            upcoming.forEach { prog ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatEpochTime(prog.startEpochMs, preferences.use24HourClock),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.width(62.dp),
                    )
                    Text(
                        text = prog.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelRowCard(
    channel: ChannelEntity,
    nowProgram: EpgProgramEntity?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
) {
    val now = System.currentTimeMillis()
    val progress = if (nowProgram != null && nowProgram.endEpochMs > nowProgram.startEpochMs) {
        ((now - nowProgram.startEpochMs).toFloat() / (nowProgram.endEpochMs - nowProgram.startEpochMs).toFloat()).coerceIn(0.03f, 1f)
    } else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                selected = isSelected,
                focusScale = 1.015f,
                focusRequester = focusRequester,
                onFocused = onFocused,
                onClick = onSelect,
            )
            .background(
                if (isSelected) ElectricCyanGlow else ObsidianCard,
                RoundedCornerShape(12.dp),
            )
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = channel.number.toString().padStart(3, '0'),
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) ElectricCyan else TextSecondary,
            modifier = Modifier.width(34.dp),
        )
        ChannelLogoAvatar(channel.name, channel.logoUrl, channel.accentHex, size = 38.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                ResolutionBadge(channel.resolutionBadge)
                if (channel.hasCatchup) CatchupBadge(channel.catchupDays)
                if (channel.isLocked) LockedBadge()
            }
            Text(
                text = nowProgram?.title ?: "${channel.groupTitle} • Live",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress > 0f) {
                BroadcastProgressBar(progress = progress)
            }
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite channel",
                tint = if (channel.isFavorite) LiveCrimson else TextSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

private fun findCurrentProg(list: List<EpgProgramEntity>?): EpgProgramEntity? {
    if (list.isNullOrEmpty()) return null
    val now = System.currentTimeMillis()
    return list.firstOrNull { now in it.startEpochMs..it.endEpochMs } ?: list.firstOrNull()
}
