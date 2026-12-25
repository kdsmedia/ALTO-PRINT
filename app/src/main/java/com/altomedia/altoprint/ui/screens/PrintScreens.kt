package com.altomedia.altoprint.ui.screens

import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material.icons.outlined.GridView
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
import com.altomedia.altoprint.ui.components.SelectRow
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

    AppScaffold(title = "Photo Selection Preview", onBack = onBack) {
        ScreenScroll {
            if (selected.isEmpty()) {
                GlassCard {
                    EmptyState(
                        icon = Icons.Outlined.UploadFile,
                        title = "Belum ada foto",
                        message = "Pilih satu atau beberapa foto. Format JPEG dan PNG didukung.",
                        actionLabel = "Pilih foto",
                        onAction = { launcher.launch(arrayOf("image/*")) }
                    )
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(275.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF101216)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = selected.first(),
                        contentDescription = "Pratinjau foto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(275.dp)
                    )
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill("1 / ${selected.size}", Tone.INFO)
                        StatusPill(settings.scaling.label(), Tone.NEUTRAL)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Ganti", modifier = Modifier.weight(1f)) {
                        launcher.launch(arrayOf("image/*"))
                    }
                    SecondaryButton("Tambah", modifier = Modifier.weight(1f)) {
                        launcher.launch(arrayOf("image/*"))
                    }
                }
            }

            GlassCard(padding = 14) {
                SelectRow(
                    label = "Crop",
                    value = settings.scaling.label(),
                    options = ScalingMode.entries.map { it.label() },
                    onSelect = { label ->
                        ScalingMode.entries.firstOrNull { it.label() == label }?.let {
                            settings = settings.copy(scaling = it)
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Orientation",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChips(
                        label = "",
                        options = listOf(0, 1),
                        selected = if (settings.orientation == Orientation.PORTRAIT) 0 else 1,
                        display = { if (it == 0) "Portrait" else "Landscape" },
                        onSelect = { index ->
                            settings = settings.copy(
                                orientation = if (index == 0) Orientation.PORTRAIT else Orientation.LANDSCAPE
                            )
                        }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                Stepper(
                    label = "Copies",
                    value = settings.copies,
                    range = 1..99,
                    onValueChange = { settings = settings.copy(copies = it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SliderRow(
                    label = "Margin",
                    value = settings.marginMm,
                    range = 0f..20f,
                    steps = 19,
                    valueText = "${settings.marginMm.roundToInt()} mm",
                    onValueChange = { settings = settings.copy(marginMm = (it * 2).roundToInt() / 2f) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Layout",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1x1", "2x2", "4x4", "9x9").forEachIndexed { index, label ->
                            val enabled = index == 0
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .background(
                                        if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (enabled) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }

            if (blocking.isNotEmpty()) {
                InfoBanner(text = blocking.joinToString("\n"), title = "Pengaturan belum valid", tone = Tone.ERROR)
            }

            PrimaryButton(
                "CETAK (PRINT)",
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
            SecondaryButton("Pengaturan lanjutan", icon = Icons.Outlined.Tune) { advanced = !advanced }
            if (advanced) {
                GlassCard {
                    PrintSettingsPanel(settings = settings, onChange = { settings = it })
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
