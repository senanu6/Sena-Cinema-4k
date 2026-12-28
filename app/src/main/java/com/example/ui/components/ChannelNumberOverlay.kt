package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ChannelEntity
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Cable-box style floating OSD banner shown in the top-right corner when the user
 * presses numeric keys (0–9) on a TV remote or keyboard.
 */
@Composable
fun ChannelNumberOsd(
    digits: String,
    exactMatch: ChannelEntity?,
    prefixMatch: ChannelEntity?,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = digits.isNotEmpty(),
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.95f),
        modifier = modifier,
    ) {
        val displayChannel = exactMatch ?: prefixMatch
        Column(
            modifier = Modifier
                .width(268.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xE80A0F1A))
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("channel_number_osd"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CHANNEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
                Text(
                    text = if (exactMatch != null) "OK to tune" else "Auto-tuning…",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val padded = digits.padEnd(6, '_')
                Text(
                    text = padded.toCharArray().joinToString(" "),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = if (exactMatch != null) TextPrimary else ElectricCyan,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                )
            }

            if (displayChannel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    ChannelLogoAvatar(
                        name = displayChannel.name,
                        logoUrl = displayChannel.logoUrl,
                        accentHex = displayChannel.accentHex,
                        size = 32.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayChannel.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (exactMatch != null) {
                                "CH ${displayChannel.number} • Ready"
                            } else {
                                "Match: CH ${displayChannel.number}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (exactMatch != null) SignalEmerald else TextSecondary,
                            maxLines = 1,
                        )
                    }
                    ResolutionBadge(displayChannel.resolutionBadge)
                }
            } else {
                Text(
                    text = "No channel numbered $digits",
                    style = MaterialTheme.typography.bodySmall,
                    color = LiveCrimson,
                )
            }

            BroadcastProgressBar(progress = progress)
        }
    }
}

/**
 * Interactive on-screen numeric keypad for selecting channels by number using either
 * touch or TV D-pad navigation.
 */
@Composable
fun ChannelNumberPadDialog(
    digits: String,
    channels: List<ChannelEntity>,
    exactMatch: ChannelEntity?,
    prefixMatch: ChannelEntity?,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onQuickSelectChannel: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val previewChannel = exactMatch ?: prefixMatch

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianSurface)
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(18.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val digit = when (event.key) {
                        Key.Zero, Key.NumPad0 -> "0"
                        Key.One, Key.NumPad1 -> "1"
                        Key.Two, Key.NumPad2 -> "2"
                        Key.Three, Key.NumPad3 -> "3"
                        Key.Four, Key.NumPad4 -> "4"
                        Key.Five, Key.NumPad5 -> "5"
                        Key.Six, Key.NumPad6 -> "6"
                        Key.Seven, Key.NumPad7 -> "7"
                        Key.Eight, Key.NumPad8 -> "8"
                        Key.Nine, Key.NumPad9 -> "9"
                        else -> null
                    }
                    when {
                        digit != null -> {
                            onDigit(digit)
                            true
                        }
                        event.key == Key.Backspace || event.key == Key.Delete -> {
                            onBackspace()
                            true
                        }
                        event.key == Key.Escape -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                }
                .testTag("channel_keypad_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dialpad,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Enter Channel Number",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("keypad_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close keypad",
                        tint = TextSecondary,
                    )
                }
            }

            // Readout Display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianCard)
                    .border(
                        1.dp,
                        if (exactMatch != null) SignalEmerald.copy(alpha = 0.65f) else ObsidianBorder,
                        RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (digits.isEmpty()) "— — — — — —" else digits.toCharArray().joinToString(" "),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = if (digits.isEmpty()) TextSecondary.copy(alpha = 0.45f) else ElectricCyan,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (digits.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("keypad_clear")
                                .tvFocusable(
                                    shape = RoundedCornerShape(8.dp),
                                    idleBorderColor = Color.Transparent,
                                    onClick = onClear,
                                )
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Text(
                    text = when {
                        digits.isEmpty() -> "Up to 6 digits via keypad or remote 0–9"
                        exactMatch != null -> "CH ${exactMatch.number} • ${exactMatch.name}"
                        previewChannel != null -> "Nearest: CH ${previewChannel.number} • ${previewChannel.name}"
                        else -> "No channel matches \"$digits\""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        digits.isEmpty() -> TextSecondary
                        exactMatch != null -> SignalEmerald
                        previewChannel != null -> ElectricCyan
                        else -> LiveCrimson
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Quick channel number chips
            if (channels.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(channels.take(10), key = { it.id }) { ch ->
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = exactMatch?.id == ch.id,
                                    onClick = { onQuickSelectChannel(ch) },
                                )
                                .background(
                                    if (exactMatch?.id == ch.id) ElectricCyanGlow else ObsidianCard,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch.number.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (exactMatch?.id == ch.id) ElectricCyan else TextPrimary,
                            )
                        }
                    }
                }
            }

            // Numeric Grid 1-9
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { digit ->
                            KeypadDigitButton(
                                label = digit,
                                tag = "keypad_digit_$digit",
                                onClick = { onDigit(digit) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Bottom row: Backspace, 0, Tune/GO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("keypad_backspace")
                            .tvFocusable(
                                shape = RoundedCornerShape(12.dp),
                                onClick = onBackspace,
                            )
                            .background(ObsidianCard, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    KeypadDigitButton(
                        label = "0",
                        tag = "keypad_digit_0",
                        onClick = { onDigit("0") },
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("keypad_go")
                            .tvFocusable(
                                shape = RoundedCornerShape(12.dp),
                                focusColor = SignalEmerald,
                                idleBorderColor = if (previewChannel != null) ElectricCyan else ObsidianBorder,
                                onClick = onSubmit,
                            )
                            .background(
                                if (previewChannel != null) ElectricCyan else ObsidianCard,
                                RoundedCornerShape(12.dp),
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Tune to channel",
                            tint = if (previewChannel != null) TextOnCyan else TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "GO",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (previewChannel != null) TextOnCyan else TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(54.dp)
            .testTag(tag)
            .tvFocusable(
                shape = RoundedCornerShape(12.dp),
                onClick = onClick,
            )
            .background(ObsidianCard, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            color = TextPrimary,
        )
    }
}
