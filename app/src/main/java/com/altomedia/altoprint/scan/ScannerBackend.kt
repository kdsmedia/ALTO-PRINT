package com.altomedia.altoprint.scan

import android.graphics.Bitmap
import com.altomedia.altoprint.core.model.ScanSettings

sealed interface ScanOutcome {
    data class Success(val bitmap: Bitmap) : ScanOutcome
    data class Unavailable(val reason: String) : ScanOutcome
    data class Failed(val message: String, val cause: Throwable? = null) : ScanOutcome
}

/**
 * Scanner protocol abstraction. The USB Host API provides transport only; a
 * real ESC/I-2 implementation is required before this returns image data.
 */
interface ScannerBackend {
    val displayName: String
    val available: Boolean
    val availabilityNote: String
    suspend fun scan(settings: ScanSettings, onProgress: (Float) -> Unit): ScanOutcome
}

/**
 * Epson ESC/I-2 scanner backend.
 *
 * EXPERIMENTAL / DISABLED. The L3210 is a vendor-specific Epson scanner
 * (USB 04B8:1188) supported by SANE's GPL epson2 backend. No clean-room,
 * closed-source Android implementation exists in this project yet, so this
 * backend deliberately refuses to fabricate scan output.
 */
class EscI2ScannerBackend : ScannerBackend {
    override val displayName: String = "Epson ESC/I-2 (belum diverifikasi)"
    override val available: Boolean = false
    override val availabilityNote: String =
        "Protokol scanner ESC/I-2 untuk L3210 belum diimplementasikan dan belum " +
            "diuji pada perangkat. Aplikasi tidak akan menampilkan hasil scan palsu. " +
            "Lihat docs/FEASIBILITY_REPORT.md."

    override suspend fun scan(settings: ScanSettings, onProgress: (Float) -> Unit): ScanOutcome =
        ScanOutcome.Unavailable(availabilityNote)

    companion object {
        const val EPSON_VENDOR_ID = 0x04B8
        const val L3210_PRODUCT_ID = 0x1188
        const val SANE_BACKEND = "epson2 (GPL-2+)"
    }
}
