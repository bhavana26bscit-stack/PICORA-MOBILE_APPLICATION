# PICORA — Implementation Plan

## 1. Goal & Scope

- **App Name**: `PICORA` (Flutter project name: `picora`, Android artifact: `apk/PICORA.apk`)
- **Working Folder**: `C:\Users\bhava\Desktop\project 2\Common-Template\Source-Code`
- **Package / Application ID**: `com.example.picora` (can be updated to a production ID such as `com.picora.heritage` prior to release signing)
- **Statement**: People may know little about heritage photos or how they connect with local culture. PICORA presents heritage photos through clear explanations and useful examples that make cultural learning easier.
- **Outcome**: Learners can explore curated heritage photography, understand cultural context and local heritage connections, discover a featured photo every day, explore Indian heritage locations on an interactive map, test their knowledge with quizzes, learn in English/Tamil/Hindi, manage optional reminders, and build an offline-first saved collection of discoveries.

---

## 2. Requirements Coverage (Prompts 1–9)

| Requirement | How PICORA Delivers It |
|---|---|
| **P1 — Quality Audit** | Because `Source-Code/` starts empty (template only), build every screen, route, button, and control completely with zero dead links, plus full widget/integration tests and static analysis (`flutter analyze`). |
| **P2 — Offline Access** | Bundled curated heritage dataset & quiz bank under `Source-Code/assets/data/`, local persistence for saved items/notes/quiz history/settings, image caching + offline fallback visuals, connectivity indicator & clear offline messages when online services are unavailable. |
| **P3 — Interactive Heritage Map** | Dedicated **Map** tab showing major Indian cultural heritage locations on an interactive pan/zoom map (offline-capable vector map of India with clustered/selectable pins — zero secret API keys required). Selecting a pin opens a card/sheet with photo, name, state, description, historical importance, and link to full detail. |
| **P4 — Multilingual Support** | Full runtime language switching in **Settings** for **English (`en`)**, **Tamil (`ta`)**, and **Hindi (`hi`)**, translating navigation labels, buttons, messages, settings, quiz UI, and educational heritage content. |
| **P5 — Daily Heritage Discovery** | Deterministic daily featured heritage photo on the **Home** tab showing history, cultural importance, "Did You Know?" facts, save button, and explore-more CTA. |
| **P6 — Quiz & Knowledge Testing** | Dedicated **Quiz** tab with beginner-friendly Indian cultural heritage MCQs (4 options, instant answer validation, score calculation, explanations, final results summary, retry, and saved past scores). |
| **P7 — Notifications & Reminders** | Optional local reminders in **Settings** (Daily Heritage Discovery, New Content Alerts, Learning Reminders with time picker). Requests `POST_NOTIFICATIONS` on Android 13+ only when enabled; graceful web fallback. |
| **P8 — Performance, A11y & Security** | Material 3 WCAG-AA contrast, readable multilingual fonts (Latin, Tamil, Devanagari), `Semantics` labels, 48dp touch targets, keyboard focus traversal, image downscaling/caching, lazy lists, indexed local DB, strict input validation (search & notes), and zero secrets/passwords/API keys in client code. |
| **P9 — Final Release Prep** | Verify Android `AndroidManifest.xml`, `build.gradle`, app label (`PICORA`), launcher icon, splash screen, minimal permissions, `flutter analyze`, `flutter test`, signed release APK (if signing keystore provided; otherwise clearly reported debug-signed release build), output copied to `apk/PICORA.apk`, real file size & build status report. |

---

## 3. Screens & Navigation

### Primary Bottom Navigation (5 tabs)
1. **Home** — Daily Heritage Discovery hero card, learning snapshot (saved count, best quiz score, viewed today), offline status banner, and quick actions to Explore, Map, and Quiz.
2. **Explore** — Curated heritage photo gallery with search (validated), category/era/region chips, illustrative examples, cultural tag badges, and one-tap save toggle.
3. **Map** — Interactive Indian cultural heritage map with pan/zoom, region filter, and selectable pins opening a detail preview sheet (photo, name, description, historical importance, "View Full Story").
4. **Quiz** — Beginner-friendly Indian heritage quiz hub (topic filter, progress bar, 4-option MCQ cards, instant feedback + explanation, final results screen, score history).
5. **Saved** — Offline-first saved discoveries collection with personal study notes (add/edit/delete with validation), filter chips, and quick reopen/unsave actions.

