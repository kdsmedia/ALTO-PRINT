package com.altomedia.altoprint.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore("altoprint_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val FOLDER = stringPreferencesKey("default_folder")
        val RETENTION = intPreferencesKey("history_retention_days")
        val AUTO_UPDATE = booleanPreferencesKey("auto_update")
        val MANIFEST = stringPreferencesKey("manifest_url")
        val LAST_CHECK = longPreferencesKey("last_update_check")
        val LAST_SEEN = intPreferencesKey("last_seen_version")
    }

    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM),
            defaultFolderUri = p[Keys.FOLDER],
            historyRetentionDays = p[Keys.RETENTION] ?: 90,
            autoCheckUpdates = p[Keys.AUTO_UPDATE] ?: true,
            manifestUrl = p[Keys.MANIFEST] ?: AppSettings.DEFAULT_MANIFEST_URL,
            lastUpdateCheck = p[Keys.LAST_CHECK] ?: 0L,
            lastSeenVersionCode = p[Keys.LAST_SEEN] ?: 0
        )
    }

    suspend fun setTheme(mode: ThemeMode) = context.settingsStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setDefaultFolder(uri: String?) = context.settingsStore.edit {
        if (uri == null) it.remove(Keys.FOLDER) else it[Keys.FOLDER] = uri
    }
    suspend fun setRetention(days: Int) = context.settingsStore.edit { it[Keys.RETENTION] = days }
    suspend fun setAutoCheck(enabled: Boolean) = context.settingsStore.edit { it[Keys.AUTO_UPDATE] = enabled }
    suspend fun setManifestUrl(url: String) = context.settingsStore.edit { it[Keys.MANIFEST] = url }
    suspend fun markChecked(time: Long) = context.settingsStore.edit { it[Keys.LAST_CHECK] = time }
    suspend fun setLastSeenVersion(code: Int) = context.settingsStore.edit { it[Keys.LAST_SEEN] = code }
    suspend fun reset() = context.settingsStore.edit { it.clear() }
}
