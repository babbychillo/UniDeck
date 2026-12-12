# UniDeck Animation Vault (`animations-vault/`)

> **Non-Compiled Archive Notice:** Everything inside `animations-vault/` sits strictly outside `app/src/` so Gradle and R8 never compile, bundle, or affect APK size or runtime performance. These presets are preserved for on-demand recall.

---

## Recall Contract & Safety Rules

Any recalled preset **must** obey the following contract:
- **State Parameters:**
  - Free Day presets consume `companionId` (`speciesKey`: `"rabbit"`, `"bee"`, `"penguin"`, `"cat"`), `isEnabled` (`companionEnabled: Boolean`), `hapticsEnabled: Boolean`, and stage height (`116.dp` streamlined default, or `196.dp` for full scenic vignettes).
  - Settings Mechanic Hero presets consume `companionId` (`selectedCompanion: String`), `isEnabled` (`companionEnabled: Boolean`), `hapticsEnabled: Boolean`, and header height (`192.dp`).
- **Strict Boundary — Never Touch:**
  - `UniDeckApp.kt` navigation graph or transitions
  - `NavHostController` `ViewModelStore` / `LifecycleOwner` binding
  - `AndroidManifest.xml`
  - `SettingsScreen` layout rules (clean left-aligned bold `Settings` header)
  - Any of the 7 home-screen widget receivers (`AttendanceRingWidget`, `CourseBunkWidget`, `ExamRadarWidget`, `LiveClassWidget`, `SgpaCardWidget`, `SubjectExamRadarWidget`, `TodaysScheduleWidget`)

---

## 1. Free Day Scenic Backdrops (`animations-vault/freeday-scenic-backdrops/`)

Feathered (`BlendMode.DstIn` radial vignette) environment layers removed from the live Free Day screen.

| File | Preset Name & Mood/Vibe | Target Companion & Screen | Dependencies & Notes |
|---|---|---|---|
| `RabbitMeadowDuskBackdrop.kt` | **Clover Meadow & Dandelion Dusk** (*Scenic Vignettes* — warm dusk glow, sage hills, swaying clover tufts, 14 drifting/scattering dandelion seed motes) | `Rabbit` (`"rabbit"`) — `Free Day` only | Uses `FreeDayCompanionFrameState`, `FreeDayCompanionMood`, `RabbitMeadowDuskCache`. Recommended stage height: `196.dp`. |
| `BeeSunbeamHoneycombBackdrop.kt` | **Warm Sunbeam & Honeycomb Bokeh** (*Scenic Vignettes* — diagonal honey-gold sunbeam, 5 drifting hex bokeh outlines, swaying white daisies) | `Bee` (`"bee"`) — `Free Day` only | Uses `FreeDayCompanionFrameState`, `FreeDayCompanionMood`, `BeeSunbeamHoneycombCache`. Recommended stage height: `196.dp`. |
| `PenguinPolarAuroraBackdrop.kt` | **Polar Aurora & Snow Drift** (*Scenic Vignettes* — dual-harmonic aurora ribbon, snow slope, 12 parallax frost motes) | `Penguin` (`"penguin"`) — `Free Day` only | Uses `FreeDayCompanionFrameState`, `PenguinPolarAuroraCache`. Recommended stage height: `196.dp`. |
| `CatTwilightSunbeamBackdrop.kt` | **Sunbeam & Crescent Twilight** (*Scenic Vignettes* — twilight mist, 10 twinkling stars, crescent moon, warm diagonal sunbeam) | `Cat` (`"cat"`) — `Free Day` only | Uses `FreeDayCompanionFrameState`, `FreeDayCompanionMood`, `CatTwilightSunbeamCache`. Recommended stage height: `196.dp`. |

---

## 2. Free Day Full Trick Packs (`animations-vault/freeday-tricks-full/`)

Full `196.dp` stage + choreographed 4-phase trick packs, particle emitters, and rolling-cadence frustration / one-eye-peek rigs (`v1.1.8` commit `d20d765`).

