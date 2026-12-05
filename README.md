# Pollux

**Pollux** is a free, open-source native Android remote for compatible Google TV and Android TV devices, with Google Cast media controls.

> **Development status: early implementation.** The native Android project foundation and initial interface are being established. Discovery, pairing, remote commands, Cast sessions and Floating Remote are not yet claimed as working until implemented and tested on physical devices.

## Product direction

- Kotlin, Jetpack Compose and Material 3.
- Light Chromecast-inspired default, charcoal dark theme and System option.
- Material You dynamic colour where supported.
- Fully customisable remote buttons and layouts.
- App shortcuts on dedicated buttons and long-press actions.
- Automatic navigation choice, with D-pad, touchpad and hybrid options.
- Automatic reconnection and remembered devices.
- Floating Remote is a first-release requirement.
- Google Cast media controls developed alongside Android TV remote control.
- Local-first: no Pollux account, backend, ads, subscription or cloud service planned.

## First test devices

Phone controllers: Samsung Galaxy A16 and Galaxy A33. TV targets: Chromecast with Google TV 4K and HD.

Traditional Chromecast dongles are a separate Cast-only category. They may expose media-session controls but must not be assumed to expose D-pad, Home, Back, keyboard entry or app launching. The UI will show only the capabilities available from the selected device.

See [the tested-device matrix](docs/TESTED_DEVICES.md) for physical test results. Untested devices are not represented as verified.

## Project structure

- app — Compose application and navigation
- core/model — platform-independent device, capability, command and layout models
- core/remote — Android TV remote provider boundary and protocol implementation
- core/cast — Cast media-session provider boundary and SDK integration
- core/designsystem — Pollux Material 3 theme

## Build requirements

- Android Studio with Android SDK Platform 37
- JDK 17
- Android Gradle Plugin 9.4.1 and Gradle 9.8.1

Open the repository in Android Studio and sync the Gradle project with ./gradlew. The Gradle wrapper is checked in. A manual-only GitHub Actions workflow will be added after the initial implementation is ready.

## Build plan

See [docs/BUILD_PLAN.md](docs/BUILD_PLAN.md) for the confirmed setup, architecture, implementation order and compatibility guardrails.

## Privacy

Pollux is designed for local-network operation. Sensitive permissions will be requested only when their associated features are enabled. Pairing credentials must be protected and never logged. There is no Pollux cloud account or backend in the current plan.

## License and affiliation

Licensed under Apache License 2.0; see [LICENSE](LICENSE). Google, Google TV, Android, Android TV and Chromecast are trademarks of Google LLC. Pollux is an independent project and is not affiliated with, endorsed by or sponsored by Google.
