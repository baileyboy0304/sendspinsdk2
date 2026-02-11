package com.mph070770.sendspinsdk2.network

class SendspinClientUrlNormalizationTest {
    @Test
    fun `adds default ws scheme and sendspin path`() {
        val normalized = SendspinClient.normalizeToOkHttpWebSocketUrl("192.168.1.50:8928")
            .getOrThrow()

        assertEquals("http://192.168.1.50:8928/sendspin", normalized)
    }

    @Test
    fun `converts wss scheme to https for okhttp websocket request`() {
        val normalized = SendspinClient.normalizeToOkHttpWebSocketUrl("wss://demo.local/sendspin")
            .getOrThrow()

        assertEquals("https://demo.local/sendspin", normalized)
    }

    @Test
    fun `rejects unsupported schemes`() {
        val result = SendspinClient.normalizeToOkHttpWebSocketUrl("ftp://example.com/file")

        assertTrue(result.isFailure)
    }
}