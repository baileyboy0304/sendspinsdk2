package com.mph070770.sendspinsdk2.network

import com.mph070770.sendspinsdk2.audio.AudioPlaybackEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

enum class ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

class SendspinClient(
    private val audioEngine: AudioPlaybackEngine,
) {
    private val httpClient = OkHttpClient()
    private var socket: WebSocket? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    fun connect(
        url: String,
        hello: ClientHello,
        onServerCommand: (ServerCommandPayload) -> Unit,
        onConnectionIssue: (String) -> Unit = {},
    ): Result<Unit> {
        val requestUrl = normalizeToOkHttpWebSocketUrl(url)
            .getOrElse {
                _connectionState.value = ConnectionState.DISCONNECTED
                return Result.failure(it)
            }

        return runCatching {
            _connectionState.value = ConnectionState.CONNECTING
            val request = Request.Builder().url(requestUrl).build()
            socket = httpClient.newWebSocket(
                request,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        _connectionState.value = ConnectionState.CONNECTED
                        onConnectionIssue("")
                        webSocket.send(SendspinJson.json.encodeToString(ClientHello.serializer(), hello))
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        runCatching {
                            val element = SendspinJson.json.parseToJsonElement(text)
                            val envelope = SendspinJson.json.decodeFromJsonElement<ServerCommandEnvelope>(element)
                            if (envelope.type == "server_command" && envelope.payload != null) {
                                onServerCommand(envelope.payload)
                            }
                            if (envelope.type == "stream_start") {
                                audioEngine.clear()
                            }
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        audioEngine.playPcmChunk(bytes.toByteArray())
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        _connectionState.value = ConnectionState.DISCONNECTED
                        onConnectionIssue(t.message ?: "Connection failed")
                    }

                    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                        _connectionState.value = ConnectionState.DISCONNECTED
                        if (reason.isNotBlank()) {
                            onConnectionIssue(reason)
                        }
                        webSocket.close(code, reason)
                    }
                },
            )
        }
    }

    fun disconnect() {
        socket?.close(1000, "client disconnect")
        socket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    companion object {
        fun normalizeToOkHttpWebSocketUrl(rawUrl: String): Result<String> {
            return runCatching {
                val trimmed = rawUrl.trim()
                require(trimmed.isNotEmpty()) { "Server URL is empty" }

                val withScheme = if ("://" in trimmed) trimmed else "ws://$trimmed"
                val uri = java.net.URI(withScheme)
                val scheme = (uri.scheme ?: "ws").lowercase()
                val host = uri.host ?: throw IllegalArgumentException("Missing host in URL")
                val port = if (uri.port > 0) ":${uri.port}" else ""
                val path = uri.path.takeUnless { it.isNullOrBlank() } ?: "/sendspin"
                val normalizedPath = if (path.startsWith('/')) path else "/$path"
                val query = uri.rawQuery?.let { "?$it" } ?: ""

                val okHttpScheme = when (scheme) {
                    "ws", "http" -> "http"
                    "wss", "https" -> "https"
                    else -> throw IllegalArgumentException("Unsupported URL scheme: $scheme")
                }

                "$okHttpScheme://$host$port$normalizedPath$query"
            }
        }
    }
}
