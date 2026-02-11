package com.mph070770.sendspinsdk2.network

import org.junit.Assert.assertEquals
import org.junit.Test

class SendspinProtocolTest {
    @Test
    fun `decodes volume command`() {
        val json = """{"type":"server_command","payload":{"command":"volume","volume":22}}"""
        val envelope = SendspinJson.json.decodeFromString(ServerCommandEnvelope.serializer(), json)
        assertEquals("server_command", envelope.type)
        assertEquals(22, envelope.payload?.volume)
    }
}
