package com.altomedia.altoprint.di

import android.content.Context
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.data.db.AppDatabase
import com.altomedia.altoprint.data.repo.PrintRepository
import com.altomedia.altoprint.data.settings.SettingsRepository
import com.altomedia.altoprint.files.AppFileStore
import com.altomedia.altoprint.image.ImageEngine
import com.altomedia.altoprint.ota.UpdateManager
import com.altomedia.altoprint.ota.UpdateRepository
import com.altomedia.altoprint.pdf.PdfBuilder
import com.altomedia.altoprint.print.EscprUsbPrinterBackend
import com.altomedia.altoprint.print.PrintJobManager
import com.altomedia.altoprint.scan.EscI2ScannerBackend
import com.altomedia.altoprint.scan.ScannerBackend
import com.altomedia.altoprint.usb.UsbDeviceRepository

/** Manual dependency container. Kept explicit so the graph is easy to audit. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.get(appContext)
    val settings: SettingsRepository = SettingsRepository(appContext)
    val printDraft: PrintDraftStore = PrintDraftStore()
    val printRepository: PrintRepository = PrintRepository(database)
    val usb: UsbDeviceRepository = UsbDeviceRepository(appContext)
    val imageEngine: ImageEngine = ImageEngine(appContext)
    val pdfBuilder: PdfBuilder = PdfBuilder(appContext, imageEngine)
    val printerBackend: EscprUsbPrinterBackend = EscprUsbPrinterBackend(usb, appContext.cacheDir)
    val printJobManager: PrintJobManager =
        PrintJobManager(appContext, printRepository, printerBackend, usb)
    val fileStore: AppFileStore = AppFileStore(appContext)
    val updateRepository: UpdateRepository = UpdateRepository(appContext)
    val updateManager: UpdateManager = UpdateManager(
        context = appContext,
        repository = updateRepository,
        settings = settings,
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME
    )
    val scannerBackend: ScannerBackend = EscI2ScannerBackend()
}
