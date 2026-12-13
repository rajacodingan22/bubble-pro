# Bubble Pro

Universal Multitasking Experience for Android — floating Bubble Dock, Dynamic Island dengan lirik musik, app drawer, workspace, app pair, dan theme studio.

- Package: `com.projectbubble.pro` (rilis awal) / `com.aistudio.bubblepro.xkmqvr` (build dari repo ini)
- Android 15+ (API 35+) untuk rilis awal; build dari repo ini mendukung API 24+
- Lisensi rilis Play Store: Rp19.900 one-time

Download APK terbaru di tab **Releases**, lalu install di HP (izinkan "install from unknown source" untuk browser/file manager kamu).

## v1.2.1

Update runtime: BubbleRuntimeController baru, system overlay service diperluas (Dynamic Island, edge Bubble Dock, dan floating windows di atas aplikasi lain), notification listener bridge baru, dan konten kartu floating window yang diperbarui — dibangun dan dirilis dari source repo ini.

## Build dari source

Prasyarat: JDK 17, Android SDK platform 36.

1. Clone repo ini, buat `local.properties` berisi `sdk.dir=<path Android SDK Anda>`
2. Generate keystore sesuai `app/build.gradle.kts` (`debug.keystore` alias `androiddebugkey`; untuk release siapkan `my-upload-key.jks` dan env `STORE_PASSWORD`/`KEY_PASSWORD`) — file keystore dan `.env` tidak pernah di-commit
3. Windows: `.\gradlew.bat assembleRelease` — macOS/Linux: `./gradlew assembleRelease`
4. APK hasil build: `app/build/outputs/apk/release/app-release.apk`
