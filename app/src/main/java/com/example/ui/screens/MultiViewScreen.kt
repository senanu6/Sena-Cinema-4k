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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.PlayerPreferences
import com.example.player.SenaPlayerView
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.LiveBadge
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MultiViewLayout
import okhttp3.OkHttpClient

@Composable
fun MultiViewScreen(
    channels: List<ChannelEntity>,
    layout: MultiViewLayout,
    slotChannelIds: List<Long?>,
    activeAudioSlot: Int,
    preferences: PlayerPreferences,
    okHttpClient: OkHttpClient,
    onChangeLayout: (MultiViewLayout) -> Unit,
    onSetAudioSlot: (Int) -> Unit,
    onAssignSlotChannel: (Int, Long?) -> Unit,
    onMaximizeChannel: (ChannelEntity) -> Unit,
    isMediaActive: Boolean = true,
    restoreFocusTrigger: Int = 0,
    initialSlotIndex: Int = 0,
    onSlotSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    var lastFocusedSlot by remember(initialSlotIndex) { mutableIntStateOf(initialSlotIndex.coerceIn(0, 3)) }
    val slotRequesters = remember { List(4) { FocusRequester() } }

    var wasPickerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(restoreFocusTrigger, pickerSlotIndex) {
        val pickerClosed = wasPickerOpen && pickerSlotIndex == null
        wasPickerOpen = pickerSlotIndex != null
        if ((restoreFocusTrigger > 0 || pickerClosed) && isMediaActive && pickerSlotIndex == null) {
            kotlinx.coroutines.delay(60)
            runCatching { slotRequesters.getOrNull(lastFocusedSlot)?.requestFocus() }
        }
    }

    fun channelAt(idx: Int): ChannelEntity? {
        val id = slotChannelIds.getOrNull(idx) ?: return null
        return channels.firstOrNull { it.id == id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Layout Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = ElectricCyan)
                Column {
                    Text(
                        text = "Multi-View Broadcast Wall",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Tap any tile to focus its audio • Swap or maximize streams live",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiViewLayout.entries.forEach { mode ->
                    val selected = layout == mode
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("multiview_layout_${mode.name.lowercase()}")
                            .tvFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = { onChangeLayout(mode) },
                            )
                            .background(
                                if (selected) ElectricCyanGlow else ObsidianCard,
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ElectricCyan else TextSecondary,
                        )
                    }
                }
            }
        }

        // Dynamic Multi-Screen Grid
        when (layout) {
            MultiViewLayout.DUAL -> {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MultiViewTile(
                        slotIndex = 0,
                        channel = channelAt(0),
                        isAudioActive = activeAudioSlot == 0,
                        isMediaActive = isMediaActive,
                        focusRequester = slotRequesters[0],
                        onFocused = { lastFocusedSlot = 0 },
                        preferences = preferences,
                        okHttpClient = okHttpClient,
                        onFocusAudio = { lastFocusedSlot = 0; onSetAudioSlot(0) },
                        onSwap = { lastFocusedSlot = 0; pickerSlotIndex = 0 },
                        onClear = { onAssignSlotChannel(0, null) },
                        onMaximize = { lastFocusedSlot = 0; channelAt(0)?.let(onMaximizeChannel) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    MultiViewTile(
                        slotIndex = 1,
                        channel = channelAt(1),
                        isAudioActive = activeAudioSlot == 1,
                        isMediaActive = isMediaActive,
                        focusRequester = slotRequesters[1],
                        onFocused = { lastFocusedSlot = 1 },
                        preferences = preferences,
                        okHttpClient = okHttpClient,
                        onFocusAudio = { lastFocusedSlot = 1; onSetAudioSlot(1) },
                        onSwap = { lastFocusedSlot = 1; pickerSlotIndex = 1 },
                        onClear = { onAssignSlotChannel(1, null) },
                        onMaximize = { lastFocusedSlot = 1; channelAt(1)?.let(onMaximizeChannel) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            MultiViewLayout.PIP_1_PLUS_2 -> {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MultiViewTile(
                        slotIndex = 0,
                        channel = channelAt(0),
                        isAudioActive = activeAudioSlot == 0,
                        isMediaActive = isMediaActive,
                        focusRequester = slotRequesters[0],
                        onFocused = { lastFocusedSlot = 0 },
                        preferences = preferences,
                        okHttpClient = okHttpClient,
                        onFocusAudio = { lastFocusedSlot = 0; onSetAudioSlot(0) },
                        onSwap = { lastFocusedSlot = 0; pickerSlotIndex = 0 },
                        onClear = { onAssignSlotChannel(0, null) },
                        onMaximize = { lastFocusedSlot = 0; channelAt(0)?.let(onMaximizeChannel) },
                        modifier = Modifier.weight(1.75f).fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MultiViewTile(
                            slotIndex = 1,
                            channel = channelAt(1),
                            isAudioActive = activeAudioSlot == 1,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[1],
                            onFocused = { lastFocusedSlot = 1 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 1; onSetAudioSlot(1) },
                            onSwap = { lastFocusedSlot = 1; pickerSlotIndex = 1 },
                            onClear = { onAssignSlotChannel(1, null) },
                            onMaximize = { lastFocusedSlot = 1; channelAt(1)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                        MultiViewTile(
                            slotIndex = 2,
                            channel = channelAt(2),
                            isAudioActive = activeAudioSlot == 2,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[2],
                            onFocused = { lastFocusedSlot = 2 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 2; onSetAudioSlot(2) },
                            onSwap = { lastFocusedSlot = 2; pickerSlotIndex = 2 },
                            onClear = { onAssignSlotChannel(2, null) },
                            onMaximize = { lastFocusedSlot = 2; channelAt(2)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }

            MultiViewLayout.QUAD -> {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MultiViewTile(
                            slotIndex = 0,
                            channel = channelAt(0),
                            isAudioActive = activeAudioSlot == 0,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[0],
                            onFocused = { lastFocusedSlot = 0 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 0; onSetAudioSlot(0) },
                            onSwap = { lastFocusedSlot = 0; pickerSlotIndex = 0 },
                            onClear = { onAssignSlotChannel(0, null) },
                            onMaximize = { lastFocusedSlot = 0; channelAt(0)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        MultiViewTile(
                            slotIndex = 1,
                            channel = channelAt(1),
                            isAudioActive = activeAudioSlot == 1,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[1],
                            onFocused = { lastFocusedSlot = 1 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 1; onSetAudioSlot(1) },
                            onSwap = { lastFocusedSlot = 1; pickerSlotIndex = 1 },
                            onClear = { onAssignSlotChannel(1, null) },
                            onMaximize = { lastFocusedSlot = 1; channelAt(1)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MultiViewTile(
                            slotIndex = 2,
                            channel = channelAt(2),
                            isAudioActive = activeAudioSlot == 2,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[2],
                            onFocused = { lastFocusedSlot = 2 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 2; onSetAudioSlot(2) },
                            onSwap = { lastFocusedSlot = 2; pickerSlotIndex = 2 },
                            onClear = { onAssignSlotChannel(2, null) },
                            onMaximize = { lastFocusedSlot = 2; channelAt(2)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        MultiViewTile(
                            slotIndex = 3,
                            channel = channelAt(3),
                            isAudioActive = activeAudioSlot == 3,
                            isMediaActive = isMediaActive,
                            focusRequester = slotRequesters[3],
                            onFocused = { lastFocusedSlot = 3 },
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onFocusAudio = { lastFocusedSlot = 3; onSetAudioSlot(3) },
                            onSwap = { lastFocusedSlot = 3; pickerSlotIndex = 3 },
                            onClear = { onAssignSlotChannel(3, null) },
                            onMaximize = { lastFocusedSlot = 3; channelAt(3)?.let(onMaximizeChannel) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }

    // Channel Swap Dialog
    val targetSlot = pickerSlotIndex
    if (targetSlot != null) {
        AlertDialog(
            onDismissRequest = { pickerSlotIndex = null },
            containerColor = ObsidianSurface,
            title = {
                Text("Select Channel for Screen ${targetSlot + 1}", color = TextPrimary)
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(channels, key = { it.id }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    onClick = {
                                        onAssignSlotChannel(targetSlot, ch.id)
                                        onSlotSelected(targetSlot)
                                        pickerSlotIndex = null
                                    },
                                )
                                .background(ObsidianCard, RoundedCornerShape(10.dp))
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
            },
            confirmButton = {
                TextButton(onClick = { pickerSlotIndex = null }) {
                    Text("Close", color = ElectricCyan)
                }
            },
        )
    }
}

@Composable
private fun MultiViewTile(
    slotIndex: Int,
    channel: ChannelEntity?,
    isAudioActive: Boolean,
    preferences: PlayerPreferences,
    okHttpClient: OkHttpClient,
    onFocusAudio: () -> Unit,
    onSwap: () -> Unit,
    onClear: () -> Unit,
    onMaximize: () -> Unit,
    modifier: Modifier = Modifier,
    isMediaActive: Boolean = true,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = if (isAudioActive) 1.5.dp else 1.dp,
                color = if (isAudioActive) Color(0xFF10B981).copy(alpha = 0.6f) else ObsidianBorder,
                shape = shape,
            )
            .background(ObsidianCard)
            .tvFocusable(
                shape = shape,
                selected = isAudioActive,
                focusScale = 1.0f,
                focusRequester = focusRequester,
                onFocused = onFocused,
                onClick = if (channel != null) onFocusAudio else onSwap,
            ),
    ) {
        if (channel != null) {
            if (isMediaActive) {
                SenaPlayerView(
                    streamUrl = channel.streamUrl,
                    okHttpClient = okHttpClient,
                    bufferProfile = preferences.bufferProfile,
                    isMuted = !isAudioActive,
                    showMinimalError = true,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid))
            }
            // Top bar overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(Color(0x9907090F))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    LiveBadge()
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (isAudioActive) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = if (isAudioActive) "Audio active" else "Muted",
                    tint = if (isAudioActive) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            // Bottom quick controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(Color(0xAA07090F), RoundedCornerShape(10.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSwap) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap channel", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMaximize) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "Maximize", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove screen", tint = TextSecondary, modifier = Modifier.size(17.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add channel", tint = ElectricCyan, modifier = Modifier.size(30.dp))
                Text("Screen ${slotIndex + 1} • Pick Channel", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
        }
    }
}
