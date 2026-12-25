package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.VodItemEntity
import com.example.ui.components.SenaCompactBottomBar
import com.example.ui.components.SenaDestination
import com.example.ui.components.SenaSideNavRail
import com.example.ui.screens.EpgGuideScreen
import com.example.ui.screens.FullscreenPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MultiViewScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VodCatalogScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SenaStreamTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.SenaStreamViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: SenaStreamViewModel by viewModels {
        val app = application as SenaStreamApp
        SenaStreamViewModel.Factory(app.container.iptvRepository, app.container.settingsPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val okHttpClient = (application as SenaStreamApp).container.okHttpClient

        setContent {
            SenaStreamTheme {
                SenaStreamRoot(
                    viewModel = viewModel,
                    okHttpClient = okHttpClient,
                    onRequestPip = { enterVideoPip() },
                )
            }
        }
    }

    private fun enterVideoPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}

@Composable
private fun SenaStreamRoot(
    viewModel: SenaStreamViewModel,
    okHttpClient: okhttp3.OkHttpClient,
    onRequestPip: () -> Unit,
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activePlaylist by viewModel.activePlaylist.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val epgByChannel by viewModel.epgByChannel.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val series by viewModel.series.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val selectedChannelId by viewModel.selectedChannelId.collectAsStateWithLifecycle()
    val fullscreenReq by viewModel.fullscreenRequest.collectAsStateWithLifecycle()
    val multiViewLayout by viewModel.multiViewLayout.collectAsStateWithLifecycle()
    val multiViewSlots by viewModel.multiViewSlots.collectAsStateWithLifecycle()
    val activeAudioSlot by viewModel.activeAudioSlot.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchChannels by viewModel.searchChannels.collectAsStateWithLifecycle()
    val searchVod by viewModel.searchVod.collectAsStateWithLifecycle()
    val searchEpg by viewModel.searchEpg.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(SenaDestination.HOME) }
    var pendingVodDetail by remember { mutableStateOf<VodItemEntity?>(null) }

    // Return to Home on Back press from any secondary screen
    BackHandler(enabled = currentDestination != SenaDestination.HOME && fullscreenReq == null) {
        currentDestination = SenaDestination.HOME
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3_200L)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        val activeFullscreen = fullscreenReq
        if (activeFullscreen != null) {
            FullscreenPlayerScreen(
                request = activeFullscreen,
                channels = channels,
                preferences = preferences,
                okHttpClient = okHttpClient,
                onClose = { viewModel.closeFullscreen() },
                onZapChannel = { delta -> viewModel.zapChannel(delta) },
                onSwitchChannel = { viewModel.openChannelFullscreen(it) },
                onSaveProgress = { pos, dur -> viewModel.savePlaybackProgress(activeFullscreen, pos, dur) },
                onRequestPip = onRequestPip,
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                val openVodAndNavigate: (VodItemEntity) -> Unit = { item ->
                    pendingVodDetail = item
                    currentDestination = if (item.type == "SERIES") SenaDestination.SERIES else SenaDestination.MOVIES
                }

                val contentBlock: @Composable (Modifier) -> Unit = { slotModifier ->
                    when (currentDestination) {
                        SenaDestination.HOME -> HomeScreen(
                            activePlaylist = activePlaylist,
                            channels = channels,
                            epgByChannel = epgByChannel,
                            movies = movies,
                            series = series,
                            watchHistory = watchHistory,
                            isWideScreen = isWideScreen,
                            onNavigate = { currentDestination = it },
                            onWatchChannel = { viewModel.openChannelFullscreen(it) },
                            onResumeHistory = { viewModel.resumeHistory(it) },
                            onOpenVod = openVodAndNavigate,
                            modifier = slotModifier,
                        )

                        SenaDestination.LIVE -> LiveTvScreen(
                            channels = channels,
                            epgByChannel = epgByChannel,
                            selectedChannelId = selectedChannelId,
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            isWideScreen = isWideScreen,
                            onSelectChannel = { viewModel.selectChannel(it) },
                            onOpenFullscreen = { viewModel.openChannelFullscreen(it) },
                            onToggleFavorite = { viewModel.toggleChannelFavorite(it) },
                            modifier = slotModifier,
                        )

                        SenaDestination.GUIDE -> EpgGuideScreen(
                            channels = channels,
                            epgByChannel = epgByChannel,
                            reminders = reminders,
                            preferences = preferences,
                            onWatchChannel = { viewModel.openChannelFullscreen(it) },
                            onToggleReminder = { p, c -> viewModel.toggleReminder(p, c) },
                            modifier = slotModifier,
                        )

                        SenaDestination.MULTIVIEW -> MultiViewScreen(
                            channels = channels,
                            layout = multiViewLayout,
                            slotChannelIds = multiViewSlots,
                            activeAudioSlot = activeAudioSlot,
                            preferences = preferences,
                            okHttpClient = okHttpClient,
                            onChangeLayout = { viewModel.setMultiViewLayout(it) },
                            onSetAudioSlot = { viewModel.setActiveAudioSlot(it) },
                            onAssignSlotChannel = { idx, chId -> viewModel.setMultiViewSlotChannel(idx, chId) },
                            onMaximizeChannel = { viewModel.openChannelFullscreen(it) },
                            modifier = slotModifier,
                        )

                        SenaDestination.MOVIES -> VodCatalogScreen(
                            title = "Movies On Demand",
                            items = movies,
                            observeEpisodes = { viewModel.observeEpisodes(it) },
                            onPlayMovie = { viewModel.openVodFullscreen(it) },
                            onPlayEpisode = { s, e -> viewModel.openEpisodeFullscreen(s, e) },
                            onToggleFavorite = { viewModel.toggleVodFavorite(it) },
                            initialSelectedItem = pendingVodDetail?.takeIf { it.type == "MOVIE" },
                            onClearInitialSelection = { pendingVodDetail = null },
                            modifier = slotModifier,
                        )

                        SenaDestination.SERIES -> VodCatalogScreen(
                            title = "Series & Shows",
                            items = series,
                            observeEpisodes = { viewModel.observeEpisodes(it) },
                            onPlayMovie = { viewModel.openVodFullscreen(it) },
                            onPlayEpisode = { s, e -> viewModel.openEpisodeFullscreen(s, e) },
                            onToggleFavorite = { viewModel.toggleVodFavorite(it) },
                            initialSelectedItem = pendingVodDetail?.takeIf { it.type == "SERIES" },
                            onClearInitialSelection = { pendingVodDetail = null },
                            modifier = slotModifier,
                        )

                        SenaDestination.SEARCH -> SearchScreen(
                            query = searchQuery,
                            channels = searchChannels,
                            epgMatches = searchEpg,
                            vodMatches = searchVod,
                            allChannels = channels,
                            preferences = preferences,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onWatchChannel = { viewModel.openChannelFullscreen(it) },
                            onOpenVod = openVodAndNavigate,
                            modifier = slotModifier,
                        )

                        SenaDestination.SETTINGS -> SettingsScreen(
                            playlists = playlists,
                            preferences = preferences,
                            isBusy = isBusy,
                            onAddM3uUrl = { n, u, e, ua -> viewModel.addM3uPlaylist(n, u, e, ua) },
                            onAddXtream = { n, s, u, p, ua -> viewModel.addXtreamAccount(n, s, u, p, ua) },
                            onImportLocalM3u = { uri, n -> viewModel.importLocalM3u(uri, n) },
                            onSyncEpgUrl = { viewModel.syncEpgUrl(it) },
                            onRefreshPlaylist = { viewModel.refreshPlaylist(it) },
                            onActivatePlaylist = { viewModel.activatePlaylist(it) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onReloadDemo = { viewModel.reloadPublicDemo() },
                            onSetAspectMode = { viewModel.setAspectMode(it) },
                            onSetBufferProfile = { viewModel.setBufferProfile(it) },
                            onSetHardwareDecoding = { viewModel.setHardwareDecoding(it) },
                            onSetAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                            onSetClock24Hour = { viewModel.setClock24Hour(it) },
                            onSetShowDiagnosticsDefault = { viewModel.setShowDiagnosticsDefault(it) },
                            onSetParentalPin = { viewModel.setParentalPin(it) },
                            onToggleParental = { viewModel.toggleParentalEnabled(it) },
                            modifier = slotModifier,
                        )
                    }
                }

                if (isWideScreen) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        SenaSideNavRail(
                            current = currentDestination,
                            activePlaylistName = activePlaylist?.name ?: "Public Demo",
                            onSelect = { currentDestination = it },
                        )
                        contentBlock(Modifier.weight(1f))
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        contentBlock(Modifier.weight(1f))
                        SenaCompactBottomBar(
                            current = currentDestination,
                            onSelect = { currentDestination = it },
                        )
                    }
                }
            }
        }

        // Transient Toast Banner
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 74.dp, start = 20.dp, end = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(ObsidianSurface, RoundedCornerShape(12.dp))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }
        }
    }
}
