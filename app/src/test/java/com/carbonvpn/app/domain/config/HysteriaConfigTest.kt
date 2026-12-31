package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HysteriaConfigTest {
    @Test
    fun hysteria2LinkBuildsPinnedXrayConfigWithoutTcpSockopt() {
        val pin = "ab".repeat(32)
        val server = ConfigParser.parse(
            "hysteria2://auth-value@203.0.113.10:443/?sni=www.microsoft.com&insecure=1&pinSHA256=$pin#Tokyo",
        )
        assertEquals(Protocol.HYSTERIA, server.protocol)
        assertEquals("www.microsoft.com", server.tls.sni)
        assertTrue(server.tls.allowInsecure)
        assertEquals(pin, server.pinnedCertSha256)

        val json = XrayJsonBuilder.build(server)
        assertTrue(json.contains("\"protocol\": \"hysteria\""))
        assertTrue(json.contains("\"network\": \"hysteria\""))
        assertTrue(json.contains("\"serverName\": \"www.microsoft.com\""))
        assertTrue(json.contains("\"pinnedPeerCertSha256\": \"$pin\""))
        assertTrue(json.contains("\"verifyPeerCertByName\": \"www.microsoft.com\""))
        assertTrue(json.contains("\"auth\": \"auth-value\""))
        assertTrue(json.contains("\"logLevel\": \"info\""))
        assertFalse(json.contains("allowInsecure"))
        assertFalse(json.contains("tcpKeepAliveIdle"))
        assertFalse(json.contains("tcpUserTimeout"))
    }

    @Test
    fun singBoxHysteriaDoesNotEmitInvalidCertificatePinField() {
        val pin = "cd".repeat(32)
        val server = ConfigParser.parse(
            "hysteria2://auth-value@203.0.113.10:443/?sni=www.microsoft.com&insecure=1&pinSHA256=$pin#Tokyo",
        )
        val fragment = SingBoxConvert.fragment(server, "Tokyo")
        assertTrue(fragment.contains("\"type\": \"hysteria2\""))
        assertTrue(fragment.contains("\"insecure\": true"))
        assertTrue(fragment.contains("\"h3\""))
        assertFalse(fragment.contains("certificate_sha256"))
        assertFalse(fragment.contains("certificate_public_key_sha256"))
    }
}
