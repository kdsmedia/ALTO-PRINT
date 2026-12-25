package com.altomedia.altoprint.ui.print

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.altomedia.altoprint.core.util.MimeTypes

fun displayName(context: Context, uri: Uri): String {
    val queried = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
    return queried
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "Berkas"
}

fun mimeOf(context: Context, uri: Uri): String {
    val type = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    return type ?: MimeTypes.forFileName(displayName(context, uri))
}

fun takePersistableRead(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }
}
