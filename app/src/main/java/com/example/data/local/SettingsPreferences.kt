package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.senaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "senastream_settings"
)

data class PlayerPreferences(
    val defaultAspectMode: String = AspectMode.FIT,
    val bufferProfile: String = BufferProfile.BALANCED,
    val hardwareDecoding: Boolean = true,
    val autoPlayNextEpisode: Boolean = true,
    val use24HourClock: Boolean = false,
    val showDiagnosticsDefault: Boolean = false,
    val parentalEnabled: Boolean = false,
    val hasParentalPin: Boolean = false,
)

data class LastSelectionState(
    val destinationRoute: String = "home",
    val focusZone: String = FocusZone.NAV,
    val lastChannelId: Long? = null,
    val commandKeys: Map<String, String> = emptyMap(),
) {
    fun commandFor(route: String): String? = commandKeys[route]
}

object FocusZone {
    const val NAV = "NAV"
    const val CONTENT = "CONTENT"
}

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val ASPECT_MODE = stringPreferencesKey("aspect_mode")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val HW_DECODING = booleanPreferencesKey("hw_decoding")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val SHOW_DIAGNOSTICS = booleanPreferencesKey("show_diagnostics")
        val PARENTAL_ENABLED = booleanPreferencesKey("parental_enabled")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val PARENTAL_PIN_SALT = stringPreferencesKey("parental_pin_salt")

        // Persisted cursor / last-selected command memory
        val LAST_DESTINATION_ROUTE = stringPreferencesKey("last_destination_route")
        val LAST_FOCUS_ZONE = stringPreferencesKey("last_focus_zone")
        val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")

        fun commandKey(slot: String) = stringPreferencesKey("last_cmd_$slot")
    }

    private val trackedCommandSlots = listOf(
        "home",
        "live",
        "live_category",
        "guide",
        "multiview",
        "movies",
        "movies_category",
        "movies_sort",
        "series",
        "series_category",
        "series_sort",
        "search",
        "search_filter",
        "settings",
    )

    val preferencesFlow: Flow<PlayerPreferences> = context.senaDataStore.data.map { prefs ->
        PlayerPreferences(
            defaultAspectMode = prefs[Keys.ASPECT_MODE] ?: AspectMode.FIT,
            bufferProfile = prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.BALANCED,
            hardwareDecoding = prefs[Keys.HW_DECODING] ?: true,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            use24HourClock = prefs[Keys.CLOCK_24H] ?: false,
            showDiagnosticsDefault = prefs[Keys.SHOW_DIAGNOSTICS] ?: false,
            parentalEnabled = prefs[Keys.PARENTAL_ENABLED] ?: false,
            hasParentalPin = !prefs[Keys.PARENTAL_PIN_HASH].isNullOrEmpty(),
        )
    }

    val lastSelectionFlow: Flow<LastSelectionState> = context.senaDataStore.data.map { prefs ->
        val commands = buildMap {
            for (slot in trackedCommandSlots) {
                prefs[Keys.commandKey(slot)]?.let { value ->
                    if (value.isNotEmpty()) put(slot, value)
                }
            }
        }
        LastSelectionState(
            destinationRoute = prefs[Keys.LAST_DESTINATION_ROUTE] ?: "home",
            focusZone = prefs[Keys.LAST_FOCUS_ZONE] ?: FocusZone.NAV,
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID]?.toLongOrNull(),
            commandKeys = commands,
        )
    }

    suspend fun saveLastDestination(route: String, focusZone: String) {
        context.senaDataStore.edit {
            it[Keys.LAST_DESTINATION_ROUTE] = route
            it[Keys.LAST_FOCUS_ZONE] = focusZone
        }
    }

    suspend fun saveLastFocusZone(focusZone: String) {
        context.senaDataStore.edit {
            it[Keys.LAST_FOCUS_ZONE] = focusZone
        }
    }

    suspend fun saveLastCommand(slot: String, commandKey: String, destinationRoute: String? = null, focusZone: String? = null) {
        context.senaDataStore.edit {
            it[Keys.commandKey(slot)] = commandKey
            if (destinationRoute != null) it[Keys.LAST_DESTINATION_ROUTE] = destinationRoute
            if (focusZone != null) it[Keys.LAST_FOCUS_ZONE] = focusZone
        }
    }

    suspend fun saveLastChannelId(channelId: Long) {
        context.senaDataStore.edit {
            it[Keys.LAST_CHANNEL_ID] = channelId.toString()
        }
    }

    suspend fun setAspectMode(mode: String) {
        context.senaDataStore.edit { it[Keys.ASPECT_MODE] = mode }
    }

    suspend fun setBufferProfile(profile: String) {
        context.senaDataStore.edit { it[Keys.BUFFER_PROFILE] = profile }
    }

    suspend fun setHardwareDecoding(enabled: Boolean) {
        context.senaDataStore.edit { it[Keys.HW_DECODING] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.senaDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setClock24Hour(enabled: Boolean) {
        context.senaDataStore.edit { it[Keys.CLOCK_24H] = enabled }
    }

    suspend fun setShowDiagnosticsDefault(enabled: Boolean) {
        context.senaDataStore.edit { it[Keys.SHOW_DIAGNOSTICS] = enabled }
    }

    suspend fun setParentalEnabled(enabled: Boolean) {
        context.senaDataStore.edit { it[Keys.PARENTAL_ENABLED] = enabled }
    }

    suspend fun setParentalPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        context.senaDataStore.edit {
            it[Keys.PARENTAL_PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            it[Keys.PARENTAL_PIN_HASH] = hash
            it[Keys.PARENTAL_ENABLED] = true
        }
    }

    suspend fun verifyParentalPin(pin: String): Boolean {
        var result = false
        context.senaDataStore.edit { prefs ->
            val saltStr = prefs[Keys.PARENTAL_PIN_SALT] ?: return@edit
            val storedHash = prefs[Keys.PARENTAL_PIN_HASH] ?: return@edit
            val salt = Base64.decode(saltStr, Base64.NO_WRAP)
            result = hashPin(pin, salt) == storedHash
        }
        return result
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        val digest = md.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }
}
