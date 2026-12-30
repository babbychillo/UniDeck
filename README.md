<div align="center">

<img src="posters-unidck/banner.jpg" alt="UniDeck - Offline Academic & Attendance Manager" width="100%" />

<br />

# UniDeck

### Your semester. Your data. Your device. Zero compromise.

**An offline-first attendance tracker, grade target calculator, and exam planner for Android - built with Jetpack Compose & Material 3 Expressive.**

<br />

<a href="https://github.com/babbychillo/UniDeck/releases/latest">
  <img src="posters-unidck/badge-github.svg" alt="Get it on GitHub" width="248" />
</a>

<br /><br />

<p>
  <img src="posters-unidck/tile-android.svg" alt="Android 8.0+" height="36" />&nbsp;
  <a href="https://github.com/babbychillo/UniDeck/releases/latest"><img src="posters-unidck/tile-release.svg?v=2.3.0" alt="Release v2.3.0" height="36" /></a>&nbsp;
  <a href="LICENSE"><img src="posters-unidck/tile-license.svg" alt="License MIT" height="36" /></a>&nbsp;
  <img src="posters-unidck/tile-signed.svg" alt="Signed SHA-256" height="36" />
</p>

<p>
  <a href="https://github.com/babbychillo/UniDeck/releases/latest"><strong>Download APK</strong></a> &nbsp;•&nbsp;
  <a href="https://babbychillo.github.io/UniDeck/"><strong>Website</strong></a> &nbsp;•&nbsp;
  <a href="#app-showcase"><strong>Showcase</strong></a> &nbsp;•&nbsp;
  <a href="#why-unideck"><strong>Why UniDeck?</strong></a> &nbsp;•&nbsp;
  <a href="#features"><strong>Features</strong></a> &nbsp;•&nbsp;
  <a href="#home-screen-widgets"><strong>Widgets</strong></a> &nbsp;•&nbsp;
  <a href="#how-unideck-works"><strong>How It Works</strong></a> &nbsp;•&nbsp;
  <a href="#build-from-source"><strong>Build</strong></a> &nbsp;•&nbsp;
  <a href="#support-unideck"><strong>Support</strong></a>
</p>

</div>

---

## About UniDeck

**UniDeck is the academic command center that lives entirely in your pocket.**

It is a native Android companion engineered for college students who want instant clarity over their attendance margins, internal marks, and semester targets - without handing their schedule over to bloated portals or ad-heavy trackers.

Built from the ground up in **Kotlin** and **Jetpack Compose**, UniDeck stores your entire academic history in a local **Room (SQLite)** database. The result: sub-millisecond responsiveness, live home-screen widgets, and complete ownership of your data.

> **Offline-First, Zero Accounts.**
> No sign-ups, no ERP passwords, no cloud sync, and no trackers. `INTERNET` is declared solely for optional manual update checks (`UpdateChecker.kt`) with zero background network activity.

---

## Why UniDeck?

| | |
| :--- | :--- |
| **Offline-First, Zero Accounts** | No sign-ups, no college ERP credentials, no cloud sync, and zero analytics or background network activity. `INTERNET` is used only when you manually tap **Check for Updates**. |
| **Built Around Real Buffer Math** | Forget raw percentages. UniDeck calculates the exact number of safe-to-skip classes per subject and lets you simulate `1d–7d` leaves before you take a single day off. |
| **Grade Reverse-Engineering** | Enter your mid-sem, quiz, and assignment marks and see the exact end-semester score required to hit `A+`, `A`, `B`, or any custom threshold. |
| **Native Material 3 Expressive Craft** | Authentic Material You shapes, dynamic wallpaper colors (Monet), 20 hand-tuned palettes (`Cobalt Blue` default), optional pure AMOLED dark mode, and 16 bundled typography styles. |
| **Portable Offline Backups** | Export and restore full semester snapshots as `.unideck` or `.json` files through Android's Storage Access Framework (SAF). |
| **7 Live Home Widgets** | Mark attendance, check your next class, or watch an exam countdown without ever opening the app. |

