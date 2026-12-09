# Security policy

## Reporting a vulnerability

Use GitHub's [private vulnerability reporting form](https://github.com/ahmadjon09/CallRecord/security/advisories/new) for this repository. Please do not publish a vulnerability before maintainers have had a reasonable opportunity to investigate and prepare a fix. If private reporting is unavailable, contact a maintainer through a private contact channel listed on the repository profile rather than opening a public issue.

Include the affected version/commit, Android API level, impact, and minimal reproduction steps. Do not send call recordings, phone numbers, contact names, IMEI/serial numbers, keystores, passwords, tokens, or unredacted logs.

## Scope and expectations

OvozDaftar is an early-stage, best-effort project. The app is designed to keep recordings and metadata in Android app-private storage, disable Android backup, remove Internet permission, and grant file access only for user-initiated sharing. App lock is not encryption. Android device/OEM behavior and call-audio access are outside the app's control; consult [privacy and security details](docs/PRIVACY.md) and [device limitations](docs/DEVICE_SUPPORT.md).

Security fixes should include a regression test when practical. Never add secrets, signing keys, personal call data, audio samples, or real user logs to the repository or a pull request.
