package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlainWireguardRoutingTest {
    @Test
    fun plainWireguardLinkParsesAsWireguardWithDnsReserved() {
        val key = "A".repeat(43) + "="
        val server = ConfigParser.parse(
            "wireguard://$key@example.invalid:51820?publickey=$key&address=172.16.0.2/32&dns=1.1.1.1&mtu=1280&reserved=1,2,3&allowedips=0.0.0.0/0&keepalive=25#fixture",
        )
        assertEquals(Protocol.WIREGUARD, server.protocol)
        assertTrue(server.awg.isEmpty)
        assertEquals(listOf("1.1.1.1"), server.dnsServers)
        assertEquals("1,2,3", server.reserved)
        assertEquals(1280, server.wireguardMtu)
    }
}
