<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" height="96" alt="UniDeck App Icon" />

<h3>A modern, offline-first academic manager for Android.</h3>

<p>
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/badge/DOWNLOAD_LATEST_APK-GitHub_Releases-6750A4?style=for-the-badge&logo=github&logoColor=EADDFF&labelColor=211F26" height="48" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/ImranR98/Obtainium">
    <img src="https://img.shields.io/badge/TRACK_UPDATES-Obtainium-006874?style=for-the-badge&logo=android&logoColor=9CF0F7&labelColor=211F26" height="48" alt="Track with Obtainium" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=211F26" alt="Android 8.0+" />
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/github/v/release/babbychillo/UniDeck?style=flat-square&color=6750A4&labelColor=211F26" alt="Latest Release" />
  </a>
  <a href="https://github.com/babbychillo/UniDeck/actions/workflows/build-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/babbychillo/UniDeck/build-apk.yml?branch=main&style=flat-square&labelColor=211F26" alt="CI Build" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-006874?style=flat-square&labelColor=211F26" alt="MIT License" />
  </a>
  <img src="https://img.shields.io/badge/Storage-Local--First-7F52FF?style=flat-square&labelColor=211F26" alt="Local-First" />
</p>

<p>
  Built with Jetpack Compose and Material 3 Expressive for fast, fluid academic tracking.<br>
  Zero accounts, zero cloud sync, and zero ads — your semester stays completely on your device.
</p>

<p>
  <a href="#download"><b>Download</b></a> ·
  <a href="#features"><b>Features</b></a> ·
  <a href="#screenshots"><b>Screenshots</b></a> ·
  <a href="#widgets"><b>Widgets</b></a> ·
  <a href="#license"><b>License</b></a>
</p>

</div>

---

## Why UniDeck?

Most college attendance trackers are cluttered with ads, forced sign-ins, slow web wrappers, or break the moment you lose campus reception. Checking whether you can safely skip one lecture shouldn't require a cloud account.

UniDeck fixes that. Everything lives locally on your phone in a clean Material 3 Expressive interface designed around how real semesters actually work — split labs, weekday swaps, custom marking schemes, archived terms, and home-screen widgets that update in one tap.

---

<a id="features"></a>

## Features

### Attendance
- **Smart Today Timeline** — Track daily classes with automatic `2×/3×` lab splitting, live class progress, and a quick circular rounded Undo button beside `Mark All`.
- **Per-Subject Attendance Goals** — Default every course to `75%`, or set custom per-subject targets (`50%`–`100%`) with preset chips and fine-tuning.
- **Interactive 12-Week Heatmap** — Tap any rounded-square day cell to inspect status meaning, session counts, and notes over a smooth blurred/scrimmed floating card.
- **Semester Wrapped** — Generate an attendance-only recap card for any active or archived semester styled automatically from your active theme, ready to share offline as a PNG.
- **Archived Semester Analysis** — Tap any archived semester summary card to inspect course-by-course final percentages, margins, session breakdowns, and streaks.
- **Leave Planner & Safe-Bunk Math** — Plan absences ahead of time, track global holidays across semesters, and see exact safe-miss or recovery counts.

### Timetable & Reminders
- **In-App Timetable & Day Swaps** — Organize Monday–Saturday slots with a docked circular `+` button, one-tap Saturday/Sunday swaps, and compact card clearance.
- **Offline Timetable PDF** — Store a private local copy of your official timetable PDF per semester with pinch-to-zoom, rotation, reset, and clean empty-state layout.
- **Exact Local Reminders** — Hardened `AlarmManager` class reminders with a quick tester, plus long-press launcher shortcuts for Today, Scores, Timetable, and Add Extra Class.
- **Birthday Banner & Notification** — Optional local profile storing your name and birthdate for daily greetings, a dismissible birthday banner, and a local birthday notification.

