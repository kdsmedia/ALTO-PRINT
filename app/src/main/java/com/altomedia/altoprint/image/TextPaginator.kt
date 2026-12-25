package com.altomedia.altoprint.image

import android.graphics.Paint

/** Wraps plain text into lines and splits them into page-sized chunks. */
object TextPaginator {

    fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        for (paragraph in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            if (paragraph.isEmpty()) {
                lines.add("")
                continue
            }
            var current = StringBuilder()
            for (word in paragraph.split(' ')) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    if (paint.measureText(word) <= maxWidth) {
                        current = StringBuilder(word)
                    } else {
                        // Break a single over-long word by characters.
                        var chunk = StringBuilder()
                        for (ch in word) {
                            val test = "$chunk$ch"
                            if (paint.measureText(test) > maxWidth && chunk.isNotEmpty()) {
                                lines.add(chunk.toString())
                                chunk = StringBuilder(ch.toString())
                            } else {
                                chunk.append(ch)
                            }
                        }
                        current = chunk
                    }
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
        }
        return if (lines.isEmpty()) listOf("") else lines
    }

    fun paginate(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxHeight: Float,
        lineHeight: Float
    ): List<List<String>> {
        val lines = wrap(text, paint, maxWidth)
        val perPage = (maxHeight / lineHeight).toInt().coerceAtLeast(1)
        return lines.chunked(perPage).ifEmpty { listOf(emptyList()) }
    }
}
