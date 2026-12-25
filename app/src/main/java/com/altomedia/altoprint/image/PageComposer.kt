package com.altomedia.altoprint.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.print.escpr.EscprGeometry
import kotlin.math.max
import kotlin.math.min

/**
 * Places a decoded image on the printable area of a page at 360 DPI.
 * The source bitmap is never modified; rotation creates a working copy.
 */
class PageComposer(private val imageEngine: ImageEngine) {

    fun compose(source: Bitmap, settings: PrintSettings): Bitmap {
        val working = if (settings.rotationDegrees != 0) {
            imageEngine.rotate(source, settings.rotationDegrees)
        } else source
        val width = EscprGeometry.printableWidth(settings)
        val height = EscprGeometry.printableHeight(settings)
        val page = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

        val srcRect = Rect(0, 0, working.width, working.height)
        val dst = destinationRect(working.width, working.height, width, height, settings.scaling)
        if (settings.scaling == ScalingMode.FILL) {
            cropSourceForFill(srcRect, working.width, working.height, width, height)
        }
        canvas.drawBitmap(working, srcRect, dst, paint)
        if (working !== source) working.recycle()
        return page
    }

    private fun destinationRect(
        srcW: Int,
        srcH: Int,
        pageW: Int,
        pageH: Int,
        scaling: ScalingMode
    ): RectF {
        val scale = when (scaling) {
            ScalingMode.FIT -> min(pageW.toFloat() / srcW, pageH.toFloat() / srcH)
            ScalingMode.FILL -> max(pageW.toFloat() / srcW, pageH.toFloat() / srcH)
            ScalingMode.ACTUAL -> 1f
        }
        val dstW = srcW * scale
        val dstH = srcH * scale
        val left = (pageW - dstW) / 2f
        val top = (pageH - dstH) / 2f
        return RectF(left, top, left + dstW, top + dstH)
    }

    private fun cropSourceForFill(
        rect: Rect,
        srcW: Int,
        srcH: Int,
        pageW: Int,
        pageH: Int
    ) {
        val pageAspect = pageW.toFloat() / pageH
        val srcAspect = srcW.toFloat() / srcH
        if (srcAspect > pageAspect) {
            val newWidth = (srcH * pageAspect).toInt().coerceAtLeast(1)
            val left = (srcW - newWidth) / 2
            rect.set(left, 0, left + newWidth, srcH)
        } else {
            val newHeight = (srcW / pageAspect).toInt().coerceAtLeast(1)
            val top = (srcH - newHeight) / 2
            rect.set(0, top, srcW, top + newHeight)
        }
    }
}
