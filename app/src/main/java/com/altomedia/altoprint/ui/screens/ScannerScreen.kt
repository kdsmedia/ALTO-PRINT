package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.ScanColorMode
import com.altomedia.altoprint.core.model.ScanSettings
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.ConnectedGreen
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
        title = "Epson L3210",
        subtitle = "Flatbed Scanner · USB OTG",
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard(padding = 12) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF0E2238), Color(0xFF081624))),
                            RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        IconTile(Icons.Outlined.DocumentScanner, AccentCyan, size = 58)
                        Text(
                            "Pratinjau scanner",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Belum ada data scan. Backend ESC/I-2 belum diimplementasikan, " +
                                "jadi aplikasi tidak menampilkan gambar hasil palsu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    StatusPill(
                        "USB OTG",
                        if (connected != null) Tone.SUCCESS else Tone.NEUTRAL,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                    )
                    Text(
                        "${settings.dpi} DPI · ${settings.colorMode.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                    )
                }
            }

            SectionTitle("Status perangkat")
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        Icons.Outlined.Usb,
                        if (connected != null) ConnectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 38
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            connected?.info?.model ?: "Belum terhubung",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (connected != null)
                                "${connected.info.vendorId.hexLabel()} / ${connected.info.productId.hexLabel()} · USB OTG"
                            else "Hubungkan printer untuk membaca identitas perangkat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        if (backend.available) "Aktif" else "Belum siap",
                        if (backend.available) Tone.SUCCESS else Tone.WARNING
                    )
                }
            }

            SectionTitle("Pengaturan scan")
            GlassCard {
                LabeledDropdown(
                    label = "Resolution",
                    options = listOf(75, 150, 200, 300, 600, 1200),
                    selected = settings.dpi,
                    display = { "$it DPI" },
                    onSelect = { settings = settings.copy(dpi = it) },
                    enabled = backend.available
                )
                Spacer(Modifier.height(8.dp))
                LabeledDropdown(
                    label = "Color Mode",
                    options = ScanColorMode.entries,
                    selected = settings.colorMode,
                    display = { it.label },
                    onSelect = { settings = settings.copy(colorMode = it) },
                    enabled = backend.available
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    backend.availabilityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    "Mulai Scan",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.DocumentScanner,
                    enabled = false
                ) {}
                SecondaryButton(
                    "Batal",
                    modifier = Modifier.weight(1f),
                    onClick = onBack
                )
            }

            InfoBanner(
                title = "Backend scanner belum tersedia",
                text = "Pemindaian L3210 memerlukan protokol ESC/I-2. Implementasi referensi yang tersedia " +
                    "berlisensi GPL dan tidak dipakai di aplikasi ini. Tombol scan dinonaktifkan secara jujur.",
                tone = Tone.WARNING
            )

            SectionTitle("Alternatif")
            GlassCard {
                Text(
                    "Impor foto hasil pemindaian dari aplikasi lain, lalu gunakan editor untuk memutar, " +
                        "memotong, mengatur kontras, dan mencetaknya.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Buka editor gambar", icon = Icons.Outlined.Edit, onClick = onOpenEditor)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
