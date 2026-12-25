package com.altomedia.altoprint.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PaperSize
import com.altomedia.altoprint.files.AppFileStore
import com.altomedia.altoprint.pdf.PdfDocumentSource
import com.altomedia.altoprint.pdf.PdfPageSpec
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.print.takePersistableRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private data class BuilderPage(
    val uri: Uri?,
    val rotation: Int = 0,
    val blank: Boolean = false
)

@Composable
fun PdfBuilderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val pages = remember { mutableStateListOf<BuilderPage>() }
    var paper by remember { mutableStateOf(PaperSize.A4) }
    var orientation by remember { mutableStateOf(Orientation.PORTRAIT) }
    var marginMm by remember { mutableStateOf(8f) }
    var dpi by remember { mutableStateOf(200) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var selectedPage by remember { mutableStateOf(0) }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { takePersistableRead(context, it) }
        pages.addAll(uris.map { BuilderPage(it) })
        message = null
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        if (target != null) {
            scope.launch {
                busy = true
                message = null
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(target)?.use { out ->
                            container.pdfBuilder.build(
                                pages = pages.map { PdfPageSpec(it.uri?.toString(), it.rotation, it.blank) },
                                output = out,
                                paper = paper,
                                orientation = orientation,
                                marginMm = marginMm,
                                targetDpi = dpi
                            )
                        } ?: throw IllegalStateException("Output tidak tersedia")
                    }
                }
                busy = false
                message = result.fold(
                    onSuccess = { "PDF tersimpan ($it halaman)." },
                    onFailure = { "Gagal membuat PDF: ${it.message}" }
                )
            }
        }
    }

    fun buildToFile(): File? = runCatching {
        container.fileStore.write(AppFileStore.EXPORTS, "altoprint_${System.currentTimeMillis()}.pdf") { out ->
            kotlinx.coroutines.runBlocking {
                container.pdfBuilder.build(
                    pages = pages.map { PdfPageSpec(it.uri?.toString(), it.rotation, it.blank) },
                    output = out,
                    paper = paper,
                    orientation = orientation,
                    marginMm = marginMm,
                    targetDpi = dpi
                )
            }
        }
    }.getOrNull()

    AppScaffold(title = "Buat Dokumen PDF", subtitle = "Susun PDF dari gambar", onBack = onBack) {
        ScreenScroll {
            InfoBanner(
                text = "Setiap gambar menjadi satu halaman. Urutan dapat diubah sebelum disimpan. " +
                    "PDF dibuat di perangkat; tidak ada unggahan.",
                tone = Tone.INFO
            )

            if (pages.isEmpty()) {
                GlassCard {
                    EmptyState(
                        icon = Icons.Outlined.PictureAsPdf,
                        title = "Belum ada halaman",
                        message = "Tambahkan satu atau beberapa gambar sebagai halaman PDF.",
                        actionLabel = "Pilih gambar",
                        onAction = { pickLauncher.launch(arrayOf("image/*")) }
                    )
                }
            } else {
                SectionTitle("Halaman", "${pages.size}")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(pages) { index, page ->
                        val selected = selectedPage == index
                        Box(
                            Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0B1A2A))
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedPage = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (page.blank || page.uri == null) {
                                Icon(Icons.Outlined.NoteAdd, contentDescription = "Halaman kosong")
                            } else {
                                AsyncImage(
                                    model = page.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    item {
                        Box(
                            Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .clickable { pickLauncher.launch(arrayOf("image/*")) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Tambah halaman")
                        }
                    }
                }

                val index = selectedPage.coerceIn(0, pages.lastIndex)
                val page = pages[index]
                GlassCard(padding = 10) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0B1A2A)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (page.blank || page.uri == null) {
                                Icon(Icons.Outlined.NoteAdd, contentDescription = null)
                            } else {
                                AsyncImage(
                                    model = page.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text("Halaman ${index + 1}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (page.blank) "Halaman kosong"
                                else page.uri?.let { com.altomedia.altoprint.ui.print.displayName(context, it) } ?: "-",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { pages[index] = page.copy(rotation = (page.rotation + 90) % 360) },
                            enabled = !page.blank
                        ) {
                            Icon(Icons.Outlined.RotateRight, contentDescription = "Putar")
                        }
                        IconButton(
                            onClick = { pages.removeAt(index); selectedPage = 0 },
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            enabled = index > 0,
                            onClick = {
                                val previous = pages[index - 1]
                                pages[index - 1] = page
                                pages[index] = previous
                                selectedPage = index - 1
                            }
                        ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = null); Text("Naik") }
                        TextButton(
                            enabled = index < pages.lastIndex,
                            onClick = {
                                val next = pages[index + 1]
                                pages[index + 1] = page
                                pages[index] = next
                                selectedPage = index + 1
                            }
                        ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = null); Text("Turun") }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    "Tambah gambar",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Add
                ) { pickLauncher.launch(arrayOf("image/*")) }
                SecondaryButton(
                    "Halaman kosong",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.NoteAdd
                ) { pages.add(BuilderPage(uri = null, blank = true)) }
            }

            SectionTitle("Page Setup")
            GlassCard {
                LabeledDropdown(
                    label = "Format halaman",
                    options = PaperSize.entries.filter { !it.isCustom },
                    selected = paper,
                    display = { it.displayName },
                    onSelect = { paper = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = orientation == Orientation.PORTRAIT,
                        onClick = { orientation = Orientation.PORTRAIT },
                        label = { Text("Potret") }
                    )
                    FilterChip(
                        selected = orientation == Orientation.LANDSCAPE,
                        onClick = { orientation = Orientation.LANDSCAPE },
                        label = { Text("Lanskap") }
                    )
                }
                SliderRow(
                    label = "Margin",
                    value = marginMm,
                    range = 0f..30f,
                    steps = 29,
                    valueText = "${marginMm.roundToInt()} mm",
                    onValueChange = { marginMm = it }
                )
                LabeledDropdown(
                    label = "Kualitas / resolusi",
                    options = listOf(150, 200, 300),
                    selected = dpi,
                    display = { "$it DPI" },
                    onSelect = { dpi = it }
                )
            }

            if (message != null) {
                InfoBanner(
                    text = message!!,
                    tone = if (message!!.startsWith("Gagal")) Tone.ERROR else Tone.SUCCESS
                )
            }

            if (preview != null) {
                SectionTitle("Pratinjau halaman 1")
                GlassCard(padding = 10) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(210f / 297f)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = preview!!.asImageBitmap(),
                            contentDescription = "Pratinjau PDF",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().padding(6.dp)
                        )
                    }
                }
            }

            SecondaryButton(
                "Pratinjau",
                icon = Icons.Outlined.PictureAsPdf,
                enabled = pages.isNotEmpty() && !busy
            ) {
                scope.launch {
                    busy = true
                    val file = withContext(Dispatchers.IO) { buildToFile() }
                    if (file != null) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val bmp = withContext(Dispatchers.IO) {
                            runCatching {
                                PdfDocumentSource(context, uri).use { it.renderPage(0, 700, 990) }
                            }.getOrNull()
                        }
                        preview = bmp
                        message = if (bmp == null) "Pratinjau gagal dirender." else "Pratinjau dibuat."
                    } else {
                        message = "Gagal membuat pratinjau."
                    }
                    busy = false
                }
            }

            PrimaryButton(
                "Ekspor PDF",
                icon = Icons.Outlined.Save,
                enabled = pages.isNotEmpty() && !busy,
                loading = busy
            ) {
                saveLauncher.launch("altoprint_${System.currentTimeMillis()}.pdf")
            }
            SecondaryButton(
                "Simpan ke folder aplikasi",
                icon = Icons.Outlined.UploadFile,
                enabled = pages.isNotEmpty() && !busy
            ) {
                scope.launch {
                    busy = true
                    val file = withContext(Dispatchers.IO) { buildToFile() }
                    message = if (file != null) "Tersimpan: ${file.name}" else "Gagal menyimpan PDF."
                    busy = false
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
