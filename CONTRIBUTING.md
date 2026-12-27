# Contributing to TaskFlow

Small fixes are welcome as direct PRs. Open an issue first for large features
or UI redesigns so we can agree the approach before you invest time.

## Workflow

1. Fork, branch from `main` (e.g. `fix/reminder-time`).
2. One focused change per PR; no unrelated reformatting.
3. Test (below), open a PR against `main` using the template, link any issue.
4. Don't bump version or edit release notes — maintainer cuts releases.

## Building

JDK 17 + Android Studio/SDK (API 26+).

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

CI publishes a preview APK per PR. For UI/animation changes include
screenshots or a recording — UI is judged by eye. Fork builds are signed
differently and won't install over official releases; never present one as
official.

## Style

Kotlin + Compose/Material 3, match surrounding code, official Kotlin style.
Tests for logic changes. Accessibility: 48dp targets, content descriptions.

## Secrets

Never commit keys, tokens, passwords, keystores (`.jks`/`.keystore`) or
`local.properties`. Signing lives only in Actions secrets. Accidentally
committed one? Tell the maintainer immediately — deletion isn't enough.
Report vulnerabilities privately per [SECURITY.md](SECURITY.md).

## License

GPL-3.0. By contributing you agree your work is licensed the same.
Bundled assets (e.g. OFL fonts) keep their licenses/attribution.

Participation is governed by our [Code of Conduct](CODE_OF_CONDUCT.md).
