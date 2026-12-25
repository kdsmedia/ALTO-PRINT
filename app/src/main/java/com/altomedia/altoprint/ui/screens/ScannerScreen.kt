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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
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
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SelectRow
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.usb.UsbConnectionState

@Composable
fun ScannerScreen(onBack: () -> Unit, onOpenEditor: () -> Unit) {
    val container = rememberContainer()
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val backend = container.scannerBackend
    var settings by remember { mutableStateOf(ScanSettings()) }
    var advanced by remember { mutableStateOf(false) }

    val connected = usbState as? UsbConnectionState.Connected
    val deviceName = connected?.info?.model ?: "EPSON L3210"

    AppScaffold(
        title = deviceName,
        onBack = onBack,
        actions = {
            StatusPill(
                if (connected != null) "USB OTG" else "Offline",
                if (connected != null) Tone.SUCCESS else Tone.NEUTRAL
            )
            Spacer(Modifier.width(10.dp))
        }
    ) {
        ScreenScroll {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.78f)
                    .background(Color(0xFF0E1014), RoundedCornerShape(10.dp))
                    .border(1.dp, AppBorder, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .background(Color(0xFFF7F6F1), RoundedCornerShape(2.dp))
                        .border(1.dp, Color(0xFFD8D5CC), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.Center)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color(0xFF4DA3FF), Color.Transparent)
                                )
                            )
                    )
                    Text(
                        "Belum ada data scan",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF9A968B),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    )
                }
                StatusPill(
                    if (backend.available) "Siap" else "Belum siap",
                    if (backend.available) Tone.SUCCESS else Tone.WARNING,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            GlassCard(padding = 14) {
                SelectRow(
                    label = "Source",
                    value = "Flatbed",
                    options = listOf("Flatbed"),
                    onSelect = {}
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Color Mode",
                    value = settings.colorMode.label,
                    options = ScanColorMode.entries.map { it.label },
                    onSelect = { name ->
                        ScanColorMode.entries.firstOrNull { it.label == name }?.let {
                            settings = settings.copy(colorMode = it)
                        }
                    },
                    enabled = backend.available
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Resolution",
                    value = "${settings.dpi} dpi",
                    options = listOf(75, 150, 200, 300, 600, 1200).map { "$it dpi" },
                    onSelect = { name ->
                        name.removeSuffix(" dpi").toIntOrNull()?.let { settings = settings.copy(dpi = it) }
                    },
                    enabled = backend.available
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Paper",
                    value = settings.paper.displayName,
                    options = com.altomedia.altoprint.core.model.PaperSize.entries.map { it.displayName },
                    onSelect = { name ->
                        com.altomedia.altoprint.core.model.PaperSize.entries
                            .firstOrNull { it.displayName == name }
                            ?.let { settings = settings.copy(paper = it) }
                    },
                    enabled = backend.available
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Brightness / Contrast",
                    value = if (settings.brightness == 0 && settings.contrast == 0) "Auto"
                    else "${settings.brightness} / ${settings.contrast}",
                    options = listOf("Auto", "Manual"),
                    onSelect = { if (it == "Auto") settings = settings.copy(brightness = 0, contrast = 0) else advanced = true }
                )
                if (advanced) {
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
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    "Mulai Scan",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.DocumentScanner,
                    enabled = false
                ) {}
                SecondaryButton(
                    "Cancel",
                    modifier = Modifier.weight(1f),
                    onClick = onBack
                )
            }

            InfoBanner(
                title = "Scanner belum aktif",
                text = backend.availabilityNote,
                tone = Tone.WARNING
            )

            SecondaryButton("Buka editor gambar", icon = Icons.Outlined.Edit, onClick = onOpenEditor)
            Text(
                "Impor hasil scan dari aplikasi lain, lalu sunting dan cetak dari AltoPrint.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
