package com.carbonvpn.app.platform

import java.security.MessageDigest

internal actual fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

internal actual fun md5(data: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(data)
