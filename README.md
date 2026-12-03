# Fitness Log

An offline-first Android workout log built with Kotlin and Jetpack Compose.

[![Android CI](https://github.com/efenlbnt/fitness-log/actions/workflows/android.yml/badge.svg)](https://github.com/efenlbnt/fitness-log/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)

> **Status:** 🚧 early development (step 1/10). The app currently contains the project skeleton:
> a Material 3 theme and bottom navigation with four empty screens (Workout, History, Progress, Settings).

| Light | Dark |
|---|---|
| <img src="docs/media/01-skeleton-light.png" width="240" alt="Workout tab, light theme"> | <img src="docs/media/01-skeleton-dark.png" width="240" alt="Workout tab, dark theme"> |

## Planned features

- Exercise library to pick exercises from
- Live workout logging: sets, reps and weight, with a rest timer
- Routines (reusable workout templates)
- Workout history with detail view
- Progress charts: personal records, estimated 1RM, weekly volume
- Completed workouts written to Health Connect
- Settings: kg/lb units and workout reminders

## Tech stack

| Area | Choice |
|---|---|
| Language / UI | Kotlin 2.4, Jetpack Compose, Material 3 |
| Navigation | Navigation Compose with type-safe (`@Serializable`) routes |
| Architecture | Clean Architecture (data / domain / ui) + MVVM, unidirectional data flow |
| DI | Hilt |
| Async | Kotlin Coroutines + Flow |
| Persistence | Room (exported schemas), DataStore Preferences |
| Charts | Vico |
| Testing | JUnit 4, Turbine, MockK, kotlinx-coroutines-test, Compose UI test |
| Code quality | ktlint, detekt, GitHub Actions, Gradle version catalog |

WorkManager (reminders) and Health Connect will be added in later steps.

## Architecture

```mermaid
flowchart LR
    UI["ui/&lt;feature&gt;<br/>Screen + ViewModel + UiState"] -->|calls| Domain["domain<br/>models, repository interfaces, use cases<br/>(pure Kotlin)"]
    Data["data<br/>Room entities, DAOs, repository impls"] -->|implements| Domain
```

- **ui/** – stateless Composables receive state from a ViewModel exposing `StateFlow<UiState>`; user actions flow back as events.
- **domain/** – plain Kotlin with no Android dependencies.
- **data/** – Room and DataStore implementations of the domain repositories.
- Weight is always stored in kilograms; kg/lb conversion happens only in the UI.

## Build and run

Requirements: JDK 21+ (Robolectric tests on API 37 need Java 21), Android SDK with platform `android-37.1`.

```bash
git clone https://github.com/efenlbnt/fitness-log.git
cd fitness-log

./gradlew assembleDebug                  # build
./gradlew testDebugUnitTest              # unit tests
./gradlew connectedDebugAndroidTest      # device/emulator tests
./gradlew ktlintCheck detekt             # lint
```

## Roadmap

1. Project skeleton and CI — *in progress*
2. Domain model and Room database
3. Exercise library
4. Active workout logging flow
5. Routines (workout templates)
6. Workout history and detail
7. Progress charts and personal records
8. Health Connect integration
9. Settings, units and reminders
10. Polish, tests, README and release

## License

[MIT](LICENSE) © 2026 efenlbnt
