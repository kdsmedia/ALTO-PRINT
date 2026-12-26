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

- Current release: `1.0.18` (versionCode 19), signed with the ALTOMEDIA keystore.

- App/package: `AltoPrint` / `com.altomedia.altoprint`
- Release keystore: local `ALTOMEDIA/jks/ALTOMEDIA.jks` (alias `kdsmedia`,
  DN `CN=ALTOMEDIA, OU=Developer, O=ALTOMEDIA, L=Karawang, ST=Jawa Barat, C=ID`)
- Credentials: local `ALTOMEDIA/keystore.properties`
- The GitHub repo is **public**; `ALTOMEDIA/.gitignore` excludes `*.jks` and
  `keystore.properties`. Never commit or upload them. If the repo becomes
  private, remove those ignore rules only with explicit owner consent.

## UI and OTA invariants

- The Dashboard follows the ALTOMEDIA reference: light theme by default, modern
  3D cards, a printer status card, six 3-column actions, and a tips card.
- Photo Print uses a large dark preview canvas, a thumbnail strip with per-photo
  removal, a 2x2 quick-settings grid, and a compact bottom print bar. Advanced
  print settings remain available behind the bottom-bar toggle.
- Action buttons use a shared pressed-3D treatment: PrimaryButton, SecondaryButton,
  IconAction3D, and CompactAction3D. Prefer these over plain Material buttons for
  navigation and commands; dialogs may keep text buttons.
- Document Print uses a file card, quick PDF page ranges, four quick 3D setting
  tiles (paper, copies, color, quality), a collapsible full settings panel, and
  a sticky preview/print bar.
- PDF Print adds a rendered first-page preview with a page badge, selected-page
  summary, and PDF-specific sticky action label.
- Flatbed Scanner uses a 3D glass-bed stage, quick scan tiles, and a collapsible
  brightness/contrast panel.
- Barcode & QR uses a dark 3D result stage, 3D color presets, and a sticky
  generator bar.
- Print Queue uses a status summary, compact job cards, and a sticky process bar.
- Settings uses 3D section headers, a device status strip, folder/cache value
  tiles, a header update action, and an auto-update switch.
- OTA checks on every app open/foreground and periodically while active. When a
  newer release exists, the update dialog appears without a manual check.
- APK downloads stream directly over HTTPS into `filesDir/updates` with progress,
  size, SHA-256, and signature checks. Do not reintroduce DownloadManager, which
  could sit at 0% on some devices.
- The update popup owns the download, progress, verification, and install flow;
  starting an update must not navigate away from the current screen.

## Artifacts

- Copy releases to `ALTOMEDIA/apk/` and `ALTOMEDIA/aab/`
- Update `ALTOMEDIA/CHECKSUMS.txt`
- Publish `ALTOMEDIA/version.json` with `version_code`, `apk_file`, `apk_url`, `sha256`,
  and `size_bytes`. Keep `ota/manifest.json` in sync for compatibility.
- OTA uses DownloadManager; hash and signing certificate must match the installed app.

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
- Shared Compose components live in `ui/components/Components.kt`.
- UI style: navy-charcoal dark surfaces, thin borders, blue accent, compact rows,
  white document previews, minimal glass/elevation. Follow the ALTOPRINT showcase
  reference for screen composition. Keep existing Indonesian copy.
- Screens must never show fake USB/scan/print results; disabled states are preferred.
- Do not reintroduce copyrighted/GPL driver code.
