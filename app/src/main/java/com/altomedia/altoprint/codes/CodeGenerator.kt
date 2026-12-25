package com.altomedia.altoprint.codes

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

data class CodeStyle(
    val sizePx: Int = 1024,
    val marginModules: Int = 4,
    val foreground: Int = Color.BLACK,
    val background: Int = Color.WHITE,
    val errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.M,
    val barcodeHeightPx: Int = 320,
    val showHumanReadable: Boolean = true
)

object CodeGenerator {

    /** Ceiling on output pixels to protect low-RAM devices. */
    private const val MAX_PIXELS = 4096 * 4096

    fun generateQr(content: String, style: CodeStyle): Result<Bitmap> = runCatching {
        require(content.isNotEmpty()) { "Isi QR kosong" }
        val size = style.sizePx.coerceIn(64, 4096)
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to style.errorCorrection,
            EncodeHintType.MARGIN to style.marginModules
        )
        val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        matrix.toBitmap(style)
    }

    fun generateBarcode(type: BarcodeType, content: String, style: CodeStyle): Result<Bitmap> = runCatching {
        require(content.isNotEmpty()) { "Isi barcode kosong" }
        val errors = BarcodeValidation.validate(type, content)
        require(errors.isEmpty()) { errors.joinToString(" ") }
        val width = style.sizePx.coerceIn(64, 4096)
        val height = style.barcodeHeightPx.coerceIn(64, 2048)
        require(width.toLong() * height <= MAX_PIXELS) { "Ukuran barcode terlalu besar" }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to style.marginModules
        )
        val matrix = MultiFormatWriter().encode(content, type.zxing, width, height, hints)
        matrix.toBitmap(style)
    }

    private fun com.google.zxing.common.BitMatrix.toBitmap(style: CodeStyle): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (y in 0 until height) {
            for (x in 0 until width) {
                bitmap.setPixel(x, y, if (this[x, y]) style.foreground else style.background)
            }
        }
        return bitmap
    }
}
