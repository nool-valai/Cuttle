# Cuttle v2

Native Android media downloader built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **WorkManager**, and **Hilt**.

## Architecture & Highlights

- **Aquatic Pop-Art Design System**: Dual-mode theme supporting **Reef Pop** (Light) and **Abyssal Pop** (Dark) with crisp `1.5dp` borders, flat cyan/coral/navy accents, tactile pill-shaped `BubbleButton` composables with spring press physics, and toned-down frosted glass `TransatlanticSurface` containers strictly reserved for floating docks and modal sheets.
- **Hardware-Tier Rendering (`DeviceTier`)**: Detects API 33+ high-RAM devices at startup to enable lightweight AGSL frosted shaders and `RenderEffect` backdrop blur, falling back cleanly to translucent surfaces with crisp borders on older or lower-RAM devices (`minSdk 26`).
- **Adaptive Layout (`WindowSizeClass`)**:
  - **Compact (Phones)**: Single pane with a floating `TransatlanticSurface` bottom navigation dock.
  - **Medium / Expanded (Tablets & Foldables)**: `NavigationRail` + two-pane split (left: URL input & active queue; right: playlists or history).
- **Extraction Architecture (`ExtractorRepository`)**:
  - Primary engine: `yt-dlp` via `youtubedl-android` + FFmpeg for YouTube, TikTok, Instagram, Twitter/X, and Pinterest.
  - Fallback engine: `CarouselFallbackExtractor` for static Pinterest pins and Instagram photo carousels.
  - **Anonymous by default**: An isolated ephemeral WebView cookie-grabber flow is triggered only when an extraction fails due to authentication or age restrictions.
- **Download & History Flows**:
  - Seal-style quick format picker sheet (`Video` / `Audio` / `Image` chips & presets).
  - Playlist Scanner sheet supporting either **Download All** or checkbox selection.
  - Room-backed native history (`downloads`, `playlist_batches`, `auth_cookies`) with platform filters and a **Clear History** dialog that optionally deletes actual media files via `MediaStore`.

## Build

Requires **JDK 17+** (or Android Studio's bundled JBR) and Android SDK **37.1** (`minSdk 26`, `targetSdk 36`).

```bash
./gradlew :app:assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Project Layout

```text
app/src/main/java/app/cuttle/
├── CuttleApp.kt              # HiltApplication + WorkManager HiltWorkerFactory + DeviceTier init
├── MainActivity.kt           # Edge-to-edge host + WindowSizeClass + share-intent ingestion
├── core/
│   ├── device/               # DeviceTier detector
│   ├── database/             # Room database, DAOs, entities, converters
│   ├── datastore/            # User preferences (DataStore)
│   ├── designsystem/         # Reef Pop / Abyssal Pop theme, BubbleButton, TransatlanticSurface, PopChip
│   ├── di/                   # Hilt modules
│   └── media/                # MediaStoreManager
├── data/
│   ├── extractor/            # ExtractorRepository, YtDlpExtractor, CarouselFallbackExtractor, CookieStoreBridge
│   └── download/             # HiltWorker download queue worker
└── feature/
    ├── shell/                # Adaptive Compose navigation shell
    ├── download/             # FormatPickerSheet, PlaylistScannerSheet
    ├── history/              # HistoryPane, ClearHistoryDialog
    └── auth/                 # IsolatedCookieWebView
```
