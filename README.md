# SnapVault (Android)

**AI-powered screenshot, photo & shared-link organizer for Android — built with Jetpack Compose, Material 3, Haze live backdrop blur, Google Gemini, and TMDb.**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Gemini API](https://img.shields.io/badge/AI-Google%20Gemini-8E75B2?logo=googlegemini&logoColor=white)](https://ai.google.dev)
[![TMDb](https://img.shields.io/badge/Movies-TMDb%20API-01B4E4)](https://www.themoviedb.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

SnapVault uses the **Google Gemini API** and **TMDb API** to read your screenshots, imported photos, and shared links; sort them automatically; build a poster-rich **Movie & TV Library**, **Radar Discovery feed**, **Shopping Showcase**, **To-Do List**, and **Calendar Events**; let you clean images Tinder-style via **silent Move-to-Trash** without losing any extracted data; and surface everything over a dynamic, brightly blurred poster backdrop with live-blur glass controls.

---

## Features

### 1. Home — Watch Next Spotlight, Global Ambient Blur & TMDb Detail Sheet
- **Dynamic Full-App Poster Blur**: The currently previewed **Watch Next** movie artwork powers a vivid, brightness-boosted blurred backdrop shared seamlessly across every screen in the app.
- **Minimal Top Header & Pull-to-Refresh**: Clean `"SnapVault"` header with a bold borderless Settings icon and pull-down-to-refresh (`PullToRefreshBox`) to scan new screenshots and sync unanalyzed links.
- **Watch Next Carousel & All Movies Grid**: Shuffling hero spotlight above the **All Movies** 2-column poster grid enriched with TMDb posters, ratings, and release years.
- **Live TMDb Details & Cast Sheet**: Tap any poster to open a full bottom sheet displaying TMDb backdrop art, tagline, runtime/seasons, genres, status, **Director / Creator**, full **Synopsis**, and a horizontal **Cast** carousel with actor portraits and character names.

### 2. Radar — Live-Blur Genre Discovery
- **Floating Live-Blur Genre Pills**: Filter recommendations (`All`, `Action`, `Adventure`, `Comedy`, `Crime`, `Drama`, `Horror`, `Mystery`, `Romance`, `Sci-Fi`, `Thriller`) and refresh suggestions using real-time Haze backdrop-blurred glass chips (`dev.chrisbanes.haze:haze:1.5.4`).
- **One-Tap Save**: Add discovered movies and series straight to your Home library or inspect full metadata.

### 3. Lists & Events — Shopping Showcase, To-Dos & Calendar Sync
- **Floating Live-Blur Controls**: Switch smoothly between **Shopping**, **To-Dos**, and **Events** using a frosted live-blur segmented pill bar with animated sub-tab transitions, plus a matching `+ Add` blur pill.
- **Persistent Shopping Showcase Cards**: Automatically attaches and permanently caches product imagery (`filesDir/shopping_images/`) from source screenshots or shared link OpenGraph thumbnails to large left-aligned preview cards (tap any image for a full-screen preview) so product pictures stay intact even after screenshots are deleted.
- **Device Calendar Integration**: Dates and events detected by Gemini (with relative date resolution) sync directly to your Android device calendar via `CalendarContract.Events` (with a system Calendar insert fallback).

### 4. Gallery — Searchable Visual Vault & Trashed Folder
- Scans your device's Screenshots and selected folders via `MediaStore` and categorizes items into `Movies`, `Shopping`, `Chats`, `To-Dos`, `Events`, `Links`, and `Other`.
- **Import Any Photo**: Pick up to 20 camera photos, posters, receipts, or downloads via Android's Photo Picker (`PickMultipleVisualMedia`) for instant Gemini + TMDb extraction.
- **Full-Text Search & Trashed Sheet**: Search across Gemini summaries, OCR text, tags, and filenames while keeping trashed photos neatly tucked in the header **Trashed** folder sheet.

### 5. Tinder-Style Cleaner — Zero-Prompt Silent Delete
- **Swipe Right** to keep an image in your gallery (with one-tap Undo).
- **Swipe Left** to delete the screenshot file from device storage. When **Media Management** (`MANAGE_MEDIA`) or **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) is granted once via the in-app Cleaner or Settings prompt, deletion happens silently with **no per-file confirmation popups**.
- **Decoupled Persistence**: Deleting a screenshot updates `isFileDeleted = 1` in Room while keeping all extracted movies, cached shopping product pictures, to-dos, and calendar events permanently saved.

### 6. Links Vault, Direct Share & Unified App Icon
- **Direct Share Priority**: Registered via `shortcuts.xml` (`ShortcutManagerCompat`) and `ACTION_SEND` / `ACTION_SEND_MULTIPLE` (`text/*`, `image/*`, `ClipData` fallback) with persistent local image storage (`filesDir/shared_imports/`).
- **Unified 3-Card Adaptive Icon**: Custom 3-card stacked icon safely scaled (`0.70`) for circular, squircle, and Material You monochrome launchers and Android Share Sheet rows without corner clipping.
- **Per-Link Sync**: Re-fetch OpenGraph metadata and run Gemini extraction on demand for Instagram, TikTok, YouTube, X, or web links.

### 7. Settings — API Verification, Scan Folders, Themes & WorkManager
- **Live API Key Verification**: Validates Gemini keys against active Flash models and TMDb v3/v4 credentials via `/3/authentication` with live verification badges.
- **Custom Folders & Background Auto-Scan**: Select device folders to scan and schedule periodic `WorkManager` background syncs (`15m` / `1h` / `6h`).
- **Themes**: Switch between **Material 3 Expressive**, **Liquid Glass**, and **Classic Clean**, plus **System / Light / Dark** modes.

---

## Screenshots

| Home | Movie Details (TMDb Synopsis & Cast) | Radar | Lists & Events (Shopping Showcase) |
| :---: | :---: | :---: | :---: |
| ![Home Screen](docs/screenshots/home.png) | ![Movie Detail Sheet](docs/screenshots/movie_detail.png) | ![Radar Screen](docs/screenshots/radar.png) | ![Lists Screen](docs/screenshots/lists.png) |

| Gallery | Cleaner | Links Vault | Settings |
| :---: | :---: | :---: | :---: |
| ![Gallery Screen](docs/screenshots/gallery.png) | ![Cleaner Screen](docs/screenshots/cleaner.png) | ![Links Screen](docs/screenshots/links.png) | ![Settings Screen](docs/screenshots/settings.png) |

---

## Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **UI & Design** | Jetpack Compose, Material 3, Material Icons Extended, **Haze (`1.5.4`)** live backdrop blur, Adaptive Icons (monochrome support) |
| **State & Lifecycle** | `ViewModel`, `StateFlow`, `lifecycle-runtime-compose`, Kotlin Coroutines |
| **Local Persistence** | Room (`2.6.1`, DB `version = 4` with migrations `1->2`, `2->3`, `1->3`, `3->4`) with KSP (`ScreenshotEntity`, `MovieEntity`, `ListItemEntity`, `CalendarEventEntity`, `SavedLinkEntity`) |
| **AI & Metadata APIs** | Retrofit `2.11.0`, OkHttp `4.12.0`, Gson — Google Gemini `v1beta` (`generateContent` + structured JSON schema) & TMDb `/3/` (`search`, `movie/{id}`, `tv/{id}` + `credits`) |
| **Media & Storage** | Android `MediaStore`, `PickMultipleVisualMedia`, `IS_TRASHED` / `createTrashRequest`, `filesDir/shared_imports/`, OpenGraph HTML fetcher |
| **Background Work** | AndroidX `WorkManager` (`2.10.0`) |
| **Image Loading** | Coil Compose (`2.7.0`) |

### Project Structure

```text
app/src/main/
├── AndroidManifest.xml                  # Permissions, text/* & image/* Share Sheet intents, adaptive icon
├── java/com/snapvault/app/
│   ├── MainActivity.kt                  # Edge-to-edge UI, global poster blur + Haze layers, Share Sheet & Photo Picker
│   ├── SnapVaultApp.kt                  # DI container, WorkManager setup & Direct Share shortcuts
│   ├── data/
│   │   ├── local/                       # Room entities (v4), DAOs, migrations & ApiKeyStore prefs
│   │   ├── remote/                      # GeminiApiService, TmdbApiService (details + credits), LinkMetadataFetcher
│   │   ├── repository/                  # SnapVaultRepository, MediaStoreScanner, CalendarHelper
│   │   └── worker/                      # ScreenshotScanWorker & AutoScanScheduler
│   └── ui/
│       ├── components/                  # Shared Haze blur helpers (snapBlurStyle/Border) & Silent Trash permissions
│       ├── screens/                     # Home, Radar, Lists, Screenshots, Cleaner, Links, Settings
│       ├── theme/                       # Material 3 Expressive, Liquid Glass & Classic themes
│       └── viewmodel/                   # SnapVaultViewModel & UI state models
└── res/
    ├── drawable/                        # Scaled 3-card adaptive icon foreground, background & monochrome
    ├── mipmap-anydpi-v26/               # Adaptive launcher & round launcher descriptors
    └── xml/shortcuts.xml                # Android Direct Share target definition
```

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2+) or newer with **JDK 17**
- **Android SDK 35** (`minSdk = 26`, `targetSdk = 35`)
- A **Google Gemini API key** from [Google AI Studio](https://aistudio.google.com/docs/get-started)
- *(Optional, recommended for movie details, cast & Radar)* A **TMDb API key or Read Access Token** from [The Movie Database](https://developer.themoviedb.org/docs/getting-started)

### Build & Run
1. **Clone the repository**:
   ```bash
   git clone https://github.com/dhirendrabhatta29-lab/SnapVault.git
   cd SnapVault
   ```
2. **Configure local properties (optional)**:
   Create `local.properties` (gitignored — never committed) with your SDK path and optional keys, or enter keys inside the app's **Settings** screen:
   ```properties
   GEMINI_API_KEY=your_gemini_api_key_here
   TMDB_API_KEY=your_tmdb_v3_api_key_here
   ```
3. **Build or install**:
   ```bash
   ./gradlew app:assembleDebug
   # or install directly to a connected device:
   ./gradlew app:installDebug
   ```

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for the full release history, including `v2.2.0` (Radar discovery, Lists & Events with Shopping Showcase cards, live Haze backdrop blur pills, TMDb synopsis/cast detail sheet, global poster ambient blur, and scaled 3-card Share Sheet icon).

---

## License

SnapVault is distributed under the **MIT License**. See [LICENSE](LICENSE) for full license text.
