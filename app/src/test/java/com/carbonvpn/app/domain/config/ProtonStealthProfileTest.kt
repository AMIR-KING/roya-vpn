package com.carbonvpn.app.domain.config

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtonStealthProfileTest {
    @Test
    fun stealthProfileRoundTripsWithoutAccountKeyAndIsNotShareable() {
        val settings = ProtonStealthProfile(
            endpoint = "nl-free-01.protonvpn.net",
            publicKey = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
            serverName = "nl-free-01.protonvpn.net",
            countryCode = "NL",
        )
        val decoded = Json.decodeFromString(ProtonStealthProfile.serializer(), Json.encodeToString(ProtonStealthProfile.serializer(), settings))
        assertEquals(settings, decoded)

        val profile = VpnProfile.fromProtonStealth(settings, "id", 1L, "Proton Stealth NL")
        assertTrue(profile.isProtonStealth)
        assertEquals(443, profile.port)
        assertEquals("Proton Stealth", profile.engineLabel)
        assertNull(profile.rawPayload())
    }
}
