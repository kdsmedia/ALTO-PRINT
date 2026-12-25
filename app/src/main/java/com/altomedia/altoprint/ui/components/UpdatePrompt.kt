package com.altomedia.altoprint.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.ota.DownloadState
import com.altomedia.altoprint.ota.InstallResult
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ui.theme.AccentCyan
import com.altomedia.altoprint.ui.theme.AppBorder
import com.altomedia.altoprint.ui.theme.AppRed
import com.altomedia.altoprint.ui.theme.BrandBlue
import com.altomedia.altoprint.ui.theme.ConnectedGreen
import java.io.File

/**
 * App-wide update prompt. Background and foreground checks can discover a
 * release while the user is anywhere in the app, so the dialog is hosted above
 * the nav graph. Download progress and installation stay inside this dialog.
 */
@Composable
fun UpdatePromptHost() {
    val container = rememberContainer()
    val context = LocalContext.current
    val checkState by container.updateManager.checkState.collectAsStateWithLifecycle()
    val info = (checkState as? UpdateCheck.Available)?.info ?: return
    val manifest = info.manifest
    val dismissedVersion by container.updateManager.dismissedVersion.collectAsStateWithLifecycle()
    val downloadState by container.updateManager.downloadState.collectAsStateWithLifecycle()

    if (dismissedVersion >= manifest.versionCode) return

    val downloading = downloadState as? DownloadState.Downloading
    val downloaded = downloadState as? DownloadState.Downloaded
    val failed = downloadState as? DownloadState.Failed
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var installMessage by remember { mutableStateOf<String?>(null) }
    var installTone by remember { mutableStateOf(Tone.WARNING) }

    fun hide() = container.updateManager.dismissUpdate(manifest.versionCode)

    fun install(file: File) {
        when (val result = container.updateRepository.install(file)) {
            is InstallResult.Started -> {
                installMessage = null
                hide()
            }
            is InstallResult.NeedsPermission -> {
                installTone = Tone.WARNING
                installMessage = "Izinkan pemasangan dari sumber ini, lalu tekan Pasang Pembaruan lagi."
                runCatching { context.startActivity(result.settingsIntent) }
            }
            is InstallResult.Failed -> {
                installTone = Tone.ERROR
                installMessage = result.message
            }
        }
    }

    val dismiss = {
        if (!info.isMandatory && downloading == null) hide()
    }

    Dialog(onDismissRequest = dismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = 18
        ) {
            Column(
                Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val hero = when {
                    downloading != null -> HeroState(
                        eyebrow = "MENGUNDUH PEMBARUAN",
                        subtitle = "AltoPrint ${manifest.versionName} • " +
                            (downloading.progress?.let { "${(it * 100).toInt()}%" } ?: "Menyiapkan"),
                        icon = Icons.Outlined.CloudDownload,
                        accent = BrandBlue,
                        pill = "Mengunduh" to Tone.INFO
                    )
                    downloaded != null -> HeroState(
                        eyebrow = "UNDUHAN SELESAI",
                        subtitle = "AltoPrint ${manifest.versionName} • Siap dipasang",
                        icon = Icons.Outlined.CheckCircle,
                        accent = ConnectedGreen,
                        pill = "Siap" to Tone.SUCCESS
                    )
                    failed != null -> HeroState(
                        eyebrow = "UNDUHAN GAGAL",
                        subtitle = "AltoPrint ${manifest.versionName} • Perlu dicoba lagi",
                        icon = Icons.Outlined.ErrorOutline,
                        accent = AppRed,
                        pill = "Gagal" to Tone.ERROR
                    )
                    else -> HeroState(
                        eyebrow = "PEMBARUAN TERSEDIA",
                        subtitle = "AltoPrint ${manifest.versionName}",
                        icon = Icons.Outlined.SystemUpdate,
                        accent = AccentCyan,
                        pill = (if (info.isMandatory) "Wajib" else "Opsional") to
                            (if (info.isMandatory) Tone.WARNING else Tone.INFO)
                    )
                }
                UpdateHero(hero, info.isMandatory)

                when {
                    downloading != null -> {
                        Spacer(Modifier.height(16.dp))
                        DownloadProgressCard(manifest.sizeBytes, downloading.progress, dark)
                        Spacer(Modifier.height(14.dp))
                        SecondaryButton("Sembunyikan") { hide() }
                    }

                    downloaded != null -> {
                        Spacer(Modifier.height(16.dp))
                        GlassCard(
                            containerColor = if (dark) Color(0xFF10291D) else Color(0xFFEAF8F0),
                            outlineColor = if (dark) Color(0xFF1D4B36) else Color(0xFFCFEBD9),
                            padding = 14
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconTile(
                                    Icons.Outlined.CheckCircle,
                                    ConnectedGreen,
                                    size = 42,
                                    solid = true
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Unduhan selesai",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        buildString {
                                            if (manifest.sizeBytes > 0) {
                                                append(formatBytes(manifest.sizeBytes))
                                                append(" • ")
                                            }
                                            append("SHA-256 cocok")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton("Pasang Pembaruan", icon = Icons.Outlined.SystemUpdate) {
                            install(downloaded.file)
                        }
                        installMessage?.let { message ->
                            Spacer(Modifier.height(10.dp))
                            InfoBanner(
                                title = if (installTone == Tone.ERROR) "Pemasangan gagal" else "Izin diperlukan",
                                text = message,
                                tone = installTone
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton("Nanti") { hide() }
                    }

                    failed != null -> {
                        Spacer(Modifier.height(16.dp))
                        InfoBanner(
                            title = "Unduhan gagal",
                            text = failed.message,
                            tone = Tone.ERROR
                        )
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton("Coba Lagi", icon = Icons.Outlined.Refresh) {
                            installMessage = null
                            container.updateManager.download(info)
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton("Tutup") { hide() }
                    }

                    else -> {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            manifest.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (manifest.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                manifest.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (manifest.changelog.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Yang baru",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            manifest.changelog.take(6).forEach { line ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", color = AccentCyan, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        line,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (manifest.sizeBytes > 0) {
                                Text(
                                    formatBytes(manifest.sizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            manifest.releaseDate?.let { date ->
                                Text(
                                    date,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                if (info.isMandatory) "Wajib dipasang" else "Opsional",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (info.isMandatory) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        PrimaryButton("Perbarui Sekarang", icon = Icons.Outlined.CloudDownload) {
                            installMessage = null
                            container.updateManager.download(info)
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton("Nanti") { hide() }
                    }
                }
            }
        }
    }
}

private data class HeroState(
    val eyebrow: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val pill: Pair<String, Tone>
)

@Composable
private fun UpdateHero(state: HeroState, mandatory: Boolean) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF07142E), Color(0xFF123C86))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(state.icon, state.accent, size = 50, solid = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    state.eyebrow,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                    color = Color.White.copy(alpha = 0.62f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    state.subtitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (mandatory) {
                    Text(
                        "Pembaruan wajib",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }
            StatusPill(state.pill.first, state.pill.second)
        }
    }
}

@Composable
private fun DownloadProgressCard(sizeBytes: Long, progress: Float?, dark: Boolean) {
    val value = progress?.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = value ?: 0f,
        animationSpec = tween(durationMillis = 320),
        label = "otaDownloadProgress"
    )
    GlassCard(
        containerColor = if (dark) MaterialTheme.colorScheme.surface else Color(0xFFF4F8FF),
        outlineColor = if (dark) AppBorder else Color(0xFFDDE8FA),
        padding = 16
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value?.let { "${(it * 100).toInt()}%" } ?: "…",
                style = MaterialTheme.typography.headlineMedium,
                color = BrandBlue,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (value != null && sizeBytes > 0) {
                    "${formatBytes((sizeBytes * value).toLong())} / ${formatBytes(sizeBytes)}"
                } else {
                    "Menyiapkan unduhan"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        if (value == null) {
            LinearProgressIndicator(
                Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(animated)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(AccentCyan, BrandBlue)))
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (value != null && value >= 0.999f) {
                "Memverifikasi ukuran, SHA-256, dan sertifikat APK…"
            } else {
                "Unduhan berjalan aman. Tetap di popup ini sampai selesai."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
