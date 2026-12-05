# Pollux implementation plan

## Confirmed setup

- Application ID: io.github.vicariusagent.pollux
- Minimum Android: API 29
- Test phones: Samsung Galaxy A16 and Galaxy A33
- TV targets: Chromecast with Google TV 4K and HD
- Branch: main; build environment: GitHub Actions
- Requested artifacts: APK and AAB
- Distribution for now: GitHub only; no Play Store publishing
- Fully customisable remote layouts
- App shortcuts on dedicated buttons and long-press actions
- Navigation choice: automatic, D-pad, touchpad or hybrid
- Automatic reconnection
- Cast developed in parallel with Android TV remote
- Floating Remote required for first release

## Architecture

| Module | Responsibility |
| --- | --- |
| app | Compose application, navigation and feature screens |
| core:model | Platform-independent device, capability, command and layout models |
| core:remote | Android TV Remote discovery, pairing and control |
| core:cast | Google Cast discovery and media-session controls |
| core:designsystem | Pollux Material 3 theme and shared design tokens |

The UI must not depend directly on device protocols. Android TV Remote and Cast are separate providers with different capabilities.

## Progress

### Foundation committed

- Native Android Gradle project and wrapper.
- API 29 baseline and requested application ID.
- Compose app shell and five primary destinations.
- Light, dark and System themes with dynamic colour on supported Android versions.
- Device capability and custom remote action models.
- Separate TV remote and Cast provider interfaces.
- Initial test for shortcut tap and long-press model.
- Manual-only CI intentionally deferred.

### Discovery and Cast integration in progress

- Android TV Remote mDNS discovery uses _androidtvremote2._tcp. and resolves host addresses.
- Cast SDK uses its own Cast button, receiver discovery and session lifecycle.
- Cast media state is exposed through a dedicated provider.
- Secure pairing, persistent TV remote sessions and live command dispatch remain next.
- Physical-device verification is still required.

## Implementation sequence

1. Native Android project, modular foundation and design system.
2. Android TV Remote v2 discovery, secure PIN pairing and TLS identity persistence.
3. Google Cast receiver discovery, session lifecycle and media controls.
4. Unified device identity and capability-aware UI.
5. Persisted custom layouts, app shortcuts, tap/long-press actions and per-device profiles.
6. Floating Remote: explicit overlay permission, drag, edge snapping, compact layout and restore behaviour.
7. Keyboard, touchpad, voice and supported system commands.
8. Compatibility, security, accessibility and battery/network testing.
9. Test on Galaxy A16/A33 and Chromecast with Google TV 4K/HD; record every result.
10. Add manual-only GitHub Actions and run the first build only after the initial implementation is complete. Publish APK/AAB artifacts to GitHub only; no Play Store publishing.

## Protocol and compatibility guardrails

- Android TV Remote v2 is not treated as a stable public Android SDK; implementation remains isolated and must be verified on physical hardware.
- The protocol uses separate TLS channels: pairing on port 6467 and remote control on port 6466.
- A paired client identity must remain stable across app updates; losing it may require pairing again.
- Do not disable server trust checks indiscriminately. The protocol's self-signed peer identity must be validated using the pairing handshake and documented certificate proof.
- Traditional Cast-only Chromecast devices are not assumed to support D-pad, Home, Back, keyboard entry or arbitrary app launching.
- Power, volume, mute and app launching are capability-gated.
- Pairing PINs and private key material must never be logged.
- Overlay and microphone permissions are requested only when their features are enabled.
- No account, backend, analytics, ads or subscription are in the current plan.

## Build toolchain

- Android Gradle Plugin 9.4.1
- Gradle 9.8.1
- JDK 17
- Kotlin 2.5.0
- Compose BOM 2026.11.01
- Google Cast Android Sender 23.0.0

AGP 9.4 requires Gradle 9.6 or newer and JDK 17; the wrapper is configured with Gradle 9.8.1. Kotlin 2.5.0 was released on 2 December 2026. Cast Sender 23.0.0 is the October 2026 release.

GitHub Actions must remain untriggered until the initial implementation is complete.
