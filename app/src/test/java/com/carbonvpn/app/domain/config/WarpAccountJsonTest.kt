package com.carbonvpn.app.domain.config

import com.carbonvpn.app.data.net.WarpMasque
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarpAccountJsonTest {
    @Test
    fun warpAccountJsonBuildsMasqueH2WithDns() {
        val json = """{"access_token":"x","endpoint_h2_v4":"203.0.113.2","endpoint_v4":"203.0.113.3","endpoint_pub_key":"-----BEGIN PUBLIC KEY-----\nAAAA\n-----END PUBLIC KEY-----","id":"x","ipv4":"172.16.0.2","ipv6":"fd00::2","private_key":"AAAA"}"""
        val servers = WarpMasque.serversFromAccountJson(json)!!
        assertEquals(Protocol.MASQUE, servers.first().protocol)
        assertEquals("h2", servers.first().tls.alpn)
        assertEquals(listOf("1.1.1.1", "1.0.0.1"), servers.first().dnsServers)
        assertTrue(servers.first().localAddresses.isNotEmpty())
    }
}
