package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClashAwgYamlTest {
    @Test
    fun mihomoYamlAwgPreservesDnsAnd31Fields() {
        val key = "A".repeat(43) + "="
        val yaml = """
            proxies:
              - name: fixture
                type: wireguard
                private-key: $key
                ip: 172.16.0.2
                peers:
                  - server: example.invalid
                    port: 500
                    public-key: $key
                    allowed-ips: ['0.0.0.0/0']
                    persistent-keepalive: 25
                amnezia-wg-option:
                  version: 3
                  jc: 6
                  jmin: 10
                  jmax: 50
                  s1: 0
                  s2: 0
                  h1: 1
                  h2: 2
                  h3: 3
                  h4: 4
                  i1: <b 0xc1000001>
                  content-padding-addition: 16-128
                  random-trailers: true
                udp: true
                remote-dns-resolve: true
                dns: ['1.1.1.1', '1.0.0.1']
        """.trimIndent()
        val item = ClashYaml.parse(yaml).single() as ClashYaml.Link
        assertTrue(item.link.startsWith("awg://"))
        val server = ConfigParser.parse(item.link)
        assertEquals(Protocol.AMNEZIAWG, server.protocol)
        assertEquals(listOf("1.1.1.1", "1.0.0.1"), server.dnsServers)
        assertEquals(listOf("0.0.0.0/0"), server.allowedIps)
        assertEquals(25, server.wireguardKeepalive)
        assertEquals("6", server.awg["jc"])
        assertEquals("<b 0xc1000001>", server.awg["i1"])
        assertEquals("16-128", server.awg["content_padding_addition"])
        assertEquals("true", server.awg["random_trailers"])
    }
}
