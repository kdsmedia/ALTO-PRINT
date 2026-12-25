package com.altomedia.altoprint.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.core.util.formatDateTime
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.ota.DownloadState
import com.altomedia.altoprint.ota.InstallResult
import com.altomedia.altoprint.ota.SignatureResult
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ota.UpdateInfo
import com.altomedia.altoprint.ota.UpdateNotifier
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AppGreen
import kotlinx.coroutines.launch

@Composable
fun OtaScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val checkState by container.updateManager.checkState.collectAsStateWithLifecycle()
    val checking by container.updateManager.checking.collectAsStateWithLifecycle()
    val downloadState by container.updateManager.downloadState.collectAsStateWithLifecycle()

    var url by remember { mutableStateOf("") }
    var advanced by remember { mutableStateOf(false) }
    var installMessage by remember { mutableStateOf<String?>(null) }
    var pendingPermission by remember { mutableStateOf<android.content.Intent?>(null) }

    LaunchedEffect(settings.manifestUrl) {
        if (url.isBlank()) url = settings.manifestUrl
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        installMessage = if (granted) {
            container.updateManager.notifyCurrent()
            "Notifikasi pembaruan diaktifkan."
        } else {
            "Izin notifikasi ditolak. Pembaruan tetap dapat diperiksa manual."
        }
    }

    fun startCheck() {
        val target = url.trim()
        if (!target.startsWith("https://")) {
            installMessage = "URL manifest harus diawali https://"
            return
        }
        installMessage = null
        pendingPermission = null
        scope.launch {
            container.settings.setManifestUrl(target)
            container.updateManager.checkNow(manual = true)
        }
    }

    fun install(file: java.io.File) {
        when (val result = container.updateRepository.install(file)) {
            is InstallResult.Started -> installMessage = "Installer dibuka. Ikuti petunjuk di layar."
            is InstallResult.NeedsPermission -> {
                pendingPermission = result.settingsIntent
                installMessage = "Izinkan pemasangan dari sumber ini, lalu tekan Pasang Pembaruan lagi."
            }
            is InstallResult.Failed -> installMessage = result.message
        }
    }

    val available = checkState as? UpdateCheck.Available
    val info = available?.info
    val manifest = info?.manifest
    val downloading = downloadState as? DownloadState.Downloading
    val downloaded = downloadState as? DownloadState.Downloaded
    val downloadFailed = downloadState as? DownloadState.Failed

    val statusText = when {
        checking -> "Memeriksa pembaruan..."
        downloading != null -> downloading.progress?.let {
            "Mengunduh pembaruan... ${(it * 100).toInt()}%"
        } ?: "Mengunduh pembaruan..."
        downloaded != null -> "Unduhan selesai dan hash cocok."
        downloadFailed != null -> downloadFailed.message
        checkState is UpdateCheck.UpToDate -> "Aplikasi sudah menggunakan versi terbaru."
        checkState is UpdateCheck.Failed -> "Pemeriksaan gagal: ${(checkState as UpdateCheck.Failed).message}"
        available != null -> "Versi baru tersedia."
        else -> "Belum memeriksa pembaruan."
    }

    AppScaffold(title = "Pembaruan Aplikasi", onBack = onBack) {
        ScreenScroll {
            GlassCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Versi Terpasang",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (manifest != null) {
                                Text(
                                    "  →  v${manifest.versionName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    StatusPill(
                        when {
                            info?.isMandatory == true -> "Update Wajib"
                            available != null -> "Opsional"
                            checkState is UpdateCheck.UpToDate -> "Terbaru"
                            else -> "Cek"
                        },
                        when {
                            info?.isMandatory == true -> Tone.WARNING
                            available != null -> Tone.INFO
                            checkState is UpdateCheck.UpToDate -> Tone.SUCCESS
                            else -> Tone.NEUTRAL
                        }
                    )
                }
                if (manifest != null) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        manifest.description.ifBlank { "Pembaruan aplikasi AltoPrint." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (info?.isMandatory == true) {
                InfoBanner(
                    title = "Pembaruan wajib",
                    text = "Versi minimum yang didukung adalah ${manifest?.minimumVersionCode}. " +
                        "Perbarui aplikasi untuk melanjutkan penggunaan fitur utama.",
                    tone = Tone.WARNING
                )
            }

            GlassCard(padding = 14) {
                SectionTitle("Changelog")
                if (manifest == null) {
                    Text(
                        "Belum ada data pembaruan. Tekan Periksa Pembaruan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (manifest.changelog.isEmpty()) {
                    Text(
                        manifest.description.ifBlank { "Perbaikan dan peningkatan." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    manifest.changelog.forEach { item ->
                        Text(
                            "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
                if (manifest != null) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(6.dp))
                    if (manifest.sizeBytes > 0) KeyValueRow("Ukuran", formatBytes(manifest.sizeBytes))
                    KeyValueRow("Tanggal rilis", manifest.releaseDate ?: "Tidak dicantumkan")
                    KeyValueRow(
                        "Pemeriksaan terakhir",
                        if (settings.lastUpdateCheck == 0L) "Belum pernah" else formatDateTime(settings.lastUpdateCheck)
                    )
                }
            }

            Text(
                statusText,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    downloadFailed != null || checkState is UpdateCheck.Failed ->
                        MaterialTheme.colorScheme.error
                    downloaded != null -> AppGreen
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            if (downloading != null) {
                val progress = downloading.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = progress.coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp))
                }
            }

            if (downloaded != null && downloaded.signature is SignatureResult.Valid) {
                PrimaryButton("Pasang Sekarang", icon = Icons.Outlined.SystemUpdate) {
                    install(downloaded.file)
                }
            } else if (available != null && downloading == null) {
                PrimaryButton("Pasang Sekarang", icon = Icons.Outlined.CloudDownload) {
                    container.updateManager.download(info!!)
                }
            }

            SecondaryButton("Periksa Pembaruan", icon = Icons.Outlined.Refresh, enabled = !checking) {
                startCheck()
            }

            if (downloadFailed != null && info != null) {
                SecondaryButton("Coba Lagi", icon = Icons.Outlined.Refresh) {
                    container.updateManager.download(info)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !UpdateNotifier.canNotify(context)) {
                SecondaryButton("Aktifkan Notifikasi", icon = Icons.Outlined.Notifications) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            pendingPermission?.let { intent ->
                SecondaryButton("Buka pengaturan izin pemasangan") {
                    runCatching { context.startActivity(intent) }
                }
            }
            if (installMessage != null) {
                InfoBanner(text = installMessage!!, tone = Tone.INFO)
            }

            SecondaryButton(if (advanced) "Sembunyikan detail" else "Detail & keamanan") { advanced = !advanced }
            if (advanced) {
                GlassCard {
                    SectionTitle("Keamanan OTA")
                    Text(
                        "Manifest dan APK wajib HTTPS. APK hanya diterima dari folder ALTOMEDIA repositori ini. " +
                            "Ukuran dan SHA-256 diperiksa, lalu sertifikat APK dibandingkan dengan aplikasi terpasang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("SHA-256", manifest?.sha256?.take(24)?.plus("…") ?: "-")
                    LabeledTextField(
                        label = "URL version.json (HTTPS)",
                        value = url,
                        onValueChange = { url = it },
                        supporting = "Bawaan: ALTOMEDIA/version.json pada repositori ALTO-PRINT."
                    )
                    Spacer(Modifier.height(6.dp))
                    SecondaryButton("Simpan URL & Periksa") { startCheck() }
                }
            }

            if (available?.info?.isMandatory != true) {
                SecondaryButton("Nanti") { onBack() }
            } else {
                InfoBanner(
                    text = "Pembaruan ini wajib dipasang sebelum ALTOPRINT dapat dipakai kembali.",
                    tone = Tone.WARNING
                )
            }
        }
    }
}
