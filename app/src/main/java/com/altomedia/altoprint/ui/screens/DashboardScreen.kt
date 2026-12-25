package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.ui.components.ActionCard
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.HeaderIconButton
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.StatusDot
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.AppGreen
import com.altomedia.altoprint.ui.theme.AppTextDim
import com.altomedia.altoprint.ui.theme.BrandBlue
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

    val connected = state as? UsbConnectionState.Connected
    val printerName = connected?.info?.model ?: connected?.info?.deviceName ?: "Epson EcoTank L3210"
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val actions = listOf(
        DashboardAction("Photo Print", "Cetak Foto", Icons.Outlined.PhotoLibrary, "photo", Color(0xFF3B82F6)),
        DashboardAction("Document Print", "DOCX, XLS, PPT", Icons.Outlined.Description, "document", Color(0xFF5B5BF6)),
        DashboardAction("PDF Print", "Cetak PDF", Icons.Outlined.PictureAsPdf, "pdfprint", Color(0xFFEF4444)),
        DashboardAction("Flatbed Scanner", "Pindai Dokumen", Icons.Outlined.DocumentScanner, "scanner", Color(0xFF22C55E)),
        DashboardAction("Barcode & QR", "Pindai & Cetak", Icons.Outlined.QrCode2, "codes", Color(0xFFF59E0B)),
        DashboardAction("Print Queue", "Antrean Cetak", Icons.Outlined.History, "queue", Color(0xFF8B5CF6))
    )

    AppScaffold(
        title = "ALTOPRINT",
        titleStyle = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 22.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold
        ),
        leading = { IconTile(Icons.Outlined.Print, BrandBlue, size = 38, solid = true) },
        showTopDivider = false,
        topBarHeight = 60.dp,
        actions = {
            HeaderIconButton(
                Icons.Outlined.Search,
                contentDescription = "Cari berkas",
                onClick = { onNavigate("files") }
            )
            Spacer(Modifier.width(8.dp))
            HeaderIconButton(
                Icons.Outlined.Settings,
                contentDescription = "Pengaturan",
                onClick = { onNavigate("settings") }
            )
        }
    ) {
        ScreenScroll {
            GlassCard(
                onClick = { onNavigate("usb") },
                containerColor = when {
                    connected != null -> if (dark) Color(0xFF0E2119) else Color(0xFFEAF8F0)
                    dark -> Color(0xFF172033)
                    else -> Color(0xFFF2F7FF)
                },
                outlineColor = when {
                    connected != null -> if (dark) Color(0xFF1D4B36) else Color(0xFFCFEBD9)
                    dark -> AppBorder
                    else -> Color(0xFFDCE8FA)
                },
                padding = 14
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        Icons.Outlined.Print,
                        if (connected != null) AppGreen else BrandBlue,
                        size = 46
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(
                                if (connected != null) AppGreen else AppTextDim,
                                size = 6
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (connected != null) "USB Terhubung" else "USB Belum Terhubung",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            printerName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp
                            ),
                            fontWeight = FontWeight.Bold,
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
                        if (connected != null) Tone.SUCCESS else Tone.ERROR
                    )
                }
            }

            actions.chunked(3).forEach { rowActions ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowActions.forEach { action ->
                        ActionCard(
                            title = action.title,
                            subtitle = action.subtitle,
                            icon = action.icon,
                            accent = action.accent,
                            modifier = Modifier.weight(1f).heightIn(min = 124.dp)
                        ) { onNavigate(action.route) }
                    }
                    repeat(3 - rowActions.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            GlassCard(
                containerColor = if (dark) MaterialTheme.colorScheme.surface else Color(0xFFF1F5FA),
                outlineColor = if (dark) AppBorder else Color(0xFFE3E9F2),
                padding = 12
            ) {
                Text(
                    "Aktivitas Terakhir",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💡", fontSize = 14.sp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Tips: Gunakan kabel OTG original untuk koneksi stabil",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
