package com.altomedia.altoprint.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.print.SourcePageRenderer
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.EmptyState
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LoadingRow
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.util.label
import com.altomedia.altoprint.usb.UsbConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    val renderer = remember { SourcePageRenderer(context, container.imageEngine) }
    val connected = usbState is UsbConnectionState.Connected

    LaunchedEffect(draft) {
        pageIndex = 0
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

    val d = draft
    if (d == null) {
        AppScaffold(title = "Pratinjau", onBack = onBack) {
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

    AppScaffold(
        title = "Pratinjau Cetak",
        subtitle = d.title,
        onBack = onBack
    ) {
        ScreenScroll {
            GlassCard(padding = 12) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(210f / 297f)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bitmap
                    when {
                        rendering -> LoadingRow("Merender halaman…")
                        bmp != null -> Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Pratinjau halaman ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().padding(6.dp)
                        )
                        else -> Text(
                            renderError ?: "Pratinjau tidak tersedia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
                if (d.pageCount > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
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
                            "Halaman ${pageIndex + 1} dari ${d.pageCount}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        IconButton(
                            onClick = { if (pageIndex < d.pageCount - 1) pageIndex++ },
                            enabled = pageIndex < d.pageCount - 1
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Halaman berikutnya")
                        }
                    }
                }
            }

            if (renderError != null) {
                InfoBanner(text = renderError!!, title = "Pratinjau gagal", tone = Tone.ERROR)
            }

            GlassCard {
                SectionTitle("Ringkasan")
                KeyValueRow("Jenis", d.kind.label())
                KeyValueRow("Halaman", d.pageCount.toString())
                d.pageSelection?.let { KeyValueRow("Halaman dipilih", it) }
                KeyValueRow("Salinan", d.settings.copies.toString())
                KeyValueRow("Total lembar", totalSheets.toString())
                KeyValueRow("Kertas", d.settings.paper.displayName)
                KeyValueRow("Orientasi", if (d.settings.isLandscape) "Lanskap" else "Potret")
                KeyValueRow("Warna", d.settings.colorMode.label())
                KeyValueRow("Kualitas", d.settings.quality.label())
                KeyValueRow("Margin", "${d.settings.marginMm} mm")
                KeyValueRow("Skala", d.settings.scaling.label())
                KeyValueRow("Resolusi", "360 DPI")
            }

            if (warnings.isNotEmpty()) {
                InfoBanner(
                    text = warnings.joinToString("\n"),
                    title = "Perhatian",
                    tone = Tone.WARNING
                )
            }

            InfoBanner(
                text = "Printer tidak mengirim konfirmasi selesai melalui USB. Status akhir akan " +
                    "ditandai \"terkirim (belum terkonfirmasi)\" setelah seluruh data terkirim.",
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
                if (submitting) "Menyiapkan…" else "Cetak sekarang",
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
            SecondaryButton("Ubah pengaturan", icon = Icons.Outlined.Tune) { onNavigate("printsettings") }
            Spacer(Modifier.height(6.dp))
        }
    }
}