### Secondary / Pushed Screens
- **Heritage Detail Screen** — Zoomable photo viewer (with offline fallback), clear explanation, cultural connection section, historical timeline, illustrative examples, key facts, "Locate on Map" button, and save/note editor.
- **Settings Screen** (gear icon in AppBar) — Language switcher (`English` / `தமிழ்` / `हिन्दी`), Theme mode (`System` / `Light` / `Dark`), Notifications & Reminders toggles + reminder time picker, Offline storage status & preload/clear cache controls, Accessibility note, About & Privacy info.
- **Splash Screen** — Branded native Android + Flutter startup screen showing PICORA logo and tagline with zero jank.

---

## 4. Data Model & Offline-First Persistence

### Core Models
- `HeritageItem`: `id`, `category`, `era`, `region`, `state`, `latitude`, `longitude`, `yearLabel`, `assetImagePath`, `remoteImageUrl` (optional), `localizedContent` (`en` / `ta` / `hi`: `title`, `subtitle`, `explanation`, `culturalConnection`, `historicalImportance`, `illustrativeExample`, `facts[]`, `photoCredit`).
- `SavedDiscovery`: `heritageId`, `savedAt`, `note`, `updatedAt`.
- `QuizQuestion`: `id`, `topic`, `difficulty`, `localized` (`en` / `ta` / `hi`: `question`, `options[4]`, `explanation`), `correctIndex`, `relatedHeritageId`.
- `QuizAttempt`: `id`, `topic`, `score`, `totalQuestions`, `completedAt`, `answers`.
- `AppSettings`: `localeCode` (`en` | `ta` | `hi`), `themeMode`, `notificationsEnabled`, `dailyDiscoveryReminder`, `newContentAlerts`, `learningReminder`, `reminderHour`, `reminderMinute`, `lastOfflineSyncAt`.

### Persistence Strategy (Android + Web Safe)
- **Bundled Seed Content**: `assets/data/heritage_items.json` and `assets/data/quiz_questions.json` ship inside the app bundle so all curated content, maps, daily discoveries, and quizzes work 100% offline from first launch.
- **Repository Abstraction**:
  - `LocalDatabaseService`: uses `sqflite` on Android/mobile for indexed structured storage (`saved_items`, `quiz_attempts`, `cached_items`, `daily_logs`) and a JSON-backed `shared_preferences` adapter on Web so Chrome preview works seamlessly.
  - `SettingsRepository`: persists language, theme, and notification preferences via `shared_preferences`.
  - `ConnectivityService`: wraps `connectivity_plus` to show a non-blocking offline banner and informative snackbar messages whenever online refreshes/external image fetches are unavailable.
- **Security & Privacy**:
  - No authentication required (per Statement — offline cultural learning app), so no passwords or tokens are stored or exposed.
  - Zero API keys in frontend code; the interactive heritage map uses bundled India geo-boundaries/CustomPainter (optionally paired with public OpenStreetMap tiles only when online, never requiring a paid key).
  - Input validation utility sanitizes search text and personal notes (trimmed, max length enforced, control characters stripped).

---

## 5. Theme & Localization

- **Design System**: Material 3 (`useMaterial3: true`), supporting Light, Dark, and System modes.
- **Color Palette** (heritage-inspired, WCAG AA contrast checked):
  - Light: Terracotta Primary (`#A34A28`), Deep Teal Secondary (`#1F6E6C`), Warm Parchment Surface (`#FAF6F0`), Deep Espresso Text (`#1F1A17`).
  - Dark: Warm Saffron-Clay Primary (`#F0A07B`), Muted Seafoam Secondary (`#7AC7C4`), Charcoal-Indigo Surface (`#15141A`), Soft Ivory Text (`#F3ECE4`).
- **Typography**: Clean readable hierarchy supporting Latin, Tamil, and Devanagari scripts (bundled/fallback `Noto Sans` family configuration so Tamil and Hindi render crisply without tofu glyphs).
- **Accessibility**: `Semantics` labels on all images, icons, pins, and quiz options; minimum 48×48dp tap targets; visible keyboard focus rings; responsive layouts for small phones (360dp) up to tablets/Chrome desktop.

---

