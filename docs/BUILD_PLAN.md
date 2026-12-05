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
| core:remote | Android TV Remote discovery, pairing, TLS client and commands |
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

### Discovery, pairing protocol and Cast integration

- Android TV Remote mDNS discovery uses _androidtvremote2._tcp. and resolves host addresses.
- Android TV Remote v2 pairing and remote-session client implementation is integrated.
- Client RSA identity is generated and held by Android Keystore; private key material is not exported.
- First pairing accepts the TV's self-signed certificate only for the PIN proof. Successful pairing pins that TV's SHA-256 certificate fingerprint for subsequent sessions.
- Protocol messages and typed text are not logged.
- Google Cast uses the official Sender SDK, its Cast button, receiver discovery and session lifecycle.
- Cast media state is exposed through a dedicated provider.
- The provider adapter maps TV connection, pairing and remote-command states into Pollux's domain API.
- Pairing PIN dialog and initial D-pad, Home/Back, media, volume and text-entry controls are wired to the provider.
- Cast UI exposes receiver selection, playback/pause and session ending.
- Shortcut layouts persist locally; buttons support custom labels, package-ID app launch, tap/long-press actions, reorder and removal.
- Floating Remote is an opt-in special-use foreground service with overlay permission gating, drag/edge snap, collapse/expand and D-pad/system buttons and saved app shortcuts. It shares the process-wide remote provider and remembered last device.
- D-pad, swipe touchpad and hybrid navigation are wired; navigation and theme preferences persist locally.
- The selected TV is remembered and the provider retries dropped connections with bounded backoff.
- Compilation and physical-device verification remain outstanding.

## Implementation sequence

1. Native Android project, modular foundation and design system.
2. Android TV Remote v2 discovery, secure PIN pairing and TLS identity persistence.
3. Google Cast receiver discovery, session lifecycle and media controls.
4. Wire pairing, connection and remote commands into the Compose UI.
5. Unified device identity and capability-aware UI.
6. Persisted custom layouts, app shortcuts, tap/long-press actions and per-device profiles.
7. Verify Floating Remote permission flow, foreground-service lifecycle, drag/edge snapping, collapse/expand, and reconnect behaviour.
8. Keyboard, touchpad, voice and supported system commands.
9. Compatibility, security, accessibility and battery/network testing.
10. Test on Galaxy A16/A33 and Chromecast with Google TV 4K/HD; record every result.
11. Add manual-only GitHub Actions and run the first build only after the initial implementation is complete. Publish APK/AAB artifacts to GitHub only; no Play Store publishing.

## Protocol and compatibility guardrails

- Android TV Remote v2 is not treated as a stable public Android SDK; implementation remains isolated and must be verified on physical hardware.
- The protocol uses separate TLS channels: pairing on port 6467 and remote control on port 6466.
- A paired client identity must remain stable across app updates; losing it may require pairing again.
- The client identity is protected by Android Keystore. The TV certificate is pinned after the user verifies the on-screen pairing PIN.
- Traditional Cast-only Chromecast devices are not assumed to support D-pad, Home, Back, keyboard entry or arbitrary app launching.
- Power, volume, mute and app launching are capability-gated.
- Pairing PINs and private key material must never be logged.
- Overlay and microphone permissions are requested only when their features are enabled.
- App backup is disabled to avoid restoring pairing flags without the corresponding device-bound Keystore identity.
- No account, backend, analytics, ads or subscription are in the current plan.

## Build toolchain

- Android Gradle Plugin 9.4.1
- Gradle 9.8.1
- JDK 17
- Kotlin 2.5.0
- Compose BOM 2026.11.01
- Protobuf Gradle plugin 0.10.1 / protobuf-javalite 3.25.5
- Google Cast Android Sender 23.0.0

AGP 9.4 requires Gradle 9.6 or newer and JDK 17; the wrapper is configured with Gradle 9.8.1. Kotlin 2.5.0 was released on 2 December 2026. Cast Sender 23.0.0 is the October 2026 release.

GitHub Actions must remain untriggered until the initial implementation is complete.
