package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.local.CredentialCipher
import com.example.data.local.EpgDao
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistType
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.SeriesEpisodeEntity
import com.example.data.local.VodDao
import com.example.data.local.VodItemEntity
import com.example.data.local.WatchHistoryDao
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.M3uParser
import com.example.data.remote.PublicDemoCatalog
import com.example.data.remote.XmltvParser
import com.example.data.remote.XtreamApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class IptvRepository(
    private val context: Context,
    private val playlistDao: PlaylistDao,
    private val channelDao: ChannelDao,
    private val epgDao: EpgDao,
    private val vodDao: VodDao,
    private val watchHistoryDao: WatchHistoryDao,
    private val reminderDao: ReminderDao,
    private val okHttpClient: OkHttpClient,
    private val xtreamClient: XtreamApiClient,
) {
    val playlists: Flow<List<PlaylistEntity>> = playlistDao.observeAll()
    val activePlaylist: Flow<PlaylistEntity?> = playlistDao.observeActive()
    val watchHistory: Flow<List<WatchHistoryEntity>> = watchHistoryDao.observeAll()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAll()

    fun observeChannels(playlistId: Long): Flow<List<ChannelEntity>> =
        channelDao.observeByPlaylist(playlistId)

    fun observeVod(playlistId: Long, type: String): Flow<List<VodItemEntity>> =
        vodDao.observeByType(playlistId, type)

    fun observeEpisodes(seriesId: Long): Flow<List<SeriesEpisodeEntity>> =
        vodDao.observeEpisodes(seriesId)

    fun observeEpgWindow(fromMs: Long, toMs: Long): Flow<List<EpgProgramEntity>> =
        epgDao.observeWindow(fromMs, toMs)

    fun searchChannels(playlistId: Long, query: String): Flow<List<ChannelEntity>> =
        channelDao.search(playlistId, query)

    fun searchVod(playlistId: Long, query: String): Flow<List<VodItemEntity>> =
        vodDao.search(playlistId, query)

    fun searchEpg(query: String): Flow<List<EpgProgramEntity>> =
        epgDao.search(query)

    suspend fun ensureDemoSeeded() = withContext(Dispatchers.IO) {
        if (playlistDao.count() == 0) {
            seedPublicDemoPlaylist()
        }
    }

    suspend fun seedPublicDemoPlaylist(): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val playlistId = playlistDao.insert(
            PlaylistEntity(
                name = PublicDemoCatalog.PLAYLIST_NAME,
                type = PlaylistType.DEMO,
                isActive = true,
                lastSyncedAt = now,
                serverStatus = "Online • Public Open Streams",
            )
        )
        val channels = PublicDemoCatalog.buildChannels(playlistId)
        channelDao.insertAll(channels)

        val epgPrograms = PublicDemoCatalog.buildEpgPrograms(now)
        epgDao.insertAll(epgPrograms)

        val vodTemplate = PublicDemoCatalog.buildVodItems(playlistId)
        val insertedVod = vodTemplate.map { item ->
            val newId = vodDao.insert(item)
            item.copy(id = newId)
        }
        val episodes = PublicDemoCatalog.buildEpisodesForSeries(insertedVod)
        vodDao.insertEpisodes(episodes)

        // Seed one continue watching card so Home looks rich on first launch
        insertedVod.firstOrNull { it.externalId == "tos_4k" }?.let { tos ->
            watchHistoryDao.upsert(
                WatchHistoryEntity(
                    contentKey = "vod_${tos.id}",
                    contentId = tos.id,
                    contentType = "MOVIE",
                    title = tos.title,
                    subtitle = "Sci-Fi • 4K HDR",
                    artworkKey = tos.artworkKey,
                    streamUrl = tos.streamUrl,
                    positionMs = 210_000L,
                    durationMs = 720_000L,
                    lastWatchedAt = now - 300_000L,
                )
            )
        }
        insertedVod.firstOrNull { it.externalId == "series_orbital" }?.let { orb ->
            watchHistoryDao.upsert(
                WatchHistoryEntity(
                    contentKey = "vod_${orb.id}",
                    contentId = orb.id,
                    contentType = "MOVIE",
                    title = orb.title,
                    subtitle = "S1 E1 • First Light Over the Limb",
                    artworkKey = orb.artworkKey,
                    streamUrl = orb.streamUrl,
                    positionMs = 1_100_000L,
                    durationMs = 2_640_000L,
                    lastWatchedAt = now - 600_000L,
                )
            )
        }

        playlistDao.update(
            PlaylistEntity(
                id = playlistId,
                name = PublicDemoCatalog.PLAYLIST_NAME,
                type = PlaylistType.DEMO,
                isActive = true,
                lastSyncedAt = now,
                channelCount = channels.size,
                vodCount = insertedVod.size,
                serverStatus = "Online • ${channels.size} Live, ${insertedVod.size} VOD",
            )
        )
        playlistDao.setActive(playlistId)
        playlistId
    }

    suspend fun addM3uUrlPlaylist(
        name: String,
        url: String,
        epgUrl: String,
        userAgent: String,
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = url.trim()
            require(cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
                "Playlist URL must start with http:// or https://"
            }
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", userAgent.ifBlank { "SenaStream3/3.0" })
                .build()

            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = name.trim().ifEmpty { "M3U Playlist" },
                    type = PlaylistType.M3U_URL,
                    url = cleanUrl,
                    epgUrl = epgUrl.trim(),
                    userAgent = userAgent.ifBlank { "SenaStream3/3.0" },
                    isActive = false,
                    serverStatus = "Syncing…",
                )
            )
            val parsedChannels = okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code} fetching playlist")
                val body = response.body ?: error("Empty playlist response")
                M3uParser.parse(body.byteStream(), playlistId)
            }
            if (parsedChannels.isEmpty()) {
                playlistDao.deleteById(playlistId)
                error("No valid stream entries found in playlist")
            }
            channelDao.insertAll(parsedChannels)
            val updated = PlaylistEntity(
                id = playlistId,
                name = name.trim().ifEmpty { "M3U Playlist" },
                type = PlaylistType.M3U_URL,
                url = cleanUrl,
                epgUrl = epgUrl.trim(),
                userAgent = userAgent.ifBlank { "SenaStream3/3.0" },
                isActive = true,
                lastSyncedAt = System.currentTimeMillis(),
                channelCount = parsedChannels.size,
                serverStatus = "Synced • ${parsedChannels.size} channels",
            )
            playlistDao.update(updated)
            playlistDao.setActive(playlistId)

            if (epgUrl.isNotBlank()) {
                syncEpgFromUrl(epgUrl.trim(), userAgent)
            }
            updated
        }
    }

    suspend fun importLocalM3uFile(uri: Uri, name: String): Result<PlaylistEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to read selected file")
                val playlistId = playlistDao.insert(
                    PlaylistEntity(
                        name = name.trim().ifEmpty { "Imported M3U" },
                        type = PlaylistType.M3U_FILE,
                        url = uri.toString(),
                        isActive = false,
                        serverStatus = "Importing…",
                    )
                )
                val parsed = inputStream.use { M3uParser.parse(it, playlistId) }
                if (parsed.isEmpty()) {
                    playlistDao.deleteById(playlistId)
                    error("No playable channels found in this M3U file")
                }
                channelDao.insertAll(parsed)
                val updated = PlaylistEntity(
                    id = playlistId,
                    name = name.trim().ifEmpty { "Imported M3U" },
                    type = PlaylistType.M3U_FILE,
                    url = uri.toString(),
                    isActive = true,
                    lastSyncedAt = System.currentTimeMillis(),
                    channelCount = parsed.size,
                    serverStatus = "Local File • ${parsed.size} channels",
                )
                playlistDao.update(updated)
                playlistDao.setActive(playlistId)
                updated
            }
        }

    suspend fun addXtreamPlaylist(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        userAgent: String,
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = CredentialCipher.encrypt(password)
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = name.trim().ifEmpty { "Xtream Account" },
                    type = PlaylistType.XTREAM,
                    url = serverUrl.trim(),
                    username = username.trim(),
                    encryptedPassword = encrypted,
                    userAgent = userAgent.ifBlank { "SenaStream3/3.0" },
                    isActive = false,
                    serverStatus = "Connecting…",
                )
            )
            val result = xtreamClient.fetchFullCatalog(
                playlistId = playlistId,
                rawServerUrl = serverUrl,
                username = username.trim(),
                password = password,
                userAgent = userAgent,
            ).getOrElse { ex ->
                playlistDao.deleteById(playlistId)
                throw ex
            }
            channelDao.insertAll(result.channels)
            vodDao.insertAll(result.vodItems)
            val updated = PlaylistEntity(
                id = playlistId,
                name = name.trim().ifEmpty { "Xtream Account" },
                type = PlaylistType.XTREAM,
                url = serverUrl.trim(),
                username = username.trim(),
                encryptedPassword = encrypted,
                epgUrl = result.xmltvUrl,
                userAgent = userAgent.ifBlank { "SenaStream3/3.0" },
                isActive = true,
                lastSyncedAt = System.currentTimeMillis(),
                channelCount = result.channels.size,
                vodCount = result.vodItems.size,
                serverStatus = "${result.accountInfo.status} • ${result.accountInfo.activeConnections}/${result.accountInfo.maxConnections} conn",
            )
            playlistDao.update(updated)
            playlistDao.setActive(playlistId)
            updated
        }
    }

    data class EpgImportResult(
        val programCount: Int,
        val channelCount: Int,
        val sourceName: String,
    )

    suspend fun syncEpgFromUrl(epgUrl: String, userAgent: String = "SenaStream3/3.0"): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(epgUrl.trim())
                    .header("User-Agent", userAgent.ifBlank { "SenaStream3/3.0" })
                    .build()
                val programs = okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code} fetching XMLTV guide")
                    val body = response.body ?: error("Empty XMLTV response")
                    XmltvParser.parse(body.byteStream())
                }
                if (programs.isEmpty()) error("No upcoming programs found in XMLTV source")
                replaceEpgProgramsForChannels(programs)
                programs.size
            }
        }

    suspend fun importLocalEpgXmlFile(uri: Uri): Result<EpgImportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceName = queryDisplayName(uri) ?: "EPG.xml"
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open selected EPG file")
                val programs = inputStream.use { XmltvParser.parse(it) }
                if (programs.isEmpty()) {
                    error("No current or upcoming programs found in $sourceName")
                }
                val channelCount = replaceEpgProgramsForChannels(programs)
                EpgImportResult(
                    programCount = programs.size,
                    channelCount = channelCount,
                    sourceName = sourceName,
                )
            }
        }

    private suspend fun replaceEpgProgramsForChannels(programs: List<EpgProgramEntity>): Int {
        val channelIds = programs.map { it.epgChannelId }.distinct()
        channelIds.chunked(500).forEach { chunk ->
            epgDao.deleteForChannels(chunk)
        }
        epgDao.insertAll(programs)
        return channelIds.size
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull()

    suspend fun refreshPlaylist(playlist: PlaylistEntity): Result<String> = withContext(Dispatchers.IO) {
        when (playlist.type) {
            PlaylistType.DEMO -> {
                val now = System.currentTimeMillis()
                epgDao.insertAll(PublicDemoCatalog.buildEpgPrograms(now))
                playlistDao.update(playlist.copy(lastSyncedAt = now))
                Result.success("Public demo guide refreshed")
            }

            PlaylistType.M3U_URL -> runCatching {
                val request = Request.Builder()
                    .url(playlist.url)
                    .header("User-Agent", playlist.userAgent)
                    .build()
                val channels = okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    val body = response.body ?: error("Empty response")
                    M3uParser.parse(body.byteStream(), playlist.id)
                }
                channelDao.deleteByPlaylist(playlist.id)
                channelDao.insertAll(channels)
                playlistDao.update(
                    playlist.copy(
                        lastSyncedAt = System.currentTimeMillis(),
                        channelCount = channels.size,
                        serverStatus = "Synced • ${channels.size} channels",
                    )
                )
                "Synced ${channels.size} channels"
            }

            PlaylistType.XTREAM -> runCatching {
                val password = CredentialCipher.decrypt(playlist.encryptedPassword)
                val res = xtreamClient.fetchFullCatalog(
                    playlist.id, playlist.url, playlist.username, password, playlist.userAgent
                ).getOrThrow()
                channelDao.deleteByPlaylist(playlist.id)
                vodDao.deleteByPlaylist(playlist.id)
                channelDao.insertAll(res.channels)
                vodDao.insertAll(res.vodItems)
                playlistDao.update(
                    playlist.copy(
                        lastSyncedAt = System.currentTimeMillis(),
                        channelCount = res.channels.size,
                        vodCount = res.vodItems.size,
                        epgUrl = res.xmltvUrl,
                        serverStatus = "${res.accountInfo.status} • ${res.accountInfo.activeConnections}/${res.accountInfo.maxConnections} conn",
                    )
                )
                "Synced ${res.channels.size} live, ${res.vodItems.size} VOD"
            }

            else -> Result.success("Local file playlist ready")
        }
    }

    suspend fun activatePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.setActive(playlistId)
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        channelDao.deleteByPlaylist(playlistId)
        vodDao.deleteEpisodesByPlaylist(playlistId)
        vodDao.deleteByPlaylist(playlistId)
        playlistDao.deleteById(playlistId)
    }

    suspend fun toggleChannelFavorite(channelId: Long, newState: Boolean) =
        channelDao.setFavorite(channelId, newState)

    suspend fun toggleChannelLock(channelId: Long, newState: Boolean) =
        channelDao.setLocked(channelId, newState)

    suspend fun markChannelWatched(channelId: Long) =
        channelDao.markWatched(channelId, System.currentTimeMillis())

    suspend fun toggleVodFavorite(vodId: Long, newState: Boolean) =
        vodDao.setFavorite(vodId, newState)

    suspend fun saveWatchHistory(entry: WatchHistoryEntity) = watchHistoryDao.upsert(entry)

    suspend fun updateEpisodeProgress(episodeId: Long, positionMs: Long, durationMs: Long) =
        vodDao.updateEpisodeProgress(episodeId, positionMs, durationMs)

    suspend fun toggleReminder(program: EpgProgramEntity, channel: ChannelEntity, add: Boolean) {
        if (add) {
            reminderDao.upsert(
                ReminderEntity(
                    programId = program.id,
                    channelId = channel.id,
                    channelName = channel.name,
                    title = program.title,
                    startEpochMs = program.startEpochMs,
                    endEpochMs = program.endEpochMs,
                )
            )
        } else {
            reminderDao.delete(program.id)
        }
    }
}
