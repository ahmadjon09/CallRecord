# Contributing

Thank you for helping improve OvozDaftar. Read the [device limitations](docs/DEVICE_SUPPORT.md) and [privacy notes](docs/PRIVACY.md) before changing capture or storage behavior.

## Local checks

Use JDK 17 and Android SDK platform 37. Before submitting a change, run:

```sh
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The Android CI workflow also assembles an unsigned release APK. Device-level audio and permission behavior must be verified on real devices; a passing unit test or emulator does not prove that call audio is captured.

## Project constraints

- Keep metadata and audio local by default. Do not add analytics, cloud sync, network uploads, or an `INTERNET` permission.
- Keep recording visible and user controlled. Do not add hidden capture, Accessibility-based capture, root, or Shizuku.
- Do not claim that microphone capture is digital two-way call audio or that a device/API combination is certified without reproducible test evidence.
- Keep permission requests optional and tied to the feature that needs them. Do not use call-log or contacts data for telemetry.
- Update English strings and relevant Uzbek/Uzbek Cyrillic resources when changing user-facing behavior. Missing translations must safely fall back to the base resources.
- Add tests for pure domain logic and API boundary policies. Do not check real audio files, phone numbers, contact names, or device identifiers into source control.

## Public issue hygiene

Public issues and pull requests must contain only redacted information. Never upload recordings, phone numbers, contact names, IMEI/serial numbers, private logs, keystores, or secrets.
