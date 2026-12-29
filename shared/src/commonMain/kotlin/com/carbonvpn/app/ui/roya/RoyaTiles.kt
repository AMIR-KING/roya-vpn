package com.carbonvpn.app.ui.roya

enum class RoyaTileSize(val code: Char, val cols: Int, val rows: Int) {
    Small('s', 1, 1),
    Wide('w', 2, 1),
    Tall('t', 1, 2);

    fun next(): RoyaTileSize = when (this) {
        Small -> Wide
        Wide -> Tall
        Tall -> Small
    }

    companion object {
        fun of(code: Char): RoyaTileSize? = entries.firstOrNull { it.code == code }
    }
}

data class RoyaTileSlot(val key: String, val size: RoyaTileSize)

data class RoyaTileLayout(val visible: List<RoyaTileSlot>, val hidden: List<String>) {
    fun without(key: String): RoyaTileLayout =
        RoyaTileLayout(visible.filterNot { it.key == key }, (hidden + key).distinct())

    fun with(key: String, size: RoyaTileSize = RoyaTiles.defaultSize(key)): RoyaTileLayout =
        RoyaTileLayout(visible.filterNot { it.key == key } + RoyaTileSlot(key, size), hidden - key)

    fun resized(key: String): RoyaTileLayout =
        copy(visible = visible.map { if (it.key == key) it.copy(size = it.size.next()) else it })

    fun moved(key: String, toIndex: Int): RoyaTileLayout {
        val from = visible.indexOfFirst { it.key == key }
        if (from < 0) return this
        val list = visible.toMutableList()
        val slot = list.removeAt(from)
        list.add(toIndex.coerceIn(0, list.size), slot)
        return copy(visible = list)
    }
}

data class RoyaPlaced(val slot: RoyaTileSlot, val col: Int, val row: Int, val cols: Int, val rows: Int)

object RoyaTiles {
    val DEFAULT: List<RoyaTileSlot> = listOf(
        RoyaTileSlot("appearance", RoyaTileSize.Wide),
        RoyaTileSlot("vpn", RoyaTileSize.Tall),
        RoyaTileSlot("dns", RoyaTileSize.Small),
        RoyaTileSlot("routing", RoyaTileSize.Small),
        RoyaTileSlot("speed-test", RoyaTileSize.Small),
        RoyaTileSlot("monitor", RoyaTileSize.Small),
        RoyaTileSlot("per-app", RoyaTileSize.Wide),
        RoyaTileSlot("core", RoyaTileSize.Small),
        RoyaTileSlot("mode", RoyaTileSize.Small),
        RoyaTileSlot("sing-box", RoyaTileSize.Small),
        RoyaTileSlot("ssh", RoyaTileSize.Small),
        RoyaTileSlot("map", RoyaTileSize.Wide),
        RoyaTileSlot("global", RoyaTileSize.Wide), // Carbon: Carbon Global (Mozilla) took the Vault's place
        RoyaTileSlot("share", RoyaTileSize.Small), // Carbon: Share VPN
        RoyaTileSlot("mux", RoyaTileSize.Small),
        RoyaTileSlot("fragment", RoyaTileSize.Small),
        RoyaTileSlot("observatory", RoyaTileSize.Small),
        RoyaTileSlot("advanced", RoyaTileSize.Small),
        RoyaTileSlot("assets", RoyaTileSize.Wide),
        RoyaTileSlot("support", RoyaTileSize.Small),
        RoyaTileSlot("ai", RoyaTileSize.Small),
        RoyaTileSlot("tour", RoyaTileSize.Small),
        RoyaTileSlot("setup", RoyaTileSize.Small),
        RoyaTileSlot("update", RoyaTileSize.Small),
        RoyaTileSlot("rate", RoyaTileSize.Small),
        RoyaTileSlot("privacy", RoyaTileSize.Small),
        RoyaTileSlot("about", RoyaTileSize.Wide),
    )

    private val PROMINENT = setOf("appearance")

    private val TONES: Map<String, RoyaToneKind> = mapOf(
        "appearance" to RoyaToneKind.Stage,
        "vpn" to RoyaToneKind.Lime,
        "dns" to RoyaToneKind.Cyan,
        "routing" to RoyaToneKind.Pink,
        "tor" to RoyaToneKind.Violet,
        "speed-test" to RoyaToneKind.Blue,
        "monitor" to RoyaToneKind.Coral,
        "per-app" to RoyaToneKind.Surface,
        "core" to RoyaToneKind.Violet,
        "mode" to RoyaToneKind.Cyan,
        "sing-box" to RoyaToneKind.Blue,
        "ssh" to RoyaToneKind.Coral,
        "map" to RoyaToneKind.Cyan,
        "vault" to RoyaToneKind.Violet,
        "global" to RoyaToneKind.Coral,
        "share" to RoyaToneKind.Cyan,
        "mux" to RoyaToneKind.Pink,
        "fragment" to RoyaToneKind.Violet,
        "observatory" to RoyaToneKind.Blue,
        "advanced" to RoyaToneKind.Surface,
        "assets" to RoyaToneKind.Pink,
        "support" to RoyaToneKind.Coral,
        "ai" to RoyaToneKind.Violet,
        "tour" to RoyaToneKind.Cyan,
        "setup" to RoyaToneKind.Lime,
        "update" to RoyaToneKind.Blue,
        "rate" to RoyaToneKind.Lime,
        "privacy" to RoyaToneKind.Surface,
        "about" to RoyaToneKind.Stage,
        "telegram" to RoyaToneKind.Blue,
        "github" to RoyaToneKind.Surface,
        "license" to RoyaToneKind.Violet,
        "app-source" to RoyaToneKind.Lime,
    )

