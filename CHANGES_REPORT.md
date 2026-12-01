# SnapVault — Complete Changes Report (v1.0.0 → v2.2.0)

> **Purpose:** Complete chronological and architectural change report for **SnapVault** (`com.snapvault.app`) from **v1.0.0** through **v2.2.0** (`HEAD b78b129`), formatted so you can paste or upload it directly to Gemini to keep project context completely up to date.

---

## 1. Current Project Snapshot

| Property | Value |
| :--- | :--- |
| **App Name** | SnapVault |
| **Package / Application ID** | `com.snapvault.app` |
| **Repository** | `https://github.com/dhirendrabhatta29-lab/SnapVault` (`main`) |
| **Current Version** | `2.2.0` (`versionCode = 7`) |
| **Latest Commit (`HEAD`)** | `b78b129` (2026-12-01) |
| **SDK Targets** | `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, Java 17 |
| **Room Database** | Version `4` (`snapvault.db`, migrations `1→2`, `2→3`, `1→3`, `3→4`) |
| **UI Stack** | Jetpack Compose (BOM `2024.12.01`), Material 3, Haze `1.5.4`, Coil `2.7.0` |
| **Networking & AI** | Retrofit `2.11.0`, OkHttp `4.12.0`, Gson, Gemini API (`3.x` / `2.5`), TMDb API v3 |
| **Background & Storage** | WorkManager `2.10.0` (`ContentUriTrigger` + periodic), MediaStore, `CalendarContract` |
| **Release Build Config** | `isMinifyEnabled = true`, `isShrinkResources = true`, R8 + `proguard-rules.pro` |

---

## 2. Chronological Version Evolution (v1.0.0 → v2.2.0)

### **v1.0.0 — Initial Release** (`2abfae3`, `d896316`, `afd6340` · 2026-11-28)
- Built the initial Jetpack Compose + Material 3 Android app with a single-activity setup (`MainActivity.kt`) and unified `SnapVaultViewModel` + `SnapVaultRepository`.
- Implemented **Room database (`v1`)** with 5 core entities (`ScreenshotEntity`, `MovieEntity`, `ListItemEntity`, `CalendarEventEntity`, `SavedLinkEntity`) so extracted knowledge survives screenshot deletion.
- Added **MediaStore screenshot scanning** (`MediaStoreScanner.kt`), **Gemini multimodal screenshot analysis** (`GeminiApiService.kt`), **TMDb movie search/poster enrichment** (`TmdbApiService.kt`), **OpenGraph link metadata fetching** (`LinkMetadataFetcher.kt`), **Android device calendar syncing** (`CalendarHelper.kt`), and **WorkManager background scanning** (`ScreenshotScanWorker.kt`).
- Created core screens: `HomeScreen`, `ScreenshotsScreen`, `CleanerScreen`, `LinksScreen`, and `SettingsScreen`, plus `ApiKeyStore` (`SharedPreferences`) and `Theme.kt`.

---

### **v1.1.0 — Dark Mode Contrast, Swipe-to-Trash, Photo Picker & Gemini 3.x** (`b1eea2b` · 2026-11-28)
- **Dark Mode Contrast Fix:** Fixed low-contrast dark-on-dark typography by explicitly providing `LocalContentColor` inside `SnapVaultBackdrop`, `Scaffold`, and `snapCardColors()`.
- **Edge-to-Edge System Bars:** Enabled full `enableEdgeToEdge()` light/dark status & navigation bar icon contrast.
- **Swipe-to-Trash & Silent Trash:** Switched Cleaner deletions from permanent deletion to `MediaStore.createTrashRequest` (30-day Trash safety net) and added Silent Trash Access shortcuts in Cleaner & Settings.
- **Gemini 3.x Model Presets & Rescan:** Added Gemini 3.x model selection presets in Settings and a **Rescan All** option to re-analyze screenshots.
- **Android 14+ Media Permissions:** Added `READ_MEDIA_VISUAL_USER_SELECTED` handling alongside a fallback **Photo Picker** (`PickMultipleVisualMedia`) import flow.
- **Documentation & Branding:** Added `CHANGELOG.md` and the initial 2026 abstract spatial adaptive icon.

---

### **v1.2.0 — Content-First Minimal Redesign & Release Signing** (`6555c77`, `b476ea3` · 2026-11-28)
- **Minimal Home Redesign:** Removed clutter/stat cards from Home, added `PullToRefreshBox`, a clean `"SnapVault"` header, and borderless tonal filter pills.
- **Settings Consolidation:** Moved library management & scan actions into `SettingsScreen`.
- **Theme & Build:** Added Expressive / Liquid Glass theme refinements and configured optional `keystore.properties` release signing plus initial ProGuard rules in `app/build.gradle.kts`.

---

### **v1.3.0 — Split Home, Gallery Trashed Sheet, Link Auto-Sync & 3-Card Icon** (`d722091` · 2026-11-28 · `versionCode = 3`)
- **Split Home Layout:** 3-column Movies grid on top with Shopping/To-Dos/Events lists docked below.
- **Gallery Trashed Folder:** Added a **Trashed** bottom sheet in `ScreenshotsScreen` to inspect recently trashed screenshots.
- **Automatic Link Syncing:** Automatically analyzed unanalyzed `SavedLinkEntity` records during screenshot scan cycles.
- **App Icon:** Introduced the custom layered 3-card adaptive icon.

---

### **v1.4.0 — Direct Share Priority Shortcut, Per-Link Sync & Watch Next Carousel** (`90ec4e5` · 2026-11-28 · `versionCode = 4`)
- **Direct Share Target:** Added `ShareShortcutHelper.kt` and `res/xml/shortcuts.xml` so **Save to SnapVault** appears in the Android system Share Sheet Direct Share row.
- **Per-Link Analysis:** Added individual **Sync Now** / **Analyze Now** buttons on unanalyzed link cards in `LinksScreen` (`analyzeSingleLink`).
- **Watch Next Spotlight:** Added a swipeable Watch Next carousel at the top of `HomeScreen`.

---

### **v2.0.0 — Series & Anime Enrichment, Custom Folders, Deep Reel Inspection & Instant Watcher** (`d36d8b5` · 2026-11-28 · `versionCode = 5`)
- **Series & Anime Enrichment:** Added `AniListApiService` and TMDb TV search/details (`/3/search/tv`, `/3/tv/{id}`), migrating Room to `v2` (`MIGRATION_1_2`) with `mediaType`, `genresCsv`, and `runtimeOrEpisodes` on `MovieEntity`.
- **Shared-Element Media Detail:** Added `MediaDetailScreen` using `SharedTransitionLayout`.
- **Custom Scan Folders:** Added `listDeviceImageFolders()` in `MediaStoreScanner` and a **Folders to Scan** selector in `SettingsScreen`.
- **Deep Link & Reel Analysis (`ReelWebViewExtractor.kt`):** Added two-tier link extraction:
  - Tier 1: YouTube & TikTok oEmbed + short-link redirect resolution + thumbnail Base64 download.
  - Tier 2: Offscreen `WebView` DOM metadata + visual JPEG snapshot capture using shared `CookieManager` cookies (supporting Instagram Reels login).
- **Instant Screenshot Watcher:** Added WorkManager `ContentUriTrigger` monitoring so new screenshots can be queued automatically.
- **Immersive Cleaner:** Expanded `CleanerScreen` swipe cards to full height.

---

### **v2.1.0 — Unified Full-Screen Home, Gallery Header Trashed, Link Chips & Instagram Login Dialog** (`ace9186` · 2026-11-28 · `versionCode = 6`)
- **Unified Full-Screen Home:** Simplified `HomeScreen` with top category pills.
- **Gallery Header Trashed Button:** Moved the Trashed folder trigger to the `ScreenshotsScreen` header.
- **Links Category Chips:** Added `SnapCategory` / platform filter chips in `LinksScreen`.
- **Instagram Login Fix:** Upgraded `InstagramLoginDialog` to a full-screen `WebView` login flow with live `sessionid` cookie detection.

---

### **v2.2.0 — Radar Discovery, Lists & Events Showcase, Live Haze Glass UI, TMDb Cast Sheet & Performance/Polish Patches** (`5b453c2` → `b78b129` · 2026-12-01 · `versionCode = 7`)

#### A. Major Feature & UI Overhaul (`5b453c2`)
1. **6-Tab Floating Navigation Dock:**
   - Restructured top-level navigation to **`Home` · `Radar` · `Lists` · `Gallery` · `Cleaner` · `Links`** (plus `Settings` pushed from Home).
   - Replaced `MediaDetailScreen`, `AniListApiService`, `ShareShortcutHelper`, and `SettingsDialog` with streamlined v2.2.0 components.
2. **Cinejoy-Inspired `HomeScreen` + Live TMDb Cast & Synopsis Sheet (`TmdbApiService.kt`, `HomeScreen.kt`):**
   - Hero **Watch Next** `HorizontalPager` paired with a 2-column **All Movies** grid.
   - Tapping **any** movie or TV show (from *Watch Next* or *All Movies*) opens a full `ModalBottomSheet` (`TmdbMovieDetailsBottomSheet`) powered by live TMDb `/3/movie/{id}?append_to_response=credits` and `/3/tv/{id}?append_to_response=credits`:
     - Displays backdrop banner, poster, title, tagline, release year, runtime / seasons, rating badge, status, genres, director/creator, **full TMDb Synopsis** (completely replacing the old Gemini `"From screenshot/link..."` extraction text), and a horizontal **Cast** carousel with circular `w185` actor portraits and character names.
     - Includes **Watched / Watch Next** toggle and **Remove from Library** actions.
   - Removed `"Pull to reshuffle"` and `"Powered by TMDb"` labels; replaced the Home settings chip with an icon-only Settings button.
3. **New `RadarScreen.kt`:**
   - Added a genre-grouped movie & TV discovery feed from TMDb (`Action`, `Adventure`, `Comedy`, `Crime`, `Drama`, `Horror`, `Mystery`, `Romance`, `Sci-Fi`, `Thriller`) with one-tap **Add to Watchlist** and live Haze-blurred genre pills + refresh pill.
4. **New Dedicated `ListsScreen.kt` (Shopping, To-Dos, Calendar Events):**
   - Moved **Shopping**, **To-Dos**, and **Calendar Events** into a dedicated bottom-nav tab with a floating `+ Add` pill and `Shopping | To-Dos | Events` segmented tabs.
   - Redesigned Shopping items into **`ShoppingShowcaseCard`**: `112.dp` rounded product image on the left (tap to open full-screen zoom `Dialog`), title/price pill/details on the right, and a clean `X` delete button top-right (removing the overlapping check button).
   - Hardened `CalendarHelper.kt` device calendar sync (`CalendarContract.Events` write + system calendar fallback).
5. **Global Active-Poster Blur & `Haze` Live Glass (`MainActivity.kt`, `CommonComponents.kt`):**
   - Added `dev.chrisbanes.haze:haze:1.5.4`.
   - Extended the active Watch Next poster ambient blur across **all** screens (not just Home) with a vibrant `ColorMatrix` boost and balanced gradient scrim.
   - Applied real-time `hazeEffect` backdrop blur to the floating bottom navigation dock (`SlimIconBottomDock`), Radar pills, Lists pills, and Links pills.
6. **Hardened Share Sheet & Scaled 3-Card App Icon:**
   - Added `filesDir/shared_imports/` copying in `SnapVaultRepository` so shared URI permissions (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`, `ClipData`) never expire before analysis.
   - Replaced launcher icons with a unified 3-card icon (`0.70` scale around `(256, 256)`) in `ic_launcher_foreground.xml` / `ic_launcher_monochrome.xml`.
   - Removed `"Swipe left to free space..."` banner from `CleanerScreen.kt`.

