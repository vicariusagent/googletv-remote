# Google TV Remote

A free, open-source native Android remote for Google TV, Android TV and Google Cast devices. Built around a customizable, one-handed remote experience with floating controls, flexible navigation and quick access.

> **Project status: Planning / early development.** The repository has been created and the product direction is being defined. Features described below are goals, not a claim that they are already implemented or supported on every device.

## Project goals

- A genuinely useful remote that is free to use.
- A native Android experience built with Kotlin, Jetpack Compose and Material 3.
- A light interface inspired by the familiar Chromecast remote, a charcoal dark theme, and a system theme option.
- Material You dynamic colour on supported Android versions and devices.
- One-handed operation, including a repositionable floating remote that can snap to either screen edge.
- Customizable controls and navigation: D-pad, directional gestures, or a hybrid mode.
- A full remote and a separately configurable compact floating remote.
- Keyboard input, voice search and media-session controls where supported.
- Home-screen widgets, a Quick Settings tile and other convenient Android entry points where platform APIs permit.
- Local-first operation, with no project account, subscription or cloud backend planned.

## Device compatibility

The app is intended to work across more than one kind of Google TV / Chromecast device. The available controls depend on the device and the protocol it exposes.

| Device / platform | Intended support |
| --- | --- |
| Google TV devices | Full remote controls when a compatible Android TV Remote Service / Remote protocol is available; Cast media controls where supported |
| Android TV devices | Full remote controls when a compatible remote service and protocol are available; Cast media controls where supported |
| Chromecast (1st, 2nd and 3rd generation) | Google Cast media-session controls when a compatible Cast session is active |
| Chromecast Ultra | Google Cast media-session controls when a compatible Cast session is active |

### Important distinction

Traditional Chromecast dongles are Cast receivers, not Android TV devices. They do **not** expose the same general-purpose TV navigation interface as Google TV / Android TV devices. On those Chromecast models, the app can aim to provide Cast-session features such as playback and media status; it cannot promise D-pad navigation, Home / Back buttons, general text entry or launching TV apps.

Likewise, full remote functionality on Google TV and Android TV depends on the target device's remote service, protocol compatibility and pairing behaviour. Compatibility must be tested against real devices. Not every feature—such as power, volume, mute or app launching—is guaranteed on every model or television setup.

The project will distinguish supported capabilities from unavailable controls rather than presenting every button as universally functional.

## Planned experience

- Device discovery, secure pairing and remembered devices.
- D-pad, swipe navigation and hybrid navigation.
- Select / OK, Back, Home and other supported system commands.
- Manually activated keyboard and text input.
- Voice search through supported Android and target-device pathways.
- Media controls and session information through Google Cast where available.
- A movable, edge-snapping floating remote with adjustable size and transparency.
- Custom button layouts, shortcuts and per-device preferences.
- Home-screen widget and Quick Settings tile.
- Light, dark and system themes, with dynamic colour where available.

These are design and development goals. Their final availability will be documented as implementation and device testing progress.

## Technical direction

The current planned Android stack is:

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Design system:** Material 3
- **App state:** ViewModel, Kotlin Coroutines and Flow
- **Preferences:** DataStore
- **Device discovery:** Android Network Service Discovery (NSD), subject to protocol testing
- **TV remote control:** A dedicated Android TV Remote protocol provider, subject to compatibility validation
- **Cast media control:** Google Cast Android Sender SDK
- **Android integrations:** Glance widgets, Quick Settings TileService, and platform overlay APIs where permitted

The remote and Cast capabilities will be kept behind separate provider interfaces. This is intentional: Cast media-session control and Android TV system-remote control are different capabilities and should not be conflated.

Specific dependency versions and implementation choices will be recorded as the build plan is finalized.

## Privacy

The project is designed to be local-first:

- No project account or subscription is planned.
- No project-operated cloud backend is planned.
- Device discovery and remote commands are expected to operate over the local network.
- Microphone, overlay and other sensitive Android permissions should be requested only when the related feature is used.
- Clipboard content should only be sent to a device after an explicit user action.

The final privacy behaviour will be documented alongside the implemented features. Third-party SDKs and platform services may have their own data practices; those will be reviewed and disclosed before release.

## Contributing

Contributions, bug reports and device-compatibility reports will be welcome. Before submitting protocol changes or device-specific behaviour, please include the device model, Android / Google TV version and the steps needed to reproduce the issue. Do not include pairing codes, credentials or other secrets in issues.

Contribution guidelines and a tested-device matrix will be added as the project moves into implementation.

## License

This project is licensed under the **Apache License 2.0**. See [LICENSE](LICENSE).

You may use, modify, distribute and build commercial products from the source under the license terms. When redistributing the project or derivative works, retain the required copyright, license and attribution notices, provide a copy of the license, and mark modified files appropriately.

The license does not grant permission to use the project's name, logos or other trademarks to imply endorsement or to present an unofficial fork as the original project.

## Trademark and affiliation notice

Google, Google TV, Android, Android TV and Chromecast are trademarks of Google LLC. This is an independent, community project and is not affiliated with, endorsed by or sponsored by Google LLC.

---

This project is in its planning and early-development stage. Compatibility claims will be updated as features are implemented and verified on physical devices.
