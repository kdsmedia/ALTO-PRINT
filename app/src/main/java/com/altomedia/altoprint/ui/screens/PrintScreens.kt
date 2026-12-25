package com.altomedia.altoprint.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.di.PrintDraft
import com.altomedia.altoprint.pdf.PageSelection
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.print.SourcePageRenderer
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.print.PrintSettingsPanel
import com.altomedia.altoprint.ui.print.displayName
import com.altomedia.altoprint.ui.print.mimeOf
import com.altomedia.altoprint.ui.print.takePersistableRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotoPrintScreen(onBack: () -> Unit, onPreview: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    var selected by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var settings by remember { mutableStateOf(PrintSettings()) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { takePersistableRead(context, it) }
        selected = (selected + uris).distinct()
    }

    val blocking = settings.blockingErrors()

    AppScaffold(title = "Cetak Foto", subtitle = "Satu foto, satu halaman", onBack = onBack) {
        ScreenScroll {
            if (selected.isEmpty()) {
                GlassCard {
                    EmptyState(
                        icon = Icons.Outlined.UploadFile,
                        title = "Belum ada foto",
                        message = "Pilih satu atau beberapa foto dari penyimpanan. Format JPEG dan PNG didukung.",
                        actionLabel = "Pilih foto",
                        onAction = { launcher.launch(arrayOf("image/*")) }
                    )
                }
            } else {
                GlassCard(padding = 14) {
                    SectionTitle("Foto dipilih", "${selected.size}")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        items(selected, key = { it.toString() }) { uri ->
                            Box {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                        .clickable { selected = selected - uri },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Hapus",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Box(
                                Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .clickable { launcher.launch(arrayOf("image/*")) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Tambah", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Urutan cetak mengikuti urutan pilihan. Setiap foto dicetak pada halaman terpisah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            GlassCard {
                SectionTitle("Pengaturan cetak")
                Spacer(Modifier.height(8.dp))
                PrintSettingsPanel(settings = settings, onChange = { settings = it })
            }

            if (blocking.isNotEmpty()) {
                InfoBanner(text = blocking.joinToString("\n"), title = "Pengaturan belum valid", tone = Tone.ERROR)
            }

            PrimaryButton(
                "Pratinjau & cetak",
                icon = Icons.Outlined.Print,
                enabled = selected.isNotEmpty() && blocking.isEmpty()
            ) {
                if (selected.isNotEmpty()) {
                    val title = if (selected.size == 1) displayName(context, selected.first())
                    else "${selected.size} foto"
                    container.printDraft.set(
                        PrintDraft(
                            title = title,
                            kind = JobKind.PHOTO,
                            sourceUris = selected.map { it.toString() },
                            pageSelection = null,
                            pageCount = selected.size,
                            settings = settings
                        )
                    )
                    onPreview()
                }
            }
        }
    }
}

@Composable
fun DocumentPrintScreen(
    onBack: () -> Unit,
    onPreview: () -> Unit,
    pdfOnly: Boolean = false
) {
    val context = LocalContext.current
    val container = rememberContainer()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var settings by remember { mutableStateOf(PrintSettings()) }
    var selection by remember { mutableStateOf("all") }
    var pageCount by remember { mutableStateOf<Int?>(null) }
    var pdfTotal by remember { mutableStateOf<Int?>(null) }
    var computing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val renderer = remember { SourcePageRenderer(context, container.imageEngine) }
    val mime = uri?.let { mimeOf(context, it) } ?: ""
    val isPdf = mime == "application/pdf"
    val kind = if (isPdf) JobKind.PDF else JobKind.DOCUMENT

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            takePersistableRead(context, picked)
            uri = picked
            error = null
        }
    }

    LaunchedEffect(uri, settings, selection) {
        val picked = uri
        if (picked == null) {
            computing = false
            pageCount = null
            pdfTotal = null
            return@LaunchedEffect
        }
        computing = true
        error = null
        try {
            val type = mimeOf(context, picked)
            if (type == "application/pdf") {
                val total = withContext(Dispatchers.IO) {
                    PdfDocumentSource(context, picked).use { it.pageCount }
                }
                pdfTotal = total
                pageCount = PageSelection.parse(selection, total).size
            } else {
                if (pdfOnly) throw IllegalArgumentException("Berkas yang dipilih bukan PDF.")
                pdfTotal = null
                pageCount = withContext(Dispatchers.IO) {
                    renderer.pageCount(kind, picked.toString(), null, settings)
                }
            }
        } catch (t: Throwable) {
            pageCount = null
            error = t.message ?: "Berkas tidak dapat dibaca"
        } finally {
            computing = false
        }
    }

    val blocking = settings.blockingErrors()
    val canPreview = uri != null && (pageCount ?: 0) > 0 && error == null && blocking.isEmpty()

    AppScaffold(
        title = if (pdfOnly) "Cetak PDF" else "Cetak Dokumen",
        subtitle = if (pdfOnly) "Pilih halaman PDF" else "PDF, teks, atau gambar",
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard {
                if (uri == null) {
                    EmptyState(
                        icon = if (pdfOnly) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                        title = "Belum ada berkas",
                        message = if (pdfOnly) "Pilih berkas PDF untuk dicetak."
                        else "Pilih PDF, berkas teks, atau gambar dari penyimpanan.",
                        actionLabel = "Pilih berkas",
                        onAction = {
                            launcher.launch(
                                if (pdfOnly) arrayOf("application/pdf")
                                else arrayOf("application/pdf", "text/plain", "image/*")
                            )
                        }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                displayName(context, uri!!),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    append(mime.ifBlank { "Tipe tidak diketahui" })
                                    when {
                                        computing -> append(" · menghitung halaman…")
                                        pageCount != null -> append(" · $pageCount halaman")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isPdf) {
                        Spacer(Modifier.height(10.dp))
                        LabeledTextField(
                            label = "Halaman yang dicetak",
                            value = selection,
                            onValueChange = { selection = it },
                            supporting = "Total ${pdfTotal ?: "-"} halaman. Contoh: all, 1-3, 1,4,6",
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Text
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        if (pdfOnly) "Ganti PDF" else "Ganti berkas",
                        icon = Icons.Outlined.UploadFile
                    ) {
                        launcher.launch(
                            if (pdfOnly) arrayOf("application/pdf")
                            else arrayOf("application/pdf", "text/plain", "image/*")
                        )
                    }
                }
            }

            if (error != null) {
                InfoBanner(text = error!!, title = "Berkas bermasalah", tone = Tone.ERROR)
            }
            if (uri != null && !isPdf && mime == "text/plain") {
                InfoBanner(
                    text = "Teks akan dicetak dengan font monospace. Jumlah halaman dihitung dari ukuran kertas dan margin.",
                    tone = Tone.INFO
                )
            }

            GlassCard {
                SectionTitle("Pengaturan cetak")
                Spacer(Modifier.height(8.dp))
                PrintSettingsPanel(settings = settings, onChange = { settings = it })
            }

            if (blocking.isNotEmpty()) {
                InfoBanner(text = blocking.joinToString("\n"), title = "Pengaturan belum valid", tone = Tone.ERROR)
            }

            PrimaryButton(
                "Pratinjau & cetak",
                icon = Icons.Outlined.Print,
                enabled = canPreview
            ) {
                val picked = uri ?: return@PrimaryButton
                val pages = pageCount ?: return@PrimaryButton
                container.printDraft.set(
                    PrintDraft(
                        title = displayName(context, picked),
                        kind = kind,
                        sourceUris = listOf(picked.toString()),
                        pageSelection = if (isPdf) selection else null,
                        pageCount = pages,
                        settings = settings
                    )
                )
                onPreview()
            }
        }
    }
}
