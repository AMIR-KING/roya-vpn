package com.carbonvpn.app.domain.config

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * roya:// deep links (vc172). Payload carries every server field of
 * the profile plus its raw config payload. Public links carry a
 * SHA-256 checksum (tamper-evident); protected links encrypt the
 * whole payload with AES-256-GCM under a password-derived key
 * (PBKDF2-HmacSHA256) and carry an HMAC-SHA256 signature, so they
 * cannot be read or altered without the password. Expiry and the
 * auto-connect flag are inside the signed/encrypted body. Secrets
 * are never logged by callers; errors are specific Persian texts.
 */
object RoyaLink {
    class LinkException(message: String) : Exception(message)

    data class Decoded(
        val name: String,
        val protocol: String,
        val address: String,
        val port: Int,
        val transport: String,
        val countryCode: String,
        val payload: String,
        val expiresAt: Long,
        val autoConnect: Boolean,
        val protected: Boolean,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val random = SecureRandom()

    private fun b64url(bytes: ByteArray): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun unb64url(text: String): ByteArray =
        java.util.Base64.getUrlDecoder().decode(text.trim())

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray())
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    private fun hmacHex(key: ByteArray, text: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(text.encodeToByteArray())
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun isRoyaLink(text: String): Boolean =
        text.trim().startsWith("roya://import", ignoreCase = true)

    fun build(
        profile: VpnProfile,
        expiresAt: Long,
        autoConnect: Boolean,
        password: String = "",
    ): String {
        val payload = profile.rawPayload()
            ?: throw LinkException("این سرور قابل اشتراک‌گذاری با لینک roya نیست (حسابی/داخلی است)")
        val body = buildJsonObject {
            put("v", 1)
            put("name", profile.name)
            put("protocol", profile.protocol)
            put("address", profile.address)
            put("port", profile.port)
            put("transport", profile.transportLabel)
            put("country", profile.countryCode.orEmpty())
            put("payload", payload)
            put("exp", expiresAt)
            put("auto", if (autoConnect) 1 else 0)
        }.toString()
        return if (password.isBlank()) {
            val envelope = buildJsonObject {
                put("prot", 0)
                put("body", body)
                put("chk", sha256Hex("roya1|$body"))
            }.toString()
            "roya://import?d=" + b64url(envelope.encodeToByteArray())
        } else {
            val salt = ByteArray(16).also { random.nextBytes(it) }
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            val cipherText = cipher.doFinal(body.encodeToByteArray())
            val envelope = buildJsonObject {
                put("prot", 1)
                put("salt", b64url(salt))
                put("iv", b64url(iv))
                put("body", b64url(cipherText))
                put("sig", hmacHex(key, "roya1|" + b64url(cipherText)))
            }.toString()
            "roya://import?d=" + b64url(envelope.encodeToByteArray())
        }
    }

    /** True when the link is password-protected (UI must ask first). */
    fun needsPassword(text: String): Boolean = runCatching {
        val envelope = envelopeOf(text)
        (envelope["prot"]?.jsonPrimitive?.intOrNull ?: 0) == 1
    }.getOrDefault(false)

    private fun envelopeOf(text: String): JsonObject {
        val trimmed = text.trim()
        if (!isRoyaLink(trimmed)) throw LinkException("این لینک roya نیست")
        val d = trimmed.substringAfter("d=", "").substringBefore('&').substringBefore('#')
        if (d.isBlank()) throw LinkException("لینک roya ناقص است؛ بخش داده ندارد")
        val raw = runCatching { unb64url(d).decodeToString() }.getOrNull()
            ?: throw LinkException("لینک roya خراب است؛ داده‌اش خوانده نمی‌شود")
        return runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: throw LinkException("لینک roya خراب است؛ ساختارش درست نیست")
    }

    fun decode(text: String, password: String = "", nowMillis: Long = System.currentTimeMillis()): Decoded {
        val envelope = envelopeOf(text)
        val prot = envelope["prot"]?.jsonPrimitive?.intOrNull ?: 0
        val bodyText: String
        if (prot == 1) {
            if (password.isBlank()) throw LinkException("این لینک محافظت‌شده است؛ رمز آن را وارد کن")
            val salt = runCatching { unb64url(envelope["salt"]?.jsonPrimitive?.contentOrNull.orEmpty()) }.getOrNull()
                ?: throw LinkException("لینک roya دست‌کاری شده؛ امضایش معتبر نیست")
            val iv = runCatching { unb64url(envelope["iv"]?.jsonPrimitive?.contentOrNull.orEmpty()) }.getOrNull()
                ?: throw LinkException("لینک roya دست‌کاری شده؛ امضایش معتبر نیست")
            val cipherB64 = envelope["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val key = deriveKey(password, salt)
            val sig = envelope["sig"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (!MessageDigest.isEqual(
                    hmacHex(key, "roya1|$cipherB64").encodeToByteArray(),
                    sig.encodeToByteArray(),
                )
            ) throw LinkException("رمز لینک اشتباه است یا لینک دست‌کاری شده؛ امضا تأیید نشد")
            bodyText = runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
                cipher.doFinal(unb64url(cipherB64)).decodeToString()
            }.getOrNull() ?: throw LinkException("رمز لینک اشتباه است یا لینک دست‌کاری شده؛ باز نشد")
        } else {
            bodyText = envelope["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val chk = envelope["chk"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (bodyText.isBlank() || !MessageDigest.isEqual(
                    sha256Hex("roya1|$bodyText").encodeToByteArray(),
                    chk.encodeToByteArray(),
                )
            ) throw LinkException("لینک roya دست‌کاری شده؛ checksum آن درست نیست")
        }
        val body = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
            ?: throw LinkException("لینک roya خراب است؛ محتوایش خوانده نمی‌شود")
        fun s(k: String) = body[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        val exp = body["exp"]?.jsonPrimitive?.longOrNull ?: 0L
        if (exp in 1..nowMillis) throw LinkException("این لینک roya منقضی شده است؛ از فرستنده لینک تازه بگیر")
        val payload = s("payload")
        if (payload.isBlank()) throw LinkException("لینک roya کانفیگی ندارد")
        return Decoded(
            name = s("name"), protocol = s("protocol"), address = s("address"),
            port = body["port"]?.jsonPrimitive?.intOrNull ?: 0,
            transport = s("transport"), countryCode = s("country"),
            payload = payload, expiresAt = exp,
            autoConnect = (body["auto"]?.jsonPrimitive?.intOrNull ?: 0) == 1,
            protected = prot == 1,
        )
    }
}
