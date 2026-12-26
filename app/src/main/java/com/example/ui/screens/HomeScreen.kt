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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewList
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.VodItemEntity
import com.example.data.local.WatchHistoryEntity
import com.example.ui.components.BroadcastProgressBar
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.LiveBadge
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.SenaDestination
import com.example.ui.components.VodArtworkImage
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent

@Composable
fun HomeScreen(
    activePlaylist: PlaylistEntity?,
    channels: List<ChannelEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    movies: List<VodItemEntity>,
    series: List<VodItemEntity>,
    watchHistory: List<WatchHistoryEntity>,
    isWideScreen: Boolean,
    onNavigate: (SenaDestination) -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onOpenVod: (VodItemEntity) -> Unit,
    restoreFocusTrigger: Int = 0,
    initialCommandKey: String? = null,
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val featuredChannel = channels.firstOrNull { it.resolutionBadge == "4K" } ?: channels.firstOrNull()
    val liveFavorites = channels.filter { it.isFavorite }.ifEmpty { channels.take(6) }
    val itemFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    var lastSelectedKey by remember(initialCommandKey) { mutableStateOf(initialCommandKey) }

    fun requesterFor(key: String): FocusRequester =
        itemFocusRequesters.getOrPut(key) { FocusRequester() }

    LaunchedEffect(restoreFocusTrigger) {
        if (restoreFocusTrigger > 0) {
            val targetKey = lastSelectedKey ?: initialCommandKey ?: return@LaunchedEffect
            kotlinx.coroutines.delay(60)
            runCatching { itemFocusRequesters[targetKey]?.requestFocus() }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Hero Showcase Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWideScreen) 310.dp else 280.dp),
            ) {
                LocalArtworkImage(
                    resId = R.drawable.img_hero_featured_1798219816780,
                    contentDescription = "Featured live broadcast backdrop",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF207090F),
                                    Color(0xB807090F),
                                    Color(0x3307090F),
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x5507090F),
                                    Color.Transparent,
                                    ObsidianVoid,
                                )
                            )
                        )
                )

                // Top status row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xAA0D111A))
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SignalEmerald)
                        )
                        Text(
                            text = "${activePlaylist?.name ?: "Public Demo Streams"} • ${channels.size} Live",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_search_button")
                                .tvFocusable(
                                    shape = CircleShape,
                                    focusRequester = requesterFor("home_search"),
                                    onFocused = { lastSelectedKey = "home_search" },
                                    onClick = {
                                        lastSelectedKey = "home_search"
                                        onCommandSelected("home_search")
                                        onNavigate(SenaDestination.SEARCH)
                                    },
                                )
                                .background(Color(0xAA0D111A), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Global search",
                                tint = TextPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                // Hero Headline & Actions
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiveBadge()
                        ResolutionBadge("4K")
                        ResolutionBadge("HLS")
                    }
                    Text(
                        text = featuredChannel?.name ?: "SenaStream3 Broadcast",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Instant channel zapping, timeline EPG, 4-way Multi-View & real-time telemetry.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                lastSelectedKey = "hero_watch"
                                onCommandSelected("hero_watch")
                                featuredChannel?.let(onWatchChannel)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = TextOnCyan,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .focusRequester(requesterFor("hero_watch"))
                                .onFocusChanged { if (it.isFocused) lastSelectedKey = "hero_watch" }
                                .testTag("hero_watch_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Watch Live", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                lastSelectedKey = "hero_multiview"
                                onCommandSelected("hero_multiview")
                                onNavigate(SenaDestination.MULTIVIEW)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .focusRequester(requesterFor("hero_multiview"))
                                .onFocusChanged { if (it.isFocused) lastSelectedKey = "hero_multiview" }
                                .testTag("hero_multiview_button"),
                        ) {
                            Icon(
                                Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Multi-View", color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Quick Access Broadcast Tiles
        item {
            SectionHeader(title = "Command Center")
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    QuickTile(
                        title = "Live TV",
                        subtitle = "${channels.size} channels",
                        icon = Icons.Rounded.LiveTv,
                        accent = ElectricCyan,
                        tag = "quick_live",
                        focusRequester = requesterFor("quick_live"),
                        onFocused = { lastSelectedKey = "quick_live" },
                        onClick = {
                            lastSelectedKey = "quick_live"
                            onCommandSelected("quick_live")
                            onNavigate(SenaDestination.LIVE)
                        },
                    )
                }
                item {
                    QuickTile(
                        title = "TV Guide",
                        subtitle = "EPG Timeline",
                        icon = Icons.Rounded.ViewList,
                        accent = SignalEmerald,
                        tag = "quick_guide",
                        focusRequester = requesterFor("quick_guide"),
                        onFocused = { lastSelectedKey = "quick_guide" },
                        onClick = {
                            lastSelectedKey = "quick_guide"
                            onCommandSelected("quick_guide")
                            onNavigate(SenaDestination.GUIDE)
                        },
                    )
                }
                item {
                    QuickTile(
                        title = "Multi-View",
                        subtitle = "Up to 4 screens",
                        icon = Icons.Rounded.GridView,
                        accent = LuminousAmber,
                        tag = "quick_multiview",
                        focusRequester = requesterFor("quick_multiview"),
                        onFocused = { lastSelectedKey = "quick_multiview" },
                        onClick = {
                            lastSelectedKey = "quick_multiview"
                            onCommandSelected("quick_multiview")
                            onNavigate(SenaDestination.MULTIVIEW)
                        },
                    )
                }
                item {
                    QuickTile(
                        title = "Movies",
                        subtitle = "${movies.size} titles",
                        icon = Icons.Rounded.Movie,
                        accent = VioletAccent,
                        tag = "quick_movies",
                        focusRequester = requesterFor("quick_movies"),
                        onFocused = { lastSelectedKey = "quick_movies" },
                        onClick = {
                            lastSelectedKey = "quick_movies"
                            onCommandSelected("quick_movies")
                            onNavigate(SenaDestination.MOVIES)
                        },
                    )
                }
                item {
                    QuickTile(
                        title = "Series",
                        subtitle = "${series.size} shows",
                        icon = Icons.Rounded.Tv,
                        accent = Color(0xFFEC4899),
                        tag = "quick_series",
                        focusRequester = requesterFor("quick_series"),
                        onFocused = { lastSelectedKey = "quick_series" },
                        onClick = {
                            lastSelectedKey = "quick_series"
                            onCommandSelected("quick_series")
                            onNavigate(SenaDestination.SERIES)
                        },
                    )
                }
                item {
                    QuickTile(
                        title = "Add Playlist",
                        subtitle = "M3U / Xtream",
                        icon = Icons.Rounded.Add,
                        accent = ElectricCyan,
                        tag = "quick_playlist",
                        focusRequester = requesterFor("quick_playlist"),
                        onFocused = { lastSelectedKey = "quick_playlist" },
                        onClick = {
                            lastSelectedKey = "quick_playlist"
                            onCommandSelected("quick_playlist")
                            onNavigate(SenaDestination.SETTINGS)
                        },
                    )
                }
            }
        }

        // Continue Watching Rail
        if (watchHistory.isNotEmpty()) {
            item {
                SectionHeader(title = "Continue Watching")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(watchHistory, key = { it.contentKey }) { entry ->
                        val progress = if (entry.durationMs > 0L) {
                            (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0.2f
                        val cardKey = "history_${entry.contentKey}"
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(14.dp),
                                    focusRequester = requesterFor(cardKey),
                                    onFocused = { lastSelectedKey = cardKey },
                                    onClick = {
                                        lastSelectedKey = cardKey
                                        onCommandSelected(cardKey)
                                        onResumeHistory(entry)
                                    },
                                )
                                .background(ObsidianCard, RoundedCornerShape(14.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                            ) {
                                VodArtworkImage(
                                    posterUrl = entry.imageUrl,
                                    artworkKey = entry.artworkKey,
                                    contentDescription = entry.title,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x5507090F))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xCC00D4FF)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Resume",
                                        tint = TextOnCyan,
                                    )
                                }
                                BroadcastProgressBar(
                                    progress = progress,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = entry.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Now Favorites Rail
        if (liveFavorites.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Live Now • Favorites",
                    actionLabel = "All Live",
                    onAction = { onNavigate(SenaDestination.LIVE) },
                )
                Spacer(Modifier.height(10.dp))
                val now = System.currentTimeMillis()
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(liveFavorites, key = { it.id }) { ch ->
                        val curr = epgByChannel[ch.epgChannelId]?.firstOrNull { now in it.startEpochMs..it.endEpochMs }
                            ?: epgByChannel[ch.epgChannelId]?.firstOrNull()
                        val progress = if (curr != null && curr.endEpochMs > curr.startEpochMs) {
                            ((now - curr.startEpochMs).toFloat() / (curr.endEpochMs - curr.startEpochMs).toFloat()).coerceIn(0.05f, 1f)
                        } else 0.4f

                        val chKey = "fav_ch_${ch.id}"
                        Column(
                            modifier = Modifier
                                .width(235.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(14.dp),
                                    focusRequester = requesterFor(chKey),
                                    onFocused = { lastSelectedKey = chKey },
                                    onClick = {
                                        lastSelectedKey = chKey
                                        onCommandSelected(chKey)
                                        onWatchChannel(ch)
                                    },
                                )
                                .background(ObsidianCard, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ChannelLogoAvatar(
                                    name = ch.name,
                                    logoUrl = ch.logoUrl,
                                    accentHex = ch.accentHex,
                                    size = 42.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "CH ${ch.number} • ${ch.groupTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                                ResolutionBadge(ch.resolutionBadge)
                            }
                            Text(
                                text = curr?.title ?: "Live Broadcast",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BroadcastProgressBar(progress = progress)
                        }
                    }
                }
            }
        }

        // Featured Movies Rail
        if (movies.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Featured Cinema",
                    actionLabel = "Browse",
                    onAction = { onNavigate(SenaDestination.MOVIES) },
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(movies, key = { it.id }) { movie ->
                        val mKey = "movie_${movie.id}"
                        VodPosterCard(
                            item = movie,
                            focusRequester = requesterFor(mKey),
                            onFocused = { lastSelectedKey = mKey },
                            onClick = {
                                lastSelectedKey = mKey
                                onCommandSelected(mKey)
                                onOpenVod(movie)
                            },
                        )
                    }
                }
            }
        }

        // Featured Series Rail
        if (series.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Featured Series",
                    actionLabel = "Browse",
                    onAction = { onNavigate(SenaDestination.SERIES) },
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(series, key = { it.id }) { show ->
                        val sKey = "series_${show.id}"
                        VodPosterCard(
                            item = show,
                            focusRequester = requesterFor(sKey),
                            onFocused = { lastSelectedKey = sKey },
                            onClick = {
                                lastSelectedKey = sKey
                                onCommandSelected(sKey)
                                onOpenVod(show)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .tvFocusable(
                        shape = RoundedCornerShape(10.dp),
                        idleBorderColor = Color.Transparent,
                        onClick = onAction,
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .width(168.dp)
            .height(68.dp)
            .testTag(tag)
            .tvFocusable(
                shape = RoundedCornerShape(14.dp),
                focusColor = accent,
                focusRequester = focusRequester,
                onFocused = onFocused,
                onClick = onClick,
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(ObsidianCardHigh, ObsidianCard)
                ),
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(21.dp),
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun VodPosterCard(
    item: VodItemEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .width(142.dp)
            .tvFocusable(
                shape = RoundedCornerShape(14.dp),
                focusRequester = focusRequester,
                onFocused = onFocused,
                onClick = onClick,
            )
            .background(ObsidianCard, RoundedCornerShape(14.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
        ) {
            VodArtworkImage(
                posterUrl = item.posterUrl,
                artworkKey = item.artworkKey,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                ResolutionBadge(item.resolutionBadge)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color(0xCC07090F), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "Rating",
                    tint = LuminousAmber,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = String.format("%.1f", item.rating),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                )
            }
        }
        Column(modifier = Modifier.padding(9.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.category} • ${item.year}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}
