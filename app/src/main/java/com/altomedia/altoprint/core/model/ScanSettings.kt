package com.altomedia.altoprint.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScanColorMode(val label: String) {
    COLOR("Warna"), GRAYSCALE("Grayscale"), BLACK_WHITE("Hitam putih")
}

@Serializable
data class ScanSettings(
    val colorMode: ScanColorMode = ScanColorMode.COLOR,
    val dpi: Int = 300,
    val brightness: Int = 0,
    val contrast: Int = 0,
    val rotateDegrees: Int = 0,
    val paper: PaperSize = PaperSize.A4
) {
    fun validationErrors(): List<String> {
        val e = mutableListOf<String>()
        if (dpi !in listOf(75, 150, 200, 300, 600, 1200)) e.add("DPI tidak didukung.")
        if (brightness !in -100..100) e.add("Brightness di luar rentang.")
        if (contrast !in -100..100) e.add("Contrast di luar rentang.")
        return e
    }
}
