# AGENTS.md — AltoPrint

## Build environment

- JDK 21: `/usr/lib/jvm/java-21-openjdk-amd64`
- Android SDK 34: `/opt/android-sdk` (`platforms;android-34`, `build-tools;34.0.0`)
- Gradle 8.9: wrapper `./gradlew`
- If missing: `sudo apt-get install -y openjdk-21-jdk-headless unzip`, then install
  command-line tools and SDK packages into `/opt/android-sdk`.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk ANDROID_SDK_ROOT=/opt/android-sdk
./gradlew :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
```

Release output: `app/build/outputs/apk/release/app-release.apk` and
`app/build/outputs/bundle/release/app-release.aab`.

## Identity

- Current release: `1.0.1` (versionCode 2), signed with the ALTOMEDIA keystore.

- App/package: `AltoPrint` / `com.altomedia.altoprint`
- Release keystore: local `ALTOMEDIA/jks/ALTOMEDIA.jks` (alias `kdsmedia`,
  DN `CN=ALTOMEDIA, OU=Developer, O=ALTOMEDIA, L=Karawang, ST=Jawa Barat, C=ID`)
- Credentials: local `ALTOMEDIA/keystore.properties`
- The GitHub repo is **public**; `ALTOMEDIA/.gitignore` excludes `*.jks` and
  `keystore.properties`. Never commit or upload them. If the repo becomes
  private, remove those ignore rules only with explicit owner consent.

## Artifacts

- Copy releases to `ALTOMEDIA/apk/` and `ALTOMEDIA/aab/`
- Update `ALTOMEDIA/CHECKSUMS.txt`
- After replacing the APK, update `ota/manifest.json` `sizeBytes` and `sha256`
  (manifest hash must match the published artifact).

## Architecture notes

- Manual DI in `di/AppContainer`.
- Print pipeline: `SourcePageRenderer` → `EscprEncoder` → `EscprUsbPrinterBackend`.
- ESC/P-R is clean-room; see `NOTICE` and `docs/PROTOCOL.md`.
- Scanner is intentionally not implemented; do not fake scan output.
- `PrintDraftStore` is shared draft state; history stores `settingsJson` and
  `pageSelection` so retry keeps settings.
- Room DB v2 uses destructive migration.

## Tests

41 JVM unit tests: `./gradlew :app:testDebugUnitTest`. No device/emulator is available;
hardware behavior must be validated per `docs/HARDWARE_TEST_PLAN.md`.

## Conventions

- Indonesian UI copy, English code identifiers.
- Compose glass components live in `ui/components/Components.kt`.
- UI style: dark navy glass, blue/cyan accents, rounded cards, compact uppercase
  section labels, icon tiles, status pills. Keep Indonesian copy.
- Screens must never show fake USB/scan/print results; disabled states are preferred.
- Do not reintroduce copyrighted/GPL driver code.
