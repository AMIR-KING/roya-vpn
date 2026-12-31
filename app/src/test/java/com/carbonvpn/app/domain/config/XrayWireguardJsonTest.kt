package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Test

class XrayWireguardJsonTest {
    @Test
    fun xrayWireguardJsonImportsToOfficialWgProfile() {
        val key = "A".repeat(43) + "="
        val json = """[{"tag":"WG WARP","protocol":"wireguard","settings":{"secretKey":"$key","address":["172.16.0.2/32"],"peers":[{"publicKey":"$key","endpoint":"example.invalid:2408","allowedIPs":["0.0.0.0/0"],"keepAlive":25,"reserved":[1,2,3]}],"mtu":1280,"remoteDNS":["1.1.1.1"]}}]"""
        val servers = XrayJsonBuilder.awgServersOf(json)
        assertEquals(1, servers.size)
        assertEquals(Protocol.WIREGUARD, servers.first().protocol)
        assertEquals(listOf("1.1.1.1"), servers.first().dnsServers)
        assertEquals("1,2,3", servers.first().reserved)
        assertEquals(1280, servers.first().wireguardMtu)
        assertEquals(25, servers.first().wireguardKeepalive)
    }
}