## 6. Folder Structure (`Source-Code/lib/`)

```text
Source-Code/lib/
├── main.dart
├── app.dart
├── core/
│   ├── constants/
│   │   ├── app_constants.dart
│   │   └── app_routes.dart
│   ├── localization/
│   │   ├── app_localizations.dart
│   │   ├── strings_en.dart
│   │   ├── strings_ta.dart
│   │   └── strings_hi.dart
│   ├── services/
│   │   ├── connectivity_service.dart
│   │   ├── notification_service.dart
│   │   └── local_storage_service.dart
│   ├── theme/
│   │   ├── app_colors.dart
│   │   ├── app_theme.dart
│   │   └── app_typography.dart
│   └── utils/
│       ├── input_validator.dart
│       └── date_helpers.dart
├── data/
│   ├── models/
│   │   ├── app_settings.dart
│   │   ├── heritage_item.dart
│   │   ├── quiz_attempt.dart
│   │   ├── quiz_question.dart
│   │   └── saved_discovery.dart
│   ├── datasources/
│   │   ├── heritage_local_datasource.dart
│   │   └── quiz_local_datasource.dart
│   └── repositories/
│       ├── heritage_repository.dart
│       ├── quiz_repository.dart
│       ├── saved_repository.dart
│       └── settings_repository.dart
├── state/
│   ├── app_settings_controller.dart
│   ├── connectivity_controller.dart
│   ├── heritage_controller.dart
│   ├── quiz_controller.dart
│   └── saved_controller.dart
└── ui/
    ├── navigation/
    │   └── main_shell.dart
    ├── screens/
    │   ├── splash_screen.dart
    │   ├── home_screen.dart
    │   ├── explore_screen.dart
    │   ├── heritage_detail_screen.dart
    │   ├── map_screen.dart
    │   ├── quiz_screen.dart
    │   ├── quiz_results_screen.dart
    │   ├── saved_screen.dart
    │   └── settings_screen.dart
    └── widgets/
        ├── offline_banner.dart
        ├── heritage_card.dart
        ├── daily_discovery_card.dart
        ├── india_heritage_map.dart
        ├── map_location_sheet.dart
        ├── note_editor_dialog.dart
        ├── quiz_option_tile.dart
        └── empty_state_view.dart
```

Planned bundled assets inside `Source-Code/assets/`:
```text
Source-Code/assets/
├── data/
│   ├── heritage_items.json       # Curated Indian heritage sites (EN/TA/HI)
│   └── quiz_questions.json       # Beginner-friendly heritage MCQs (EN/TA/HI)
├── images/
│   └── heritage/                 # Optimized local heritage visuals/placeholders
└── icons/
    └── picora_logo.png           # App icon & splash emblem
```

---

## 7. Milestones (M1–M6) & Screenshots

| Milestone | Deliverables | Screenshot | Verification |
|---|---|---|---|
| **M1 — Foundation, Theme & Navigation** | Material 3 Light/Dark theme, Splash screen, 5-tab bottom navigation shell, Settings route, EN/TA/HI localization skeleton, offline banner widget, core models & bundled JSON datasets. | `assets/screenshots/01-home-shell.png` | `flutter analyze` (0 errors), `flutter test` (shell & theme smoke tests) |
| **M2 — Daily Discovery & Explore Gallery** | Daily Heritage Discovery hero card (date-deterministic photo, history, cultural importance, facts), Explore screen with validated search, category/era/region filters, Heritage Detail screen with zoomable photo & cultural examples. | `assets/screenshots/02-explore-detail.png` | `flutter analyze`, `flutter test` (search/filter & daily picker tests) |
| **M3 — Offline Persistence & Saved Collection** | `sqflite` (mobile) / JSON storage (web) repository, Save/Unsave flow across screens, Saved Collection tab with validated personal study notes (add/edit/delete), offline status & graceful unavailable messages. | `assets/screenshots/03-saved-offline.png` | `flutter analyze`, `flutter test` (persistence, note validation, offline state tests) |
| **M4 — Interactive India Heritage Map** | Interactive pan/zoom map of India with region filters, selectable cultural heritage pins across North/South/East/West/Central/Northeast India, bottom sheet with photo, description, historical importance, and deep-link to detail. | `assets/screenshots/04-heritage-map.png` | `flutter analyze`, `flutter test` (map pin selection & filter tests) |
| **M5 — Quiz, Multilingual & Reminders** | Complete interactive Quiz flow (4-option MCQ, explanations, scoring, final results page, attempt history), full Tamil (`ta`) & Hindi (`hi`) translations across UI + educational content, Notifications & Reminders settings (`flutter_local_notifications` + web fallback). | `assets/screenshots/05-quiz-results.png` | `flutter analyze`, `flutter test` (quiz scoring, locale switch, reminder prefs tests) |
| **M6 — Audit, Accessibility, Security & Release Prep** | Full quality audit (every button/route/edge case), Semantics/contrast/keyboard audit, image/DB performance tuning, Android manifest/icon/splash/permissions check, `flutter build apk --release` -> `apk/PICORA.apk`, `flutter build appbundle --release`. | `assets/screenshots/06-settings-release.png` | `flutter analyze`, full `flutter test`, real APK/AAB build verification & file size report |

