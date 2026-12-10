# Release and signing

The `Signed Android release` workflow runs for tags matching `v*`. It builds and tests the app, signs the release APK, computes a SHA-256 checksum, and attaches both to the GitHub Release. It does not upload to Google Play.

## CI test APKs

Android CI uploads a debug APK and an installable release-variant APK named `OvozDaftar.apk` inside the `ovozdaftar-release-apk` artifact. CI generates a temporary signing key on the runner, so these artifacts need no signing secrets. The temporary key is different on every run: the APK is suitable for one-off testing, but a later CI APK cannot update it in place; uninstall the old one first. These artifacts are not stable production releases and are retained for 14 days.

For repeatable installs and in-place updates, use the signed release workflow with a long-lived signing key as described below.

## Create and store the signing key

Create a long-lived upload/release keystore on a trusted machine. Keep an encrypted offline backup. The private key is not recoverable if lost; never commit it, upload it to an issue, or paste it into chat.

Add these repository Actions secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64` — single-line Base64 encoding of the JKS/keystore file.
- `ANDROID_KEYSTORE_PASSWORD` — store password.
- `ANDROID_KEY_ALIAS` — key alias.
- `ANDROID_KEY_PASSWORD` — key password.

For example, create the Base64 value locally with `base64 -w 0 release-key.jks` on GNU/Linux or `base64 < release-key.jks | tr -d '\n'` on macOS. Enter the result directly in the GitHub secret field; do not put it in a tracked file or a shell command saved in history. Restrict repository administration and secret access. Rotate/revoke keys according to the distribution channel's policy if they are exposed.

The workflow decodes the key into the runner's temporary directory (outside the checkout), sets Gradle signing properties through environment variables, and removes the runner after the job. Passwords and key bytes are not written to the repository.

## Tag and verify

1. Ensure CI passes on the commit to release.
2. Create and push an annotated semantic-version tag, for example `v0.1.0`.
3. Verify the workflow completed successfully and download the APK and `SHA256SUMS.txt` from the generated GitHub Release.
4. Verify locally with `sha256sum -c SHA256SUMS.txt` before distributing the APK.

The tag's version text becomes `versionName`; the GitHub Actions run number becomes monotonically increasing `versionCode`. A suffix such as `-rc.1` marks the release as a prerelease. The workflow publishes GitHub Release artifacts; it does not upload to Google Play. Review Google Play's restricted-permission policy separately before using a store that restricts call-log access.

For a local signed build, set `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in your private environment, then run `./gradlew :app:assembleRelease`. Do not place local signing values in `gradle.properties` or version control.
