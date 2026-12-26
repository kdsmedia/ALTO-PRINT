package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Usb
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.PortStatus
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.MetricTile
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.hexLabel
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrinterStatusScreen(onBack: () -> Unit, onOpenUsb: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val state by container.usb.state.collectAsStateWithLifecycle()
    var port by remember { mutableStateOf<PortStatus?>(null) }
    var refreshing by remember { mutableStateOf(false) }

    fun refreshPort() {
        scope.launch {
            refreshing = true
            port = withContext(Dispatchers.IO) { container.usb.readPortStatus() }
            refreshing = false
        }
    }

    LaunchedEffect(state) {
        if (state is UsbConnectionState.Connected) {
            port = withContext(Dispatchers.IO) { container.usb.readPortStatus() }
        } else {
            port = null
        }
    }

    AppScaffold(
        title = "Status Printer",
        subtitle = "Informasi perangkat",
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Koneksi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(state.statusLabel(), style = MaterialTheme.typography.titleLarge)
                    }
                    StatusPill(state.statusLabel(), state.statusTone())
                }
                if (state is UsbConnectionState.Error) {
                    Spacer(Modifier.height(8.dp))
                    Text((state as UsbConnectionState.Error).message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            val connected = state as? UsbConnectionState.Connected
            if (connected != null) {
                GlassCard {
                    SectionTitle("Identitas perangkat")
                    KeyValueRow("Nama perangkat", connected.info.deviceName)
                    KeyValueRow("Model", connected.info.model ?: "Tidak dilaporkan")
                    KeyValueRow("Produsen", connected.info.manufacturer ?: "Tidak dilaporkan")
                    KeyValueRow("Serial", connected.info.serial ?: "Tidak dilaporkan")
                    KeyValueRow("VID / PID", "${connected.info.vendorId.hexLabel()} / ${connected.info.productId.hexLabel()}")
                    KeyValueRow("Command set", connected.info.commandSet ?: "Tidak dilaporkan")
                    connected.info.deviceIdRaw?.let { raw ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            raw,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SectionTitle("Media & tinta")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        "Kertas",
                        when (port?.paperEmpty) {
                            true -> "Habis"
                            false -> "Ada"
                            null -> "N/A"
                        },
                        modifier = Modifier.weight(1f),
                        tone = if (port?.paperEmpty == true) Tone.WARNING else Tone.SUCCESS
                    )
                    MetricTile(
                        "Status port",
                        when {
                            port == null -> "N/A"
                            port?.notError == true -> "Normal"
                            else -> "Periksa"
                        },
                        modifier = Modifier.weight(1f),
                        tone = if (port?.notError == false) Tone.ERROR else Tone.INFO
                    )
                }
                GlassCard {
                    KeyValueRow("Paper empty", port?.paperEmpty?.toString() ?: "Tidak tersedia")
                    KeyValueRow("Selected", port?.selected?.toString() ?: "Tidak tersedia")
                    KeyValueRow("Not error", port?.notError?.toString() ?: "Tidak tersedia")
                    KeyValueRow("Level tinta", "Tidak tersedia melalui koneksi ini")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Printer kelas USB standar tidak melaporkan level tinta. Angka tinta tidak akan ditampilkan agar tidak menyesatkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryButton(
                        "Perbarui",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Refresh,
                        loading = refreshing
                    ) { refreshPort() }
                    SecondaryButton(
                        "Kelola USB",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Usb,
                        onClick = onOpenUsb
                    )
                }
            } else {
                InfoBanner(
                    title = "Printer belum terhubung",
                    text = "Hubungkan printer melalui USB OTG untuk melihat identitas, status media, dan diagnostik.",
                    tone = Tone.WARNING
                )
                PrimaryButton("Buka manajer USB", icon = Icons.Outlined.Usb, onClick = onOpenUsb)
            }

            InfoBanner(
                title = "Verifikasi perangkat",
                text = if (container.printerBackend.hardwareVerified)
                    "Backend telah diverifikasi pada perangkat fisik."
                else "Backend ESC/P-R belum diverifikasi pada L3210 fisik. Gunakan tes cetak kecil terlebih dahulu.",
                tone = if (container.printerBackend.hardwareVerified) Tone.SUCCESS else Tone.WARNING
            )
        }
    }
}