*(Each checkpoint follows the two-commit workflow: primary commit + `docs(changelog): record progression for <hash>` + push to `origin` after user approval.)*

---

## 8. Dependencies (Planned)

- `provider` (lightweight state management, zero boilerplate)
- `shared_preferences` (settings & web fallback persistence)
- `sqflite` (Android offline database)
- `path` (DB path resolution)
- `connectivity_plus` (offline/online detection)
- `flutter_local_notifications` + `timezone` (optional daily/learning reminders on Android)
- `intl` (locale/date formatting)
- `flutter_launcher_icons` (dev dependency for Android icon generation)

*(No secret-requiring SDKs, no Firebase/API keys required.)*

---

## 9. Verification Strategy

At every milestone:
1. Run `flutter analyze` — must report **0 errors**.
2. Run `flutter test` — all unit & widget tests must pass (real output pasted).
3. Run the app on Chrome (`flutter run -d chrome --web-port=8080`) and capture screenshot to `assets/screenshots/NN-short-name.png`.
4. Commit checkpoint: list changed files, ask for approval, run two-commit changelog workflow via `commit-progression-changelog-builder`.

At Step 5 / Release Prep:
1. Verify Android configuration (`applicationId`, app name `PICORA`, minSdk/targetSdk, permissions, icon, splash screen).
2. Check signing config (`key.properties` / keystore). If unavailable, clearly report that release build uses debug signing instead of pretending it is production-signed.
3. Build APK & copy to `apk/PICORA.apk`; verify existence, exact file size, and compatibility.
4. Build AAB (`flutter build appbundle --release`) if toolchain supports it and report size (do not commit large binaries unless requested).
5. Check Windows keylogger status via `setup\keylogger\Windows\check.ps1`.

---

## 10. Risks & Open Questions

1. **Flutter SDK missing (BLOCKER for Steps 3–5)**: `flutter` and `dart` are not installed or not on `PATH` on this machine. Android Studio, JBR (`C:\Program Files\Android\Android Studio\jbr\bin`), Gradle cache, and Android SDK (`%LOCALAPPDATA%\Android\Sdk`) are present. Flutter SDK must be installed and added to `PATH` before scaffolding, running, testing, or building `PICORA.apk`.
2. **Working folder location**: `PROMPT.md` lists `C:\Users\bhava\Desktop\project 2\Source-Code`, while the Git repository template contains `C:\Users\bhava\Desktop\project 2\Common-Template\Source-Code`. Recommend using `Common-Template\Source-Code\` so Git and the commit-progression agent track all code cleanly.
3. **Production signing keystore**: No Android release keystore (`key.properties` / `*.jks`) is present in the repo. Confirm whether to configure a release keystore or build a debug-signed release APK for testing/submission.
4. **Heritage photographs**: Real high-resolution heritage photographs require licensed assets (e.g., Wikimedia Commons / public domain). Confirm whether to bundle curated local generated/illustrative heritage artwork + optional credited online photos with offline fallback.
5. **Tamil & Hindi fonts**: Bundle or rely on device system fonts (`Noto Sans Tamil`, `Noto Sans Devanagari`) so scripts render accurately across Android devices and Chrome web.
6. **Commit approval pending**: `PROMPT.md` currently has uncommitted edits alongside the new `IMPLEMENTATION_PLAN.md`.
