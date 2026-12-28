# StayFocused

StayFocused is an Android focus and distraction-blocking app built with Kotlin and Jetpack Compose. It combines focus timers, recurring schedules, app and website blocking, usage limits, and optional strict protection to help reduce phone distractions.

## Features

- **Focus timers**
  - Countdown timer
  - Stopwatch
  - Pomodoro timer with configurable focus and break periods
  - Foreground-service notification while a timer is active
- **Focus schedules**
  - Create named schedules with custom start and end times
  - Select active days of the week
  - Enable strict mode and configurable breaks
- **App blocking**
  - Block selected installed apps during focus sessions or active schedules
  - Set daily usage limits for individual apps
  - View today's screen time
- **Short-form content blocking**
  - YouTube Shorts
  - Instagram Reels
  - Facebook Reels
- **Website blocking**
  - Add and remove domains from a block list
  - Detection through supported browsers
- **Strict protection**
  - Restrict access to StayFocused settings and system Settings areas while protection is active
  - Optional Device Admin anti-uninstall protection
  - Block split-screen and floating-window use for blocked apps
- **Progress tracking**
  - Daily focus minutes
  - Completed sessions
  - Current streak
  - Total focus time
  - Configurable daily focus goal

## Technology

- Kotlin
- Android SDK 35
- Jetpack Compose / Material 3
- AndroidX Core, Lifecycle, Activity, and Navigation
- Kotlin Coroutines
- SharedPreferences-backed local state

## Requirements

- Android 7.0 (API 24) or newer
- Android Studio with JDK 17
- Android SDK 35

## Build and run

Clone the repository and open it in Android Studio, or build from the command line:

```bash
git clone https://github.com/paraskamdar700/Stay-Focus.git
cd Stay-Focus
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it on a connected device or emulator with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To run the tests and build checks:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

## Permissions

StayFocused requests the following permissions only for the features described:

| Permission | Purpose |
| --- | --- |
| Usage Access | Measures app usage and enforces daily limits |
| Accessibility | Detects blocked apps, short-form feeds, websites, and settings-tampering attempts |
| Device Admin | Prevents app removal while strict protection is active |
| Notifications | Displays and updates the active focus timer |
| Display over other apps | Supports the blocking overlay |
| Receive boot completed | Restores an active timer after a reboot |
| Foreground service | Keeps the focus timer running while the app is in the background |

Granting these permissions is optional for basic timer use, but blocking and strict protection require the relevant permissions to be enabled.

## Privacy

StayFocused stores app selections, schedules, timer state, limits, and focus statistics locally on the device using Android SharedPreferences. The app does not require an account and does not include a remote API or cloud-sync service in this repository.

## Project structure

```text
app/src/main/java/com/regainfree/app/
├── data/          # Models and local state repository
├── service/       # Timer, accessibility, boot, and device-admin services
├── ui/
│   ├── screens/   # Focus, schedule, blocker, and protection screens
│   └── theme/     # Compose theme and shared UI components
└── util/          # Usage and permission helpers
```
