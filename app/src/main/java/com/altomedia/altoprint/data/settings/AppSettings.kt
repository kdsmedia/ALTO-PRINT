package com.altomedia.altoprint.data.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val defaultFolderUri: String? = null,
    val historyRetentionDays: Int = 90,
    val autoCheckUpdates: Boolean = true,
    val manifestUrl: String = DEFAULT_MANIFEST_URL,
    val lastUpdateCheck: Long = 0L,
    val lastSeenVersionCode: Int = 0
) {
    companion object {
        const val DEFAULT_MANIFEST_URL =
            "https://raw.githubusercontent.com/kdsmedia/ALTO-PRINT/main/ALTOMEDIA/version.json"
    }
}
