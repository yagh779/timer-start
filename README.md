# 片刻 (Timer)

English | [简体中文](README.zh.md)

An offline countdown timer for Android, inspired by pomodoro workflows. Built with Kotlin
Multiplatform and Jetpack Compose, with the entire UI implemented strictly on the
[Miuix](https://github.com/compose-miuix-ui/miuix) design framework.

## Features

- Countdown with hour / minute / second three-column wheel pickers (range 1s–23:59:59, 24-hour clock).
- Multiple alert points per timer (up to 10), each with a "remaining" or "elapsed" basis and its
  own ring duration.
- Ring modes: notification, sound, vibration (at least one required).
- Reusable templates whose name doubles as the tag.
- Up to 5 concurrent timers, with pause / resume / stop.
- Fully local persistence via DataStore; no network access.
- Theme: follow system / light / dark, plus default ring settings.
- Exact alarms, foreground alert playback, and re-scheduling after reboot.
- Self-drawn adaptive launcher icon.
- Recent finished records can be deleted; template deletion is supported.

## Tech stack

Kotlin 2.4.21 · Compose Multiplatform 1.12.0 · Miuix 0.9.4 · Android Gradle Plugin 9.5.1 ·
Gradle 9.9.0 · DataStore · kotlinx.serialization · kotlinx.datetime.

## Requirements

- Android 9 (API 28) or newer.
- ABIs: arm64-v8a, armeabi-v7a.

## Build

```bash
export JAVA_HOME="<path-to-jdk-21-or-newer>"
./gradlew :app:assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

Signed release builds are produced by the GitHub Actions workflow
`.github/workflows/android-release.yml`; tagging `v*` publishes a GitHub Release.

## Modules

- `shared/` — domain models, repositories, use cases, and the Compose (Miuix) UI.
- `app/` — Android integration: dependency container, exact-alarm scheduler, broadcast
  receivers, foreground alert service, and application entry point.

## Documentation

See `docs/prd/v1.0.0/` for the product requirements, design, technical design, data model,
implementation plan, and test plan.
