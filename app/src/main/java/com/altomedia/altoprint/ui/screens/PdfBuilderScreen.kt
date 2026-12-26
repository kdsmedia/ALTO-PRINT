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
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.SelectRow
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

    AppScaffold(title = "Buat Dokumen PDF", onBack = onBack) {
        ScreenScroll {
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pages.chunked(3).forEachIndexed { rowIndex, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEachIndexed { colIndex, page ->
                                val index = rowIndex * 3 + colIndex
                                val selected = selectedPage == index
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(0.72f)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFFF7F6F1))
                                        .border(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else Color(0xFF33363D),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable { selectedPage = index }
                                ) {
                                    if (page.blank || page.uri == null) {
                                        Icon(
                                            Icons.Outlined.NoteAdd,
                                            contentDescription = "Halaman kosong",
                                            tint = Color(0xFF8A8A8A),
                                            modifier = Modifier.align(Alignment.Center)
                                        )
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
                                            .align(Alignment.BottomEnd)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            if (rowIndex == pages.chunked(3).lastIndex && row.size < 3) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(0.72f)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp))
                                        .clickable { pickLauncher.launch(arrayOf("image/*")) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Tambah halaman")
                                }
                            }
                        }
                    }
                }

                val index = selectedPage.coerceIn(0, pages.lastIndex)
                val page = pages[index]
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconAction3D(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = "Naik",
                        onClick = {
                            val previous = pages[index - 1]
                            pages[index - 1] = page
                            pages[index] = previous
                            selectedPage = index - 1
                        },
                        size = 42.dp,
                        enabled = index > 0
                    )
                    IconAction3D(
                        Icons.Outlined.ArrowDownward,
                        contentDescription = "Turun",
                        onClick = {
                            val next = pages[index + 1]
                            pages[index + 1] = page
                            pages[index] = next
                            selectedPage = index + 1
                        },
                        size = 42.dp,
                        enabled = index < pages.lastIndex
                    )
                    IconAction3D(
                        Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = "Putar",
                        onClick = { pages[index] = page.copy(rotation = (page.rotation + 90) % 360) },
                        size = 42.dp,
                        enabled = !page.blank
                    )
                    IconAction3D(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus halaman",
                        onClick = { pages.removeAt(index); selectedPage = 0 },
                        size = 42.dp,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            SecondaryButton("Tambah Halaman", icon = Icons.Outlined.Add) {
                pickLauncher.launch(arrayOf("image/*"))
            }

            GlassCard(padding = 14) {
                SelectRow(
                    label = "Page Format",
                    value = paper.displayName,
                    options = PaperSize.entries.filter { !it.isCustom }.map { it.displayName },
                    onSelect = { name ->
                        PaperSize.entries.firstOrNull { it.displayName == name }?.let { paper = it }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Orientation",
                    value = if (orientation == Orientation.PORTRAIT) "Portrait" else "Landscape",
                    options = listOf("Portrait", "Landscape"),
                    onSelect = { orientation = if (it == "Portrait") Orientation.PORTRAIT else Orientation.LANDSCAPE }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 2.dp))
                SelectRow(
                    label = "Quality Compression",
                    value = when (dpi) {
                        150 -> "Compact · 150 DPI"
                        300 -> "High · 300 DPI"
                        else -> "Balanced · 200 DPI"
                    },
                    options = listOf("Compact · 150 DPI", "Balanced · 200 DPI", "High · 300 DPI"),
                    onSelect = { value ->
                        dpi = when {
                            value.startsWith("Compact") -> 150
                            value.startsWith("High") -> 300
                            else -> 200
                        }
                    }
                )
            }

            if (message != null) {
                InfoBanner(
                    text = message!!,
                    tone = if (message!!.startsWith("Gagal")) Tone.ERROR else Tone.SUCCESS
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryButton(
                    "Ekspor PDF",
                    modifier = Modifier.weight(1.2f),
                    icon = Icons.Outlined.PictureAsPdf,
                    enabled = pages.isNotEmpty() && !busy,
                    loading = busy
                ) {
                    saveLauncher.launch("altoprint_${System.currentTimeMillis()}.pdf")
                }
                SecondaryButton(
                    "Simpan",
                    modifier = Modifier.weight(0.8f),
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
            }
        }
    }
}
