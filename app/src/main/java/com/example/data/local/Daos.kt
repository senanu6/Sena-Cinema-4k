package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PlaylistEntity?

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity): Long

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
    suspend fun setActive(activeId: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY number ASC, id ASC")
    fun observeByPlaylist(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND isFavorite = 1 ORDER BY number ASC")
    fun observeFavorites(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT 20")
    fun observeRecent(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ChannelEntity?

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND (name LIKE '%' || :query || '%' OR groupTitle LIKE '%' || :query || '%') ORDER BY number ASC LIMIT 60")
    fun search(playlistId: Long, query: String): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("UPDATE channels SET isFavorite = :favorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, favorite: Boolean)

    @Query("UPDATE channels SET isLocked = :locked WHERE id = :channelId")
    suspend fun setLocked(channelId: Long, locked: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :timestamp WHERE id = :channelId")
    suspend fun markWatched(channelId: Long, timestamp: Long)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)
}

@Dao
interface EpgDao {
    @Query("SELECT * FROM epg_programs WHERE endEpochMs > :fromMs AND startEpochMs < :toMs ORDER BY startEpochMs ASC")
    fun observeWindow(fromMs: Long, toMs: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE epgChannelId = :epgChannelId AND endEpochMs > :nowMs ORDER BY startEpochMs ASC LIMIT 4")
    fun observeUpcomingForChannel(epgChannelId: String, nowMs: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY startEpochMs ASC LIMIT 50")
    fun search(query: String): Flow<List<EpgProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE epgChannelId IN (:channelIds)")
    suspend fun deleteForChannels(channelIds: List<String>)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAll()
}

@Dao
interface VodDao {
    @Query("SELECT * FROM vod_items WHERE playlistId = :playlistId AND type = :type ORDER BY rating DESC, id ASC")
    fun observeByType(playlistId: Long, type: String): Flow<List<VodItemEntity>>

    @Query("SELECT * FROM vod_items WHERE playlistId = :playlistId AND isFavorite = 1 ORDER BY id DESC")
    fun observeFavorites(playlistId: Long): Flow<List<VodItemEntity>>

    @Query("SELECT * FROM vod_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VodItemEntity?

    @Query("SELECT * FROM vod_items WHERE playlistId = :playlistId AND (title LIKE '%' || :query || '%' OR synopsis LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') LIMIT 50")
    fun search(playlistId: Long, query: String): Flow<List<VodItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VodItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VodItemEntity>)

    @Query("UPDATE vod_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM vod_items WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)

    @Query("SELECT * FROM series_episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodes(seriesId: Long): Flow<List<SeriesEpisodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<SeriesEpisodeEntity>)

    @Query("UPDATE series_episodes SET watchedPositionMs = :posMs, durationMs = :durMs WHERE id = :episodeId")
    suspend fun updateEpisodeProgress(episodeId: Long, posMs: Long, durMs: Long)

    @Query("DELETE FROM series_episodes WHERE seriesId IN (SELECT id FROM vod_items WHERE playlistId = :playlistId)")
    suspend fun deleteEpisodesByPlaylist(playlistId: Long)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY lastWatchedAt DESC LIMIT 20")
    fun observeAll(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE contentKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY startEpochMs ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE programId = :programId")
    suspend fun delete(programId: Long)
}
