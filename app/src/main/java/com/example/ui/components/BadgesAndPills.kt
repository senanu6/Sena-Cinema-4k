package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextOnAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(LiveCrimson.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .border(1.dp, LiveCrimson.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(LiveCrimson)
        )
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
        )
    }
}

@Composable
fun ResolutionBadge(badge: String, modifier: Modifier = Modifier) {
    val (bg, fg, border) = when (badge.uppercase()) {
        "4K", "UHD" -> Triple(LuminousAmber, TextOnAmber, LuminousAmber)
        "FHD", "HEVC" -> Triple(ElectricCyan.copy(alpha = 0.16f), ElectricCyan, ElectricCyan.copy(alpha = 0.6f))
        else -> Triple(Color(0xFF1F2A3E), TextSecondary, ObsidianBorder)
    }
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(5.dp))
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = badge.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}

@Composable
fun CatchupBadge(days: Int = 7, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(SignalEmerald.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
            .border(1.dp, SignalEmerald.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Replay,
            contentDescription = "Catch-up available",
            tint = SignalEmerald,
            modifier = Modifier.size(11.dp),
        )
        if (days > 0) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = "${days}D",
                style = MaterialTheme.typography.labelSmall,
                color = SignalEmerald,
            )
        }
    }
}

@Composable
fun LockedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(LuminousAmber.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
            .border(1.dp, LuminousAmber.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Parental lock",
            tint = LuminousAmber,
            modifier = Modifier.size(11.dp),
        )
    }
}

@Composable
fun BroadcastProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color(0xFF1F2B40),
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ElectricCyan, SignalEmerald)
                    )
                ),
        )
    }
}
