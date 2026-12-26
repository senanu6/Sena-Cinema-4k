package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AspectMode
import com.example.data.local.BufferProfile
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlaylistEntity
import com.example.ui.components.tvFocusable
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanGlow
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.formatRelativeSync

@Composable
fun SettingsScreen(
    playlists: List<PlaylistEntity>,
    preferences: PlayerPreferences,
    isBusy: Boolean,
    onAddM3uUrl: (name: String, url: String, epgUrl: String, userAgent: String) -> Unit,
    onAddXtream: (name: String, serverUrl: String, username: String, password: String, userAgent: String) -> Unit,
    onImportLocalM3u: (Uri, String) -> Unit,
    onSyncEpgUrl: (String) -> Unit,
    onImportLocalEpgXml: (Uri) -> Unit,
    onRefreshPlaylist: (PlaylistEntity) -> Unit,
    onActivatePlaylist: (Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onReloadDemo: () -> Unit,
    onSetAspectMode: (String) -> Unit,
    onSetBufferProfile: (String) -> Unit,
    onSetHardwareDecoding: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowDiagnosticsDefault: (Boolean) -> Unit,
    onSetParentalPin: (String) -> Unit,
    onToggleParental: (Boolean) -> Unit,
    restoreFocusTrigger: Int = 0,
    initialCommandKey: String? = null,
    onCommandSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showEpgDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    val requesters = remember { mutableStateMapOf<String, FocusRequester>() }
    var lastSelectedKey by remember(initialCommandKey) { mutableStateOf(initialCommandKey) }
    var wasDialogOpen by remember { mutableStateOf(false) }

    fun reqFor(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    LaunchedEffect(restoreFocusTrigger, showAddPlaylistDialog, showEpgDialog, showPinDialog) {
        val anyOpen = showAddPlaylistDialog || showEpgDialog || showPinDialog
        val dialogClosed = wasDialogOpen && !anyOpen
        wasDialogOpen = anyOpen
        if ((restoreFocusTrigger > 0 || dialogClosed) && !anyOpen) {
            val targetKey = lastSelectedKey ?: initialCommandKey ?: return@LaunchedEffect
            kotlinx.coroutines.delay(60)
            runCatching { requesters[targetKey]?.requestFocus() }
        }
    }

    // Zero-permission Storage Access Framework M3U file picker
    val m3uFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalM3u(uri, "Local M3U File")
        }
    }

    // Zero-permission Storage Access Framework XMLTV EPG (.xml / .xml.gz) file picker
    val epgXmlMimeTypes = remember {
        arrayOf("text/xml", "application/xml", "application/gzip", "application/x-gzip", "*/*")
    }
    val epgFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalEpgXml(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Settings & Playlists", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Xtream Codes, M3U playlists, XMLTV EPG, and Media3 tuning", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (isBusy) {
                    CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                }
            }
        }

        // Playlists Section
        item {
            SectionCard(title = "Playlists & IPTV Accounts", icon = Icons.Rounded.PlaylistPlay) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            lastSelectedKey = "settings_add_playlist"
                            onCommandSelected("settings_add_playlist")
                            showAddPlaylistDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(reqFor("settings_add_playlist"))
                            .onFocusChanged { if (it.isFocused) lastSelectedKey = "settings_add_playlist" }
                            .testTag("settings_add_playlist"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add M3U / Xtream")
                    }
                    OutlinedButton(
                        onClick = {
                            lastSelectedKey = "settings_local_m3u"
                            onCommandSelected("settings_local_m3u")
                            m3uFilePicker.launch(arrayOf("*/*"))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(reqFor("settings_local_m3u"))
                            .onFocusChanged { if (it.isFocused) lastSelectedKey = "settings_local_m3u" }
                            .testTag("settings_local_m3u"),
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Local M3U", color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            lastSelectedKey = "settings_reload_demo"
                            onCommandSelected("settings_reload_demo")
                            onReloadDemo()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(reqFor("settings_reload_demo"))
                            .onFocusChanged { if (it.isFocused) lastSelectedKey = "settings_reload_demo" }
                            .testTag("settings_reload_demo"),
                    ) {
                        Text("Reload Demo", color = LuminousAmber)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    selected = pl.isActive,
                                    onClick = { onActivatePlaylist(pl.id) },
                                )
                                .background(if (pl.isActive) ElectricCyanGlow else ObsidianSurface, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (pl.isActive) "Active playlist" else "Inactive",
                                tint = if (pl.isActive) SignalEmerald else TextSecondary.copy(alpha = 0.4f),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${pl.name} (${pl.type})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "${pl.serverStatus} • Synced ${formatRelativeSync(pl.lastSyncedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            IconButton(onClick = { onRefreshPlaylist(pl) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh playlist", tint = ElectricCyan)
                            }
                            if (playlists.size > 1) {
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = LiveCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }

        // EPG TV Guide Section
        item {
            SectionCard(title = "EPG TV Guide (XMLTV)", icon = Icons.Rounded.Schedule) {
                Text(
                    "Connect an XMLTV EPG feed URL or load a local .xml / .xml.gz file to hydrate live channel schedules and Catch-Up indicators.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            lastSelectedKey = "settings_sync_epg_url"
                            onCommandSelected("settings_sync_epg_url")
                            showEpgDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(reqFor("settings_sync_epg_url"))
                            .onFocusChanged { if (it.isFocused) lastSelectedKey = "settings_sync_epg_url" }
                            .testTag("settings_sync_epg_url"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EPG URL", color = ElectricCyan, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            lastSelectedKey = "settings_load_epg_xml"
                            onCommandSelected("settings_load_epg_xml")
                            epgFilePicker.launch(epgXmlMimeTypes)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(reqFor("settings_load_epg_xml"))
                            .onFocusChanged { if (it.isFocused) lastSelectedKey = "settings_load_epg_xml" }
                            .testTag("settings_load_epg_xml"),
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load .xml", color = TextPrimary, maxLines = 1)
                    }
                }
            }
        }

        // Playback Engine Tuning
        item {
            SectionCard(title = "Playback Engine (Media3)", icon = Icons.Rounded.Tune) {
                Text("Buffer Profile", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BufferProfile.LOW_LATENCY to "Low Latency",
                        BufferProfile.BALANCED to "Balanced",
                        BufferProfile.STABLE to "Stable",
                    ).forEach { (value, label) ->
                        val sel = preferences.bufferProfile == value
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = sel,
                                    onClick = { onSetBufferProfile(value) },
                                )
                                .background(if (sel) ElectricCyanGlow else ObsidianSurface, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) ElectricCyan else TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(AspectMode.FIT to "Fit", AspectMode.FILL to "Fill", AspectMode.ZOOM to "Zoom").forEach { (valKey, label) ->
                        val sel = preferences.defaultAspectMode == valKey
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = sel,
                                    onClick = { onSetAspectMode(valKey) },
                                )
                                .background(if (sel) ElectricCyanGlow else ObsidianSurface, RoundedCornerShape(10.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) ElectricCyan else TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                ToggleRow("Hardware Decoding (Recommended)", preferences.hardwareDecoding, onSetHardwareDecoding)
                ToggleRow("Auto-play Next Series Episode", preferences.autoPlayNextEpisode, onSetAutoPlayNext)
                ToggleRow("24-Hour Broadcast Clock", preferences.use24HourClock, onSetClock24Hour)
                ToggleRow("Show Stream Diagnostics HUD by Default", preferences.showDiagnosticsDefault, onSetShowDiagnosticsDefault)
            }
        }

        // Parental Controls
        item {
            SectionCard(title = "Parental Controls", icon = Icons.Rounded.Lock) {
                ToggleRow(
                    label = "Require 4-digit PIN for locked channels",
                    checked = preferences.parentalEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !preferences.hasParentalPin) {
                            showPinDialog = true
                        } else {
                            onToggleParental(enabled)
                        }
                    },
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(if (preferences.hasParentalPin) "Update PIN" else "Set 4-Digit PIN", color = LuminousAmber)
                }
            }
        }

        item {
            Text(
                text = "SenaStream3 v3.0 • Standalone media player supporting M3U, M3U8, XMLTV, and Xtream Codes API. No commercial channels are bundled; preloaded content uses free public open-source streams.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }
    }

    if (showAddPlaylistDialog) {
        AddPlaylistDialog(
            onDismiss = { showAddPlaylistDialog = false },
            onSubmitM3u = { name, url, epg, ua ->
                showAddPlaylistDialog = false
                onAddM3uUrl(name, url, epg, ua)
            },
            onSubmitXtream = { name, server, user, pass, ua ->
                showAddPlaylistDialog = false
                onAddXtream(name, server, user, pass, ua)
            },
        )
    }

    if (showEpgDialog) {
        var epgUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEpgDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Load XMLTV EPG", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = epgUrl,
                        onValueChange = { epgUrl = it },
                        label = { Text("XMLTV URL (.xml / .xml.gz)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            showEpgDialog = false
                            epgFilePicker.launch(epgXmlMimeTypes)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("epg_dialog_pick_xml"),
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose local .xml file instead", color = ElectricCyan)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (epgUrl.isNotBlank()) {
                            onSyncEpgUrl(epgUrl)
                            showEpgDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
                ) { Text("Sync") }
            },
            dismissButton = {
                TextButton(onClick = { showEpgDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Set 4-Digit Parental PIN", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text("4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin.length == 4) {
                            onSetParentalPin(pin)
                            showPinDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianCard, RoundedCornerShape(16.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnCyan,
                checkedTrackColor = ElectricCyan,
            ),
        )
    }
}

@Composable
private fun AddPlaylistDialog(
    onDismiss: () -> Unit,
    onSubmitM3u: (name: String, url: String, epgUrl: String, userAgent: String) -> Unit,
    onSubmitXtream: (name: String, serverUrl: String, username: String, password: String, userAgent: String) -> Unit,
) {
    var mode by remember { mutableStateOf("XTREAM") }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("SenaStream3/3.0 (Android TV)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Add IPTV Source", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("XTREAM" to "Xtream Codes", "M3U" to "M3U URL").forEach { (key, label) ->
                        val active = mode == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tvFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = active,
                                    onClick = { mode = key },
                                )
                                .background(if (active) ElectricCyanGlow else ObsidianCard, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) ElectricCyan else TextSecondary)
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(if (mode == "XTREAM") "Server URL (http://host:port)" else "M3U/M3U8 URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (mode == "XTREAM") {
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(value = epgUrl, onValueChange = { epgUrl = it }, label = { Text("Optional XMLTV EPG URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = userAgent, onValueChange = { userAgent = it }, label = { Text("User-Agent") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == "XTREAM" && url.isNotBlank() && username.isNotBlank()) {
                        onSubmitXtream(name, url, username, password, userAgent)
                    } else if (mode == "M3U" && url.isNotBlank()) {
                        onSubmitM3u(name, url, epgUrl, userAgent)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = TextOnCyan),
            ) { Text("Connect") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.LightGray) }
        },
    )
}
