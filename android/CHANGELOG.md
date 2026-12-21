# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Timed exercises take their duration as minutes and seconds in two fields instead of seconds only; seconds
  above 59 are accepted and shown normalized once the set is completed.
- Backup is now explicit: the workout database, the settings and the in-app language are included in cloud
  backup and device-to-device transfer; nothing else is.

### Fixed

- Ticking a set right after confirming Finish or Discard no longer restarts the rest timer for a workout that
  has ended.

## [1.0.1] - 2026-12-17

Correctness fixes; no new features and no database changes.

### Added

- Removing an exercise that has completed sets from the workout in progress asks for confirmation first.
- Settings warn when the workout reminder is on but notifications are turned off, with a shortcut to the
  notification settings.

### Changed

- The project moved into the `android/` folder of the repository, which now also holds the iOS app (`ios/`).
  Release tags are prefixed from now on: `android-vX.Y.Z`.

### Fixed

- Adding exercises, finishing a workout and starting one from a routine are each written in a single transaction,
  so an interrupted write can no longer leave a half-written workout.
- Saving a workout as a routine keeps sets, reps and rest within the routine limits (for example 12 sets become 10).
- Workouts with the same start time keep a stable order in the history.
- Health Connect sync also runs every time the app comes to the foreground, so pending workouts are written right
  after the permission is granted, also when the process was started in the background by a reminder or an alarm.
- The "rest is over" notification is removed when a new rest timer starts or the timer is skipped, and a running
  timer switches to an exact alarm as soon as the permission is granted.
- When saving a set fails, the row goes back to the stored values instead of showing an unsaved value as saved, and
  the same value can be entered again.
- The same error shown twice in a row in the settings is shown both times.
- The progress summary and charts follow the calendar: they are recomputed when the day changes.

## [1.0.0] - 2026-12-05

First public release.

### Added

- Exercise library with 64 built-in exercises (English and Turkish names), search and muscle-group filter.
- Custom exercises: add, edit and delete; exercises used in a workout or routine are archived instead of deleted.
- Active workout logging: add exercises, log weight, reps or duration per set, finish or discard the workout.
- Set hints from the previous workout of the same exercise.
- Rest timer after each completed set (±15 s, skip) with a notification when the app is in the background.
- Routines (workout templates) with target sets, reps and rest per exercise, and drag-and-drop reordering.
- Start a workout from a routine; save a finished workout as a routine.
- Workout history with a monthly calendar and list.
- Workout detail with duration and volume; edit name, note and sets.
- Delete a workout from the history with undo.
- Progress screen: weekly volume chart, estimated 1RM chart per exercise and weekly streak.
- Personal records (heaviest set, estimated 1RM, best session volume) with a celebration for a new 1RM record.
- Optional Health Connect sync of finished workouts; edits and deletions are reflected, failed writes are retried.
- kg/lb units on all screens (weights are always stored in kg).
- Theme setting (system, light, dark) with dynamic color on Android 12+.
- In-app language: system, English or Turkish.
- Default rest time and weekly streak goal settings.
- Workout reminders on selected days and time, skipped on days with a workout.
- CSV export of all finished workouts.
- About section and open-source licenses screen.
- Adaptive launcher icon, splash screen and navigation transitions.
- Empty and loading states on list screens.
- A clear error message instead of a crash when saving fails.
- Signed release APK published to GitHub Releases on version tags.

[Unreleased]: https://github.com/efenlbnt/fitness-log/compare/android-v1.0.1...HEAD
[1.0.1]: https://github.com/efenlbnt/fitness-log/compare/android-v1.0.0...android-v1.0.1
[1.0.0]: https://github.com/efenlbnt/fitness-log/releases/tag/v1.0.0
