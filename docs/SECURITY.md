# Keamanan

## Keystore rilis

`ALTOMEDIA/ALTOMEDIA.jks` dan `ALTOMEDIA/keystore.properties` memuat kunci
penandatangan rilis beserta kata sandinya.

- Repositori **harus private**.
- Batasi akses ke kolaborator tepercaya.
- Jangan menyalin folder ini ke tempat publik, lampiran, atau CI log.
- Jika kunci bocor, penerbit tidak dapat mengganti kunci untuk aplikasi yang
  sudah terpasang dengan package name yang sama. Rotasi kunci Play memerlukan
  Play App Signing; jika tidak, rilis ulang dengan package name baru.

## OTA

- Manifest wajib HTTPS.
- Ukuran dan SHA-256 diperiksa sebelum verifikasi sertifikat.
- Sertifikat APK harus sama dengan sertifikat aplikasi terpasang.
- Tidak ada pemasangan senyap; installer sistem selalu ditampilkan.
- `REQUEST_INSTALL_PACKAGES` hanya dipakai untuk meneruskan APK terverifikasi
  ke installer.

## Izin

- `INTERNET` / `ACCESS_NETWORK_STATE`: hanya untuk OTA dan Play Store.
- USB host: akses printer melalui izin per perangkat.
- Berkas: Storage Access Framework, bukan akses penyimpanan luas.
- Tidak ada izin kamera, lokasi, kontak, atau SMS.

## Data

- Dokumen tidak diunggah.
- Riwayat/preset di Room; pengaturan di DataStore; hasil di penyimpanan aplikasi.
- Backup dinonaktifkan (`allowBackup=false`).
- Cache dapat dihapus dari Pengaturan.
