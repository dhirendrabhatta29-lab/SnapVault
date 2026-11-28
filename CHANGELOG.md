# Changelog

All notable changes to **SnapVault** are documented in this file.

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
