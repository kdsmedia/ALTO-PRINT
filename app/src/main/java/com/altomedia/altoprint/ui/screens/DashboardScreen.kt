package com.altomedia.altoprint.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ui.components.ActionCard
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconTile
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
    val state by container.usb.state.collectAsStateWithLifecycle()
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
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
            IconButton(onClick = { onNavigate("settings") }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
            }
        }
    ) {
        ScreenScroll {
            GlassCard(
                onClick = { onNavigate("usb") },
                containerColor = if (connected != null) Color(0xFF0E2119) else MaterialTheme.colorScheme.surface,
                outlineColor = if (connected != null) Color(0xFF1D4B36) else AppBorder,
                padding = 12
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        Icons.Outlined.Print,
                        if (connected != null) AppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 36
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
                GlassCard(onClick = { onNavigate("ota") }, padding = 10) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.NotificationsNone, AccentCyan, size = 28)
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

            actions.chunked(3).forEach { rowActions ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowActions.forEach { action ->
                        ActionCard(
                            title = action.title,
                            subtitle = action.subtitle,
                            icon = action.icon,
                            accent = action.accent,
                            modifier = Modifier.weight(1f).heightIn(min = 82.dp)
                        ) { onNavigate(action.route) }
                    }
                    repeat(3 - rowActions.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            SectionTitle(
                "Aktivitas terbaru",
                trailing = "Lihat semua",
                onTrailingClick = { onNavigate("history") }
            )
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
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconTile(iconForKind(item.kind), AccentCyan, size = 28)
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
            Text(
                "v${BuildConfig.VERSION_NAME} · ALTOMEDIA INDONESIA",
                style = MaterialTheme.typography.labelMedium,
                color = AppTextDim,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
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
