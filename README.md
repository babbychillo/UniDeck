<div align="center">

<img src="https://api.iconify.design/material-symbols/school-rounded.svg?color=%237F52FF" width="76" height="76" alt="UniDeck Icon" />

# UniDeck

**100% Offline, Privacy-First Academic Manager for Android**

[![Release](https://img.shields.io/github/v/release/babbychillo/UniDeck?style=for-the-badge&logo=github&color=6750A4)](https://github.com/babbychillo/UniDeck/releases/latest)
[![CI Build](https://img.shields.io/github/actions/workflow/status/babbychillo/UniDeck/build-apk.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=Build)](https://github.com/babbychillo/UniDeck/actions/workflows/build-apk.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Built with AI](https://img.shields.io/badge/Built_with-Gemini_%26_Antigravity-4285F4?style=for-the-badge&logo=googlegemini&logoColor=white)](#-built-with-ai)
[![License: MIT](https://img.shields.io/badge/License-MIT-006874?style=for-the-badge)](LICENSE)

<br />

Track multi-semester attendance, recurring timetables, exam scores, and SGPA/CGPA goals — with **zero accounts**, **zero cloud sync**, **zero ads**, and **zero internet permissions**.

<br />

<a href="https://github.com/babbychillo/UniDeck/releases/latest"><img src="https://img.shields.io/badge/Download_Latest_APK-6750A4?style=for-the-badge&logo=android&logoColor=white" height="40" alt="Download Latest APK" /></a>
&nbsp;

<br /><br />

[Screenshots](#-screenshots) • [Highlights](#-highlights) • [Widgets](#-interactive-widgets) • [Install](#-install) • [Architecture](#-architecture) • [Built with AI](#-built-with-ai)

</div>

<!-- Attendance -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/attendance_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/attendance_light.svg">
  <img alt="Attendance" src="assets/icons/attendance_light.svg" width="28" align="absmiddle">
</picture>

<!-- Bloom Widgets -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/widgets_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/widgets_light.svg">
  <img alt="Bloom Widgets" src="assets/icons/widgets_light.svg" width="28" align="absmiddle">
</picture>

<!-- Timetable -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/timetable_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/timetable_light.svg">
  <img alt="Timetable" src="assets/icons/timetable_light.svg" width="28" align="absmiddle">
</picture>

<!-- Scores & CGPA -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/scores_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/scores_light.svg">
  <img alt="Scores & CGPA" src="assets/icons/scores_light.svg" width="28" align="absmiddle">
</picture>

<!-- Offline & Private -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/offline_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/offline_light.svg">
  <img alt="Offline & Private" src="assets/icons/offline_light.svg" width="28" align="absmiddle">
</picture>

<!-- Portable Backups -->
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/icons/backup_dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="assets/icons/backup_light.svg">
  <img alt="Portable Backups" src="assets/icons/backup_light.svg" width="28" align="absmiddle">
</picture>

---

## <img src="https://api.iconify.design/material-symbols/photo-library-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%">
        <img src="screenshots/attendance-db.png" alt="Today Timeline & Live Class" width="100%" /><br />
        <sub><b>Today &amp; Live Class</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="screenshots/course.png" alt="Courses & Leave Planner" width="100%" /><br />
        <sub><b>Courses &amp; Leave Planner</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="screenshots/subject-detail.png" alt="Subject Analytics & Trend" width="100%" /><br />
        <sub><b>Subject Analytics</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="screenshots/scores-db.png" alt="Exam Scores & SGPA" width="100%" /><br />
        <sub><b>Exam Scores &amp; SGPA</b></sub>
      </td>
    </tr>
  </table>
  <table>
    <tr>
      <td align="center" width="33%">
        <img src="screenshots/timetable-db.png" alt="Weekly Timetable" width="100%" /><br />
        <sub><b>Weekly Timetable</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/widgets.png" alt="Interactive Glance Widgets" width="100%" /><br />
        <sub><b>Interactive Glance Widgets</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/look-n-feel.png" alt="Material 3 Theme Studio" width="100%" /><br />
        <sub><b>Material 3 Theme Studio</b></sub>
      </td>
    </tr>
  </table>
</div>

---

## <img src="https://api.iconify.design/material-symbols/auto-awesome-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Highlights

<table>
  <tr>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/event-available-rounded.svg?color=%237F52FF" width="20" height="20" align="absmiddle" /> <strong>Live Timeline &amp; Attendance Math</strong><br />
      Wavy live-class progress bar, spring-animated <code>Can / Abs / Pre</code> logging, <strong>Leave Planner</strong>, safe-bunk buffer calculations, and per-subject attendance trend graphs.
    </td>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/trending-up-rounded.svg?color=%2338BDF8" width="20" height="20" align="absmiddle" /> <strong>Scores &amp; Smart CGPA Planner</strong><br />
      Number-first <strong>SGPA</strong> &amp; <strong>Standing</strong> bento cards, Theory (<code>50/50</code>) &amp; Lab (<code>60/40</code>) mark splits, interactive What-If grade simulator, and Target CGPA sliders.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/palette-rounded.svg?color=%23F472B6" width="20" height="20" align="absmiddle" /> <strong>Material 3 Expressive &amp; Material You</strong><br />
      Android 12+ wallpaper theming, <code>Tonal Spot / Expressive / Vibrant</code> palettes, curated 4-quadrant accent wheels, Pure AMOLED toggle, 7 bundled fonts, and adaptive icons.
    </td>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/widgets-rounded.svg?color=%233DDC84" width="20" height="20" align="absmiddle" /> <strong>7 Interactive Glance Widgets</strong><br />
      Log attendance, mark all classes present, cycle courses, and monitor live classes, SGPA, or exam countdowns straight from your home screen.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/notifications-active-rounded.svg?color=%23FFB74D" width="20" height="20" align="absmiddle" /> <strong>Hardened Exact Reminders</strong><br />
      Reliable <code>AlarmManager</code> class alerts with boot rescheduling, OEM permission diagnostics, and a built-in <strong>10-second Test Reminder</strong>.
    </td>
    <td width="50%">
      <img src="https://api.iconify.design/material-symbols/shield-lock-rounded.svg?color=%2300BFA5" width="20" height="20" align="absmiddle" /> <strong>100% Offline &amp; Portable Backups</strong><br />
      Stored locally in <strong>Room (SQLite)</strong> + <strong>DataStore</strong> with no <code>INTERNET</code> permission. Export, share, or schedule daily rolling <code>.unideck</code> / <code>.json</code> backups via SAF.
    </td>
  </tr>
</table>

---

## <img src="https://api.iconify.design/material-symbols/widgets-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Interactive Widgets

| Widget | Size | What You Can Do on the Home Screen |
| :--- | :---: | :--- |
| **Today's Schedule** | `4×2` / `4×3` | Stacked tonal class pills with inline `Can / Abs / Pre` logging |
| **Live & Next Class** | `4×2` | Wavy progress bar, time remaining, and one-tap attendance buttons |
| **Attendance Capsule** | `2×1` | Tap to cycle Overall `%` vs. Lowest / At-Risk course |
| **75% Buffer Badge** | `2×2` | Scalloped skip/attend badge with `<` / `>` course cycling |
| **SGPA & Score Gauge** | `2×2` | Radial arc ring cycling Est. SGPA, Avg `%`, and Best/Lowest |
| **Quick Action Dock** | `4×1` | 4 deep-link shortcuts (`Today`, `Courses`, `Scores`, `Timetable`) + `All Pre` |
| **Exam Countdown / Free Day** | `2×2` | Upcoming exam countdown, or your active Study Buddy on breaks |

---

## <img src="https://api.iconify.design/material-symbols/download-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Install

1. Download the signed `.apk` from [**GitHub Releases**](https://github.com/babbychillo/UniDeck/releases/latest) (Android 8.0+).
2. Open the file and allow installation from your browser or file manager if prompted.

> [!TIP]
> Want automatic updates without a Play Store? Add `https://github.com/babbychillo/UniDeck` to [**Obtainium**](https://github.com/ImranR98/Obtainium) to track and install new GitHub Releases directly.

---

## <img src="https://api.iconify.design/material-symbols/account-tree-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Material 3 Expressive)"] --> VM["UniDeckViewModel (StateFlow)"]
    VM --> Repo["UniDeckRepository"]
    VM --> Prefs["UserPreferencesRepository (DataStore)"]
    Repo --> Room["UniDeckDatabase — Room (SQLite)"]
    Repo --> Backup["BackupManager (.unideck / .json / SAF)"]
    VM --> Sched["Exact AlarmManager & WorkManager"]
    VM <--> Widget["7 Interactive Jetpack Glance Widgets"]
```

<details>
<summary><strong><img src="https://api.iconify.design/material-symbols/terminal-rounded.svg?color=%237F52FF" width="18" height="18" align="absmiddle" /> Tech Stack &amp; Build from Source</strong></summary>

<br />

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin, Coroutines, `StateFlow`, Jetpack Compose, Material 3 Expressive |
| **Storage & Widgets** | Room (SQLite), Jetpack DataStore, Jetpack Glance |
| **Background & CI** | `AlarmManager`, WorkManager, SAF, R8/ProGuard, GitHub Actions |
| **Metadata** | `io.github.r4hulll.unideck` • Min SDK `26` • Target SDK `36` • Zero Network Permissions |

```bash
git clone https://github.com/babbychillo/UniDeck.git
cd UniDeck
./gradlew assembleDebug
```

</details>

---

## <img src="https://api.iconify.design/material-symbols/smart-toy-rounded.svg?color=%234285F4" width="22" height="22" align="absmiddle" /> Built with AI

<img src="https://cdn.simpleicons.org/googlegemini/4285F4" width="18" height="18" align="absmiddle" /> **UniDeck** was designed, architected, and built with the help of **Gemini** and **Antigravity** — combining human product vision, UI/UX direction, and real-world student testing with AI-assisted coding, refactoring, and debugging workflows.
