# OvozDaftar

![OvozDaftar](docs/branding/readme-banner.svg)

**A local-first Android call archive for recordings, notes, and search.** OvozDaftar keeps its database and audio in app-private storage, has no Internet permission, and only shares a recording after you choose a receiving app.

> **Recording is device-dependent and is never guaranteed.** Android protects call downlink audio from ordinary apps. On Android 10 and newer, OvozDaftar does not try the protected `VOICE_CALL` source. Its optional microphone fallback records acoustic input only; the remote voice may be absent unless the phone speaker is enabled, and even then results depend on the phone and call route. On Android 9 and older, a legacy `VOICE_CALL` candidate is attempted, but vendor permission and behavior are unverified. See [device support and recording limits](docs/DEVICE_SUPPORT.md).

## What it does

- Keeps recording metadata, notes, tags, and audio on the device.
- Searches names, notes, tags, and phone digits, including Uzbek Latin/Cyrillic variants.
- Plays recordings, changes playback speed, marks favorites, and shares a file through Android's Sharesheet.
- Offers a visible, user-started foreground service for cellular call-state monitoring. Microphone fallback is a separate opt-in and is off by default.
- Adapts navigation for compact and expanded layouts; includes Uzbek, Uzbek Cyrillic, Russian, and additional locale resources.
- Provides local diagnostics and a temporary microphone test whose sample is deleted when the test ends.

OvozDaftar does **not** use root, Shizuku, Accessibility-based capture, hidden recording, analytics, crash reporting, cloud sync, or app-initiated network traffic. It does not capture VoIP/app calls or promise two-way cellular audio. Obtain any consent required by local law and tell other participants.

## Requirements and build

- Minimum Android API: **24** (Android 7.0).
- Compile SDK: **API 37.1**; target SDK: **API 37**.
- JDK: **17**.
- Android SDK platform 37.1 and the build tools required by the Android Gradle Plugin.

```sh
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The regular `:app:assembleRelease` task produces an **unsigned** APK unless signing variables are configured. The tagged-release workflow signs the APK with repository secrets; see [release instructions](docs/RELEASE.md). CI also checks the Gradle wrapper, tests, lint, and APK assembly. Build/test results are device- and toolchain-dependent; a successful build does not validate call-audio capture on a handset.

## Privacy and storage

Audio and the Room database are kept in private app storage on all supported Android versions. Android backup is disabled. The app has no Internet permission in the merged manifest. If you share a file, the receiving app gets a temporary URI grant and may keep its own copy. Android device encryption still applies; OvozDaftar does not separately encrypt the database or audio. App lock protects the app UI, not copied or exported files. Uninstalling removes local recordings.

Optional call-log and contacts permissions are requested separately during onboarding and only enrich local metadata. Microphone and phone-state permissions are needed for their respective features; notifications are requested on Android 13 and newer so monitoring stays visible. Review [privacy and security details](docs/PRIVACY.md) before enabling recording.

## Development and support

- [Device support and known limitations](docs/DEVICE_SUPPORT.md)
- [Privacy and security](docs/PRIVACY.md)
- [Contributing and tests](CONTRIBUTING.md)
- [Security reporting](SECURITY.md)
- [Release and signing](docs/RELEASE.md)

Licensed under the [MIT License](LICENSE).