### Exam Scores & Grades
- **Customizable Marking Schemes** — Configure per-course 100-mark splits (`50/50`, `60/40`, `70/30`, or internal-only) with instant recomputation.
- **Exam Insights Sheet** — Smooth swipe-to-dismiss bottom sheet with Internal vs. End-Sem averages, diagonal-hatched lab vs. solid theory comparison bars, and a clean 3-column `Course | Current | Next Target` table.
- **SGPA & CGPA Planner** — What-If grade simulator, Target CGPA sliders, and accurate Cumulative CGPA excluding blank in-progress semesters.

<a id="widgets"></a>

### Interactive Widgets
Four Material 3 Expressive **Jetpack Glance** home-screen widgets synced directly to your live semester:

| Widget | Size | Description |
| :--- | :--- | :--- |
| **Today's Schedule** | `4×2` / `4×4` | Scrollable class list with compact time pills and interactive `Can / Abs / Pre` buttons. |
| **Attendance Ring** | `2×2` | Wavy progress ring showing live semester `%` and safe-bunk / recovery buffer. |
| **Academic Bento** | `4×4` | Date header, wavy Attendance ring + Est. SGPA squircles, and an **Up next** card. |
| **Two-Week Calendar** | `4×2` | 14-day tonal strip highlighting today with indicator dots for exams, holidays, and logs. |

### Privacy & Data
- **Local-First Storage** — All semesters, courses, logs, and notes stay on-device in **Room (SQLite)** and **DataStore** with zero accounts, zero telemetry, and zero cloud sync.
- **Portable Backups** — Export or schedule rolling daily `.unideck` / `.json` backups via SAF.
- **Clean Timetable Sharing** — Share single or multiple semesters with classmates; custom per-course attendance goals automatically normalize to `75%` on import.
- **Manual Update Check** — Optional on-demand **Settings → About → Check for Updates** queries GitHub Releases only when tapped; the core app stays offline.

### Appearance
- **Dynamic Material You** — Android 12+ wallpaper color extraction plus curated accent swatches and `Tonal Spot`, `Expressive`, and `Vibrant` palette styles.
- **Dark-First & Pure AMOLED** — Harmonized light and dark tonal elevation hierarchies with a one-tap **True Black `#000000` AMOLED** toggle.
- **Docked Expressive Motion** — Compact circular `+` action docked beside the floating navigation pill with a playful pop-out animation on scroll and tab switches.
- **Companions & 40+ Icons** — Pick a study buddy (**Rabbit**, **Bee**, **Penguin**, **Cat**) and switch between 40+ adaptive launcher icons.

---

<a id="screenshots"></a>

## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center">
      <b>Today Timeline</b><br>
      <img src="screenshots/attendance-db.png" width="240" alt="Today Timeline & Live Class" />
    </td>
    <td align="center">
      <b>Courses & Leave Planner</b><br>
      <img src="screenshots/course.png" width="240" alt="Courses & Leave Planner" />
    </td>
    <td align="center">
      <b>Subject Analytics</b><br>
      <img src="screenshots/subject-detail.png" width="240" alt="Subject Analytics & Trend" />
    </td>
  </tr>
</table>

<details>
<summary><b>More screenshots</b></summary>

<table>
  <tr>
    <td align="center">
      <b>Exam Scores & SGPA</b><br>
      <img src="screenshots/scores-db.png" width="240" alt="Exam Scores & SGPA" />
    </td>
    <td align="center">
      <b>Weekly Timetable</b><br>
      <img src="screenshots/timetable-db.png" width="240" alt="Weekly Timetable" />
    </td>
    <td align="center">
      <b>Interactive Widgets</b><br>
      <img src="screenshots/widgets.png" width="240" alt="Bloom Interactive Glance Widgets" />
    </td>
  </tr>
  <tr>
    <td align="center">
      <b>Material 3 Theme Studio</b><br>
      <img src="screenshots/look-n-feel.png" width="240" alt="Material 3 Theme Studio" />
    </td>
    <td align="center"></td>
    <td align="center"></td>
  </tr>
