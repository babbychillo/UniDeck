<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" height="96" alt="UniDeck App Icon" />

# UniDeck

**Material 3 Expressive · 100% Offline Academic Manager for Android**

Track multi-semester attendance, recurring timetables, exam scores, and SGPA/CGPA goals — with **zero accounts**, **zero cloud sync**, **zero ads**, and **zero internet permissions**.

<p>
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/github/v/release/babbychillo/UniDeck?style=flat-square&color=6750A4&labelColor=211F26" alt="Latest Release" />
  </a>
  <a href="https://github.com/babbychillo/UniDeck/actions/workflows/build-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/babbychillo/UniDeck/build-apk.yml?branch=main&style=flat-square&labelColor=211F26" alt="CI Build" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=211F26" alt="Android 8.0+" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-006874?style=flat-square&labelColor=211F26" alt="MIT License" />
  </a>
</p>

<br />

<a href="https://github.com/babbychillo/UniDeck/releases/latest">
  <img src="https://img.shields.io/badge/DOWNLOAD_LATEST_APK-Android_8.0%2B-6750A4?style=for-the-badge&logo=android&logoColor=EADDFF&labelColor=211F26" height="58" alt="Download Latest APK" />
</a>

<br /><br />

[Highlights](#highlights) · [Screenshots](#screenshots) · [Widgets](#interactive-widgets) · [Install](#install) · [Architecture](#architecture)

</div>

---

## <img src="https://api.iconify.design/material-symbols/palette-rounded.svg?color=%236750A4" width="22" height="22" align="absmiddle" /> Material You Design

Crafted around **Material 3 Expressive** — every surface, ring, card, and transition adapts to your wallpaper and personality.

* **Dynamic Wallpaper Theming** — Android 12+ Material You color extraction plus curated 4-quadrant accent wheels and `Tonal Spot`, `Expressive`, and `Vibrant` palette styles.
* **Wavy Expressive Motion** — Wavy live-class progress bars, wavy attendance rings, spring-animated `Can / Abs / Pre` buttons, and Pixel-style blurred-depth navigation transitions.
* **Tonal Surfaces & Pure AMOLED** — Harmonized light and dark tonal elevation hierarchies with a one-tap **True Black AMOLED** toggle and custom typography options.
* **Companion Mascots & 40+ App Icons** — Pick a study buddy (**Rabbit**, **Bee**, **Penguin**, **Cat**) with calm idle loops and choose from 40+ custom launcher icons (`Minimal`, `Mono`, `Glass`, `Neon`, `Scholar`, and animals).

---

## <img src="https://api.iconify.design/material-symbols/auto-awesome-rounded.svg?color=%237F52FF" width="22" height="22" align="absmiddle" /> Highlights

* **Smart Attendance & Split Classes** — Automatic `2×/3×` lab splitting, smart **Mark All** (tap for All Present, long-press for Absent/Cancelled), **Leave Planner**, safe-bunk math, and global calendar holidays across all semesters.
* **4 Bloom Interactive Glance Widgets** — Material 3 Expressive home-screen widgets locked to your live semester — log `Pre / Abs / Can` with instant color feedback, view wavy attendance rings, and check upcoming classes.
* **Timetable, Day-Swaps & App Shortcuts** — 1-tap Saturday/Sunday weekday swaps, hardened exact `AlarmManager` class reminders with a 10s tester, and long-press launcher shortcuts for **Today**, **Scores**, **Timetable**, and **Add Extra Class**.
* **Exam Scores & Smart CGPA Planner** — Per-course customizable 100-mark schemes (`50/50`, `60/40`, `70/30`, or internal-only), What-If grade simulator, Target CGPA sliders, and accurate Cumulative CGPA excluding blank in-progress semesters.
* **100% Offline & Local-First** — Stored entirely on-device in **Room (SQLite)** + **DataStore** with zero `INTERNET` permission, zero telemetry, and zero external APIs.
* **Portable Backups & Timetable Share** — Export or schedule rolling daily `.unideck` / `.json` backups via SAF, or share just your semester's timetable and courses so classmates can import it in one tap.

---

## <img src="https://api.iconify.design/material-symbols/photo-library-rounded.svg?color=%23006874" width="22" height="22" align="absmiddle" /> Screenshots

<p align="center">
  <img src="screenshots/attendance-db.png" alt="Today Timeline & Live Class" width="23%" />
  <img src="screenshots/course.png" alt="Courses & Leave Planner" width="23%" />
  <img src="screenshots/subject-detail.png" alt="Subject Analytics & Trend" width="23%" />
  <img src="screenshots/scores-db.png" alt="Exam Scores & SGPA" width="23%" />
</p>

<p align="center">
  <img src="screenshots/timetable-db.png" alt="Weekly Timetable" width="30%" />
  <img src="screenshots/widgets.png" alt="Bloom Interactive Glance Widgets" width="30%" />
  <img src="screenshots/look-n-feel.png" alt="Material 3 Theme Studio" width="30%" />
</p>

---

## <img src="https://api.iconify.design/material-symbols/widgets-rounded.svg?color=%237D5260" width="22" height="22" align="absmiddle" /> Interactive Widgets

Four Material 3 Expressive **Jetpack Glance** home-screen widgets synced to your active semester:

| Widget | Size | Description |
| :--- | :--- | :--- |
| **Today's Schedule** | `4×2` / `4×4` | Scrollable class list with compact time pills and interactive `Can / Abs / Pre` buttons (`✓ Pre`, `✕ Abs`, `— Can`). |
| **Attendance Ring** | `2×2` | Wavy progress ring showing live semester `%` and safe-bunk / recovery buffer. |
| **Academic Bento** | `4×4` | Date header, wavy Attendance ring + Est. SGPA squircles, and an **Up next** card for upcoming classes. |
| **Two-Week Calendar** | `4×2` | 14-day tonal strip highlighting today with indicator dots for exams, holidays, and logged classes. |

---

## <img src="https://api.iconify.design/material-symbols/download-rounded.svg?color=%232E7D32" width="22" height="22" align="absmiddle" /> Install

<p align="center">
  <a href="https://github.com/babbychillo/UniDeck/releases/latest">
    <img src="https://img.shields.io/badge/GET_UNIDECK_APK-GitHub_Releases-6750A4?style=for-the-badge&logo=github&logoColor=EADDFF&labelColor=211F26" height="52" alt="Get UniDeck APK" />
  </a>
</p>

1. Download the signed APK from [**GitHub Releases**](https://github.com/babbychillo/UniDeck/releases/latest) (requires **Android 8.0+**).
2. Open the APK and allow installation from your browser or file manager.
3. *(Optional)* Add `https://github.com/babbychillo/UniDeck` to [**Obtainium**](https://github.com/ImranR98/Obtainium) to track and install new releases automatically.

---

## <img src="https://api.iconify.design/material-symbols/account-tree-rounded.svg?color=%23625B71" width="22" height="22" align="absmiddle" /> Architecture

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
<summary><strong>Tech Stack & Build from Source</strong></summary>

* **Language & UI:** Kotlin, Coroutines, `StateFlow`, Jetpack Compose, Material 3 Expressive
* **Storage & Widgets:** Room (SQLite), Jetpack DataStore, Jetpack Glance
* **Background & CI:** `AlarmManager`, WorkManager, SAF, R8/ProGuard, GitHub Actions
* **Metadata:** `io.github.r4hulll.unideck` · Min SDK `26` · Target SDK `36` · Zero Network Permissions

```bash
git clone https://github.com/babbychillo/UniDeck.git
cd UniDeck
./gradlew assembleDebug
```

</details>

---

## <img src="https://api.iconify.design/material-symbols/smart-toy-rounded.svg?color=%234285F4" width="22" height="22" align="absmiddle" /> Built with AI

**UniDeck** was designed, architected, and built with the help of **Gemini** and **Antigravity** — combining human product vision, UI/UX direction, and real-world student testing with AI-assisted coding, refactoring, and debugging workflows.

---

<div align="center">
  <sub>Licensed under the <a href="LICENSE">MIT License</a> · <a href="https://github.com/babbychillo/UniDeck">GitHub</a> · <a href="https://github.com/babbychillo/UniDeck/releases/latest">Releases</a></sub>
</div>
