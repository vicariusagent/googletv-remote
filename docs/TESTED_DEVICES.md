# Tested-device compatibility matrix

This file records physical-device test results. A target device is not a verified device.

## Planned first test devices

| Device | Role | Test status |
| --- | --- | --- |
| Samsung Galaxy A16 | Phone / controller | Not tested |
| Samsung Galaxy A33 | Phone / controller | Not tested |
| Chromecast with Google TV 4K | Primary TV target | Not tested |
| Chromecast with Google TV HD | Primary TV target | Not tested |

## Test status values

- **Not tested** — no test has been performed.
- **Pass** — the capability was tested successfully.
- **Partial** — it works with documented limitations.
- **Fail** — the capability was tested and did not work.
- **Not applicable** — the device does not expose that capability.

## Capability checklist

For each physical device, record discovery, pairing, reconnection, D-pad, Select, Back, Home, text input, voice, app launching, Cast media session, playback, volume, mute and power separately.

Record the exact device model identifier, firmware, Android / Google TV version, Android TV Remote Service version where available, app version, date, network conditions and reproduction notes.

## Compatibility guardrails

- A Cast session does not prove general TV navigation is supported.
- Traditional Chromecast dongles are not assumed to expose D-pad, Home, Back, keyboard or app launching.
- Power, volume, mute and app launching depend on device APIs and the TV setup.
- Never generalise one device's test result to an entire manufacturer or platform family.
