package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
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
import com.altomedia.altoprint.ui.util.hexLabel
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
import com.altomedia.altoprint.usb.UsbConnectionState
import com.altomedia.altoprint.usb.UsbDeviceInfo
import kotlinx.coroutines.launch

@Composable
fun UsbScreen(onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val state by container.usb.state.collectAsStateWithLifecycle()
    val devices by container.usb.devices.collectAsStateWithLifecycle()
    val diagnostics by container.usb.diagnostics.collectAsStateWithLifecycle()

    AppScaffold(
        title = "Perangkat USB",
        subtitle = "USB Host / OTG",
        onBack = onBack,
        actions = {
            IconButton(onClick = { container.usb.refresh() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang")
            }
        }
    ) {
        ScreenScroll {
            InfoBanner(
                title = "Koneksi kabel",
                text = "Gunakan adaptor USB OTG. Saat dialog izin muncul, pilih Izinkan. " +
                    "Jika printer tidak terdeteksi, cabut dan colok ulang kabel lalu tekan muat ulang.",
                tone = Tone.INFO
            )

            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Status koneksi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(state.statusLabel(), style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(state.statusLabel(), state.statusTone())
                }
                if (state is UsbConnectionState.Error) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        (state as UsbConnectionState.Error).message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (state is UsbConnectionState.Connected) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton("Putuskan koneksi", icon = Icons.Outlined.Usb) {
                        scope.launch { container.usb.disconnect() }
                    }
                }
            }

            SectionTitle("Perangkat terdeteksi", "${devices.size}")
            if (devices.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Usb,
                    title = "Belum ada perangkat",
                    message = "Pastikan printer menyala dan kabel OTG terpasang dengan benar.",
                    actionLabel = "Muat ulang",
                    onAction = { container.usb.refresh() }
                )
            } else {
                devices.forEach { device ->
                    DeviceCard(
                        device = device,
                        state = state,
                        hasPermission = container.usb.hasPermission(device.deviceId),
                        onConnect = { scope.launch { container.usb.connect(device.deviceId) } },
                        onDisconnect = { scope.launch { container.usb.disconnect() } }
                    )
                }
            }

            if (diagnostics.isNotEmpty()) {
                SectionTitle("Diagnostik")
                GlassCard {
                    diagnostics.takeLast(12).forEach { line ->
                        Text(
                            "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            InfoBanner(
                title = "Daya",
                text = "Beberapa printer memerlukan daya stabil. Jika koneksi terputus saat mencetak, " +
                    "gunakan hub USB OTG bertenaga.",
                tone = Tone.NEUTRAL
            )
        }
    }
}

@Composable
private fun DeviceCard(
    device: UsbDeviceInfo,
    state: UsbConnectionState,
    hasPermission: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val connectedDevice = (state as? UsbConnectionState.Connected)?.device
    val isThisConnected = connectedDevice?.deviceId == device.deviceId
    val scheme = MaterialTheme.colorScheme

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Usb, contentDescription = null, tint = scheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(
                device.displayName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusPill(
                when {
                    isThisConnected -> "Terhubung"
                    hasPermission -> "Izin OK"
                    else -> "Perlu izin"
                },
                when {
                    isThisConnected -> Tone.SUCCESS
                    hasPermission -> Tone.INFO
                    else -> Tone.WARNING
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        KeyValueRow("VID / PID", "${device.vendorId.hexLabel()} / ${device.productId.hexLabel()}")
        if (device.manufacturer != null) KeyValueRow("Produsen", device.manufacturer)
        if (device.product != null) KeyValueRow("Produk", device.product)
        if (device.serial != null) KeyValueRow("Serial", device.serial)
        KeyValueRow("Jumlah interface", device.interfaces.size.toString())
        if (device.isEpson) {
            Spacer(Modifier.height(6.dp))
            InfoBanner(
                text = if (device.isKnownL3210Family)
                    "Keluarga L3210 terdeteksi. Backend cetak ESC/P-R dapat digunakan setelah koneksi."
                else "Printer Epson terdeteksi, tetapi model belum dikenali sebagai L3210.",
                tone = if (device.isKnownL3210Family) Tone.SUCCESS else Tone.WARNING
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isThisConnected) {
                SecondaryButton("Putuskan", modifier = Modifier.weight(1f), onClick = onDisconnect)
            } else {
                PrimaryButton(
                    if (hasPermission) "Hubungkan" else "Minta izin",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Usb,
                    onClick = onConnect
                )
            }
        }
    }
}
