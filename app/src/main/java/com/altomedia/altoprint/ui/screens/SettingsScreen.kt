package com.altomedia.altoprint.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactSupport
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.data.settings.ThemeMode
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.usb.UsbConnectionState
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.ConfirmDialog
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.NavigationRow
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusDot
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import com.altomedia.altoprint.ui.util.openPlayStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val activeCount by container.printRepository.activeCount.collectAsStateWithLifecycle(initialValue = 0)
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val connected = usbState as? UsbConnectionState.Connected
    var showClearHistory by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }
    val checking by container.updateManager.checking.collectAsStateWithLifecycle()
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var updateTone by remember { mutableStateOf(Tone.INFO) }

    fun computeCache() {
        cacheBytes = runCatching {
            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    LaunchedEffect(Unit) { computeCache() }

    LaunchedEffect(Unit) {
        container.updateManager.manualCheckResults.collect { result ->
            when (result) {
                is UpdateCheck.UpToDate -> {
                    updateTone = Tone.SUCCESS
                    updateMessage = "Aplikasi sudah menggunakan versi terbaru (v${BuildConfig.VERSION_NAME})."
                }
                is UpdateCheck.Failed -> {
                    updateTone = Tone.ERROR
                    updateMessage = result.message
                }
                is UpdateCheck.Available -> updateMessage = null
            }
        }
    }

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

    AppScaffold(
        title = "Pengaturan Aplikasi",
        subtitle = "Preferensi, data, dan informasi",
        onBack = onBack
    ) {
        ScreenScroll {
            SectionTitle("Ringkasan status")
            GlassCard(padding = 12) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactStatus(
                        "Koneksi",
                        if (connected != null) "Online" else "Offline",
                        if (connected != null) ConnectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        Modifier.weight(1f)
                    )
                    StatusDivider()
                    CompactStatus(
                        "Antrean",
                        activeCount.toString(),
                        MaterialTheme.colorScheme.primary,
                        Modifier.weight(1f)
                    )
                    StatusDivider()
                    CompactStatus(
                        "Riwayat",
                        history.size.toString(),
                        Color(0xFFF5C451),
                        Modifier.weight(1f)
                    )
                    StatusDivider()
                    CompactStatus(
                        "Mode",
                        "USB OTG",
                        Color(0xFF8B9DFF),
                        Modifier.weight(1f)
                    )
                }
            }

            SectionTitle("Tampilan")
            GlassCard {
                Text("Tema aplikasi", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val shape = RoundedCornerShape(12.dp)
                        val accent = MaterialTheme.colorScheme.primary
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                        }
                        val fillTop = when {
                            selected -> accent.copy(alpha = if (dark) 0.22f else 0.14f)
                            dark -> Color.White.copy(alpha = 0.05f)
                            else -> Color(0xFFF4F7FB)
                        }
                        val fillBottom = when {
                            selected -> accent.copy(alpha = if (dark) 0.10f else 0.06f)
                            dark -> Color.White.copy(alpha = 0.02f)
                            else -> Color.White
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .shadow(
                                    if (selected) 5.dp else 1.dp,
                                    shape,
                                    clip = false,
                                    ambientColor = accent.copy(alpha = if (selected) 0.28f else 0.08f),
                                    spotColor = accent.copy(alpha = if (selected) 0.28f else 0.08f)
                                )
                                .clip(shape)
                                .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
                                .border(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.85f)
                                    else if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFFDCE3EC),
                                    shape
                                )
                                .clickable { scope.launch { container.settings.setTheme(mode) } }
                                .padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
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

            SectionTitle("Penyimpanan & riwayat")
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
                            DocumentFile.fromTreeUri(context, Uri.parse(uri))?.name
                        }.getOrNull()
                    } ?: "Belum dipilih (memakai folder aplikasi)"
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryButton(
                        "Pilih folder ekspor",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.FolderOpen
                    ) {
                        folderLauncher.launch(null)
                    }
                    if (settings.defaultFolderUri != null) {
                        IconAction3D(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus pilihan folder",
                            onClick = { scope.launch { container.settings.setDefaultFolder(null) } },
                            size = 42.dp,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Ukuran cache", formatBytes(cacheBytes))
                Spacer(Modifier.height(8.dp))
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

            SectionTitle("Pemeliharaan data")
            GlassCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryButton(
                        "Bersihkan riwayat",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.History
                    ) {
                        showClearHistory = true
                    }
                    SecondaryButton(
                        "Reset",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.RestartAlt
                    ) {
                        showReset = true
                    }
                }
            }

            GlassCard {
                SecondaryButton(
                    if (checking) "MEMERIKSA PEMBARUAN…" else "PERIKSA PEMBARUAN",
                    icon = Icons.Outlined.Refresh,
                    enabled = !checking
                ) {
                    updateMessage = null
                    container.updateManager.checkNow(manual = true)
                }
                if (updateMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(
                        title = if (updateTone == Tone.SUCCESS) "Aplikasi sudah terbaru" else "Pemeriksaan gagal",
                        text = updateMessage!!,
                        tone = updateTone
                    )
                }
            }

            SectionTitle("Tentang & dukungan")
            GlassCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.Info, MaterialTheme.colorScheme.primary, size = 34)
                    Column(Modifier.padding(start = 10.dp).weight(1f)) {
                        Text("ALTOPRINT", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ALTOMEDIA INDONESIA",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            GlassCard(padding = 4) {
                NavigationRow("Kebijakan Privasi", "Data lokal, izin, penghapusan", Icons.Outlined.PrivacyTip) {
                    onNavigate("privacy")
                }
                NavigationRow("Lisensi & kredit", "Open source dan NOTICE", Icons.Outlined.Policy) {
                    onNavigate("about")
                }
                NavigationRow("Syarat & ketentuan", "Batas tanggung jawab penggunaan", Icons.Outlined.Info) {
                    onNavigate("disclaimer")
                }
                NavigationRow("Hubungi ALTOMEDIA", "Dukungan dan masukan", Icons.Outlined.ContactSupport) {
                    onNavigate("contact")
                }
                NavigationRow("Beri rating", "Play Store", Icons.Outlined.Star) {
                    openPlayStore(context)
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
                textAlign = TextAlign.Center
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

@Composable
private fun CompactStatus(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatusDot(dotColor, 5)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(26.dp)
            .background(AppBorder)
    )
}
