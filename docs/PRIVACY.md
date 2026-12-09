# Privacy and security

OvozDaftar is designed for local-only use. The app does not contain analytics, crash-reporting, cloud-sync, or app-initiated network features. The manifest merger removes `android.permission.INTERNET`, including a transitive declaration if a dependency adds one. CI should verify that generated APKs do not request Internet access.

## Data handled on the device

| Data | Why it is used | Where it is kept |
| --- | --- | --- |
| Audio recordings | User-configured local call capture | Private `files/recordings/` directory inside the app sandbox |
| Recording time, duration, direction, strategy, and quality warning | Archive and diagnostics | Local Room database |
| Notes, tags, and favorites | User-managed recording metadata | Local Room database |
| Phone number / cached name | Optional association with a completed recording | Read from Android call history and contacts only if the corresponding runtime permission is granted; normalized values stay in Room |
| Language, theme, recording settings, consent, and app-lock setting | App configuration | AndroidX DataStore in app-private storage |
| Microphone-test sample | Verifies that a five-second microphone capture can start and finish | Temporary cache file, deleted in a `finally` block when the test completes or fails |

All database and audio files remain in app-private storage on API 24 and newer. Android automatic backup is disabled (`allowBackup=false` and extraction rules exclude app data). The app-lock feature gates the UI but **does not provide separate file/database encryption**; protection at rest depends on Android's device security. App lock cannot protect a file after it has been shared. Uninstalling removes the app's private recordings and metadata.

## Permissions

- `RECORD_AUDIO`: used only for a microphone test the user starts or the explicitly enabled microphone call fallback.
- `READ_PHONE_STATE`: detects cellular call-state changes while the visible monitoring service is active.
- `READ_CALL_LOG` and `READ_CONTACTS`: optional metadata enrichment; they are not required to browse recordings or start monitoring. Android or an app store may restrict call-log access.
- `POST_NOTIFICATIONS` on Android 13+: makes foreground-service status and stop actions visible in the notification drawer.
- Foreground-service, boot-received, and biometric permissions support visible monitoring, a post-reboot reminder (not auto-start), and app lock.

The app does not request broad storage permissions, battery-optimization exemption, accessibility access, root, or Shizuku. It cannot obtain protected call audio through ordinary runtime permissions.

## Sharing and deletion

Sharing is user initiated from a recording's player. Android receives a temporary, read-only `FileProvider` URI grant; the recipient may copy, retain, or upload the shared audio under its own behavior and privacy policy. OvozDaftar cannot revoke a copy already made by another app. There is no automatic export or backup feature.

Manual deletion removes the Room row only after the file deletion succeeds. Optional retention cleanup removes non-favorite finalized recordings after the selected age; unfinished captures older than 24 hours are cleaned up. Favorites are excluded from retention cleanup. WorkManager may run cleanup later than the selected age if Android defers background work.

## Call-audio warning

Android restricts call downlink audio. On Android 10+, OvozDaftar only offers opt-in microphone capture, which records acoustics and can miss the remote party. Older `VOICE_CALL` support is best-effort and unverified. Do not use the app covertly; get any consent required by local law.

## Security reporting

Please report vulnerabilities privately using the repository's [security advisory form](https://github.com/ahmadjon09/CallRecord/security/advisories/new). Do not include recordings, phone numbers, contact details, keystores, tokens, or unredacted device logs in a public issue.
