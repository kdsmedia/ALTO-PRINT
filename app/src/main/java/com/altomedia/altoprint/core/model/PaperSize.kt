package com.altomedia.altoprint.core.model

import kotlin.math.roundToInt

/** How strongly a capability is known to work on the target Epson L3210. */
enum class SupportLevel { VERIFIED, EXPECTED, UNVERIFIED }

/**
 * Media sizes offered by ALTOPRINT. A3 is intentionally absent: the L3210
 * cannot feed media wider than about 215.9 mm.
 *
 * None are marked VERIFIED until a physical print test is recorded in
 * docs/HARDWARE_TEST_PLAN.md.
 */
enum class PaperSize(
    val displayName: String,
    val widthMm: Double,
    val heightMm: Double,
    val support: SupportLevel = SupportLevel.UNVERIFIED
) {
    A4("A4 (210 \u00d7 297 mm)", 210.0, 297.0, SupportLevel.EXPECTED),
    A5("A5 (148 \u00d7 210 mm)", 148.0, 210.0, SupportLevel.EXPECTED),
    A6("A6 (105 \u00d7 148 mm)", 105.0, 148.0, SupportLevel.EXPECTED),
    LETTER("Letter (215,9 \u00d7 279,4 mm)", 215.9, 279.4, SupportLevel.EXPECTED),
    LEGAL("Legal (215,9 \u00d7 355,6 mm)", 215.9, 355.6, SupportLevel.UNVERIFIED),
    PHOTO_10X15("Foto 10 \u00d7 15 cm", 101.6, 152.4, SupportLevel.EXPECTED),
    PHOTO_13X18("Foto 13 \u00d7 18 cm", 130.0, 180.0, SupportLevel.UNVERIFIED),
    CUSTOM("Ukuran khusus", 0.0, 0.0, SupportLevel.UNVERIFIED);

    val isCustom: Boolean get() = this == CUSTOM

    companion object {
        const val MAX_WIDTH_MM = 215.9
        fun selectable(): List<PaperSize> = entries.filter { it != CUSTOM }
    }
}

/** Printer raster resolution used by the ESC/P-R backend. */
const val PRINT_DPI = 360

data class ResolvedPaper(val widthMm: Double, val heightMm: Double) {
    fun widthPx(landscape: Boolean): Int =
        ((if (landscape) heightMm else widthMm) / 25.4 * PRINT_DPI).roundToInt()

    fun heightPx(landscape: Boolean): Int =
        ((if (landscape) widthMm else heightMm) / 25.4 * PRINT_DPI).roundToInt()
}
