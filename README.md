<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" alt="Traylane logo" />
</p>

# Traylane

An offline-first Kanban board for Android, built with Kotlin, Jetpack Compose (Material 3 Expressive) and Room. No accounts and no cloud. Network permissions serve one optional feature, [Web access](#web-access), which is off until you start it.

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
- Optional LAN [Web access](#web-access): open your board in a browser on the same Wi-Fi, read-only or with task editing and live updates, protected by a password and stopped automatically when idle

## Privacy

Traylane has no accounts, ads, analytics or trackers, and it never contacts a server on the internet. Your boards stay in a database on your device. Data leaves the app only when you export a backup file, or while you have Web access running and a browser opens your board.

## Web access

Open **Settings > Web access** and tap **Start** to open your board in a browser on the same Wi-Fi, or on the phone itself. Changes made on either side appear on the other right away.

- The server is off until you tap Start. It never starts on its own.
- It listens only on the phone's Wi-Fi address and `127.0.0.1`, never on mobile data. **Only localhost** drops the Wi-Fi address.
- Browsers can only read by default. **Full edit** also lets them add, edit, move and delete tasks. Stages, the archive and backups can only be changed on the phone.
- A password is required by default. With it turned off, anyone on the same Wi-Fi can read your board, and editing stays off unless **Only localhost** is on.
- It stops when you tap Stop in the app or the notification, when Wi-Fi disconnects (unless **Only localhost** is on), after about 30 minutes with no browser connected, and after about 8 hours in any case. While the phone is in deep sleep the last two can come late.
- While it runs on Wi-Fi, it announces itself to that network as "Traylane" over mDNS. If Android reports a `.local` name for the phone, the app shows that address too. **Only localhost** turns the announcement off.
- The QR code holds only the Wi-Fi address, never the password.
- **Traffic is plain HTTP and is not encrypted.** Someone able to capture traffic on your network can read your board and password, and with Full edit on could change your tasks. Use it only on networks you trust.

## Permissions

All seven exist for Web access.

| Permission | Why |
| --- | --- |
| `INTERNET` | Android requires it to open any network socket, including a local one |
| `ACCESS_NETWORK_STATE` | Find the Wi-Fi address and notice when Wi-Fi disconnects |
| `ACCESS_LOCAL_NETWORK` | Accept connections from your Wi-Fi and announce the server there on Android 17 and later. Asked when you tap Start |
| `FOREGROUND_SERVICE` | Keep the server running while the app is in the background |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | The foreground service type Android requires for this server |
| `CHANGE_WIFI_MULTICAST_STATE` | Android's condition for using that service type. Also used to announce the server on older Android versions |
| `POST_NOTIFICATIONS` | Show the notification with its Stop button on Android 13 and later. Optional |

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

## Roadmap

- Smaller quality-of-life items are tracked in the issue tracker.

## License

Traylane is free and open-source software licensed under the [GNU General Public License v3.0](LICENSE).

Copyright (C) 2026 naimr02
