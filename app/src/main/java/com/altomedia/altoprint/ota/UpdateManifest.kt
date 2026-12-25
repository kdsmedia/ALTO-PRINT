package com.altomedia.altoprint.ota

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val changelog: String = "",
    val apkUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val minSupportedVersionCode: Int = 0,
    val mandatory: Boolean = false,
    val releasedAt: String? = null
)

data class UpdateInfo(
    val manifest: UpdateManifest,
    val isNewer: Boolean,
    val isMandatory: Boolean
)

object UpdateManifestParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    fun parse(text: String): UpdateManifest = json.decodeFromString(UpdateManifest.serializer(), text)

    fun validate(manifest: UpdateManifest): List<String> {
        val errors = mutableListOf<String>()
        if (manifest.versionCode <= 0) errors.add("versionCode tidak valid.")
        if (manifest.versionName.isBlank()) errors.add("versionName kosong.")
        if (!manifest.apkUrl.startsWith("https://")) errors.add("URL APK wajib HTTPS.")
        if (manifest.sizeBytes <= 0) errors.add("Ukuran paket tidak valid.")
        if (!manifest.sha256.matches(Regex("^[a-fA-F0-9]{64}$"))) errors.add("SHA-256 tidak valid (64 hex).")
        if (manifest.minSupportedVersionCode < 0) errors.add("minSupportedVersionCode tidak valid.")
        return errors
    }

    /** True when [manifest] is a newer build than [currentVersionCode]. */
    fun isNewer(manifest: UpdateManifest, currentVersionCode: Int): Boolean =
        manifest.versionCode > currentVersionCode

    fun isMandatory(manifest: UpdateManifest, currentVersionCode: Int): Boolean =
        manifest.mandatory || currentVersionCode < manifest.minSupportedVersionCode
}
