# Pollux

**Pollux** is a free, open-source native Android remote for compatible Google TV and Android TV devices, with separate Google Cast media controls.

> **Development status: early access / hardware verification pending.** The current source includes Android TV Remote v2 discovery, TLS pairing, remote controls, text input, opt-in voice search, local shortcut customisation, app launch presets, a floating remote and Google Cast media controls. GitHub Actions builds the debug APK and unsigned release AAB. The first installation has exposed a Devices-screen crash on a Samsung phone; the Cast route-button integration has been isolated with a guarded fallback, but the repaired build still needs to be installed and tested. No physical device is currently marked as verified.

## Product direction

- Kotlin, Jetpack Compose and Material 3.
- Chromecast-inspired light appearance, charcoal dark appearance and System option.
- Material You dynamic colour on supported Android versions.
- Custom shortcut labels, tap and long-press actions, reorder and remove.
- D-pad, swipe touchpad, hybrid and automatic navigation modes.
- Android TV Remote v2 pairing, local controls, text entry and opt-in voice search on compatible TVs.
- Bounded automatic reconnection after a dropped connection.
- Floating Remote with overlay permission, connection status and disabled controls while disconnected.
- Google Cast receiver selection, playback, seek, receiver-volume adjustment and session ending.
- Local-first: no Pollux account, backend, ads, subscription, analytics or cloud service planned.

## App launching

The Android TV Remote v2 protocol does not provide a reliable installed-app catalogue. Pollux therefore provides common app launch presets and a custom package-ID field. Package IDs and app-link support vary by TV, region and installed app version; sending a launch request does not guarantee the TV opened the app.

## Device compatibility

Phone controllers: Samsung Galaxy A16 and Galaxy A33. TV targets: Chromecast with Google TV 4K and HD.

Android TV Remote v2 discovery and Google Cast discovery are separate. A Cast receiver may support media sessions without exposing TV navigation. Traditional Chromecast devices must not be assumed to expose D-pad, Home, Back, keyboard entry or arbitrary app launching.

See [the tested-device matrix](docs/TESTED_DEVICES.md). All four initial targets remain **Not tested** until physical verification is recorded.

## Project structure

- `app` — Compose application, navigation, voice capture and floating overlay
- `core/model` — platform-independent device, capability, command and layout models
- `core/remote` — Android TV Remote discovery, pairing, TLS client and commands
- `core/cast` — Google Cast discovery and media-session controls
- `core/designsystem` — Pollux Material 3 theme

## Build requirements

- JDK 17
- Android SDK Platform 37.2
- Checked-in Gradle wrapper (Gradle 9.8.1)
- Android Gradle Plugin 9.4.1

Open the repository in Android Studio and sync the Gradle project using the checked-in wrapper.

GitHub Actions runs unit tests, Android lint, debug APK assembly and unsigned release AAB bundling on pushes to `main`. Download artifacts from the [Actions page](https://github.com/vicariusagent/googletv-remote/actions).

## Privacy and security

Pollux is designed for local-network operation. The Android TV Remote client identity is generated and retained by Android Keystore. TV server certificate fingerprints are pinned after successful PIN pairing. Pairing PINs and protocol payloads containing typed text are not logged. App backup is disabled so paired-device state cannot be restored without its Keystore identity. Microphone permission is requested only when the user starts voice search; audio is streamed to the selected TV and is not sent to a Pollux backend.

## Known verification limits

- The Android TV Remote v2 protocol is not a stable public Android SDK and needs hardware testing across TV firmware versions.
- The Cast route-button crash guard has not yet been verified on the user's Samsung phone.
- Voice capture needs testing against real Google TV voice sessions and different microphone implementations.
- Floating Remote foreground-service and overlay behaviour needs Samsung One UI testing, including battery optimisation and screen rotation.
- Noto Sans is not yet bundled as an app font; current typography uses Android/Compose system sans-serif.
- The unsigned AAB is not Play Store-ready; no signing or publishing is configured.

## Third-party code and affiliation

The Android TV Remote v2 protocol client is adapted from the Apache-2.0-licensed Android TV Remote project. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and the included third-party license text.

Pollux is licensed under Apache License 2.0; see [LICENSE](LICENSE). Google, Google TV, Android, Android TV and Chromecast are trademarks of Google LLC. Pollux is an independent project and is not affiliated with, endorsed by or sponsored by Google.
