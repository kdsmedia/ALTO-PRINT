# Rencana uji perangkat keras — Epson EcoTank L3210

Status: **belum dijalankan**. Jangan menandai fitur sebagai terverifikasi sebelum
semua langkah di bawah dicatat dengan tanggal, firmware, dan hasil.

## Perangkat

- Epson EcoTank L3210 (USB)
- Kabel USB OTG (dan hub bertenaga sebagai pembanding)
- Ponsel Android 8.0+ dengan USB host
- Kertas A4 80 gsm, foto 10×15 cm, amplop (opsional)

## Matriks uji cetak

| No | Uji | Berkas | Pengaturan | Kriteria lulus |
|---|---|---|---|---|
| 1 | Teks A4 | PDF 1 halaman | A4, standar, hitam | Seluruh teks terbaca, margin ±1 mm |
| 2 | Multi-halaman | PDF 3 halaman | A4, all | Urutan benar, tidak ada halaman hilang |
| 3 | Pemilihan halaman | PDF 5 halaman | `1,3-4` | Hanya 3 halaman tercetak |
| 4 | Foto warna | JPEG 3000 px | Foto 10×15, tinggi | Warna wajar, tidak bergaris |
| 5 | Banyak foto | 3 JPEG | 3 salinan? tidak; 1 salinan | 3 halaman terpisah |
| 6 | Grayscale | JPEG | Grayscale | Tidak ada warna |
| 7 | Draft vs tinggi | PDF teks | Draft lalu Tinggi | Draft lebih cepat |
| 8 | Rotasi 90° | PDF landscape | Rotasi 90° | Orientasi benar |
| 9 | Kertas A5 | PDF | A5 | Tidak terpotong |
| 10 | Legal | PDF | Legal | Sesuai catatan (belum terverifikasi) |
| 11 | Barcode | CODE 128 | A4 | Dapat dipindai |
| 12 | QR | URL | A4 | Dapat dipindai |
| 13 | PDF Builder | 3 gambar | A4 | Urutan dan rotasi benar |
| 14 | Antrean | 2 job | - | Job kedua menunggu job pertama |
| 15 | Cabut kabel | 1 job | - | Job gagal dengan pesan jelas |
| 16 | Cetak ulang | Riwayat | - | Menggunakan pengaturan tersimpan |

## Uji koneksi

- Deteksi VID/PID: expect `0x04B8` dan `0x1188`/`0x1189`.
- Dialog izin USB muncul dan dapat diterima.
- Status port (`paperEmpty`, `selected`, `notError`) terbaca atau dilaporkan
  "tidak tersedia" tanpa crash.
- Koneksi bertahan untuk job > 1 menit.

## Uji negatif

- Printer mati saat job berjalan.
- Kabel dicabut di tengah pengiriman.
- Media habis.
- Aplikasi ditutup saat job berjalan (job harus dipulihkan/ditandai).
- Manifest OTA dengan SHA-256 salah (harus ditolak).
- APK OTA dengan sertifikat berbeda (harus ditolak).

## Pencatatan

Catat: tanggal, model ponsel, versi Android, firmware printer, hasil (lulus/gagal),
foto hasil cetak, dan log diagnostik dari layar USB. Setelah lulus, ubah
`hardwareVerified` di backend dan perbarui README.
