package com.mph070770.sendspinsdk2.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ClientHello(
    @SerialName("type") val type: String = "client_hello",
    @SerialName("client_id") val clientId: String,
    @SerialName("client_name") val clientName: String,
    val roles: List<String> = listOf("player"),
    @SerialName("static_delay_ms") val staticDelayMs: Double = 0.0,
)

@Serializable
data class ServerCommandEnvelope(
    @SerialName("type") val type: String,
    @SerialName("payload") val payload: ServerCommandPayload? = null,
)

@Serializable
data class ServerCommandPayload(
    @SerialName("command") val command: String,
    @SerialName("volume") val volume: Int? = null,
    @SerialName("mute") val mute: Boolean? = null,
)

object SendspinJson {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
}
