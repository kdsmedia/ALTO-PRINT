package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Tune
import coil.compose.AsyncImage
import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PrintQuality
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.di.PrintDraft
import com.altomedia.altoprint.pdf.PageSelection
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.print.SourcePageRenderer
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.CompactAction3D
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.ui.print.PrintSettingsPanel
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
    var previewIndex by remember { mutableStateOf(0) }
    var replaceMode by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { takePersistableRead(context, it) }
        if (uris.isNotEmpty()) {
            if (replaceMode) {
                val updated = selected.toMutableList()
                if (updated.isEmpty()) {
                    updated.addAll(uris)
                } else {
                    updated[previewIndex.coerceIn(updated.indices)] = uris.first()
                }
                selected = updated.distinct()
                previewIndex = previewIndex.coerceIn(0, (selected.size - 1).coerceAtLeast(0))
            } else {
                val firstNew = uris.first()
                selected = (selected + uris).distinct()
                previewIndex = selected.indexOf(firstNew).coerceAtLeast(0)
            }
        }
        replaceMode = false
    }

    LaunchedEffect(selected.size) {
        previewIndex = when {
            selected.isEmpty() -> 0
            previewIndex > selected.lastIndex -> selected.lastIndex
            else -> previewIndex
        }
    }

    fun removeAt(index: Int) {
        if (index !in selected.indices) return
        val updated = selected.toMutableList().apply { removeAt(index) }
        selected = updated
        previewIndex = when {
            updated.isEmpty() -> 0
            index < previewIndex -> previewIndex - 1
            previewIndex > updated.lastIndex -> updated.lastIndex
            else -> previewIndex
        }
    }

    fun printNow() {
        if (selected.isEmpty()) return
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

    val blocking = settings.blockingErrors()
    val canPrint = selected.isNotEmpty() && blocking.isEmpty()

    AppScaffold(
        title = "Photo Print",
        subtitle = "Pratinjau besar, atur cepat, cetak rapi",
        onBack = onBack,
        actions = {
            StatusPill(
                "${selected.size} foto",
                if (selected.isEmpty()) Tone.NEUTRAL else Tone.INFO
            )
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
                    .padding(top = 2.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhotoStudioCard(
                    selected = selected,
                    previewIndex = previewIndex,
                    scaling = settings.scaling,
                    onSelectPreview = { previewIndex = it },
                    onAdd = {
                        replaceMode = false
                        launcher.launch(arrayOf("image/*"))
                    },
                    onReplace = {
                        replaceMode = true
                        launcher.launch(arrayOf("image/*"))
                    },
                    onRemove = ::removeAt
                )
                PhotoQuickSettingsCard(settings = settings, onChange = { settings = it })
                if (blocking.isNotEmpty()) {
                    InfoBanner(
                        text = blocking.joinToString("\n"),
                        title = "Pengaturan belum valid",
                        tone = Tone.ERROR
                    )
                }
                if (advanced) {
                    GlassCard {
                        SectionTitle("Pengaturan lanjutan")
                        Spacer(Modifier.height(8.dp))
                        PrintSettingsPanel(settings = settings, onChange = { settings = it })
                    }
                }
            }
            PhotoBottomBar(
                enabled = canPrint,
                advanced = advanced,
                onPrint = { printNow() },
                onToggleAdvanced = { advanced = !advanced }
            )
        }
    }
}

