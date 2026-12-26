# AltoPrint

Aplikasi Android pencetakan dan utilitas dokumen dari **ALTOMEDIA INDONESIA**.
Fokus utama: mencetak dan memindai pada **Epson EcoTank L3210 melalui USB OTG**,
dengan UI Compose 3D yang modern, terang, dan profesional.

## Identitas

| Item | Nilai |
|---|---|
| Nama aplikasi | AltoPrint |
| Package | `com.altomedia.altoprint` |
| Versi | 1.0.18 (versionCode 19) |
| Minimum Android | 8.0 (API 26) |
| Target SDK | 34 |
| Bahasa | Kotlin, Jetpack Compose, Room, DataStore, Kotlin Serialization |
| Keystore rilis | `ALTOMEDIA/ALTOMEDIA.jks` (alias `kdsmedia`) |

Kredensial signing dibaca dari `ALTOMEDIA/keystore.properties`.
Lihat `ALTOMEDIA/README.md` untuk peringatan keamanan.

## Fitur

- Cetak foto (banyak foto sekaligus, canvas pratinjau besar, thumbnail,
  pengaturan cepat ringkas, satu foto per halaman)
- Cetak dokumen PDF, teks, dan gambar dengan kartu berkas 3D, pemilih halaman
  cepat, empat kontrol cepat, pengaturan lengkap, dan bilah aksi tetap
- Cetak PDF dengan pratinjau halaman 3D, ringkasan halaman terpilih, chip rentang
  cepat, dan tombol Pratinjau PDF yang selalu terlihat
- Flatbed Scanner dengan panggung kaca 3D, empat kontrol scan cepat, dan koreksi
  gambar yang dapat dibuka tanpa kehilangan pengaturan lama
- Barcode & QR dengan hasil kode di panggung 3D, preset warna 3D, dan bilah
  generator yang selalu terlihat
- Print Queue dengan ringkasan status, kartu pekerjaan lebih ringkas, progres
  berwarna, serta bilah Proses Antrean tetap
- Pengaturan dengan header status perangkat, kartu nilai folder/cache, aksi
  pembaruan cepat, kontrol tema 3D, dan pengaturan periksa pembaruan otomatis
- Pemilihan halaman PDF (`all`, `1-3`, `1,4,6`, `3-`, `-4`)
- Pratinjau halaman sebelum mencetak
- Pengaturan kertas, orientasi, warna, kualitas, jenis kertas, salinan, margin,
  skala, rotasi, dan mode dua arah lambat
- Antrean cetak persisten dengan progres dan pembatalan
- Riwayat cetak dengan cetak ulang
- QR Code (teks, URL, telepon, email, SMS, vCard, Wi-Fi, lokasi, produk, pembayaran)
- Barcode (CODE 128, CODE 39, EAN-8/13, UPC-A/E, ITF, Codabar) dengan validasi
- PDF Builder dari gambar (urutkan, rotasi, halaman kosong, pratinjau)
- Editor gambar (rotasi, crop, brightness, contrast, grayscale, threshold)
- Manajemen berkas (buka, bagikan, ubah nama, hapus)
- Diagnostik printer USB (identitas, port status, log)
- Pembaruan aplikasi OTA: `ALTOMEDIA/version.json`, unduhan HTTPS langsung
  dengan progres, SHA-256, verifikasi sertifikat, FileProvider, dan installer sistem
- Pemeriksaan pembaruan otomatis saat aplikasi dibuka dan berkala; popup update
  langsung muncul tanpa perlu memeriksa manual, dengan progres unduhan dan
  tombol pemasangan di dalam popup
- UI 3D modern: kartu berlapis, tombol tactile bergradien dengan efek tekan,
  aksi ikon 3D, ikon gradien, dan latar terang bergradasi dengan opsi tema gelap
- Menu ringkas 3 kolom di Dashboard serta kartu dan tombol yang hemat ruang
- Tentang, kebijakan privasi, disclaimer, kontak, rating Play Store, versi build

## Status perangkat keras (jujur)

- **Cetak ESC/P-R** diimplementasikan sebagai encoder raster *clean-room*
  (lihat `NOTICE` dan `docs/PROTOCOL.md`). Belum diverifikasi pada L3210 fisik
  di lingkungan build ini. UI menampilkan status "belum diverifikasi".
- **Scanner** belum tersedia. Protokol ESC/I-2 belum diimplementasikan; referensi
  SANE `epson2` berlisensi GPL sehingga tidak dipakai. Tombol scan dinonaktifkan
  dan aplikasi tidak menampilkan hasil scan palsu.
- Level tinta tidak tersedia melalui kelas USB printer standar dan tidak
  ditampilkan sebagai angka.

## Build

Prasyarat: JDK 17+ (dipakai JDK 21), Android SDK 34.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease :app:bundleRelease
```

Hasil:

- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

Salin ke folder `ALTOMEDIA/apk` dan `ALTOMEDIA/aab` (lihat `ALTOMEDIA/README.md`).

## Tes

```bash
./gradlew :app:testDebugUnitTest
```

Tes mencakup pemilihan halaman PDF, validasi barcode/QR, validasi pengaturan
cetak, parser `version.json` OTA, dan framing encoder ESC/P-R.

## Struktur utama

```
app/src/main/java/com/altomedia/altoprint/
  core/model         model cetak, kertas, status printer
  data/db, repo      Room, antrean, riwayat, preset
  data/settings      DataStore
  usb                USB host, izin, endpoint, port status
  print/escpr        encoder ESC/P-R streaming
  image              decode, compose, pagination, editor
  pdf                PdfRenderer, page selection, builder
  codes              QR/barcode
  files              penyimpanan & SAF
  ota                manifest, unduh, verifikasi, installer
  ui                 tema gelap navy, komponen, layar, navigasi
ALTOMEDIA            artefak rilis & keystore
docs                 protokol, rencana uji perangkat keras, keamanan
ota                  salinan version.json untuk kompatibilitas
```

## Privasi

Berkas diproses di perangkat. Tidak ada unggahan dokumen, iklan, atau analitik.
Internet hanya dipakai untuk pemeriksaan pembaruan (HTTPS) dan membuka Play Store.
Kebijakan lengkap tersedia di layar **Privasi** dalam aplikasi.

## Lisensi & merek

Kode aplikasi © ALTOMEDIA INDONESIA. Epson dan EcoTank adalah merek dagang
pemiliknya. Proyek ini tidak berafiliasi dengan Seiko Epson Corporation.
Lihat `NOTICE` untuk komponen pihak ketiga.