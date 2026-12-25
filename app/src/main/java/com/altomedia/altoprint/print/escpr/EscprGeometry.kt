package com.altomedia.altoprint.print.escpr

import com.altomedia.altoprint.core.model.PrintSettings
import kotlin.math.roundToInt

/** Printable-area geometry. Mirrors the maths used by [EscprEncoder]. */
object EscprGeometry {
    fun marginPx(settings: PrintSettings): Int =
        (settings.marginMm / 25.4f * EscprEncoder.DPI).roundToInt().coerceAtLeast(0)

    fun pageWidthPx(settings: PrintSettings): Int =
        settings.resolvedPaper().widthPx(settings.isLandscape)

    fun pageHeightPx(settings: PrintSettings): Int =
        settings.resolvedPaper().heightPx(settings.isLandscape)

    fun printableWidth(settings: PrintSettings): Int =
        (pageWidthPx(settings) - 2 * marginPx(settings)).coerceAtLeast(1)

    fun printableHeight(settings: PrintSettings): Int =
        (pageHeightPx(settings) - 2 * marginPx(settings)).coerceAtLeast(1)
}
