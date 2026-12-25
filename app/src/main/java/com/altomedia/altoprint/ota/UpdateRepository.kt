package com.altomedia.altoprint.ota

import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheck {
    data class Available(val info: UpdateInfo) : UpdateCheck
    data object UpToDate : UpdateCheck
    data class Failed(val message: String) : UpdateCheck
}

sealed interface DownloadResult {
    data class Success(val file: File) : DownloadResult
    data class Failed(val message: String) : DownloadResult
}

sealed interface SignatureResult {
    data object Valid : SignatureResult
    data class Invalid(val reason: String) : SignatureResult
}

sealed interface InstallResult {
    data object Started : InstallResult
    data class NeedsPermission(val settingsIntent: Intent) : InstallResult
    data class Failed(val message: String) : InstallResult
}

/**
 * Direct-APK OTA: HTTPS manifest, SHA-256 verification, signing-certificate
 * comparison against the installed app, then the standard Android package
 * installer. Nothing is installed silently.
 */
class UpdateRepository(private val context: Context) {

    fun downloadDirectory(): File = File(context.filesDir, "updates").apply { mkdirs() }

    suspend fun check(manifestUrl: String, currentVersionCode: Int): UpdateCheck = withContext(Dispatchers.IO) {
        try {
            val uri = URL(manifestUrl)
            if (uri.protocol != "https") return@withContext UpdateCheck.Failed("Manifest wajib HTTPS")
            val cacheBustedUrl = URL(
                buildString {
                    append(manifestUrl)
                    append(if (manifestUrl.contains('?')) '&' else '?')
                    append("t=")
                    append(System.currentTimeMillis())
                }
            )
            val connection = (cacheBustedUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    return@withContext UpdateCheck.Failed("Server manifest merespons ${connection.responseCode}")
                }
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val manifest = UpdateManifestParser.parse(text)
                val errors = UpdateManifestParser.validate(manifest)
                if (errors.isNotEmpty()) return@withContext UpdateCheck.Failed(errors.joinToString(" "))
                if (!UpdateManifestParser.isNewer(manifest, currentVersionCode)) {
                    return@withContext UpdateCheck.UpToDate
                }
                UpdateCheck.Available(
                    UpdateInfo(
                        manifest = manifest,
                        isNewer = true,
                        isMandatory = UpdateManifestParser.isMandatory(manifest, currentVersionCode)
                    )
                )
            } finally {
                connection.disconnect()
            }
        } catch (t: Throwable) {
            UpdateCheck.Failed(t.message ?: "Pemeriksaan update gagal")
        }
    }

    suspend fun download(
        manifest: UpdateManifest,
        onProgress: (Float?) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        var target: File? = null
        try {
            if (!UpdatePolicy.isAllowedApkUrl(manifest.apkUrl)) {
                return@withContext DownloadResult.Failed("URL APK tidak diizinkan")
            }
            val dir = downloadDirectory()
            dir.listFiles()?.forEach { stale -> stale.delete() }
            target = File(dir, "altoprint-update-${manifest.versionCode}.apk")
            val manager = context.getSystemService(DownloadManager::class.java)
                ?: return@withContext DownloadResult.Failed("DownloadManager tidak tersedia")
            val request = DownloadManager.Request(Uri.parse(manifest.apkUrl))
                .setTitle("AltoPrint ${manifest.versionName}")
                .setDescription("Mengunduh pembaruan aplikasi")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    "altoprint-update-${manifest.versionCode}.apk"
                )
            val downloadId = manager.enqueue(request)
            try {
                onProgress(0f)
                while (currentCoroutineContext().isActive) {
                    val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
                    cursor.use { c ->
                        if (!c.moveToFirst()) {
                            return@withContext DownloadResult.Failed("Unduhan tidak ditemukan")
                        }
                        val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val downloaded = c.getLong(
                            c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        )
                        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        if (total > 0) onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                val uri = manager.getUriForDownloadedFile(downloadId)
                                    ?: return@withContext DownloadResult.Failed("Berkas unduhan tidak tersedia")
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    FileOutputStream(target).use { output -> input.copyTo(output, 64 * 1024) }
                                } ?: return@withContext DownloadResult.Failed("Tidak dapat membaca unduhan")
                                val written = target.length()
                                if (manifest.sizeBytes > 0 && written != manifest.sizeBytes) {
                                    target.delete()
                                    manager.remove(downloadId)
                                    return@withContext DownloadResult.Failed(
                                        "Ukuran paket tidak cocok ($written != ${manifest.sizeBytes})"
                                    )
                                }
                                val hash = sha256(target)
                                manager.remove(downloadId)
                                if (!hash.equals(manifest.sha256, ignoreCase = true)) {
                                    target.delete()
                                    return@withContext DownloadResult.Failed("Checksum SHA-256 tidak cocok")
                                }
                                onProgress(1f)
                                return@withContext DownloadResult.Success(target)
                            }
                            DownloadManager.STATUS_FAILED -> {
                                val reason = c.getInt(
                                    c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                                )
                                manager.remove(downloadId)
                                return@withContext DownloadResult.Failed("Unduhan gagal (kode $reason)")
                            }
                            else -> Unit
                        }
                    }
                    delay(500)
                }
                manager.remove(downloadId)
                DownloadResult.Failed("Unduhan dibatalkan")
            } catch (t: Throwable) {
                manager.remove(downloadId)
                throw t
            }
        } catch (t: Throwable) {
            target?.delete()
            DownloadResult.Failed(t.message ?: "Unduhan gagal")
        }
    }

    fun sha256(file: File): String? {
        if (!file.exists()) return null
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Throwable) {
            null
        }
    }

    fun verifySignature(apkFile: File): SignatureResult {
        return try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val archive = pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
                ?: return SignatureResult.Invalid("APK tidak dapat dibaca")
            if (archive.packageName != context.packageName) {
                return SignatureResult.Invalid("applicationId paket berbeda")
            }
            @Suppress("DEPRECATION")
            val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            val archiveSigs = archive.signatures.orEmpty().map { it.toCharsString() }.toSet()
            @Suppress("DEPRECATION")
            val installedSigs = installed.signatures.orEmpty().map { it.toCharsString() }.toSet()
            if (archiveSigs.isEmpty() || installedSigs.isEmpty()) {
                SignatureResult.Invalid("Tanda tangan tidak tersedia")
            } else if (archiveSigs.intersect(installedSigs).isEmpty()) {
                SignatureResult.Invalid("Sertifikat penandatangan berbeda dengan aplikasi terpasang")
            } else {
                SignatureResult.Valid
            }
        } catch (t: Throwable) {
            SignatureResult.Invalid(t.message ?: "Verifikasi tanda tangan gagal")
        }
    }

    fun canInstallPackages(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true

    fun unknownSourcesSettingsIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun install(apkFile: File): InstallResult {
        if (!canInstallPackages()) {
            return InstallResult.NeedsPermission(unknownSourcesSettingsIntent())
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Started
        } catch (t: Throwable) {
            InstallResult.Failed(t.message ?: "Tidak dapat membuka installer")
        }
    }
}
