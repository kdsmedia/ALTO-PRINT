package com.altomedia.altoprint.print.escpr

import android.graphics.Bitmap

/** [RowSource] backed by an ARGB bitmap of exactly printable size. */
class BitmapRowSource(private val bitmap: Bitmap) : RowSource {
    override val width: Int = bitmap.width
    override val height: Int = bitmap.height

    override fun readRow(y: Int, out: IntArray) {
        require(y in 0 until height)
        require(out.size >= width)
        bitmap.getPixels(out, 0, width, 0, y, width, 1)
    }
}
