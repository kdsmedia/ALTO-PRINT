package com.altomedia.altoprint.di

import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A single print draft shared between the print screens and the preview screen. */
data class PrintDraft(
    val title: String,
    val kind: JobKind,
    val sourceUris: List<String>,
    val pageSelection: String?,
    val pageCount: Int,
    val settings: PrintSettings
) {
    val sourceUri: String get() = sourceUris.joinToString("\n")
}

class PrintDraftStore {
    private val _current = MutableStateFlow<PrintDraft?>(null)
    val current: StateFlow<PrintDraft?> = _current.asStateFlow()

    fun set(draft: PrintDraft) {
        _current.value = draft
    }

    fun update(transform: (PrintDraft?) -> PrintDraft?) {
        _current.value = transform(_current.value)
    }

    fun clear() {
        _current.value = null
    }
}
