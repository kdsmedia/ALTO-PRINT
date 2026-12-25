package com.altomedia.altoprint.print

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.util.MimeTypes
import com.altomedia.altoprint.image.ImageEngine
import com.altomedia.altoprint.image.PageComposer
import com.altomedia.altoprint.image.TextPageComposer
import com.altomedia.altoprint.pdf.PageSelection
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.print.escpr.EscprGeometry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Turns a queued source (image list, PDF, plain text) into printable bitmaps.
 * Each call renders one page so multi-page jobs do not hold every page in RAM.
 */
class SourcePageRenderer(
    private val context: Context,
    private val imageEngine: ImageEngine
) {
    private val pageComposer = PageComposer(imageEngine)
    private val textComposer = TextPageComposer()

    private fun sourceList(sourceUri: String?): List<String> =
        sourceUri?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun mimeOf(uriString: String): String {
        val uri = Uri.parse(uriString)
        val type = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        return type ?: MimeTypes.forFileName(uriString)
    }

    suspend fun pageCount(
        kind: JobKind,
        sourceUri: String?,
        pageSelection: String?,
        settings: PrintSettings
    ): Int = withContext(Dispatchers.IO) {
        when (kind) {
            JobKind.PDF -> {
                val uri = sourceList(sourceUri).firstOrNull() ?: return@withContext 0
                PdfDocumentSource(context, Uri.parse(uri)).use { source ->
                    PageSelection.parse(pageSelection, source.pageCount).size
                }
            }
            JobKind.DOCUMENT -> {
                val uri = sourceList(sourceUri).firstOrNull() ?: return@withContext 0
                when (mimeOf(uri)) {
                    "application/pdf" -> PdfDocumentSource(context, Uri.parse(uri)).use { source ->
                        PageSelection.parse(pageSelection, source.pageCount).size
                    }
                    "text/plain" -> textComposer.pageCount(readText(uri), settings)
                    else -> sourceList(sourceUri).size.coerceAtLeast(0)
                }
            }
            else -> sourceList(sourceUri).size.coerceAtLeast(0)
        }
    }

    suspend fun renderPage(
        kind: JobKind,
        sourceUri: String?,
        pageSelection: String?,
        settings: PrintSettings,
        pageIndex: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        when (kind) {
            JobKind.PDF -> renderPdf(sourceUri, pageSelection, settings, pageIndex)
            JobKind.DOCUMENT -> {
                val uri = sourceList(sourceUri).firstOrNull()
                    ?: throw IOException("Sumber dokumen kosong")
                when (mimeOf(uri)) {
                    "application/pdf" -> renderPdf(sourceUri, pageSelection, settings, pageIndex)
                    "text/plain" -> textComposer.compose(readText(uri), settings, pageIndex)
                    else -> renderImage(uri, settings)
                }
            }
            JobKind.PHOTO, JobKind.CODE, JobKind.TEST -> {
                val uri = sourceList(sourceUri).getOrNull(pageIndex)
                    ?: throw IOException("Halaman ${pageIndex + 1} tidak tersedia")
                renderImage(uri, settings)
            }
        }
    }

    private suspend fun renderImage(uriString: String, settings: PrintSettings): Bitmap {
        val bitmap = imageEngine.loadBitmap(Uri.parse(uriString))
        return try {
            pageComposer.compose(bitmap, settings)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun renderPdf(
        sourceUri: String?,
        pageSelection: String?,
        settings: PrintSettings,
        pageIndex: Int
    ): Bitmap {
        val uri = sourceList(sourceUri).firstOrNull() ?: throw IOException("Sumber PDF kosong")
        PdfDocumentSource(context, Uri.parse(uri)).use { source ->
            val selected = PageSelection.parse(pageSelection, source.pageCount)
            val actual = selected.getOrNull(pageIndex)
                ?: throw IOException("Halaman PDF ${pageIndex + 1} tidak dipilih")
            return source.renderPage(
                actual,
                EscprGeometry.printableWidth(settings),
                EscprGeometry.printableHeight(settings)
            )
        }
    }

    private fun readText(uriString: String): String {
        val uri = Uri.parse(uriString)
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IOException("Teks tidak dapat dibaca")
    }
}
