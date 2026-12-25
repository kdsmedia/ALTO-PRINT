package com.altomedia.altoprint.files

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.OutputStream

/** Writes exports to a user-chosen SAF folder without requesting storage permission. */
object SafExporter {

    fun save(
        context: Context,
        treeUri: Uri,
        fileName: String,
        mime: String,
        writer: (OutputStream) -> Unit
    ): Result<Uri> = runCatching {
        val tree = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalArgumentException("Folder tujuan tidak dapat dibuka")
        require(tree.canWrite()) { "Folder tujuan tidak dapat ditulis" }
        val existing = tree.findFile(fileName)
        val doc = existing ?: tree.createFile(mime, fileName)
            ?: throw IllegalStateException("Gagal membuat file di folder tujuan")
        context.contentResolver.openOutputStream(doc.uri)?.use(writer)
            ?: throw IllegalStateException("Stream output tidak tersedia")
        doc.uri
    }
}
