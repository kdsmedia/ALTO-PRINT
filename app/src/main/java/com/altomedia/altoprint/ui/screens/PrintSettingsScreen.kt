package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.data.db.PrintPresetEntity
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.CompactAction3D
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.print.PrintSettingsPanel
import kotlinx.coroutines.launch

@Composable
fun PrintSettingsScreen(onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val draft by container.printDraft.current.collectAsStateWithLifecycle()
    val presets by container.printRepository.presets.collectAsStateWithLifecycle(initialValue = emptyList())
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<PrintPresetEntity?>(null) }
    var renameName by remember { mutableStateOf("") }

    val d = draft
    if (d == null) {
        AppScaffold(title = "Pengaturan Cetak", onBack = onBack) {
            ScreenScroll {
                EmptyState(
                    icon = Icons.Outlined.Save,
                    title = "Tidak ada draf",
                    message = "Buka pratinjau cetak terlebih dahulu untuk mengubah pengaturan.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            }
        }
        return
    }

    AppScaffold(title = "Pengaturan Cetak", subtitle = d.title, onBack = onBack) {
        ScreenScroll {
            GlassCard {
                PrintSettingsPanel(
                    settings = d.settings,
                    onChange = { updated -> container.printDraft.update { it?.copy(settings = updated) } }
                )
            }

            SectionTitle("Preset", "${presets.size}")
            if (presets.isEmpty()) {
                GlassCard {
                    Text("Belum ada preset.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Simpan kombinasi pengaturan yang sering dipakai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                presets.forEach { preset ->
                    GlassCard(padding = 12) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    container.printRepository.decodeSettings(preset.settingsJson).paper.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CompactAction3D(
                                "Terapkan",
                                Icons.Outlined.Check,
                                onClick = {
                                    val applied = container.printRepository.decodeSettings(preset.settingsJson)
                                    container.printDraft.update { it?.copy(settings = applied) }
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            IconAction3D(
                                Icons.Outlined.Edit,
                                contentDescription = "Ubah nama preset",
                                onClick = {
                                    renaming = preset
                                    renameName = preset.name
                                },
                                size = 34.dp,
                                iconSize = 16.dp
                            )
                            Spacer(Modifier.width(4.dp))
                            IconAction3D(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus preset",
                                onClick = { scope.launch { container.printRepository.deletePreset(preset) } },
                                size = 34.dp,
                                iconSize = 16.dp,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryButton(
                    "Simpan preset",
                    modifier = Modifier.weight(1.3f),
                    icon = Icons.Outlined.Save
                ) {
                    presetName = "Preset ${presets.size + 1}"
                    showSaveDialog = true
                }
                PrimaryButton(
                    "Selesai",
                    modifier = Modifier.weight(0.7f),
                    onClick = onBack
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    renaming?.let { preset ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Ubah nama preset") },
            text = {
                LabeledTextField(
                    label = "Nama preset",
                    value = renameName,
                    onValueChange = { renameName = it }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameName.isNotBlank(),
                    onClick = {
                        val name = renameName.trim()
                        if (name.isNotEmpty()) {
                            scope.launch {
                                container.printRepository.renamePreset(preset.id, name)
                                renaming = null
                            }
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("Batal") }
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Simpan preset") },
            text = {
                Column {
                    LabeledTextField(
                        label = "Nama preset",
                        value = presetName,
                        onValueChange = { presetName = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Menyimpan: ${d.settings.paper.displayName}, ${d.settings.colorMode}, ${d.settings.quality}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = presetName.isNotBlank(),
                    onClick = {
                        val name = presetName.trim()
                        if (name.isNotEmpty()) {
                            scope.launch {
                                container.printRepository.savePreset(name, d.settings)
                                showSaveDialog = false
                            }
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Batal") }
            }
        )
    }
}
