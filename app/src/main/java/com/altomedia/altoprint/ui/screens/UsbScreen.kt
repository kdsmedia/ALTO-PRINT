package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Usb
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.PortStatus
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatBox
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import com.altomedia.altoprint.ui.util.hexLabel
import com.altomedia.altoprint.ui.util.statusLabel
import com.altomedia.altoprint.ui.util.statusTone
import com.altomedia.altoprint.usb.UsbConnectionState
import com.altomedia.altoprint.usb.UsbDeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UsbScreen(onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val state by container.usb.state.collectAsStateWithLifecycle()
    val devices by container.usb.devices.collectAsStateWithLifecycle()
    val diagnostics by container.usb.diagnostics.collectAsStateWithLifecycle()
    val connected = state as? UsbConnectionState.Connected
    var port by remember { mutableStateOf<PortStatus?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        port = if (state is UsbConnectionState.Connected) {
            withContext(Dispatchers.IO) { container.usb.readPortStatus() }
        } else null
    }

    fun refreshStatus() {
        scope.launch {
            refreshing = true
            container.usb.refresh()
            port = withContext(Dispatchers.IO) { container.usb.readPortStatus() }
            refreshing = false
        }
    }

    val primaryDevice = connected?.device ?: devices.firstOrNull()
    val deviceInfo = connected?.info

    AppScaffold(
        title = "USB Manager",
        subtitle = "Device discovery & diagnostics",
        onBack = onBack,
        actions = {
            IconButton(onClick = { container.usb.refresh() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang")
            }
        }
    ) {
        ScreenScroll {
            SectionTitle("Koneksi terakhir")
            GlassCard {
                if (primaryDevice == null) {
                    EmptyState(
                        icon = Icons.Outlined.Usb,
                        title = "Belum ada perangkat",
                        message = "Pastikan printer menyala, kabel OTG terpasang, lalu tekan muat ulang.",
                        actionLabel = "Muat ulang",
                        onAction = { container.usb.refresh() }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(
                            Icons.Outlined.Usb,
                            if (connected != null) ConnectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 46
                        )
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                deviceInfo?.model ?: primaryDevice.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${primaryDevice.vendorId.hexLabel()} / ${primaryDevice.productId.hexLabel()} · USB OTG",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            if (connected != null) "Connected" else state.statusLabel(),
                            if (connected != null) Tone.SUCCESS else state.statusTone()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    if (connected != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Putuskan", modifier = Modifier.weight(1f), icon = Icons.Outlined.Usb) {
                                scope.launch { container.usb.disconnect() }
                            }
                            SecondaryButton("Perbarui", modifier = Modifier.weight(1f), icon = Icons.Outlined.Refresh) {
                                refreshStatus()
                            }
                        }
                    } else {
                        PrimaryButton(
                            if (container.usb.hasPermission(primaryDevice.deviceId)) "Hubungkan printer"
                            else "Minta izin USB",
                            icon = Icons.Outlined.Usb
                        ) { scope.launch { container.usb.connect(primaryDevice.deviceId) } }
                    }
                }
                if (state is UsbConnectionState.PermissionRequired) {
                    Spacer(Modifier.height(10.dp))
                    InfoBanner(
                        title = "Izin USB diperlukan",
                        text = "Android meminta izin sebelum aplikasi dapat mengirim data ke printer.",
                        tone = Tone.WARNING
                    )
                }
                if (state is UsbConnectionState.Error) {
                    Spacer(Modifier.height(10.dp))
                    InfoBanner(text = (state as UsbConnectionState.Error).message, tone = Tone.ERROR)
                }
            }

            SectionTitle("Status diagnostik")
            GlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        "Koneksi",
                        if (connected != null) "Online" else "Offline",
                        if (connected != null) ConnectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        "Kertas",
                        when (port?.paperEmpty) {
                            true -> "Habis"
                            false -> "Ada"
                            null -> "N/A"
                        },
                        if (port?.paperEmpty == true) MaterialTheme.colorScheme.error else AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        "Port",
                        when {
                            port == null -> "N/A"
                            port?.notError == true -> "Normal"
                            else -> "Periksa"
                        },
                        if (port?.notError == false) MaterialTheme.colorScheme.error else ConnectedGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { showLog = !showLog }, enabled = diagnostics.isNotEmpty()) {
                    Text(if (showLog) "Sembunyikan log diagnostik" else "Tampilkan log diagnostik (${diagnostics.size})")
                }
                if (showLog) {
                    diagnostics.takeLast(8).forEach { line ->
                        Text(
                            "› $line",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }

            SectionTitle("Detail engine")
            GlassCard {
                KeyValueRow("Manufacturer", deviceInfo?.manufacturer ?: primaryDevice?.manufacturer ?: "Tidak dilaporkan")
                KeyValueRow("Model", deviceInfo?.model ?: primaryDevice?.product ?: "Tidak dilaporkan")
                KeyValueRow("Serial", deviceInfo?.serial ?: primaryDevice?.serial ?: "Tidak dilaporkan")
                KeyValueRow("Command set", deviceInfo?.commandSet ?: "Tidak dilaporkan")
                KeyValueRow("Interface", primaryDevice?.interfaces?.size?.toString() ?: "0")
            }

            SectionTitle("Link & mode")
            GlassCard {
                KeyValueRow("Koneksi", if (connected != null) "USB OTG · Online" else "USB OTG · Offline")
                KeyValueRow("Mode cetak", "ESC/P-R raster 360 DPI")
                KeyValueRow("Mode scan", "Belum diimplementasikan")
                KeyValueRow("Duplex", "Tidak didukung backend ini")
            }

            SectionTitle("Perangkat terdeteksi", "${devices.size}")
            if (devices.isEmpty()) {
                GlassCard(padding = 12) {
                    Text(
                        "Tidak ada perangkat USB host. Coba kabel OTG lain atau hub bertenaga.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            InfoBanner(
                title = "Daya & kabel",
                text = "Gunakan adaptor USB OTG yang support data. Jika koneksi terputus saat mencetak, " +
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
            IconTile(Icons.Outlined.Usb, if (isThisConnected) ConnectedGreen else AccentCyan, size = 38)
            Spacer(Modifier.size(10.dp))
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
            Text(
                if (device.isKnownL3210Family)
                    "Keluarga L3210 terdeteksi. Backend ESC/P-R dapat digunakan setelah koneksi."
                else "Printer Epson terdeteksi, tetapi model belum dikenali sebagai L3210.",
                style = MaterialTheme.typography.bodySmall,
                color = if (device.isKnownL3210Family) ConnectedGreen else scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        if (isThisConnected) {
            SecondaryButton("Putuskan", icon = Icons.Outlined.Usb, onClick = onDisconnect)
        } else {
            PrimaryButton(
                if (hasPermission) "Hubungkan" else "Minta izin",
                icon = Icons.Outlined.Usb,
                onClick = onConnect
            )
        }
    }
}
