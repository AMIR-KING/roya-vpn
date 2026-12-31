package com.carbonvpn.app.data.net

import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.core.LogSource
import com.carbonvpn.app.core.VpnManager
import com.carbonvpn.app.domain.model.ConnectionState

/**
 * Shared route + failure-stage policy for account APIs (Proton,
 * Windscribe), vc95.
 *
 * Root cause of the repeated "network/TLS error": while a VPN was
 * connected the API call first tried the tunnel SOCKS inbound through
 * HttpURLConnection, which resolves the API hostname locally (filtered
 * DNS) before the SOCKS connect, and then silently fell back to a
 * direct connection that bypasses the app's own VPN entirely (the app
 * is excluded from its own tunnel). The final error therefore said
 * nothing about which route or stage actually failed.
 *
 * Now: when connected with a SOCKS inbound, the API goes through the
 * tunnel only (raw SOCKS with remote DNS, TLS verification on) and
 * never bypasses it. When connected without a SOCKS inbound, the call
 * is direct by necessity, that is logged, and the user is told to
 * connect with Psiphon first. Every transport failure logs the
 * exception class, message, API host, route and failing stage
 * (DNS/TCP/TLS/HTTP). No passwords, emails, tokens or keys are logged.
 */
internal object ApiNet {

    /** SOCKS ports to try, in order; null means direct. */
    fun routes(engine: String): List<Int?> {
        val connected = VpnManager.status.value.state == ConnectionState.Connected
        val socks = VpnManager.activeSocksPort
        return when {
            connected && socks != null -> {
                LogBus.log(LogSource.App, 'I', "ROYA-LOG $engine: API route=tunnel-socks, then direct+DoH fallback")
                listOf(socks, null)
            }
            connected -> {
                LogBus.log(
                    LogSource.App, 'W',
                    "ROYA-LOG $engine: VPN connected without a SOCKS inbound; API would bypass it, " +
                        "suggesting Psiphon first",
                )
                listOf(null)
            }
            else -> listOf(null)
        }
    }

    fun stageOf(t: Throwable): String {
        val name = t.javaClass.name
        val message = t.message.orEmpty()
        return when {
            name.contains("UnknownHost") || message.contains("Unable to resolve host", true) -> "DNS"
            name.contains("SSL") || name.contains("Certificate") ||
                message.contains("handshake", true) || message.contains("TLS", true) -> "TLS"
            name.contains("ConnectException") || name.contains("SocketTimeout") ||
                name.contains("SocketException") || message.contains("timed out", true) ||
                message.contains("SOCKS", true) -> "TCP"
            else -> "HTTP"
        }
    }

    fun logFailure(engine: String, method: String, host: String, route: String, t: Throwable) {
        LogBus.log(
            LogSource.App, 'E',
            "ROYA-LOG $engine: $method host=$host route=$route stage=${stageOf(t)} " +
                "error=${t.javaClass.simpleName}: ${t.message}",
        )
    }

    /** Persian, user-facing transport failure with the real stage/host. */
    fun failureMessage(engine: String, host: String, last: Throwable?): String {
        val stage = last?.let { stageOf(it) } ?: "HTTP"
        val connectedNoSocks = VpnManager.status.value.state == ConnectionState.Connected &&
            VpnManager.activeSocksPort == null
        val hint = if (connectedNoSocks) {
            " این موتور راه ورود SOCKS ندارد و درخواست API از VPN رد نمی‌شود؛ اول با سایفون وصل شو، بعد دوباره تلاش کن."
        } else {
            " اگر بدون VPN وصل نمی‌شود، اول با سایفون وصل شو، بعد دوباره تلاش کن."
        }
        return "به سرور $engine وصل نشد (خطای شبکه/TLS، مرحله $stage، میزبان $host).$hint"
    }
}
