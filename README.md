# Fitness Log

An offline-first workout log, built twice as a native app: **Android** (Kotlin, Jetpack Compose) and **iOS** (Swift 6,
SwiftUI). Log sets during a workout, reuse routines, and track personal records and estimated 1RM. Both apps follow
one platform-independent [product spec](docs/PRODUCT-SPEC.md) and share this repository.

[![Android CI](https://github.com/efenlbnt/fitness-log/actions/workflows/android.yml/badge.svg)](https://github.com/efenlbnt/fitness-log/actions/workflows/android.yml)
[![iOS CI](https://github.com/efenlbnt/fitness-log/actions/workflows/ios.yml/badge.svg)](https://github.com/efenlbnt/fitness-log/actions/workflows/ios.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

<p align="center">
  <img src="android/docs/media/10-workout-flow.gif" width="260" alt="Android: logging a workout with the rest timer and a new personal record">
  &nbsp;&nbsp;
  <img src="ios/docs/media/10-record-flow.gif" width="260" alt="iOS: logging a workout with the rest timer and a new personal record">
</p>

| | Android | iOS |
|---|---|---|
| Source and README | [`android/`](android/README.md) | [`ios/`](ios/README.md) |
| UI | Jetpack Compose, Material 3 | SwiftUI |
| Database | Room | GRDB (SQLite) |
| Health sync | Health Connect | HealthKit |
| Charts | Vico | Swift Charts |
| Dependency injection | Hilt | Composition root |
| Tests | JUnit, Turbine, Robolectric, Compose UI tests | Swift Testing, XCUITest |
| Changelog | [`android/CHANGELOG.md`](android/CHANGELOG.md) | [`ios/CHANGELOG.md`](ios/CHANGELOG.md) |
| Release tags | `android-vX.Y.Z` (signed APK) | `ios-vX.Y.Z` (simulator build) |

Each platform README has the screenshots, features, architecture, and build and test instructions.

## Repository layout

```
android/    Gradle project (Kotlin, Compose)
ios/        XcodeGen project and the FitnessLogKit Swift package
docs/       PRODUCT-SPEC.md (shared product rules), BACKLOG.md (one backlog for both platforms)
.github/    CI and release workflows per platform (triggered by changes under android/ or ios/)
```

[`ios/docs/ANDROID-PARITY.md`](ios/docs/ANDROID-PARITY.md) maps each Android technology and decision to its iOS
counterpart, or explains why it was not ported. Planning documents and progress logs are in Turkish.

## History

The two apps started as separate repositories. The iOS app was developed in
[efenlbnt/fitness-log-ios](https://github.com/efenlbnt/fitness-log-ios) and merged here with its full history. Android
v1.0.0 is the tag `v1.0.0` (also `android-v1.0.0`); iOS v1.0.0 is `ios-v1.0.0`.

## License

[MIT](LICENSE) © 2026 efenlbnt