| File | Preset Name & Mood/Vibe | Target Companion & Screen | Dependencies & Notes |
|---|---|---|---|
| `FreeDayCompanionStage.kt` | **Full Free Day Stage** (*High-Energy Tricks* — `196.dp` stage, frame clock, 4-trick rotation, 3-stage rapid-tap escalation, offscreen dash & one-eye peek) | All (`"rabbit"`, `"bee"`, `"penguin"`, `"cat"`) — `Free Day` only | Depends on `AnimalCompanionSpecies`, `rememberShouldAnimateInTab`, `hapticsEnabled`, `onStoryBeatChange`. |
| `RabbitFreeDayCompanion.kt` | **Rabbit Full Trick Rig** (*High-Energy Tricks* — Meadow Dusk backdrop + 4 tricks: ear-perk, binky hop, carrot nibble with crumbs, back-foot thump + steam/peek) | `Rabbit` (`"rabbit"`) — `Free Day` only | Paired with `FreeDayCompanionStage.kt` (`196.dp`). |
| `BeeFreeDayCompanion.kt` | **Bee Full Trick Rig** (*High-Energy Tricks* — Sunbeam & Honeycomb backdrop + 4 tricks: figure-8 patrol, honey scoop splash, dizzy spin, pot perch + peek) | `Bee` (`"bee"`) — `Free Day` only | Paired with `FreeDayCompanionStage.kt` (`196.dp`). |
| `PenguinFreeDayCompanion.kt` | **Penguin Full Trick Rig** (*High-Energy Tricks* — Polar Aurora backdrop + 4 tricks: scarf flutter, belly toboggan, fish toss, happy waddle + peek) | `Penguin` (`"penguin"`) — `Free Day` only | Paired with `FreeDayCompanionStage.kt` (`196.dp`). |
| `CatFreeDayCompanion.kt` | **Cat Full Trick Rig** (*High-Energy Tricks* — Crescent Twilight backdrop + 4 tricks: tail swish, yarn pounce, paw kneading, sunbeam flop + peek) | `Cat` (`"cat"`) — `Free Day` only | Paired with `FreeDayCompanionStage.kt` (`196.dp`). |

---

## 3. Settings Mechanic Heroes (`animations-vault/settings-mechanic-heroes/`)

Archived from commit `8e94063` (the compiled fix on top of `7264572`).

| File | Preset Name & Mood/Vibe | Target Companion & Screen | Dependencies & Notes |
|---|---|---|---|
| `SettingsCompanionHero.kt` | **Settings Mechanic Hero Stage** (*Settings Mechanic Heroes* — `192.dp` interactive mechanic workshop header with rotating gears & tap reactions) | All (`"rabbit"`, `"bee"`, `"penguin"`, `"cat"`) — `Settings` header only | Consumes `selectedCompanion`, `companionEnabled`, `hapticsEnabled`, `onNavigateToAppearance`. Never alter `SettingsScreen` layout rules without explicit approval. |
| `RabbitMechanicHero.kt` | **Rabbit Mechanic Hero** (*Settings Mechanic Heroes* — Rabbit with wrench & gears) | `Rabbit` (`"rabbit"`) — `Settings` header only | Hosted by `SettingsCompanionHero.kt`. |
| `BeeMechanicHero.kt` | **Bee Mechanic Hero** (*Settings Mechanic Heroes* — Bee with goggles & gear tune-up) | `Bee` (`"bee"`) — `Settings` header only | Hosted by `SettingsCompanionHero.kt`. |
| `PenguinMechanicHero.kt` | **Penguin Mechanic Hero** (*Settings Mechanic Heroes* — Penguin with toolbelt & gears) | `Penguin` (`"penguin"`) — `Settings` header only | Hosted by `SettingsCompanionHero.kt`. |
| `CatMechanicHero.kt` | **Cat Mechanic Hero** (*Settings Mechanic Heroes* — Cat inspecting clockwork gears) | `Cat` (`"cat"`) — `Settings` header only | Hosted by `SettingsCompanionHero.kt`. |

