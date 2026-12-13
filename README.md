# Bubble Pro

Universal Multitasking Experience for Android — floating Bubble Dock, Dynamic Island dengan lirik musik, app drawer, workspace, app pair, dan theme studio.

- Package: `com.projectbubble.pro` (rilis awal) / `com.aistudio.bubblepro.xkmqvr` (build v1.2.0 dari repo ini)
- Android 15+ (API 35+) untuk rilis awal; build v1.2.0 mendukung API 24+
- Lisensi rilis Play Store: Rp19.900 one-time

Download APK terbaru di tab **Releases**, lalu install di HP (izinkan "install from unknown source" untuk browser/file manager kamu).

## v1.2.0 — fitur nyata (bukan mock)

- Floating bubble sistem asli di atas aplikasi lain (`SYSTEM_ALERT_WINDOW` + foreground service), dengan panel berisi aplikasi launcher asli perangkat
- Tile aplikasi membuka aplikasi terinstall sungguhan (freeform bila didukung); kartu in-app dilabeli "preview" karena Android tidak bisa menanam window aplikasi lain
- Statistik perangkat asli: RAM, baterai/charging, dan storage dari sistem
- Izin overlay/accessibility/notification dibaca dari Pengaturan sistem; Privacy Shield memakai `FLAG_SECURE`
- Musik diputar MediaPlayer dari library MediaStore perangkat (fallback: audio generatif bundel)
- Backup menulis file JSON nyata ke storage aplikasi
- Ask Bubbi (Gemini) aktif hanya bila `GEMINI_API_KEY` dikonfigurasi di file `.env` (lihat `.env.example`), jika tidak dinonaktifkan secara eksplisit tanpa jawaban palsu

## Build dari source

Prasyarat: JDK 17, Android SDK platform 36.

1. Clone repo ini, buat `local.properties` berisi `sdk.dir=<path Android SDK Anda>`
2. Generate keystore sesuai `app/build.gradle.kts` (`debug.keystore` alias `androiddebugkey`; untuk release siapkan `my-upload-key.jks` dan env `STORE_PASSWORD`/`KEY_PASSWORD`) — file keystore dan `.env` tidak pernah di-commit
3. Windows: `.\gradlew.bat assembleRelease` — macOS/Linux: `./gradlew assembleRelease`
4. APK hasil build: `app/build/outputs/apk/release/app-release.apk`
