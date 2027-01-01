package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherPsiphonChainTest {
    @Test
    fun wgBalancedV4PsiphonChainDirectUsUsesCoreFlags() {
        val args = AetherCommand.args(
            AetherSettings(
                protocol = "wg",
                scan = "balanced",
                ipVersion = "v4",
                psiphonChain = "warp-psiphon",
                psiphonMode = "direct",
                psiphonRegion = "US",
            ),
            socksPort = 10819,
        )
        assertTrue(args.containsAll(listOf("--wg", "--scan", "balanced", "-4", "--psiphon", "--psiphon-mode", "direct", "--psiphon-region", "US")))
        assertFalse(args.contains("--fragment"))
        assertFalse(args.contains("--masque-sni"))
        assertFalse(args.contains("--exit-loc"))
        assertEquals("127.0.0.1:10819", args[args.indexOf("--bind") + 1])
    }
}