---

## Quick Start

1. **Download** the latest signed APK from the [Releases page](https://github.com/babbychillo/UniDeck/releases/latest).
2. **Install** it (you may need to allow installs from your browser or file manager when prompted).
3. **Set up your semester** - add your courses, set your attendance target (default `75%`), and build your weekly timetable.
4. **Start marking** - tap `Present`, `Absent`, or `Cancelled` from your daily timetable or the home-screen widget.
5. **Add widgets** - long-press your home screen, open the widget picker, and pick any of the 7 UniDeck widgets.

> **Requires Android 8.0 (API 26) or newer.**

---

## App Showcase

<div align="center">

<p>
  <img src="posters-unidck/unideck-poster-lime-4k.png" alt="Daily Attendance & Safe Bunk Buffer" width="640" />
  <br />
  <sub><strong>Daily Attendance</strong> - One-tap check-ins, safe skip limits &amp; shareable semester recaps</sub>
</p>

<br />

<p>
  <img src="posters-unidck/unideck-poster-green-4k.png" alt="12-Week Heatmap & Day-Wise Insights" width="640" />
  <br />
  <sub><strong>Visual Insights</strong> - 12-week activity heatmap &amp; weekday breakdown</sub>
</p>

<br />

<p>
  <img src="posters-unidck/unideck-poster-sky-4k.png" alt="Live SGPA & End-Sem Target Solver" width="640" />
  <br />
  <sub><strong>Grades &amp; Targets</strong> - Live SGPA simulation &amp; end-sem mark solver</sub>
</p>

<br />

<p>
  <img src="posters-unidck/unideck-poster-amber-4k.png" alt="Multi-Day Leave Simulator & Exam Radar" width="640" />
  <br />
  <sub><strong>Leave &amp; Exam Planner</strong> - 1d–7d leave impact &amp; exam countdowns</sub>
</p>

<br />

<p>
  <img src="posters-unidck/unideck-poster-violet-4k.png" alt="7 Glance Home Widgets & Material 3 Expressive" width="640" />
  <br />
  <sub><strong>Material 3 Expressive</strong> - 7 Glance home widgets, 20 palettes &amp; 16 typography styles</sub>
</p>

</div>

---

## Features

### Attendance & Smart Leave Planning

- **One-Tap Daily Marking** - Mark classes as `Present`, `Absent`, or `Cancelled` straight from your daily timetable or home-screen widget. Extra and makeup sessions are fully supported.
- **Per-Course Safe Skip Buffer** - Live progress rings and exact class counts show how many lectures or labs you can safely miss while staying above your target (default `75%`, customizable per semester).
- **Recovery Guidance** - Below target? UniDeck tells you how many consecutive classes you need to attend to climb back above the line.
- **1d–7d Multi-Day Leave Simulator** - Preview the exact attendance drop across every affected subject before planning a trip or taking consecutive days off.
- **Shareable Semester Recap Cards** - Generate styled summary cards highlighting your overall attendance, longest streak, best-attended course, and total classes logged.

### Visual Insights & Drill-Down Analytics

- **12-Week Activity Heatmap** - A GitHub-style contribution grid visualizing daily attendance density across the semester. Tap any square to inspect that date's exact status.
- **Day-of-Week Breakdown** - Discover which weekdays you skip most often, then tap any day bar to audit individual course sessions.

### Grades, SGPA/CGPA & Target Solver

- **Flexible Evaluation Schemes** - Built-in `Theory 50/50` (Mid-Sem, Quizzes, Assignment, End-Sem) and `Lab 60/40` templates, plus support for fully custom component weightages.
- **End-Sem Target Mark Solver** - Pick a target grade (`A+` through `D`) on any course and instantly see the required `/50` end-semester score.
- **Multi-Semester SGPA & CGPA Tracking** - Track credit-weighted SGPA per semester and cumulative CGPA across your whole degree.
- **Exam Paper Parser & Score Estimator** - Paste AI-extracted exam papers with collapsible `[Case]` study blocks, in-place paper editing that preserves expected marks, live per-question subtotals, and `OR`-aware score estimation.
- **Audit / Pass-Fail & Relative Grading Overrides** - Toggle special course types so they're handled correctly in your calculations.

### Timetable & Exam Radar

- **Recurring Weekly Timetable** - Organize lectures, tutorials, and labs by day and time slot, with automatic daily class generation and fast cached Official Timetable PDF viewing.
- **Board Notes Capture** - Snap offline per-course board photos (`<ShortCourse>_<Day>_<DDMMM>_Class<N>.jpg`) right from **Class Details & Note** or the course **Overview** tab, with optional saving to `Pictures/UniDeck/` and offline PDF export for 3+ photos to `Downloads/UniDeck/`.
- **Local PYQ Vault & Save-to-Device** - Keep `.pdf`, `.jpg`, `.jpeg`, and `.png` past papers offline inside each course's **Exams** tab with one-tap export to `Downloads/UniDeck/`.
- **Exam Countdown Radar** - Upcoming mid-sem and end-sem exam dates stay pinned to the top of your dashboard with live day countdowns.

---

## The Math Behind It

UniDeck shows its work. Here is the logic behind the headline numbers, where `a` = classes attended, `t` = total classes held, and `p` = your target percentage (as a decimal, e.g. `0.75`).

**Safe-to-skip classes** - how many future classes you can miss without dropping below target:

```text
safe_skips = floor( a / p − t )
```

**Classes needed to recover** - how many consecutive classes you must attend to get back to target:

```text
needed = ceil( (p × t − a) / (1 − p) )
```

**Example:** at `75%` target with `30` attended out of `36` held:

```text
safe_skips = floor( 30 / 0.75 − 36 ) = floor( 40 − 36 ) = 4
```

You can skip **4 more classes** and still sit at exactly `75%`.

**End-sem target solver** - UniDeck sums your weighted internal marks, compares them against the cutoff for your chosen grade, and returns the minimum end-semester score (out of `50`) required to reach it.

---

## Home Screen Widgets

UniDeck ships with **7 Jetpack Glance home-screen widgets**, kept in sync automatically via `WorkManager`.

| Widget | Purpose |
| :--- | :--- |
| **Today's Classes** | Interactive daily schedule with quick `Pre` / `Abs` / `Can` toggles |
| **Attendance Ring** | Overall attendance percentage and safe-skip buffer badge |
| **Next Class Pill** | Compact glanceable card for your upcoming lecture or lab |
| **SGPA Summary** | Live estimated SGPA gauge for the active semester |
| **Exam Countdown** | Days remaining until your next scheduled exam |
| **Course Spotlight** | Dedicated attendance ring for a pinned subject |
| **Quick Check-In Bar** | Minimal one-row action strip for rapid daily marking |

---

## Personalization

UniDeck is designed to look like *your* phone, not a generic template.

- **Dynamic Color (Monet)** - Pull a palette straight from your wallpaper on supported devices.
- **20 Hand-Tuned Palettes** - Ordered Blue -> Purple -> Warm -> Green -> Neutral with `Cobalt Blue` as the default hero accent and safe legacy key fallbacks.
- **Pure AMOLED Dark Mode** - True-black surfaces for OLED displays and late-night study sessions.
- **7 Bundled Typefaces** - `Plus Jakarta Sans`, `Inter`, `Space Grotesk`, `Barlow Condensed`, `DM Sans`, `JetBrains Mono`, and more - all bundled, no downloads needed.
- **Material 3 Expressive Shapes** - Authentic Material You components throughout.

---

## Privacy & Data Ownership

UniDeck is built on a simple promise: **your academic life is none of our business.**

- No account or login of any kind
- No college ERP / portal credentials requested
- No analytics, crash reporters, telemetry SDKs, or background network activity
- **Offline-First, Zero Accounts** - all data lives in a local Room (SQLite) database
- `INTERNET` is declared solely for optional manual update checks (no background sync or telemetry)
- Full export and import under your control
- Releases are signed (SHA-256) so you can verify what you install
- Open source under the MIT License - read every line

---

## Backup & Restore

Your data is portable by design.

- **Dual-Format `.unideck` Backups** - Export a lightweight backup file by default, or toggle **Include PDFs & images** to pack your Official Timetables and past papers into a single offline `.unideck` archive.
- **3-Day Rolling Auto-Backups** - Automatic daily backups default to `.unideck` (with optional PDF/image bundling) while keeping `.json` export and import working too.
- **One-Tap Batch Starter Packs** - Share a semester as a single `.unideck` file with your timetable, holidays, syllabus, parsed exam papers (without your personal expected marks), and optional PDFs.
- **Auto-Detect Restore & WhatsApp Import** - Imports automatically recognize both archive and plain-text backup files through Android's built-in file picker or opaque WhatsApp `content://` share links via ZIP/JSON magic-byte detection.

> [!NOTE]
> Export a backup before switching phones or reinstalling the app. Because everything stays on your device, UniDeck cannot recover data after an uninstall without one.

**Quick Backup / Restore**
1. **Export** - **Settings -> Backup & Restore -> Export `.unideck`** (turn on **Include PDFs & images** if you want timetables and past papers included).
2. **Save** - Save it anywhere you like: a local folder, Google Drive, or a USB drive.
3. **Import** - On your new phone, tap **Restore / Import** and pick the file. UniDeck handles the rest automatically.

---

## Permissions & Privacy

UniDeck only asks for what it needs to keep your schedule and reminders working offline:

| Permission | What it's used for |
| :--- | :--- |
| **Internet** | Only when you manually tap **Check for Updates**. No background network activity, ads, or cloud sync. |
| **Notifications** | Sends class reminders, skip-tomorrow alerts, and birthday banners. |
| **Run at startup** | Re-arms your local reminders automatically after restarting your phone. |
| **Exact alarms** | Makes sure class reminders arrive on time before each lecture or lab. |

No camera, storage, contacts, or location permissions are requested - importing files, exporting backups, and snapping board photos all go through Android's built-in pickers.

---

## How UniDeck Works

Everything in UniDeck runs locally on your phone - no servers, no logins, and no sync delays:

```mermaid
flowchart TD
    subgraph UI["What You See"]
        Screens["Home, Timetable, Courses, Scores & Settings"]
        Tabs["Course Tabs: Overview, Syllabus & Exams"]
        Viewers["Built-in PDF, Image & Board Photo Viewers"]
    end

    subgraph Brain["App Brain"]
        ViewModel["UniDeckViewModel (Keeps screens in sync)"]
    end

    subgraph Logic["Smart Calculators"]
        Calc["Attendance, Safe Skip & SGPA Math"]
        Syllabus["Syllabus Progress (Equal Module or Topic Weight)"]
        Exams["Exam Paper Parser & PYQ Editing"]
        Zoom["Smooth Pinch & Double-Tap Zoom"]
        Skip["Leave Simulator & Holiday Rules"]
    end

    subgraph Storage["Stored on Your Phone"]
        Repo["Local Data Manager"]
        Room["Course, Log, Schedule & Exam Database"]
        Prefs["Theme, Targets & App Settings"]
        Files["Private Folder for Timetables, PYQs & Board Photos"]
        Backup["Offline .unideck / .json Backups"]
    end

    subgraph Helpers["Widgets & Reminders"]
        Widgets["7 Home-Screen Widgets"]
        Workers["Daily Auto-Backups & Birthday Alerts"]
        Alarms["On-Time Class Reminders"]
        Updates["Manual Update Check (only when tapped)"]
    end

    Screens --> ViewModel
    Tabs --> ViewModel
    Viewers --> Zoom
    ViewModel --> Logic
    ViewModel --> Repo
    ViewModel --> Prefs
    Repo --> Room
    Repo --> Files
    Repo --> Backup
    Room --> Widgets
    Prefs --> Widgets
    Repo --> Workers
    Repo --> Alarms
    ViewModel -.->|"Manual Check Only"| Updates
```

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose, Material 3 Expressive |
| **Persistence** | Room (SQLite), Jetpack DataStore Preferences |
| **Widgets** | Jetpack Glance |
| **Background Work** | WorkManager |
| **Typography** | Bundled variable/static fonts - Plus Jakarta Sans, Inter, Space Grotesk, Barlow Condensed, DM Sans, JetBrains Mono |
| **Backups** | Android SAF + JSON serialization |

---

## Build from Source

**Prerequisites**

- Android Studio (latest stable recommended)
- JDK 17+
- Android SDK with API 26+ platform installed

**Clone and build**

```bash
git clone https://github.com/babbychillo/UniDeck.git
cd UniDeck
./gradlew assembleRelease
```

The generated APK will be located under `app/build/outputs/apk/release/`.

> **Note:** Release builds require a signing configuration. For a quick local build, use `./gradlew assembleDebug` instead.

---

## FAQ

**Does UniDeck need an internet connection?**
> No. UniDeck is **Offline-First, Zero Accounts**. Every core feature works offline with zero background network activity. `INTERNET` is declared only for optional manual update checks.

**Do I need to log in with my college credentials?**
> No. There are no accounts, logins, ERP credentials, or cloud sync - everything stays strictly on your device.

**Can I change my attendance target?**
> Yes. The default target is 75%, and you can customize your target threshold per course anytime.

**How do I move my data to a new phone?**
> Export a full `.unideck` or `.json` backup via Android's Storage Access Framework (SAF) and restore it on your new device.

**Is UniDeck available on iOS?**
> No. UniDeck is currently built exclusively for Android.

---

## What's New in v2.3.0

- **Rebuilt Interactive Companion Engine**: Pure, testable interaction state machine with 5-trick shuffle bags (zero back-to-back repeats), once-per-cycle Hero animations (25% chance on taps 2-5, pity guarantee on tap 6, 1.1s protection), 5.5s idle decay, tap 7/8 escalating frustration moves, and tap 9 pout-in-place with a 400ms settle guard and 1-tap or 4.5s auto-forgive recovery. No more permanent session disappearance.
- **New Fox Companion & Full 4-Companion Choreography**: Added **Fox** (warm coat, cream cheeks, fluffy white-tipped tail, Autumn Firefly Whirl Hero) across empty states and Semester Break copy (replacing Bee), alongside rebuilt **Cat** (Laser-Dot Zoomies, yarn knock-off & roll-back), **Penguin** (lo-fi headphones, warm mug, `ANC: MAX` bubble, Aurora Lo-Fi Drop), and **Bunny** (helicopter ears, foot thump shockwaves, Moonlight Super-Binky & golden carrot).
- **Subtitle, Blending & Haptic Polish**: Fixed fast-tap subtitle overlap with single-source `captionState` in `AnimatedContent`, added smooth mid-trick `Animatable` pose blending, layered haptics, and a non-clipping stage.
- **WhatsApp `.unideck` Import & Course Edit Propagation**: Fixed importing `.unideck` backups shared through opaque WhatsApp `content://` URIs via magic-byte detection, and unified Course edit propagation across schedules, widgets, and totals.
- **27-Point Reliability & Math Fixes**: Hardened data integrity, backup merges, academic/SGPA math, reminder scheduling, Glance widgets, and AI timetable/exam parsing with zero Room schema changes (v17 frozen) and expanded unit test coverage.

See the full history in [CHANGELOG.md](CHANGELOG.md).

<details>
<summary><strong>Older Releases (v2.0.8 - v2.2.5)</strong></summary>

<br />

## What's New in v2.2.5

- **Curated 20-Accent Palette (`Cobalt Blue` Default)**: Streamlined the picker to 20 distinct accents ordered Blue -> Purple -> Warm -> Green -> Neutral with WCAG AA contrast in Light and Dark modes and safe legacy key fallbacks for saved preferences and `.unideck` restores.
- **Upgraded Timetable Poster & Archived Semester Sharing**: Crisp dark navy / slate-white poster styling with Cobalt Blue hero accents, deterministic per-course left accent bars across days, aligned multi-gap time-slot markers, compact cards, cleaned subtitle (`5-day schedule · <N> classes · <M> subjects`), and **Share Timetable** added to the 3-dot overflow menu on archived semester cards.
- **Setup Wizard, FAB & Look & Feel Polish**: Reordered Stage 4 font picker (`System Default` -> `Recommended Pairings` -> `Single Fonts`), fixed `+` FAB scroll-visibility with a single source-of-truth `LazyListState` tracker (`16px` dead zone + forced visibility at top/bottom/expanded), and removed small icon tap animations inside Look & Feel only.
- **Single-Motion Exam Scores IME Scroll**: Replaced delayed two-step focus scrolling in Exam Scores with an immediate single-pass `BringIntoViewRequester`, unified bottom padding, and faster card expand/collapse transitions.

---

## What's New in v2.2.4

- **Typography & App Icon Polish**: Toned down the typography scale (~8-13%) with lighter UI chrome weights and tighter Settings/Look & Feel padding; enabled 2-line labels in the 4-column icon grid, integrated the `Squircle`/`Circle`/`Rounded` toggle inside the Hero Preview card, and added honest approximate population estimates to endangered wildlife blurbs.
- **Adaptive Icon Framing & HyperOS Switch Stability**: Added `16%` `fg_inset_*` wrappers across all 35 WebP-backed adaptive icons so launchers preserve the framed pastel/dark surround without seams; moved `DONT_KILL_APP` alias switching onto `Dispatchers.IO` with minimal-delta toggles (2 IPC writes vs. 52) and hardened Glance/notification receivers (removing nested `goAsync()` in `LiveClassWidgetReceiver`).
- **Companion Personalities & Session Storm-Off**: Added 25 distinct companion voices with situation-aware lines (`SEMESTER_BREAK`, `LOW_ATTENDANCE`, `SAFE_ATTENDANCE`, `UPCOMING_EXAM`, `LATE_NIGHT_STUDY`, `NORMAL_DAY`) and an in-memory escalating poke machine (`CALM` -> `ANNOYED_FIRST` -> `FURIOUS_SECOND` -> `GONE_FOR_SESSION`, reset on cold start).
- **Shareable Timetable Poster & Opt-In Snap Board Tutorial**: Upgraded timetable PNG export to a crisp 2x (`2160px`-wide) poster with equal 5-column Mon-Fri layout, **Short names** / **Course codes** toggle (defaulting to **Short names**), and `"Made with UniDeck"` footer; decoupled Snap Board tutorials behind a one-time header icon with a crisp unblurred `BlendMode.Clear` cutout overlay.

---

## What's New in v2.2.3

- **Dual-Font Typography System (16 Styles)**: Upgraded variable/static weights with crisp M3 Expressive hierarchy, added 5 curated display + body pairings (**UniDeck Signature**, **Campus Condensed**, **Tech Minimal**, **Neo Modern**, **Editorial Grotesk**), and redesigned **Typography** in Look & Feel with a live UniDeck mini-card preview, category filters, and tap-to-apply cards.
- **29 Adaptive App Icons & Showcase Picker**: Added 29 detailed `512x512` WebP icons (`5` Classic + `18` Rare & Endangered + `6` Companions) with lossless Classics, sampled adaptive backgrounds, non-destructive `DONT_KILL_APP` switching (no app restart/countdown), a live hero preview with `Squircle`/`Circle`/`Rounded` crop toggle, habitat-first wildlife blurbs, and calm tonal conservation badges.
- **App-Wide Keyboard (IME) Fixes**: Smooth auto-scroll with comfortable bottom clearance across screens, sheets, and dialogs; hidden floating nav/FAB when the keyboard opens; and `Next` -> `Done` focus chaining in Exam Scores.

---

## What's New in v2.2.2

- **Cleaner Syllabus Progress**: Moved the syllabus percentage out of the **Syllabus** tab pill and into a smooth wavy progress bar right below the exam filter chips. It turns emerald green with a checkmark only when every topic is actually done.
- **Fairer Module Progress**: Each module now counts equally by default regardless of how many topics it has, with an optional Settings toggle to switch back to counting by individual topics.
- **Edit Saved PYQs & Double-Tap Zoom**: Press and hold any card in your Local PYQ Vault to rename it or update its year, and double-tap to smoothly zoom in and out in both the PYQ Vault and Official Timetable viewers.

---

## What's New in v2.2.1

- **Single `.unideck` Sharing Flow**: Removed the experimental 6-character Share Code UI and relay client in favor of `.unideck` file sharing (supports PDFs, never expires, and works offline in one tap). Full `.unideck` backup/restore and `TIMETABLE_SHARE` schema compatibility with `v2.2.0` are preserved.

---

## What's New in v2.2.0

- **Board Notes Capture**: Offline per-course board photo capture (`<ShortCourse>_<Day>_<DDMMM>_Class<N>.jpg`) from **Class Details & Note** and course **Overview**, with optional Gallery saving under `Pictures/UniDeck/<ShortCourse>/`.
- **Local PYQ Vault Save-to-Device**: One-tap export to `Downloads/UniDeck/<Course>/` (`MediaStore.Downloads` on API 29+, SAF fallback on older Android) from PYQ cards and the full-screen viewer.
- **Performance Fixes**: Debounced Room persistence for lag-free live marks editing in `ScoresScreen` and `LruCache` bitmap caching for faster Official Timetable PDF loading.

---

## What's New in v2.1.0

- **Dual-Format `.unideck` Backups & Batch Starter Packs**: Optional offline ZIP media bundling (`Include PDFs & images`, off by default) for Official Timetables & PYQs, `.unideck` default for 3-day rolling auto-backups (`.json` kept intact), one-file `TIMETABLE_SHARE` Batch Starter Packs (stripped exam papers + optional PDFs), and auto-detect `PK`/`{` import.
- **Exam Parser & Score Estimator Overhaul**: Collapsible `[Case]` study blocks, cleaner AI extraction prompt without invented topic headers, in-place editing of saved papers while preserving expected marks, auto-applied exam tags with one-tap change, and live-clamping mark inputs with `Next` keyboard jumping and haptic feedback.
- **Widget & UI Polish**: Fixed blank/gray widget previews on Samsung One UI and strict OEM launchers across all 7 widgets, auto-hid the Home `+` FAB on downward scroll, removed the redundant Stage 1 onboarding Close button, and standardized punctuation to `-`.

---

## What's New in v2.0.9

- **Offline Exams Tab & Local PYQ Vault**: Third segmented pill (`Overview` | `Syllabus` | `Exams`) in Course Detail with AI-parsed papers, `OR`-aware score estimator, dimmed ghost estimates with one-tap **Apply** in **Scores**, local PDF/image PYQ Vault (excluded from `.unideck`), and non-destructive Room v17 (`MIGRATION_16_17`).
- **Holidays in Share Semester**: User-set holidays now travel with single- and multi-semester `.unideck` `TIMETABLE_SHARE` bundles, deduplicated by date.
- **HyperOS-Safe App Icon Switching**: Compact bottom closing pill (`3..1` countdown, **Close now**) with clean `finishAffinity()` exit - no auto-restart or force-kill.
- **Discoverable Attendance Baseline & Quick Paste**: Interactive baseline pill/sheet on Course Detail with live combined preview, plus one-tap **Paste from clipboard** and conditional **Clear** buttons in both Syllabus and Exam Paper paste sheets.
- **Decluttered Onboarding Stage 1**: Compact top-right **Skip** button, shortened copy, streamlined `"No companion"` row, and uniform `132.dp` mascot cards.

---

## What's New in v2.0.8

- **Material 3 Drum/Wheel Time Picker & Upgraded Slot Pills**: Replaced the stepper-box time picker with a snapped vertical drum/wheel picker (`H`, `M`, `AM/PM`) featuring depth falloff, center highlight band, haptic ticks, bi-directional chip sync, and crisp tonal/bordered standard class slot pills.
- **Additive Official Timetable Image Support**: Explicitly supports `.jpg`, `.jpeg`, and `.png` alongside existing PDF timetables with magic-byte and `inJustDecodeBounds` validation, `inSampleSize` downsampling, and a PDF/Image switcher in the pinch-to-zoom viewer.
- **Crash-Free App Icon Switching**: Replaced the external `"App icon updated"` notification with a non-dismissible in-app 5-second countdown restart dialog using strict enable-first/disable-second alias swapping and `Intent.makeRestartActivityTask`.
- **Cross-Screen Scroll, UI & Contrast Polish**: Moved animated insets outside `verticalScroll` across modal sheets with `ClearImeFocusOnDispose()`, made Timetable **AI Import** icon-only, aligned **Syllabus** action controls (`48.dp`), and swapped light-mode shine sweeps for subtle tonal/border pulses.
- **Wayback, Syllabus Parser & Barlow Condensed**: Added Wayback auto-scroll to top and vivid `P`/`A`/`C` semantic colors, fenced-code-block sanitization and a single ```` ```text ```` prompt for Syllabus Auto-Parse, offline **Barlow Condensed** font replacing `Outfit`, a bottom-of-scroll Settings companion peek easter egg, and hardened receiver/PDF resource safety.

</details>

---

## Support UniDeck

<div align="center">

UniDeck is built by a student and will always stay **100% free, offline, and ad-free** - no subscriptions, paywalls, or tracking.

Right now, I am raising the **one-time Google Play Console developer fee ($25 / ~₹2,400)** so anyone can install and update UniDeck in one tap from the Play Store without sideloading warnings.

<p><strong>Play Store Goal: ₹0 / ₹2,400 (0%)</strong></p>

<p><code>[░░░░░░░░░░░░░░░░░░░░] 0%</code></p>

<p>
  <img src="posters-unidck/upi-qr.jpeg" width="210" alt="UPI QR Code for UniDeck Play Store Fund" />
</p>

<p>
  <strong>UPI ID:</strong> <code>supportunideck@upi</code>
  <br />
  <sub>Works with GPay, PhonePe, Paytm, and any UPI app</sub>
</p>

</div>

> [!NOTE]
> **100% transparency:** Every rupee goes directly toward the one-time $25 Google Play Console registration fee. Once the goal is reached, this section will be replaced with the official Play Store badge. Zero pressure - starring the repo or sharing `.unideck` files with classmates helps just as much.

---

## Contributing

Contributions, bug reports, and feature ideas are welcome.

1. **Fork** the repository
2. **Create** a feature branch: `git checkout -b feature/your-idea`
3. **Commit** your changes: `git commit -m "Add your idea"`
4. **Push** the branch: `git push origin feature/your-idea`
5. **Open** a Pull Request

Found a bug? [Open an issue](https://github.com/babbychillo/UniDeck/issues) with steps to reproduce and your Android version.

---

## License

<p>
  <a href="LICENSE">
    <img src="posters-unidck/tile-license.svg" alt="License MIT" height="36" />
  </a>
</p>

Released under the [MIT License](LICENSE).

<div align="center">

<br />

**Built for students who'd rather study than stress over percentages.**

*If UniDeck saved you from a shortage, consider starring the repo.*

</div>
