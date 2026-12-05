# Contributing

Thank you for your interest in contributing to Google TV Remote.

The project is in planning / early development. The first priority is to establish a reliable native Android baseline and validate device compatibility before accepting changes that depend on undocumented device behaviour.

## Before contributing

- Check the README and existing issues to understand the current scope.
- For substantial changes, open an issue first so the approach can be discussed.
- Keep changes focused and explain the user problem they solve.
- Do not claim device or protocol support without testing it on the relevant hardware.
- Do not commit signing keys, local configuration, credentials, pairing secrets, or private device data.

## Development workflow

The Android project structure, supported Android Studio / JDK / Gradle versions, build commands, and test commands have not yet been established. These instructions will be completed when the initial Gradle project is committed.

Until then:

1. Discuss proposed work in a GitHub issue.
2. Keep implementation proposals aligned with the documented local-first architecture.
3. Include screenshots or recordings for UI changes where practical.
4. Include device model, Android / Google TV version, protocol, and test result for compatibility-related changes.
5. Describe known limitations and reproduction steps for bug reports.

## Pull requests

A pull request should include:

- A concise description of the change and its motivation.
- Linked issue, if one exists.
- Screenshots for visible UI changes.
- Tests performed and their results.
- A clear list of devices and versions tested, where relevant.
- Any compatibility, privacy, permission, or security implications.

Do not mark a feature as universally supported based on a single device.

## Code and design principles

- Prefer Kotlin, Jetpack Compose, and Material 3 for native app work.
- Keep device protocols behind provider interfaces; avoid coupling UI components directly to protocol implementations.
- Treat Google Cast media-session control and Android TV remote control as distinct capabilities.
- Request Android permissions only when the related feature is used.
- Keep network operations local to the user's network unless a future, explicitly documented feature requires otherwise.
- Preserve accessibility, one-handed usability, and system/dynamic-colour behaviour.

## Security and responsible disclosure

Do not publish pairing credentials, private keys, network captures containing secrets, or personally identifying device information in issues. For a suspected security vulnerability, avoid posting exploit details publicly; contact the repository maintainer privately through GitHub.

## License

By contributing, you agree that your contributions are provided under the repository's Apache License 2.0, subject to its terms.
