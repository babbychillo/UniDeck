# Changelog

All notable changes to UniDeck are documented in this file.

## [2.3.0] - 2026-12-30

### Rebuilt Interactive Companion Engine & Fox Companion
- Rebuilt the interactive companion animation controller (`CompanionInteractionState` + `CompanionInteractionController`) into a deterministic, unit-testable state machine with 5-trick shuffle bags (zero back-to-back repeats), once-per-cycle Hero animations (25% chance on taps 2-5, pity guarantee on tap 6, first 1.1s tap-protected), 5.5s idle decay, tap 7/8 escalating frustration moves, and tap 9 pout-in-place with a 400ms settle guard and 1-tap or 4.5s auto-forgive recovery.
- Removed permanent session-exit behavior (`GONE_FOR_SESSION` / `"Gone for this session - restart UniDeck to summon"`) so companions never vanish from empty states.
- Introduced the new **Fox** companion across the roster and Semester Break empty states at the exact same bounding box and scale as Cat, Penguin, and Bunny, removing legacy Bee companion assets and strings.
- Choreographed full move catalogs for all 4 companions: Cat (Laser-Dot Zoomies, yarn knock-off & roll-back), Penguin (headphones, scarf, warm mug, `ANC: MAX` shield, Aurora Lo-Fi Drop), Bunny (helicopter ears, foot thump shockwaves, Moonlight Super-Binky & golden carrot), and Fox (tail scarf, snow-dive pounce, firefly boop, bushy yip, Autumn Firefly Whirl).
- Fixed subtitle overlap on fast taps using single-source `captionState` rendered via `AnimatedContent` keyed on `(captionId, text)` with smooth rapid-tap `Animatable` pose blending, layered haptics, and a non-clipping `164.dp` stage.

### Unified Course Edit Propagation & WhatsApp `.unideck` Import
- Unified Course edit propagation across Room DAOs, repository updates, timetable slots, UI state, and Glance widgets so edits stay consistent everywhere.
- Fixed WhatsApp `.unideck` backup imports by resolving opaque `content://` display names, staging incoming files reliably, and detecting ZIP/JSON backups via magic bytes even without `.unideck` in the URI path (`WhatsAppBackupImportTest`).

### Data Integrity, Academic Math, Reminders, Widgets & Parser Fixes
- Shipped 27 targeted fixes across `BackupManager`, `AcademicCalculator`, `SkipTomorrowEvaluator`, `ExamPaperModels`, `AiTimetableImportParser`, `ReminderScheduler`, `BirthdayNotificationScheduler`, `LiveClassWidgetScheduler`, and `UniDeckWidgetRepository` - keeping Room v17 strictly frozen.
- Added comprehensive unit test suites: `CompanionInteractionControllerTest`, `DataIntegrityFixesTest`, `MediumSeverityFixesTest`, `LowSeverityFixesTest`, and `WhatsAppBackupImportTest`.

## [2.2.5] - 2026-12-29

### Curated 20-Accent Palette & Cobalt Blue Default
- Curated `UniDeckPalettes` down to 20 genuinely distinct accents ordered Blue -> Purple -> Warm -> Green -> Neutral (`Cobalt Blue`, `Electric Cyan`, `Deep Teal`, `Glacier Sky`, `Indigo`, `Royal Violet`, `Orchid Lavender`, `Magenta`, `Crimson Red`, `Coral Rose`, `Terracotta`, `Tangerine Orange`, `Amber Gold`, `Honey Mustard`, `Emerald`, `Mint`, `Sage`, `Acid Chartreuse`, `Slate Steel`, `Warm Sand`).
- Confirmed `Cobalt Blue` (`blue`, index `0`) as the default hero accent across fresh installs, boot cache, DataStore, and fallback paths with WCAG AA contrast verified in both Light and Dark modes.
- Added safe `LegacyAccentKeyFallbacks` in `resolveUniDeckPalette` (`green` -> `emerald`, `pink`/`rose` -> `coral`, plus legacy aliases) so existing preferences and restored `.unideck` backups never crash or reset unexpectedly.

