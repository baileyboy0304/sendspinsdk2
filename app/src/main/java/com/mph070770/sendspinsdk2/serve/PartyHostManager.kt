package com.mph070770.sendspinsdk2.serve

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Android equivalent of `sendspin serve`.
 *
 * This class intentionally keeps hosting as a clear extension point because transcoding and
 * source rebroadcasting on Android depends on app-specific media stack choices (Media3, FFmpeg,
 * or platform decoder APIs). The project skeleton wires this mode into UI/settings so behavior
 * can be expanded without changing the rest of the app architecture.
 */
class PartyHostManager {
    private val _status = MutableStateFlow("Idle")
    val status: StateFlow<String> = _status

    fun start(source: String, demo: Boolean) {
        _status.value = if (demo) {
            "Demo mode requested (map to built-in stream URL)"
        } else {
            "Hosting source: $source"
        }
    }

    fun stop() {
        _status.value = "Idle"
    }
}
