<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" alt="Traylane logo" />
</p>

# Traylane

An offline-first Kanban board for Android, built with Kotlin, Jetpack Compose (Material 3 Expressive) and Room. No accounts, no cloud, and no permissions at all.

[![GitHub release](https://img.shields.io/github/v/release/naimr02/traylane?label=release&sort=semver)](https://github.com/naimr02/traylane/releases)
[![CI](https://github.com/naimr02/traylane/actions/workflows/ci.yml/badge.svg)](https://github.com/naimr02/traylane/actions/workflows/ci.yml)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="In Progress board" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Done stage with archive sweep" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Workspace Hub" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Settings with theme and card density" />
</p>

## Key Features

- Multi-stage Kanban boards with customizable columns and Work-In-Progress (WIP) limits
- Fast task editing with priorities, tags, checklists and subtasks, due dates, and quick actions
- Search, filtering, Task Archive, and one-tap archive sweep
- Board Pulse local analytics, so you can spot bottlenecks and task distribution at a glance
- Adaptive Material 3 Expressive design for phones, foldables and tablets, with light, dark and Android dynamic colors
- Local JSON backup and restore, with no cloud lock-in

## Privacy & Zero Permissions

Traylane declares **zero permissions** in its `AndroidManifest.xml`. Not even `INTERNET`. There are no analytics, no crash trackers, no ads and no accounts. Everything you create stays in a local database on your device, and the only way data leaves the app is when you export a backup file yourself.

## Download

Grab the latest APK from [GitHub Releases](https://github.com/naimr02/traylane/releases).

Two builds are published:

| Build | Package ID | Notes |
| --- | --- | --- |
| **STABLE** | `com.naimr02.traylane` | Signed release APKs on [GitHub Releases](https://github.com/naimr02/traylane/releases) |
| **BETA** | `com.naimr02.traylane.beta` | Automated debug builds under [GitHub Actions](https://github.com/naimr02/traylane/actions) (GitHub login required) |

Because STABLE and BETA use separate package IDs, they can be installed side by side on the same device. Neither one overwrites the data of the other.

## Build from Source

```bash
git clone https://github.com/naimr02/traylane.git
cd traylane
```

Requirements:

- Android Studio (using its bundled `jbr` JDK), or JDK 25 (Temurin)
- Android SDK with the platform matching `compileSdk` 37

Debug build:

```bash
./gradlew :app:assembleDebug
```

Unit and Compose tests:

```bash
./gradlew :app:testDebugUnitTest
```

Release builds need signing credentials. Put a `key.properties` file in the project root (it is git-ignored, along with the keystore) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Then run:

```bash
./gradlew :app:assembleRelease
```

Without `key.properties` the release build still runs, it just comes out unsigned.

## Roadmap (v1.1+)

- Optional LAN Web Access: a local-only server you can turn on to open your boards in a browser on the same network. When this lands, the `INTERNET` permission will be added strictly for local network access, and it stays optional and off by default.
- Smaller quality-of-life items are tracked in the issue tracker.

## License

Traylane is free and open-source software licensed under the [GNU General Public License v3.0](LICENSE).

Copyright (C) 2026 naimr02
