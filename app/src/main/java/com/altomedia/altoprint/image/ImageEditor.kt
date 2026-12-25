package com.altomedia.altoprint.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.roundToInt

data class ImageEditState(
    val rotationDegrees: Int = 0,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 0f,
    val cropBottom: Float = 0f,
    val brightness: Int = 0,
    val contrast: Int = 0,
    val grayscale: Boolean = false,
    val threshold: Boolean = false
) {
    val hasCrop: Boolean
        get() = cropLeft > 0f || cropTop > 0f || cropRight > 0f || cropBottom > 0f
}

/** Non-destructive image adjustments applied to a copy of the decoded bitmap. */
class ImageEditor {

    fun render(original: Bitmap, state: ImageEditState): Bitmap {
        var work = original.copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IllegalStateException("Bitmap tidak dapat disalin")
        val normalized = ((state.rotationDegrees % 360) + 360) % 360
        if (normalized != 0) {
            val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
            val rotated = Bitmap.createBitmap(work, 0, 0, work.width, work.height, matrix, true)
            if (rotated !== work) work.recycle()
            work = rotated
        }
        if (state.hasCrop) {
            val left = (state.cropLeft.coerceIn(0f, 0.45f) * work.width).roundToInt()
            val top = (state.cropTop.coerceIn(0f, 0.45f) * work.height).roundToInt()
            val right = work.width - (state.cropRight.coerceIn(0f, 0.45f) * work.width).roundToInt()
            val bottom = work.height - (state.cropBottom.coerceIn(0f, 0.45f) * work.height).roundToInt()
            if (right - left > 8 && bottom - top > 8) {
                val cropped = Bitmap.createBitmap(work, left, top, right - left, bottom - top)
                work.recycle()
                work = cropped
            }
        }
        if (state.brightness != 0 || state.contrast != 0 || state.grayscale) {
            val cm = ColorMatrix()
            if (state.grayscale) cm.setSaturation(0f)
            val c = 1f + state.contrast / 100f
            val b = state.brightness * 2.55f
            val translate = 128f * (1f - c) + b
            val contrast = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(contrast)
            val adjusted = Bitmap.createBitmap(work.width, work.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(adjusted)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.drawBitmap(work, 0f, 0f, paint)
            work.recycle()
            work = adjusted
        }
        if (state.threshold) {
            applyThreshold(work)
        }
        return work
    }

    private fun applyThreshold(bitmap: Bitmap) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width)
        for (y in 0 until height) {
            bitmap.getPixels(pixels, 0, width, 0, y, width, 1)
            for (x in 0 until width) {
                val p = pixels[x]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val luma = (r * 299 + g * 587 + b * 114) / 1000
                pixels[x] = if (luma < 140) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
            bitmap.setPixels(pixels, 0, width, 0, y, width, 1)
        }
    }
}
