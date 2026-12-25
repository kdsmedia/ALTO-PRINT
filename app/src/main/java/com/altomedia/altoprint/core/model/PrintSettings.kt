package com.altomedia.altoprint.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Orientation { PORTRAIT, LANDSCAPE }

@Serializable
enum class ColorMode { COLOR, GRAYSCALE, BLACK_WHITE }

@Serializable
enum class PrintQuality(val escprCode: Int) { DRAFT(0), STANDARD(1), HIGH(2) }

@Serializable
enum class ScalingMode { FIT, FILL, ACTUAL }

@Serializable
enum class PaperType(val escprCode: Int) {
    PLAIN(0x00),
    MATTE(0x05),
    PREMIUM_GLOSSY(0x0B),
    PREMIUM_SEMIGLOSS(0x0C),
    ENVELOPE(0x25),
    ULTRA_GLOSSY(0x26),
    PHOTO_GLOSSY(0x34)
}

/**
 * Print options exposed to the user. Only options that the USB backend can
 * map to a real ESC/P-R parameter are enabled. Borderless stays in the model
 * so the UI can show it as unavailable instead of pretending it works.
 */
@Serializable
data class PrintSettings(
    val paper: PaperSize = PaperSize.A4,
    val customWidthMm: Float = 100f,
    val customHeightMm: Float = 150f,
    val orientation: Orientation = Orientation.PORTRAIT,
    val colorMode: ColorMode = ColorMode.COLOR,
    val quality: PrintQuality = PrintQuality.STANDARD,
    val paperType: PaperType = PaperType.PLAIN,
    val copies: Int = 1,
    val marginMm: Float = 3f,
    val scaling: ScalingMode = ScalingMode.FIT,
    val rotationDegrees: Int = 0,
    val borderless: Boolean = false,
    val manualDuplex: Boolean = false,
    val slowBidirectional: Boolean = false
) {
    val isLandscape: Boolean get() = orientation == Orientation.LANDSCAPE

    fun resolvedPaper(): ResolvedPaper {
        val w = if (paper.isCustom) customWidthMm.toDouble() else paper.widthMm
        val h = if (paper.isCustom) customHeightMm.toDouble() else paper.heightMm
        return ResolvedPaper(w, h)
    }

    fun validationErrors(): List<String> {
        val errors = mutableListOf<String>()
        if (copies !in 1..99) errors.add("Jumlah salinan harus 1 sampai 99.")
        if (marginMm < 0f) errors.add("Margin tidak boleh negatif.")
        val p = resolvedPaper()
        if (p.widthMm <= 0 || p.heightMm <= 0) errors.add("Ukuran kertas khusus tidak valid.")
        if (p.widthMm > PaperSize.MAX_WIDTH_MM + 0.01) {
            errors.add("Lebar media ${p.widthMm} mm melebihi batas L3210 (215,9 mm).")
        }
        if (marginMm * 2 >= p.widthMm || marginMm * 2 >= p.heightMm) {
            errors.add("Margin terlalu besar untuk ukuran kertas ini.")
        }
        if (paper == PaperSize.LEGAL) {
            errors.add("Legal belum diverifikasi untuk L3210; digunakan dengan hati-hati.")
        }
        if (borderless) errors.add("Borderless belum didukung oleh backend USB ini.")
        return errors
    }

    fun blockingErrors(): List<String> = validationErrors().filter { !it.startsWith("Legal belum diverifikasi") }

    fun warnings(): List<String> = validationErrors().filter { it.startsWith("Legal belum diverifikasi") }
}
