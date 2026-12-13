# UniDeck `preview` Release & QA Checklist

> Note: Per repo preference, local `gradlew` tests were not executed here. Run these checks in CI or on a test device before promoting `preview` to `main`.

## 1. Unit Tests
Run in CI / local build machine:
```bash
./gradlew testDebugUnitTest
```
New test suites added on `preview`:
- `AttendanceStatusRulesTest` — Medical/Duty/Extra/Late rules, legacy `DUTY_LEAVE`, streaks, trends, component breakdown.
- `AttendanceTargetOverrideTest` — Global fallback, per-component overrides, per-course overrides, strictest resolution, safe-miss math.
- `EndSemTargetCalculatorTest` — Missing-internal suppression, entered-End-Sem suppression, Audit/Relative suppression, `89.0` vs `90.0` boundary, Lab 60/40.
- `TimetableImportParserTest` — CSV template parsing, AM/PM & 24h times, OCR text parsing.
- `AttendancePercentFormatterTest` — `275/309 -> 89`, `125/132 -> 95`, `307/344 -> 89`, `47/52 -> 90`, `16/17 -> 94`.
- `SemesterStateTest` — Same-calendar-year archived lock (Sem II), real current vs viewed vs archived.
- `RegressionSuiteTest` — Safe-miss (`47/52 -> 10`, `17/18 -> 4`), max-possible (`55/56 = 98.2%`), Sem IV SGPA (`9.38`), `89.99` vs `90.00` cutoff boundary.

## 2. UI Screenshot Matrix (360dp width)
Capture and verify zero overlaps/clipping across:
- **Screens:** Today, Courses, Scores (collapsed & expanded), Exam Insights sheet, Settings, Subject Detail (Overview & Audit Log).
- **Themes:** Light, Dark, Pitch-Black AMOLED.
- **Font Scales:** 100% and 130%.
- **Specific checks:**
  - Floating `+` FAB never overlaps last card's `Pre` button; hides on scroll-down, shows on scroll-up.
  - `Cxl` button shows cancel icon; long-press tooltips work for `Cxl`, `Abs`, `Pre`.
  - Long course names wrap to `maxLines = 2` with ellipsis and never touch the percentage ring.
  - Setup wizard background is opaque (no screen bleed behind `Stage 1 of 7`) and Stage 7 has clean side margins.
  - Remaining Classes & Audit Log filter chips show edge fades when horizontally scrollable.
  - Semester dropdown has elevation, offset, and dimming scrim.
  - Exam Insights sheet sits below `Sem IV` pill with scrim, shows `LAB` tags + hatched bars + dynamic `A`/`A+` ticks.

## 3. Room Database Migration Check
- Verify upgrade from schema **v11 → v12** (`MIGRATION_11_12` adds `courses.shortName TEXT NOT NULL DEFAULT ''`).
- Verify existing `attendance_logs.status = 'DUTY_LEAVE'` rows are preserved and count as present under default rules.
- Verify exporting and re-importing an older `.unideck` backup succeeds cleanly (`ignoreUnknownKeys = true`).

## 4. R8 / Minify & Release Build Check
- Build `./gradlew assembleRelease` with `isMinifyEnabled = true` and `isShrinkResources = true`.
- Confirm `@Serializable` models (`UserPreferences`, `AttendanceStatusRules`, `AcademicTaskItem`, `CourseEntity`), Room DAOs/entities, and bundled ML Kit (`com.google.mlkit:text-recognition`) run without `ClassNotFoundException` or missing fields.

## 5. Widgets (Reboot & App Update)
- Place **Today's Schedule**, **Live Class**, **Attendance Ring**, and **SGPA** widgets.
- Confirm quick-mark taps update Room atomically and refresh all widgets without opening the app.
- Confirm widgets always show the **real current non-archived semester**, even while viewing an archived semester in-app.
- Confirm `Done - next: <Day> <HH:mm> <CODE> (in Xd)` appears when all today's classes are marked, and `No classes today` on holidays/free days.
- Confirm midnight refresh updates all widgets via `ExamRadarMidnightReceiver` and reboot restores alarms via `BootCompletedReceiver`.

## 6. Permissions & Offline Verification
- Verify **no `INTERNET` permission** exists in merged manifest (ML Kit model is bundled offline).
- Verify API 33+ runtime `POST_NOTIFICATIONS` prompt works for Class Reminders, Skip Tomorrow alerts, and Planner reminders.
- Verify PDF attendance report & Semester Wrapped PNG share cleanly via `FileProvider` + system share sheet.

## 7. Accessibility Scan
- Verify secondary text (`onSurfaceVariant`) contrast ≥ **4.5:1** in Light, Dark, and AMOLED themes.
- Verify all attendance action pills and bottom nav tabs have **≥ 48dp** touch targets.
- Verify TalkBack reads rings, bottom nav tabs (`selected` state), and action pills (`Cancelled` / `Absent` / `Present`).
- Verify companion animations pause when system **Remove animations** (`ANIMATOR_DURATION_SCALE = 0`) is enabled.
