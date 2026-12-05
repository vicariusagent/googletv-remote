# Tested-device compatibility matrix

This document records observed behaviour on physical devices. It is intentionally separate from the intended compatibility described in the README.

**No device compatibility is currently verified by this repository.** A blank or untested entry must not be interpreted as support.

## Test status

Use these status values:

- **Not tested** — no test has been performed.
- **Pass** — the listed capability was tested successfully.
- **Partial** — it works with documented limitations.
- **Fail** — the capability was tested and did not work.
- **Not applicable** — the device does not expose that capability.

## Device matrix

| Manufacturer / device | Model identifier | Android / Google TV version | Remote protocol / Cast support | Discovery | Pairing | D-pad | Back / Home | Text input | Media session | Volume / power | App version | Status / notes | Tested date |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| — | — | — | — | Not tested | Not tested | Not tested | Not tested | Not tested | Not tested | Not tested | — | No physical-device results recorded yet | — |

## Test procedure

For each device, record:

1. Exact product name and model identifier from device settings or its label.
2. Android / Google TV version and, where relevant, Android TV Remote Service version.
3. Whether the device is a Google TV / Android TV device or a traditional Cast-only Chromecast.
4. Discovery result on the same local network.
5. Pairing outcome, including whether a PIN flow was required.
6. Each capability independently: D-pad, select, Back, Home, text entry, voice pathway, media-session controls, volume, power, and app launching.
7. Reconnection after app restart and device sleep, plus any observed latency or reliability issues.
8. App build/version, date, network conditions, and concise reproduction notes.

## Important distinctions

- A successful Cast media session does not prove that general TV navigation is supported.
- Traditional Chromecast dongles may expose Cast playback controls without exposing D-pad, Home, Back, or keyboard control.
- Power, volume, mute, and app launching depend on device APIs, HDMI-CEC, receiver support, and the TV setup. Record each separately.
- Do not generalize a result from one model or firmware version to an entire manufacturer or platform family.

## Adding a test result

Update this table only after testing a physical device. Include enough detail for another contributor to reproduce the result. Keep failures and partial results: they are useful compatibility information.
