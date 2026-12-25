package com.altomedia.altoprint.print

import android.content.Context
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintJobState
import com.altomedia.altoprint.data.db.PrintHistoryEntity
import com.altomedia.altoprint.data.repo.PrintRepository
import com.altomedia.altoprint.image.ImageEngine
import com.altomedia.altoprint.usb.UsbConnectionState
import com.altomedia.altoprint.usb.UsbDeviceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Collections

/**
 * Serialises print jobs, one at a time. Jobs survive app restarts because the
 * queue lives in Room; a job is only marked delivered after the whole ESC/P-R
 * stream has been written to the printer. The printer does not send a
 * completion acknowledgement over USB, so the final state is SENT_UNCONFIRMED.
 */
class PrintJobManager(
    context: Context,
    private val repo: PrintRepository,
    private val backend: PrinterBackend,
    private val usb: UsbDeviceRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gate = Mutex()
    private val cancelled: MutableSet<Long> = Collections.synchronizedSet(mutableSetOf())

    private val renderer = SourcePageRenderer(context.applicationContext, ImageEngine(context.applicationContext))

    private val _processing = MutableStateFlow(false)
    val processing: StateFlow<Boolean> = _processing.asStateFlow()

    fun requestProcessing() {
        scope.launch {
            gate.withLock {
                _processing.value = true
                try {
                    while (true) {
                        val job = repo.nextPending() ?: break
                        process(job.id, job.kind, job.sourceUri, job.pageSelection, job.pages, job.copies,
                            repo.decodeSettings(job.settingsJson))
                    }
                } finally {
                    _processing.value = false
                }
            }
        }
    }

    private suspend fun process(
        id: Long,
        kindName: String,
        sourceUri: String?,
        pageSelection: String?,
        pages: Int,
        copies: Int,
        settings: com.altomedia.altoprint.core.model.PrintSettings
    ) {
        val kind = runCatching { JobKind.valueOf(kindName) }.getOrDefault(JobKind.DOCUMENT)
        if (usb.state.value !is UsbConnectionState.Connected) {
            repo.updateState(id, PrintJobState.FAILED, 0f, "Printer USB belum terhubung")
            repo.finish(id, PrintJobState.FAILED, "Printer USB belum terhubung")
            return
        }
        repo.updateState(id, PrintJobState.RENDERING, 0f)
        var lastReported = 0f
        val outcome = try {
            backend.print(
                pageCount = pages.coerceAtLeast(1),
                copies = copies.coerceAtLeast(1),
                settings = settings,
                isCancelled = { id in cancelled },
                onProgress = { p ->
                    if (p - lastReported >= 0.05f || p >= 1f) {
                        lastReported = p
                        val state = if (p < 0.4f) PrintJobState.RENDERING else PrintJobState.SENDING
                        scope.launch { repo.updateState(id, state, p) }
                    }
                }
            ) { page -> renderer.renderPage(kind, sourceUri, pageSelection, settings, page) }
        } catch (t: Throwable) {
            PrintOutcome.Failed(t.message ?: "Pencetakan gagal", t)
        }
        cancelled.remove(id)
        when (outcome) {
            is PrintOutcome.Delivered -> {
                repo.updateState(id, PrintJobState.SENT_UNCONFIRMED, 1f)
                repo.finish(id, PrintJobState.SENT_UNCONFIRMED, null)
            }
            is PrintOutcome.Cancelled -> repo.finish(id, PrintJobState.CANCELLED, "Dibatalkan oleh pengguna")
            is PrintOutcome.Failed -> {
                repo.updateState(id, PrintJobState.FAILED, 0f, outcome.message)
                repo.finish(id, PrintJobState.FAILED, outcome.message)
            }
        }
    }

    fun cancel(jobId: Long) {
        cancelled.add(jobId)
        scope.launch { repo.cancel(jobId) }
    }

    /** Requeues a history entry when its source file/URI is still valid. */
    suspend fun retry(item: PrintHistoryEntity): Long? {
        val uri = item.sourceUri ?: return null
        val kind = runCatching { JobKind.valueOf(item.kind) }.getOrDefault(JobKind.DOCUMENT)
        val settings = if (item.settingsJson.isBlank()) {
            com.altomedia.altoprint.core.model.PrintSettings()
        } else {
            repo.decodeSettings(item.settingsJson)
        }
        val id = repo.enqueue(
            title = "${item.title} (ulang)",
            kind = kind,
            sourceUri = uri,
            settings = settings,
            pages = item.pages.coerceAtLeast(1),
            pageSelection = item.pageSelection
        )
        requestProcessing()
        return id
    }
}
