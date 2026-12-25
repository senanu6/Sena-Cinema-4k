package com.example.data.remote

import com.example.data.local.ChannelEntity
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * High-performance streaming M3U/M3U8 playlist parser supporting:
 * - #EXTINF metadata (tvg-id, tvg-name, tvg-logo, tvg-chno, group-title, catchup, catchup-days)
 * - Automatic resolution badge inference (4K, FHD, HD, SD)
 * - Adult category tagging for parental control locks
 * - Safe skipping of malformed lines and unsupported schemes
 */
object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val accentPalette = listOf(
        "#00D4FF", "#10B981", "#F5B041", "#8B5CF6", "#EF4444", "#3B82F6", "#EC4899"
    )

    fun parse(inputStream: InputStream, playlistId: Long): List<ChannelEntity> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        return parse(reader, playlistId)
    }

    fun parse(content: String, playlistId: Long): List<ChannelEntity> {
        return parse(BufferedReader(content.reader()), playlistId)
    }

    private fun parse(reader: BufferedReader, playlistId: Long): List<ChannelEntity> {
        val channels = mutableListOf<ChannelEntity>()
        var currentTitle = ""
        var currentGroup = "General"
        var currentLogo = ""
        var currentEpgId = ""
        var currentNumber = 0
        var hasCatchup = false
        var catchupDays = 0
        var hasPendingExtInf = false

        reader.useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue

                when {
                    line.startsWith("#EXTINF:", ignoreCase = true) -> {
                        val attrs = mutableMapOf<String, String>()
                        attrRegex.findAll(line).forEach { match ->
                            attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                        }
                        val commaIdx = line.lastIndexOf(',')
                        val displayName = if (commaIdx >= 0 && commaIdx < line.length - 1) {
                            line.substring(commaIdx + 1).trim()
                        } else {
                            ""
                        }
                        currentTitle = displayName.ifEmpty { attrs["tvg-name"].orEmpty() }
                        currentGroup = attrs["group-title"].orEmpty().ifEmpty { "General" }
                        currentLogo = attrs["tvg-logo"].orEmpty()
                        currentEpgId = attrs["tvg-id"].orEmpty().ifEmpty {
                            currentTitle.lowercase().replace(Regex("[^a-z0-9]"), "")
                        }
                        currentNumber = attrs["tvg-chno"]?.toIntOrNull() ?: 0
                        val catchupVal = attrs["catchup"].orEmpty()
                        catchupDays = attrs["catchup-days"]?.toIntOrNull() ?: 0
                        hasCatchup = catchupVal.isNotEmpty() || catchupDays > 0
                        hasPendingExtInf = true
                    }

                    line.startsWith("#") -> {
                        // Skip comments / #EXTVLCOPT / #KODIPROP gracefully
                        continue
                    }

                    else -> {
                        if (!hasPendingExtInf) continue
                        val isValidScheme = line.startsWith("http://", ignoreCase = true) ||
                            line.startsWith("https://", ignoreCase = true) ||
                            line.startsWith("rtmp://", ignoreCase = true) ||
                            line.startsWith("rtsp://", ignoreCase = true)
                        if (isValidScheme && currentTitle.isNotEmpty()) {
                            val assignedNumber = if (currentNumber > 0) currentNumber else channels.size + 1
                            val badge = inferResolutionBadge(currentTitle)
                            val isAdult = currentGroup.contains("adult", ignoreCase = true) ||
                                currentGroup.contains("xxx", ignoreCase = true) ||
                                currentGroup.contains("18+", ignoreCase = true)
                            channels.add(
                                ChannelEntity(
                                    playlistId = playlistId,
                                    number = assignedNumber,
                                    name = currentTitle,
                                    groupTitle = currentGroup,
                                    logoUrl = currentLogo,
                                    streamUrl = line,
                                    epgChannelId = currentEpgId,
                                    resolutionBadge = badge,
                                    hasCatchup = hasCatchup,
                                    catchupDays = catchupDays,
                                    isAdult = isAdult,
                                    accentHex = accentPalette[channels.size % accentPalette.size],
                                )
                            )
                        }
                        hasPendingExtInf = false
                        currentTitle = ""
                    }
                }
            }
        }
        return channels
    }

    private fun inferResolutionBadge(name: String): String {
        val upper = name.uppercase()
        return when {
            "4K" in upper || "UHD" in upper || "2160" in upper -> "4K"
            "FHD" in upper || "1080" in upper -> "FHD"
            "HEVC" in upper -> "HEVC"
            "HD" in upper || "720" in upper -> "HD"
            "SD" in upper -> "SD"
            else -> "HD"
        }
    }
}
