package com.altomedia.altoprint.ota

import android.content.Context
import android.os.SystemClock
import com.altomedia.altoprint.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val progress: Float?) : DownloadState
    data class Downloaded(val file: File, val signature: SignatureResult) : DownloadState
    data class Failed(val message: String) : DownloadState
}

/**
 * App-scoped OTA coordinator. Keeps checking/download state alive while the
 * user navigates, schedules the six-hour background check, restores a verified
 * download after process death, and posts a local notification when allowed.
 */
class UpdateManager(
    private val context: Context,
    private val repository: UpdateRepository,
    private val settings: SettingsRepository,
    private val currentVersionCode: Int,
    private val currentVersionName: String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("ota_download", Context.MODE_PRIVATE)
    private val checkMutex = Mutex()

    private val _checkState = MutableStateFlow<UpdateCheck?>(null)
    val checkState: StateFlow<UpdateCheck?> = _checkState.asStateFlow()

    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    private val _manualCheckResults = MutableSharedFlow<UpdateCheck>(extraBufferCapacity = 1)
    val manualCheckResults: SharedFlow<UpdateCheck> = _manualCheckResults.asSharedFlow()

    private val _dismissedVersion = MutableStateFlow(0)
    val dismissedVersion: StateFlow<Int> = _dismissedVersion.asStateFlow()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private var started = false
    private var downloadJob: Job? = null
    private var lastCheckStartedAt = 0L

    @Volatile
    private var foregroundChecked = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            restoreDownload()
            while (isActive) {
                val current = settings.settings.first()
                val now = System.currentTimeMillis()
                val due = current.lastUpdateCheck <= 0L ||
                    now - current.lastUpdateCheck >= UpdatePolicy.CHECK_INTERVAL_MS
                if (due && claimAutomaticCheck()) {
                    checkInternal(manual = false)
                }
                delay(UpdatePolicy.SCHEDULER_TICK_MS)
            }
        }
    }

    /** Runs a check on every app open, then at most every 15 minutes. */
    fun onForeground() {
        scope.launch {
            val current = settings.settings.first()
            val firstForeground = !foregroundChecked
            foregroundChecked = true
            val now = System.currentTimeMillis()
            val due = firstForeground || current.lastUpdateCheck <= 0L ||
                now - current.lastUpdateCheck >= UpdatePolicy.FOREGROUND_CHECK_INTERVAL_MS
            if (due && claimAutomaticCheck()) {
                checkInternal(manual = false)
            }
        }
    }

    fun checkNow(manual: Boolean = true) {
        scope.launch {
            val result = checkInternal(manual)
            if (manual) _manualCheckResults.tryEmit(result)
        }
    }

    fun dismissUpdate(versionCode: Int) {
        _dismissedVersion.value = versionCode
    }

    @Synchronized
    private fun claimAutomaticCheck(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastCheckStartedAt < 30_000L) return false
        lastCheckStartedAt = now
        return true
    }

    fun download(info: UpdateInfo) {
        if (downloadJob?.isActive == true) return
        val downloaded = _downloadState.value as? DownloadState.Downloaded
        if (downloaded != null) {
            if (downloaded.file.name == "altoprint-update-${info.manifest.versionCode}.apk") return
            clearDownload()
        }
        downloadJob = scope.launch {
            _downloadState.value = DownloadState.Downloading(0f)
            val result = repository.download(info.manifest) { progress ->
                _downloadState.value = DownloadState.Downloading(progress)
            }
            when (result) {
                is DownloadResult.Success -> {
                    when (val signature = repository.verifySignature(result.file)) {
                        is SignatureResult.Valid -> {
                            persistDownload(result.file, info.manifest)
                            _downloadState.value = DownloadState.Downloaded(result.file, signature)
                            _dismissedVersion.value = 0
                        }
                        is SignatureResult.Invalid -> {
                            result.file.delete()
                            clearDownloadPrefs()
                            _downloadState.value = DownloadState.Failed(signature.reason)
                        }
                    }
                }
                is DownloadResult.Failed -> {
                    _downloadState.value = DownloadState.Failed(result.message)
                    _dismissedVersion.value = 0
                }
            }
        }
    }

    fun notifyCurrent() {
        val manifest = (_checkState.value as? UpdateCheck.Available)?.info?.manifest ?: return
        if (UpdateNotifier.canNotify(context)) {
            UpdateNotifier.show(context, manifest)
            prefs.edit().putInt(KEY_NOTIFIED_VERSION, manifest.versionCode).apply()
        }
    }

    fun currentVersionName(): String = currentVersionName

    private suspend fun checkInternal(manual: Boolean): UpdateCheck = checkMutex.withLock {
        _checking.value = true
        try {
            val current = settings.settings.first()
            val result = repository.check(current.manifestUrl, currentVersionCode)
            _checkState.value = result
            settings.markChecked(System.currentTimeMillis())
            when (result) {
                is UpdateCheck.Available -> {
                    _dismissedVersion.value = 0
                    maybeNotify(result.info.manifest)
                }
                is UpdateCheck.UpToDate -> {
                    val downloadedVersion = prefs.getInt(KEY_VERSION, 0)
                    if (downloadedVersion in 1..currentVersionCode) {
                        clearDownload()
                    }
                }
                is UpdateCheck.Failed -> if (!manual) {
                    // Keep the failure visible on the dashboard/OTA screen; retry manually.
                }
            }
            result
        } finally {
            _checking.value = false
        }
    }

    private fun maybeNotify(manifest: UpdateManifest) {
        if (prefs.getInt(KEY_NOTIFIED_VERSION, 0) >= manifest.versionCode) return
        if (!UpdateNotifier.canNotify(context)) return
        UpdateNotifier.show(context, manifest)
        prefs.edit().putInt(KEY_NOTIFIED_VERSION, manifest.versionCode).apply()
    }

    private fun persistDownload(file: File, manifest: UpdateManifest) {
        prefs.edit()
            .putInt(KEY_VERSION, manifest.versionCode)
            .putString(KEY_PATH, file.absolutePath)
            .putString(KEY_SHA, manifest.sha256)
            .apply()
    }

    private fun restoreDownload() {
        val version = prefs.getInt(KEY_VERSION, 0)
        val path = prefs.getString(KEY_PATH, null)
        val expectedSha = prefs.getString(KEY_SHA, null)
        if (version <= 0 || path == null || expectedSha == null) return
        if (version <= currentVersionCode) {
            File(path).delete()
            clearDownloadPrefs()
            return
        }
        val file = File(path)
        if (!file.exists() || !repository.sha256(file).equals(expectedSha, ignoreCase = true)) {
            file.delete()
            clearDownloadPrefs()
            return
        }
        when (val signature = repository.verifySignature(file)) {
            is SignatureResult.Valid -> {
                _downloadState.value = DownloadState.Downloaded(file, signature)
            }
            is SignatureResult.Invalid -> {
                file.delete()
                clearDownloadPrefs()
            }
        }
    }

    private fun clearDownload() {
        (_downloadState.value as? DownloadState.Downloaded)?.file?.delete()
        clearDownloadPrefs()
        _downloadState.value = DownloadState.Idle
    }

    private fun clearDownloadPrefs() {
        prefs.edit()
            .remove(KEY_VERSION)
            .remove(KEY_PATH)
            .remove(KEY_SHA)
            .apply()
    }

    private companion object {
        const val KEY_VERSION = "downloaded_version"
        const val KEY_PATH = "downloaded_path"
        const val KEY_SHA = "downloaded_sha"
        const val KEY_NOTIFIED_VERSION = "notified_version"
    }
}
