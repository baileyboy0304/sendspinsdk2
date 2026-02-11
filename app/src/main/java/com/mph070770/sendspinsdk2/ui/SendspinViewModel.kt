package com.mph070770.sendspinsdk2.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mph070770.sendspinsdk2.audio.AudioPlaybackEngine
import com.mph070770.sendspinsdk2.data.SendspinSettings
import com.mph070770.sendspinsdk2.data.SettingsRepository
import com.mph070770.sendspinsdk2.discovery.DiscoveredService
import com.mph070770.sendspinsdk2.discovery.DiscoveryManager
import com.mph070770.sendspinsdk2.network.ClientHello
import com.mph070770.sendspinsdk2.network.ConnectionState
import com.mph070770.sendspinsdk2.network.SendspinClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SendspinUiState(
    val settings: SendspinSettings = SendspinSettings(),
    val discoveredServers: List<DiscoveredService> = emptyList(),
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val statusMessage: String? = null,
)

class SendspinViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val discoveryManager = DiscoveryManager(application)
    private val audioEngine = AudioPlaybackEngine().apply { configure() }
    private val sendspinClient = SendspinClient(audioEngine)

    private val _uiState = MutableStateFlow(SendspinUiState())
    val uiState: StateFlow<SendspinUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            sendspinClient.connectionState.collect { connection ->
                _uiState.update { it.copy(connectionState = connection) }
            }
        }
        viewModelScope.launch {
            discoveryManager.discoverSendspinServers().collect { servers ->
                _uiState.update { it.copy(discoveredServers = servers) }
            }
        }
    }

    fun connect(url: String) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(lastServerUrl = url) }
        }
        val settings = _uiState.value.settings
        val result = sendspinClient.connect(
            url = url,
            hello = ClientHello(
                clientId = settings.clientId,
                clientName = settings.clientName,
                staticDelayMs = settings.staticDelayMs,
            ),
            onServerCommand = { command ->
                when (command.command) {
                    "volume" -> {
                        val volume = command.volume ?: return@connect
                        audioEngine.setVolume(volume, _uiState.value.settings.playerMuted)
                        viewModelScope.launch {
                            settingsRepository.update { current -> current.copy(playerVolume = volume) }
                        }
                    }

                    "mute" -> {
                        val muted = command.mute ?: return@connect
                        audioEngine.setVolume(_uiState.value.settings.playerVolume, muted)
                        viewModelScope.launch {
                            settingsRepository.update { current -> current.copy(playerMuted = muted) }
                        }
                    }
                }
            },
            onConnectionIssue = { issue ->
                _uiState.update {
                    it.copy(statusMessage = issue.ifBlank { null })
                }
            },
        )

        _uiState.update {
            it.copy(statusMessage = result.exceptionOrNull()?.message)
        }
    }

    fun disconnect() {
        sendspinClient.disconnect()
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setVolume(volume: Int) {
        audioEngine.setVolume(volume, _uiState.value.settings.playerMuted)
        viewModelScope.launch {
            settingsRepository.update { it.copy(playerVolume = volume.coerceIn(0, 100)) }
        }
    }

    fun setMuted(muted: Boolean) {
        audioEngine.setVolume(_uiState.value.settings.playerVolume, muted)
        viewModelScope.launch {
            settingsRepository.update { it.copy(playerMuted = muted) }
        }
    }

    override fun onCleared() {
        sendspinClient.disconnect()
        audioEngine.stop()
        super.onCleared()
    }
}