### Timetable Poster Upgrade & Archived Semester Sharing
- Upgraded `TimetablePosterExporter` to a crisp blue-led dark navy (`#0B1220`) / cool slate-white (`#F4F7FC`) palette with hairline card borders, Cobalt Blue hero badge accents, compact vertically balanced cards (`90f` height), chronological multi-gap slot alignment with dashed time-slot markers, and pure-Kotlin sRGB luminance (`argbRelativeLuminance`).
- Locked each course's left accent bar deterministically by normalized short name across all day columns (eliminating per-day hue drift) and removed the `"· Short names"` / mode suffix from the poster subtitle so it reads strictly `5-day schedule · <N> classes · <M> subjects`.
- Added **Share Timetable** to the 3-dot overflow dropdown menu on archived semester cards (`SettingsSubScreens.kt`) between **Exams** and **Set as Active**, wired to export that specific archived `semesterId` (with a toast if no classes are scheduled), and tightened the active semester card's action row padding to keep **Exams**, **Share**, and **Archive** readable.

### Setup Wizard, FAB, Look & Feel & IME Polish
- Reordered Setup Wizard Stage 4 font picker (`OnboardingScreen.kt`) so `System Default` sits compactly at the top, followed immediately by **Recommended Pairings** (`UniDeck Signature`, `Neo Modern`, `Editorial Grotesk`, `Campus Condensed`, `Tech Minimal`) and **Single Fonts**, with synced `CS 204 - Data Structures` live preview and one-shot initial auto-scroll for pre-selected below-the-fold fonts.
- Replaced inverted/jittery `+` FAB scroll toggles with a single source-of-truth `rememberLazyListFabVisibility` (`LazyListState`-backed with a `16px` dead zone and forced visibility when expanded, at top, or when `!canScrollForward`) across `AttendanceScreen`, `TimetableScreen`, and `UniDeckApp` (`HomeRoute`), keeping `ExpressiveFloatingNavBar` completely decoupled.
- Removed small tap/selection icon animations inside **Look & Feel** (`AppearanceScreen.kt`) only via an opt-out `animateIcon` flag on shared row helpers so other screens stay untouched.
- Smoothed Exam Scores focus-to-IME scrolling (`ScoresScreen.kt`) into a single-pass `BringIntoViewRequester` with `24.dp` bottom clearance, unified `LazyColumn` bottom padding, and crisp `160ms`/`140ms` card expand/collapse transitions.

## [2.2.4] - 2026-12-29

### Typography & App Icon Polish
- Toned down the typography scale across display, headline, title, and body steps (~8-13%) with clamped `700` max weights on UI/body variable fonts, lighter UI chrome weight overrides, tighter Settings and Look & Feel row/card padding, and preserved `tnum` tabular numerals across percentages, counts, and times.
- Fixed clipped labels in the 4-column App Icon grid by enabling 2-line wrapping (`11.sp`, `13.sp` line height, centered, ellipsis) with tighter horizontal spacing, refined the Hero Preview card with an integrated `Squircle`/`Circle`/`Rounded` shape chip and hairline tonal border, and appended honest approximate population estimates to endangered wildlife blurbs (marking uncounted species as `count unknown`).

