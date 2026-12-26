package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.di.PrintDraft
import com.altomedia.altoprint.files.FileSharing
import com.altomedia.altoprint.image.ImageEditState
import com.altomedia.altoprint.image.ImageEditor
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.IconAction3D
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.print.displayName
import com.altomedia.altoprint.ui.print.takePersistableRead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ScanEditorScreen(onBack: () -> Unit, onPreview: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val editor = remember { ImageEditor() }

    var uri by remember { mutableStateOf<Uri?>(null) }
    var original by remember { mutableStateOf<Bitmap?>(null) }
    var edited by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(ImageEditState()) }
    var savedFile by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var dragStart by remember { mutableStateOf<ImageEditState?>(null) }
    val undoStack = remember { mutableStateListOf<ImageEditState>() }
    val redoStack = remember { mutableStateListOf<ImageEditState>() }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            takePersistableRead(context, picked)
            uri = picked
        }
    }

    LaunchedEffect(uri) {
        val picked = uri ?: return@LaunchedEffect
        loading = true
        message = null
        savedFile = null
        original = withContext(Dispatchers.IO) {
            runCatching { container.imageEngine.loadBitmap(picked, 2048) }.getOrNull()
        }
        edit = ImageEditState()
        undoStack.clear()
        redoStack.clear()
        loading = false
    }

    LaunchedEffect(original, edit) {
        val src = original ?: return@LaunchedEffect
        delay(120)
        loading = true
        edited = withContext(Dispatchers.IO) {
            runCatching { editor.render(src, edit) }.getOrNull()
        }
        loading = false
    }

    fun commit(newState: ImageEditState) {
        if (newState != edit) {
            undoStack.add(edit)
            redoStack.clear()
            edit = newState
        }
    }

    fun dragged(newState: ImageEditState) {
        if (dragStart == null) dragStart = edit
        edit = newState
    }

    fun finishDrag() {
        val start = dragStart
        if (start != null && start != edit) {
            undoStack.add(start)
            redoStack.clear()
        }
        dragStart = null
    }

    fun saveCopy(): File? {
        val bmp = edited ?: return null
        return runCatching {
            container.fileStore.saveBitmap(
                bmp, com.altomedia.altoprint.files.AppFileStore.SCANS,
                "scan_${System.currentTimeMillis()}.png",
                Bitmap.CompressFormat.PNG, 100
            )
        }.getOrNull()
    }

    AppScaffold(
        title = "Scan Editor",
        onBack = onBack
    ) {
        ScreenScroll {
            if (uri == null) {
                GlassCard {
                    EmptyState(
                        icon = Icons.Outlined.Edit,
                        title = "Belum ada gambar",
                        message = "Pilih gambar hasil pemindaian atau foto dokumen untuk diedit.",
                        actionLabel = "Pilih gambar",
                        onAction = { launcher.launch(arrayOf("image/*")) }
                    )
                }
            } else {
                GlassCard(padding = 12) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                            .background(Color(0xFF0B1A2A), RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = edited ?: original
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau edit",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().padding(6.dp)
                            )
                        }
                        if (loading) {
                            Text("Memproses…", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                        CropCorners()
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconAction3D(
                        Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = "Putar 90°",
                        onClick = { commit(edit.copy(rotationDegrees = (edit.rotationDegrees + 90) % 360)) },
                        size = 42.dp
                    )
                    IconAction3D(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(edit)
                                edit = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        size = 42.dp,
                        enabled = undoStack.isNotEmpty()
                    )
                    IconAction3D(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(edit)
                                edit = redoStack.removeAt(redoStack.lastIndex)
                            }
                        },
                        size = 42.dp,
                        enabled = redoStack.isNotEmpty()
                    )
                    IconAction3D(
                        Icons.Outlined.RestartAlt,
                        contentDescription = "Reset",
                        onClick = { commit(ImageEditState()) },
                        size = 42.dp
                    )
                }

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Original", "Color", "Gray", "Monochrome").forEach { preset ->
                        val selected = when (preset) {
                            "Original", "Color" -> !edit.grayscale && !edit.threshold
                            "Gray" -> edit.grayscale && !edit.threshold
                            else -> edit.threshold
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                commit(
                                    when (preset) {
                                        "Original", "Color" -> ImageEditState()
                                        "Gray" -> ImageEditState(grayscale = true)
                                        else -> ImageEditState(grayscale = true, threshold = true)
                                    }
                                )
                            },
                            label = { Text(preset) }
                        )
                    }
                }

                GlassCard {
                    SectionTitle("Rotation & Enhance")
                    EditSlider(
                        label = "Brightness",
                        value = edit.brightness.toFloat(),
                        range = -100f..100f,
                        steps = 39,
                        valueText = edit.brightness.toString(),
                        onChange = { dragged(edit.copy(brightness = it.roundToInt())) },
                        onFinished = { finishDrag() }
                    )
                    EditSlider(
                        label = "Contrast",
                        value = edit.contrast.toFloat(),
                        range = -100f..100f,
                        steps = 39,
                        valueText = edit.contrast.toString(),
                        onChange = { dragged(edit.copy(contrast = it.roundToInt())) },
                        onFinished = { finishDrag() }
                    )
                }

                GlassCard {
                    SectionTitle("Potong (crop)")
                    EditSlider(
                        label = "Kiri",
                        value = edit.cropLeft,
                        range = 0f..0.4f,
                        steps = 19,
                        valueText = "${(edit.cropLeft * 100).roundToInt()}%",
                        onChange = { dragged(edit.copy(cropLeft = it)) },
                        onFinished = { finishDrag() }
                    )
                    EditSlider(
                        label = "Atas",
                        value = edit.cropTop,
                        range = 0f..0.4f,
                        steps = 19,
                        valueText = "${(edit.cropTop * 100).roundToInt()}%",
                        onChange = { dragged(edit.copy(cropTop = it)) },
                        onFinished = { finishDrag() }
                    )
                    EditSlider(
                        label = "Kanan",
                        value = edit.cropRight,
                        range = 0f..0.4f,
                        steps = 19,
                        valueText = "${(edit.cropRight * 100).roundToInt()}%",
                        onChange = { dragged(edit.copy(cropRight = it)) },
                        onFinished = { finishDrag() }
                    )
                    EditSlider(
                        label = "Bawah",
                        value = edit.cropBottom,
                        range = 0f..0.4f,
                        steps = 19,
                        valueText = "${(edit.cropBottom * 100).roundToInt()}%",
                        onChange = { dragged(edit.copy(cropBottom = it)) },
                        onFinished = { finishDrag() }
                    )
                }

                if (message != null) {
                    InfoBanner(text = message!!, tone = Tone.SUCCESS)
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryButton(
                        "Simpan Hasil",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Save,
                        enabled = edited != null
                    ) {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) { saveCopy() }
                            if (file != null) {
                                savedFile = file
                                message = "Tersimpan: ${file.name} (${file.parentFile?.name})"
                            } else {
                                message = "Gagal menyimpan gambar."
                            }
                        }
                    }
                    IconAction3D(
                        Icons.Outlined.Share,
                        contentDescription = "Bagikan hasil",
                        onClick = { savedFile?.let { FileSharing.share(context, listOf(it)) } },
                        size = 42.dp,
                        enabled = savedFile != null
                    )
                    IconAction3D(
                        Icons.Outlined.Print,
                        contentDescription = "Cetak Langsung",
                        onClick = {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) { saveCopy() }
                                if (file != null) {
                                    val fileUri = FileProvider.getUriForFile(
                                        context, "${context.packageName}.fileprovider", file
                                    )
                                    container.printDraft.set(
                                        PrintDraft(
                                            title = file.name,
                                            kind = JobKind.PHOTO,
                                            sourceUris = listOf(fileUri.toString()),
                                            pageSelection = null,
                                            pageCount = 1,
                                            settings = PrintSettings(
                                                colorMode = if (edit.grayscale || edit.threshold)
                                                    ColorMode.BLACK_WHITE else ColorMode.COLOR
                                            )
                                        )
                                    )
                                    onPreview()
                                } else {
                                    message = "Gagal menyiapkan berkas cetak."
                                }
                            }
                        },
                        size = 42.dp,
                        enabled = edited != null
                    )
                }
            }
        }
    }
}

@Composable
private fun CropCorners() {
    Canvas(Modifier.fillMaxSize().padding(16.dp)) {
        val len = 22.dp.toPx()
        val stroke = 2.dp.toPx()
        val color = Color(0xFF2F6BEA)
        drawLine(color, Offset(0f, 0f), Offset(len, 0f), stroke)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), stroke)
        drawLine(color, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
        drawLine(color, Offset(size.width, 0f), Offset(size.width, len), stroke)
        drawLine(color, Offset(0f, size.height), Offset(len, size.height), stroke)
        drawLine(color, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
        drawLine(color, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
        drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
    }
}

@Composable
private fun EditSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueText: String,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            onValueChangeFinished = onFinished
        )
    }
}
