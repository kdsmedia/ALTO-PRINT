package com.altomedia.altoprint.print

import android.graphics.Bitmap
import com.altomedia.altoprint.core.model.PrintSettings

sealed interface PrintOutcome {
    data class Delivered(val bytesSent: Long) : PrintOutcome
    data class Failed(val message: String, val cause: Throwable? = null) : PrintOutcome
    data object Cancelled : PrintOutcome
}

/** Printer abstraction so the ESC/P-R USB backend can be replaced without touching UI. */
interface PrinterBackend {
    val displayName: String
    val hardwareVerified: Boolean

    suspend fun print(
        pageCount: Int,
        copies: Int,
        settings: PrintSettings,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit,
        pageProvider: suspend (Int) -> Bitmap?
    ): PrintOutcome
}
