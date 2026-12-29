package com.carbonvpn.app.core

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.io.File

/**
 * Roya VPN: keeps the connection log on disk (capped) so Amir can open the app
 * after a failed connection, read what happened, and copy/send it.
 */
object RoyaLogStore {
    private const val MAX_BYTES = 512 * 1024
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val file = File(context.filesDir, "roya-connection-log.txt")
        // Load the previous session first.
        runCatching {
            if (file.isFile) {
                val loaded = file.readLines().takeLast(1500).mapNotNull { line ->
                    val p = line.split('\t', limit = 4)
                    if (p.size < 4) null else runCatching {
                        LogEntry(p[0].toLong(), LogSource.valueOf(p[2]), p[1].firstOrNull() ?: 'I', p[3])
                    }.getOrNull()
                }
                if (loaded.isNotEmpty()) LogBus.add(loaded)
            }
        }
        var lastSeq = LogBus.entries.value.maxOfOrNull { it.seq } ?: 0L
        LogBus.log(LogSource.App, 'I', "ROYA-LOG: Roya VPN started, log recording on; engines bundled in APK: Aether v2.4.0, Xray/sing-box (libgojni), Tor+obfs4/Conjure, Psiphon, OpenConnect — update only with app update")
        // Capture engine logcat from now on, not only while the log sheet is open.
        LogBus.attach()
        // Track by LogBus sequence, NOT list size: size stops growing at the
        // 3000 cap and shrinks on trim, which used to lose the tail and even
        // wipe the file (mistaken for a UI clear).
        var clearGen = LogBus.clearGeneration.value
        CoroutineScope(Dispatchers.IO).launch {
            LogBus.entries.collect { entries ->
                delay(2000) // Roya VPN perf: batch disk writes, never per log line during scroll
                val gen = LogBus.clearGeneration.value
                if (gen != clearGen) { // cleared in UI
                    clearGen = gen
                    runCatching { file.writeText("") }
                }
                val fresh = entries.filter { it.seq > lastSeq }
                if (fresh.isNotEmpty()) lastSeq = fresh.maxOf { it.seq }
                if (fresh.isEmpty()) return@collect
                runCatching {
                    file.appendText(fresh.joinToString("\n") {
                        "${it.time}\t${it.level}\t${it.source.name}\t${it.text.replace('\n', ' ')}"
                    } + "\n")
                    if (file.length() > MAX_BYTES) {
                        val tail = file.readLines().takeLast(1500)
                        file.writeText(tail.joinToString("\n") + "\n")
                    }
                }
            }
        }
    }
}