#### B. Zero-Prompt Global Deletion, Persistent Shopping Image Cache & Smooth Transitions (`c7929be`)
- **Zero-Prompt Global Silent Deletion (`AndroidManifest.xml`, `MediaStoreScanner.kt`, `CleanerScreen.kt`, `SettingsScreen.kt`):**
  - Declared `MANAGE_MEDIA` and `MANAGE_EXTERNAL_STORAGE`.
  - Updated `MediaStoreScanner.createDeleteRequestOrDeleteDirectly` to delete silently via `contentResolver.delete` (with direct `File.delete()` + `MediaScannerConnection` fallback) whenever global permission (`MediaStore.canManageMedia` or `Environment.isExternalStorageManager()`) is granted, falling back to `MediaStore.createDeleteRequest` only if ungranted.
  - Added `hasGlobalDeletePermission()`, `launchGlobalDeletePermissionSettings()`, an `Allow` card in `CleanerScreen` (auto-dismissed on `ON_RESUME`), and a `Silent File Deletion` status row in `SettingsScreen`.
- **Persistent Shopping Product Image Cache (`SnapVaultDatabase.kt` v4, `Entities.kt`, `Daos.kt`, `SnapVaultRepository.kt`, `SnapVaultViewModel.kt`):**
  - Upgraded Room to `version = 4` (`MIGRATION_3_4` adding `ListItemEntity.imageUrl`).
  - Added `cacheShoppingImageLocally()` saving SHA-256 deduplicated compressed JPEGs to `filesDir/shopping_images/` from both local screenshot URIs and remote `http(s)://` OpenGraph link thumbnails.
  - Added `backfillShoppingImages()` on startup/sync and `ensureShoppingImagesCachedForScreenshot()` prior to file deletion in Cleaner so Shopping photos remain permanently visible even after screenshots are deleted.
