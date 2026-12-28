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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FocusZone
import com.example.data.local.VodItemEntity
import com.example.ui.components.ChannelNumberOsd
import com.example.ui.components.ChannelNumberPadDialog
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
    val lastSelection by viewModel.lastSelection.collectAsStateWithLifecycle()

    var currentDestinationRoute by rememberSaveable { mutableStateOf(SenaDestination.HOME.route) }
    var didHydrateInitialState by rememberSaveable { mutableStateOf(false) }
    var didRestoreInitialFocus by rememberSaveable { mutableStateOf(false) }

    val currentDestination = remember(currentDestinationRoute) {
        SenaDestination.entries.firstOrNull { it.route == currentDestinationRoute } ?: SenaDestination.HOME
    }
    val setDestinationFromNav: (SenaDestination) -> Unit = { dest ->
        currentDestinationRoute = dest.route
        viewModel.saveLastDestination(dest.route, FocusZone.NAV)
    }
    var pendingVodDetail by remember { mutableStateOf<VodItemEntity?>(null) }

    val navFocusRequesters = remember {
        SenaDestination.entries.associateWith { FocusRequester() }
    }
    var restoreFocusTrigger by remember { mutableIntStateOf(0) }
    var wasFullscreenOpen by remember { mutableStateOf(false) }
    var wasNumberPadOpen by remember { mutableStateOf(false) }

    // Hydrate last selected destination once from DataStore on cold launch (prevents Home flash)
    LaunchedEffect(lastSelection) {
        val saved = lastSelection ?: return@LaunchedEffect
        if (!didHydrateInitialState) {
            val validRoute = SenaDestination.entries.firstOrNull { it.route == saved.destinationRoute }?.route
                ?: SenaDestination.HOME.route
            currentDestinationRoute = validRoute
            didHydrateInitialState = true
        }
    }

    // Remote numeric channel entry state
    var typedDigits by remember { mutableStateOf("") }
    var osdProgress by remember { mutableFloatStateOf(1f) }
    var showNumberPadDialog by remember { mutableStateOf(false) }

    val exactChannelMatch = remember(typedDigits, channels) {
        typedDigits.toIntOrNull()?.let { viewModel.findChannelByNumber(it) }
    }
    val prefixChannelMatch = remember(typedDigits, channels) {
        viewModel.findChannelByPrefix(typedDigits)
    }

    val allowRemoteDigitJump =
        fullscreenReq?.isLive == true ||
            (fullscreenReq == null &&
                currentDestination != SenaDestination.SEARCH &&
                currentDestination != SenaDestination.SETTINGS)

    val commitDigitsNow: () -> Unit = {
        val current = typedDigits
        if (current.isNotEmpty()) {
            val openFullscreen = fullscreenReq?.isLive == true || currentDestination != SenaDestination.LIVE
            viewModel.tuneToChannelDigits(
                digits = current,
                openFullscreen = openFullscreen,
                allowPrefixFallback = true,
            )
            typedDigits = ""
            showNumberPadDialog = false
        }
    }

    // Auto-tune countdown when entering digits via remote (skipped while modal keypad is open)
    LaunchedEffect(typedDigits, showNumberPadDialog) {
        if (typedDigits.isNotEmpty() && !showNumberPadDialog) {
            val totalMs = 2_200L
            val stepMs = 60L
            var elapsed = 0L
            osdProgress = 1f
            while (elapsed < totalMs) {
                delay(stepMs)
                elapsed += stepMs
                osdProgress = (1f - elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            }
            val openFullscreen = fullscreenReq?.isLive == true || currentDestination != SenaDestination.LIVE
            viewModel.tuneToChannelDigits(
                digits = typedDigits,
                openFullscreen = openFullscreen,
                allowPrefixFallback = false,
            )
            typedDigits = ""
        } else {
            osdProgress = 1f
        }
    }

    // Restore cursor to the exact last-selected command (nav tab including Home, or screen item) once loaded
    val initialContentReady = when (currentDestination) {
        SenaDestination.SETTINGS, SenaDestination.SEARCH -> true
        SenaDestination.MOVIES -> movies.isNotEmpty()
        SenaDestination.SERIES -> series.isNotEmpty()
        else -> channels.isNotEmpty()
    }
    LaunchedEffect(didHydrateInitialState, didRestoreInitialFocus, initialContentReady) {
        if (didHydrateInitialState && !didRestoreInitialFocus) {
            val saved = lastSelection ?: return@LaunchedEffect
            val wantsContent = saved.focusZone == FocusZone.CONTENT && (
                !saved.commandFor(currentDestination.route).isNullOrEmpty() ||
                    (currentDestination == SenaDestination.LIVE && saved.lastChannelId != null)
                )
            if (wantsContent && !initialContentReady) return@LaunchedEffect
            didRestoreInitialFocus = true
            delay(80)
            if (fullscreenReq == null && !showNumberPadDialog) {
                if (wantsContent) {
                    restoreFocusTrigger++
                } else {
                    runCatching { navFocusRequesters[currentDestination]?.requestFocus() }
                }
            }
        }
    }

    // Trigger focus restoration to the last-selected item whenever Fullscreen or Number Pad closes
    LaunchedEffect(fullscreenReq, showNumberPadDialog) {
        val fullscreenClosed = wasFullscreenOpen && fullscreenReq == null
        val numberPadClosed = wasNumberPadOpen && !showNumberPadDialog
        wasFullscreenOpen = fullscreenReq != null
        wasNumberPadOpen = showNumberPadDialog
        if ((fullscreenClosed || numberPadClosed) && fullscreenReq == null && !showNumberPadDialog) {
            restoreFocusTrigger++
        }
    }

    // Keep user on their current screen on Back press; move cursor to the active nav tab instead of jumping to Home
    BackHandler(enabled = currentDestination != SenaDestination.HOME && fullscreenReq == null && typedDigits.isEmpty() && !showNumberPadDialog) {
        viewModel.saveLastFocusZone(FocusZone.NAV)
        runCatching { navFocusRequesters[currentDestination]?.requestFocus() }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3_200L)
            viewModel.clearMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                // Numeric key entry on TV remote or keyboard
                val digit = keyToDigit(event.key)
                if (digit != null && (showNumberPadDialog || allowRemoteDigitJump)) {
                    if (typedDigits.length < MAX_CHANNEL_DIGITS) {
                        typedDigits += digit
                    } else {
                        typedDigits = digit
                    }
                    return@onPreviewKeyEvent true
                }

                // Confirm, edit, or cancel while digits are entered
                if (typedDigits.isNotEmpty()) {
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                            commitDigitsNow()
                            return@onPreviewKeyEvent true
                        }
                        Key.Backspace, Key.Delete -> {
                            typedDigits = typedDigits.dropLast(1)
                            return@onPreviewKeyEvent true
                        }
                        Key.Escape, Key.Back -> {
                            typedDigits = ""
                            return@onPreviewKeyEvent true
                        }
                        else -> Unit
                    }
                }

                // Dedicated Channel Up/Down remote keys on Live TV screen
                if (fullscreenReq == null && currentDestination == SenaDestination.LIVE && !showNumberPadDialog) {
                    when (event.key) {
                        Key.ChannelUp, Key.PageUp -> {
                            viewModel.selectAdjacentChannel(1)
                            return@onPreviewKeyEvent true
                        }
                        Key.ChannelDown, Key.PageDown -> {
                            viewModel.selectAdjacentChannel(-1)
                            return@onPreviewKeyEvent true
                        }
                        else -> Unit
                    }
                }

                false
            },
    ) {
        if (!didHydrateInitialState) {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid))
            return@Box
        }

        val savedState = lastSelection
        val activeFullscreen = fullscreenReq
        val isMediaActive = activeFullscreen == null

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            val openVodAndNavigate: (VodItemEntity) -> Unit = { item ->
                pendingVodDetail = item
                val targetDest = if (item.type == "SERIES") SenaDestination.SERIES else SenaDestination.MOVIES
                currentDestinationRoute = targetDest.route
                viewModel.saveLastCommand(
                    slot = targetDest.route,
                    commandKey = "vod_${item.id}",
                    destinationRoute = targetDest.route,
                    focusZone = FocusZone.CONTENT,
                )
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
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCommandKey = savedState?.commandFor("home"),
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("home", key, destinationRoute = "home", focusZone = FocusZone.CONTENT)
                        },
                        onNavigate = setDestinationFromNav,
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
                        isMediaActive = isMediaActive,
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCategory = savedState?.commandFor("live_category"),
                        onCategoryChanged = { cat ->
                            viewModel.saveLastCommand("live_category", cat, destinationRoute = "live", focusZone = FocusZone.CONTENT)
                        },
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("live", key, destinationRoute = "live", focusZone = FocusZone.CONTENT)
                        },
                        onSelectChannel = { viewModel.selectChannel(it) },
                        onOpenFullscreen = { viewModel.openChannelFullscreen(it) },
                        onToggleFavorite = { viewModel.toggleChannelFavorite(it) },
                        onZapPreview = { delta -> viewModel.selectAdjacentChannel(delta) },
                        onOpenNumberPad = {
                            typedDigits = ""
                            showNumberPadDialog = true
                        },
                        modifier = slotModifier,
                    )

                    SenaDestination.GUIDE -> EpgGuideScreen(
                        channels = channels,
                        epgByChannel = epgByChannel,
                        reminders = reminders,
                        preferences = preferences,
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCommandKey = savedState?.commandFor("guide"),
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("guide", key, destinationRoute = "guide", focusZone = FocusZone.CONTENT)
                        },
                        onWatchChannel = { viewModel.openChannelFullscreen(it) },
                        onToggleReminder = { p, c -> viewModel.toggleReminder(p, c) },
                        onImportLocalEpgXml = { viewModel.importLocalEpgXml(it) },
                        modifier = slotModifier,
                    )

                    SenaDestination.MULTIVIEW -> MultiViewScreen(
                        channels = channels,
                        layout = multiViewLayout,
                        slotChannelIds = multiViewSlots,
                        activeAudioSlot = activeAudioSlot,
                        preferences = preferences,
                        okHttpClient = okHttpClient,
                        isMediaActive = isMediaActive,
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialSlotIndex = savedState?.commandFor("multiview")?.removePrefix("slot_")?.toIntOrNull() ?: 0,
                        onSlotSelected = { idx ->
                            viewModel.saveLastCommand("multiview", "slot_$idx", destinationRoute = "multiview", focusZone = FocusZone.CONTENT)
                        },
                        onChangeLayout = { viewModel.setMultiViewLayout(it) },
                        onSetAudioSlot = { idx ->
                            viewModel.saveLastCommand("multiview", "slot_$idx", destinationRoute = "multiview", focusZone = FocusZone.CONTENT)
                            viewModel.setActiveAudioSlot(idx)
                        },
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
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCategory = savedState?.commandFor("movies_category"),
                        initialSortBy = savedState?.commandFor("movies_sort"),
                        initialVodId = savedState?.commandFor("movies")?.removePrefix("vod_")?.toLongOrNull(),
                        onCategoryChanged = { cat ->
                            viewModel.saveLastCommand("movies_category", cat, destinationRoute = "movies", focusZone = FocusZone.CONTENT)
                        },
                        onSortChanged = { sort ->
                            viewModel.saveLastCommand("movies_sort", sort, destinationRoute = "movies", focusZone = FocusZone.CONTENT)
                        },
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("movies", key, destinationRoute = "movies", focusZone = FocusZone.CONTENT)
                        },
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
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCategory = savedState?.commandFor("series_category"),
                        initialSortBy = savedState?.commandFor("series_sort"),
                        initialVodId = savedState?.commandFor("series")?.removePrefix("vod_")?.toLongOrNull(),
                        onCategoryChanged = { cat ->
                            viewModel.saveLastCommand("series_category", cat, destinationRoute = "series", focusZone = FocusZone.CONTENT)
                        },
                        onSortChanged = { sort ->
                            viewModel.saveLastCommand("series_sort", sort, destinationRoute = "series", focusZone = FocusZone.CONTENT)
                        },
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("series", key, destinationRoute = "series", focusZone = FocusZone.CONTENT)
                        },
                        modifier = slotModifier,
                    )

                    SenaDestination.SEARCH -> SearchScreen(
                        query = searchQuery,
                        channels = searchChannels,
                        epgMatches = searchEpg,
                        vodMatches = searchVod,
                        allChannels = channels,
                        preferences = preferences,
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialFilter = savedState?.commandFor("search_filter"),
                        initialCommandKey = savedState?.commandFor("search"),
                        onFilterChanged = { filter ->
                            viewModel.saveLastCommand("search_filter", filter, destinationRoute = "search", focusZone = FocusZone.CONTENT)
                        },
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("search", key, destinationRoute = "search", focusZone = FocusZone.CONTENT)
                        },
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
                        onImportLocalEpgXml = { viewModel.importLocalEpgXml(it) },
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
                        restoreFocusTrigger = restoreFocusTrigger,
                        initialCommandKey = savedState?.commandFor("settings"),
                        onCommandSelected = { key ->
                            viewModel.saveLastCommand("settings", key, destinationRoute = "settings", focusZone = FocusZone.CONTENT)
                        },
                        modifier = slotModifier,
                    )
                }
            }

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SenaSideNavRail(
                        current = currentDestination,
                        activePlaylistName = activePlaylist?.name ?: "Public Demo",
                        onSelect = setDestinationFromNav,
                        itemFocusRequesters = navFocusRequesters,
                    )
                    contentBlock(Modifier.weight(1f))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    contentBlock(Modifier.weight(1f))
                    SenaCompactBottomBar(
                        current = currentDestination,
                        onSelect = setDestinationFromNav,
                        itemFocusRequesters = navFocusRequesters,
                    )
                }
            }
        }

        // Overlay Fullscreen Player above the mounted shell so scroll, tab, and item focus remain intact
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
                onOpenNumberPad = {
                    typedDigits = ""
                    showNumberPadDialog = true
                },
            )
        }

        // Floating Channel Number OSD (for direct remote 0–9 entry)
        if (!showNumberPadDialog) {
            ChannelNumberOsd(
                digits = typedDigits,
                exactMatch = exactChannelMatch,
                prefixMatch = prefixChannelMatch,
                progress = osdProgress,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 18.dp, end = 20.dp),
            )
        }

        // Interactive Numeric Keypad Dialog (touch & D-pad friendly)
        if (showNumberPadDialog) {
            ChannelNumberPadDialog(
                digits = typedDigits,
                channels = channels,
                exactMatch = exactChannelMatch,
                prefixMatch = prefixChannelMatch,
                onDigit = { digit ->
                    typedDigits = if (typedDigits.length < MAX_CHANNEL_DIGITS) typedDigits + digit else digit
                },
                onBackspace = { typedDigits = typedDigits.dropLast(1) },
                onClear = { typedDigits = "" },
                onSubmit = { commitDigitsNow() },
                onQuickSelectChannel = { ch ->
                    viewModel.tuneToChannelDigits(
                        digits = ch.number.toString(),
                        openFullscreen = fullscreenReq?.isLive == true || currentDestination != SenaDestination.LIVE,
                    )
                    typedDigits = ""
                    showNumberPadDialog = false
                },
                onDismiss = {
                    typedDigits = ""
                    showNumberPadDialog = false
                },
            )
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

private const val MAX_CHANNEL_DIGITS = 6

private fun keyToDigit(key: Key): String? = when (key) {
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
