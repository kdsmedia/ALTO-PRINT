package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.PortStatus
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.CompactAction3D
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.AppGreen
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import com.altomedia.altoprint.ui.util.hexLabel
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
    var showDetails by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        port = if (state is UsbConnectionState.Connected) {
            withContext(Dispatchers.IO) { container.usb.readPortStatus() }
        } else null
    }

    val primaryDevice = connected?.device ?: devices.firstOrNull()
    val deviceInfo = connected?.info

    AppScaffold(
        title = "Device Discovery",
        onBack = onBack,
        actions = {
            IconAction3D(
                Icons.Outlined.Refresh,
                contentDescription = "Muat ulang",
                onClick = { container.usb.refresh() }
            )
        }
    ) {
        ScreenScroll {
            SectionTitle("Recent Connection")
            GlassCard(
                containerColor = if (connected != null) Color(0xFF0E2119) else MaterialTheme.colorScheme.surface,
                outlineColor = if (connected != null) Color(0xFF1D4B36) else AppBorder
            ) {
                if (primaryDevice == null) {
                    EmptyState(
                        icon = Icons.Outlined.Usb,
                        title = "Belum ada perangkat",
                        message = "Pastikan printer menyala dan kabel OTG terpasang.",
                        actionLabel = "Muat ulang",
                        onAction = { container.usb.refresh() }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(
                            Icons.Outlined.Usb,
                            if (connected != null) AppGreen else AccentCyan,
                            size = 38
                        )
                        Spacer(Modifier.width(10.dp))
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
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            SectionTitle("Status Diagnostik")
            GlassCard(padding = 4) {
                DiagnosticRow(
                    label = "Koneksi USB",
                    value = if (connected != null) "Terhubung" else "Offline",
                    color = if (connected != null) AppGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = AppBorder, modifier = Modifier.padding(horizontal = 10.dp))
                DiagnosticRow(
                    label = "Kertas",
                    value = when (port?.paperEmpty) {
                        true -> "Habis"
                        false -> "Tersedia"
                        null -> "N/A"
                    },
                    color = if (port?.paperEmpty == true) MaterialTheme.colorScheme.error else AccentCyan
                )
                HorizontalDivider(color = AppBorder, modifier = Modifier.padding(horizontal = 10.dp))
                DiagnosticRow(
                    label = "Port USB",
                    value = when {
                        port == null -> "N/A"
                        port?.notError == true -> "Normal"
                        else -> "Periksa"
                    },
                    color = if (port?.notError == false) MaterialTheme.colorScheme.error else AppGreen
                )
            }

            SectionTitle("Detected Devices", trailing = devices.size.toString())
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
                    DetectedDevice(
                        device = device,
                        connectedDeviceId = connected?.device?.deviceId,
                        hasPermission = container.usb.hasPermission(device.deviceId),
                        onConnect = { scope.launch { container.usb.connect(device.deviceId) } }
                    )
                }
            }

            SectionTitle("Engine Details")
            GlassCard(padding = 12) {
                TechRow("VID / PID", primaryDevice?.let {
                    "${it.vendorId.hexLabel()} / ${it.productId.hexLabel()}"
                } ?: "Tidak dilaporkan")
                TechRow("Interface", primaryDevice?.interfaces?.size?.toString() ?: "0")
                TechRow("Command set", deviceInfo?.commandSet ?: "Tidak dilaporkan")
                TechRow("Mode cetak", "ESC/P-R raster 360 DPI")
                TechRow("Status", if (connected != null) "Online" else "Offline")
            }

            GlassCard(padding = 12) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.Usb, AccentCyan, size = 28)
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("USB Debug Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Gunakan kabel OTG yang mendukung transfer data. Hub bertenaga disarankan untuk koneksi stabil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state is UsbConnectionState.PermissionRequired) {
                InfoBanner(
                    title = "Izin USB diperlukan",
                    text = "Android meminta izin sebelum aplikasi dapat mengirim data ke printer.",
                    tone = Tone.WARNING
                )
            }
            if (state is UsbConnectionState.Error) {
                InfoBanner(text = (state as UsbConnectionState.Error).message, tone = Tone.ERROR)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Batal", modifier = Modifier.weight(1f)) { onBack() }
                if (connected != null) {
                    SecondaryButton(
                        "Putuskan",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Usb
                    ) { scope.launch { container.usb.disconnect() } }
                } else {
                    PrimaryButton(
                        "Hubungkan",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Usb,
                        enabled = primaryDevice != null
                    ) {
                        primaryDevice?.let { device ->
                            scope.launch { container.usb.connect(device.deviceId) }
                        }
                    }
                }
            }

            CompactAction3D(
                if (showDetails) "Sembunyikan detail" else "Detail teknis",
                Icons.Outlined.ChevronRight,
                onClick = { showDetails = !showDetails }
            )
            if (showDetails) {
                GlassCard {
                    SectionTitle("Engine")
                    TechRow("Manufacturer", deviceInfo?.manufacturer ?: primaryDevice?.manufacturer ?: "Tidak dilaporkan")
                    TechRow("Model", deviceInfo?.model ?: primaryDevice?.product ?: "Tidak dilaporkan")
                    TechRow("Serial", deviceInfo?.serial ?: primaryDevice?.serial ?: "Tidak dilaporkan")
                    TechRow("Command set", deviceInfo?.commandSet ?: "Tidak dilaporkan")
                    TechRow("Mode cetak", "ESC/P-R raster 360 DPI")
                    TechRow("Mode scan", "Belum diimplementasikan")
                    if (diagnostics.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        diagnostics.takeLast(8).forEach { line ->
                            Text(
                                "› $line",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun DiagnosticRow(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(6.dp).background(color, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

@Composable
private fun DetectedDevice(
    device: UsbDeviceInfo,
    connectedDeviceId: Int?,
    hasPermission: Boolean,
    onConnect: () -> Unit
) {
    val isConnected = connectedDeviceId == device.deviceId
    GlassCard(
        onClick = onConnect,
        containerColor = if (isConnected) Color(0xFF0E2119) else MaterialTheme.colorScheme.surface,
        outlineColor = if (isConnected) Color(0xFF1D4B36) else AppBorder,
        padding = 12
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Outlined.Usb, if (isConnected) AppGreen else AccentCyan, size = 32)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    device.product ?: device.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${device.vendorId.hexLabel()} / ${device.productId.hexLabel()} · USB OTG",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                when {
                    isConnected -> "Terhubung"
                    hasPermission -> "Siap"
                    else -> "Izin"
                },
                when {
                    isConnected -> Tone.SUCCESS
                    hasPermission -> Tone.INFO
                    else -> Tone.WARNING
                }
            )
        }
    }
}

@Composable
private fun TechRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodySmall, maxLines = 2, modifier = Modifier.weight(1.6f))
    }
}
