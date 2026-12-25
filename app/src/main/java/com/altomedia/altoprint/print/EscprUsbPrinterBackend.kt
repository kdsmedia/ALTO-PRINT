package com.altomedia.altoprint.print

import android.graphics.Bitmap
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.print.escpr.BitmapRowSource
import com.altomedia.altoprint.print.escpr.EscprEncoder
import com.altomedia.altoprint.print.escpr.EscprGeometry
import com.altomedia.altoprint.usb.UsbConnectionState
import com.altomedia.altoprint.usb.UsbDeviceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

/**
 * Real ESC/P-R backend over USB bulk transfer.
 *
 * Hardware status: not yet verified on a physical L3210 in this environment.
 * The stream is written to a temporary file first so memory use stays bounded.
 */
class EscprUsbPrinterBackend(
    private val usb: UsbDeviceRepository,
    private val cacheDir: File
) : PrinterBackend {

    override val displayName: String = "ESC/P-R over USB (eksperimental)"
    override val hardwareVerified: Boolean = false

    override suspend fun print(
        pageCount: Int,
        copies: Int,
        settings: PrintSettings,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit,
        pageProvider: suspend (Int) -> Bitmap?
    ): PrintOutcome = withContext(Dispatchers.IO) {
        if (pageCount <= 0) return@withContext PrintOutcome.Failed("Tidak ada halaman untuk dicetak")
        if (usb.state.value !is UsbConnectionState.Connected) {
            return@withContext PrintOutcome.Failed("Printer USB belum terhubung")
        }
        val temp = File(cacheDir, "job_${System.currentTimeMillis()}.escpr")
        try {
            val totalPages = pageCount * copies.coerceAtLeast(1)
            var writtenPages = 0
            BufferedOutputStream(FileOutputStream(temp), 64 * 1024).use { stream ->
                val encoder = EscprEncoder(stream, settings)
                encoder.startJob()
                val expectedWidth = EscprGeometry.printableWidth(settings)
                val expectedHeight = EscprGeometry.printableHeight(settings)
                for (copy in 0 until copies.coerceAtLeast(1)) {
                    for (page in 0 until pageCount) {
                        if (isCancelled()) return@withContext PrintOutcome.Cancelled
                        val bitmap = pageProvider(page)
                            ?: throw IOException("Halaman ${page + 1} gagal dirender")
                        try {
                            if (bitmap.width != expectedWidth || bitmap.height != expectedHeight) {
                                throw IOException("Ukuran halaman tidak konsisten dengan pengaturan")
                            }
                            val more = writtenPages < totalPages - 1
                            encoder.startPage(morePagesFollow = more)
                            val rows = BitmapRowSource(bitmap)
                            for (y in 0 until expectedHeight) {
                                if (y % 256 == 0 && isCancelled()) {
                                    return@withContext PrintOutcome.Cancelled
                                }
                                encoder.writeRow(y, rows)
                            }
                            encoder.endPage()
                        } finally {
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                        writtenPages++
                        onProgress(0.4f * (writtenPages.toFloat() / totalPages))
                    }
                }
                encoder.endJob()
            }
            if (isCancelled()) return@withContext PrintOutcome.Cancelled
            val totalBytes = temp.length()
            val sent = usb.sendStream(
                FileInputStream(temp),
                totalBytes,
                isCancelled
            ) { p -> onProgress(0.4f + 0.6f * p) }
            PrintOutcome.Delivered(sent)
        } catch (t: com.altomedia.altoprint.usb.UsbDeviceRepository.CancelledPrintException) {
            PrintOutcome.Cancelled
        } catch (t: OutOfMemoryError) {
            PrintOutcome.Failed("Memori tidak cukup saat merender halaman", t)
        } catch (t: Throwable) {
            PrintOutcome.Failed(t.message ?: "Pencetakan gagal", t)
        } finally {
            runCatching { temp.delete() }
        }
    }
}
