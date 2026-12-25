package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.core.util.formatBytes
import com.altomedia.altoprint.core.util.formatDateTime
import com.altomedia.altoprint.data.settings.AppSettings
import com.altomedia.altoprint.ota.DownloadResult
import com.altomedia.altoprint.ota.InstallResult
import com.altomedia.altoprint.ota.SignatureResult
import com.altomedia.altoprint.ota.UpdateCheck
import com.altomedia.altoprint.ota.UpdateInfo
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.IconTile
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.AccentCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun OtaScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())

    var url by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<UpdateCheck?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloaded by remember { mutableStateOf<File?>(null) }
    var signature by remember { mutableStateOf<SignatureResult?>(null) }
    var installMessage by remember { mutableStateOf<String?>(null) }
    var pendingPermission by remember { mutableStateOf<android.content.Intent?>(null) }
    var advanced by remember { mutableStateOf(false) }

    LaunchedEffect(settings.manifestUrl) {
        if (url.isBlank()) url = settings.manifestUrl
    }

    fun startCheck() {
        if (url.isBlank()) return
        scope.launch {
            checking = true
            checkResult = null
            downloaded = null
            signature = null
            installMessage = null
            pendingPermission = null
            container.settings.setManifestUrl(url.trim())
            checkResult = context.let {
                withContext(Dispatchers.IO) {
                    container.updateRepository.check(url.trim(), BuildConfig.VERSION_CODE)
                }
            }
            container.settings.markChecked(System.currentTimeMillis())
            checking = false
        }
    }

    fun download(info: UpdateInfo) {
        scope.launch {
            downloading = true
            progress = 0f
            signature = null
            installMessage = null
            val result = withContext(Dispatchers.IO) {
                container.updateRepository.download(info.manifest) { p -> progress = p }
            }
            when (result) {
                is DownloadResult.Success -> {
                    downloaded = result.file
                    signature = withContext(Dispatchers.IO) {
                        container.updateRepository.verifySignature(result.file)
                    }
                }
                is DownloadResult.Failed -> installMessage = result.message
            }
            downloading = false
        }
    }

    val available = checkResult as? UpdateCheck.Available
    AppScaffold(title = "Pembaruan Aplikasi", subtitle = "OTA langsung (APK)", onBack = onBack) {
        ScreenScroll {
            GlassCard {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.CloudDownload, AccentCyan, size = 46)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Pembaruan Aplikasi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "v${BuildConfig.VERSION_NAME}" +
                                (available?.let { "  →  v${it.info.manifest.versionName}" } ?: ""),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            if (available == null) "Periksa ketersediaan pembaruan terbaru"
                            else "Versi baru siap diunduh",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        if (available == null) "Cek" else "Baru",
                        if (available == null) Tone.NEUTRAL else Tone.INFO
                    )
                }
            }

            GlassCard {
                SectionTitle("Versi terpasang")
                KeyValueRow("Nama", "AltoPrint")
                KeyValueRow("Versi", BuildConfig.VERSION_NAME)
                KeyValueRow("Version code", BuildConfig.VERSION_CODE.toString())
                KeyValueRow("Build type", BuildConfig.BUILD_TYPE)
                KeyValueRow(
                    "Pemeriksaan terakhir",
                    if (settings.lastUpdateCheck == 0L) "Belum pernah"
                    else formatDateTime(settings.lastUpdateCheck)
                )
            }

            PrimaryButton("Periksa Pembaruan", icon = Icons.Outlined.Refresh, loading = checking) { startCheck() }
            SecondaryButton(
                if (advanced) "Sembunyikan pengaturan manifest" else "Pengaturan manifest"
            ) { advanced = !advanced }
            if (advanced) {
                LabeledTextField(
                    label = "URL manifest (HTTPS)",
                    value = url,
                    onValueChange = { url = it },
                    supporting = "Contoh: https://.../ota/manifest.json"
                )
            }

            when (val result = checkResult) {
                null -> Unit
                is UpdateCheck.UpToDate -> InfoBanner(
                    title = "Aplikasi sudah terbaru",
                    text = "Tidak ada versi lebih baru pada manifest.",
                    tone = Tone.SUCCESS
                )
                is UpdateCheck.Failed -> InfoBanner(
                    title = "Pemeriksaan gagal",
                    text = result.message,
                    tone = Tone.ERROR
                )
                is UpdateCheck.Available -> {
                    val info = result.info
                    GlassCard {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Versi ${info.manifest.versionName}",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    "versionCode ${info.manifest.versionCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                if (info.isMandatory) "Wajib" else "Tersedia",
                                if (info.isMandatory) Tone.WARNING else Tone.INFO
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Ukuran", formatBytes(info.manifest.sizeBytes))
                        KeyValueRow("Dirilis", info.manifest.releasedAt ?: "Tidak dicantumkan")
                        KeyValueRow("SHA-256", info.manifest.sha256.take(24) + "…")
                        if (info.manifest.changelog.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            SectionTitle("Changelog")
                            Text(
                                info.manifest.changelog,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton(
                            "Unduh paket",
                            icon = Icons.Outlined.CloudDownload,
                            loading = downloading,
                            enabled = !downloading
                        ) { download(info) }
                        if (downloading) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = progress.coerceIn(0f, 1f),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Mengunduh ${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            val file = downloaded
            if (file != null) {
                GlassCard {
                    SectionTitle("Verifikasi paket")
                    KeyValueRow("Berkas", file.name)
                    KeyValueRow("Ukuran", formatBytes(file.length()))
                    when (val sig = signature) {
                        is SignatureResult.Valid -> {
                            InfoBanner(
                                title = "Tanda tangan cocok",
                                text = "Sertifikat paket sama dengan aplikasi terpasang.",
                                tone = Tone.SUCCESS
                            )
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton("Pasang pembaruan", icon = Icons.Outlined.SystemUpdate) {
                                when (val install = container.updateRepository.install(file)) {
                                    is InstallResult.Started -> installMessage = "Installer dibuka. Ikuti petunjuk di layar."
                                    is InstallResult.NeedsPermission -> {
                                        pendingPermission = install.settingsIntent
                                        installMessage = "Izinkan pemasangan dari sumber ini, lalu coba lagi."
                                    }
                                    is InstallResult.Failed -> installMessage = install.message
                                }
                            }
                        }
                        is SignatureResult.Invalid -> InfoBanner(
                            title = "Verifikasi gagal",
                            text = sig.reason,
                            tone = Tone.ERROR
                        )
                        null -> InfoBanner(
                            text = "Menunggu verifikasi…",
                            tone = Tone.NEUTRAL
                        )
                    }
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

            InfoBanner(
                title = "Keamanan OTA",
                text = "Unduhan wajib HTTPS, ukuran dan SHA-256 diperiksa, dan sertifikat APK harus sama " +
                    "dengan aplikasi terpasang. Tidak ada pemasangan senyap. Jika paket tidak cocok, " +
                    "aplikasi menolak melanjutkan.",
                tone = Tone.NEUTRAL,
                icon = Icons.Outlined.Security
            )
            Text(
                "Catatan: URL manifest bawaan menunjuk ke repositori proyek. Ganti dengan URL rilis Anda " +
                    "dan tandatangani APK dengan keystore ALTOMEDIA.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SecondaryButton("Nanti") { onBack() }
            Spacer(Modifier.height(6.dp))
        }
    }
}
