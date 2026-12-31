package com.carbonvpn.app.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnFileImportTest {
    @Test
    fun vpnFileExtractsAmneziaLink() {
        assertTrue(ConfigDecryptor.isSupportedName("fixture.vpn"))
        val link = "vpn://AAAAfixture"
        assertEquals(link, ConfigDecryptor.extract(link.encodeToByteArray()))
    }
}
