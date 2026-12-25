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
    }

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
