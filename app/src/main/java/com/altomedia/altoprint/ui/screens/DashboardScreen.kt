package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatDateTime
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.ui.util.primaryText
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
import com.altomedia.altoprint.ui.util.tone
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.launch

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
    val jobs by container.printRepository.activeJobs.collectAsStateWithLifecycle(initialValue = emptyList())
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val scheme = MaterialTheme.colorScheme

    val actions = listOf(
        DashboardAction("Cetak Foto", "Pilih banyak foto", Icons.Outlined.PhotoLibrary, "photo", scheme.primary),
        DashboardAction("Cetak Dokumen", "PDF, teks, gambar", Icons.Outlined.Description, "document", scheme.secondary),
        DashboardAction("Cetak PDF", "Pilih halaman", Icons.Outlined.PictureAsPdf, "pdfprint", scheme.tertiary),
        DashboardAction("Scanner", "Status perangkat", Icons.Outlined.DocumentScanner, "scanner", scheme.primary),
        DashboardAction("QR & Barcode", "Buat & cetak kode", Icons.Outlined.QrCode2, "codes", scheme.secondary),
        DashboardAction("PDF Builder", "Susun dari gambar", Icons.Outlined.PictureAsPdf, "pdfbuilder", scheme.tertiary),
        DashboardAction("Berkas", "Hasil & ekspor", Icons.Outlined.FolderOpen, "files", scheme.primary),
        DashboardAction("Riwayat", "Cetak sebelumnya", Icons.Outlined.History, "history", scheme.secondary)
    )

    AppScaffold(
        title = "ALTOPRINT",
        subtitle = "ALTOMEDIA INDONESIA",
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
            GlassCard(padding = 20) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .background(scheme.primary.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, tint = scheme.primary)
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Status Printer", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Text(
                            state.primaryText(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        StatusPill(state.statusLabel(), state.statusTone())
                    }
                }
                Spacer(Modifier.height(16.dp))
                when (val current = state) {
                    is UsbConnectionState.Connected -> {
                        SecondaryButton("Kelola perangkat", icon = Icons.Outlined.Usb) { onNavigate("usb") }
                    }
                    is UsbConnectionState.PermissionRequired -> {
                        PrimaryButton("Izinkan akses USB", icon = Icons.Outlined.Usb) {
                            scope.launch { container.usb.connect(current.device.deviceId) }
                        }
                    }
                    is UsbConnectionState.Error -> {
                        PrimaryButton("Coba lagi", icon = Icons.Outlined.Usb) {
                            val id = current.device?.deviceId ?: devices.firstOrNull()?.deviceId
                            if (id != null) scope.launch { container.usb.connect(id) } else container.usb.refresh()
                        }
                    }
                    else -> {
                        PrimaryButton(
                            "Hubungkan printer",
                            icon = Icons.Outlined.Usb,
                            enabled = devices.isNotEmpty()
                        ) {
                            val id = devices.firstOrNull()?.deviceId
                            if (id != null) scope.launch { container.usb.connect(id) } else container.usb.refresh()
                        }
                    }
                }
                if (devices.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tidak ada perangkat USB terdeteksi. Gunakan kabel OTG dan izinkan akses USB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            SectionTitle("Menu cepat")
            actions.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { action ->
                        ActionTile(action, Modifier.weight(1f)) { onNavigate(action.route) }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            if (activeCount > 0) {
                GlassCard(onClick = { onNavigate("queue") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Antrean cetak", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$activeCount pekerjaan menunggu atau berjalan",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        StatusPill("Lihat", Tone.INFO)
                    }
                    val first = jobs.firstOrNull()
                    if (first != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(first.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${first.state.label()} · ${(first.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }

            SectionTitle("Cetak terakhir", trailing = if (history.isEmpty()) null else "Lihat semua")
            if (history.isEmpty()) {
                GlassCard {
                    Text("Belum ada riwayat cetak.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Riwayat akan muncul setelah pekerjaan cetak selesai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            } else {
                history.take(3).forEach { item ->
                    GlassCard(padding = 14, onClick = { onNavigate("history") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.paper} · ${item.copies} salinan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(
                                    if (item.status == "SENT_UNCONFIRMED") "Terkirim" else item.status.lowercase(),
                                    if (item.status == "FAILED") Tone.ERROR else Tone.SUCCESS
                                )
                                Text(
                                    formatDateTime(item.printedAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            GlassCard(padding = 14) {
                KeyValueRow("Versi aplikasi", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                KeyValueRow("Backend cetak", container.printerBackend.displayName)
                KeyValueRow(
                    "Verifikasi perangkat",
                    if (container.printerBackend.hardwareVerified) "Terverifikasi" else "Belum diverifikasi"
                )
            }

            InfoBanner(
                title = "Catatan penting",
                text = "Pencetakan ESC/P-R dan scanner pada L3210 belum diuji pada perangkat fisik " +
                    "di lingkungan build ini. Aplikasi tidak akan menampilkan hasil palsu. " +
                    "Baca dokumentasi teknis di repositori.",
                tone = Tone.WARNING
            )
        }
    }
}

@Composable
private fun ActionTile(action: DashboardAction, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier = modifier, onClick = onClick, padding = 14) {
        Box(
            Modifier
                .size(40.dp)
                .background(action.accent.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(action.icon, contentDescription = null, tint = action.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(action.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            action.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )
    }
}
