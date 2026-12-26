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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SeriesEpisodeEntity
import com.example.data.local.VodItemEntity
import com.example.ui.components.BroadcastProgressBar
import com.example.ui.components.ResolutionBadge
import com.example.ui.components.VodArtworkImage
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.Flow

@Composable
fun VodCatalogScreen(
    title: String,
    items: List<VodItemEntity>,
    observeEpisodes: (Long) -> Flow<List<SeriesEpisodeEntity>>,
    onPlayMovie: (VodItemEntity) -> Unit,
    onPlayEpisode: (VodItemEntity, SeriesEpisodeEntity) -> Unit,
    onToggleFavorite: (VodItemEntity) -> Unit,
    initialSelectedItem: VodItemEntity? = null,
    onClearInitialSelection: () -> Unit = {},
    restoreFocusTrigger: Int = 0,
    initialCategory: String? = null,
    initialSortBy: String? = null,
    initialVodId: Long? = null,
    onCategoryChanged: (String) -> Unit = {},
    onSortChanged: (String) -> Unit = {},
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val categories = remember(items) {
        listOf("All", "Watchlist") + items.map { it.category }.distinct().sorted()
    }
    var selectedCategory by rememberSaveable(initialCategory) {
        mutableStateOf(initialCategory?.takeIf { it.isNotBlank() } ?: "All")
    }
    var sortBy by rememberSaveable(initialSortBy) {
        mutableStateOf(initialSortBy?.takeIf { it.isNotBlank() } ?: "Rating")
    }
    var detailItem by remember(initialSelectedItem) { mutableStateOf(initialSelectedItem) }
    var lastSelectedVodId by remember(initialSelectedItem?.id, initialVodId) {
        mutableStateOf(initialSelectedItem?.id ?: initialVodId)
    }
    val posterRequesters = remember { mutableStateMapOf<Long, FocusRequester>() }

    LaunchedEffect(restoreFocusTrigger, detailItem) {
        if (detailItem == null) {
            val targetId = lastSelectedVodId ?: initialVodId ?: return@LaunchedEffect
            kotlinx.coroutines.delay(60)
            runCatching { posterRequesters[targetId]?.requestFocus() }
        }
    }

    val filtered = remember(items, selectedCategory, sortBy) {
        val base = when (selectedCategory) {
            "All" -> items
            "Watchlist" -> items.filter { it.isFavorite }
            else -> items.filter { it.category == selectedCategory }
        }
        when (sortBy) {
            "Year" -> base.sortedByDescending { it.year }
            "Title" -> base.sortedBy { it.title }
            else -> base.sortedByDescending { it.rating }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("${filtered.size} titles available", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Rating", "Year", "Title").forEach { option ->
                    val selected = sortBy == option
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = {
                                    sortBy = option
                                    onSortChanged(option)
                                },
                            )
                            .background(if (selected) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            option,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ElectricCyan else TextSecondary,
                        )
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                val selected = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusable(
                            shape = RoundedCornerShape(24.dp),
                            selected = selected,
                            onClick = {
                                selectedCategory = cat
                                onCategoryChanged(cat)
                            },
                        )
                        .background(if (selected) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        cat,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ElectricCyan else TextSecondary,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.id }) { item ->
                VodPosterCard(
                    item = item,
                    focusRequester = posterRequesters.getOrPut(item.id) { FocusRequester() },
                    onFocused = { lastSelectedVodId = item.id },
                    onClick = {
                        lastSelectedVodId = item.id
                        onCommandSelected("vod_${item.id}")
                        detailItem = item
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    val openItem = detailItem
    if (openItem != null) {
        val currentLiveCopy = items.firstOrNull { it.id == openItem.id } ?: openItem
        VodDetailDialog(
            item = currentLiveCopy,
            observeEpisodes = observeEpisodes,
            onDismiss = {
                detailItem = null
                onClearInitialSelection()
            },
            onPlayMovie = {
                detailItem = null
                onClearInitialSelection()
                onPlayMovie(currentLiveCopy)
            },
            onPlayEpisode = { ep ->
                detailItem = null
                onClearInitialSelection()
                onPlayEpisode(currentLiveCopy, ep)
            },
            onToggleFavorite = { onToggleFavorite(currentLiveCopy) },
        )
    }
}

@Composable
private fun VodDetailDialog(
    item: VodItemEntity,
    observeEpisodes: (Long) -> Flow<List<SeriesEpisodeEntity>>,
    onDismiss: () -> Unit,
    onPlayMovie: () -> Unit,
    onPlayEpisode: (SeriesEpisodeEntity) -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val episodes by if (item.type == "SERIES") {
        observeEpisodes(item.id).collectAsState(initial = emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }
    val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted() }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianSurface)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp)),
        ) {
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                    ) {
                        VodArtworkImage(
                            posterUrl = item.backdropUrl.ifBlank { item.posterUrl },
                            artworkKey = item.artworkKey,
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x4407090F), ObsidianSurface)
                                    )
                                )
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .background(Color(0x9907090F), RoundedCornerShape(24.dp)),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextPrimary)
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ResolutionBadge(item.resolutionBadge)
                                Text(
                                    text = "${item.category} • ${item.year} • ${item.durationMinutes} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = LuminousAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = String.format("%.1f", item.rating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LuminousAmber,
                                )
                            }
                            Text(item.title, style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(item.synopsis, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        if (item.director.isNotBlank() || item.cast.isNotBlank()) {
                            Text(
                                text = "Director: ${item.director}   •   Cast: ${item.cast}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    if (item.type == "SERIES" && episodes.isNotEmpty()) {
                                        onPlayEpisode(episodes.first())
                                    } else {
                                        onPlayMovie()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (item.type == "SERIES") "Play Episode 1" else "Play Movie")
                            }
                            OutlinedButton(
                                onClick = onToggleFavorite,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(
                                    if (item.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Watchlist",
                                    tint = if (item.isFavorite) LuminousAmber else TextPrimary,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (item.isFavorite) "In Watchlist" else "Watchlist",
                                    color = if (item.isFavorite) LuminousAmber else TextPrimary,
                                )
                            }
                        }
                    }
                }

                if (item.type == "SERIES" && episodes.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(seasons) { s ->
                                val active = s == selectedSeason
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .tvFocusable(
                                            shape = RoundedCornerShape(10.dp),
                                            selected = active,
                                            onClick = { selectedSeason = s },
                                        )
                                        .background(if (active) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "Season $s",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) ElectricCyan else TextSecondary,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    items(episodes.filter { it.seasonNumber == selectedSeason }, key = { it.id }) { ep ->
                        val prog = if (ep.durationMs > 0L) (ep.watchedPositionMs.toFloat() / ep.durationMs).coerceIn(0f, 1f) else 0f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = { onPlayEpisode(ep) },
                                )
                                .background(ObsidianCard, RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElectricCyanGlow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "E${ep.episodeNumber}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ep.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    ep.synopsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (prog > 0f) BroadcastProgressBar(progress = prog)
                            }
                            Text("${ep.durationMinutes}m", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
