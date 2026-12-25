package com.altomedia.altoprint.ui.screens

import androidx.compose.material.icons.outlined.PhotoLibrary
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Tune
import coil.compose.AsyncImage
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.di.PrintDraft
import com.altomedia.altoprint.pdf.PageSelection
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.print.SourcePageRenderer
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.Stepper
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.ui.print.PrintSettingsPanel
import com.altomedia.altoprint.ui.print.ChoiceChips
import com.altomedia.altoprint.ui.print.displayName
import com.altomedia.altoprint.ui.print.mimeOf
import com.altomedia.altoprint.ui.print.takePersistableRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PhotoPrintScreen(onBack: () -> Unit, onPreview: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    var selected by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var settings by remember { mutableStateOf(PrintSettings()) }
    var advanced by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { takePersistableRead(context, it) }
        selected = (selected + uris).distinct()
    }

    val blocking = settings.blockingErrors()

    AppScaffold(title = "Photo Selection Preview", subtitle = "Satu foto, satu halaman", onBack = onBack) {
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
                GlassCard(padding = 12) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                            .background(Color(0xFF0B1A2A), RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = selected.first(),
                            contentDescription = "Pratinjau foto",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().padding(8.dp)
                        )
                        StatusPill(
                            "1 / ${selected.size}",
                            Tone.INFO,
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                        )
                        StatusPill(
                            settings.scaling.label(),
                            Tone.NEUTRAL,
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconTile(Icons.Outlined.PhotoLibrary, AccentCyan, size = 36)
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (selected.size == 1) displayName(context, selected.first())
                                else "${selected.size} foto dipilih",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Setiap foto menjadi satu halaman.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(selected, key = { it.toString() }) { uri ->
                            Box {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                )
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(20.dp)
                                        .background(Color.Black.copy(alpha = 0.62f), CircleShape)
                                        .clickable { selected = selected - uri },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Hapus",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Box(
                                Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                    .clickable { launcher.launch(arrayOf("image/*")) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Tambah foto")
                            }
                        }
                    }
                }
            }

            SectionTitle("Print Setup")
            GlassCard {
                ChoiceChips(
                    label = "Orientation",
                    options = listOf(0, 1),
                    selected = if (settings.orientation == Orientation.PORTRAIT) 0 else 1,
                    display = { if (it == 0) "Potret" else "Lanskap" },
                    onSelect = { index ->
                        settings = settings.copy(
                            orientation = if (index == 0) Orientation.PORTRAIT else Orientation.LANDSCAPE
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                LabeledDropdown(
                    label = "Scale / penyesuaian gambar",
                    options = ScalingMode.entries,
                    selected = settings.scaling,
                    display = { it.label() },
                    onSelect = { settings = settings.copy(scaling = it) }
                )
                Spacer(Modifier.height(6.dp))
                Stepper(
                    label = "Copies",
                    value = settings.copies,
                    range = 1..99,
                    onValueChange = { settings = settings.copy(copies = it) }
                )
                SliderRow(
                    label = "Margin",
                    value = settings.marginMm,
                    range = 0f..20f,
                    steps = 19,
                    valueText = "${settings.marginMm.roundToInt()} mm",
                    onValueChange = { settings = settings.copy(marginMm = (it * 2).roundToInt() / 2f) }
                )
                SecondaryButton(
                    if (advanced) "Sembunyikan pengaturan lanjutan" else "Pengaturan lanjutan",
                    icon = Icons.Outlined.Tune
                ) { advanced = !advanced }
                if (advanced) {
                    Spacer(Modifier.height(8.dp))
                    PrintSettingsPanel(settings = settings, onChange = { settings = it })
                }
            }

            if (blocking.isNotEmpty()) {
                InfoBanner(text = blocking.joinToString("\n"), title = "Pengaturan belum valid", tone = Tone.ERROR)
            }

            PrimaryButton(
                "Pratinjau & Cetak",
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
                "Pratinjau & Cetak",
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
