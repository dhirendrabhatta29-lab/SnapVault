# Changelog

All notable changes to **SnapVault** are documented in this file.

## [2.2.0] - 2026-12-01

### Added
- **Radar Discovery Screen (`RadarScreen`)**: Added a dedicated genre-filterable movie & TV discovery feed (`All`, `Action`, `Adventure`, `Comedy`, `Crime`, `Drama`, `Horror`, `Mystery`, `Romance`, `Sci-Fi`, `Thriller`) backed by TMDb endpoints with floating live-blur genre chips, one-tap refresh, and instant add-to-library support.
- **Dedicated Lists & Events Tab (`ListsScreen`)**: Brought back **Shopping**, **To-Dos**, and **Calendar Events** into a dedicated tab next to Radar with floating live-blur segmented controls, a floating `+ Add` blur pill, and live device calendar sync indicators.
- **Shopping Showcase Cards with Product Images**: Added `imageUrl` (`ListItemEntity`, Room `version = 4` with `MIGRATION_3_4`) and automatic image resolution from source screenshots and OpenGraph link thumbnails, displayed in a large left-thumbnail showcase card layout with full-screen image preview dialog and quick `X` delete action.
- **Rich TMDb Movie & TV Detail Sheet (`HomeScreen`)**: Tapping any movie or series from **Watch Next** or **All Movies** now fetches live TMDb `/3/movie/{id}` or `/3/tv/{id}` (`append_to_response=credits`) details to display backdrop artwork, tagline, runtime/seasons, genres, status, director/creator, full synopsis, and a horizontal **Cast** row with actor portraits and character names (removing Gemini extraction source text).
- **Global Dynamic Poster Ambient Blur (`MainActivity`)**: Extended the active Watch Next movie artwork blur across **all screens** (`Home`, `Radar`, `Lists & Events`, `Gallery`, `Cleaner`, `Links`, `Settings`) with boosted brightness/saturation `ColorMatrix` and a lighter scrim so every page shares rich, cohesive ambient color.

### Changed
- **Haze Live Backdrop Blur (`dev.chrisbanes.haze:haze:1.5.4`)**: Replaced tinted pill backgrounds on the floating bottom navigation dock, **Lists & Events** header/tabs, and **Radar** refresh/genre chips with true real-time glassmorphism blur (`snapBlurStyle()`, `snapBlurBorder()`), layered cleanly above `.hazeSource` content.
- **Home & Cleaner Visual Polish**:
  - Removed `"Pull to reshuffle"` and `"Powered by TMDb"` labels from `HomeScreen`.
  - Switched the Home Settings action to a clean, bold `Icons.Filled.Settings` icon without a surrounding circle container.
  - Removed the `"Swipe left to free space..."` reassurance banner from `CleanerScreen`.
