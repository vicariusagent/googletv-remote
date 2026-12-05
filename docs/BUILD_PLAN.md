# Pollux implementation and verification plan

## Confirmed setup

- Application ID: `io.github.vicariusagent.pollux`
- Minimum Android: API 29; target SDK 35
- Controller test phones: Samsung Galaxy A16 and Galaxy A33
- TV targets: Chromecast with Google TV 4K and HD
- Primary branch: `main`
- Build and distribution: GitHub Actions artifacts; no Play Store publishing or signing
- Stack: Kotlin, Jetpack Compose, Material 3, Android TV Remote v2 and Google Cast Sender SDK
- Local-first: no Pollux account, backend, analytics, ads or subscription

## Architecture

| Module | Responsibility |
| --- | --- |
| app | Compose screens, voice capture, navigation and floating overlay |
| core:model | Device, capability, command and layout models |
| core:remote | Android TV Remote discovery, pairing, TLS client and commands |
| core:cast | Google Cast discovery and media-session controls |
| core:designsystem | Pollux Material 3 theme |

Android TV Remote and Cast are separate providers. A Cast media session does not imply that a receiver supports D-pad, Home, Back, text input or app launching.

## Current implementation

### Android TV Remote

- mDNS discovery uses `_androidtvremote2._tcp.` and resolves the service host.
- Pairing and control use separate TLS channels on ports 6467 and 6466.
- Client RSA identity is generated and held by Android Keystore.
- The TV certificate fingerprint is pinned after successful PIN verification.
- Pairing reads have a bounded socket timeout; failed and cancelled TLS attempts close their sockets.
- Disconnect handling distinguishes user disconnects from dropped connections.
- Reconnection uses bounded exponential-style backoff and waits for a terminal connection result rather than treating the initial Connecting state as a successful attempt.
- D-pad, select, Home, Back, media keys, volume, mute, power, text input and app-link launch are implemented.
- Text input payloads and pairing secrets are not logged.

### Cast

- Google Cast Sender SDK integration and receiver selection are present.
- Session state, title and playback state are surfaced.
- UI exposes play/pause, seek, receiver volume and ending a session.
- Cast-only devices are not presented as Android TV remote targets.

### App and floating remote

- Light, dark and System theme choices with dynamic colour on supported Android versions.
- D-pad, touchpad, hybrid and automatic navigation modes.
- Local shortcut labels, tap and long-press actions, reordering, removal and custom package IDs.
- App screen has common launch presets and a custom package-ID launch field. Installed-app enumeration is not available through the current Remote v2 protocol.
- Voice search requests microphone permission only when invoked and streams 8 kHz mono PCM to a compatible TV voice session.
- Floating Remote has an opt-in overlay permission flow, foreground notification, drag/edge snapping, collapse/expand, shared shortcuts, live connection status and disabled remote controls while disconnected.

## Repair work in this pass

1. Guard Cast route-button creation so a Cast SDK/view setup exception falls back to a disabled explanatory view instead of crashing Devices navigation.
2. Correct reconnect handling for dropped sockets; add bounded retries that wait for Connected, NeedsPairing or Error.
3. Bound pairing socket reads, close failed sockets and preserve coroutine cancellation.
4. Make the shortcut editor scroll on smaller screens.
5. Replace the empty Apps placeholder with launch presets and custom package-ID launching.
6. Surface Cast seek and receiver-volume controls.
7. Add opt-in microphone voice search for TVs that advertise voice support.
8. Add Floating Remote connection status and disable commands while disconnected.
9. Add unit tests for reconnect backoff and update project documentation to distinguish implemented features from hardware-verified behaviour.

## Remaining verification and product work

These items cannot be truthfully marked complete from a source review or CI build alone:

- Install and open the repaired APK on Galaxy A16 and A33; verify both Find a device and Devices navigation.
- Discover, pair, reconnect and control Chromecast with Google TV 4K and HD.
- Verify TV firmware compatibility, certificate pinning, text entry, key repeats and launch requests.
- Test voice capture end-to-end and confirm microphone permission denial/revocation behaviour.
- Test Cast receiver discovery, playback, seek and volume with active media sessions.
- Test Floating Remote on Samsung One UI: permission, foreground notification, drag, snap, collapse, screen rotation, battery restrictions and service stop.
- Verify accessibility semantics, TalkBack, touch targets, font scaling, landscape layout and smaller displays.
- Bundle Noto Sans as a licensed local font asset; the current UI uses the platform sans-serif.
- Consider app-specific deep links and a user-maintained app catalogue after device compatibility is established.
- Configure signing only when the user is ready for a release distribution path.

## Build and CI

GitHub Actions runs on pushes to `main` and manually. The workflow runs unit tests, lint, debug APK assembly and unsigned release AAB bundling, then uploads artifacts and reports. A successful build verifies compilation and the automated checks only; it does not verify device connectivity or runtime stability.

## Compatibility and security guardrails

- Android TV Remote v2 is not treated as a stable public Android SDK; isolate it and verify against real hardware.
- The client identity must remain stable across app updates; losing it may require pairing again.
- Keep private key material, PINs and typed text out of logs.
- Never assume traditional Chromecast devices expose TV navigation or arbitrary app launch.
- App availability, volume, power, mute and voice support vary by receiver and firmware.
- Overlay and microphone permissions are requested only when the corresponding user-started feature is enabled.
- App backup remains disabled to avoid restoring pairing flags without the corresponding Keystore identity.
- No backend or external service is required for normal remote operation.

## Toolchain

- Android Gradle Plugin 9.4.1
- Gradle 9.8.1
- JDK 17
- Kotlin 2.5.0
- Compose BOM 2026.11.01
- Protobuf Gradle plugin 0.10.1 / protobuf-javalite 3.25.5
- Google Cast Android Sender 23.0.0
