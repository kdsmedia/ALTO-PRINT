package com.altomedia.altoprint.ui.screens

import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactSupport
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.data.settings.ThemeMode
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.ConfirmDialog
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.NavigationRow
import com.altomedia.altoprint.ui.components.PillTabs
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SwitchRow
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.openPlayStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var showClearHistory by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(0) }

    fun computeCache() {
        cacheBytes = runCatching {
            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    LaunchedEffect(Unit) { computeCache() }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch {
                container.settings.setDefaultFolder(uri.toString())
                message = "Folder ekspor disimpan."
            }
        }
    }

    AppScaffold(title = "Pengaturan Aplikasi", onBack = onBack) {
        ScreenScroll {
            PillTabs(
                labels = listOf("Tema", "Data", "Tentang"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
            if (tab == 0) {
            SectionTitle("Tema")
            GlassCard {
                Text("Tema aplikasi", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.04f),
                                    RoundedCornerShape(14.dp)
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.10f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { scope.launch { container.settings.setTheme(mode) } }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "Sistem"
                                    ThemeMode.LIGHT -> "Terang"
                                    ThemeMode.DARK -> "Gelap"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            }
            if (tab == 1) {
            SectionTitle("Penyimpanan")
            GlassCard {
                LabeledDropdown(
                    label = "Simpan riwayat",
                    options = listOf(0, 30, 90, 180, 365),
                    selected = settings.historyRetentionDays,
                    display = { if (it == 0) "Selamanya" else "$it hari" },
                    onSelect = { days ->
                        scope.launch {
                            container.settings.setRetention(days)
                            container.printRepository.pruneHistory(days)
                            message = "Kebijakan riwayat diperbarui."
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                KeyValueRow(
                    "Folder ekspor",
                    settings.defaultFolderUri?.let { uri ->
                        runCatching {
                            DocumentFile.fromTreeUri(context, android.net.Uri.parse(uri))?.name
                        }.getOrNull()
                    } ?: "Belum dipilih (memakai folder aplikasi)"
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Pilih folder ekspor", icon = Icons.Outlined.FolderOpen) {
                    folderLauncher.launch(null)
                }
                if (settings.defaultFolderUri != null) {
                    SecondaryButton("Hapus pilihan folder") {
                        scope.launch { container.settings.setDefaultFolder(null) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Ukuran cache", formatBytes(cacheBytes))
                SecondaryButton("Hapus cache", icon = Icons.Outlined.DeleteSweep) {
                    scope.launch {
                        val deleted = withContext(Dispatchers.IO) {
                            runCatching {
                                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            }
                        }
                        computeCache()
                        message = if (deleted.isSuccess) "Cache dibersihkan." else "Gagal membersihkan cache."
                    }
                }
            }

            SectionTitle("Riwayat & data")
            GlassCard {
                SecondaryButton("Bersihkan riwayat cetak", icon = Icons.Outlined.History) {
                    showClearHistory = true
                }
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Reset semua pengaturan", icon = Icons.Outlined.RestartAlt) {
                    showReset = true
                }
            }

            SectionTitle("Pembaruan")
            GlassCard {
                SwitchRow(
                    title = "Periksa pembaruan otomatis",
                    subtitle = "Hanya memeriksa manifest HTTPS saat aplikasi dibuka.",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = { scope.launch { container.settings.setAutoCheck(it) } }
                )
                KeyValueRow("Manifest", settings.manifestUrl)
                SecondaryButton("Buka pembaruan aplikasi", icon = Icons.Outlined.SystemUpdate) {
                    onNavigate("ota")
                }
            }

            }
            if (tab == 2) {
            GlassCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(0.dp))
                    Column(Modifier.padding(start = 10.dp).weight(1f)) {
                        Text("Tentang ALTOPRINT", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "v${BuildConfig.VERSION_NAME} · ALTOMEDIA INDONESIA",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            GlassCard(padding = 4) {
                NavigationRow("Privacy Policy", "Data lokal, izin, penghapusan", Icons.Outlined.PrivacyTip) { onNavigate("privacy") }
                NavigationRow("Lisensi", "Lisensi open source dan NOTICE", Icons.Outlined.Policy) { onNavigate("about") }
                NavigationRow("Syarat & Ketentuan", "Batas tanggung jawab penggunaan", Icons.Outlined.Info) { onNavigate("disclaimer") }
                NavigationRow("Versi", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", Icons.Outlined.Info) { onNavigate("ota") }
                NavigationRow("Beri Rating", "Play Store", Icons.Outlined.Star) { openPlayStore(context) }
            }

            }
            if (message != null) {
                InfoBanner(text = message!!, tone = Tone.INFO)
            }

            InfoBanner(
                title = "Data lokal",
                text = "Berkas, riwayat, dan pengaturan disimpan di perangkat ini. " +
                    "Tidak ada unggahan dokumen ke server.",
                tone = Tone.NEUTRAL
            )
            Text(
                "© 2026 ALTOMEDIA INDONESIA · AltoPrint v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showClearHistory) {
        ConfirmDialog(
            title = "Bersihkan riwayat?",
            message = "Semua entri riwayat cetak akan dihapus permanen.",
            onConfirm = {
                showClearHistory = false
                scope.launch {
                    container.printRepository.clearHistory()
                    message = "Riwayat dibersihkan."
                }
            },
            onDismiss = { showClearHistory = false }
        )
    }
    if (showReset) {
        ConfirmDialog(
            title = "Reset pengaturan?",
            message = "Tema, folder, retensi, dan preferensi pembaruan akan dikembalikan ke bawaan. " +
                "Berkas dan riwayat tidak dihapus.",
            confirmLabel = "Reset",
            onConfirm = {
                showReset = false
                scope.launch {
                    container.settings.reset()
                    message = "Pengaturan direset."
                }
            },
            onDismiss = { showReset = false }
        )
    }
}
