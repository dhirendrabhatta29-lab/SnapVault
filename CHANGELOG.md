# Changelog

All notable changes to **SnapVault** are documented in this file.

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
