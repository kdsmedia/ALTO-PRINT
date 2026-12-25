package com.altomedia.altoprint.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.IOException
import kotlin.math.min

/**
 * Thin wrapper over Android's PdfRenderer. Encrypted or corrupt PDFs surface
 * as IOException with a readable message; the raw PDF is never sent to the
 * printer.
 */
class PdfDocumentSource(context: Context, uri: Uri) : Closeable {
    private val descriptor: ParcelFileDescriptor
    private val renderer: PdfRenderer

    val pageCount: Int

    init {
        try {
            descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IOException("PDF tidak dapat dibuka")
            renderer = try {
                PdfRenderer(descriptor)
            } catch (se: SecurityException) {
                descriptor.close()
                throw IOException("PDF terenkripsi atau dilindungi kata sandi", se)
            }
            pageCount = renderer.pageCount
        } catch (t: Throwable) {
            if (t is IOException) throw t
            throw IOException("PDF tidak dapat dibaca: ${t.message}", t)
        }
    }

    fun renderPage(index: Int, targetWidth: Int, targetHeight: Int): Bitmap {
        if (index !in 0 until pageCount) throw IllegalArgumentException("Halaman PDF tidak valid")
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        renderer.openPage(index).use { page ->
            val scale = min(
                targetWidth.toFloat() / page.width,
                targetHeight.toFloat() / page.height
            )
            val dx = (targetWidth - page.width * scale) / 2f
            val dy = (targetHeight - page.height * scale) / 2f
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postTranslate(dx, dy)
            }
            page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
        }
        return bitmap
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { descriptor.close() }
    }
}
