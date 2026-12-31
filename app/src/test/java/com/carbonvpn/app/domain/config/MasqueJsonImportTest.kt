package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MasqueJsonImportTest {
    @Test
    fun threeXuiMasqueArrayImportsToMasqueProfile() {
        val json = """[{"tag":"fixture","protocol":"masque","settings":{"address":"203.0.113.2","port":443,"remoteDNS":["1.1.1.1"]},"streamSettings":{"method":"masque","security":"tls","tlsSettings":{"serverName":"consumer-masque.cloudflareclient.com","alpn":["h2"]},"masqueSettings":{"warp":{"privateKey":"AAAA","publicKey":"BBBB","address":["172.16.0.2"]}}}}]"""
        val servers = XrayJsonBuilder.masqueServersOf(json)
        assertEquals(1, servers.size)
        assertEquals(Protocol.MASQUE, servers.first().protocol)
        assertEquals("h2", servers.first().tls.alpn)
        assertEquals(listOf("1.1.1.1"), servers.first().dnsServers)
        val roundtrip = ConfigParser.parse(ShareLink.build(servers.first()))
        assertEquals(Protocol.MASQUE, roundtrip.protocol)
        assertTrue(roundtrip.secretKey.isNotBlank())
    }
}
