package com.altomedia.altoprint.core.util

object MimeTypes {
    fun forFileName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "txt" -> "text/plain"
        "svg" -> "image/svg+xml"
        else -> "application/octet-stream"
    }

    fun isImage(name: String): Boolean =
        forFileName(name).startsWith("image/") && !name.endsWith(".svg", true)
}
