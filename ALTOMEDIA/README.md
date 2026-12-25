# ALTOMEDIA — artefak rilis AltoPrint

Folder ini menyimpan identitas rilis dan artefak build.

## Identitas aplikasi

| Item | Nilai |
|---|---|
| Nama aplikasi | AltoPrint |
| Package name | com.altomedia.altoprint |
| Keystore | ALTOMEDIA/jks/ALTOMEDIA.jks |
| Alias | kdsmedia |
| Validity | 10000 hari |
| Nama | ALTOMEDIA |
| Unit organisasi | Developer |
| Organisasi | ALTOMEDIA |
| Kota | Karawang |
| Provinsi | Jawa Barat |
| Negara | ID |

Kredensial keystore dibaca dari `ALTOMEDIA/keystore.properties` saat build rilis.
Keduanya **dikecualikan dari Git** melalui `ALTOMEDIA/.gitignore` karena repositori ini publik.

## Struktur

- `apk/` — APK rilis (`assembleRelease`)
- `aab/` — Android App Bundle (`bundleRelease`)
- `jks/` — keystore penandatangan rilis (tidak di-commit ke repo publik)
- `keystore.properties` — konfigurasi signing Gradle

## PERINGATAN KEAMANAN

Folder ini (secara lokal) memuat **kunci penandatangan rilis dan kata sandinya**. Siapa pun yang
memiliki berkas ini dapat menandatangani pembaruan yang dipercaya oleh perangkat
yang sudah memasang AltoPrint. Simpan repositori sebagai **private**, batasi akses,
dan jangan pernah membagikan keystore di tempat publik. Jika kunci bocor, Google Play
tidak dapat menggantinya untuk aplikasi yang sudah terbit (kecuali Play App Signing);
Anda harus merilis ulang dengan package name baru.

## Build

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
ANDROID_HOME=/opt/android-sdk \
./gradlew :app:assembleRelease :app:bundleRelease
```

Salin hasil:

```bash
cp app/build/outputs/apk/release/app-release.apk ALTOMEDIA/apk/AltoPrint-<versi>-release.apk
cp app/build/outputs/bundle/release/app-release.aab ALTOMEDIA/aab/AltoPrint-<versi>-release.aab
```

## Sidik jari sertifikat

```bash
keytool -list -v -keystore ALTOMEDIA/ALTOMEDIA.jks -alias kdsmedia
```
