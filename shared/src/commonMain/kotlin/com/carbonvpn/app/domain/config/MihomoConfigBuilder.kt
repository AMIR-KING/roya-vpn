package com.carbonvpn.app.domain.config

import com.carbonvpn.app.platform.parseYaml
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Builds the runtime config for the bundled official Mihomo core.
 *
 * The user's complete YAML is preserved (proxies, proxy-groups, rules and
 * providers). Only local inbound/controller/DNS safety fields are overridden:
 * Roya's existing VpnService TUN + hev bridge carries device traffic to
 * Mihomo's loopback mixed port, so Mihomo's own TUN must stay disabled.
 */
object MihomoConfigBuilder {
    fun build(
        yaml: String,
        mixedPort: Int,
        controllerPort: Int,
        secret: String,
        enableIpv6: Boolean,
    ): String {
        val root = parseYaml(yaml.removePrefix("\uFEFF")) as? Map<*, *>
            ?: throw IllegalArgumentException("Invalid Mihomo YAML: root is not a map")
        val out = linkedMapOf<String, JsonElement>()
        root.forEach { (key, value) ->
            val name = key?.toString() ?: return@forEach
            if (name !in REMOVED) out[name] = value.toJsonElement()
        }
        val hasRules = (root["rules"] as? List<*>)?.isNotEmpty() == true
        out["mixed-port"] = JsonPrimitive(mixedPort)
        out["bind-address"] = JsonPrimitive("127.0.0.1")
        out["allow-lan"] = JsonPrimitive(false)
        out["mode"] = JsonPrimitive(if (hasRules) "rule" else "global")
        out["log-level"] = JsonPrimitive("info")
        out["ipv6"] = JsonPrimitive(enableIpv6)
        out["tun"] = JsonObject(mapOf("enable" to JsonPrimitive(false)))
        out["external-controller"] = JsonPrimitive("127.0.0.1:$controllerPort")
        out["secret"] = JsonPrimitive(secret)
        out["profile"] = JsonObject(mapOf("store-selected" to JsonPrimitive(false)))
        out["geodata-mode"] = JsonPrimitive(true)
        out["geo-auto-update"] = JsonPrimitive(false)
        out["dns"] = JsonObject(
            mapOf(
                "enable" to JsonPrimitive(true),
                "ipv6" to JsonPrimitive(enableIpv6),
                "enhanced-mode" to JsonPrimitive("redir-host"),
                "nameserver" to JsonArray(
                    listOf(
                        JsonPrimitive("https://1.1.1.1/dns-query"),
                        JsonPrimitive("https://8.8.8.8/dns-query"),
                    ),
                ),
                "proxy-server-nameserver" to JsonArray(
                    listOf(JsonPrimitive("https://1.1.1.1/dns-query")),
                ),
                "respect-rules" to JsonPrimitive(false),
            ),
        )
        return JsonObject(out).toString()
    }

    private val REMOVED = setOf(
        "listeners", "port", "socks-port", "redir-port", "tproxy-port",
        "ss-config", "vmess-config", "tuic-server", "authentication",
        "external-ui", "external-ui-url", "external-controller-tls",
    )

    private fun Any?.toJsonElement(): JsonElement = when (this) {
        null -> JsonNull
        is JsonElement -> this
        is Map<*, *> -> JsonObject(
            entries.mapNotNull { (key, value) ->
                key?.toString()?.let { it to value.toJsonElement() }
            }.toMap(),
        )
        is Iterable<*> -> JsonArray(map { it.toJsonElement() })
        is Array<*> -> JsonArray(map { it.toJsonElement() })
        is Boolean -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        else -> JsonPrimitive(toString())
    }
}
