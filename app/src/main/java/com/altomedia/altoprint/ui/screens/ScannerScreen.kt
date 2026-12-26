package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.core.model.ScanColorMode
import com.altomedia.altoprint.core.model.ScanSettings
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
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
        subtitle = "Flatbed scanner",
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
            ScannerBedCard(available = backend.available)

            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Pengaturan scan", modifier = Modifier.weight(1f))
                StatusPill("Flatbed", Tone.NEUTRAL)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScanChoiceTile(
                    label = "Warna",
                    value = settings.colorMode.label,
                    icon = Icons.Outlined.Palette,
                    options = ScanColorMode.entries.map { it.label },
                    enabled = backend.available,
                    modifier = Modifier.weight(1f)
                ) { name ->
                    ScanColorMode.entries.firstOrNull { it.label == name }?.let {
                        settings = settings.copy(colorMode = it)
                    }
                }
                ScanChoiceTile(
                    label = "Resolusi",
                    value = "${settings.dpi} dpi",
                    icon = Icons.Outlined.Tune,
                    options = listOf(75, 150, 200, 300, 600, 1200).map { "$it dpi" },
                    enabled = backend.available,
                    modifier = Modifier.weight(1f)
                ) { name ->
                    name.removeSuffix(" dpi").toIntOrNull()?.let { settings = settings.copy(dpi = it) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScanChoiceTile(
                    label = "Kertas",
                    value = settings.paper.shortLabel(),
                    icon = Icons.Outlined.Straighten,
                    options = PaperSize.entries.map { it.displayName },
                    enabled = backend.available,
                    modifier = Modifier.weight(1f)
                ) { name ->
                    PaperSize.entries.firstOrNull { it.displayName == name }
                        ?.let { settings = settings.copy(paper = it) }
                }
                ScanChoiceTile(
                    label = "Koreksi",
                    value = if (settings.brightness == 0 && settings.contrast == 0) "Auto"
                    else "${settings.brightness} / ${settings.contrast}",
                    icon = Icons.Outlined.Edit,
                    options = listOf("Auto", "Manual"),
                    enabled = backend.available,
                    modifier = Modifier.weight(1f)
                ) { mode ->
                    if (mode == "Auto") {
                        settings = settings.copy(brightness = 0, contrast = 0)
                        advanced = false
                    } else {
                        advanced = true
                    }
                }
            }

            if (advanced) {
                GlassCard(padding = 12) {
                    SectionTitle("Koreksi gambar")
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

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryButton(
                    "Mulai Scan",
                    modifier = Modifier.weight(1.4f),
                    icon = Icons.Outlined.DocumentScanner,
                    enabled = false
                ) {}
                SecondaryButton(
                    "Editor",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Edit,
                    onClick = onOpenEditor
                )
                IconAction3D(
                    Icons.Outlined.Close,
                    contentDescription = "Batal dan kembali",
                    onClick = onBack,
                    size = 42.dp,
                    iconSize = 18.dp
                )
            }

            if (!backend.available) {
                InfoBanner(
                    title = "Scanner belum aktif",
                    text = backend.availabilityNote,
                    tone = Tone.WARNING
                )
            }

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

@Composable
private fun ScannerBedCard(available: Boolean) {
    GlassCard(padding = 8) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.94f)
                .shadow(
                    10.dp,
                    RoundedCornerShape(14.dp),
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF252B35), Color(0xFF0B0E13))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "FLATBED",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.6.sp,
                color = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.align(Alignment.TopStart)
            )
            StatusPill(
                if (available) "Siap" else "Belum siap",
                if (available) Tone.SUCCESS else Tone.WARNING,
                modifier = Modifier.align(Alignment.TopEnd)
            )
            Box(
                Modifier
                    .fillMaxHeight(0.78f)
                    .aspectRatio(0.72f)
                    .shadow(7.dp, RoundedCornerShape(5.dp), clip = false)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFDFCF8), Color(0xFFEDEAE0))
                        )
                    )
                    .border(1.dp, Color.White, RoundedCornerShape(5.dp))
            ) {
                Text(
                    "AREA KACA",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFFAAA497),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                )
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
                    "Letakkan dokumen di sini",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9A968B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)
                )
            }
            Row(
                Modifier.align(Alignment.BottomStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(Icons.Outlined.DocumentScanner, AccentCyan, size = 22)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Letakkan dokumen menghadap ke bawah",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ScanChoiceTile(
    label: String,
    value: String,
    icon: ImageVector,
    options: List<String>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().height(80.dp),
            onClick = if (enabled) ({ expanded = true }) else null,
            padding = 9
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon, MaterialTheme.colorScheme.primary, size = 24)
                    Spacer(Modifier.size(6.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.35f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun PaperSize.shortLabel(): String = when (this) {
    PaperSize.A4 -> "A4"
    PaperSize.A5 -> "A5"
    PaperSize.A6 -> "A6"
    PaperSize.LETTER -> "Letter"
    PaperSize.LEGAL -> "Legal"
    PaperSize.PHOTO_10X15 -> "10×15"
    PaperSize.PHOTO_13X18 -> "13×18"
    PaperSize.CUSTOM -> "Khusus"
}