### Adaptive Icon Framing & HyperOS Switch Hardening
- Created 29 `fg_inset_<key>.xml` (`16%`) foreground wrappers and updated all 35 `ic_launcher*.xml` adaptive icon definitions referencing `ic_app_*.webp` so launchers display the full pastel/dark frame without zooming/cropping or exposing seams against `<background>`. Aligned `AdaptiveIconPreview` to `cropScale = 1.0f`.
- Fixed the background force-close IPC storm on HyperOS/Android: moved `AppIconManager.applyAppIcon` onto `Dispatchers.IO` under a `Mutex`, enabled target alias first and disabled only the minimal actually-enabled delta (2 IPC writes instead of 52) with `PackageManager.DONT_KILL_APP`, and added concise `AppIconManager` logcat diagnostics.
- Hardened `LiveClassWidgetReceiver` (removed nested `goAsync()` inside `onEnabled`/`onUpdate`), `SafeGlanceAppWidgetReceiver`, `ExamRadarWidgetReceiver`, `ClassReminderReceiver`, `AttendanceNotificationActionReceiver`, `BootCompletedReceiver`, `SkipTomorrowAlertReceiver`, `ExamRadarMidnightReceiver`, and `LiveClassWidgetTickReceiver`.

### Companion Personalities, Timetable Poster & Snap Board Tutorial
- Added `CompanionPersonality.kt` with 25 distinct companion voices (plus 26 legacy alias mappings), 6 context-aware situations (`SEMESTER_BREAK`, `LOW_ATTENDANCE`, `SAFE_ATTENDANCE`, `UPCOMING_EXAM`, `LATE_NIGHT_STUDY`, `NORMAL_DAY`), and an in-memory escalating poke state machine (`CALM` -> `ANNOYED_FIRST` -> `FURIOUS_SECOND` -> `GONE_FOR_SESSION`, resetting cleanly on cold start) with anger-overriding dialogue and a subtle return hint.
- Upgraded the shareable timetable PNG exporter (`TimetablePosterExporter.kt`) to a crisp 2x (`2160px`-wide) poster with equal 5-column Mon-Fri layout (Sat/Sun appended when scheduled), standardized cards with left accent strips and 2-line `StaticLayout` wrapping, tabular time ranges, a **Short names** / **Course codes** toggle dialog (defaulting to **Short names**), a `"Made with UniDeck"` footer, and `ClipData`-safe background sharing.
- Decoupled the Snap Board walkthrough from the Attendance Baseline coach mark behind a one-time `HelpOutline` header icon (hidden after **Skip**/**Got it** until **Reset Tutorials**), upgraded `BoardNotesSpotlightTutorialOverlay` with a crisp `BlendMode.Clear` cutout and unblurred target control, and quieted companions while the tutorial is active.

## [2.2.3] - 2026-12-29

### Typography System & Curated Pairings
- Upgraded `Type.kt` to a dual-font Material 3 Expressive hierarchy (`displayFontFamily` + `bodyFontFamily`) with explicit `FontVariation.Settings` weights across variable fonts, multi-weight static `Inter` and `Space Grotesk` families, tight negative display/headline tracking, centered trimmed line heights, and `tnum` tabular numerals.
- Kept all 11 original single-font keys intact and added 5 curated pairings (**16 total styles**): **UniDeck Signature**, **Campus Condensed**, **Tech Minimal**, **Neo Modern**, and **Editorial Grotesk**.
- Redesigned the **Look & Feel** picker as **Typography**, featuring a live UniDeck mini-card preview, category filter chips (`All`, `Pairings`, `Modern UI`, `Expressive`), and tap-to-apply style cards.

### 29 Adaptive App Icons & Non-Destructive Switching
- Converted 29 detailed `512x512` WebP icons (`5` Classic lossless + `24` Wildlife & Companions at `quality=95`, `1.50 MB` total) with sampled solid adaptive backgrounds and monochrome layers while preserving all 34 legacy `<activity-alias>` entries so updating users keep their home-screen shortcuts.
- Removed the countdown timer and `finishAffinity()` auto-close flow in favor of non-destructive `PackageManager.DONT_KILL_APP` icon switching (target enabled first, others disabled second, skipping unchanged aliases).
- Rebuilt **App Icon** as a showcase sheet with a live hero preview card (`Squircle` / `Circle` / `Rounded` shape toggle), muted Material 3 tonal conservation badges, habitat-first wildlife blurbs, category filters, and a 4-column adaptive preview grid.

### Keyboard (IME) Overlap & Auto-Scroll Fixes
- Added reusable `ImeUtils.kt` (`bringIntoViewOnFocusWithMargin(32.dp)`, `rememberIsImeVisible()`, and `SheetImeContainer`) and applied `consumeWindowInsets` + `imePadding()` across `UniDeckApp`, `ScoresScreen`, `SubjectDetailScreen`, `TimetableScreen`, `OnboardingScreen`, and all modal bottom sheets and dialogs.
- Hidden the floating bottom nav bar and docked FAB while the keyboard is visible, added explicit `rememberLazyListState()` and `Next` -> `Done` focus traversal in `ScoresScreen`, and ensured modal sheets keep `imePadding()` outside `verticalScroll`.

## [2.2.2] - 2026-12-23

### Syllabus Progress & Equal-Weight Calculation
- Removed the inline percentage pill from inside the **Syllabus** liquid glass tab segment in `SubjectDetailScreen` so `Overview`, `Syllabus`, and `Exams` stay symmetrical.
- Added a Material You wavy syllabus progress strip (`WavySyllabusProgressBar`) directly below the exam filter chips on the Syllabus tab with smooth sine-wave animation, reduced-motion support, and emerald green completion state at true 100%.
- Switched syllabus percentage calculation to equal weight per module by default via shared `SyllabusProgressCalculator`, with a 99% rounding guard for incomplete modules and an optional Settings toggle (`Equal per module` vs `By topic count`) stored in DataStore.

### Local PYQ Vault & PDF Viewer UX
- Added press-and-hold **Edit PYQ** dialog on Local PYQ Vault cards (via `combinedClickable` with haptic tick) to edit title and optional year without adding extra card buttons.
- Added shared `PdfZoomMath` and smooth animated focal-point double-tap zoom (`1f` <-> `2.5f`, clamped within bounds, reset on Rotate) in both the Local PYQ Vault viewer and the Official Timetable PDF viewer.

## [2.2.1] - 2026-12-22

### Share Code Removal
- Removed the experimental 6-character Share Code UI, relay client, and related tests in favor of `.unideck` file sharing as the single semester-sharing method (supports PDFs, does not expire, and works offline in one tap).
- Kept full `.unideck` backup/restore and `TIMETABLE_SHARE` JSON schema compatibility with `v2.2.0`.
- Share Codes remain available in the archived `v2.2.0` release while the relay stays active; updating to `v2.2.1` removes them. If you plan to roll back from `v2.2.1` to `v2.2.0`, export a `.unideck` backup first, as Android typically blocks in-place downgrades.

## [2.2.0] - 2026-12-22

### Optional 6-Character Share Codes
- Added an optional, temporary text-only `TIMETABLE_SHARE` relay client (`ShareCodeRelayClient.kt`, zero new dependencies via `HttpURLConnection` and `org.json.JSONObject`) backed by Cloudflare Worker + KV with a 256 KB UTF-8 limit and 24-hour auto-expiry. Shared payloads travel over HTTPS (encrypted in transit, not end-to-end encrypted).
- Added **Import via Share Code** directly in main Settings with an animated 6-slot (`3 - 3`) code input dialog featuring spring pop/slide typing, staggered paste ripple, pulsing active slot, loading wave, shake/error states, cascading success pulse, and one-tap **Paste** support.
- Added a **Generate 6-Character Code** card in **Share Timetable** that uploads a text-only semester bundle (never PDFs/images or personal expected marks) and displays the code with a **Copy Code** button.
- Added `ShareCodeRelayTest.kt` covering code normalization, validation (excluding `0/O` and `1/I/L`), formatting, and local multi-byte UTF-8 payload limits.

### Board Notes Capture
- Added offline per-course board photo capture (`<ShortCourse>_<Day>_<DDMMM>_Class<N>.jpg`) from `Class Details & Note` and the Course Detail `Overview` tab, with optional Gallery saving under `Pictures/UniDeck/<ShortCourse>/`.

### Local PYQ Vault Save-to-Device
- Added one-tap export of stored PYQs to `Downloads/UniDeck/<Course>/` (`MediaStore.Downloads` on API 29+, SAF fallback on older Android) from PYQ cards and the full-screen viewer.
- Updated the PYQ Vault subtitle to `"Stored on this device - optional in .unideck backups"`.

### Performance Fixes
- Switched live marks editing in `ScoresScreen.kt` to local-first input state with debounced Room persistence to eliminate typing lag.
- Added in-memory `LruCache` bitmap caching in `TimetableScreen.kt` for faster Official Timetable PDF loading.

## [2.1.0] - 2026-12-22

### Dual-Format `.unideck` Backups & Batch Starter Packs
- Added optional streaming ZIP container support inside `.unideck` backups (`Include PDFs & images` toggle, off by default) to bundle Official Timetables and Local PYQ Vault files 100% offline with zero RAM bloat.
- Made `.unideck` the default format for 3-day rolling auto-backups while keeping `.json` export/import and legacy retention cleanup intact.
- Upgraded Share Semester (`TIMETABLE_SHARE`) into one-file Batch Starter Packs with AI-parsed exam papers (personal expected marks stripped) and optional Official Timetable & PYQ PDFs.
- Added automatic `PK` (ZIP) vs. `{` (plain-text JSON) detection on import for 100% backward compatibility.

### Exam Parser & Score Estimator Overhaul
- Updated the AI extraction prompt to remove invented topic headers and added collapsible `[Case]` study blocks for case-based questions.
- Added in-place editing for saved parsed papers while preserving matching expected marks.
- Auto-applied detected exam tags with a non-blocking banner and one-tap change option.
- Added live per-question subtotals, hairline sub-part dividers, compact mark inputs with `Next` keyboard jumping, and live-clamping marks input with haptic feedback across Scores and Exam Estimator.

### Widget & UI Polish
- Fixed blank/gray widget previews on Samsung One UI and strict OEM launchers across all 7 widgets (`RemoteViews`-safe preview layouts, `keep.xml`, and ProGuard rules).
- Auto-hid the Home `+` FAB on downward scroll, removed the redundant Stage 1 onboarding Close button, and standardized punctuation to `-` across the app.

## [v2.0.9]

- **Offline Exams Tab & Local PYQ Vault**: Added a third segmented pill (`Overview` | `Syllabus` | `Exams`) inside Course Detail with AI-parsed question papers, interactive decimal score estimation (`OR` best-branch scoring), dimmed "on hold" ghost estimates with one-tap **Apply** in **Scores** (keeping `EST. SGPA` untouched until applied), and a local-only PYQ Vault for `.pdf`, `.jpg`, `.jpeg`, and `.png` files with pinch-to-zoom viewing (excluded from `.unideck` backups). Added non-destructive Room v17 (`MIGRATION_16_17`) and backward-compatible `.unideck` export/import for parsed papers.
- **Holidays in Share Semester**: User-set holidays are now included in single- and multi-semester `.unideck` `TIMETABLE_SHARE` bundles (matched by semester or date range, deduplicated by `dateEpochDay`), and displayed in import previews and snackbars.
- **HyperOS-Safe App Icon Switching**: Replaced the large `"App icon updated"` restart dialog with a compact Material 3 bottom closing pill (`Icon set to <IconName>`, `3..1` countdown, **Close now**) that performs strict enable-first/disable-second alias swapping and closes cleanly with `activity.finishAffinity()` — no `Intent.makeRestartActivityTask`, `exitProcess`, or `Process.killProcess`.
- **Discoverable Attendance Baseline**: Surfaced an interactive `Set baseline` / `Baseline +X/Y` pill and modal bottom sheet directly on the Course Detail attendance card with live combined percentage preview (`tnum`), **Reset to 0**, shared validation (`attended <= total`, non-negative integers), unified **Add/Edit Course** helper copy, and immediate Glance widget refresh.
- **One-Tap Clipboard Paste**: Added `48.dp` **Paste from clipboard** (`Icons.Rounded.ContentPaste`) and conditional **Clear** (`Icons.Rounded.Close`) icon buttons above the multi-line input boxes in both the Syllabus and Exam Paper paste sheets.
- **Decluttered Onboarding Stage 1**: Added a compact top-right **Skip** pill button (`Icons.Rounded.SkipNext`), tightened the header to `"Pick a Study Buddy"` / `"Optional — change anytime."`, slimmed `"No companion"` to a single row, removed the bottom instruction banner, and compacted the 2×2 mascot cards to uniform `132.dp` tiles with a subtle check badge.

## [v2.0.8]

- **Material 3 Drum/Wheel Time Picker & Upgraded Slot Pills**: Replaced the digital stepper-box time picker inside `UniDeckTimePickerDialog` with a snapped vertical `LazyColumn` drum/wheel picker (`H`, `M`, `AM/PM`) featuring `graphicsLayer` depth falloff, a subtle tonal center highlight band, light haptic tick feedback, bi-directional chip sync, and crisp tonal/bordered standard class slot pills.
- **Additive Official Timetable Image Support (`.jpg`, `.jpeg`, `.png`)**: Added offline per-semester image import, magic-byte & `inJustDecodeBounds` validation (rejecting unsupported/corrupt formats), safe `inSampleSize` downsampling with `OutOfMemoryError` retry fallback, and a PDF/Image switcher in the pinch-to-zoom viewer while preserving all existing PDF logic.
- **Crash-Free App Icon Switching**: Removed the external `"App icon updated"` system notification and background `onStop` swap; added a non-dismissible in-app 5-second countdown dialog (with **Restart now**) that enables the target alias first, disables others second with `DONT_KILL_APP`, and relaunches cleanly via `Intent.makeRestartActivityTask` (no `exitProcess`/`killProcess`).
- **Scroll, Sheet & Layout Polish**: Moved `.navigationBarsPadding().imePadding()` outside `verticalScroll` across all 8 modal bottom sheets, added `ClearImeFocusOnDispose()`, stabilized `goalPresets` keys, guarded programmatic `animateScrollToItem` calls, made the Timetable **AI Import** control compact icon-only, aligned Course Detail **Syllabus** action buttons (`48.dp`, non-wrapping, centered share icon), and replaced light-mode grade badge/SGPA shine sweeps with a subtle tonal/border pulse.
- **Wayback & Syllabus Refinements**: Auto-scrolled to top on Wayback entry, cleaned Wayback banner/spotlight copy, added vivid semantic `P`/`A`/`C` selected colors, made `SyllabusCodec.parseRawText` strip Markdown code fences and BOM/zero-width chars, and updated the AI syllabus prompt to a single ```` ```text ```` fenced output contract.
- **Barlow Condensed Font, Companion Peek & Resilience**: Replaced bundled `outfit.ttf` with offline **Barlow Condensed** (`Regular`, `Medium`, `SemiBold`, `Bold`), added a conditional bottom-of-scroll companion peek easter egg below `UniDeck v2.0.8` in Settings, and hardened `BootCompletedReceiver`, `SkipTomorrowAlertReceiver`, and `PdfRenderer`/`ParcelFileDescriptor` `.use {}` cleanup.

## [v2.0.7]

- **Ephemeral Wayback Mode for Archived Semesters**: Added a top-bar history IconButton on Archived Semester detail screens that unlocks the selected semester for the current session, jumps to Day 1 (`[startDate, endDate]`), and lets you directly edit real `attendance_logs` and `one_off_classes` with live recalculation of Final Attendance, per-course breakdowns, and streaks. Automatically exits on close (in-memory only), with a compact active banner and a first-visit spotlight tutorial wired into **Reset Tutorials**.
- **Neutral Glance Widget Fallbacks & Resilience**: Added lightweight rounded neutral XML placeholder layouts (`widget_placeholder_light.xml`, `widget_placeholder_neutral.xml`), wired `android:initialLayout` and `android:previewLayout` across all 7 widget info XMLs, wrapped widget Room/DataStore loads in `runCatching` with a timeout fallback (`UniDeckWidgetNeutralPlaceholder`), introduced `SafeGlanceAppWidgetReceiver`, and expanded R8 keep-rules for widgets and DataStore.
- **Partitioned Multi-Semester `.unideck` Bundles**: Upgraded multi-semester / **All Semesters** timetable exports to `schemaVersion = 3`, preserving each semester as its own ordered bundle (metadata, courses, slots, exams, `one_off_classes`, and optional syllabi) with no cross-semester ID flattening, while keeping single-semester `version = 2` files backward-compatible. Updated the import preview dialog to show per-semester counts with **New Semesters** (default) and **Merge Matching** options.
- **`one_off_classes` Merge Hardening**: Added semester-scoped `one_off_classes` querying and non-destructive merge support in Room (preserving v16 / `MIGRATION_15_16`), retaining existing attendance links and metadata cleanly across shared semester imports.

## [v2.0.6]

- **Leaner Offline Footprint**: Removed the on-device PDFBox/ML Kit OCR timetable scanner while keeping the 100% offline **Import via AI** workflow, `.unideck` sharing, offline Timetable PDF viewer, and SAF JSON backups intact.
- **Enhanced AI Timetable Import**: Updated the boilerplate prompt and parser to extract `shortName` badges and `instructor` on both courses and slots (Room v16 `MIGRATION_15_16`), plus clean support for `0`-credit courses.
- **Manage Semesters Export & Scroll Stability**: Moved Timetable Image export into **Manage Semesters** and fixed post-import / semester-switch scroll bounce via atomic semester commits and `semesterId`-keyed `LazyListState`.
- **Refined Grade-Badge Shine Rules**: `A+` and `A` always shine, `F` never shines, and `B`/`C`/`D`/`E` shine when meeting or exceeding an explicit `B`–`E` target grade.
- **Syllabus AI Prompt, Spotlights & Reset**: Added a copyable AI prompt helper inside **Paste & Auto-Parse Syllabus**, a first-visit 3-step **Syllabus** spotlight tutorial, a tap-only **Cram Mode** spotlight tutorial, and **Reset Tutorials** in Settings.
- **Expressive Navigation & Audit Log Strip**: Added tailored Material 3 Expressive tab transitions for **Attendance**, **Scores**, and **Timetable**, and simplified Course Detail to a 2-pill (`Overview` | `Syllabus`) switcher with an **Audit Log** preview strip above **Upcoming Classes**.

## [v2.0.5]

- **Modular Course Syllabus Tab**: 3-state mastery tracking, multi-select Exam Scope tags (including Quiz I & II), Cram Mode, High-Priority stars, local SAF PDF links, and `.unideck` bundling.
- **100% Offline "Import via AI" Timetable Workflow**: One-tap prompt copy in the Timetable screen with a first-time blur spotlight tutorial.
- **Hybrid Material 3 Expressive Time Picker**: Digital Stepper + Presets with radial dial toggle.
- **Unified Soft Geometric Kawaii Icons & Grade Badges**: Refreshed animal app icons and crisp `A`/`A+` grade badges with subtle continuous shine.
- **Polish & Easter Eggs**: `What-If?` score target polish + curly S-curve spotlight tutorial, floating nav bar drag fix, bottom-sheet overscroll fix, and six hidden offline easter eggs.
