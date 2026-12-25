# Protokol cetak ESC/P-R (implementasi AltoPrint)

Dokumen ini menjelaskan encoder di `app/src/main/java/com/altomedia/altoprint/print/escpr`.
Implementasi bersifat *clean-room* dan hanya memakai framing yang didokumentasikan
publik. Lihat `NOTICE`.

## Alur job

1. `startJob()` menulis `JOB_PREFIX` (EJL 1284.4 + remote mode + ESC/P-R entry)
   lalu dua perintah:
   - `q` / `setq`: jenis kertas, kualitas, mode warna, jumlah salinan (saat ini 0),
     dan field cadangan.
   - `j` / `setj`: ukuran halaman dalam piksel 360 DPI, margin, area cetak,
     resolusi, dan flag dua arah lambat.
2. Per halaman: `startPage(morePagesFollow)` menulis `p`/`sttp` dan `p`/`setn`.
3. `writeRow(y, RowSource)` mengirim `d`/`dsnd` berisi nomor baris, mode
   kompresi (RLE atau mentah), panjang, dan data RGB.
   - Baris putih penuh dilewati.
   - Baris harus naik (tidak boleh mundur).
4. `endPage()` menulis `p`/`endp` dengan argumen 0.
5. `endJob()` menulis `j`/`endj` lalu `JOB_SUFFIX` (reset + `JE` + keluar remote).

## Kompresi

- Setiap baris dikemas sebagai run-length encoding dengan run maksimum 129 piksel.
- Jika hasil RLE tidak lebih kecil dari data mentah (3 byte per piksel), data
  dikirim mentah.
- Panjang data ditulis big-endian 16-bit.

## Geometri

- Resolusi tetap 360 DPI.
- Lebar/tinggi halaman dihitung dari ukuran kertas dan orientasi.
- Margin dikonversi dari milimeter ke piksel dan dikurangkan dari kedua sisi.
- Lebar media dibatasi 215,9 mm (batas L3210).

## Batasan yang disengaja

- Tidak ada borderless.
- Tidak ada duplex otomatis.
- Level tinta tidak dibaca.
- Status akhir job tidak dapat dikonfirmasi oleh printer melalui USB; hasil
  ditandai `SENT_UNCONFIRMED`.

## Verifikasi

Belum ada pengujian pada L3210 fisik. Rencana pengujian ada di
`docs/HARDWARE_TEST_PLAN.md`. Sampai pengujian selesai, UI menandai backend
sebagai belum terverifikasi.
