package com.altomedia.altoprint.core.model

enum class JobKind { PHOTO, DOCUMENT, PDF, CODE, TEST }

enum class PrintJobState(val label: String, val isActive: Boolean) {
    QUEUED("Menunggu", true),
    RENDERING("Merender", true),
    SENDING("Mengirim data", true),
    SENT_UNCONFIRMED("Data terkirim \u2013 menunggu printer", false),
    COMPLETED("Selesai", false),
    FAILED("Gagal", false),
    CANCELLED("Dibatalkan", false),
    PAUSED("Ditunda", true);
}

data class PrintJob(
    val id: Long = 0,
    val title: String,
    val kind: JobKind,
    val sourceUri: String?,
    val settings: PrintSettings,
    val pages: Int,
    val copies: Int,
    val state: PrintJobState,
    val progress: Float,
    val error: String?,
    val createdAt: Long,
    val updatedAt: Long
)
