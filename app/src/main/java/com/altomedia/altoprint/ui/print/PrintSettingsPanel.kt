package com.altomedia.altoprint.ui.print

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.core.model.PaperType
import com.altomedia.altoprint.core.model.PrintQuality
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.Stepper
import com.altomedia.altoprint.ui.components.SwitchRow
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.util.label
import kotlin.math.roundToInt

@Composable
fun ChoiceChips(
    label: String,
    options: List<Int>,
    selected: Int,
    display: (Int) -> String,
    onSelect: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(display(option)) }
                )
            }
        }
    }
}

@Composable
fun PrintSettingsPanel(
    settings: PrintSettings,
    onChange: (PrintSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LabeledDropdown(
            label = "Ukuran kertas",
            options = PaperSize.entries,
            selected = settings.paper,
            display = { it.displayName },
            onSelect = { onChange(settings.copy(paper = it)) }
        )
        if (settings.paper.isCustom) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledTextField(
                    label = "Lebar (mm)",
                    value = settings.customWidthMm.roundToInt().toString(),
                    onValueChange = { text ->
                        text.toFloatOrNull()?.let { onChange(settings.copy(customWidthMm = it)) }
                    },
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                LabeledTextField(
                    label = "Tinggi (mm)",
                    value = settings.customHeightMm.roundToInt().toString(),
                    onValueChange = { text ->
                        text.toFloatOrNull()?.let { onChange(settings.copy(customHeightMm = it)) }
                    },
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
        }
        ChoiceChips(
            label = "Orientasi",
            options = listOf(0, 1),
            selected = if (settings.orientation == Orientation.PORTRAIT) 0 else 1,
            display = { if (it == 0) Orientation.PORTRAIT.label() else Orientation.LANDSCAPE.label() },
            onSelect = {
                onChange(
                    settings.copy(
                        orientation = if (it == 0) Orientation.PORTRAIT else Orientation.LANDSCAPE
                    )
                )
            }
        )
        LabeledDropdown(
            label = "Mode warna",
            options = ColorMode.entries,
            selected = settings.colorMode,
            display = { it.label() },
            onSelect = { onChange(settings.copy(colorMode = it)) }
        )
        LabeledDropdown(
            label = "Kualitas cetak",
            options = PrintQuality.entries,
            selected = settings.quality,
            display = { it.label() },
            onSelect = { onChange(settings.copy(quality = it)) }
        )
        LabeledDropdown(
            label = "Jenis kertas",
            options = PaperType.entries,
            selected = settings.paperType,
            display = { it.label() },
            onSelect = { onChange(settings.copy(paperType = it)) }
        )
        Stepper(
            label = "Jumlah salinan",
            value = settings.copies,
            range = 1..99,
            onValueChange = { onChange(settings.copy(copies = it)) }
        )
        SliderRow(
            label = "Margin",
            value = settings.marginMm,
            range = 0f..20f,
            steps = 19,
            valueText = "${settings.marginMm.roundToInt()} mm",
            onValueChange = { onChange(settings.copy(marginMm = (it * 2).roundToInt() / 2f)) }
        )
        LabeledDropdown(
            label = "Penyesuaian gambar",
            options = ScalingMode.entries,
            selected = settings.scaling,
            display = { it.label() },
            onSelect = { onChange(settings.copy(scaling = it)) }
        )
        ChoiceChips(
            label = "Rotasi",
            options = listOf(0, 90, 180, 270),
            selected = settings.rotationDegrees,
            display = { "$it°" },
            onSelect = { onChange(settings.copy(rotationDegrees = it)) }
        )
        SwitchRow(
            title = "Cetak dua arah lambat",
            subtitle = "Mengurangi artefak pada media foto.",
            checked = settings.slowBidirectional,
            onCheckedChange = { onChange(settings.copy(slowBidirectional = it)) }
        )
        SwitchRow(
            title = "Manual duplex",
            subtitle = "Belum tersedia: belum ada panduan balik kertas yang terverifikasi.",
            checked = settings.manualDuplex,
            enabled = false,
            onCheckedChange = {}
        )
        SwitchRow(
            title = "Borderless",
            subtitle = "Belum didukung oleh backend ESC/P-R USB ini.",
            checked = false,
            enabled = false,
            onCheckedChange = {}
        )
        val errors = settings.validationErrors()
        if (errors.isNotEmpty()) {
            InfoBanner(
                text = errors.joinToString("\n"),
                title = "Periksa pengaturan",
                tone = Tone.WARNING
            )
        }
    }
}
