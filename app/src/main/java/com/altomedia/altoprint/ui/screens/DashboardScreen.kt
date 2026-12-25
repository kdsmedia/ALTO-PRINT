package com.altomedia.altoprint.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ui.components.ActionCard
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.NavigationRow
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.StatBox
import com.altomedia.altoprint.ui.components.StatusDot
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DashboardAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val accent: Color
)

@Composable
fun DashboardScreen(onNavigate: (String) -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val state by container.usb.state.collectAsStateWithLifecycle()
    val devices by container.usb.devices.collectAsStateWithLifecycle()
    val activeCount by container.printRepository.activeCount.collectAsStateWithLifecycle(initialValue = 0)
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var updateCheck by remember { mutableStateOf<UpdateCheck?>(null) }

    LaunchedEffect(settings.autoCheckUpdates, settings.manifestUrl) {
        if (settings.autoCheckUpdates) {
            updateCheck = withContext(Dispatchers.IO) {
                container.updateRepository.check(settings.manifestUrl, BuildConfig.VERSION_CODE)
            }
            container.settings.markChecked(System.currentTimeMillis())
        }
    }

    val connected = state as? UsbConnectionState.Connected
    val printerName = connected?.info?.model ?: connected?.info?.deviceName ?: "Epson EcoTank L3210"
    val actions = listOf(
        DashboardAction("Cetak Foto", "Pilih banyak foto", Icons.Outlined.PhotoLibrary, "photo", AccentCyan),
        DashboardAction("Cetak Dokumen", "PDF, teks, gambar", Icons.Outlined.Description, "document", Color(0xFF8B9DFF)),
        DashboardAction("Cetak PDF", "Pilih halaman", Icons.Outlined.PictureAsPdf, "pdfprint", Color(0xFFFF8A80)),
        DashboardAction("Flatbed Scanner", "Pindai dokumen", Icons.Outlined.DocumentScanner, "scanner", ConnectedGreen),
        DashboardAction("Convert to PDF", "Susun dari gambar", Icons.Outlined.NoteAdd, "pdfbuilder", Color(0xFFF7C873)),
        DashboardAction("Queue & History", "Antrean dan riwayat", Icons.Outlined.History, "queue", Color(0xFFB79CFF))
    )

    AppScaffold(
        title = "ALTOPRINT",
        subtitle = "ALTOMEDIA INDONESIA",
        leading = {
            IconTile(Icons.Outlined.Print, ConnectedGreen, size = 38)
        },
        actions = {
            IconButton(onClick = { container.usb.refresh() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang USB")
            }
            IconButton(onClick = { onNavigate("settings") }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
            }
        }
    ) {
        ScreenScroll {
            GlassCard(padding = 16) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        Icons.Outlined.Print,
                        if (connected != null) ConnectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 46
                    )
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            printerName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusDot(
                                if (connected != null) ConnectedGreen
                                else if (state is UsbConnectionState.PermissionRequired) Color(0xFFF7C873)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                when (state) {
                                    is UsbConnectionState.Connected -> "USB OTG · Online"
                                    is UsbConnectionState.PermissionRequired -> "USB OTG · Perlu izin"
                                    is UsbConnectionState.Error -> "USB OTG · Bermasalah"
                                    else -> "USB OTG · Belum terhubung"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(state.statusLabel(), state.statusTone())
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(
                        label = "Print Queue",
                        value = activeCount.toString(),
                        accent = AccentCyan,
                        icon = Icons.Outlined.Print,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        label = "Recent",
                        value = history.size.toString(),
                        accent = ConnectedGreen,
                        icon = Icons.Outlined.History,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                when (val current = state) {
                    is UsbConnectionState.Connected -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton(
                                "Perangkat USB",
                                modifier = Modifier.weight(1f),
                                icon = Icons.Outlined.Usb
                            ) { onNavigate("usb") }
                            SecondaryButton(
                                "Detail status",
                                modifier = Modifier.weight(1f)
                            ) { onNavigate("status") }
                        }
                    }
                    is UsbConnectionState.PermissionRequired -> PrimaryButton(
                        "Izinkan akses USB",
                        icon = Icons.Outlined.Usb
                    ) { scope.launch { container.usb.connect(current.device.deviceId) } }
                    is UsbConnectionState.Error -> PrimaryButton("Coba lagi", icon = Icons.Outlined.Usb) {
                        val id = current.device?.deviceId ?: devices.firstOrNull()?.deviceId
                        if (id != null) scope.launch { container.usb.connect(id) } else container.usb.refresh()
                    }
                    else -> PrimaryButton(
                        if (devices.isEmpty()) "Cari printer" else "Hubungkan printer",
                        icon = Icons.Outlined.Usb
                    ) {
                        val id = devices.firstOrNull()?.deviceId
                        if (id != null) scope.launch { container.usb.connect(id) } else container.usb.refresh()
                    }
                }
                if (devices.isEmpty() && state !is UsbConnectionState.Connected) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tidak ada perangkat USB terdeteksi. Gunakan kabel OTG dan izinkan akses USB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            (updateCheck as? UpdateCheck.Available)?.let { available ->
                GlassCard(onClick = { onNavigate("ota") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.Refresh, AccentCyan, size = 38)
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Pembaruan tersedia", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Versi ${available.info.manifest.versionName} siap diunduh",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(if (available.info.isMandatory) "Wajib" else "Baru", Tone.INFO)
                    }
                }
            }

            SectionTitle("Quick Actions")
            actions.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { action ->
                        ActionCard(
                            title = action.title,
                            subtitle = action.subtitle,
                            icon = action.icon,
                            accent = action.accent,
                            modifier = Modifier.weight(1f).height(138.dp)
                        ) { onNavigate(action.route) }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            SectionTitle("Lainnya")
            GlassCard(padding = 12) {
                NavigationRow(
                    title = "QR & Barcode",
                    subtitle = "Buat, simpan, lalu cetak kode",
                    icon = Icons.Outlined.QrCode2,
                    accent = AccentCyan
                ) { onNavigate("codes") }
                NavigationRow(
                    title = "Berkas Saya",
                    subtitle = "Hasil scan, ekspor, dan PDF",
                    icon = Icons.Outlined.FolderOpen,
                    accent = Color(0xFFF7C873)
                ) { onNavigate("files") }
                NavigationRow(
                    title = "Panduan & Dukungan",
                    subtitle = "Protokol, uji perangkat, kebijakan",
                    icon = Icons.Outlined.MenuBook,
                    accent = ConnectedGreen
                ) { onNavigate("about") }
            }

            SectionTitle("Aktivitas Terbaru", trailing = "Lihat semua")
            val latest = history.firstOrNull()
            if (latest == null) {
                GlassCard {
                    Text("Belum ada riwayat cetak.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Aktivitas akan muncul setelah pekerjaan cetak selesai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                GlassCard(padding = 14, onClick = { onNavigate("history") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(iconForKind(latest.kind), AccentCyan, size = 38)
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                latest.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${latest.status.historyLabel()} · ${relativeTime(latest.printedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            if (latest.status == "FAILED") "Gagal" else "Selesai",
                            if (latest.status == "FAILED") Tone.ERROR else Tone.SUCCESS
                        )
                    }
                }
            }

            if (activeCount > 0) {
                GlassCard(padding = 14, onClick = { onNavigate("queue") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.Print, Color(0xFFF7C873), size = 38)
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Antrean cetak", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$activeCount pekerjaan menunggu atau berjalan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill("Lihat", Tone.WARNING)
                    }
                }
            }

            GlassCard(padding = 14) {
                NavigationRow(
                    title = "Tentang AltoPrint",
                    subtitle = "v${BuildConfig.VERSION_NAME} · ESC/P-R USB OTG",
                    icon = Icons.Outlined.Settings,
                    accent = MaterialTheme.colorScheme.primary
                ) { onNavigate("settings") }
                Text(
                    if (container.printerBackend.hardwareVerified)
                        "Backend cetak terverifikasi pada perangkat fisik."
                    else "Backend cetak belum diverifikasi pada L3210 fisik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            InfoBanner(
                title = "Catatan perangkat",
                text = "Pencetakan ESC/P-R dan scanner pada L3210 belum diuji pada perangkat fisik " +
                    "di lingkungan build ini. Aplikasi tidak menampilkan hasil palsu.",
                tone = Tone.WARNING
            )
        }
    }

    val pendingUpdate = updateCheck as? UpdateCheck.Available
    if (pendingUpdate != null && settings.lastSeenVersionCode != pendingUpdate.info.manifest.versionCode) {
        val manifest = pendingUpdate.info.manifest
        val acknowledge = {
            scope.launch { container.settings.setLastSeenVersion(manifest.versionCode) }
        }
        AlertDialog(
            onDismissRequest = { acknowledge() },
            title = { Text("Pembaruan ${manifest.versionName} tersedia") },
            text = {
                Column {
                    Text(manifest.changelog.ifBlank { "Perbaikan dan peningkatan." })
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Ukuran unduhan: ${formatBytes(manifest.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pendingUpdate.info.isMandatory) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Pembaruan ini wajib agar aplikasi tetap kompatibel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    acknowledge()
                    onNavigate("ota")
                }) { Text("Perbarui sekarang") }
            },
            dismissButton = {
                TextButton(onClick = { acknowledge() }) { Text("Nanti") }
            }
        )
    }
}

private fun iconForKind(kind: String): ImageVector = when (kind) {
    "PHOTO" -> Icons.Outlined.PhotoLibrary
    "PDF" -> Icons.Outlined.PictureAsPdf
    "QR", "CODE", "BARCODE" -> Icons.Outlined.QrCode2
    else -> Icons.Outlined.Description
}

private fun String.historyLabel(): String = when (this) {
    "SENT_UNCONFIRMED" -> "Terkirim"
    "FAILED" -> "Gagal"
    "CANCELLED" -> "Dibatalkan"
    else -> "Selesai"
}

private fun relativeTime(epochMillis: Long): String =
    DateUtils.getRelativeTimeSpanString(
        epochMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()
