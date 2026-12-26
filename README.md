# TaskFlow

A local-first Android task planner in native Kotlin — type tasks the way you'd say them, and TaskFlow works out the date.

[![Android Build](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml/badge.svg)](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Version](https://img.shields.io/badge/version-1.6-blue)
![Min SDK](https://img.shields.io/badge/minSdk-26-orange)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

TaskFlow pairs a restrained Material 3 interface with on-device storage and deterministic natural-language date recognition. No account, no sync, no tracking — your tasks stay on your phone.

## Download

- **Latest release:** https://github.com/MoTheAmazing/TaskFlow/releases/latest — download the `TaskFlow-vX.Y.apk` asset and install it (you may need to allow installs from your browser/files app).
- **Preview build:** https://github.com/MoTheAmazing/TaskFlow/releases/tag/preview — a rolling pre-release with the newest test build from CI. It updates automatically and may contain unfinished changes, so prefer the latest release for everyday use.

Requires Android 8.0 (API 26) or newer.

## Features

- **Natural-language dates** — write `Revise mechanics tue 5pm` and TaskFlow recognises the due date and time as you type, highlighting the recognised words right in the title field so you can see exactly what will be parsed. The date words are stripped from the saved title.
- **Bottom-sheet composer** — add or edit tasks in a sheet that rides the keyboard: title first, an optional note, and schedule / project / priority chips. Press Enter (keyboard Done) to save.
- **Projects and priorities** — organise tasks into projects (categories) and mark them Low, Medium, or High priority.
- **Today view with progress ring** — see what's due today, what's upcoming, and how much of today you've cleared at a glance.
- **Reminders** — a notification two days before a task is due and another 30 minutes before the due time, with a **Complete** action right in the notification. Reminders are rescheduled after a reboot or app update.
- **Daily briefs** — optional morning (7am) and afternoon (4pm) notifications summarising what's left today, toggleable in Settings.
- **Themes** — Forest (green), Tide (blue), and AMOLED black, with light/dark support.
- **Navigation styles** — choose a full-width bottom bar or a floating pill toolbar in Settings.
- **Local-first storage** — tasks are stored on-device in a Room database; settings and projects live in DataStore. Nothing leaves the phone.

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

- **Language:** Kotlin (JVM target 17)
- **UI:** Jetpack Compose with Material 3 (Compose BOM 2025.02.00), single-activity
- **Storage:** Room 2.6.1 for tasks, DataStore Preferences for settings/projects
- **Async:** Kotlin coroutines + Flow, Lifecycle ViewModel
- **Notifications:** AlarmManager-scheduled reminders and daily briefs via broadcast receivers
- **SDKs:** compileSdk 36, targetSdk 35, minSdk 26
- **CI:** GitHub Actions builds debug and release APKs on every push/PR, publishes the rolling preview pre-release, and publishes full releases from version tags or a manual workflow run

## Architecture

TaskFlow is a single Gradle module (`:app`) with a deliberately small footprint:

- `MainActivity` hosts the Compose UI and wires the repository, preferences, and reminder scheduling together.
- `ui/TaskflowApp.kt` contains the main screens (today/upcoming/projects), the task composer sheet, and navigation; `ui/SettingsScreen.kt` covers themes, navigation style, and daily briefs; `ui/theme/Theme.kt` defines the colour schemes, typography, and shapes.
- `core/data/` holds the Room entity, DAO, database, and repository.
- `core/nlp/NaturalLanguageParser.kt` is a self-contained, deterministic parser (no ML, no network) that returns the cleaned title, due date/time, and the exact character ranges it consumed — which is what powers the in-field highlighting. It has unit tests under `app/src/test/`.
- `core/preferences/` wraps DataStore for theme, navigation, daily-brief, and project settings.
- `notifications/` schedules and delivers task reminders and daily briefs.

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
│       │   │       ├── SettingsScreen.kt
│       │   │       └── theme/Theme.kt
│       │   └── res/
│       └── test/                      # Unit tests (parser)
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

## Build from source

Requirements: JDK 17 and the Android SDK (Android Studio recommended), with SDK platform 36 installed.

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

Issues and pull requests are welcome. Changes are usually developed on a branch, tested via the preview APK that CI publishes for the PR, and merged once verified. Please keep the app local-first: no accounts, no network calls, no analytics.

## License

TaskFlow is free software released under the [GNU General Public License v3.0](LICENSE).
