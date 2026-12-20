# Cuttle

A fast, local-first Android media downloader built with Kotlin, Jetpack Compose, and Material 3. Powered by `yt-dlp` and `FFmpeg` with a built-in fallback extractor for static images and carousels.

Part of the **Nool Valai** open-source collective.

---

## Features

- **Multi-Platform Extraction:** Download video, audio, and images from YouTube, TikTok, Instagram, X (Twitter), and Pinterest.
- **Quick Format Picker:** Seal-style bottom sheet for fast video/audio selection, resolution presets, and exact stream picking. Supports direct sharing via the Android Share Sheet (`ACTION_SEND`).
- **Playlist Scanner:** Probe playlists to either download the entire batch or cherry-pick specific items with live selection counts.
- **Image & Carousel Fallback:** Dedicated OkHttp fallback parser for Instagram photo carousels and static Pinterest pins when `yt-dlp` returns no video streams.
- **Anonymous by Default (Optional WebView Auth):** Runs without an account. If a link hits an age-gate, login wall, or rate limit, Cuttle prompts an isolated in-app WebView to export `cookies.txt` to app-private storage and retries automatically.
- **Native Download History:** Backed by Room with search, platform filter chips, and a Clear History dialog that optionally deletes the underlying files via Android `MediaStore`.
- **Adaptive Phone & Tablet UI:** Material 3 with Android 12+ Dynamic Color (plus a cool-slate fallback palette), edge-to-edge insets, bottom navigation on phones, and a Navigation Rail + two-pane split on tablets and foldables.
- **Device-Tier Optimization:** Automatically detects device capabilities at startup to scale download concurrency, progress throttling, and visual effects cleanly across both flagship and lower-RAM devices.
- **In-App `yt-dlp` Updater:** Update `yt-dlp` binaries directly from Settings without waiting for an app release.

---

## Supported Media & Storage Routing

| Media Type | Primary Engine | Android MediaStore Output |
| :--- | :--- | :--- |
| **Video** (MP4 / WebM / MKV) | `youtubedl-android` + `FFmpeg` | `Movies/Cuttle` |
| **Audio** (MP3 / M4A / FLAC) | `youtubedl-android` + `FFmpeg` | `Music/Cuttle` |
| **Images & Carousels** | OkHttp Fallback Extractor | `Pictures/Cuttle` |

---

## Tech Stack

- **Language & UI:** Kotlin 2.4, Jetpack Compose, Material 3, `material3-window-size-class`
- **Architecture:** Clean modular packages, Hilt DI, Coroutines & `StateFlow`
- **Background & Storage:** WorkManager (`dataSync` foreground service), Room (SQLite), DataStore Preferences, Scoped Storage (`MediaStore`)
- **Media & Networking:** `youtubedl-android` (`library` + `ffmpeg`), OkHttp 5, Coil 3, `kotlinx.serialization`
- **SDK Targets:** `minSdk 26` (Android 8.0) · `targetSdk 36` · `compileSdk 37.1`

---

## Project Structure

```text
app/src/main/java/app/cuttle/
├── core/
│   ├── database/        # Room entities, DAOs, and schema exports
│   ├── datastore/       # CuttlePreferences (theme, formats, Wi-Fi, updates)
│   ├── designsystem/    # Material 3 theme, typography, locked radius tokens, empty states
│   ├── device/          # Startup DeviceTier detector
│   ├── di/              # Hilt modules
│   └── media/           # Scoped Storage MediaStoreManager
├── data/
│   ├── download/        # WorkManager DownloadWorker & foreground notifications
│   └── extractor/       # YtDlpExtractor, CarouselFallbackExtractor, CookieStoreBridge
└── feature/
    ├── auth/            # IsolatedCookieWebView & auth recovery dialog
    ├── download/        # FormatPickerSheet, PlaylistScannerSheet, DownloadViewModel
    ├── history/         # HistoryPane, ClearHistoryDialog, HistoryViewModel
    ├── settings/        # SettingsScreen, yt-dlp updater, SettingsViewModel
    └── shell/           # Adaptive CuttleAppShell (Phone & Tablet layouts)
```

---

## Building from Source

### Prerequisites
- Android Studio (with bundled JBR / JDK 17+)
- Android SDK Platform `37.1` (or matching `compileSdk` in `app/build.gradle.kts`)

### Build Debug APK
```bash
git clone [https://github.com/nool-valai/Cuttle.git](https://github.com/nool-valai/Cuttle.git)
cd Cuttle

# macOS / Linux
./gradlew :app:assembleDebug

# Windows (PowerShell)
.\gradlew.bat :app:assembleDebug
```

The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Privacy & Local-First Design

- **Zero telemetry or analytics:** All probing, downloading, and history tracking happen locally on-device.
- **Isolated cookies:** Any cookies exported via the optional WebView are stored strictly in app-private storage (`filesDir/cookies/`), excluded from Android cloud backups, and can be removed per platform or wiped completely in Settings.

---

## License

This project is open source under the [MIT License](LICENSE).
