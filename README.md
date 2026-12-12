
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

<br /><br />

[Screenshots](#-screenshots) • [Highlights](#-highlights) • [Widgets](#-interactive-widgets) • [Install](#-install) • [Architecture](#-architecture) • [Built with AI](#-built-with-ai)

</div>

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
        <img src="screenshots/widgets.png" alt="Bloom Interactive Glance Widgets" width="100%" /><br />
        <sub><b>Bloom Glance Widgets</b></sub>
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
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/attendance_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/attendance_light.svg">
        <img alt="Attendance" src="assets/icons/attendance_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>Smart Attendance &amp; Split Classes</strong><br />
      Automatic <code>2×/3×</code> lab splitting, smart <strong>Mark All</strong> (tap for All Present, long-press for Absent/Cancelled), <strong>Leave Planner</strong>, safe-bunk math, and global calendar holidays across all semesters.
    </td>
    <td width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/widgets_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/widgets_light.svg">
        <img alt="Bloom Widgets" src="assets/icons/widgets_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>4 Bloom Interactive Glance Widgets</strong><br />
      Material 3 Expressive home-screen widgets locked to your live semester—log <code>Pre / Abs / Can</code> with instant color feedback, view wavy attendance rings, and check upcoming classes.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/timetable_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/timetable_light.svg">
        <img alt="Timetable" src="assets/icons/timetable_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>Timetable, Day-Swaps &amp; App Shortcuts</strong><br />
      1-tap Saturday/Sunday weekday swaps, hardened exact <code>AlarmManager</code> class reminders with a 10s tester, and long-press launcher shortcuts for <strong>Today</strong>, <strong>Scores</strong>, <strong>Timetable</strong>, and <strong>Add Extra Class</strong>.
    </td>
    <td width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/scores_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/scores_light.svg">
        <img alt="Scores & CGPA" src="assets/icons/scores_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>Exam Scores &amp; Smart CGPA Planner</strong><br />
      Per-course customizable 100-mark schemes (<code>50/50</code>, <code>60/40</code>, <code>70/30</code>, or internal-only), What-If grade simulator, Target CGPA sliders, and accurate Cumulative CGPA excluding blank in-progress semesters.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/offline_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/offline_light.svg">
        <img alt="Offline & Private" src="assets/icons/offline_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>100% Offline &amp; Material You</strong><br />
      Stored locally in <strong>Room (SQLite)</strong> + <strong>DataStore</strong> with zero <code>INTERNET</code> permission. Full Android 12+ wallpaper theming, <code>Tonal Spot / Expressive / Vibrant</code> palettes, and curated accent wheels.
    </td>
    <td width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="assets/icons/backup_dark.svg">
        <source media="(prefers-color-scheme: light)" srcset="assets/icons/backup_light.svg">
        <img alt="Portable Backups" src="assets/icons/backup_light.svg" width="24" align="absmiddle">
      </picture>
      &nbsp;<strong>Portable Backups &amp; Timetable Share</strong><br />
      Export or schedule rolling daily <code>.unideck</code> / <code>.json</code> backups via SAF, or share just your semester's timetable and courses so classmates can import it in one tap.
    </td>
  </tr>
</table>

---

## <picture><source media="(prefers-color-scheme: dark)" srcset="assets/icons/widgets_dark.svg"><source media="(prefers-color-scheme: light)" srcset="assets/icons/widgets_light.svg"><img alt="Interactive Widgets" src="assets/icons/widgets_light.svg" width="22" align="absmiddle"></picture> Interactive Widgets

| Widget | Size | What You Can Do on the Home Screen |
| :--- | :---: | :--- |
| **Today's Schedule** | `4×2` / `4×4` | Scrollable class list with compact time pills and interactive `Can / Abs / Pre` buttons (`✓ Pre`, `✕ Abs`, `— Can`) |
| **Attendance Ring** | `2×2` | Material 3 Expressive wavy progress ring showing live semester `%` and safe-bunk / recovery buffer |
| **Academic Bento** | `4×4` | Date header, wavy Attendance ring + Est. SGPA squircles, and an **"Up next"** card for upcoming classes |
| **Two-Week Calendar** | `4×2` | 14-day tonal strip highlighting today with indicator dots for exams, holidays, and logged classes |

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
    VM <--> Widget["4 Bloom Interactive Glance Widgets"]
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

