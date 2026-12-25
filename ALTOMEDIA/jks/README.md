# Keystore rilis

`ALTOMEDIA.jks` (alias `kdsmedia`, DN `CN=ALTOMEDIA, OU=Developer, O=ALTOMEDIA,
L=Karawang, ST=Jawa Barat, C=ID`) dibuat di folder ini secara lokal.

Berkas `*.jks` dan `ALTOMEDIA/keystore.properties` **tidak di-commit** karena
repositori GitHub ini publik. Siapa pun yang memiliki keduanya dapat menandatangani
APK dengan identitas aplikasi ini.

Pencadangan:

1. Salin `ALTOMEDIA.jks` dan `keystore.properties` ke media terenkripsi.
2. Jangan mengunggahnya ke issue, chat, CI log, atau repositori publik.
3. Untuk menyimpannya di Git, jadikan repositori private terlebih dahulu dan
   minta persetujuan pemilik sebelum menghapus aturan di `ALTOMEDIA/.gitignore`.

Build rilis di mesin ini membaca `ALTOMEDIA/keystore.properties` yang menunjuk ke
`jks/ALTOMEDIA.jks`.
