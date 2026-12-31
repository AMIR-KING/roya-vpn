package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MihomoConfigBuilderTest {
    @Test
    fun preservesYamlAndOverridesLocalInbound() {
        val yaml = """
            mixed-port: 7890
            tun:
              enable: true
            listeners:
              - name: unsafe
                type: socks
                port: 1080
            proxies:
              - name: sample
                type: wireguard
                server: example.com
                port: 51820
                ip: 172.16.0.2
                private-key: dummy
                public-key: dummy
                amnezia-wg-option:
                  jc: 4
            proxy-groups:
              - name: AUTO
                type: select
                proxies: [sample]
            rules:
              - MATCH,AUTO
        """.trimIndent()

        val json = MihomoConfigBuilder.build(yaml, 10895, 10896, "secret", enableIpv6 = false)

        assertTrue(json.contains("\"mixed-port\":10895"))
        assertTrue(json.contains("\"tun\":{\"enable\":false}"))
        assertTrue(json.contains("\"proxy-groups\""))
        assertTrue(json.contains("\"rules\""))
        assertTrue(json.contains("\"amnezia-wg-option\""))
        assertFalse(json.contains("\"listeners\""))
        assertEquals(true, json.contains("\"external-controller\":\"127.0.0.1:10896\""))
    }
}
