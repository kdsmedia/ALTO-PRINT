package com.altomedia.altoprint.data.repo

import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintJob
import com.altomedia.altoprint.core.model.PrintJobState
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.data.db.AppDatabase
import com.altomedia.altoprint.data.db.PrintHistoryEntity
import com.altomedia.altoprint.data.db.PrintJobEntity
import com.altomedia.altoprint.data.db.PrintPresetEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class PrintRepository(db: AppDatabase) {
    private val jobDao = db.printJobDao()
    private val historyDao = db.printHistoryDao()
    private val presetDao = db.printPresetDao()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val activeJobs: Flow<List<PrintJob>> = jobDao.observeAll().map { list -> list.map { it.toDomain() } }
    val activeCount: Flow<Int> = jobDao.observeActiveCount()
    val history: Flow<List<PrintHistoryEntity>> = historyDao.observeAll()
    val presets: Flow<List<PrintPresetEntity>> = presetDao.observeAll()

    fun decodeSettings(text: String): PrintSettings =
        runCatching { json.decodeFromString(PrintSettings.serializer(), text) }
            .getOrDefault(PrintSettings())

    fun encodeSettings(settings: PrintSettings): String =
        json.encodeToString(PrintSettings.serializer(), settings)

    suspend fun enqueue(
        title: String,
        kind: JobKind,
        sourceUri: String?,
        settings: PrintSettings,
        pages: Int,
        pageSelection: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        return jobDao.insert(
            PrintJobEntity(
                title = title,
                kind = kind.name,
                sourceUri = sourceUri,
                pageSelection = pageSelection,
                settingsJson = encodeSettings(settings),
                pages = pages,
                copies = settings.copies,
                status = PrintJobState.QUEUED.name,
                progress = 0f,
                error = null,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun nextPending(): PrintJobEntity? = jobDao.nextPending()

    suspend fun jobById(id: Long): PrintJobEntity? = jobDao.byId(id)

    suspend fun updateState(
        id: Long,
        state: PrintJobState,
        progress: Float = 0f,
        error: String? = null
    ) {
        val job = jobDao.byId(id) ?: return
        jobDao.update(job.copy(status = state.name, progress = progress, error = error, updatedAt = System.currentTimeMillis()))
    }

    suspend fun finish(id: Long, state: PrintJobState, error: String?) {
        val job = jobDao.byId(id) ?: return
        val settings = decodeSettings(job.settingsJson)
        historyDao.insert(
            PrintHistoryEntity(
                title = job.title,
                kind = job.kind,
                sourceUri = job.sourceUri,
                settingsJson = job.settingsJson,
                pageSelection = job.pageSelection,
                pages = job.pages,
                paper = settings.paper.displayName,
                copies = job.copies,
                colorMode = settings.colorMode.name,
                quality = settings.quality.name,
                status = state.name,
                error = error,
                printedAt = System.currentTimeMillis()
            )
        )
        jobDao.delete(id)
    }

    suspend fun cancel(id: Long) = jobDao.cancel(id, System.currentTimeMillis())
    suspend fun remove(id: Long) = jobDao.delete(id)
    suspend fun resetInterrupted() = jobDao.resetInterrupted(System.currentTimeMillis())

    suspend fun deleteHistory(id: Long) = historyDao.delete(id)
    suspend fun clearHistory() = historyDao.clear()
    suspend fun pruneHistory(retentionDays: Int) {
        if (retentionDays <= 0) return
        val before = System.currentTimeMillis() - retentionDays.toLong() * 24 * 60 * 60 * 1000
        historyDao.deleteOlderThan(before)
    }

    suspend fun savePreset(name: String, settings: PrintSettings): Long =
        presetDao.insert(PrintPresetEntity(name = name, settingsJson = encodeSettings(settings), createdAt = System.currentTimeMillis()))
    suspend fun deletePreset(preset: PrintPresetEntity) = presetDao.delete(preset)
    suspend fun renamePreset(id: Long, name: String) = presetDao.rename(id, name)

    private fun PrintJobEntity.toDomain(): PrintJob = PrintJob(
        id = id,
        title = title,
        kind = runCatching { JobKind.valueOf(kind) }.getOrDefault(JobKind.DOCUMENT),
        sourceUri = sourceUri,
        settings = decodeSettings(settingsJson),
        pages = pages,
        copies = copies,
        state = runCatching { PrintJobState.valueOf(status) }.getOrDefault(PrintJobState.QUEUED),
        progress = progress,
        error = error,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
