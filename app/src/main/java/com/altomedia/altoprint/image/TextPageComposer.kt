package com.altomedia.altoprint.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.print.escpr.EscprGeometry
import kotlin.math.max

/** Renders plain text into printable pages at 360 DPI. */
class TextPageComposer {

    companion object {
        private const val PADDING = 24
    }

    private fun paint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 42f
        typeface = Typeface.MONOSPACE
    }

    private fun lineHeight(): Float = paint().textSize * 1.35f

    fun pageCount(text: String, settings: PrintSettings): Int {
        val width = EscprGeometry.printableWidth(settings) - 2 * PADDING
        val height = EscprGeometry.printableHeight(settings) - 2 * PADDING
        return TextPaginator.paginate(text, paint(), width.toFloat(), height.toFloat(), lineHeight()).size
    }

    fun compose(text: String, settings: PrintSettings, pageIndex: Int): Bitmap {
        val w = EscprGeometry.printableWidth(settings)
        val h = EscprGeometry.printableHeight(settings)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val p = paint()
        val pages = TextPaginator.paginate(
            text, p, (w - 2 * PADDING).toFloat(), (h - 2 * PADDING).toFloat(), lineHeight()
        )
        val lines = pages.getOrElse(pageIndex) { emptyList() }
        val lh = lineHeight()
        var y = PADDING + p.textSize
        for (line in lines) {
            canvas.drawText(line, PADDING.toFloat(), y, p)
            y += lh
            if (y > h - PADDING) break
        }
        return bitmap
    }
}