    fun isProminent(key: String): Boolean = key in PROMINENT

    fun toneOf(key: String): RoyaToneKind = TONES[key] ?: RoyaToneKind.Surface

    fun defaultSize(key: String): RoyaTileSize = DEFAULT.firstOrNull { it.key == key }?.size ?: RoyaTileSize.Small

    fun ordinalOf(key: String): Int = DEFAULT.indexOfFirst { it.key == key }.let { if (it < 0) DEFAULT.size + 1 else it + 1 }

    fun decode(raw: String, available: Collection<String>): RoyaTileLayout {
        val allowed = available.toSet()
        val text = raw.trim()
        if (text.isEmpty()) return RoyaTileLayout(DEFAULT.filter { it.key in allowed }, emptyList())
        val visiblePart = text.substringBefore('|')
        val hiddenPart = if ('|' in text) text.substringAfter('|') else ""
        val seen = HashSet<String>()
        val visible = visiblePart.split(',').mapNotNull { item ->
            val key = item.substringBefore(':').trim()
            if (key.isEmpty() || key !in allowed || !seen.add(key)) return@mapNotNull null
            val size = item.substringAfter(':', "").trim().firstOrNull()?.let(RoyaTileSize::of) ?: defaultSize(key)
            RoyaTileSlot(key, size)
        }
        val hidden = hiddenPart.split(',').map { it.trim() }.filter { it.isNotEmpty() && it in allowed && seen.add(it) }
        // A tile the saved layout has never seen goes in at its own number (Carbon Global at 14),
        // not at the end of the page.
        val placed = visible.toMutableList()
        DEFAULT.map { it.key }.filter { it in allowed && it !in seen }.forEach { key ->
            val order = DEFAULT.indexOfFirst { it.key == key }
            val at = placed.indexOfFirst { slot -> DEFAULT.indexOfFirst { it.key == slot.key }.let { i -> i < 0 || i > order } }
            val slot = RoyaTileSlot(key, defaultSize(key))
            if (at < 0) placed += slot else placed.add(at, slot)
            seen += key
        }
        val extra = available.filter { it !in seen && DEFAULT.none { slot -> slot.key == it } }
        return RoyaTileLayout(placed + extra.distinct().map { RoyaTileSlot(it, defaultSize(it)) }, hidden)
    }

    fun encode(layout: RoyaTileLayout): String =
        layout.visible.joinToString(",") { "${it.key}:${it.size.code}" } + "|" + layout.hidden.joinToString(",")

    fun pack(slots: List<RoyaTileSlot>, columns: Int): List<RoyaPlaced> {
        val width = columns.coerceAtLeast(1)
        val taken = ArrayList<BooleanArray>()
        fun free(row: Int, col: Int): Boolean = row >= taken.size || !taken[row][col]
        fun take(row: Int, col: Int) {
            while (taken.size <= row) taken += BooleanArray(width)
            taken[row][col] = true
        }
        val placed = ArrayList<RoyaPlaced>(slots.size)
        for (slot in slots) {
            val w = slot.size.cols.coerceAtMost(width)
            val h = slot.size.rows
            var row = 0
            var done = false
            while (!done) {
                for (col in 0..width - w) {
                    val fits = (row until row + h).all { r -> (col until col + w).all { c -> free(r, c) } }
                    if (fits) {
                        for (r in row until row + h) for (c in col until col + w) take(r, c)
                        placed += RoyaPlaced(slot, col, row, w, h)
                        done = true
                        break
                    }
                }
                row++
            }
        }
        return placed
    }

    fun rowsOf(placed: List<RoyaPlaced>): Int = placed.maxOfOrNull { it.row + it.rows } ?: 0

    fun dropIndex(layout: RoyaTileLayout, key: String, columns: Int, gridX: Float, gridY: Float, stickiness: Float = 0.2f): Int {
        val current = layout.visible.indexOfFirst { it.key == key }
        if (current < 0) return -1
        fun distanceAt(index: Int): Float {
            val me = pack(layout.moved(key, index).visible, columns).first { it.slot.key == key }
            val dx = me.col + me.cols / 2f - gridX
            val dy = me.row + me.rows / 2f - gridY
            return dx * dx + dy * dy
        }
        val stay = distanceAt(current)
        var best = current
        var bestDistance = stay
        for (index in layout.visible.indices) {
            if (index == current) continue
            val d = distanceAt(index)
            if (d < bestDistance) {
                best = index
                bestDistance = d
            }
        }
        return if (best != current && bestDistance < stay - stickiness) best else current
    }
}