- **Single Unified 3-Card App Icon (`snapvault_icon.svg`)**: Replaced all generated adaptive launcher icons (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`) exclusively with the custom 3-card stacked logo, scaled to `0.70` inside the safe adaptive zone so circular/squircle masks in the Android Share Sheet and launcher never clip corners.
- **Share Sheet & Calendar Sync Hardening**:
  - Added `ACTION_SEND` (`text/*`, `image/*`), `ACTION_SEND_MULTIPLE` (`image/*`), `ClipData` URI fallback, and persistent local copying (`filesDir/shared_imports/`) in `MainActivity` + `SnapVaultRepository`, plus Direct Share priority via `shortcuts.xml` (`ShortcutManagerCompat`).
  - Improved `CalendarHelper` event insertion and runtime calendar permission synchronization.
- **Persistent Shopping Image Cache**: Cached all shopping product images locally in `filesDir/shopping_images/` (from both device screenshots and link OpenGraph thumbnails, plus automatic startup backfill and pre-delete caching) so product pictures stay visible even after screenshots are deleted in Cleaner.
- **Smooth Page & Sub-Tab Transitions**: Added direction-aware `AnimatedContent` slide + fade transitions across bottom-dock tabs, Settings open/close, dock show/hide, and `ListsScreen` sub-tabs (`Shopping`, `To-Dos`, `Events`).

### Fixed
- **Zero-Prompt Global Silent Deletion**: Added `MANAGE_MEDIA` and `MANAGE_EXTERNAL_STORAGE` support in `AndroidManifest.xml` and `MediaStoreScanner` (plus a 1-tap permission prompt in `CleanerScreen` and live status row in `SettingsScreen`) so swiping left in Cleaner deletes files silently without per-file system confirmation popups.
- **Startup & Migration Stability**: Fixed Room schema migration crashes (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_1_3`, `MIGRATION_3_4`) and `ShoppingShowcaseCard` button overlap by removing the redundant circular select button next to the delete `X` icon.
- **120Hz HomeScreen Scrolling Smoothness Patch (`HomeScreen.kt`, `MainActivity.kt`, `Theme.kt`, `SnapVaultApp.kt`)**:
  - Enabled display peak refresh rate (`120f` / `120Hz` via `View.requestedFrameRate` on Android 15+) on the Compose host view so adaptive-refresh displays stay at 120Hz during flings instead of stepping down to 60Hz/90Hz.
  - Eliminated per-frame `SlimIconBottomDock` recompositions and layout passes by animating `translationY` via `Modifier.graphicsLayer` and skipping off-screen `hazeEffect` blur passes when the dock is hidden.
  - Optimized `HomeScreen` `LazyVerticalGrid` with explicit `key` + `contentType` on all items, hoisted theme/color/context objects, flattened `MovieGridPosterCard` layout nodes (`drawWithCache` bottom scrims), `RGB_565` bounded Coil `ImageRequest`s (`360x540` grid / `720x1080` pager), and draw-phase-only `CinejoyWatchNextPager` scaling (`beyondViewportPageCount = 1` + isolated pager dot indicator).
  - Configured global Coil `ImageLoaderFactory` (`allowRgb565`, 25% memory cache, 128 MB disk cache, `respectCacheHeaders(false)`) and cached `SnapVaultBackdrop` aurora gradients via `Modifier.drawWithCache`.
- **Single-Layer Blur Pills & Top Spacing (`RadarScreen.kt`, `ListsScreen.kt`)**:
  - Replaced clickable `Surface(onClick)` wrappers on `RadarScreen` refresh/genre pills and `ListsScreen` `+ Add` / tab pills with single-layer `Box` containers (`clip(CircleShape)` -> `hazeEffect` -> `border`) so `minimumInteractiveComponentSize()` no longer creates an outer blur halo outside the pill outline.
  - Increased top list `contentPadding` (`124.dp` on Radar, `132.dp` on Lists & Events) so floating blur pills never overlap the first section header or card.
- **Links Manual Re-Analysis, Instagram Sign-In & YouTube/TikTok Analyzers (`ReelWebViewExtractor.kt`, `LinksScreen.kt`, `SettingsScreen.kt`, `SnapVaultRepository.kt`, `SnapVaultViewModel.kt`)**:
  - Restored `ReelWebViewExtractor` supporting TikTok & YouTube oEmbed (with `vt.tiktok.com` / `vm.tiktok.com` / `tiktok.com/t/` / `youtu.be` / `/shorts/` redirect resolution), offscreen `WebView` DOM + JPEG snapshot extraction (`CookieManager` session support), and multimodal Gemini analysis of extracted frames and captions.
  - Restored per-link **Re-analyze** / **Analyze Now** action buttons with live progress spinner (`syncingLinkId`) on every card in `LinksScreen`, plus floating Haze-blurred `+ Add` and platform filter pills (`All`, `Instagram`, `TikTok`, `YouTube`, `X`, `Web`).
  - Restored **Instagram & Link Analyzers** in `SettingsScreen`, including the **Sign in to Instagram (for Reels)** full-screen `InstagramLoginDialog` (`WebView` with live `sessionid=` cookie detection and `Connected` status badge) and active **YouTube & TikTok Link Analyzers** status row.
- **Live-Updating Balanced Darker Blur (`CommonComponents.kt`, `Theme.kt`, `MainActivity.kt`, all screens)**:
  - Tuned `snapBlurStyle()` to apply a subtle translucent dark tint (`Color.Black.copy(alpha = 0.28f)` in dark mode / `0.14f` in light mode) over the `24.dp` live backdrop blur so pills, chips, search bars, and the bottom navigation dock continuously adapt to the brightness and colors behind them while staying just dark enough for crisp text readability.
  - Extended live `.hazeEffect(state = hazeState)` to the floating Settings button in `HomeScreen`, action controls (`Undo`, `Allow`, `Delete`, `Keep`) in `CleanerScreen`, `MinimalScanToast`, and buttons/rows in `SettingsScreen` (`Back`, `Verify`, `Folders to Scan`, `Scan New Screenshots Now`, `Silent File Deletion`, `Sign in to Instagram`, and `YouTube & TikTok Link Analyzers`).
  - Kept cards, dropdowns, dialogs, and modal bottom sheets softly tinted (`snapCardColors()`, `snapDarkControlSurfaceColor()`, `snapMenuSurfaceColor()`) so underlying backdrop colors shine through cleanly.
- **Version Bump**: Updated `versionCode` to `7` and `versionName` to `"2.2.0"`.

## [2.1.0] - 2026-11-28

### Changed
- **Unified Full-Screen Home Layout**: Removed the bottom Lists dock on `HomeScreen` and placed a single unified scrollable pill row (`All`, `Movies`, `Series`, `Anime`, `Shopping`, `To-Dos`, `Events`) at the top so media grids and checklists/events each fill 100% of the screen height, with a quick `+` button in the header for Shopping and To-Dos.
- **Cleaner Gallery Header Trashed Access**: Removed the inline `Trashed` folder card above the photo grid in `ScreenshotsScreen` and moved it to a subtle `DeleteOutline` icon button (with item count badge) in the top `"Gallery"` header row.
- **Category Filter Chips in Links Vault**: Replaced platform-only filters in `LinksScreen` with the same `SnapCategory` filter chips (`All`, `Movies`, `Shopping`, `Chats`, `To-Dos`, `Events`, `Links`, `Other`) with live counts, alongside `CategoryBadge`, platform label, and per-link `Sync Now`.

### Fixed
- **Instagram Sign-In WebView**: Upgraded `InstagramLoginDialog` in `SettingsScreen` to a full-screen `Scaffold` dialog with `imePadding()`, mobile Chrome user-agent (without `; wv`), third-party cookies, `WebChromeClient`, non-HTTP(S) app-link hijack blocking (`instagram://` / `intent://`), reload button, and live `Connected ✓` badge upon `sessionid=` cookie detection.
- **Version Bump**: Updated `versionCode` to `6` and `versionName` to `"2.1.0"`.

## [2.0.0] - 2026-11-28

### Added
- **Series & Anime Library Enrichment**:
  - Integrated keyless **AniList GraphQL API** (`AniListApiService`) for anime metadata (cover art, banners, episode count, studio, rating, AniList URL) with automatic **TMDb TV** fallback.
  - Extended `TmdbApiService` with `/3/search/tv`, `/3/tv/{id}`, and `/3/movie/{id}` details for genres, runtime/seasons/episodes, status, taglines, and external links.
  - Updated `GeminiApiService` structured extraction schema to classify `MOVIE`, `SERIES`, and `ANIME`, and added Room database `MIGRATION_1_2` (`version = 2`).
- **Library Filter Pills & Full-Screen Shared-Element Media Detail**:
  - Added `All`, `Movies`, `Series`, and `Anime` filter pills on `HomeScreen`, kept **Watch Next** strictly unwatched (`!isWatched`), and sorted the library grid alphabetically.
  - Added `MediaDetailScreen` with `SharedTransitionLayout` expand/shrink poster transition, backdrop header, metadata chips, external TMDb/AniList link, watched toggle, delete action, and pull-down-to-dismiss gesture.
- **Custom Folders to Scan**: Added `MediaStoreScanner.listDeviceImageFolders()` and selectable folder chips in `SettingsScreen` so users can choose which device folders are scanned (`Screenshots`, `Pictures`, `Download`, `DCIM`, etc.).
- **Deep Reel, TikTok & YouTube Link Inspection**:
  - Added `ReelWebViewExtractor` with **TikTok & YouTube oEmbed** (including `resolveFinalUrl()` for `vt.tiktok.com` / `vm.tiktok.com` mobile short links) and an offscreen `WebView` DOM + visual JPEG snapshot extractor for Instagram Reels.
  - Updated `SnapVaultRepository` to send extracted link frames + captions multimodally to Gemini.
  - Added an optional **Sign in to Instagram (for Reels)** WebView dialog in `SettingsScreen` and a **Built-in Keyless APIs** status row.
- **Reliable Background Auto-Scan & Diagnostics**:
  - Upgraded `ScreenshotScanWorker` with `MediaStore` `ContentUriTrigger` instant watcher (`armMediaWatcher`), periodic fallback, `runNow()` test trigger, Android 14+ `READ_MEDIA_VISUAL_USER_SELECTED` permission check, and sync telemetry in `SettingsScreen` (Last Sync status, **Test Sync Now**, and **Battery Settings** shortcut).
- **Immersive Unobstructed Cleaner UI**: Redesigned `CleanerScreen` with full-height `ContentScale.Fit` photo viewing, directional edge glow, spring drag physics, haptic feedback, and a top-right info peek sheet.

### Changed
- **Version Bump**: Updated `versionCode` to `5` and `versionName` to `"2.0.0"`.

## [1.4.0] - 2026-11-28

### Added
- **Direct Share Priority Shortcut**: Added `ShareShortcutHelper` and `res/xml/shortcuts.xml` (`SHARE_TARGET`) wired into `SnapVaultApp` and `MainActivity` (`text/*`, `image/*`, and `video/*` `ACTION_SEND` intent filters) so **Save to SnapVault** surfaces directly in the top Direct Share row of Android's system Sharesheet.
- **Per-Link Sync / Analyze Action**: Added **Sync Now** / **Analyze Now** action buttons with live progress indicator (`syncingLinkId`) on every saved link card in `LinksScreen`, backed by `SnapVaultRepository.analyzeSingleLink()` and `SnapVaultViewModel.syncLink()`.
- **Watch Next Spotlight Carousel**: Updated `HomeScreen` with a shuffling **Watch Next** featured hero poster row at the top above the **All Movies** 3-column grid.

### Changed
- **Version Bump**: Updated `versionCode` to `4` and `versionName` to `"1.4.0"`.

## [1.3.0] - 2026-11-28

### Added
- **Layered 3-Card Adaptive App Icon**: Updated `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, and `ic_launcher_monochrome.xml` with the 3-card peeled stack launcher icon on a soft `#FFFFFF` to `#F3F7FD` backdrop with Material You monochrome support.
- **Automatic Saved-Link Syncing**: Scanning screenshots (via Home refresh, pull-to-refresh, Settings **Scan New Screenshots**, **Rescan All Active Items**, or `ScreenshotScanWorker` background auto-scan) now also fetches missing metadata and runs Gemini extraction on unanalyzed saved links in `SnapVaultRepository`.
- **Gallery Trashed Folder**: Separated trashed screenshots into a dedicated **Trashed** folder card and bottom sheet inside Gallery while keeping all extracted AI summaries, OCR text, movies, lists, and events preserved.

### Changed
- **Split Content-First Home Layout**: Updated `HomeScreen.kt` so the top ~4/5 showcases a 3-column **Movies** poster grid and the bottom ~1/5 hosts a compact **Lists** dock (`Shopping`, `To-Dos`, `Events`) with an expand-all modal sheet.
- **Version Bump**: Updated `versionCode` to `3` and `versionName` to `1.3.0`.

## [1.2.0] - 2026-11-28

### Changed
- **Content-First Minimal Home Screen**:
  - Replaced the Home header badge, subtitle, quick-stats pills, action button stack, and API banner card with a clean `"SnapVault"` header row featuring subtle `Refresh` and `Settings` icon buttons (with an accent indicator dot when no Gemini key is configured).
  - Wrapped the Home feed in Material 3 `PullToRefreshBox` so pulling down scans for new screenshots.
  - Moved the **Movies** section directly to the top with a quiet count badge, replaced segmented button borders with borderless tonal pill tabs (`Shopping`, `To-Dos`, `Events`), and replaced boxed empty states with calm borderless placeholders.
  - Updated checklist and calendar event rows to flat `16.dp` surface-tinted containers (`surfaceVariant` at 35% alpha) with clean `10.dp` spacing.
- **Consolidated Controls in Settings**:
  - Added a **Library & Actions** group near the top of Settings containing **Scan New Screenshots**, **Import Photos from Device**, and **Rescan All Active Items**.
  - Unified Settings sections with quiet `0.5.dp` hair-thin dividers and borders.
- **Refined Minimal Theming & Navigation**:
  - Removed loud background glow orbs and heavy colored card borders across **Material 3 Expressive** (`#0E0E12` / `#FAFAFC`) and **Liquid Glass** (subtle frosted surfaces with `0.75.dp` rim highlights).
  - Simplified the bottom `NavigationBar` to a clean flat surface with a `0.5.dp` top divider (or soft frosted pill in Liquid Glass mode) and monochrome active icons/labels.
  - Standardized `20.dp` horizontal margins and borderless empty states across Gallery, Cleaner, and Links.

## [1.1.0] - 2026-11-28

### Added
- **2026 Abstract Spatial Adaptive Icon**: Redesigned launcher icon (`ic_launcher_background`, `ic_launcher_foreground`, and Material You `ic_launcher_monochrome`) with interlocking liquid-glass ribbons, aurora mesh gradient, and central AI prism spark.
- **Silent Move-to-Trash**: Replaced permanent deletion in the Cleaner with Android system Trash (`IS_TRASHED = 1` when `MANAGE_MEDIA` or `MANAGE_EXTERNAL_STORAGE` is granted, falling back to `MediaStore.createTrashRequest` on Android 11+) while preserving all extracted Room data.
- **Permission Status & Quick-Grant Banners**: Added live `ON_RESUME`-aware status rows and settings deep links for Media Management Access and All Files Access in both Cleaner and Settings.
- **Gemini 3.x Model Selector**: Added model preset chips (`gemini-3.8-flash`, `gemini-3.6-flash`, `gemini-3.5-flash-lite`, `gemini-3.1-flash-lite`, `gemini-2.5-flash-lite`) plus a Custom model ID option in Settings, selected-model-first verification, and active model display in the green Verified badge.
- **Rescan All**: Added `resetAllAnalysisStatus()` in `ScreenshotDao`, `rescanAllScreenshots()` in repository/ViewModel, and confirmation-guarded **Rescan All** buttons on Home and Settings.
- **Import Any Photos**: Registered Android Photo Picker (`PickMultipleVisualMedia`) with persistable URI permissions, **Add Photos** button on Home, and a Gallery FAB to import and analyze camera photos, posters, receipts, or downloads.
- **Android 14+ Selected Photos Access**: Added `READ_MEDIA_VISUAL_USER_SELECTED` manifest permission and runtime permission request handling.
- **Visual & Typography Polish**:
  - Added `SnapVaultTypography`, refined `ExpressiveDark` palette, and ambient radial glow orbs in `SnapVaultBackdrop`.
  - Upgraded Home header with a glowing sparkle badge, circular Settings button, and 3-pill quick-stats row (`Movies`, `Lists`, `Events`).
  - Added floating pill bottom navigation bar styling for both **Material 3 Expressive** and **Liquid Glass**.
  - Added mini live UI preview cards inside Settings theme style options and icon-badged section headers.

### Fixed
- **Global Dark-on-Dark Text Contrast Bug**: Fixed `Scaffold(containerColor = Color.Transparent)` and `snapCardColors()` inheriting black `LocalContentColor` in Dark Mode by providing explicit `onBackground` / `onSurface` content colors across `SnapVaultBackdrop`, `snapCardColors()`, `MainActivity`, `HomeScreen`, `SettingsScreen`, `LinksScreen`, `ScreenshotsScreen`, and `CleanerScreen`.
- **Edge-to-Edge System Bar Icons**: Added `DisposableEffect(isDark)` updating `enableEdgeToEdge(...)` with `SystemBarStyle.dark` / `SystemBarStyle.light` so status and navigation bar icons always match the active theme mode.
- **Compiler & Lint Warnings**: Migrated `kotlinOptions` to `kotlin { compilerOptions { ... } }`, replaced deprecated `HelpOutline` and `Undo` icons with `AutoMirrored` variants, adopted `.toUri()` KTX, and cleaned up unused imports and redundant returns.

## [1.0.0] - 2026-11-27

### Added
- Initial release of **SnapVault** with Jetpack Compose + Material 3, Room database, Gemini API structured extraction, TMDb movie enrichment, Gallery search, Tinder-style Cleaner, Links Share Sheet vault, Device Calendar sync, WorkManager background auto-scan, and Material 3 Expressive / Liquid Glass / Classic Clean theming.
