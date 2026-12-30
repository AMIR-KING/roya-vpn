package com.carbonvpn.app.core

import com.carbonvpn.app.platform.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LogSource { Xray, SingBox, Tor, Psiphon, DnsTunnel, MasterDns, Ssh, OpenConnect, Ikev2, SniSpoof, Tun, App }

data class LogEntry(
    val time: Long,
    val source: LogSource,
    val level: Char,
    val text: String,
    /** Monotonic per-process sequence assigned by [LogBus.add]; 0 until added. */
    val seq: Long = 0,
)

object LogBus {
    private const val CAPACITY = 1_500 // vc63 bounded buffer

    private const val SLACK = 256

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    /** Total entries ever added this process (survives trimming/clear); drives pause badge + persistence. */
    private val _totalAdded = MutableStateFlow(0L)
    val totalAdded: StateFlow<Long> = _totalAdded.asStateFlow()

    /** Bumped on every [clear] so the disk store can wipe even if new lines arrive immediately. */
    private val _clearGeneration = MutableStateFlow(0)
    val clearGeneration: StateFlow<Int> = _clearGeneration.asStateFlow()

    var source: ((active: Boolean) -> Unit)? = null

    private var watchers = 0

    private val _ownTags = MutableStateFlow<Set<String>>(emptySet())
    val ownTags: StateFlow<Set<String>> = _ownTags.asStateFlow()

    private val ansi = Regex("\u001B\\[[0-9;]*[A-Za-z]")

    private val legacy = Regex("^([VDIWEF])/([^:\\s]+):?\\s?(.*)$", RegexOption.DOT_MATCHES_ALL)

    fun noteOwnTag(tag: String) {
        if (tag !in _ownTags.value) _ownTags.update { it + tag }
    }

    fun sourceOfTag(tag: String): LogSource = when (tag) {
        "XrayController", "FrontCore", "CoreProbe", "CoreCrash", "GoLog", "xray", "Auto-select" -> LogSource.Xray
        "sing-box", "SingBoxEngine" -> LogSource.SingBox
        "Tor", "TorController" -> LogSource.Tor
        "Psiphon" -> LogSource.Psiphon
        "DnsTunnel", "zeddns", "DesktopDns" -> LogSource.DnsTunnel
        "MasterDns", "MasterDnsController" -> LogSource.MasterDns
        "Ssh", "SSH" -> LogSource.Ssh
        "OpenConnect" -> LogSource.OpenConnect
        "Ikev2Controller", "Ikev2EventReceiver", "IKEv2" -> LogSource.Ikev2
        "SniSpoof" -> LogSource.SniSpoof
        "HevTunCore", "ZepTunCore", "tun" -> LogSource.Tun
        else -> LogSource.App
    }

    fun log(source: LogSource, level: Char, text: String, time: Long = currentTimeMillis()) {
        add(listOf(LogEntry(time, source, level, clean(text))))
    }

    fun append(line: String) {
        val m = legacy.find(line.trim())
        if (m == null) {
            log(LogSource.App, 'I', line)
            return
        }
        val (level, tag, rest) = m.destructured
        log(sourceOfTag(tag.trimEnd(':')), level.first(), rest.ifBlank { line })
    }

    fun add(newEntries: List<LogEntry>) {
        if (newEntries.isEmpty()) return
        synchronized(this) { addLocked(newEntries) }
    }

    private val seenNotices = mutableSetOf<String>()

    private fun addLocked(newEntriesIn: List<LogEntry>) {
        // Dedupe repeated engine notices (Xray migration/params every ping).
        val newEntries = newEntriesIn.filter { e ->
            val notice = e.source == LogSource.Xray &&
                ("migration" in e.text.lowercase() || "NetworkLatencyMultiplier" in e.text || "applied" in e.text.lowercase() || "closed pipe" in e.text.lowercase() || "use of closed network connection" in e.text.lowercase() || "core: Xray" in e.text || "CONNECT-IP" in e.text || "no recent network activity" in e.text)
            if (!notice) true else seenNotices.add(clean(e.text).lowercase().replace(Regex("[0-9]+"),"#"))
        }
        if (newEntries.isEmpty()) return
        // Assign sequences first so persistence/pause never rely on list size
        // (size stops growing at the capacity cap and shrinks on trim).
        val base = _totalAdded.value
        val stamped = newEntries.mapIndexed { i, e -> e.copy(seq = if (e.seq == 0L) base + i + 1 else e.seq, text = clean(e.text)) }
        _totalAdded.value = maxOf(base + stamped.size, stamped.maxOf { it.seq })
        _entries.update { prev ->
            val incoming = stamped.sortedBy { it.time }
            val merged = if (prev.isEmpty() || incoming.first().time >= prev.last().time) {
                prev + incoming
            } else {
                merge(prev, incoming)
            }
            if (merged.size > CAPACITY + SLACK) merged.subList(merged.size - CAPACITY, merged.size) else merged
        }
    }

