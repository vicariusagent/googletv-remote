# Contributing to Pollux

Thanks for your interest in Pollux. The project is in early implementation, and device compatibility must be verified rather than assumed.

## Development setup

- Android Studio with Android SDK Platform 37
- JDK 17
- Android Gradle Plugin 9.4.1 / Gradle 9.8.1
- Kotlin 2.5.0

Open the repository in Android Studio and sync the Gradle project with ./gradlew. The Gradle wrapper is checked in. The first manual-only CI workflow will be added after the initial implementation is ready.

## Project principles

- Keep the UI independent from device protocol implementations.
- Keep Android TV Remote and Google Cast behind separate provider interfaces.
- Keep shared device and remote-layout models platform-independent.
- Gate controls by device capabilities.
- Do not claim support without testing on the relevant physical device and firmware.
- Request microphone, overlay and other sensitive permissions only when needed.
- Never log pairing PINs, certificates, keys or other credentials.
- Preserve accessibility and one-handed usability.

## Compatibility reports

Include the exact device model, firmware, Android / Google TV version, Android TV Remote Service version where available, network setup, Pollux build and reproduction steps. Keep failures and partial results in the report. Do not post pairing credentials or private keys.

## Pull requests

Include the problem being solved, implementation notes, tests performed, screenshots for UI changes, device details where relevant, and privacy or permission implications.

## License

Contributions are provided under the repository's Apache License 2.0, subject to its terms.
