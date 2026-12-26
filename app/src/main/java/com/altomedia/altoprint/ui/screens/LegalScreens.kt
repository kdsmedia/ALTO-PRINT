package com.altomedia.altoprint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactSupport
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.altomedia.altoprint.BuildConfig
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.KeyValueRow
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.util.openPlayStore

@Composable
private fun LegalPage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AppScaffold(title = title, subtitle = subtitle, onBack = onBack) {
        ScreenScroll {
            content()
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    LegalPage(title = "Tentang", subtitle = "AltoPrint", onBack = onBack) {
        GlassCard {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Print,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Column {
                    Text("AltoPrint", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "ALTOMEDIA INDONESIA",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "AltoPrint adalah aplikasi cetak dan utilitas dokumen untuk Android: cetak foto, dokumen, " +
                    "PDF, QR/barcode, pembuat PDF, riwayat, serta pembaruan aplikasi langsung.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        InfoBanner(
            title = "Aplikasi pihak ketiga",
            text = "AltoPrint dibuat oleh ALTOMEDIA INDONESIA. Aplikasi ini bukan aplikasi resmi " +
                "Epson dan tidak disponsori atau didukung oleh Seiko Epson Corporation.",
            tone = Tone.NEUTRAL
        )

        GlassCard {
            SectionTitle("Versi build aplikasi")
            KeyValueRow("Versi", BuildConfig.VERSION_NAME)
            KeyValueRow("Version code", BuildConfig.VERSION_CODE.toString())
            KeyValueRow("Build type", BuildConfig.BUILD_TYPE)
            KeyValueRow("Package", BuildConfig.APPLICATION_ID)
            KeyValueRow("Target Android", "8.0+ (API 26)")
            KeyValueRow("Pengembang", "ALTOMEDIA INDONESIA")
            KeyValueRow("Lokasi", "Karawang, Jawa Barat, Indonesia")
            KeyValueRow("Kompatibilitas", "Android 8.0+ dengan USB OTG; Epson L3210 (cetak belum terverifikasi fisik)")
        }

        GlassCard {
            SectionTitle("Modul")
            listOf(
                "Cetak foto (banyak sekaligus)",
                "Cetak dokumen PDF, teks, dan gambar",
                "Pemilihan halaman PDF",
                "Pratinjau sebelum cetak",
                "Pengaturan kertas, kualitas, warna, salinan",
                "Antrean dan riwayat cetak",
                "QR Code dan barcode",
                "PDF Builder dari gambar",
                "Editor gambar (crop, putar, kontras)",
                "Manajemen berkas",
                "Pembaruan aplikasi (OTA)",
                "Diagnostik printer USB"
            ).forEach { item ->
                Text(
                    "• $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        GlassCard {
            SectionTitle("Lisensi pihak ketiga")
            Text(
                "AndroidX, Jetpack Compose, Kotlin, Coroutines, Serialization, Room, DataStore, " +
                    "dan Coil: Apache License 2.0. ZXing Core: Apache License 2.0. " +
                    "Detail lengkap ada di berkas NOTICE pada repositori.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "© 2026 ALTOMEDIA INDONESIA. All Rights Reserved.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        GlassCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Rating", modifier = Modifier.weight(1f), icon = Icons.Outlined.Star) {
                    openPlayStore(context)
                }
                SecondaryButton("Privasi", modifier = Modifier.weight(1f), icon = Icons.Outlined.PrivacyTip) {
                    onNavigate("privacy")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Disclaimer", modifier = Modifier.weight(1f), icon = Icons.Outlined.Policy) {
                    onNavigate("disclaimer")
                }
                SecondaryButton("Kontak", modifier = Modifier.weight(1f), icon = Icons.Outlined.ContactSupport) {
                    onNavigate("contact")
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LegalPage(title = "Kebijakan Privasi", subtitle = "Berlaku untuk AltoPrint", onBack = onBack) {
        InfoBanner(
            text = "Ringkasan: AltoPrint memproses berkas di perangkat dan tidak mengunggah dokumen Anda.",
            tone = Tone.SUCCESS
        )
        GlassCard {
            PolicySection(
                "Akun",
                "AltoPrint tidak memiliki akun, login, atau profil pengguna. Tidak ada data akun yang " +
                    "dikumpulkan karena memang tidak ada akun."
            )
            PolicySection(
                "Data yang diproses",
                "Berkas yang Anda pilih (foto, PDF, teks) dibuka secara lokal untuk dicetak, dipratinjau, " +
                    "atau diedit. Aplikasi tidak menyalin isi dokumen ke server mana pun."
            )
            PolicySection(
                "Penyimpanan lokal",
                "Riwayat cetak, preset, dan pengaturan disimpan di database dan penyimpanan aplikasi pada " +
                    "perangkat. Hasil scan dan ekspor disimpan di folder aplikasi (Exports, Scans, Documents). " +
                    "Anda dapat menghapusnya kapan saja melalui menu Berkas atau Pengaturan."
            )
            PolicySection(
                "Koneksi internet",
                "Aplikasi hanya menggunakan internet ketika Anda memeriksa pembaruan aplikasi (HTTPS ke " +
                    "URL manifest) atau membuka halaman Play Store. Tidak ada telemetri, iklan, atau analitik."
            )
            PolicySection(
                "Izin perangkat",
                "Akses USB digunakan untuk berkomunikasi dengan printer. Akses berkas menggunakan pemilih " +
                    "berkas sistem (Storage Access Framework). Izin pemasangan aplikasi hanya diminta saat " +
                    "Anda memasang pembaruan APK secara manual."
            )
            PolicySection(
                "Library pihak ketiga",
                "Aplikasi memakai AndroidX, Jetpack Compose, Kotlin, Room, DataStore, Coil, dan ZXing " +
                    "(semuanya Apache License 2.0). Library ini berjalan lokal dan tidak mengirim data."
            )
            PolicySection(
                "Menghapus data",
                "Hapus berkas melalui menu Berkas, hapus entri melalui Riwayat, bersihkan cache dan " +
                    "riwayat melalui Pengaturan, atau hapus data aplikasi dari pengaturan Android. " +
                    "Reset pengaturan tidak menghapus dokumen pengguna."
            )
            PolicySection(
                "Berbagi data",
                "Aplikasi tidak menjual, menyewakan, atau membagikan data pribadi. Berkas hanya dibagikan " +
                    "jika Anda sendiri memilih tombol Bagikan."
            )
            PolicySection(
                "Anak-anak",
                "Aplikasi tidak ditujukan untuk anak di bawah 13 tahun dan tidak mengumpulkan data anak."
            )
            PolicySection(
                "Perubahan kebijakan",
                "Kebijakan dapat diperbarui seiring fitur baru. Versi terbaru selalu tersedia di layar ini."
            )
            PolicySection(
                "Kontak",
                "Pertanyaan privasi dapat disampaikan melalui halaman listing Google Play. " +
                    "Alamat email tidak ditampilkan di aplikasi."
            )
        }
    }
}

@Composable
fun DisclaimerScreen(onBack: () -> Unit) {
    LegalPage(title = "Disclaimer", subtitle = "Batasan tanggung jawab", onBack = onBack) {
        InfoBanner(
            title = "Perangkat keras eksperimental",
            text = "Dukungan cetak ESC/P-R untuk Epson L3210 belum diverifikasi pada perangkat fisik " +
                "dalam build ini. Selalu lakukan tes cetak kecil sebelum mencetak dokumen penting.",
            tone = Tone.WARNING
        )
        GlassCard {
            PolicySection(
                "Tanpa garansi",
                "Perangkat lunak disediakan \"apa adanya\" tanpa jaminan apa pun, baik tersurat maupun " +
                    "tersirat, termasuk kelayakan untuk tujuan tertentu."
            )
            PolicySection(
                "Kompatibilitas",
                "Kompatibilitas bergantung pada model printer, firmware, versi Android, kabel/hub USB, " +
                    "dan kondisi perangkat. Perubahan firmware dapat mengubah perilaku protokol."
            )
            PolicySection(
                "Hasil cetak",
                "Kualitas, warna, margin, dan ukuran dapat berbeda tergantung media, tinta, dan kondisi " +
                    "printer. Aplikasi tidak menjamin hasil identik dengan tampilan pratinjau."
            )
            PolicySection(
                "Pemindaian",
                "Backend scanner belum tersedia dan belum diuji. Aplikasi tidak menampilkan hasil scan " +
                    "palsu; tombol scan dinonaktifkan sampai protokol terverifikasi tersedia."
            )
            PolicySection(
                "Merek dagang",
                "Epson dan EcoTank adalah merek dagang pemiliknya. AltoPrint tidak berafiliasi dengan, " +
                    "tidak disponsori oleh, dan tidak didukung oleh Seiko Epson Corporation."
            )
            PolicySection(
                "Penggunaan yang wajar",
                "Gunakan aplikasi hanya untuk dokumen yang berhak Anda cetak. Anda bertanggung jawab atas " +
                    "isi yang dicetak dan kepatuhan terhadap hukum yang berlaku."
            )
        }
    }
}

@Composable
fun ContactScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LegalPage(title = "Kontak", subtitle = "Dukungan AltoPrint", onBack = onBack) {
        GlassCard {
            SectionTitle("Pengembang")
            KeyValueRow("Nama", "ALTOMEDIA")
            KeyValueRow("Unit", "Developer")
            KeyValueRow("Organisasi", "ALTOMEDIA INDONESIA")
            KeyValueRow("Kota", "Karawang")
            KeyValueRow("Provinsi", "Jawa Barat")
            KeyValueRow("Negara", "Indonesia (ID)")
        }
        InfoBanner(
            title = "Saluran kontak",
            text = "Dukungan, masukan, dan laporan bug disampaikan melalui halaman listing Google Play " +
                "aplikasi ini. Alamat email tidak ditampilkan di dalam aplikasi untuk mengurangi spam.",
            tone = Tone.INFO
        )
        GlassCard {
            SecondaryButton("Buka listing Play Store", icon = Icons.Outlined.Star) {
                openPlayStore(context)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Sertakan versi aplikasi (${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE}), " +
                    "model perangkat, dan langkah reproduksi saat melaporkan masalah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
