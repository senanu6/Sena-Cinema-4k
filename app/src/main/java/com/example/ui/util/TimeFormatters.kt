package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatEpochTime(epochMs: Long, use24Hour: Boolean): String {
    if (epochMs <= 0L) return "—"
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMs))
}

fun formatRelativeSync(epochMs: Long): String {
    if (epochMs <= 0L) return "Never synced"
    val diffMins = ((System.currentTimeMillis() - epochMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMins < 1 -> "Just now"
        diffMins < 60 -> "${diffMins}m ago"
        diffMins < 1440 -> "${diffMins / 60}h ago"
        else -> "${diffMins / 1440}d ago"
    }
}

fun formatDurationMs(durationMs: Long): String {
    val totalSecs = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSecs / 3600L
    val mins = (totalSecs % 3600L) / 60L
    val secs = totalSecs % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
