package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object PlaylistType {
    const val DEMO = "DEMO"
    const val M3U_URL = "M3U_URL"
    const val M3U_FILE = "M3U_FILE"
    const val XTREAM = "XTREAM"
}

object BufferProfile {
    const val LOW_LATENCY = "LOW_LATENCY"
    const val BALANCED = "BALANCED"
    const val STABLE = "STABLE"
}

object AspectMode {
    const val FIT = "FIT"
    const val FILL = "FILL"
    const val ZOOM = "ZOOM"
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val url: String = "",
    val username: String = "",
    val encryptedPassword: String = "",
    val epgUrl: String = "",
    val userAgent: String = "SenaStream3/3.0 (Android TV)",
    val isActive: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val channelCount: Int = 0,
    val vodCount: Int = 0,
    val serverStatus: String = "Ready",
)

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["epgChannelId"]),
        Index(value = ["groupTitle"]),
    ],
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val number: Int,
    val name: String,
    val groupTitle: String,
    val logoUrl: String = "",
    val streamUrl: String,
    val epgChannelId: String = "",
    val resolutionBadge: String = "HD",
    val hasCatchup: Boolean = false,
    val catchupDays: Int = 0,
    val isFavorite: Boolean = false,
    val isAdult: Boolean = false,
    val isLocked: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val accentHex: String = "#00D4FF",
)

@Entity(
    tableName = "epg_programs",
    indices = [
        Index(value = ["epgChannelId", "startEpochMs"]),
        Index(value = ["endEpochMs"]),
    ],
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epgChannelId: String,
    val title: String,
    val description: String = "",
    val category: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isLiveEvent: Boolean = false,
)

@Entity(
    tableName = "vod_items",
    indices = [
        Index(value = ["playlistId", "type"]),
        Index(value = ["category"]),
    ],
)
data class VodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val externalId: String = "",
    val title: String,
    val type: String, // "MOVIE" or "SERIES"
    val streamUrl: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val category: String = "Featured",
    val year: Int = 2024,
    val rating: Float = 8.0f,
    val durationMinutes: Int = 90,
    val synopsis: String = "",
    val director: String = "",
    val cast: String = "",
    val resolutionBadge: String = "4K",
    val isFavorite: Boolean = false,
    val artworkKey: String = "cinema", // local fallback key: "hero", "cinema", "nature"
)

@Entity(
    tableName = "series_episodes",
    indices = [Index(value = ["seriesId", "seasonNumber", "episodeNumber"])],
)
data class SeriesEpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seriesId: Long,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val streamUrl: String,
    val durationMinutes: Int = 42,
    val synopsis: String = "",
    val watchedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val contentKey: String, // e.g., "vod_12", "ch_3", "ep_5"
    val contentId: Long,
    val contentType: String, // "LIVE", "MOVIE", "EPISODE"
    val title: String,
    val subtitle: String = "",
    val imageUrl: String = "",
    val artworkKey: String = "hero",
    val streamUrl: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastWatchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val programId: Long,
    val channelId: Long,
    val channelName: String,
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
)
