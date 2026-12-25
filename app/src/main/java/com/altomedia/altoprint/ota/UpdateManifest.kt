package com.altomedia.altoprint.ota

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Schema for `ALTOMEDIA/version.json`. Field names deliberately match the
 * file consumed by the OTA pipeline, including snake_case keys.
 */
@Serializable
data class UpdateManifest(
    @SerialName("app_name") val appName: String = "AltoPrint",
    @SerialName("version_name") val versionName: String,
    @SerialName("version_code") val versionCode: Int,
    @SerialName("minimum_version_code") val minimumVersionCode: Int = 0,
    val mandatory: Boolean = false,
    @SerialName("apk_file") val apkFile: String = "",
    @SerialName("apk_url") val apkUrl: String,
    val sha256: String,
    @SerialName("release_date") val releaseDate: String? = null,
    val title: String = "Pembaruan AltoPrint",
    val description: String = "",
    val changelog: List<String> = emptyList(),
    @SerialName("size_bytes") val sizeBytes: Long = 0L
)

data class UpdateInfo(
    val manifest: UpdateManifest,
    val isNewer: Boolean,
    val isMandatory: Boolean
)

object UpdatePolicy {
    private const val RAW_PREFIX =
        "https://raw.githubusercontent.com/kdsmedia/ALTO-PRINT/main/ALTOMEDIA/"

    /** Only APKs published by ALTOMEDIA in this repository are accepted. */
    const val APK_PREFIX = RAW_PREFIX
    const val DEFAULT_MANIFEST_URL = "${RAW_PREFIX}version.json"

    /** Reference implementation checks every six hours. */
    const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    const val FOREGROUND_CHECK_INTERVAL_MS = 15L * 60L * 1000L
    const val SCHEDULER_TICK_MS = 60L * 1000L

    fun isAllowedApkUrl(url: String): Boolean =
        url.startsWith(APK_PREFIX, ignoreCase = true) && url.endsWith(".apk", ignoreCase = true)
}

object UpdateManifestParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    fun parse(text: String): UpdateManifest = json.decodeFromString(UpdateManifest.serializer(), text)

    fun validate(manifest: UpdateManifest): List<String> {
        val errors = mutableListOf<String>()
        if (!manifest.appName.equals("AltoPrint", ignoreCase = true)) {
            errors.add("app_name harus AltoPrint.")
        }
        if (manifest.versionCode <= 0) errors.add("version_code tidak valid.")
        if (manifest.versionName.isBlank()) errors.add("version_name kosong.")
        if (manifest.minimumVersionCode < 0) errors.add("minimum_version_code tidak valid.")
        if (manifest.apkFile.isBlank()) {
            errors.add("apk_file wajib diisi.")
        } else if (!manifest.apkUrl.substringAfterLast('/').equals(manifest.apkFile, ignoreCase = true)) {
            errors.add("apk_file tidak cocok dengan nama berkas pada apk_url.")
        }
        if (!UpdatePolicy.isAllowedApkUrl(manifest.apkUrl)) {
            errors.add("URL APK harus dari ${UpdatePolicy.APK_PREFIX} dan berakhiran .apk.")
        }
        if (!manifest.sha256.matches(Regex("^[a-fA-F0-9]{64}$"))) {
            errors.add("SHA-256 tidak valid (64 hex).")
        }
        if (manifest.sizeBytes < 0) errors.add("size_bytes tidak valid.")
        if (manifest.changelog.any { it.isBlank() }) errors.add("changelog berisi baris kosong.")
        return errors
    }

    /** True when [manifest] is a newer build than [currentVersionCode]. */
    fun isNewer(manifest: UpdateManifest, currentVersionCode: Int): Boolean =
        manifest.versionCode > currentVersionCode

    fun isMandatory(manifest: UpdateManifest, currentVersionCode: Int): Boolean =
        manifest.mandatory || currentVersionCode < manifest.minimumVersionCode
}
