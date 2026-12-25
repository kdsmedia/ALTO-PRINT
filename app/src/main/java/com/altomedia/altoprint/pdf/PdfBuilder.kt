package com.altomedia.altoprint.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.image.ImageEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

data class PdfPageSpec(
    val sourceUri: String?,
    val rotationDegrees: Int = 0,
    val blank: Boolean = false
)

/**
 * Builds a standards-compliant PDF from images. Pages are downsampled to the
 * target DPI so the file stays reasonable while print quality is preserved.
 */
class PdfBuilder(
    private val context: Context,
    private val imageEngine: ImageEngine
) {
    suspend fun build(
        pages: List<PdfPageSpec>,
        output: OutputStream,
        paper: PaperSize = PaperSize.A4,
        orientation: Orientation = Orientation.PORTRAIT,
        marginMm: Float = 8f,
        targetDpi: Int = 200
    ): Int = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Tidak ada halaman untuk dibuat" }
        val landscape = orientation == Orientation.LANDSCAPE
        val widthPt = ((if (landscape) paper.heightMm else paper.widthMm) / 25.4 * 72).toInt()
        val heightPt = ((if (landscape) paper.widthMm else paper.heightMm) / 25.4 * 72).toInt()
        val marginPt = (marginMm / 25.4 * 72).toInt()
        val contentW = (widthPt - 2 * marginPt).coerceAtLeast(1)
        val contentH = (heightPt - 2 * marginPt).coerceAtLeast(1)
        val targetPxW = (contentW / 72.0 * targetDpi).toInt().coerceAtLeast(1)
        val targetPxH = (contentH / 72.0 * targetDpi).toInt().coerceAtLeast(1)

        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, spec ->
                val info = PdfDocument.PageInfo.Builder(widthPt, heightPt, index + 1).create()
                val page = document.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                if (!spec.blank && spec.sourceUri != null) {
                    val source = imageEngine.loadBitmap(Uri.parse(spec.sourceUri), max(targetPxW, targetPxH) * 2)
                    val rotated = imageEngine.rotate(source, spec.rotationDegrees)
                    try {
                        val scaled = scaleDown(rotated, targetPxW, targetPxH)
                        val left = marginPt + (contentW - scaled.width.toFloat() / targetPxW * contentW) / 2f
                        val top = marginPt + (contentH - scaled.height.toFloat() / targetPxH * contentH) / 2f
                        val dst = RectF(
                            left, top,
                            left + scaled.width.toFloat() / targetPxW * contentW,
                            top + scaled.height.toFloat() / targetPxH * contentH
                        )
                        canvas.drawBitmap(
                            scaled,
                            Rect(0, 0, scaled.width, scaled.height),
                            dst,
                            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                        )
                        if (scaled !== rotated) scaled.recycle()
                    } finally {
                        if (!rotated.isRecycled) rotated.recycle()
                    }
                }
                document.finishPage(page)
            }
            document.writeTo(output)
            pages.size
        } finally {
            document.close()
            runCatching { output.flush() }
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val scale = min(maxW.toFloat() / bitmap.width, maxH.toFloat() / bitmap.height)
        if (scale >= 1f) return bitmap
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
