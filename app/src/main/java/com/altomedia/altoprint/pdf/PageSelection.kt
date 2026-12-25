package com.altomedia.altoprint.pdf

/** Parses user page ranges ("all", "1,3,5", "2-4", "3-", "-4"). 1-based input, 0-based output. */
object PageSelection {

    fun parse(spec: String?, pageCount: Int): List<Int> {
        if (pageCount <= 0) return emptyList()
        val trimmed = spec?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("all", ignoreCase = true)) {
            return (0 until pageCount).toList()
        }
        val result = sortedSetOf<Int>()
        for (token in trimmed.split(',')) {
            val part = token.trim()
            if (part.isEmpty()) continue
            if (part.contains('-')) {
                val bounds = part.split('-', limit = 2)
                val start = bounds[0].trim().toIntOrNull() ?: 1
                val end = bounds[1].trim().toIntOrNull() ?: pageCount
                if (start < 1 || end < 1 || start > end || start > pageCount) {
                    throw IllegalArgumentException("Rentang halaman tidak valid: $part")
                }
                for (p in start..minOf(end, pageCount)) result.add(p - 1)
            } else {
                val page = part.toIntOrNull()
                    ?: throw IllegalArgumentException("Halaman tidak valid: $part")
                if (page < 1 || page > pageCount) {
                    throw IllegalArgumentException("Halaman $page di luar 1..$pageCount")
                }
                result.add(page - 1)
            }
        }
        if (result.isEmpty()) throw IllegalArgumentException("Tidak ada halaman yang dipilih")
        return result.toList()
    }

    fun describe(indices: List<Int>): String = if (indices.isEmpty()) "-" else
        indices.joinToString(",") { (it + 1).toString() }
}
