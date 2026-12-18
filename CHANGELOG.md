# Changelog

All notable changes to UniDeck are documented in this file.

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
