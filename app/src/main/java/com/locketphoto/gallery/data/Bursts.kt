package com.locketphoto.gallery.data

/**
 * "Bursts": photos taken in quick succession (each within [GAP_MS] of the next).
 *
 * Pure capture-time check, no image analysis, so it is instant and always on — unlike
 * [Stacks], which also compares how the photos look and is opt-in.
 */
object Bursts {
    const val GAP_MS = 3_000L
    private const val MAX = 60

    /** The burst around [index] in a newest-first list, or empty if that photo wasn't part of one. */
    fun around(items: List<MediaItem>, index: Int): List<MediaItem> {
        val item = items.getOrNull(index) ?: return emptyList()
        if (item.isVideo) return emptyList()
        fun close(newer: MediaItem, older: MediaItem) =
            !newer.isVideo && !older.isVideo && newer.takenAt - older.takenAt in 0..GAP_MS
        var from = index
        while (from > 0 && index - from < MAX && close(items[from - 1], items[from])) from--
        var to = index
        while (to < items.lastIndex && to - from < MAX && close(items[to], items[to + 1])) to++
        return if (to > from) items.subList(from, to + 1).toList() else emptyList()
    }
}
