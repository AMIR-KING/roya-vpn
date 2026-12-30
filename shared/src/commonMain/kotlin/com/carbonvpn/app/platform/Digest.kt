package com.carbonvpn.app.platform

internal expect fun sha256(data: ByteArray): ByteArray

internal expect fun md5(data: ByteArray): ByteArray
