package com.altomedia.altoprint.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ui.theme.AccentCyan

/**
 * App-wide update prompt. The six-hour worker can discover a release while the
 * user is anywhere in the app, so the dialog is hosted above the nav graph
 * instead of inside [com.altomedia.altoprint.ui.screens.OtaScreen].
 */
@Composable
fun UpdatePromptHost(onOpenOta: () -> Unit) {
    val container = rememberContainer()
    val checkState by container.updateManager.checkState.collectAsStateWithLifecycle()
    val info = (checkState as? UpdateCheck.Available)?.info ?: return
    val manifest = info.manifest
    val manualCheckTrigger by container.updateManager.manualCheckTrigger.collectAsStateWithLifecycle()
    var dismissedVersion by rememberSaveable { mutableIntStateOf(0) }
    var handledTrigger by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(manualCheckTrigger) {
        if (manualCheckTrigger > handledTrigger) {
            handledTrigger = manualCheckTrigger
            dismissedVersion = 0
        }
    }

    if (dismissedVersion >= manifest.versionCode) return

    val dismiss = {
        if (!info.isMandatory) dismissedVersion = manifest.versionCode
    }

    Dialog(onDismissRequest = dismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = 20
        ) {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.SystemUpdate, AccentCyan, size = 46)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Pembaruan tersedia",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "AltoPrint ${manifest.versionName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (info.isMandatory) StatusPill("Wajib", Tone.WARNING)
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    manifest.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (manifest.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        manifest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (manifest.changelog.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Yang baru",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    manifest.changelog.take(6).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", color = AccentCyan, style = MaterialTheme.typography.bodyMedium)
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (manifest.sizeBytes > 0) {
                        Text(
                            formatBytes(manifest.sizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    manifest.releaseDate?.let { date ->
                        Text(
                            date,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (info.isMandatory) "Wajib dipasang" else "Opsional",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (info.isMandatory) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(18.dp))
                PrimaryButton("Perbarui Sekarang", icon = Icons.Outlined.SystemUpdate) {
                    dismissedVersion = manifest.versionCode
                    container.updateManager.download(info)
                    onOpenOta()
                }
                if (!info.isMandatory) {
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("Nanti") {
                        dismissedVersion = manifest.versionCode
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(
                        text = "Pembaruan ini wajib dipasang. Unduhan akan dimulai dan halaman OTA akan dibuka.",
                        tone = Tone.WARNING
                    )
                }
            }
        }
    }
}
