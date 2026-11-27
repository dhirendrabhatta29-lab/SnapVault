# SnapVault (Android)

**AI-powered screenshot, photo & shared-link organizer for Android — inspired by Pixel Screenshots and Mind Space.**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Gemini API](https://img.shields.io/badge/AI-Google%20Gemini%203.x-8E75B2?logo=googlegemini&logoColor=white)](https://ai.google.dev)
[![TMDb](https://img.shields.io/badge/Movies-TMDb%20API-01B4E4)](https://www.themoviedb.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

SnapVault uses the **Google Gemini API** (with selectable Gemini 3.x Flash models) and **TMDb API** to read your screenshots, imported photos, and shared links; sort them automatically; build a poster-rich **Movie Library**, **Shopping List**, **To-Do List**, and **Calendar Events**; let you clean images Tinder-style via **silent Move-to-Trash** without losing any extracted data; and run battery-friendly background scans with **WorkManager**.

---

## Features

### 1. Home — Content-First Movie Library & Unified Lists
- **Minimal Top Header & Pull-to-Refresh**: Clean `"SnapVault"` header with quick 1-tap refresh and settings icons (plus pull-down-to-refresh via `PullToRefreshBox` to scan new screenshots).
- **TMDb Movie Library**: Starts right at the top — automatically detects movies and TV shows mentioned in screenshots, imported photos, or shared links, and enriches them with posters (`w500`), ratings, release years, and overviews via the TMDb Search API. Tap any poster for a full details bottom sheet and watched toggle.
- **Borderless Pill Tabs & Unified Lists**: Switch cleanly between **Shopping**, **To-Dos**, and **Events** populated automatically from both screenshots/photos and shared links (plus quick `+` manual item entry).

### 2. Gallery — Searchable Visual Vault & Photo Picker Import
- Scans your device's Screenshots folder via `MediaStore` and categorizes items into `Movies`, `Shopping`, `Chats`, `To-Dos`, `Events`, `Links`, and `Other`.
- **Import Any Photo**: Tap the `+` FAB (or **Add Photos** on Home) to pick up to 20 camera photos, posters, receipts, or downloads via Android's Photo Picker (`PickMultipleVisualMedia`) and immediately analyze them with Gemini + TMDb.
- **Full-Text Search**: Search across Gemini summaries, extracted OCR text, tags, and filenames.
- **Data Persists After Cleanup**: Even after an image is trashed in the Cleaner, its AI summary, OCR text, and extracted items remain accessible.

### 3. Tinder-Style Cleaner — Silent Move-to-Trash
- **Swipe Right** to keep an image in your gallery (with one-tap Undo).
- **Swipe Left** to move the image to **Android System Trash** (`IS_TRASHED = 1`) — never permanently deleted.
- **Zero-Popup Silent Trash**: When granted **Media Management** (`MANAGE_MEDIA` on Android 12+) or **All Files Access** (`MANAGE_EXTERNAL_STORAGE` on Android 11+), swipe-left moves images to Trash silently with **no confirmation dialog**. Falls back gracefully to `MediaStore.createTrashRequest` when not granted.
- **Decoupled Persistence**: Trashing an image updates `isFileDeleted = 1` in Room while keeping all extracted movies, shopping items, to-dos, and calendar events permanently saved.

### 4. Links Vault & Android Share Sheet Integration
- Registered as an Android Share Sheet target (`ACTION_SEND` for `text/plain` and `image/*`).
- Share Instagram Reels, TikToks, YouTube videos, X posts, or web articles directly into SnapVault — it fetches OpenGraph metadata, runs Gemini extraction, and adds detected items to your unified data pool.

### 5. Device Calendar Integration
- Dates, deadlines, concerts, releases, and appointments detected by Gemini (with relative date resolution like *"next Friday"*) sync directly to your Android device calendar via `CalendarContract.Events` (or fall back to a pre-filled system calendar intent).

### 6. Settings — Library Actions, Gemini 3.x Models & Themes
- **Library & Actions**: Consolidated controls at the top of Settings to **Scan New Screenshots**, **Import Photos from Device**, or **Rescan All Active Items** (with confirmation dialog).
- **Gemini 3.x Model Selector**: Switch instantly between:
  - `gemini-3.8-flash` (Best quality)
  - `gemini-3.6-flash` (Balanced)
  - `gemini-3.5-flash-lite` (Fast & high volume — default)
  - `gemini-3.1-flash-lite` (Lightweight)
  - `gemini-2.5-flash-lite` (Legacy fallback)
  - Or specify any **Custom** model ID.
- **Live API Key Verification**: Tests your selected Gemini model first (with automatic Flash model discovery/fallback) and validates TMDb v3 API Keys or v4 Read Access Tokens via `/3/authentication`, showing a live **Verified** badge with the active model name.
- **Theming**: Switch between **Material 3 Expressive**, **Liquid Glass** (frosted translucent surfaces with subtle `0.75.dp` rim highlights), and **Classic Clean**, with live mini UI previews and **System / Light / Dark** edge-to-edge mode.
- **Background Auto-Scan**: Toggle periodic background scanning via Android `WorkManager` (`15m` / `1h` / `6h` intervals, network + battery-not-low constraints).

---

## Screenshots

| Home                                        | Gallery                                           | Cleaner                                           |
| :-----------------------------------------: | :-----------------------------------------------: | :-----------------------------------------------: |
| ![Home Screen](docs/screenshots/home.png)   | ![Gallery Screen](docs/screenshots/gallery.png)   | ![Cleaner Screen](docs/screenshots/cleaner.png)   |

| Links Vault                                   | Settings (API & Models)                             | Settings (Trash, Rescan & Themes)                            |
| :-------------------------------------------: | :-------------------------------------------------: | :----------------------------------------------------------: |
| ![Links Screen](docs/screenshots/links.png)   | ![Settings Screen](docs/screenshots/settings.png)   | ![Settings Options](docs/screenshots/settings_options.png)   |

---

## Tech Stack & Architecture

| Layer                  | Technology                                                                                                                  |
| :--------------------- | :-------------------------------------------------------------------------------------------------------------------------- |
| **UI & Design**        | Jetpack Compose, Material 3, Material Icons Extended, Adaptive Icons (with Monochrome Material You support)                 |
| **State & Lifecycle**  | `ViewModel`, `StateFlow`, `lifecycle-runtime-compose`, Kotlin Coroutines                                                    |
| **Local Persistence**  | Room (`2.6.1`) with KSP (`ScreenshotEntity`, `MovieEntity`, `ListItemEntity`, `CalendarEventEntity`, `SavedLinkEntity`)     |
| **AI & Metadata APIs** | Retrofit `2.11.0`, OkHttp `4.12.0`, Gson — Google Gemini `v1beta` (`generateContent` + structured JSON schema) & TMDb `/3/` |
| **Media & Storage**    | Android `MediaStore`, `PickMultipleVisualMedia`, `IS_TRASHED` / `createTrashRequest`, OpenGraph HTML metadata fetcher       |
| **Background Work**    | AndroidX `WorkManager` (`2.10.0`)                                                                                           |
| **Image Loading**      | Coil Compose (`2.7.0`)                                                                                                      |

### Project Structure

```text
app/src/main/
├── AndroidManifest.xml                  # Permissions, Share Sheet intents, adaptive icon
├── java/com/snapvault/app/
│   ├── MainActivity.kt                  # Edge-to-edge UI, Share Sheet & Photo Picker launchers
│   ├── SnapVaultApp.kt                  # Manual DI container & WorkManager setup
│   ├── data/
│   │   ├── local/                       # Room entities, DAOs, database & ApiKeyStore prefs
│   │   ├── remote/                      # GeminiApiService, TmdbApiService, LinkMetadataFetcher
│   │   ├── repository/                  # SnapVaultRepository, MediaStoreScanner, CalendarHelper
│   │   └── worker/                      # ScreenshotScanWorker & AutoScanScheduler
│   └── ui/
│       ├── components/                  # Shared UI components & Silent Trash permission helpers
│       ├── screens/                     # Home, Screenshots, Cleaner, Links, Settings screens
│       ├── theme/                       # Material 3 Expressive, Liquid Glass & Classic themes
│       └── viewmodel/                   # SnapVaultViewModel & UI state models
└── res/
    ├── drawable/                        # 2026 abstract adaptive icon foreground, background & monochrome
    └── mipmap-anydpi-v26/               # Adaptive launcher & round launcher descriptors
```

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2+) or newer with **JDK 17**
- **Android SDK 35** (`minSdk = 26`, `targetSdk = 35`)
- A **Google Gemini API key** from [Google AI Studio](https://aistudio.google.com/docs/get-started)
- *(Optional, recommended for movie posters)* A **TMDb API key or Read Access Token** from [The Movie Database](https://developer.themoviedb.org/docs/getting-started)

### Build & Run
1. **Clone the repository**:
   ```bash
   git clone https://github.com/dhirendrabhatta29-lab/SnapVault.git
   cd SnapVault
   ```
2. **Configure local properties (optional)**:
   Copy `local.properties.example` to `local.properties` (never committed to Git) and optionally pre-fill your keys, or simply enter them inside the app's **Settings** screen:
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
4. **In the app**:
   - Open **Settings** (gear icon on Home), choose your preferred **Gemini Model**, paste your **Gemini** and **TMDb** keys, and tap **Save & Verify**.
   - *(Optional)* Under **Silent Trash & Media Access**, grant **Media Management** or **All Files Access** so swiping left in Cleaner moves images to Trash without confirmation popups.
   - Tap **Scan New Screenshots** or **Add Photos** and grant media + calendar permissions when prompted.

---

## Credits & Acknowledgments

- **Inspiration**: [Google Pixel Screenshots](https://store.google.com/intl/en/ideas/articles/pixel-screenshots/) and Mind Space workflows.
- **AI Extraction**: Powered by the [Google Gemini API](https://ai.google.dev/).
- **Movie Metadata & Posters**: This product uses the [TMDb API](https://www.themoviedb.org/documentation/api) but is not endorsed or certified by TMDb.
- **Open-Source Libraries**:
  - [AndroidX & Jetpack Compose](https://developer.android.com/jetpack/androidx) — Apache License 2.0
  - [AndroidX Room & WorkManager](https://developer.android.com/topic/libraries/architecture) — Apache License 2.0
  - [Kotlin & Kotlinx Coroutines](https://github.com/Kotlin/kotlinx.coroutines) — Apache License 2.0
  - [Retrofit](https://square.github.io/retrofit/) & [OkHttp](https://square.github.io/okhttp/) (Square, Inc.) — Apache License 2.0
  - [Gson](https://github.com/google/gson) (Google LLC) — Apache License 2.0
  - [Coil](https://coil-kt.github.io/coil/) (Coil Contributors) — Apache License 2.0

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for the full release history, including `v1.2.0` (content-first minimal UI redesign, pull-to-refresh Home, consolidated Settings actions) and `v1.1.0` (2026 adaptive icon, Silent Move-to-Trash, Gemini 3.x selector, and Photo Picker import).

---

## License

SnapVault is distributed under the **MIT License**. See [LICENSE](LICENSE) for full license text.
