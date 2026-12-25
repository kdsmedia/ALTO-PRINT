package com.altomedia.altoprint.ota

import android.content.Context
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
import java.io.IOException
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
        var partial: File? = null
        try {
            if (!UpdatePolicy.isAllowedApkUrl(manifest.apkUrl)) {
                return@withContext DownloadResult.Failed("URL APK tidak diizinkan")
            }
            val dir = downloadDirectory()
            dir.listFiles()?.forEach { stale -> stale.delete() }
            target = File(dir, "altoprint-update-${manifest.versionCode}.apk")
            partial = File(dir, "${target.name}.part")
            val connection = openDownloadConnection(manifest.apkUrl)
            try {
                val responseLength = connection.contentLengthLong
                val total = when {
                    responseLength > 0 -> responseLength
                    manifest.sizeBytes > 0 -> manifest.sizeBytes
                    else -> -1L
                }
                onProgress(if (total > 0) 0f else null)
                connection.inputStream.use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = 0L
                        var lastPercent = -1
                        while (currentCoroutineContext().isActive) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val progress = if (total > 0) {
                                (downloaded.toFloat() / total).coerceIn(0f, 1f)
                            } else null
                            val percent = progress?.let { (it * 100).toInt() } ?: -1
                            if (percent != lastPercent) {
                                onProgress(progress)
                                lastPercent = percent
                            }
                        }
                        output.flush()
                    }
                }
            } finally {
                connection.disconnect()
            }
            if (!currentCoroutineContext().isActive) {
                partial.delete()
                return@withContext DownloadResult.Failed("Unduhan dibatalkan")
            }
            val written = partial.length()
            if (written <= 0L) {
                partial.delete()
                return@withContext DownloadResult.Failed("Berkas unduhan kosong")
            }
            if (manifest.sizeBytes > 0 && written != manifest.sizeBytes) {
                partial.delete()
                return@withContext DownloadResult.Failed(
                    "Ukuran paket tidak cocok ($written != ${manifest.sizeBytes})"
                )
            }
            val hash = sha256(partial)
            if (!hash.equals(manifest.sha256, ignoreCase = true)) {
                partial.delete()
                return@withContext DownloadResult.Failed("Checksum SHA-256 tidak cocok")
            }
            if (target.exists()) target.delete()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            onProgress(1f)
            DownloadResult.Success(target)
        } catch (t: Throwable) {
            partial?.delete()
            target?.delete()
            DownloadResult.Failed(t.message ?: "Unduhan gagal")
        }
    }

    private fun openDownloadConnection(url: String): HttpURLConnection {
        var current = URL(url)
        repeat(6) {
            val connection = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("Accept", "application/vnd.android.package-archive")
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "AltoPrint-Android")
            }
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw IOException("Pengalihan tanpa lokasi")
                current = URL(current, location)
            } else {
                if (code !in 200..299) {
                    connection.disconnect()
                    throw IOException("Server APK merespons $code")
                }
                return connection
            }
        }
        throw IOException("Terlalu banyak pengalihan")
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
