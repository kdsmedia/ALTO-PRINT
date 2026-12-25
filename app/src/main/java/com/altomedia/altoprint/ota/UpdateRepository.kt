package com.altomedia.altoprint.ota

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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

    suspend fun check(manifestUrl: String, currentVersionCode: Int): UpdateCheck = withContext(Dispatchers.IO) {
        try {
            val uri = URL(manifestUrl)
            if (uri.protocol != "https") return@withContext UpdateCheck.Failed("Manifest wajib HTTPS")
            val connection = (uri.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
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
        onProgress: (Float) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        var target: File? = null
        try {
            if (!manifest.apkUrl.startsWith("https://")) {
                return@withContext DownloadResult.Failed("URL APK wajib HTTPS")
            }
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            target = File(dir, "altoprint-${manifest.versionCode}.apk")
            val connection = (URL(manifest.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                if (connection.responseCode !in 200..299) {
                    return@withContext DownloadResult.Failed("Unduhan gagal (${connection.responseCode})")
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var written = 0L
                val total = manifest.sizeBytes.coerceAtLeast(1)
                connection.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            written += read
                            onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                if (written != manifest.sizeBytes) {
                    target.delete()
                    return@withContext DownloadResult.Failed("Ukuran paket tidak cocok (${written} != ${manifest.sizeBytes})")
                }
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                if (!hash.equals(manifest.sha256, ignoreCase = true)) {
                    target.delete()
                    return@withContext DownloadResult.Failed("Checksum SHA-256 tidak cocok")
                }
                DownloadResult.Success(target)
            } finally {
                connection.disconnect()
            }
        } catch (t: Throwable) {
            target?.delete()
            DownloadResult.Failed(t.message ?: "Unduhan gagal")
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
