package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.ReminderEntity
import com.example.ui.components.CatchupBadge
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.LiveBadge
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.formatEpochTime

@Composable
fun EpgGuideScreen(
    channels: List<ChannelEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    reminders: List<ReminderEntity>,
    preferences: PlayerPreferences,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleReminder: (EpgProgramEntity, ChannelEntity) -> Unit,
    onImportLocalEpgXml: ((Uri) -> Unit)? = null,
    restoreFocusTrigger: Int = 0,
    initialCommandKey: String? = null,
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val epgXmlMimeTypes = remember {
        arrayOf("text/xml", "application/xml", "application/gzip", "application/x-gzip", "*/*")
    }
    val epgFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalEpgXml?.invoke(uri)
        }
    }
    val nowMs = System.currentTimeMillis()
    val halfHourMs = 30 * 60_000L
    val windowStartMs = remember { (nowMs / halfHourMs) * halfHourMs - 60 * 60_000L }
    val slotCount = 12 // 6 hours of scrollable guide
    val dpPerMinute = 3.2f
    val totalGridWidth = (slotCount * 30 * dpPerMinute).dp
    val channelColWidth = 172.dp
    val horizontalScroll = rememberScrollState()

    var selectedPair by remember(channels, epgByChannel, initialCommandKey) {
        val savedChId = initialCommandKey?.removePrefix("epg_ch_")?.toLongOrNull()
        val ch = savedChId?.let { id -> channels.firstOrNull { it.id == id } } ?: channels.firstOrNull()
        val prog = ch?.let { epgByChannel[it.epgChannelId]?.firstOrNull { p -> nowMs in p.startEpochMs..p.endEpochMs } ?: epgByChannel[it.epgChannelId]?.firstOrNull() }
        mutableStateOf(if (ch != null && prog != null) ch to prog else null)
    }

    val progRequesters = remember { mutableStateMapOf<Long, FocusRequester>() }
    val reminderIds = remember(reminders) { reminders.map { it.programId }.toSet() }

    LaunchedEffect(restoreFocusTrigger) {
        if (restoreFocusTrigger > 0) {
            val targetProgId = selectedPair?.second?.id ?: return@LaunchedEffect
            kotlinx.coroutines.delay(60)
            runCatching { progRequesters[targetProgId]?.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Selected Program Inspector Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .border(1.dp, ObsidianBorderSubtle)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pair = selectedPair
            if (pair != null) {
                val (ch, prog) = pair
                val isAiringNow = nowMs in prog.startEpochMs..prog.endEpochMs
                val hasReminder = prog.id in reminderIds
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isAiringNow) LiveBadge()
                        Text(
                            text = "${ch.name} • ${formatEpochTime(prog.startEpochMs, preferences.use24HourClock)} – ${formatEpochTime(prog.endEpochMs, preferences.use24HourClock)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                        )
                        if (ch.hasCatchup) CatchupBadge(ch.catchupDays)
                    }
                    Text(
                        text = prog.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = prog.description.ifBlank { "Live programming on ${ch.name}." },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onImportLocalEpgXml != null) {
                        androidx.compose.material3.IconButton(
                            onClick = { epgFilePicker.launch(epgXmlMimeTypes) },
                            modifier = Modifier.testTag("epg_load_xml_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileOpen,
                                contentDescription = "Load EPG XML file",
                                tint = ElectricCyan,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onToggleReminder(prog, ch) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (hasReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = "Reminder",
                            tint = if (hasReminder) LuminousAmber else TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (hasReminder) "Saved" else "Remind",
                            color = if (hasReminder) LuminousAmber else TextPrimary,
                        )
                    }
                    Button(
                        onClick = { onWatchChannel(ch) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = TextOnCyan,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("epg_watch_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Watch")
                    }
                }
            } else {
                Text(
                    text = "TV Guide • Select a program to inspect details",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (onImportLocalEpgXml != null) {
                    OutlinedButton(
                        onClick = { epgFilePicker.launch(epgXmlMimeTypes) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("epg_load_xml_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = "Load EPG XML file",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Load .xml", color = ElectricCyan)
                    }
                }
            }
        }

        // Timeline Header Ruler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(Color(0xFF0A0E17))
                .border(1.dp, ObsidianBorderSubtle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .width(channelColWidth)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Text(
                    text = "TV GUIDE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(horizontalScroll),
            ) {
                Row(modifier = Modifier.width(totalGridWidth).fillMaxHeight()) {
                    for (i in 0 until slotCount) {
                        val slotTime = windowStartMs + i * halfHourMs
                        Box(
                            modifier = Modifier
                                .width((30 * dpPerMinute).dp)
                                .fillMaxHeight()
                                .border(0.5.dp, ObsidianBorderSubtle)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = formatEpochTime(slotTime, preferences.use24HourClock),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // EPG Rows + Now Line Overlay
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(channels, key = { it.id }) { ch ->
                    val programs = epgByChannel[ch.epgChannelId].orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Sticky channel label column
                        Row(
                            modifier = Modifier
                                .width(channelColWidth)
                                .fillMaxHeight()
                                .background(ObsidianSurface)
                                .border(0.5.dp, ObsidianBorderSubtle)
                                .tvFocusable(
                                    shape = RoundedCornerShape(0.dp),
                                    focusScale = 1.0f,
                                    idleBorderColor = Color.Transparent,
                                    onClick = { onWatchChannel(ch) },
                                )
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChannelLogoAvatar(ch.name, ch.logoUrl, ch.accentHex, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ch.number} ${ch.name}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = ch.groupTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }

                        // Horizontal program timeline row
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .horizontalScroll(horizontalScroll),
                        ) {
                            Box(modifier = Modifier.width(totalGridWidth).fillMaxHeight()) {
                                programs.forEach { prog ->
                                    val startOffsetMin = ((prog.startEpochMs - windowStartMs) / 60_000f).coerceAtLeast(0f)
                                    val clippedEnd = minOf(prog.endEpochMs, windowStartMs + slotCount * halfHourMs)
                                    val visibleStart = maxOf(prog.startEpochMs, windowStartMs)
                                    val durMin = ((clippedEnd - visibleStart) / 60_000f)
                                    if (durMin > 4f) {
                                        val isNow = nowMs in prog.startEpochMs..prog.endEpochMs
                                        val isSelected = selectedPair?.second?.id == prog.id
                                        val hasRem = prog.id in reminderIds

                                        Box(
                                            modifier = Modifier
                                                .offset(x = (startOffsetMin * dpPerMinute).dp)
                                                .width((durMin * dpPerMinute - 3f).dp)
                                                .fillMaxHeight()
                                                .padding(vertical = 2.dp)
                                                .tvFocusable(
                                                    shape = RoundedCornerShape(8.dp),
                                                    selected = isSelected,
                                                    focusScale = 1.01f,
                                                    idleBorderColor = if (isNow) ElectricCyan.copy(alpha = 0.4f) else ObsidianBorder,
                                                    focusRequester = progRequesters.getOrPut(prog.id) { FocusRequester() },
                                                    onFocused = { selectedPair = ch to prog },
                                                    onClick = {
                                                        selectedPair = ch to prog
                                                        onCommandSelected("epg_ch_${ch.id}")
                                                    },
                                                )
                                                .background(
                                                    when {
                                                        isSelected -> ElectricCyanGlow
                                                        isNow -> Color(0xFF162238)
                                                        else -> ObsidianCard
                                                    },
                                                    RoundedCornerShape(8.dp),
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Column(verticalArrangement = Arrangement.Center) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (hasRem) {
                                                        Icon(
                                                            Icons.Rounded.NotificationsActive,
                                                            contentDescription = "Reminder set",
                                                            tint = LuminousAmber,
                                                            modifier = Modifier.size(12.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = prog.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (isNow || isSelected) TextPrimary else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Text(
                                                    text = "${formatEpochTime(prog.startEpochMs, preferences.use24HourClock)} • ${prog.category}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isNow) ElectricCyan else TextSecondary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live "Now" vertical indicator line
                                val nowOffsetMin = ((nowMs - windowStartMs) / 60_000f)
                                if (nowOffsetMin in 0f..(slotCount * 30f)) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (nowOffsetMin * dpPerMinute).dp)
                                            .width(2.dp)
                                            .fillMaxHeight()
                                            .background(LiveCrimson),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
