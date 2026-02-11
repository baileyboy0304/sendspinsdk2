package com.mph070770.sendspinsdk2.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sendspin-settings")

data class SendspinSettings(
    val playerVolume: Int = 50,
    val playerMuted: Boolean = false,
    val staticDelayMs: Double = 0.0,
    val lastServerUrl: String = "",
    val clientName: String = "Android Player",
    val clientId: String = "sendspin-android",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val volume = intPreferencesKey("player_volume")
        val muted = booleanPreferencesKey("player_muted")
        val delay = doublePreferencesKey("static_delay_ms")
        val url = stringPreferencesKey("last_server_url")
        val name = stringPreferencesKey("name")
        val id = stringPreferencesKey("client_id")
    }

    val settings: Flow<SendspinSettings> = context.dataStore.data.map { prefs ->
        SendspinSettings(
            playerVolume = prefs[Keys.volume] ?: 50,
            playerMuted = prefs[Keys.muted] ?: false,
            staticDelayMs = prefs[Keys.delay] ?: 0.0,
            lastServerUrl = prefs[Keys.url] ?: "",
            clientName = prefs[Keys.name] ?: "Android Player",
            clientId = prefs[Keys.id] ?: "sendspin-android",
        )
    }

    suspend fun update(transform: (SendspinSettings) -> SendspinSettings) {
        context.dataStore.edit { prefs ->
            val current = SendspinSettings(
                playerVolume = prefs[Keys.volume] ?: 50,
                playerMuted = prefs[Keys.muted] ?: false,
                staticDelayMs = prefs[Keys.delay] ?: 0.0,
                lastServerUrl = prefs[Keys.url] ?: "",
                clientName = prefs[Keys.name] ?: "Android Player",
                clientId = prefs[Keys.id] ?: "sendspin-android",
            )
            val updated = transform(current)
            prefs[Keys.volume] = updated.playerVolume
            prefs[Keys.muted] = updated.playerMuted
            prefs[Keys.delay] = updated.staticDelayMs
            prefs[Keys.url] = updated.lastServerUrl
            prefs[Keys.name] = updated.clientName
            prefs[Keys.id] = updated.clientId
        }
    }
}
