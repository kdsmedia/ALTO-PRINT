package com.altomedia.altoprint.files

import android.content.Context
import android.graphics.Bitmap
import com.altomedia.altoprint.core.util.MimeTypes
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

data class StoredFile(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val mime: String
)

/**
 * Owns the app's visible working folders (Exports, Scans, Documents) under the
 * app-specific external directory. No hidden storage and no broad storage
 * permission are used.
 */
class AppFileStore(private val context: Context) {

    companion object {
        const val EXPORTS = "Exports"
        const val SCANS = "Scans"
        const val DOCUMENTS = "Documents"
    }

    val root: File = context.getExternalFilesDir(null) ?: context.filesDir

    fun folder(name: String): File = File(root, name).apply { mkdirs() }

    fun newFile(folder: String, fileName: String): File {
        val dir = folder(folder)
        var candidate = File(dir, sanitize(fileName))
        var index = 1
        val base = candidate.nameWithoutExtension
        val ext = candidate.extension
        while (candidate.exists()) {
            val suffix = if (ext.isEmpty()) "" else ".$ext"
            candidate = File(dir, "${base}_$index$suffix")
            index++
        }
        return candidate
    }

    fun saveBitmap(
        bitmap: Bitmap,
        folder: String,
        fileName: String,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
        quality: Int = 95
    ): File {
        val file = newFile(folder, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(format, quality, out)
        }
        return file
    }

    fun saveBytes(folder: String, fileName: String, bytes: ByteArray): File {
        val file = newFile(folder, fileName)
        file.writeBytes(bytes)
        return file
    }

    fun write(folder: String, fileName: String, block: (OutputStream) -> Unit): File {
        val file = newFile(folder, fileName)
        FileOutputStream(file).use(block)
        return file
    }

    fun list(): List<StoredFile> {
        return listOf(EXPORTS, SCANS, DOCUMENTS)
            .flatMap { name -> folder(name).listFiles()?.toList().orEmpty() }
            .filter { it.isFile }
            .sortedByDescending { it.lastModified() }
            .map { toStored(it) }
    }

    fun delete(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)

    fun rename(file: File, newName: String): File? {
        val target = File(file.parentFile, sanitize(newName))
        if (target.exists()) return null
        return if (file.renameTo(target)) target else null
    }

    fun toStored(file: File): StoredFile = StoredFile(
        file = file,
        name = file.name,
        sizeBytes = file.length(),
        lastModified = file.lastModified(),
        mime = MimeTypes.forFileName(file.name)
    )

    private fun sanitize(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return if (cleaned.isEmpty()) "altoprint_${System.currentTimeMillis()}" else cleaned
    }
}
