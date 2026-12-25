package com.example.player

data class StreamDiagnostics(
    val width: Int = 0,
    val height: Int = 0,
    val frameRate: Float = 0f,
    val videoBitrateKbps: Int = 0,
    val videoCodec: String = "—",
    val audioCodec: String = "—",
    val audioChannels: Int = 0,
    val audioSampleRateHz: Int = 0,
    val bufferedMs: Long = 0L,
    val bufferedPercent: Int = 0,
    val droppedFrames: Int = 0,
    val protocolLabel: String = "HLS",
    val isEncryptedTransport: Boolean = true,
) {
    val resolutionText: String
        get() = if (width > 0 && height > 0) "${width}×${height}" else "Detecting…"

    val qualityBadge: String
        get() = when {
            height >= 2000 -> "4K"
            height >= 1000 -> "FHD"
            height >= 700 -> "HD"
            height > 0 -> "SD"
            else -> "AUTO"
        }

    val bitrateText: String
        get() = when {
            videoBitrateKbps >= 1000 -> String.format("%.1f Mbps", videoBitrateKbps / 1000f)
            videoBitrateKbps > 0 -> "$videoBitrateKbps kbps"
            else -> "Adaptive"
        }
}

data class SelectableTrack(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean,
    val trackType: Int,
)
