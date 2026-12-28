# TaskFlow

A local-first Android task planner in native Kotlin — type tasks the way
you'd say them, and TaskFlow works out the date. No account, no sync, no
tracking: your tasks stay on your phone.

[![Android Build](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml/badge.svg)](https://github.com/MoTheAmazing/TaskFlow/actions/workflows/android-build.yml)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Version](https://img.shields.io/badge/version-2.0-335C78)
![Min SDK](https://img.shields.io/badge/minSdk-26-orange)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

| Today | Projects | Search | Appearance |
| --- | --- | --- | --- |
| ![Today](docs/screenshots/today.jpg) | ![Projects](docs/screenshots/projects.jpg) | ![Search](docs/screenshots/search.jpg) | ![Appearance](docs/screenshots/appearance.jpg) |

## Download

- **Latest release:** https://github.com/MoTheAmazing/TaskFlow/releases/latest
  — download the `TaskFlow-vX.Y.apk` asset (allow installs from your
  browser/files app if asked).
- **Preview:** https://github.com/MoTheAmazing/TaskFlow/releases/tag/preview
  — rolling newest CI build; may contain unfinished changes.

Requires Android 8.0 (API 26)+. In-app update checks are built in
(Settings → About).

## Features

- **Natural-language dates** — `Revise mechanics tue 5pm` is recognised as
  you type, highlighted in the title, and stripped from the saved task.
  Weekdays, `tomorrow`, `next friday`, `in 3 days`, `tonight`, explicit
  dates and 12/24-hour times all work; override anytime with the pickers.
- **Morphing composer** — the add button expands into the task sheet;
  editing morphs from the task card. Schedule/project/priority toolbar,
  quick-picks, draft retention, Enter to save.
- **Today + momentum** — progress ring, expandable breakdown, upcoming and
  horizon lists, projects with pastel identity, priorities, delete undo.
- **Search** — dedicated page over all tasks and projects.
- **Reminders & daily briefs** — exact alarms when permitted, health
  warnings if notifications are off, configurable brief times.
- **Themes & blur** — Tide (blue, default), Forest (green), AMOLED black;
  light/dark, floating or full-width nav, progressive edge blur with an
  off switch, Google Sans Flex or system font.
- **Local-first** — Room + DataStore on-device. Nothing leaves the phone
  except optional update checks against GitHub Releases.
- **Extras** — home-screen widget, app shortcuts, haptics.
- **Deep links & share** — share text to TaskFlow, or open
  `taskflow://add?title=Gym&date=tomorrow%205pm&project=Personal&priority=high`
  (`date` also accepts `2026-12-29` / `2026-12-29T17:00`; priority
  `low|medium|high`). Opens the composer prefilled for review — never
  saves silently. `taskflow://edit?id=<task-id>` opens an existing
  task in the composer (widget task rows use it; the widget's +
  button opens `taskflow://add`).

## Build from source

JDK 17 + Android SDK (Android Studio recommended).

```bash
git clone https://github.com/MoTheAmazing/TaskFlow.git
cd TaskFlow
./gradlew :app:assembleDebug   # debug APK
./gradlew :app:testDebugUnitTest
```

Single module (`:app`), Kotlin + Jetpack Compose/Material 3, Room,
DataStore, coroutines/Flow. CI builds preview APKs per PR and publishes
releases from tags/manual dispatch.

### Signing

CI builds are signed when the `ANDROID_SIGNING_*` secrets are set (see
`.github/workflows/android-build.yml`); otherwise Gradle's debug key is
used. Never commit a keystore. A differently-signed build won't install
over the official release without uninstalling first.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Please keep TaskFlow local-first:
no accounts, analytics, or tracking. Security reports:
[SECURITY.md](SECURITY.md).

## License

Free software under the [GNU General Public License v3.0](LICENSE).
