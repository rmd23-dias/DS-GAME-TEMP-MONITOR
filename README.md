# DS GAME TEMP MONITOR

A lightweight Android temperature and device-status monitor for Samsung phones, including use while Samsung DeX is active.

## Features
- Battery temperature, battery percentage and voltage.
- Android system thermal status when exposed by the device.
- Approximate system RAM usage.
- Two-second sampling while the monitoring foreground service is running.
- Battery temperature history graph and high-temperature warning.
- No root required.

## Sensor limitations
Android does not provide ordinary third-party apps with universal CPU/GPU temperature access. This app does not fabricate CPU/GPU readings. It reports Android thermal status when available. Battery temperature comes from Android's battery broadcast.

## Build
Open with Android Studio (JDK 17, Android SDK 35), or install Gradle 8.9 and run:
`gradle assembleDebug`

APK output: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds the debug APK and uploads it as an artifact on each push to main.