@Composable
private fun PhotoStudioCard(
    selected: List<Uri>,
    previewIndex: Int,
    scaling: ScalingMode,
    onSelectPreview: (Int) -> Unit,
    onAdd: () -> Unit,
    onReplace: () -> Unit,
    onRemove: (Int) -> Unit
) {
    val current = selected.getOrNull(previewIndex)
    GlassCard(padding = 10) {
        val shape = RoundedCornerShape(18.dp)
        Surface(
            modifier = Modifier.fillMaxWidth().height(380.dp),
            shape = shape,
            color = Color(0xFF0B1220),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            shadowElevation = 12.dp
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0B1220), Color(0xFF14213D))
                        )
                    )
            ) {
                if (current != null) {
                    AsyncImage(
                        model = current,
                        contentDescription = "Pratinjau foto",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                )
                            )
                    )
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill("${previewIndex + 1} / ${selected.size}", Tone.INFO)
                        StatusPill(scaling.label(), Tone.NEUTRAL)
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text(
                            "Foto ${previewIndex + 1} dari ${selected.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Ketuk thumbnail untuk berganti pratinjau",
                            color = Color.White.copy(alpha = 0.64f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        IconTile(Icons.Outlined.PhotoLibrary, AccentCyan, size = 72, solid = true)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Canvas Foto",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Pilih satu atau beberapa foto. JPEG dan PNG didukung.",
                            color = Color.White.copy(alpha = 0.64f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            onClick = onAdd,
                            shape = RoundedCornerShape(12.dp),
                            color = AccentCyan,
                            contentColor = Color(0xFF07142E),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "Pilih Foto",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selected.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(selected, key = { _, uri -> uri.toString() }) { index, uri ->
                    Box(Modifier.size(62.dp)) {
                        val selectedBorder = MaterialTheme.colorScheme.primary
                        Surface(
                            onClick = { onSelectPreview(index) },
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                if (index == previewIndex) 2.dp else 1.dp,
                                if (index == previewIndex) selectedBorder else MaterialTheme.colorScheme.outline
                            ),
                            shadowElevation = if (index == previewIndex) 5.dp else 1.dp
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Foto ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (index == previewIndex) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(selectedBorder.copy(alpha = 0.12f))
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { onRemove(index) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(20.dp),
                            shape = CircleShape,
                            color = Color(0xFF0B1220).copy(alpha = 0.82f),
                            contentColor = Color.White,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Hapus foto",
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onAdd,
                        modifier = Modifier.size(62.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Tambah foto",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioAction("Ganti", Icons.Outlined.SwapHoriz, Modifier.weight(1f), onClick = onReplace)
                StudioAction("Tambah", Icons.Outlined.Add, Modifier.weight(1f), onClick = onAdd)
                StudioAction(
                    "Hapus",
                    Icons.Outlined.DeleteOutline,
                    Modifier.weight(1f),
                    danger = true,
                    onClick = { onRemove(previewIndex) }
                )
            }
        }
    }
}

@Composable
private fun StudioAction(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = shape,
        color = if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (danger) MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.size(4.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhotoQuickSettingsCard(settings: PrintSettings, onChange: (PrintSettings) -> Unit) {
    GlassCard(padding = 12) {
        SectionTitle("Pengaturan cetak", trailing = "Layout 1x1")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickSettingTile("Crop", Icons.Outlined.CropFree, Modifier.weight(1f)) {
                CropValue(settings.scaling) { onChange(settings.copy(scaling = it)) }
            }
            QuickSettingTile("Orientasi", Icons.AutoMirrored.Outlined.RotateRight, Modifier.weight(1f)) {
                OrientationToggle(settings.orientation) { onChange(settings.copy(orientation = it)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickSettingTile(
                "Salinan",
                Icons.Outlined.ContentCopy,
                Modifier.weight(1f),
                value = "${settings.copies}x"
            ) {
                CompactStepper(settings.copies, 1..99) {
                    onChange(settings.copy(copies = it))
                }
            }
            QuickSettingTile(
                "Margin",
                Icons.Outlined.Straighten,
                Modifier.weight(1f),
                value = "${settings.marginMm.roundToInt()} mm"
            ) {
                Slider(
                    value = settings.marginMm,
                    onValueChange = {
                        onChange(settings.copy(marginMm = (it * 2).roundToInt() / 2f))
                    },
                    valueRange = 0f..20f,
                    steps = 19,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QuickSettingTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    value: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (value != null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun CropValue(scaling: ScalingMode, onChange: (ScalingMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .clickable { expanded = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                scaling.label(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ScalingMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label()) },
                    onClick = {
                        onChange(mode)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun OrientationToggle(orientation: Orientation, onChange: (Orientation) -> Unit) {
    Row(Modifier.fillMaxWidth().height(32.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OrientationSegment(
            "Portrait",
            orientation == Orientation.PORTRAIT,
            Modifier.weight(1f)
        ) { onChange(Orientation.PORTRAIT) }
        OrientationSegment(
            "Landscape",
            orientation == Orientation.LANDSCAPE,
            Modifier.weight(1f)
        ) { onChange(Orientation.LANDSCAPE) }
    }
}

@Composable
private fun OrientationSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = if (selected) 3.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactStepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", enabled = value > range.first) { onChange(value - 1) }
        Text(
            value.toString(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        StepButton("+", enabled = value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(30.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun PhotoBottomBar(
    enabled: Boolean,
    advanced: Boolean,
    onPrint: () -> Unit,
    onToggleAdvanced: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp, bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrimaryButton(
                "Cetak Sekarang",
                modifier = Modifier.weight(1.55f),
                icon = Icons.Outlined.Print,
                enabled = enabled
            ) { onPrint() }
            SecondaryButton(
                if (advanced) "Tutup" else "Lanjutan",
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Tune
            ) { onToggleAdvanced() }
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
    var advanced by remember { mutableStateOf(false) }
    var pdfPreview by remember { mutableStateOf<Bitmap?>(null) }
    var pdfPreviewPage by remember { mutableStateOf<Int?>(null) }

    val renderer = remember { SourcePageRenderer(context, container.imageEngine) }
    val mime = uri?.let { mimeOf(context, it) } ?: ""
    val isPdf = mime == "application/pdf"
    val kind = if (isPdf) JobKind.PDF else JobKind.DOCUMENT
    val typeLabel = when {
        isPdf -> "PDF"
        mime.startsWith("image/") -> "Gambar"
        mime == "text/plain" -> "Teks"
        else -> "Dokumen"
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            takePersistableRead(context, picked)
            uri = picked
            selection = "all"
            error = null
        }
    }
    val launchPicker: () -> Unit = {
        launcher.launch(
            if (pdfOnly) arrayOf("application/pdf")
            else arrayOf("application/pdf", "text/plain", "image/*")
        )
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

    LaunchedEffect(uri, selection, isPdf) {
        val picked = uri
        if (picked == null || !isPdf) {
            pdfPreview = null
            pdfPreviewPage = null
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.IO) {
            runCatching {
                PdfDocumentSource(context, picked).use { source ->
                    val page = runCatching {
                        PageSelection.parse(selection, source.pageCount).firstOrNull() ?: 0
                    }.getOrDefault(0)
                    (page + 1) to source.renderPage(page, 240, 320)
                }
            }.getOrNull()
        }
        pdfPreviewPage = result?.first
        pdfPreview = result?.second
    }

    val blocking = settings.blockingErrors()
    val canPreview = uri != null && (pageCount ?: 0) > 0 && error == null && blocking.isEmpty()
    val startPreview: () -> Unit = {
        val picked = uri
        val pages = pageCount
        if (picked != null && pages != null) {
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

    AppScaffold(
        title = if (pdfOnly) "Cetak PDF" else "Cetak Dokumen",
        subtitle = if (pdfOnly) "Pilih halaman, lalu cetak" else "PDF, teks, atau gambar",
        onBack = onBack,
        actions = {
            if (uri != null) {
                StatusPill(
                    when {
                        computing -> "Memeriksa"
                        canPreview -> "Siap"
                        else -> "Periksa"
                    },
                    when {
                        computing -> Tone.INFO
                        canPreview -> Tone.SUCCESS
                        else -> Tone.WARNING
                    }
                )
            }
        }
    ) {
        Box(Modifier.weight(1f)) {
            ScreenScroll {
                GlassCard(padding = 12) {
                    if (uri == null) {
                        EmptyState(
                            icon = if (pdfOnly) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                            title = "Belum ada berkas",
                            message = if (pdfOnly) "Pilih PDF, lalu atur halaman yang akan dicetak."
                            else "Pilih PDF, berkas teks, atau gambar dari penyimpanan.",
                            actionLabel = "Pilih berkas",
                            onAction = { launchPicker() }
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(
                                6.dp,
                                Alignment.CenterHorizontally
                            )
                        ) {
                            StatusPill("PDF", Tone.NEUTRAL)
                            if (!pdfOnly) {
                                StatusPill("TXT", Tone.NEUTRAL)
                                StatusPill("Gambar", Tone.NEUTRAL)
                            }
                        }
                    } else if (pdfOnly && isPdf) {
                        PdfFileHeroContent(
                            name = displayName(context, uri!!),
                            totalPages = pdfTotal,
                            selectedPages = pageCount,
                            computing = computing,
                            preview = pdfPreview,
                            previewPage = pdfPreviewPage,
                            onChange = { launchPicker() },
                            onClear = {
                                uri = null
                                selection = "all"
                                pageCount = null
                                pdfTotal = null
                                error = null
                                advanced = false
                            }
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(
                                if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                                if (isPdf) AccentCyan else MaterialTheme.colorScheme.primary,
                                size = 42
                            )
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    displayName(context, uri!!),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(typeLabel, Tone.NEUTRAL)
                                    Text(
                                        when {
                                            computing -> "Menghitung halaman…"
                                            pageCount != null -> "$pageCount halaman"
                                            else -> "Belum siap"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryButton(
                                if (pdfOnly) "Ganti PDF" else "Ganti berkas",
                                modifier = Modifier.weight(1f),
                                icon = Icons.Outlined.UploadFile,
                                onClick = { launchPicker() }
                            )
                            IconAction3D(
                                Icons.Outlined.Close,
                                contentDescription = "Kosongkan pilihan berkas",
                                onClick = {
                                    uri = null
                                    selection = "all"
                                    pageCount = null
                                    pdfTotal = null
                                    error = null
                                    advanced = false
                                },
                                size = 42.dp
                            )
                        }
                    }
                }

                if (error != null) {
                    InfoBanner(text = error!!, title = "Berkas bermasalah", tone = Tone.ERROR)
                }

                if (uri != null && isPdf) {
                    val total = pdfTotal ?: 0
                    GlassCard(padding = 12) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle(
                                "Pemilihan halaman",
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                if (computing) "Menghitung" else "${pageCount ?: 0} dipilih",
                                if (computing) Tone.INFO else Tone.NEUTRAL
                            )
                        }
                        Text(
                            "Total ${pdfTotal ?: "-"} halaman · pilih cepat atau tulis rentang sendiri.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PageRangeChip(
                                "Semua",
                                selected = selection.equals("all", ignoreCase = true),
                                enabled = total > 0
                            ) { selection = "all" }
                            if (total >= 3) {
                                PageRangeChip("1-3", selection == "1-3", enabled = true) {
                                    selection = "1-3"
                                }
                            }
                            if (total >= 5) {
                                PageRangeChip("1-5", selection == "1-5", enabled = true) {
                                    selection = "1-5"
                                }
                            }
                            if (total > 1) {
                                val odd = (1..total step 2).joinToString(",")
                                PageRangeChip("Ganjil", selection == odd, enabled = true) {
                                    selection = odd
                                }
                                val even = (2..total step 2).joinToString(",")
                                PageRangeChip("Genap", selection == even, enabled = true) {
                                    selection = even
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LabeledTextField(
                            label = "Halaman yang dicetak",
                            value = selection,
                            onValueChange = { selection = it },
                            supporting = "Total ${pdfTotal ?: "-"} halaman. Contoh: all, 1-3, 1,4,6",
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Text
                        )
                    }
                }

                if (uri != null && !isPdf && mime == "text/plain") {
                    InfoBanner(
                        text = "Teks akan dicetak dengan font monospace. Jumlah halaman dihitung dari ukuran kertas dan margin.",
                        tone = Tone.INFO
                    )
                }

                GlassCard(padding = 12) {
                    SectionTitle("Pengaturan cepat")
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DocumentSettingTile(
                            label = "Kertas",
                            value = settings.paper.shortLabel(),
                            icon = Icons.Outlined.Description,
                            modifier = Modifier.weight(1f).height(80.dp),
                            trailing = Icons.Outlined.SwapHoriz,
                            onClick = {
                                settings = settings.copy(paper = settings.paper.nextQuickPaper())
                            }
                        )
                        DocumentSettingTile(
                            label = "Salinan",
                            value = settings.copies.toString(),
                            icon = Icons.Outlined.ContentCopy,
                            modifier = Modifier.weight(1f).height(80.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconAction3D(
                                    Icons.Outlined.Remove,
                                    contentDescription = "Kurangi salinan",
                                    onClick = {
                                        settings = settings.copy(
                                            copies = (settings.copies - 1).coerceAtLeast(1)
                                        )
                                    },
                                    size = 27.dp,
                                    iconSize = 13.dp,
                                    enabled = settings.copies > 1
                                )
                                Text(
                                    settings.copies.toString(),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                IconAction3D(
                                    Icons.Outlined.Add,
                                    contentDescription = "Tambah salinan",
                                    onClick = {
                                        settings = settings.copy(
                                            copies = (settings.copies + 1).coerceAtMost(99)
                                        )
                                    },
                                    size = 27.dp,
                                    iconSize = 13.dp,
                                    enabled = settings.copies < 99
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DocumentSettingTile(
                            label = "Warna",
                            value = settings.colorMode.label(),
                            icon = Icons.Outlined.Palette,
                            modifier = Modifier.weight(1f).height(80.dp),
                            trailing = Icons.Outlined.SwapHoriz,
                            onClick = {
                                settings = settings.copy(
                                    colorMode = settings.colorMode.nextQuick()
                                )
                            }
                        )
                        DocumentSettingTile(
                            label = "Kualitas",
                            value = settings.quality.label(),
                            icon = Icons.Outlined.Tune,
                            modifier = Modifier.weight(1f).height(80.dp),
                            trailing = Icons.Outlined.SwapHoriz,
                            onClick = {
                                settings = settings.copy(
                                    quality = settings.quality.nextQuick()
                                )
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(
                        if (advanced) "Tutup pengaturan" else "Atur lengkap",
                        icon = Icons.Outlined.Tune
                    ) {
                        advanced = !advanced
                    }
                    if (advanced) {
                        Spacer(Modifier.height(10.dp))
                        PrintSettingsPanel(settings = settings, onChange = { settings = it })
                    }
                }

                if (blocking.isNotEmpty()) {
                    InfoBanner(
                        text = blocking.joinToString("\n"),
                        title = "Pengaturan belum valid",
                        tone = Tone.ERROR
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        if (uri != null) {
            DocumentPrintBottomBar(
                canPrint = canPreview,
                computing = computing,
                pageCount = pageCount,
                totalPages = if (pdfOnly) pdfTotal else null,
                copies = settings.copies,
                actionLabel = if (pdfOnly) "Pratinjau PDF" else "Pratinjau & Cetak",
                onPrint = startPreview
            )
        }
    }
}

@Composable
private fun PageRangeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
        ),
        shadowElevation = if (selected) 3.dp else 0.dp
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DocumentSettingTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: ImageVector? = null,
    content: (@Composable () -> Unit)? = null
) {
    GlassCard(modifier = modifier, onClick = onClick, padding = 10) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon, MaterialTheme.colorScheme.primary, size = 26)
                Spacer(Modifier.size(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (trailing != null) {
                    Icon(
                        trailing,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            if (content != null) {
                content()
            } else {
                Text(
                    value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PdfFileHeroContent(
    name: String,
    totalPages: Int?,
    selectedPages: Int?,
    computing: Boolean,
    preview: Bitmap?,
    previewPage: Int?,
    onChange: () -> Unit,
    onClear: () -> Unit
) {
    val previewShape = RoundedCornerShape(12.dp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(86.dp, 112.dp)
                .clip(previewShape)
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outline, previewShape),
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    preview.asImageBitmap(),
                    contentDescription = "Pratinjau halaman PDF",
                    modifier = Modifier.fillMaxSize().padding(3.dp),
                    contentScale = ContentScale.Fit
                )
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        "Hal. ${previewPage ?: 1}",
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Icon(
                    Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill("PDF", Tone.NEUTRAL)
                Text(
                    when {
                        computing -> "Menghitung halaman…"
                        totalPages != null -> "$totalPages halaman · ${selectedPages ?: 0} dipilih"
                        else -> "Belum siap"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactAction3D(
                    "Ganti PDF",
                    Icons.Outlined.UploadFile,
                    onClick = onChange,
                    modifier = Modifier.weight(1f)
                )
                IconAction3D(
                    Icons.Outlined.Close,
                    contentDescription = "Kosongkan pilihan PDF",
                    onClick = onClear,
                    size = 34.dp,
                    iconSize = 16.dp
                )
            }
        }
    }
}

@Composable
private fun DocumentPrintBottomBar(
    canPrint: Boolean,
    computing: Boolean,
    pageCount: Int?,
    totalPages: Int? = null,
    copies: Int,
    actionLabel: String,
    onPrint: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp, bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        computing -> "Menyiapkan berkas"
                        canPrint -> "Siap dicetak"
                        else -> "Lengkapi berkas"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canPrint) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    if (pageCount != null) {
                        if (totalPages != null) "$pageCount dari $totalPages halaman · $copies salinan"
                        else "$pageCount halaman · $copies salinan"
                    } else "Pilih berkas terlebih dahulu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PrimaryButton(
                if (computing) "Menyiapkan…" else actionLabel,
                modifier = Modifier.weight(1.2f),
                icon = Icons.Outlined.Print,
                enabled = canPrint && !computing,
                loading = computing,
                onClick = onPrint
            )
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

private fun PaperSize.nextQuickPaper(): PaperSize {
    val quick = listOf(PaperSize.A4, PaperSize.A5, PaperSize.LETTER)
    val next = quick.indexOf(this).let { if (it >= 0) (it + 1) % quick.size else 0 }
    return quick[next]
}

private fun ColorMode.nextQuick(): ColorMode = when (this) {
    ColorMode.COLOR -> ColorMode.GRAYSCALE
    ColorMode.GRAYSCALE -> ColorMode.BLACK_WHITE
    ColorMode.BLACK_WHITE -> ColorMode.COLOR
}

private fun PrintQuality.nextQuick(): PrintQuality = when (this) {
    PrintQuality.DRAFT -> PrintQuality.STANDARD
    PrintQuality.STANDARD -> PrintQuality.HIGH
    PrintQuality.HIGH -> PrintQuality.DRAFT
}
