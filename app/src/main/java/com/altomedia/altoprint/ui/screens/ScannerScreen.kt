package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.ScanColorMode
import com.altomedia.altoprint.core.model.ScanSettings
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.hexLabel
import com.altomedia.altoprint.usb.UsbConnectionState

@Composable
fun ScannerScreen(onBack: () -> Unit, onOpenEditor: () -> Unit) {
    val container = rememberContainer()
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val backend = container.scannerBackend
    var settings by remember { mutableStateOf(ScanSettings()) }

    val connected = usbState as? UsbConnectionState.Connected

    AppScaffold(
        title = "Scanner",
        subtitle = backend.displayName,
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ketersediaan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (backend.available) "Siap" else "Belum tersedia",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    StatusPill(if (backend.available) "Aktif" else "Nonaktif", if (backend.available) Tone.SUCCESS else Tone.WARNING)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    backend.availabilityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            InfoBanner(
                title = "Mengapa belum aktif?",
                text = "Pemindaian pada L3210 memerlukan protokol Epson ESC/I-2. Implementasi referensi " +
                    "yang tersedia (SANE epson2) berlisensi GPL, sehingga tidak dapat dipakai di aplikasi " +
                    "tertutup ini tanpa mengganti lisensi. ALTOPRINT tidak akan menampilkan hasil scan palsu.",
                tone = Tone.WARNING
            )

            SectionTitle("Perangkat")
            GlassCard {
                if (connected != null) {
                    KeyValueRow("Model", connected.info.model ?: connected.device.displayName)
                    KeyValueRow("VID / PID", "${connected.info.vendorId.hexLabel()} / ${connected.info.productId.hexLabel()}")
                    KeyValueRow("Mode printer", "Tersedia (ESC/P-R)")
                    KeyValueRow("Mode scanner", "Belum diimplementasikan")
                    KeyValueRow("Protokol referensi", "SANE epson2 (GPL-2+)")
                } else {
                    Text("Printer belum terhubung melalui USB.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Hubungkan perangkat untuk melihat identitasnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SectionTitle("Pengaturan scan (persiapan)")
            GlassCard {
                LabeledDropdown(
                    label = "Mode warna",
                    options = ScanColorMode.entries,
                    selected = settings.colorMode,
                    display = { it.label },
                    onSelect = { settings = settings.copy(colorMode = it) }
                )
                LabeledDropdown(
                    label = "Resolusi",
                    options = listOf(75, 150, 200, 300, 600, 1200),
                    selected = settings.dpi,
                    display = { "$it DPI" },
                    onSelect = { settings = settings.copy(dpi = it) }
                )
                SliderRow(
                    label = "Brightness",
                    value = settings.brightness.toFloat(),
                    range = -100f..100f,
                    steps = 199,
                    valueText = settings.brightness.toString(),
                    onValueChange = { settings = settings.copy(brightness = it.toInt()) }
                )
                SliderRow(
                    label = "Contrast",
                    value = settings.contrast.toFloat(),
                    range = -100f..100f,
                    steps = 199,
                    valueText = settings.contrast.toString(),
                    onValueChange = { settings = settings.copy(contrast = it.toInt()) }
                )
            }

            PrimaryButton(
                "Mulai scan",
                icon = Icons.Outlined.DocumentScanner,
                enabled = false,
                onClick = {}
            )
            Text(
                "Tombol dinonaktifkan karena backend scanner belum tersedia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionTitle("Alternatif")
            GlassCard {
                Text(
                    "Anda dapat mengimpor foto hasil pemindaian dari aplikasi lain, lalu memotong, " +
                        "memutar, mengatur kontras, dan mencetaknya melalui ALTOPRINT.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Buka editor gambar", icon = Icons.Outlined.Edit, onClick = onOpenEditor)
            }
        }
    }
}
