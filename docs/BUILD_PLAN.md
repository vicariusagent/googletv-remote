# Pollux implementation plan

## Confirmed setup

- Application ID: io.github.vicariusagent.pollux
- Minimum Android: API 29
- Test phones: Samsung Galaxy A16 and Galaxy A33
- Primary TV targets: Chromecast with Google TV 4K and HD
- Branch: main; build environment: GitHub Actions
- Requested build artifacts: APK and AAB
- Distribution for now: GitHub only; no Play Store publishing
- Fully customisable remote layouts
- App shortcuts on dedicated buttons and long-press actions
- Navigation choice: automatic, D-pad, touchpad or hybrid
- Automatic reconnection
- Cast developed in parallel with Android TV remote
- Floating Remote required for first release

## Gradle modules

| Module | Responsibility |
| --- | --- |
| app | Compose application, navigation and feature screens |
| core:model | Platform-independent device, capability, command and layout models |
| core:remote | Android TV remote provider boundary and protocol implementation |
| core:cast | Google Cast media-session provider boundary and SDK integration |
| core:designsystem | Pollux Material 3 theme and shared design tokens |

The UI must not depend directly on device protocols. Android TV remote and Cast media sessions are separate providers with different capabilities.

## Implementation sequence

1. Native Android project, API 29 baseline, Compose design system and initial app shell.
2. Local-network discovery and Android TV Remote v2 secure pairing.
3. Google Cast discovery and media-session controls, developed in parallel.
4. Device identity and capability-aware unified device UI.
5. Persisted custom layouts, app shortcuts, tap/long-press actions and per-device profiles.
6. Floating Remote: explicit overlay permission, drag, edge snapping, compact layout and restore behaviour.
7. Keyboard, touchpad, voice and supported system commands.
8. Compatibility, security, accessibility and battery/network testing.
9. Test on Galaxy A16/A33 and Chromecast with Google TV 4K/HD; record every result.
10. Add manual-only GitHub Actions, run first build after initial implementation is complete, then publish APK/AAB artifacts to GitHub releases only after explicit approval.

## Compatibility and privacy guardrails

- Android TV Remote v2 is not treated as a stable public Android SDK; its implementation remains isolated and requires physical-device verification.
- Traditional Cast-only Chromecast devices are not assumed to support D-pad, Home, Back, TV keyboard or arbitrary app launching.
- Power, volume, mute and app launching are capability-gated.
- Pairing credentials must never be logged.
- Overlay and microphone permissions are requested only when their features are enabled.
- No account, backend, analytics, ads or subscription are in the current plan.

## Initial toolchain

Android Gradle Plugin 9.1.1, Gradle 9.3.1, Java 17, Kotlin 2.2.10, Compose BOM 2026.11.01 and Google Cast Android Sender 23.0.0. Version alignment will be verified by the first CI build.

GitHub Actions is deliberately not configured to run on push during implementation.
