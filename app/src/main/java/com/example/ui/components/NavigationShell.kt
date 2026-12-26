package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class SenaDestination(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val showOnCompactBar: Boolean = true,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home, true),
    LIVE("live", "Live TV", Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, true),
    GUIDE("guide", "Guide", Icons.Rounded.ViewList, Icons.Outlined.ViewList, true),
    MULTIVIEW("multiview", "Multi-View", Icons.Rounded.GridView, Icons.Outlined.GridView, false),
    MOVIES("movies", "Movies", Icons.Rounded.Movie, Icons.Outlined.Movie, true),
    SERIES("series", "Series", Icons.Rounded.Tv, Icons.Outlined.Tv, false),
    SEARCH("search", "Search", Icons.Rounded.Search, Icons.Outlined.Search, false),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, true),
}

@Composable
fun SenaSideNavRail(
    current: SenaDestination,
    activePlaylistName: String,
    onSelect: (SenaDestination) -> Unit,
    itemFocusRequesters: Map<SenaDestination, FocusRequester> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(200.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B0F19), ObsidianSurface, Color(0xFF080B12))
                )
            )
            .border(
                width = 1.dp,
                color = ObsidianBorderSubtle,
                shape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp),
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.img_launcher_fg_1798219814414),
                contentDescription = "SenaStream3 emblem",
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(9.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "SenaStream3",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SignalEmerald)
                    )
                    Text(
                        text = activePlaylistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        SenaDestination.entries.forEach { dest ->
            val selected = current == dest
            var isFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("nav_${dest.route}")
                    .onFocusChanged { isFocused = it.hasFocus }
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        selected = selected,
                        focusScale = 1.02f,
                        idleBorderColor = Color.Transparent,
                        focusRequester = itemFocusRequesters[dest],
                        onClick = { onSelect(dest) },
                    )
                    .background(
                        when {
                            isFocused -> ElectricCyanGlow
                            selected -> Color(0xFF151C2B)
                            else -> Color.Transparent
                        },
                        RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                    contentDescription = dest.label,
                    tint = if (selected) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF121826))
                .border(1.dp, ObsidianBorderSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = "D-Pad • Touch Ready\nMedia3 Engine",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun SenaCompactBottomBar(
    current: SenaDestination,
    onSelect: (SenaDestination) -> Unit,
    itemFocusRequesters: Map<SenaDestination, FocusRequester> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xEE0B0F19))
            .border(width = 1.dp, color = ObsidianBorderSubtle)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SenaDestination.entries.filter { it.showOnCompactBar }.forEach { dest ->
            val selected = current == dest
            var isFocused by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("bottom_nav_${dest.route}")
                    .onFocusChanged { isFocused = it.hasFocus }
                    .tvFocusable(
                        shape = RoundedCornerShape(12.dp),
                        selected = selected,
                        focusScale = 1.0f,
                        idleBorderColor = Color.Transparent,
                        focusRequester = itemFocusRequesters[dest],
                        onClick = { onSelect(dest) },
                    )
                    .background(
                        when {
                            isFocused -> ElectricCyanGlow
                            selected -> Color(0xFF151C2B)
                            else -> Color.Transparent
                        },
                        RoundedCornerShape(12.dp),
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                    contentDescription = dest.label,
                    tint = if (selected) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) ElectricCyan else TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
