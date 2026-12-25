package com.altomedia.altoprint.ui.screens

import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Description
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.graphics.Color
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
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.NavigationRow
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PillTabs
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.ui.util.tone
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext

@Composable
fun QueueScreen(onBack: () -> Unit, onHistory: () -> Unit = {}) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val jobs by container.printRepository.activeJobs.collectAsStateWithLifecycle(initialValue = emptyList())
    val processing by container.printJobManager.processing.collectAsStateWithLifecycle()
    val usbState by container.usb.state.collectAsStateWithLifecycle()
    val connected = usbState is UsbConnectionState.Connected

    AppScaffold(
        title = "Print Queue",
        onBack = onBack,
        actions = {
            IconButton(onClick = onHistory) {
                Icon(Icons.Outlined.History, contentDescription = "Riwayat cetak")
            }
        }
    ) {
        ScreenScroll {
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
                    GlassCard(padding = 12) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Icons.Outlined.Print, AccentCyan, size = 32)
                            Spacer(Modifier.width(9.dp))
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
                            val retryable = job.state == com.altomedia.altoprint.core.model.PrintJobState.FAILED ||
                                job.state == com.altomedia.altoprint.core.model.PrintJobState.CANCELLED
                            if (retryable) {
                                TextButton(
                                    enabled = connected,
                                    onClick = {
                                        scope.launch {
                                            container.printRepository.updateState(
                                                job.id,
                                                com.altomedia.altoprint.core.model.PrintJobState.QUEUED
                                            )
                                            container.printJobManager.requestProcessing()
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Replay, contentDescription = null)
                                    Text("Retry", modifier = Modifier.padding(start = 4.dp))
                                }
                            }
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
                if (processing) "Memproses…" else "Proses Antrean",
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

    AppScaffold(title = "Print History", onBack = onBack) {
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    var files by remember { mutableStateOf<List<StoredFile>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var actionTarget by remember { mutableStateOf<StoredFile?>(null) }
    var renaming by remember { mutableStateOf<StoredFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<StoredFile?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }

    fun refresh() {
        files = container.fileStore.list()
    }

    LaunchedEffect(Unit) { refresh() }

    val filtered = files.filter { file ->
        val matchesQuery = query.isBlank() || file.name.contains(query, ignoreCase = true)
        val matchesTab = when (tab) {
            1 -> file.mime == "application/pdf"
            2 -> file.mime.startsWith("image/")
            3 -> file.file.parentFile?.name == com.altomedia.altoprint.files.AppFileStore.SCANS
            else -> true
        }
        matchesQuery && matchesTab
    }

    AppScaffold(
        title = "Local File",
        onBack = onBack,
        actions = {
            IconButton(onClick = { searchOpen = !searchOpen }) {
                Icon(Icons.Outlined.Search, contentDescription = "Cari")
            }
            IconButton(onClick = { refresh(); message = null }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang")
            }
        }
    ) {
        ScreenScroll {
            PillTabs(
                labels = listOf("Recent", "PDF", "Photos", "Scans"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )

            if (searchOpen) {
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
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
                GlassCard(padding = 0) {
                    filtered.forEachIndexed { index, file ->
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconTile(fileIcon(file.mime), fileAccent(file.mime), size = 34)
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${formatBytes(file.sizeBytes)} · ${formatDateTime(file.lastModified)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { actionTarget = file }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Aksi berkas")
                            }
                        }
                        if (index != filtered.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }

            Text(
                "${files.size} berkas · ${formatBytes(files.sumOf { it.sizeBytes })}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    actionTarget?.let { file ->
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 28.dp)) {
                Text(file.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${file.mime} · ${formatBytes(file.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                NavigationRow("Open", "Buka dengan aplikasi lain", Icons.Outlined.OpenInNew) {
                    actionTarget = null
                    runCatching { FileSharing.open(context, file.file) }
                        .onFailure { message = "Tidak ada aplikasi untuk membuka berkas ini." }
                }
                NavigationRow("Copy Path", file.file.absolutePath, Icons.Outlined.ContentCopy) {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("AltoPrint path", file.file.absolutePath))
                    actionTarget = null
                    message = "Path disalin ke clipboard."
                }
                NavigationRow("Rename", "Ubah nama berkas", Icons.Outlined.Edit) {
                    renaming = file
                    renameText = file.name
                    actionTarget = null
                }
                NavigationRow("Share", "Bagikan berkas", Icons.Outlined.Share) {
                    actionTarget = null
                    FileSharing.share(context, listOf(file.file))
                }
                NavigationRow(
                    "Delete",
                    "Hapus permanen",
                    Icons.Outlined.DeleteOutline,
                    accent = MaterialTheme.colorScheme.error
                ) {
                    deleting = file
                    actionTarget = null
                }
            }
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

private fun fileIcon(mime: String) = when {
    mime == "application/pdf" -> Icons.Outlined.PictureAsPdf
    mime.startsWith("image/") -> Icons.Outlined.Image
    else -> Icons.Outlined.Description
}

private fun fileAccent(mime: String) = when {
    mime == "application/pdf" -> Color(0xFFFF8A80)
    mime.startsWith("image/") -> Color(0xFF7CC7F7)
    else -> Color(0xFFF7C873)
}
