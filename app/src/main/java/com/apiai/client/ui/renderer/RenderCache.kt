package com.apiai.client.ui.renderer

internal class RenderCache {
    private val entries = LinkedHashMap<String, List<Block>>(16, .75f, true)
    private var characters = 0

    fun blocks(source: String): List<Block> {
        synchronized(entries) { entries[source]?.let { return it } }
        val blocks = parseBlocks(source)
        if (source.length > MAX_ENTRY) return blocks
        synchronized(entries) {
            entries[source]?.let { return it }
            entries[source] = blocks
            characters += source.length
            while (entries.size > MAX_ENTRIES || characters > MAX_CHARACTERS) {
                val eldest = entries.entries.iterator()
                characters -= eldest.next().key.length
                eldest.remove()
            }
        }
        return blocks
    }

    private companion object {
        const val MAX_ENTRIES = 24
        const val MAX_ENTRY = 32_000
        const val MAX_CHARACTERS = 128_000
    }
}