- **Smooth Page & Tab Transitions (`MainActivity.kt`, `ListsScreen.kt`):**
  - Added direction-aware `AnimatedContent` parallax slide + fade transitions (`FastOutSlowInEasing`) between main screens and `ListsScreen` sub-tabs, plus `AnimatedVisibility` for the bottom dock.

#### C. R8 Release Build Optimization (`eef211c`)
- Enabled `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds in `app/build.gradle.kts`.
- Updated `proguard-rules.pro` (Retrofit, OkHttp, Gson, Room, Coil, Haze, Coroutines keep rules) and allocated 4 GB Gradle JVM heap (`org.gradle.jvmargs=-Xmx4096m`) in `gradle.properties`.

#### D. 120Hz Scrolling & Jitter Fix (`b46de7e`)
- **120Hz Peak Frame Rate Voting (`MainActivity.kt`):** Set `requestedFrameRate = 120f` (Android 15 / API 35+) on `AndroidComposeView` and opted into high-refresh display mode so flinging/scrolling runs smoothly at 120Hz instead of dropping to 60Hz.
- **Zero-Allocation Bottom Dock Animation (`MainActivity.kt`):** Moved `SlimIconBottomDock` show/hide motion into `Modifier.graphicsLayer { translationY = ... }` and skipped `hazeEffect` when offscreen.
- **HomeScreen & Backdrop Optimization (`HomeScreen.kt`, `CommonComponents.kt`, `SnapVaultApp.kt`):**
  - Added stable `key` and `contentType` to all `HomeScreen` `LazyVerticalGrid` items.
  - Hoisted `snapCardColors()`, `snapCardBorder()`, and `LocalContext` outside grid item builders.
  - Flattened `MovieGridPosterCard` into a single `Box` + `Modifier.drawWithCache`, moved `CinejoyWatchNextPager` scale transforms into `graphicsLayer`, and isolated pager dot state.
  - Configured global Coil `ImageLoaderFactory` (`allowRgb565(true)`, 25% memory cache, 128 MB disk cache) with bounded poster request sizes (`360x540` grid, `720x1080` pager) and cached gradients (`drawWithCache`) in `SnapVaultBackdrop`.

#### E. Single-Layer Blur Pills & Header Spacing Fix (`1210540`)
- Fixed double-layer blur halos on `RadarScreen` and `ListsScreen` pills by replacing `Surface(onClick = ...)` (whose `minimumInteractiveComponentSize()` expanded bounds past the visual outline) with single-layer `Box` controls (`clip` → `hazeEffect` → `border` → `clickable`).
- Adjusted top `LazyColumn` / `LazyVerticalGrid` `contentPadding` (`124.dp` in `RadarScreen`, `132.dp` in `ListsScreen`) so items never overlap floating header pills.

#### F. Links Re-Analysis, Instagram Sign-In & YouTube/TikTok Analyzers (`3f66d65`)
- **Restored `ReelWebViewExtractor.kt` & Per-Link Re-Analysis:**
  - Restored Tier 1 (TikTok/YouTube oEmbed + short-link redirect resolution + Base64 thumbnail download) and Tier 2 (offscreen `WebView` DOM + JPEG snapshot with `CookieManager` cookies).
  - Added `SnapVaultRepository.analyzeSingleLink()`, multimodal `callGeminiTextOnly(..., visualSnapshotBase64)`, and `SnapVaultViewModel.syncLink(link)` + `syncingLinkId`.
- **Upgraded `LinksScreen.kt`:**
  - Added per-card **Re-analyze** / **Analyze Now** buttons (with loading spinner) and converted header `+ Add` and platform filter chips (`All`, `Instagram`, `TikTok`, `YouTube`, `X`, `Web`) to single-layer floating Haze blur pills over the `.hazeSource` list.
- **Restored Settings Analyzers (`SettingsScreen.kt`):**
  - Added **Instagram & Link Analyzers** section featuring **Sign in to Instagram (for Reels)** (opening full-screen `InstagramLoginDialog` with live `sessionid=` detection and `Connected` indicator) and **YouTube & TikTok Link Analyzers** active status row.

#### G. Live-Updating Balanced Darker Blur (`b78b129` — Current `HEAD`)
- Tuned `snapBlurStyle()` in `CommonComponents.kt` to `HazeTint(Color.Black.copy(alpha = 0.28f))` (dark mode) / `Color.Black.copy(alpha = 0.14f)` (light mode) over `24.dp` blur radius so every blurred pill, dock, and button dynamically adapts to bright background poster colors while remaining a shade darker for crisp readability.
- Wired live `.hazeEffect(state = hazeState)` across:
  - `HomeScreen` floating Settings button
  - `CleanerScreen` controls (`Allow`, `Undo`, `Delete`, `Keep`)
  - `MinimalScanToast` in `MainActivity`
  - `SettingsScreen` buttons and analyzer rows
  - Floating bottom dock, `RadarScreen`, `ListsScreen`, `LinksScreen`, and `ScreenshotsScreen`
- Updated `snapCardColors()`, `snapDarkControlSurfaceColor()`, `snapDarkTonalButtonColors()`, and `snapMenuSurfaceColor()` in `Theme.kt` for cohesive dark-tinted translucency on cards, dialogs, menus, and bottom sheets.

---

## 3. Current Architecture & File Map

| Layer | Key Files | Responsibility |
| :--- | :--- | :--- |
| **App / Entry** | `SnapVaultApp.kt`, `MainActivity.kt`, `AndroidManifest.xml` | Coil `ImageLoaderFactory`, notification channels, global `HazeState`, 120Hz frame-rate voting, Share Sheet ingestion, smooth `AnimatedContent` routing, `SlimIconBottomDock` |
| **Local Data (Room v4)** | `Entities.kt`, `Daos.kt`, `SnapVaultDatabase.kt`, `ApiKeyStore.kt` | 5 Room tables (`screenshots`, `movies`, `list_items`, `calendar_events`, `saved_links`), migrations `1→2`, `2→3`, `1→3`, `3→4`, API keys & folder preferences |
| **Remote & Extractors** | `GeminiApiService.kt`, `TmdbApiService.kt`, `LinkMetadataFetcher.kt`, `ReelWebViewExtractor.kt` | Gemini multimodal screenshot & link extraction, TMDb search/discover/`credits` APIs, OpenGraph HTML parser, TikTok/YouTube oEmbed & authenticated Instagram `WebView` extractor |
| **Device Integrations** | `MediaStoreScanner.kt`, `CalendarHelper.kt`, `ScreenshotScanWorker.kt` | MediaStore folder filtering, silent global delete (`MANAGE_MEDIA`/`MANAGE_EXTERNAL_STORAGE`) + Trash fallback, `CalendarContract` sync, WorkManager `ContentUriTrigger` |
| **Repository & VM** | `SnapVaultRepository.kt`, `SnapVaultViewModel.kt` | Unified ingestion pipeline, SHA-256 `filesDir/shopping_images/` & `filesDir/shared_imports/` caches, live TMDb details/cast fetching, link re-analysis, Radar feed, Cleaner actions |
| **UI Screens & Theme** | `HomeScreen.kt`, `RadarScreen.kt`, `ListsScreen.kt`, `ScreenshotsScreen.kt`, `CleanerScreen.kt`, `LinksScreen.kt`, `SettingsScreen.kt`, `CommonComponents.kt`, `Theme.kt` | All 6 main screens + Settings, live Haze backdrop blur components, TMDb movie/TV bottom sheet, Shopping Showcase + zoom viewer, Instagram WebView sign-in |

---

## 4. Complete Git Commit Log (v1.0.0 → `HEAD`)

| Commit | Date | Summary |
| :--- | :--- | :--- |
| `2abfae3` | 2026-11-28 | Initial commit (**v1.0.0**): SnapVault Android app with Gemini 3.x, TMDb, Silent Trash & 2026 adaptive icon |
| `d896316` | 2026-11-28 | Fix compiler, deprecation, and lint warnings |
| `afd6340` | 2026-11-28 | Format `README.md` tables and fix prose typos |
| `b1eea2b` | 2026-11-28 | **v1.1.0**: Fix dark mode contrast, polish UI, add `CHANGELOG` and updated screenshots |
| `6555c77` | 2026-11-28 | **v1.2.0**: Redesign UI for content-first minimalism |
| `b476ea3` | 2026-11-28 | Enable R8 minification and optional `keystore.properties` release signing |
| `d722091` | 2026-11-28 | **v1.3.0**: Layered 3-card icon, link sync, split Home & Gallery Trashed sheet |
| `90ec4e5` | 2026-11-28 | **v1.4.0**: Direct Share shortcut, per-link sync & Watch Next spotlight |
| `d36d8b5` | 2026-11-28 | **v2.0.0**: Series & Anime APIs, shared-element detail, custom scan folders, deep Reel/TikTok inspection & immersive Cleaner |
| `ace9186` | 2026-11-28 | **v2.1.0**: Full-screen unified Home, Gallery header Trashed button, Links category chips & Instagram WebView fix |
| `5b453c2` | 2026-12-01 | **v2.2.0**: Radar discovery, Lists & Events with Shopping Showcase, Haze live blur, TMDb Synopsis & Cast, global poster blur & scaled 3-card icon |
| `c7929be` | 2026-12-01 | Add global silent file deletion, persistent shopping image cache & smooth page transitions |
| `eef211c` | 2026-12-01 | Enable R8 minification, resource shrinking & 4GB Gradle heap for release APKs |
| `b46de7e` | 2026-12-01 | Eliminate `HomeScreen` scrolling jitter and enable 120Hz frame rate voting |
| `1210540` | 2026-12-01 | Remove double-layer blur halos on Radar & Lists pills and fix header overlap |
| `3f66d65` | 2026-12-01 | Restore link re-analysis, Instagram sign-in, YouTube/TikTok analyzers, and darker blur controls |
| `b78b129` | 2026-12-01 | Tune live-updating balanced darker blur across all screens and controls |
