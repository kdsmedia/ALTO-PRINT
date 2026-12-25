package com.altomedia.altoprint.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ui.components.ActionCard
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.NavigationRow
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.StatusDot
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.AppGreen
import com.altomedia.altoprint.ui.theme.AppTextDim
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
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
    val activeCount by container.printRepository.activeCount.collectAsStateWithLifecycle(initialValue = 0)
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val updateCheck by container.updateManager.checkState.collectAsStateWithLifecycle()

    val connected = state as? UsbConnectionState.Connected
    val printerName = connected?.info?.model ?: connected?.info?.deviceName ?: "Epson EcoTank L3210"
    val actions = listOf(
        DashboardAction("Photo Print", "", Icons.Outlined.PhotoLibrary, "photo", AccentCyan),
        DashboardAction("Document Print", "", Icons.Outlined.Description, "document", Color(0xFF8B9DFF)),
        DashboardAction("PDF Print", "", Icons.Outlined.PictureAsPdf, "pdfprint", Color(0xFFFF6B6B)),
        DashboardAction("Flatbed Scanner", "", Icons.Outlined.DocumentScanner, "scanner", ConnectedGreen),
        DashboardAction("Barcode & QR", "", Icons.Outlined.QrCode2, "codes", Color(0xFFF5C451)),
        DashboardAction("Print Queue", "", Icons.Outlined.History, "queue", Color(0xFFB79CFF))
    )

    AppScaffold(
        title = "ALTOPRINT",
        leading = { IconTile(Icons.Outlined.Print, AccentCyan, size = 30) },
        actions = {
            if (updateCheck is UpdateCheck.Available) {
                IconButton(onClick = { onNavigate("ota") }) {
                    Icon(Icons.Outlined.NotificationsNone, contentDescription = "Pembaruan", tint = AccentCyan)
                }
            }
            IconButton(onClick = { onNavigate("files") }) {
                Icon(Icons.Outlined.Search, contentDescription = "Cari berkas")
            }
        }
    ) {
        ScreenScroll {
            GlassCard(
                onClick = { onNavigate("usb") },
                containerColor = if (connected != null) Color(0xFF0E2119) else MaterialTheme.colorScheme.surface,
                outlineColor = if (connected != null) Color(0xFF1D4B36) else AppBorder,
                padding = 13
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        Icons.Outlined.Print,
                        if (connected != null) AppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 38
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(if (connected != null) AppGreen else AppTextDim, size = 6)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (connected != null) "USB Terhubung" else "USB Belum Terhubung",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (connected != null) AppGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            printerName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (connected != null) "Siap mencetak" else "Hubungkan kabel OTG",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        if (connected != null) "Siap" else "Offline",
                        if (connected != null) Tone.SUCCESS else Tone.NEUTRAL
                    )
                }
            }

            (updateCheck as? UpdateCheck.Available)?.let { available ->
                GlassCard(onClick = { onNavigate("ota") }, padding = 11) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.NotificationsNone, AccentCyan, size = 30)
                        Spacer(Modifier.width(9.dp))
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

            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                actions.take(2).forEach { action ->
                    ActionCard(
                        title = action.title,
                        subtitle = action.subtitle,
                        icon = action.icon,
                        accent = action.accent,
                        modifier = Modifier.weight(1f).height(86.dp)
                    ) { onNavigate(action.route) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                actions.drop(2).take(2).forEach { action ->
                    ActionCard(
                        title = action.title,
                        subtitle = action.subtitle,
                        icon = action.icon,
                        accent = action.accent,
                        modifier = Modifier.weight(1f).height(86.dp)
                    ) { onNavigate(action.route) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                actions.drop(4).take(2).forEach { action ->
                    ActionCard(
                        title = action.title,
                        subtitle = action.subtitle,
                        icon = action.icon,
                        accent = action.accent,
                        modifier = Modifier.weight(1f).height(86.dp)
                    ) { onNavigate(action.route) }
                }
            }

            SectionTitle("Recent Activity", trailing = "Lihat semua")
            GlassCard(padding = 0) {
                val recent = history.take(3)
                if (recent.isEmpty()) {
                    Text(
                        "Belum ada aktivitas cetak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                } else {
                    recent.forEachIndexed { index, item ->
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconTile(iconForKind(item.kind), AccentCyan, size = 30)
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    relativeTime(item.printedAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                if (item.status == "FAILED") "Gagal" else "Selesai",
                                if (item.status == "FAILED") Tone.ERROR else Tone.SUCCESS
                            )
                        }
                        if (index != recent.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(
                                color = AppBorder,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
            SectionTitle("Quick Status Overview")
            GlassCard(padding = 12) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusOverview("Koneksi", if (connected != null) "Online" else "Offline", Modifier.weight(1f))
                    StatusOverview("Antrean", activeCount.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusOverview("Riwayat", history.size.toString(), Modifier.weight(1f))
                    StatusOverview("Mode", "USB OTG", Modifier.weight(1f))
                }
            }

            SectionTitle("Lainnya")
            GlassCard(padding = 4) {
                NavigationRow(
                    title = "Berkas Saya",
                    subtitle = "Hasil scan, ekspor, dan PDF",
                    icon = Icons.Outlined.FolderOpen,
                    accent = Color(0xFFF5C451)
                ) { onNavigate("files") }
                NavigationRow(
                    title = "QR & Barcode",
                    subtitle = "Buat, simpan, lalu cetak kode",
                    icon = Icons.Outlined.QrCode2,
                    accent = AccentCyan
                ) { onNavigate("codes") }
                NavigationRow(
                    title = "Pengaturan Aplikasi",
                    subtitle = "Tema, data, dan informasi aplikasi",
                    icon = Icons.Outlined.Settings,
                    accent = Color(0xFF8B9DFF)
                ) { onNavigate("settings") }
            }

            Text(
                "v${BuildConfig.VERSION_NAME} · ALTOMEDIA INDONESIA",
                style = MaterialTheme.typography.labelMedium,
                color = AppTextDim,
                modifier = Modifier.padding(vertical = 4.dp)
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
                    Text(
                        manifest.changelog.take(4).joinToString("\n") { "• $it" }
                            .ifBlank { manifest.description.ifBlank { "Perbaikan dan peningkatan." } }
                    )
                    if (manifest.sizeBytes > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Ukuran unduhan: ${formatBytes(manifest.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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

@Composable
private fun StatusOverview(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

private fun iconForKind(kind: String): ImageVector = when (kind) {
    "PHOTO" -> Icons.Outlined.PhotoLibrary
    "PDF" -> Icons.Outlined.PictureAsPdf
    "QR", "CODE", "BARCODE" -> Icons.Outlined.QrCode2
    else -> Icons.Outlined.Description
}

private fun relativeTime(epochMillis: Long): String =
    DateUtils.getRelativeTimeSpanString(
        epochMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()
