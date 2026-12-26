package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.VodItemEntity
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.formatEpochTime

@Composable
fun SearchScreen(
    query: String,
    channels: List<ChannelEntity>,
    epgMatches: List<EpgProgramEntity>,
    vodMatches: List<VodItemEntity>,
    allChannels: List<ChannelEntity>,
    preferences: PlayerPreferences,
    onQueryChange: (String) -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    onOpenVod: (VodItemEntity) -> Unit,
    restoreFocusTrigger: Int = 0,
    initialFilter: String? = null,
    initialCommandKey: String? = null,
    onFilterChanged: (String) -> Unit = {},
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable(initialFilter) {
        mutableStateOf(initialFilter?.takeIf { it.isNotBlank() } ?: "All")
    }
    val filters = listOf("All", "Channels", "TV Guide", "VOD")
    val requesters = remember { mutableStateMapOf<String, FocusRequester>() }
    var lastSelectedKey by remember(initialCommandKey) { mutableStateOf(initialCommandKey) }

    fun reqFor(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    LaunchedEffect(restoreFocusTrigger) {
        if (restoreFocusTrigger > 0) {
            val targetKey = lastSelectedKey ?: initialCommandKey ?: return@LaunchedEffect
            kotlinx.coroutines.delay(60)
            runCatching { requesters[targetKey]?.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Universal Search", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search live channels, EPG shows, movies, series…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = ObsidianBorder,
                focusedContainerColor = ObsidianCard,
                unfocusedContainerColor = ObsidianCard,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(reqFor("search_input"))
                .onFocusChanged { if (it.isFocused) lastSelectedKey = "search_input" }
                .testTag("global_search_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { tab ->
                val selected = filter == tab
                val tabKey = "filter_$tab"
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusable(
                            shape = RoundedCornerShape(24.dp),
                            selected = selected,
                            focusRequester = reqFor(tabKey),
                            onFocused = { lastSelectedKey = tabKey },
                            onClick = {
                                filter = tab
                                lastSelectedKey = tabKey
                                onFilterChanged(tab)
                                onCommandSelected(tabKey)
                            },
                        )
                        .background(if (selected) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tab,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ElectricCyan else TextSecondary,
                    )
                }
            }
        }

        if (query.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                Text("Search everything at once", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Try \"4K\", \"Sports\", \"Orbital\", or \"Tears\"", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("4K", "Sports", "News", "Orbital", "Sintel", "Aurora")) { term ->
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(24.dp),
                                    onClick = { onQueryChange(term) },
                                )
                                .background(ObsidianCard, RoundedCornerShape(24.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(term, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if ((filter == "All" || filter == "Channels") && channels.isNotEmpty()) {
                    item {
                        Text("Live Channels (${channels.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                    items(channels, key = { "ch_${it.id}" }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusRequester = reqFor("ch_${ch.id}"),
                                    onFocused = { lastSelectedKey = "ch_${ch.id}" },
                                    onClick = {
                                        lastSelectedKey = "ch_${ch.id}"
                                        onCommandSelected("ch_${ch.id}")
                                        onWatchChannel(ch)
                                    },
                                )
                                .background(ObsidianCard, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChannelLogoAvatar(ch.name, ch.logoUrl, ch.accentHex, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("CH ${ch.number} • ${ch.groupTitle}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            ResolutionBadge(ch.resolutionBadge)
                        }
                    }
                }

                if ((filter == "All" || filter == "TV Guide") && epgMatches.isNotEmpty()) {
                    item {
                        Text("TV Guide Programs (${epgMatches.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                    items(epgMatches, key = { "epg_${it.id}" }) { prog ->
                        val matchedChannel = allChannels.firstOrNull { it.epgChannelId == prog.epgChannelId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = { matchedChannel?.let(onWatchChannel) },
                                )
                                .background(ObsidianCard, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prog.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${matchedChannel?.name ?: prog.epgChannelId} • ${formatEpochTime(prog.startEpochMs, preferences.use24HourClock)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }

                if ((filter == "All" || filter == "VOD") && vodMatches.isNotEmpty()) {
                    item {
                        Text("Movies & Series (${vodMatches.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(vodMatches, key = { "vod_${it.id}" }) { vod ->
                                VodPosterCard(item = vod, onClick = { onOpenVod(vod) })
                            }
                        }
                    }
                }

                if (channels.isEmpty() && epgMatches.isEmpty() && vodMatches.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text("No matches found for \"$query\"", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
