# Gyro Focus

Gyro Focus is a native Android clock and adjustable Pomodoro timer.

## Features

- Current time at the top in 12-hour `HH:MM AM/PM` format
- Center timer display
- Sliding bottom sheet for choosing a timer duration from 1 to 120 minutes
- Preset chips for common durations: 15, 25, 30, 50, and 60 minutes
- Start, Pause/Resume, and Reset controls
- Saved completed-session count
- Dark visual theme
- Haptic buzz when a timer finishes

## Build

Open this folder in Android Studio, let Gradle sync, then run the `app` configuration on a phone or emulator.

Command-line builds need an installed Android SDK plus Gradle or a Gradle wrapper:

```sh
./gradlew assembleDebug
```
