<div align="center">

# UniDeck

**100% Offline, Privacy-First Academic Manager for Android**

[![Release](https://img.shields.io/github/v/release/babbychilloooo/UniDeck-V4?style=for-the-badge&logo=github&color=006874)](https://github.com/babbychilloooo/UniDeck-V4/releases)
[![Build APK](https://img.shields.io/github/actions/workflow/status/babbychilloooo/UniDeck-V4/build-apk.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=CI%20Build)](https://github.com/babbychilloooo/UniDeck-V4/actions/workflows/build-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)](LICENSE)

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9336)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Design](https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Storage](https://img.shields.io/badge/Offline--First-Room%20v2%20%2B%20DataStore-006874?style=for-the-badge)](https://developer.android.com/training/data-storage/room)

Track multi-semester attendance, recurring timetables, internal/end-semester exam scores, and live SGPA/CGPA simulations — with zero accounts, zero cloud sync, and zero network permissions.

</div>

---

## Download & Install

Grab the latest signed APK directly from [**GitHub Releases**](https://github.com/babbychilloooo/UniDeck-V4/releases/latest):

1. Download the `.apk` asset from the latest release.
2. Open it on your Android 8.0+ device and allow installation from your browser/file manager if prompted.

---

## Highlights

- **Material 3 Expressive & Material You:** Dynamic Android 12+ wallpaper theming, **Vibrant** high-chroma palette mode, Pure `#000000` AMOLED dark mode, 16 curated accent swatches, and 7 bundled typefaces (`System Default`, `Plus Jakarta Sans`, `Inter`, `Space Grotesk`, `Outfit`, `DM Sans`, `JetBrains Mono`).
- **Animated Animal Companions:** 4 interactive Material You geometric companions (**Rabbit**, **Bee**, **Penguin**, **Cat**) that appear on no-class days, holidays, and outside-semester dates with idle/happy/petted animations, haptic feedback, and live skip-buffer / semester insights.
- **7 Jetpack Glance Home-Screen Widgets:** Interactive Material You widgets for Today's Schedule, Live Next Class, Attendance Capsule, Buffer Badge, Exam Companion, SGPA Score Gauge, and Quick Action Dock.
- **Zero-Cloud Offline Architecture:** All courses, schedules, attendance logs, and marks live locally in a **Room v2** SQLite database with non-destructive migrations and **Jetpack DataStore** preferences.
- **Portable `.unideck` & `.json` Backups:** Export, merge-import, share semester timetables, or schedule daily rolling local backups via **WorkManager** + Storage Access Framework (SAF).

---

## Feature Breakdown

<details open>
<summary><strong>1. Attendance & Daily Timeline</strong></summary>

- **Today & Courses Views:** Switch seamlessly between a chronological vertical timeline (`Today`) and a course health dashboard (`Courses`) with safe-bunk buffer and recovery lecture calculations.
- **One-Tap & Bulk Logging:** Mark individual classes as **Present**, **Absent**, or **Cancelled**, or batch-update an entire day with **Mark All Present** and **Holiday** toggles.
- **Full Per-Subject Audit Log:** Inspect, filter, inline-edit, or delete individual attendance entries in `SubjectDetailScreen`, complete with undoable snackbars and analytics.
- **Semester Boundaries & Exam Days:** Configure optional semester start/end dates and exam schedules so recurring classes automatically pause on holidays, exam days, and outside-term dates.
- **Animated Animal Companions:** On no-class days, holidays, or outside-semester dates, an expressive `AnimalCompanionView` card displays live skip-buffer / target-pace insights and responds to taps (toggleable and customizable in **Look & Feel**).

</details>

<details open>
<summary><strong>2. Scores, Marks Division & SGPA/CGPA Simulator</strong></summary>

- **Theory (50/50) & Lab (60/40) Evaluation:** Track Mid-Sem/Internal, Quizzes, Assignments, and End-Sem marks with live total percentage and grade calculation.
- **High-Contrast Segmented Marks Bar:** Visualizes `Mid/Int`, `Quizzes`, `Asgn/Rec`, and `End-Sem` with distinct `MaterialTheme.colorScheme` segments (`primary`, `secondary`, `tertiary`, `inversePrimary`) and a next-cutoff marker.
- **Target & Pace Overview:** Live bento summary showing **Avg Score** and **Target & Pace** (`courses on target` vs. `courses needing a push` against the semester's `A` cutoff).
- **Interactive What-If Grade Simulator:** Tap scalloped organic grade badges (`A+` through `E`/`F`) to simulate live semester SGPA, cumulative CGPA, and equivalent percentage across custom decimal credits.
- **Multi-Semester Archive Lock:** Completed semesters are automatically protected in read-only mode while contributing to cumulative CGPA.

</details>

<details open>
<summary><strong>3. Timetable, Reminders & Home-Screen Widgets</strong></summary>

- **Weekly Recurring Timetable:** Manage multi-slot weekly schedules (`Lecture`, `Lab`, `Tutorial`) with room numbers, weights, and offline **Professor Autocomplete** populated from saved faculty names.
- **Timetable PDF Attachment & Sharing:** Attach a local timetable PDF or export/share a semester timetable & course bundle as a `.unideck` file.
- **Smart Class Reminders:** Local `AlarmManager` notifications with configurable lead times and boot-completed rescheduling.
- **7 Jetpack Glance Widgets:**
  - `TodaysScheduleWidget` — Today's remaining classes at a glance
  - `LiveNextClassWidget` — Countdown and room info for your upcoming class
  - `AttendanceCapsuleWidget` — Compact overall attendance summary
  - `BufferBadgeWidget` — Safe-bunk buffer status
  - `ExamCompanionWidget` — Upcoming exam countdown
  - `SgpaScoreGaugeWidget` — Live SGPA/score gauge
  - `QuickActionDockWidget` — One-tap shortcuts into key app actions

</details>

<details open>
<summary><strong>4. Look & Feel, Guided Setup & Backups</strong></summary>

- **Guided Onboarding & Setup Wizard:** Companion-led onboarding (also accessible anytime via **Setup Wizard** in Settings) for profile/birthday greeting, initial semester setup, reminder preferences, and `.unideck` backup restore.
- **Font Family Picker with Live Preview:** Preview all 7 typefaces with `Aa`, **Bold**, *Italic*, and <u>Underline</u> formatting toggles before applying app-wide.
- **Adaptive App Icons:** Switch between multiple `<activity-alias>` adaptive launcher icons directly from **Look & Feel**.
- **Dual `.unideck` & `.json` Backups:** Non-destructive safe-merge import, manual export, and scheduled daily rolling backups to a user-chosen SAF folder.

</details>

---

## Architecture & Data Flow

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Material 3 Expressive)"] --> VM["UniDeckViewModel (StateFlow)"]
    VM --> Repo["UniDeckRepository"]
    VM --> Prefs["UserPreferencesRepository (DataStore + Boot Cache)"]
    Repo --> Room["UniDeckDatabase (Room v2 SQLite)"]
    Repo --> Backup["BackupManager (.unideck / .json / SAF)"]
    VM --> Sched["AlarmManager & WorkManager (Reminders & Daily Backup)"]
    VM --> Widget["Jetpack Glance Widgets"]
```

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Language & Concurrency** | Kotlin, Coroutines, `StateFlow` |
| **UI & Design System** | Jetpack Compose, Material 3 Expressive, Compose `Canvas`, Navigation Compose (Type-Safe Routes) |
| **Local Persistence** | Room v2 (SQLite + non-destructive migrations), Jetpack DataStore Preferences |
| **Background & System** | WorkManager, `AlarmManager`, Storage Access Framework (`DocumentFile`), Jetpack Glance App Widgets |
| **Build & Release** | Gradle Kotlin DSL, R8 / ProGuard optimization, GitHub Actions CI |

---

## Building from Source

1. **Clone the repository:**
   ```bash
   git clone https://github.com/babbychilloooo/UniDeck-V4.git
   cd UniDeck-V4
   ```

2. **Open in Android Studio** (Ladybug or newer) with JDK 17+ and Android SDK 36 configured, or build via Gradle:
   ```bash
   ./gradlew assembleDebug
   ```

3. **Release APK (R8 minified):**
   The repository includes `.github/workflows/build-apk.yml` for automated release builds, or you can build locally with release signing env vars (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`):
   ```bash
   ./gradlew assembleRelease
   ```

---

## Project Metadata

- **Application ID:** `io.github.r4hulll.unideck`
- **Min SDK:** `26` (Android 8.0)
- **Target / Compile SDK:** `36`
- **License:** [MIT](LICENSE)
