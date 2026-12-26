package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FocusZone
import com.example.data.local.LastSelectionState
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlaylistEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SeriesEpisodeEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.VodItemEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MultiViewLayout(val label: String, val slotCount: Int) {
    QUAD("2x2 Quad", 4),
    PIP_1_PLUS_2("1 + 2 Split", 3),
    DUAL("Dual Split", 2),
}

data class FullscreenMediaRequest(
    val streamUrl: String,
    val title: String,
    val subtitle: String,
    val isLive: Boolean,
    val channelId: Long? = null,
    val vodId: Long? = null,
    val episodeId: Long? = null,
    val artworkKey: String = "hero",
    val startPositionMs: Long = 0L,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SenaStreamViewModel(
    private val repository: IptvRepository,
    private val settingsPrefs: SettingsPreferences,
) : ViewModel() {

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlaylist: StateFlow<PlaylistEntity?> = repository.activePlaylist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val preferences: StateFlow<PlayerPreferences> = settingsPrefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    val lastSelection: StateFlow<LastSelectionState?> = settingsPrefs.lastSelectionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val channels: StateFlow<List<ChannelEntity>> = activePlaylist
        .flatMapLatest { pl ->
            if (pl != null) repository.observeChannels(pl.id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<VodItemEntity>> = activePlaylist
        .flatMapLatest { pl ->
            if (pl != null) repository.observeVod(pl.id, "MOVIE") else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val series: StateFlow<List<VodItemEntity>> = activePlaylist
        .flatMapLatest { pl ->
            if (pl != null) repository.observeVod(pl.id, "SERIES") else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val epgWindowStart = (System.currentTimeMillis() / (30 * 60_000L)) * (30 * 60_000L) - 3600_000L
    private val epgWindowEnd = epgWindowStart + 12 * 3600_000L

    val epgPrograms: StateFlow<List<EpgProgramEntity>> = repository
        .observeEpgWindow(epgWindowStart, epgWindowEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val epgByChannel: StateFlow<Map<String, List<EpgProgramEntity>>> = epgPrograms
        .combine(MutableStateFlow(Unit)) { list, _ ->
            list.groupBy { it.epgChannelId }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Live TV preview state
    private val _selectedChannelId = MutableStateFlow<Long?>(null)
    val selectedChannelId: StateFlow<Long?> = _selectedChannelId.asStateFlow()

    // Fullscreen overlay player
    private val _fullscreenRequest = MutableStateFlow<FullscreenMediaRequest?>(null)
    val fullscreenRequest: StateFlow<FullscreenMediaRequest?> = _fullscreenRequest.asStateFlow()

    // Multi-view state (channel IDs mapped to slot index 0..3)
    private val _multiViewLayout = MutableStateFlow(MultiViewLayout.QUAD)
    val multiViewLayout: StateFlow<MultiViewLayout> = _multiViewLayout.asStateFlow()

    private val _multiViewSlots = MutableStateFlow<List<Long?>>(listOf(null, null, null, null))
    val multiViewSlots: StateFlow<List<Long?>> = _multiViewSlots.asStateFlow()

    private val _activeAudioSlot = MutableStateFlow(0)
    val activeAudioSlot: StateFlow<Int> = _activeAudioSlot.asStateFlow()

    // Search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchChannels: StateFlow<List<ChannelEntity>> = combine(activePlaylist, _searchQuery) { pl, q ->
        pl to q.trim()
    }.flatMapLatest { (pl, q) ->
        if (pl != null && q.isNotEmpty()) repository.searchChannels(pl.id, q) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchVod: StateFlow<List<VodItemEntity>> = combine(activePlaylist, _searchQuery) { pl, q ->
        pl to q.trim()
    }.flatMapLatest { (pl, q) ->
        if (pl != null && q.isNotEmpty()) repository.searchVod(pl.id, q) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchEpg: StateFlow<List<EpgProgramEntity>> = _searchQuery
        .flatMapLatest { q ->
            val trimmed = q.trim()
            if (trimmed.isNotEmpty()) repository.searchEpg(trimmed) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Status toast/banner feedback
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Parental unlock session flag
    private val _parentalUnlocked = MutableStateFlow(false)
    val parentalUnlocked: StateFlow<Boolean> = _parentalUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDemoSeeded()
        }
        viewModelScope.launch {
            val saved = runCatching { settingsPrefs.lastSelectionFlow.first() }.getOrNull()
            if (saved?.lastChannelId != null && _selectedChannelId.value == null) {
                _selectedChannelId.value = saved.lastChannelId
            }
            channels.collect { list ->
                if (list.isNotEmpty()) {
                    if (_selectedChannelId.value == null || list.none { it.id == _selectedChannelId.value }) {
                        _selectedChannelId.value = list.first().id
                    }
                    val currentSlots = _multiViewSlots.value
                    if (currentSlots.all { it == null }) {
                        _multiViewSlots.value = List(4) { idx -> list.getOrNull(idx)?.id }
                    }
                }
            }
        }
    }

    fun observeEpisodes(seriesId: Long): Flow<List<SeriesEpisodeEntity>> =
        repository.observeEpisodes(seriesId)

    fun saveLastDestination(route: String, focusZone: String = FocusZone.NAV) {
        viewModelScope.launch { settingsPrefs.saveLastDestination(route, focusZone) }
    }

    fun saveLastFocusZone(focusZone: String) {
        viewModelScope.launch { settingsPrefs.saveLastFocusZone(focusZone) }
    }

    fun saveLastCommand(
        slot: String,
        commandKey: String,
        destinationRoute: String? = null,
        focusZone: String? = FocusZone.CONTENT,
    ) {
        viewModelScope.launch {
            settingsPrefs.saveLastCommand(slot, commandKey, destinationRoute, focusZone)
        }
    }

    fun selectChannel(channelId: Long) {
        _selectedChannelId.value = channelId
        viewModelScope.launch { settingsPrefs.saveLastChannelId(channelId) }
    }

    fun openChannelFullscreen(channel: ChannelEntity) {
        _selectedChannelId.value = channel.id
        viewModelScope.launch {
            repository.markChannelWatched(channel.id)
            settingsPrefs.saveLastChannelId(channel.id)
        }
        val nowProg = findCurrentProgram(channel.epgChannelId)
        _fullscreenRequest.value = FullscreenMediaRequest(
            streamUrl = channel.streamUrl,
            title = channel.name,
            subtitle = nowProg?.title ?: "Live • CH ${channel.number}",
            isLive = true,
            channelId = channel.id,
            artworkKey = "hero",
        )
    }

    fun zapChannel(delta: Int) {
        val currentReq = _fullscreenRequest.value ?: return
        if (!currentReq.isLive) return
        val list = channels.value
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == currentReq.channelId }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        openChannelFullscreen(list[nextIdx])
    }

    fun selectAdjacentChannel(delta: Int) {
        val list = channels.value
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _selectedChannelId.value }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        val nextId = list[nextIdx].id
        _selectedChannelId.value = nextId
        viewModelScope.launch { settingsPrefs.saveLastChannelId(nextId) }
    }

    fun findChannelByNumber(number: Int): ChannelEntity? =
        channels.value.firstOrNull { it.number == number }

    fun findChannelByPrefix(digits: String): ChannelEntity? {
        if (digits.isEmpty()) return null
        val exact = digits.toIntOrNull()?.let { findChannelByNumber(it) }
        if (exact != null) return exact
        return channels.value.firstOrNull { it.number.toString().startsWith(digits) }
    }

    /**
     * Tunes directly to a channel by entered digits.
     * Prefers an exact channel number match; optionally falls back to a unique/first prefix match.
     * Returns true if a channel was tuned.
     */
    fun tuneToChannelDigits(
        digits: String,
        openFullscreen: Boolean,
        allowPrefixFallback: Boolean = false,
    ): Boolean {
        val clean = digits.trim()
        val parsed = clean.toIntOrNull()
        if (clean.isEmpty() || parsed == null) return false

        val matched = findChannelByNumber(parsed)
            ?: if (allowPrefixFallback) findChannelByPrefix(clean) else null

        return if (matched != null) {
            _selectedChannelId.value = matched.id
            viewModelScope.launch { settingsPrefs.saveLastChannelId(matched.id) }
            if (openFullscreen || _fullscreenRequest.value?.isLive == true) {
                openChannelFullscreen(matched)
            }
            postMessage("CH ${matched.number} • ${matched.name}")
            true
        } else {
            postMessage("Channel $parsed not found")
            false
        }
    }

    fun openVodFullscreen(item: VodItemEntity, startPositionMs: Long = 0L) {
        _fullscreenRequest.value = FullscreenMediaRequest(
            streamUrl = item.streamUrl,
            title = item.title,
            subtitle = "${item.category} • ${item.year} • ${item.resolutionBadge}",
            isLive = false,
            vodId = item.id,
            artworkKey = item.artworkKey,
            startPositionMs = startPositionMs,
        )
    }

    fun openEpisodeFullscreen(series: VodItemEntity, episode: SeriesEpisodeEntity) {
        _fullscreenRequest.value = FullscreenMediaRequest(
            streamUrl = episode.streamUrl,
            title = series.title,
            subtitle = "S${episode.seasonNumber} E${episode.episodeNumber} • ${episode.title}",
            isLive = false,
            vodId = series.id,
            episodeId = episode.id,
            artworkKey = series.artworkKey,
            startPositionMs = episode.watchedPositionMs,
        )
    }

    fun resumeHistory(entry: WatchHistoryEntity) {
        _fullscreenRequest.value = FullscreenMediaRequest(
            streamUrl = entry.streamUrl,
            title = entry.title,
            subtitle = entry.subtitle,
            isLive = entry.contentType == "LIVE",
            vodId = if (entry.contentType != "LIVE") entry.contentId else null,
            artworkKey = entry.artworkKey,
            startPositionMs = entry.positionMs,
        )
    }

    fun closeFullscreen() {
        _fullscreenRequest.value = null
    }

    fun savePlaybackProgress(req: FullscreenMediaRequest, positionMs: Long, durationMs: Long) {
        if (req.isLive || durationMs <= 0L) return
        viewModelScope.launch {
            req.episodeId?.let { epId ->
                repository.updateEpisodeProgress(epId, positionMs, durationMs)
            }
            val key = if (req.episodeId != null) "ep_${req.episodeId}" else "vod_${req.vodId ?: req.title.hashCode()}"
            repository.saveWatchHistory(
                WatchHistoryEntity(
                    contentKey = key,
                    contentId = req.vodId ?: 0L,
                    contentType = if (req.episodeId != null) "EPISODE" else "MOVIE",
                    title = req.title,
                    subtitle = req.subtitle,
                    artworkKey = req.artworkKey,
                    streamUrl = req.streamUrl,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    lastWatchedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun toggleChannelFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleChannelFavorite(channel.id, !channel.isFavorite)
            postMessage(if (!channel.isFavorite) "Added ${channel.name} to Favorites" else "Removed ${channel.name} from Favorites")
        }
    }

    fun toggleVodFavorite(item: VodItemEntity) {
        viewModelScope.launch {
            repository.toggleVodFavorite(item.id, !item.isFavorite)
            postMessage(if (!item.isFavorite) "Saved ${item.title} to Watchlist" else "Removed ${item.title} from Watchlist")
        }
    }

    fun toggleReminder(program: EpgProgramEntity, channel: ChannelEntity) {
        val exists = reminders.value.any { it.programId == program.id }
        viewModelScope.launch {
            repository.toggleReminder(program, channel, !exists)
            postMessage(if (!exists) "Reminder set for ${program.title}" else "Reminder removed")
        }
    }

    fun setMultiViewLayout(layout: MultiViewLayout) {
        _multiViewLayout.value = layout
        if (_activeAudioSlot.value >= layout.slotCount) {
            _activeAudioSlot.value = 0
        }
    }

    fun setMultiViewSlotChannel(slotIndex: Int, channelId: Long?) {
        val copy = _multiViewSlots.value.toMutableList()
        if (slotIndex in copy.indices) {
            copy[slotIndex] = channelId
            _multiViewSlots.value = copy
        }
    }

    fun setActiveAudioSlot(slotIndex: Int) {
        _activeAudioSlot.value = slotIndex
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addM3uPlaylist(name: String, url: String, epgUrl: String, userAgent: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addM3uUrlPlaylist(name, url, epgUrl, userAgent)
            _isBusy.value = false
            result.onSuccess {
                postMessage("Loaded ${it.channelCount} channels from ${it.name}")
            }.onFailure {
                postMessage("Failed: ${it.localizedMessage ?: "Invalid M3U URL"}")
            }
        }
    }

    fun importLocalM3u(uri: Uri, name: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importLocalM3uFile(uri, name)
            _isBusy.value = false
            result.onSuccess {
                postMessage("Imported ${it.channelCount} channels from file")
            }.onFailure {
                postMessage("Import error: ${it.localizedMessage}")
            }
        }
    }

    fun addXtreamAccount(name: String, serverUrl: String, username: String, password: String, userAgent: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addXtreamPlaylist(name, serverUrl, username, password, userAgent)
            _isBusy.value = false
            result.onSuccess {
                postMessage("Connected ${it.name}: ${it.channelCount} live, ${it.vodCount} VOD")
            }.onFailure {
                postMessage("Connection failed: ${it.localizedMessage}")
            }
        }
    }

    fun syncEpgUrl(epgUrl: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.syncEpgFromUrl(epgUrl)
            _isBusy.value = false
            res.onSuccess { count ->
                postMessage("EPG synced: $count programs loaded")
            }.onFailure {
                postMessage("EPG error: ${it.localizedMessage}")
            }
        }
    }

    fun importLocalEpgXml(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.importLocalEpgXmlFile(uri)
            _isBusy.value = false
            res.onSuccess { info ->
                postMessage("EPG loaded: ${info.programCount} programs (${info.channelCount} ch) from ${info.sourceName}")
            }.onFailure {
                postMessage("EPG file error: ${it.localizedMessage ?: "Invalid XMLTV file"}")
            }
        }
    }

    fun refreshPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.refreshPlaylist(playlist)
            _isBusy.value = false
            res.onSuccess { postMessage(it) }
                .onFailure { postMessage("Refresh failed: ${it.localizedMessage}") }
        }
    }

    fun activatePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.activatePlaylist(playlistId)
            postMessage("Switched active playlist")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (playlists.value.size <= 1) {
                repository.seedPublicDemoPlaylist()
            }
            postMessage("Playlist removed")
        }
    }

    fun reloadPublicDemo() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedPublicDemoPlaylist()
            _isBusy.value = false
            postMessage("Public Demo Streams reloaded")
        }
    }

    fun setAspectMode(mode: String) { viewModelScope.launch { settingsPrefs.setAspectMode(mode) } }
    fun setBufferProfile(profile: String) { viewModelScope.launch { settingsPrefs.setBufferProfile(profile) } }
    fun setHardwareDecoding(enabled: Boolean) { viewModelScope.launch { settingsPrefs.setHardwareDecoding(enabled) } }
    fun setAutoPlayNext(enabled: Boolean) { viewModelScope.launch { settingsPrefs.setAutoPlayNext(enabled) } }
    fun setClock24Hour(enabled: Boolean) { viewModelScope.launch { settingsPrefs.setClock24Hour(enabled) } }
    fun setShowDiagnosticsDefault(enabled: Boolean) { viewModelScope.launch { settingsPrefs.setShowDiagnosticsDefault(enabled) } }

    fun setParentalPin(pin: String) {
        viewModelScope.launch {
            settingsPrefs.setParentalPin(pin)
            _parentalUnlocked.value = false
            postMessage("Parental control PIN enabled")
        }
    }

    fun toggleParentalEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setParentalEnabled(enabled) }
    }

    fun verifyPinAndUnlock(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = settingsPrefs.verifyParentalPin(pin)
            if (ok) {
                _parentalUnlocked.value = true
                postMessage("Parental controls unlocked for this session")
            }
            onResult(ok)
        }
    }

    fun findCurrentProgram(epgChannelId: String): EpgProgramEntity? {
        val now = System.currentTimeMillis()
        return epgByChannel.value[epgChannelId]?.firstOrNull {
            now in it.startEpochMs..it.endEpochMs
        } ?: epgByChannel.value[epgChannelId]?.firstOrNull()
    }

    fun findNextProgram(epgChannelId: String): EpgProgramEntity? {
        val current = findCurrentProgram(epgChannelId) ?: return null
        return epgByChannel.value[epgChannelId]?.firstOrNull { it.startEpochMs >= current.endEpochMs }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    private fun postMessage(message: String) {
        _statusMessage.value = message
    }

    class Factory(
        private val repository: IptvRepository,
        private val settingsPrefs: SettingsPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SenaStreamViewModel(repository, settingsPrefs) as T
        }
    }
}
