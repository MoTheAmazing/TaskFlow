# TaskFlow

A local-first Android task planner in native Kotlin — type tasks the way you'd say them, and TaskFlow works out the date.

[![Android Build](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml/badge.svg)](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Version](https://img.shields.io/badge/version-2.0-335C78)
![Min SDK](https://img.shields.io/badge/minSdk-26-orange)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

TaskFlow 2.0 pairs a Material 3 interface — Tide blue by default, progressive blur, spring motion — with on-device storage and deterministic natural-language date recognition. No account, no sync, no tracking — your tasks stay on your phone. The only network call the app makes is checking GitHub Releases for updates, and only if you leave that on.

## Download

- **Latest release:** https://github.com/MoTheAmazing/TaskFlow/releases/latest — download the `TaskFlow-vX.Y.apk` asset and install it (you may need to allow installs from your browser/files app).
- **Preview build:** https://github.com/MoTheAmazing/TaskFlow/releases/tag/preview — a rolling pre-release with the newest test build from CI. It updates automatically and may contain unfinished changes, so prefer the latest release for everyday use.

Requires Android 8.0 (API 26) or newer.

## Screenshots

<!-- TODO(Muhammad): drop screenshots here (Today, composer, Search, widget)
     and replace the line below. Placeholder pending Muhammad's screenshots. -->

_Screenshots coming soon._

## Features

- **Natural-language dates** — write `Revise mechanics tue 5pm` and TaskFlow recognises the due date and time as you type, highlighting the recognised words right in the title field so you can see exactly what will be parsed. The date words are stripped from the saved title.
- **Composer that morphs out of the + button** — add or edit tasks in a sheet that grows from the button and rides the keyboard: title first, an optional note, and an icon toolbar for schedule / project / priority. Segmented date and time pickers match every other dialog. Press Enter (keyboard Done) to save; dismissing keeps your draft.
- **Projects and priorities** — organise tasks into projects (categories), each with a stable pastel colour hashed from its name, and mark tasks Low, Medium, or High priority.
- **Today view with momentum card** — see what's due today, what's on the horizon (Show all / Show less), and how much of today you've cleared; tap the momentum card to expand the breakdown in place.
- **Search** — a dedicated blank search page from the top-bar icon, grouping matching Projects (empty ones included) and Tasks, active before completed.
- **Reminders that arrive** — exact-alarm notifications with a configurable lead time (at due time, 30 minutes, 1 hour or 1 day before) plus a two-days-before heads-up, a **Complete** action in the notification, and rescheduling after reboot, app update or time change. Settings warns you if notification permission is off.
- **Daily briefs** — optional morning and afternoon notifications summarising what's left today (capped at five titles plus "+N more"), at times you choose, respecting your 12/24-hour setting.
- **Undo** — completing or deleting a task shows an undo toast, so a stray tap is never final.
- **Themes** — Tide (blue, the default), Forest (green), and AMOLED black, with light/dark support, a complete tonal colour ladder per theme, and Google Sans Flex (or your system font).
- **Blur and spring motion** — native progressive blur under the nav, top bar, dialogs and composer, gated by an Appearance toggle and the system reduced-motion setting; a sliding nav pill with motion-only press feedback.
- **Navigation styles** — choose a full-width bottom bar or a floating pill toolbar in Settings.
- **Home-screen widget and shortcuts** — a Today widget (Jetpack Glance) with a real picker preview, and long-press launcher shortcuts for New task, Search and Today.
- **In-app updates** — check for new releases in Settings > About (once-daily automatic check, official releases by default, SHA-256-verified downloads), with an opt-in Preview builds toggle for testers.
- **Local-first storage** — tasks are stored on-device in a Room database; settings and projects live in DataStore. Nothing leaves the phone except the update check.

## Natural-language examples

| You type | TaskFlow saves |
| --- | --- |
| `Revise mechanics tue 5pm` | "Revise mechanics", due next Tuesday at 5:00pm |
| `Call the dentist tomorrow` | "Call the dentist", due tomorrow |
| `Submit assignment next friday 9:30am` | "Submit assignment", due next Friday at 9:30am |
| `Water the plants in 3 days` | "Water the plants", due in three days |
| `Gym tonight` | "Gym", due today at 8:00pm |
| `Pay rent 25 dec` | "Pay rent", due 25 December |

Recognised phrases include weekdays (full or abbreviated — `tue`, `tues`, `thurs`…), `today`, `tomorrow`/`tmr`, `next week`, `next month`, `next <weekday>`, relative offsets (`in 2 weeks`), explicit dates, 12-hour and 24-hour times, and informal times (`this afternoon`, `this evening`, `tonight`). You can always override the parsed schedule with the date/time picker in the composer.

## Tech stack

- **Language:** Kotlin 2.2.10 (JVM target 17)
- **UI:** Jetpack Compose (BOM 2026.11.01) with Material 3, single-activity; Google Sans Flex bundled under the SIL Open Font License
- **Storage:** Room 2.8.5 for tasks, DataStore Preferences for settings/projects
- **Async:** Kotlin coroutines + Flow, Lifecycle ViewModel
- **Notifications:** AlarmManager exact-alarm reminders and daily briefs via broadcast receivers
- **Widget:** Jetpack Glance 1.1.1 (Today widget)
- **Updates:** GitHub Releases API, SHA-256-verified APK downloads
- **SDKs:** compileSdk 37.1, targetSdk 35, minSdk 26; AGP 9.3.1, Gradle 9.5.0, KSP 2.3.6
- **CI:** GitHub Actions builds debug and release APKs on every push to `main` and every PR, publishes a per-build preview pre-release (`preview-<run>-<sha>`) plus a rolling `preview` post, and publishes full releases from version tags or a manual workflow run. CI builds are signed with one persistent key, so they install over each other.

## Architecture

TaskFlow is a single Gradle module (`:app`) with a deliberately small footprint:

- `MainActivity` hosts the Compose UI and wires the repository, preferences, and reminder scheduling together.
- `ui/` holds the screens and shared pieces: `TaskflowApp.kt` (shell, navigation host), `TodayScreen.kt`, `TaskListScreen.kt`, `ProjectsScreen.kt`, `SearchScreen.kt`, `SettingsScreen.kt` (Appearance / Notifications / About sub-pages), `TaskComposer.kt` (the morphing composer sheet), `TaskCard.kt`, `Navigation.kt`, `TopBar.kt`, `Dialogs.kt` (segmented dialogs), `ProgressiveBlur.kt`, `Motion.kt` (spring tokens), `Haptics.kt`, `EmptyState.kt`, `UpdateDialog.kt`, and `ui/theme/Theme.kt` (colour schemes, typography, shapes).
- `core/data/` holds the Room entity, DAO, database, and repository.
- `core/nlp/NaturalLanguageParser.kt` is a self-contained, deterministic parser (no ML, no network) that returns the cleaned title, due date/time, and the exact character ranges it consumed — which is what powers the in-field highlighting. It has unit tests under `app/src/test/`.
- `core/preferences/` wraps DataStore for theme, navigation, daily-brief, and project settings.
- `core/update/` checks GitHub Releases for in-app updates.
- `notifications/` schedules and delivers task reminders and daily briefs, including channel/exact-alarm health checks.
- `widget/` is the Glance Today home-screen widget and its data layer.

## Project structure

```
TaskFlow/
├── .github/workflows/
│   └── android-build.yml      # CI: build, preview pre-release, full releases
├── app/
│   ├── build.gradle.kts       # SDKs, version, signing, dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/taskflow/app/
│       │   │   ├── MainActivity.kt
│       │   │   ├── core/
│       │   │   │   ├── data/          # Room entity, DAO, database, repository
│       │   │   │   ├── nlp/           # Natural-language date parser
│       │   │   │   └── preferences/   # DataStore settings
│       │   │   ├── notifications/     # Reminders + daily briefs
│       │   │   └── ui/
│       │   │       ├── TaskflowApp.kt
│       │   │       ├── TodayScreen.kt / TaskListScreen.kt
│       │   │       ├── ProjectsScreen.kt / SearchScreen.kt
│       │   │       ├── TaskComposer.kt / TaskCard.kt
│       │   │       ├── SettingsScreen.kt / UpdateDialog.kt
│       │   │       ├── Navigation.kt / TopBar.kt / Dialogs.kt
│       │   │       ├── ProgressiveBlur.kt / Motion.kt / Haptics.kt
│       │   │       └── theme/Theme.kt
│       │   └── res/
│       └── test/                      # Unit tests (parser)
├── build.gradle.kts
├── settings.gradle.kts
├── CHANGELOG.md
├── LICENSE
└── gradlew
```

## Build from source

Requirements: JDK 17 and the Android SDK (Android Studio recommended), with SDK platform 37.1 installed.

```bash
git clone https://github.com/MoTheAmazing/TaskFlow.git
cd TaskFlow
./gradlew assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/`. For a release build:

```bash
./gradlew assembleRelease
```

Run the unit tests with `./gradlew test`.

### Signing

Release (and CI debug) builds are signed with a persistent key when all four environment variables are set:

- `ANDROID_KEYSTORE_PATH` — path to the keystore file
- `ANDROID_SIGNING_STORE_PASSWORD` — keystore password
- `ANDROID_SIGNING_KEY_ALIAS` — key alias
- `ANDROID_SIGNING_KEY_PASSWORD` — key password

If none are set, builds fall back to the standard Gradle debug key, which is fine for local testing. Setting only some of them fails the build on purpose, so a half-configured release can't slip through. In GitHub Actions these come from repository secrets (`ANDROID_SIGNING_KEYSTORE_BASE64` plus the three password/alias secrets); the workflow decodes the keystore only into the runner's temporary directory. Never commit a keystore to the repository.

Note that Android only installs an APK as an update when the application ID (`com.taskflow.app`) and signing certificate match the installed app, and the version code isn't lower — so a locally debug-signed build won't install over a CI-signed release without uninstalling first.

## Contributing

Issues and pull requests are welcome. Changes are usually developed on a branch, tested via the preview APK that CI publishes for the PR, and merged once verified. Please keep the app local-first: no accounts, no analytics, and no network calls beyond the GitHub Releases update check.

## License

TaskFlow is free software released under the [GNU General Public License v3.0](LICENSE).