    private fun merge(a: List<LogEntry>, b: List<LogEntry>): List<LogEntry> {
        val out = ArrayList<LogEntry>(a.size + b.size)
        var i = 0
        var j = 0
        while (i < a.size || j < b.size) {
            when {
                j >= b.size -> out += a[i++]
                i >= a.size -> out += b[j++]
                b[j].time < a[i].time -> out += b[j++]
                else -> out += a[i++]
            }
        }
        return out
    }

    private val secretPatterns = listOf(
        Regex("""(?i)(private[_-]?key|public[_-]?key|password|passwd|token|secret|access[_-]?key|psk|preshared[_-]?key)(\s*[:=]\s*)\S+"""),
        Regex("""(?i)(vpn|vless|vmess|trojan|ss|awg|wireguard|masque)://\S+"""),
        Regex("""[A-Za-z0-9+/]{40,}={0,2}"""),
        Regex("""(?i)(device[_-]?id|identity|install[_-]?id)(\s*[:=]\s*)\S+"""),
        Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""),
        Regex("""\b(?:[0-9a-fA-F]{1,4}:){2,7}[0-9a-fA-F]{1,4}\b"""),
    )

    /** Never log secrets: keys/passwords/tokens/links are redacted centrally. */
    fun clean(text: String): String {
        var out = ansi.replace(text, "").trimEnd().take(600)
        out = secretPatterns[0].replace(out) { "${it.groupValues[1]}${it.groupValues[2]}[redacted]" }
        out = secretPatterns[1].replace(out) { "${it.groupValues[1]}://[redacted]" }
        out = secretPatterns[2].replace(out) { "[redacted]" }
        out = secretPatterns[3].replace(out) { "${it.groupValues[1]}${it.groupValues[2]}[redacted]" }
        out = secretPatterns[4].replace(out) { "[ip]" }
        out = secretPatterns[5].replace(out) { "[ip]" }
        return out
    }

    fun levelIn(text: String, fallback: Char = 'I'): Char {
        val t = text.uppercase()
        return when {
            "[ERROR]" in t || "[ERR]" in t || "ERROR[" in t || " ERROR " in t || "FATAL" in t || "PANIC" in t -> 'E'
            "[WARNING]" in t || "[WARN]" in t || "WARN[" in t || " WARN " in t -> 'W'
            "[DEBUG]" in t || "DEBUG[" in t || " DEBUG " in t -> 'D'
            else -> fallback
        }
    }

    fun attach() {
        watchers++
        if (watchers == 1) source?.invoke(true)
    }

    fun detach() {
        if (watchers > 0) watchers--
        if (watchers == 0) source?.invoke(false)
    }

    fun clear() {
        _entries.value = emptyList()
        _clearGeneration.update { it + 1 }
    }

    fun render(entry: LogEntry): String = "${clock(entry.time)} ${entry.level}/${entry.source.name}: ${entry.text}"

    fun clock(time: Long): String {
        val local = time + java.util.TimeZone.getDefault().getOffset(time)
        val day = ((local % 86_400_000L) + 86_400_000L) % 86_400_000L
        val h = day / 3_600_000L
        val m = day / 60_000L % 60
        val s = day / 1_000L % 60
        val ms = day % 1_000L
        return "${pad(h)}:${pad(m)}:${pad(s)}.${ms.toString().padStart(3, '0')}"
    }

    private fun pad(v: Long): String = v.toString().padStart(2, '0')

    /** Full local timestamp, Latin digits: yyyy-MM-dd HH:mm:ss.SSS */
    fun stamp(time: Long): String {
        val local = time + java.util.TimeZone.getDefault().getOffset(time)
        val days = Math.floorDiv(local, 86_400_000L)
        // Civil-from-days (Howard Hinnant's algorithm), no platform date API needed.
        val z = days + 719_468
        val era = Math.floorDiv(z, 146_097)
        val doe = z - era * 146_097
        val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        val y = yoe + era * 400 + if (m <= 2) 1 else 0
        return "$y-${pad(m)}-${pad(d)} ${clock(time)}"
    }

    fun snapshot(): String = _entries.value.joinToString("\n") { render(it) }

    fun recent(count: Int): List<String> = _entries.value.takeLast(count).map { render(it) }
}

