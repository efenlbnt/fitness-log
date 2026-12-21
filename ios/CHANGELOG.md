# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Timed exercises take their duration as minutes and seconds in two fields instead of seconds only; seconds
  above 59 are accepted and shown normalized once the set is completed.

### Fixed

- Ticking a set right after confirming Finish or Discard no longer restarts the rest timer for a workout that
  has ended.

## [1.0.1] - 2026-12-17

Correctness fixes; no new features and no database changes.

### Added

- Removing an exercise that has completed sets from the workout in progress asks for confirmation first.
- Settings warn when the workout reminder is on but notifications are denied, with a shortcut to the notification
  settings.

### Changed

- The project moved into the `ios/` folder of [efenlbnt/fitness-log](https://github.com/efenlbnt/fitness-log), next
  to the Android app (`android/`). Release tags are prefixed from now on: `ios-vX.Y.Z`.
- Settings → About → GitHub opens the combined repository.

### Fixed

- Health sync also runs when the app returns to the foreground, so pending workouts are written right after the
  permission is granted in the Health app.
- Workout reminders are rescheduled when the app returns to the foreground, and today's reminder comes back right
  away when today's workout is deleted.
- When saving a set fails, the row goes back to the stored values instead of showing an unsaved value as saved, and
  the same value can be entered again. The rest timer starts only after the completed set is saved, so a failed
  save no longer leaves a timer running.
- The progress summary and charts follow the calendar: they are recomputed when the day changes.

## [1.0.0] - 2026-12-11

First public release: the native iOS counterpart of
[Fitness Log for Android](https://github.com/efenlbnt/fitness-log/tree/main/android) v1.0.0, with the same product rules.

### Added

- Exercise library with 64 built-in exercises (English and Turkish names), search that ignores case and Turkish
  I/ı/İ/i, and a muscle-group filter.
- Custom exercises: add, edit and delete; exercises used in a workout or routine are archived instead of deleted.
- Active workout logging: add exercises with a multi-select picker, log weight, reps or duration per set with hints
  from the previous workout, finish or discard. Every edit is saved right away, so a workout survives the app being
  closed.
- Rest timer after each completed set (±15 s, skip), visible on every tab, with a haptic at zero and a notification
  when the app is in the background.
- Routines (workout templates) with target sets, reps and rest per exercise and drag-to-reorder (with VoiceOver move
  actions); start a workout from a routine in one tap or save a finished workout as a routine.
- Workout history with a monthly calendar and the month's workouts; workout detail with duration and volume; edit
  name, note and sets; delete with undo.
- Progress tab: this week's workouts and volume, weekly streak, 12-week volume chart and an estimated 1RM (Epley)
  chart per exercise (1M / 3M / 1Y / All).
- Personal records (heaviest set, estimated 1RM, best workout volume) with a celebration when a workout breaks a
  1RM record.
- Optional Apple Health sync (off by default, write-only): finished workouts are saved as strength training
  workouts; edits and deletions are reflected, failed writes are retried.
- kg/lb units on every screen (weights are always stored in kg).
- Theme setting (system, light, dark) and a link to the iOS per-app language setting (English or Turkish).
- Default rest time and weekly streak goal settings.
- Workout reminders on chosen weekdays and time, skipped on days a workout was already started.
- CSV export of all finished workouts (one row per completed set, safe to open in spreadsheets).
- About section with the version, a link to the repository and open-source licenses.
- App icon (light, dark and tinted) and launch screen.
- iPad and landscape layout with readable, centered content.
- List animations, Dynamic Type fixes and a clear message when saving fails.
- Simulator build attached to each GitHub Release.

[Unreleased]: https://github.com/efenlbnt/fitness-log/compare/ios-v1.0.1...HEAD
[1.0.1]: https://github.com/efenlbnt/fitness-log/compare/ios-v1.0.0...ios-v1.0.1
[1.0.0]: https://github.com/efenlbnt/fitness-log-ios/releases/tag/v1.0.0
