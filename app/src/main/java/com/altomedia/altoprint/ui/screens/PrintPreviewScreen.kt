package com.altomedia.altoprint.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.pdf.PageSelection
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.print.SourcePageRenderer
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.LoadingRow
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.Stepper
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.print.ChoiceChips
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PrintPreviewScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val draft by container.printDraft.current.collectAsStateWithLifecycle()
    val usbState by container.usb.state.collectAsStateWithLifecycle()

    var pageIndex by remember { mutableStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(false) }
    var renderError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var totalPdfPages by remember { mutableStateOf<Int?>(null) }
    var rangeText by remember { mutableStateOf("all") }
    var rangeError by remember { mutableStateOf<String?>(null) }

    val renderer = remember { SourcePageRenderer(context, container.imageEngine) }
    val connected = usbState is UsbConnectionState.Connected

    LaunchedEffect(draft?.sourceUri, draft?.kind) {
        val d = draft ?: return@LaunchedEffect
        rangeText = d.pageSelection ?: "all"
        totalPdfPages = if (d.kind == JobKind.PDF) {
            withContext(Dispatchers.IO) {
                runCatching {
                    PdfDocumentSource(context, android.net.Uri.parse(d.sourceUri)).use { it.pageCount }
                }.getOrNull()
            }
        } else null
    }

    LaunchedEffect(draft) {
        if (pageIndex >= (draft?.pageCount ?: 1)) pageIndex = 0
    }

    LaunchedEffect(draft, pageIndex) {
        val d = draft ?: return@LaunchedEffect
        rendering = true
        renderError = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                renderer.renderPage(d.kind, d.sourceUri, d.pageSelection, d.settings, pageIndex)
            }
        }
        val rendered = result.getOrNull()
        bitmap = rendered
        if (rendered == null) {
            renderError = result.exceptionOrNull()?.message ?: "Pratinjau halaman gagal dirender."
        }
        rendering = false
    }

    fun updateSettings(transform: (PrintSettings) -> PrintSettings) {
        container.printDraft.update { it?.copy(settings = transform(it.settings)) }
    }

    fun applyRange() {
        val total = totalPdfPages ?: return
        val parsed = runCatching { PageSelection.parse(rangeText, total) }.getOrNull()
        if (parsed == null || parsed.isEmpty()) {
            rangeError = "Rentang tidak valid. Contoh: all, 1-3, 1,4"
            return
        }
        rangeError = null
        container.printDraft.update {
            it?.copy(pageSelection = rangeText.trim(), pageCount = parsed.size)
        }
        pageIndex = 0
    }

    val d = draft
    if (d == null) {
        AppScaffold(title = "Pratinjau Cetak", onBack = onBack) {
            ScreenScroll {
                EmptyState(
                    icon = Icons.Outlined.Print,
                    title = "Tidak ada draf cetak",
                    message = "Pilih berkas atau foto terlebih dahulu.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            }
        }
        return
    }

    val warnings = d.settings.warnings()
    val totalSheets = d.pageCount * d.settings.copies
    val aspect = if (d.settings.isLandscape) 297f / 210f else 210f / 297f

    AppScaffold(
        title = "Print Preview",
        subtitle = d.title,
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard(padding = 12) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(Color.White, RoundedCornerShape(4.dp))
                        .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bitmap
                    when {
                        rendering -> LoadingRow("Merender halaman…")
                        bmp != null -> Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Pratinjau halaman ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().padding(4.dp)
                        )
                        else -> Text(
                            renderError ?: "Pratinjau tidak tersedia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (d.pageCount > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Halaman sebelumnya")
                        }
                        Text(
                            "Halaman ${pageIndex + 1} / ${d.pageCount}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(
                            onClick = { if (pageIndex < d.pageCount - 1) pageIndex++ },
                            enabled = pageIndex < d.pageCount - 1
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Halaman berikutnya")
                        }
                    }
                    LazyRow(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((0 until d.pageCount).toList()) { index ->
                            val selected = index == pageIndex
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (renderError != null) {
                InfoBanner(text = renderError!!, title = "Pratinjau gagal", tone = Tone.ERROR)
            }

            SectionTitle("Page Setup")
            GlassCard {
                if (d.kind == JobKind.PDF && totalPdfPages != null) {
                    LabeledTextField(
                        label = "Page Range",
                        value = rangeText,
                        onValueChange = { rangeText = it; rangeError = null },
                        supporting = rangeError ?: "Total $totalPdfPages halaman. Contoh: all, 1-3, 1,4"
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("Terapkan rentang halaman", enabled = rangeError == null) {
                        applyRange()
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LabeledDropdown(
                    label = "Paper Size",
                    options = PaperSize.entries,
                    selected = d.settings.paper,
                    display = { it.displayName },
                    onSelect = { paper -> updateSettings { it.copy(paper = paper) } }
                )
                Spacer(Modifier.height(8.dp))
                Stepper(
                    label = "Copies",
                    value = d.settings.copies,
                    range = 1..99,
                    onValueChange = { copies -> updateSettings { it.copy(copies = copies) } }
                )
                ChoiceChips(
                    label = "Scale",
                    options = ScalingMode.entries.map { it.ordinal },
                    selected = d.settings.scaling.ordinal,
                    display = { ScalingMode.entries[it].label() },
                    onSelect = { index -> updateSettings { it.copy(scaling = ScalingMode.entries[index]) } }
                )
                ChoiceChips(
                    label = "Orientation",
                    options = listOf(0, 1),
                    selected = if (d.settings.orientation == Orientation.PORTRAIT) 0 else 1,
                    display = { if (it == 0) "Potret" else "Lanskap" },
                    onSelect = { index ->
                        updateSettings {
                            it.copy(
                                orientation = if (index == 0) Orientation.PORTRAIT else Orientation.LANDSCAPE
                            )
                        }
                    }
                )
                SliderRow(
                    label = "Margin",
                    value = d.settings.marginMm,
                    range = 0f..20f,
                    steps = 19,
                    valueText = "${d.settings.marginMm.roundToInt()} mm",
                    onValueChange = { value -> updateSettings { it.copy(marginMm = (value * 2).roundToInt() / 2f) } }
                )
            }

            GlassCard(padding = 12) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        StatLine("Kertas", d.settings.paper.displayName)
                        StatLine("Warna", d.settings.colorMode.label())
                    }
                    Column(Modifier.weight(1f)) {
                        StatLine("Total lembar", totalSheets.toString())
                        StatLine("Resolusi", "360 DPI")
                    }
                }
            }

            if (warnings.isNotEmpty()) {
                InfoBanner(
                    text = warnings.joinToString("\n"),
                    title = "Perhatian",
                    tone = Tone.WARNING
                )
            }

            InfoBanner(
                text = "Printer tidak mengirim konfirmasi selesai melalui USB. Status akhir ditandai " +
                    "\"terkirim (belum terkonfirmasi)\" setelah seluruh data terkirim.",
                tone = Tone.INFO
            )

            if (!connected) {
                InfoBanner(
                    title = "Printer belum terhubung",
                    text = "Hubungkan printer USB sebelum mencetak. Pekerjaan tidak akan dikirim tanpa koneksi.",
                    tone = Tone.ERROR
                )
                SecondaryButton("Buka manajer USB", icon = Icons.Outlined.Usb) { onNavigate("usb") }
            }

            if (submitError != null) {
                InfoBanner(text = submitError!!, title = "Gagal membuat pekerjaan", tone = Tone.ERROR)
            }

            PrimaryButton(
                if (submitting) "Menyiapkan…" else "CETAK (PRINT)",
                icon = Icons.Outlined.Print,
                loading = submitting,
                enabled = connected && bitmap != null && !rendering
            ) {
                submitting = true
                submitError = null
                scope.launch {
                    try {
                        container.printRepository.enqueue(
                            title = d.title,
                            kind = d.kind,
                            sourceUri = d.sourceUri,
                            settings = d.settings,
                            pages = d.pageCount,
                            pageSelection = d.pageSelection
                        )
                        container.printDraft.clear()
                        container.printJobManager.requestProcessing()
                        onNavigate("queue")
                    } catch (t: Throwable) {
                        submitError = t.message ?: "Tidak dapat membuat pekerjaan cetak"
                        submitting = false
                    }
                }
            }
            SecondaryButton("Pengaturan lanjutan", icon = Icons.Outlined.Tune) { onNavigate("printsettings") }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
