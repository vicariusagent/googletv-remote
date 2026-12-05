# Pollux

**Pollux** is a free, open-source native Android remote for compatible Google TV and Android TV devices, with Google Cast media controls.

> **Development status: early implementation.** The Android project foundation, Android TV Remote v2 discovery/client protocol, Android Keystore-backed pairing identity, per-TV certificate pinning and Cast Sender SDK integration are in place in the codebase. The pairing PIN dialog and initial remote command UI are now wired to the protocol client. A successful build and physical-device verification are still outstanding. Floating Remote now has an opt-in overlay service with drag, edge snapping, collapse/expand, D-pad controls and the same saved shortcut actions as the main remote. It still needs physical-device testing. App shortcut editing and TV app launch actions are wired but also need device verification.

## Product direction

- Kotlin, Jetpack Compose and Material 3.
- Light Chromecast-inspired default, charcoal dark theme and System option.
- Material You dynamic colour where supported.
- Fully customisable remote buttons and layouts, with locally saved shortcuts, custom app package IDs, tap/long-press actions, reordering and removal.
- App shortcuts on dedicated buttons and long-press actions.
- Navigation choice: D-pad, swipe touchpad, hybrid or automatic default.
- Remembered TV and bounded automatic reconnection retries.
- Floating Remote is a first-release requirement.
- Google Cast media controls developed alongside Android TV remote control.
- Local-first: no Pollux account, backend, ads, subscription or cloud service planned.

## First test devices

Phone controllers: Samsung Galaxy A16 and Galaxy A33. TV targets: Chromecast with Google TV 4K and HD.

Android TV Remote v2 discovery and Google Cast discovery are separate. A Cast receiver may support media sessions without exposing TV navigation. Traditional Chromecast dongles must not be assumed to expose D-pad, Home, Back, keyboard entry or app launching. Pollux will show only capabilities available from the selected device.

See [the tested-device matrix](docs/TESTED_DEVICES.md) for physical test results. Untested devices are not represented as verified.

## Project structure

- app — Compose application and navigation
- core/model — platform-independent device, capability, command and layout models
- core/remote — Android TV Remote discovery, pairing, TLS client and commands
- core/cast — Cast discovery and media-session controls
- core/designsystem — Pollux Material 3 theme

## Build requirements

- Android Studio with Android SDK Platform 37.2
- JDK 17
- Android Gradle Plugin 9.4.1 and Gradle 9.8.1

Open the repository in Android Studio and sync the Gradle project using the checked-in Gradle wrapper.

## Build plan

See [docs/BUILD_PLAN.md](docs/BUILD_PLAN.md) for the confirmed setup, architecture, implementation order and compatibility guardrails.

## Privacy and security

Pollux is designed for local-network operation. The Android TV Remote client identity is generated and retained by Android Keystore. TV server certificate fingerprints are pinned after successful PIN pairing. Pairing PINs and protocol payloads containing typed text are not logged. App backup is disabled so paired-device state cannot be restored without its Keystore identity. There is no Pollux cloud account or backend in the current plan.

## Third-party code

The Android TV Remote v2 protocol client is adapted from the Apache-2.0-licensed Android TV Remote project. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and the included third-party license text.

## License and affiliation

Licensed under Apache License 2.0; see [LICENSE](LICENSE). Google, Google TV, Android, Android TV and Chromecast are trademarks of Google LLC. Pollux is an independent project and is not affiliated with, endorsed by or sponsored by Google.