</table>

</details>

</div>

---

<a id="download"></a>

## Download

### Latest Release

<p align="center">
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/badge/GET_UNIDECK_APK-GitHub_Releases-6750A4?style=for-the-badge&logo=github&logoColor=EADDFF&labelColor=211F26" height="48" alt="Get UniDeck APK" />
  </a>
  <a href="https://github.com/ImranR98/Obtainium">
    <img src="https://img.shields.io/badge/ADD_TO-Obtainium-006874?style=for-the-badge&logo=android&logoColor=9CF0F7&labelColor=211F26" height="48" alt="Add to Obtainium" />
  </a>
</p>

1. Download the latest APK from [**GitHub Releases**](https://github.com/babbychillo/UniDeck/releases/latest).
2. Open the APK and allow installation from your browser or file manager.
3. *(Optional)* Add `https://github.com/babbychillo/UniDeck` to [**Obtainium**](https://github.com/ImranR98/Obtainium) to track future releases.

### Requirements
- **Minimum Requirement:** Android 8.0+ (API 26)
- **Target SDK:** Android 16 (API 36)
- **Package ID:** `io.github.r4hulll.unideck`

<details>
<summary><b>Architecture & Build from Source</b></summary>

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Material 3 Expressive)"] --> VM["UniDeckViewModel (StateFlow)"]
    VM --> Repo["UniDeckRepository"]
    VM --> Prefs["UserPreferencesRepository (DataStore)"]
    Repo --> Room["UniDeckDatabase — Room (SQLite)"]
    Repo --> Backup["BackupManager (.unideck / .json / SAF)"]
    VM --> Sched["AlarmManager & WorkManager"]
    VM <--> Widget["4 Bloom Interactive Glance Widgets"]
```

```bash
git clone https://github.com/babbychillo/UniDeck.git
cd UniDeck
./gradlew assembleDebug
```

</details>

---

## 🙏 Acknowledgments

UniDeck builds on great open-source Android tools and design ecosystems:

- **[Jetpack Compose & Material 3](https://developer.android.com/compose):** Modern declarative UI and expressive Material You components.
- **[Room & DataStore](https://developer.android.com/training/data-storage):** Fast, reliable on-device SQLite and preference persistence.
- **[Jetpack Glance](https://developer.android.com/develop/ui/compose/glance):** Compose-based interactive home-screen widgets.
- **[Kotlin Coroutines & Serialization](https://kotlinlang.org/docs/coroutines-overview.html):** Clean asynchronous state flows and portable `.unideck` backups.
- **[Obtainium](https://github.com/ImranR98/Obtainium):** Direct release tracking from GitHub without third-party app stores.
- **Gemini & Antigravity:** AI-assisted architecture, refactoring, and debugging alongside human product design and testing.

---

<a id="license"></a>

## 📄 License & Copyright

UniDeck is open-source software licensed under the **[MIT License](LICENSE)**.

Copyright © 2026 UniDeck Contributors.

> 🚨 **For Developers:**
> Feel free to use, modify, and distribute UniDeck in accordance with the MIT License. Please preserve the copyright and license notice in copies or substantial portions of the software.

---

## Star History

<a href="https://star-history.com/#babbychillo/UniDeck&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=babbychillo/UniDeck&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=babbychillo/UniDeck&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=babbychillo/UniDeck&type=Date" width="100%" />
  </picture>
</a>

---

<div align="center">
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/badge/UniDeck-Open_Source_Academic_Manager-6750A4?style=for-the-badge&logo=github&logoColor=EADDFF&labelColor=211F26" height="44" alt="UniDeck on GitHub" />
  </a>
  <br><br>
  <sub>Made with ❤️ for students · <a href="LICENSE">MIT License</a> · <a href="https://github.com/babbychillo/UniDeck">GitHub</a> · <a href="https://github.com/babbychillo/UniDeck/releases/latest">Releases</a></sub>
</div>
