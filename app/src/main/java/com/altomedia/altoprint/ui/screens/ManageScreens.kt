package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.core.util.formatDateTime
import com.altomedia.altoprint.data.db.PrintHistoryEntity
import com.altomedia.altoprint.files.FileSharing
import com.altomedia.altoprint.files.StoredFile
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.ConfirmDialog
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.ui.util.tone
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext

@Composable
fun QueueScreen(onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val jobs by container.printRepository.activeJobs.collectAsStateWithLifecycle(initialValue = emptyList())
    val processing by container.printJobManager.processing.collectAsStateWithLifecycle()
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val connected = usbState is UsbConnectionState.Connected

    AppScaffold(title = "Antrean Cetak", subtitle = "${jobs.size} pekerjaan", onBack = onBack) {
        ScreenScroll {
            InfoBanner(
                text = "Antrean disimpan di perangkat dan diproses satu per satu. " +
                    "Pekerjaan yang terhenti saat aplikasi ditutup akan dipulihkan.",
                tone = Tone.INFO
            )

            if (!connected) {
                InfoBanner(
                    title = "Printer belum terhubung",
                    text = "Pekerjaan akan gagal dikirim tanpa koneksi USB.",
                    tone = Tone.WARNING
                )
            }

            if (jobs.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Print,
                    title = "Antrean kosong",
                    message = "Pekerjaan cetak baru akan muncul di sini.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            } else {
                jobs.forEach { job ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    job.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${job.kind.label()} · ${job.pages} halaman · ${job.copies} salinan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(job.state.label(), job.state.tone())
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = job.progress.coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "${(job.progress * 100).toInt()}% · ${formatDateTime(job.updatedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (job.error != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                job.error!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { container.printJobManager.cancel(job.id) },
                                enabled = job.state != com.altomedia.altoprint.core.model.PrintJobState.FAILED &&
                                    job.state != com.altomedia.altoprint.core.model.PrintJobState.CANCELLED
                            ) {
                                Icon(Icons.Outlined.Cancel, contentDescription = null)
                                Text("Batalkan", modifier = Modifier.padding(start = 4.dp))
                            }
                            TextButton(onClick = { scope.launch { container.printRepository.remove(job.id) } }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                Text("Hapus", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
            }

            PrimaryButton(
                if (processing) "Memproses…" else "Proses antrean sekarang",
                icon = Icons.Outlined.PlayArrow,
                enabled = connected && jobs.any { it.state == com.altomedia.altoprint.core.model.PrintJobState.QUEUED },
                loading = processing
            ) { container.printJobManager.requestProcessing() }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val history by container.printRepository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val connected = usbState is UsbConnectionState.Connected
    var confirmClear by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PrintHistoryEntity?>(null) }

    AppScaffold(title = "Riwayat Cetak", subtitle = "${history.size} entri", onBack = onBack) {
        ScreenScroll {
            if (history.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.History,
                    title = "Belum ada riwayat",
                    message = "Entri muncul setelah pekerjaan cetak selesai atau gagal.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            } else {
                InfoBanner(
                    text = "Tombol cetak ulang memerlukan berkas sumber yang masih dapat diakses dan printer yang terhubung.",
                    tone = Tone.NEUTRAL
                )
                history.forEach { item ->
                    GlassCard(padding = 14) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    formatDateTime(item.printedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                if (item.status == "SENT_UNCONFIRMED") "Terkirim" else item.status.lowercase(),
                                if (item.status == "FAILED") Tone.ERROR else Tone.SUCCESS
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Kertas", item.paper)
                        KeyValueRow("Salinan", item.copies.toString())
                        KeyValueRow("Warna / kualitas", "${item.colorMode} / ${item.quality}")
                        if (item.error != null) {
                            Text(
                                item.error!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                enabled = connected && item.sourceUri != null,
                                onClick = {
                                    scope.launch {
                                        container.printJobManager.retry(item)
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = null)
                                Text("Cetak ulang", modifier = Modifier.padding(start = 4.dp))
                            }
                            TextButton(onClick = { deleting = item }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                Text("Hapus", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
                SecondaryButton("Bersihkan riwayat") { confirmClear = true }
                if (!connected) {
                    InfoBanner(
                        text = "Hubungkan printer untuk mengaktifkan cetak ulang.",
                        tone = Tone.WARNING
                    )
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Bersihkan riwayat?",
            message = "Semua entri riwayat cetak akan dihapus. Tindakan ini tidak dapat dibatalkan.",
            onConfirm = {
                confirmClear = false
                scope.launch { container.printRepository.clearHistory() }
            },
            onDismiss = { confirmClear = false }
        )
    }
    deleting?.let { item ->
        ConfirmDialog(
            title = "Hapus entri?",
            message = "Entri \"${item.title}\" akan dihapus dari riwayat.",
            onConfirm = {
                deleting = null
                scope.launch { container.printRepository.deleteHistory(item.id) }
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
fun FileManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    var files by remember { mutableStateOf<List<StoredFile>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Semua") }
    var renaming by remember { mutableStateOf<StoredFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<StoredFile?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        files = container.fileStore.list()
    }

    LaunchedEffect(Unit) { refresh() }

    val filtered = files.filter { file ->
        val matchesQuery = query.isBlank() || file.name.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            "PDF" -> file.mime == "application/pdf"
            "Gambar" -> file.mime.startsWith("image/")
            "Lainnya" -> !file.mime.startsWith("image/") && file.mime != "application/pdf"
            else -> true
        }
        matchesQuery && matchesFilter
    }

    AppScaffold(title = "Berkas", subtitle = "Folder aplikasi", onBack = onBack) {
        ScreenScroll {
            GlassCard(padding = 14) {
                KeyValueRow("Jumlah berkas", files.size.toString())
                KeyValueRow("Total ukuran", formatBytes(files.sumOf { it.sizeBytes }))
                KeyValueRow("Lokasi", "Penyimpanan aplikasi (Exports, Scans, Documents)")
            }

            LabeledTextField(
                label = "Cari berkas",
                value = query,
                onValueChange = { query = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Semua", "PDF", "Gambar", "Lainnya").forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option) }
                    )
                }
            }

            if (message != null) {
                InfoBanner(text = message!!, tone = Tone.INFO)
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.FolderOpen,
                    title = "Tidak ada berkas",
                    message = if (files.isEmpty())
                        "Hasil scan, ekspor QR, dan PDF akan muncul di sini."
                    else "Tidak ada berkas yang cocok dengan pencarian.",
                    actionLabel = "Muat ulang",
                    onAction = { refresh(); message = "Daftar diperbarui." }
                )
            } else {
                filtered.forEach { file ->
                    GlassCard(padding = 12) {
                        Column {
                            Text(
                                file.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${file.mime} · ${formatBytes(file.sizeBytes)} · ${formatDateTime(file.lastModified)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = {
                                    runCatching { FileSharing.open(context, file.file) }
                                        .onFailure { message = "Tidak ada aplikasi untuk membuka berkas ini." }
                                }) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = "Buka")
                                }
                                IconButton(onClick = { FileSharing.share(context, listOf(file.file)) }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Bagikan")
                                }
                                IconButton(onClick = {
                                    renaming = file
                                    renameText = file.name
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Ubah nama")
                                }
                                IconButton(onClick = { deleting = file }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus")
                                }
                            }
                        }
                    }
                }
            }
            SecondaryButton("Muat ulang daftar") { refresh(); message = null }
            Spacer(Modifier.height(6.dp))
        }
    }

    renaming?.let { file ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Ubah nama") },
            text = {
                LabeledTextField(
                    label = "Nama berkas",
                    value = renameText,
                    onValueChange = { renameText = it }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        val renamed = container.fileStore.rename(file.file, renameText.trim())
                        message = if (renamed != null) "Nama diubah menjadi ${renamed.name}."
                        else "Gagal mengubah nama (nama mungkin sudah dipakai)."
                        renaming = null
                        refresh()
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Batal") } }
        )
    }

    deleting?.let { file ->
        ConfirmDialog(
            title = "Hapus berkas?",
            message = "\"${file.name}\" akan dihapus permanen dari penyimpanan aplikasi.",
            onConfirm = {
                val ok = container.fileStore.delete(file.file)
                message = if (ok) "Berkas dihapus." else "Gagal menghapus berkas."
                deleting = null
                refresh()
            },
            onDismiss = { deleting = null }
        )
    }
}
