# Device support and recording limits

OvozDaftar's minimum OS level is Android API 24. The app adapts its UI and call-state listener to OS versions, but **no make/model combination is certified for recording calls**. The app's ability to monitor cellular call state is different from its ability to capture call audio.

## Audio strategy by Android API

| Android API | Strategy behavior | What it means |
| --- | --- | --- |
| 24–28 (Android 7–9) | Try the legacy `MediaRecorder.AudioSource.VOICE_CALL` candidate. If it fails, try `MIC` only when the user explicitly enables microphone fallback. | A platform source existing does not mean an ordinary app is authorized to use it. OEM firmware, dialer, carrier, permissions, audio routing, and call type can block or change it. Treat every result as unverified. |
| 29+ (Android 10 and newer) | Do not attempt `VOICE_CALL`. `MIC` is available only after explicit opt-in. | Android restricts digital call downlink capture for ordinary third-party apps. The microphone captures acoustic input, not the protected remote audio stream. |

The microphone fallback is off by default. It may contain only the local speaker's voice, silence, or room noise. If you choose to enable it, turn on speakerphone yourself when appropriate; this still does not guarantee that the remote party is intelligible. Bluetooth, wired headsets, hearing aids, call waiting, carrier calling, noise processing, and device audio policies can change the result. AAC support and an input device are probed for diagnostics, but availability checks cannot predict the final waveform.

The service listens for **cellular telephony call state** only. It does not detect or record WhatsApp, Signal, Meet, or other VoIP/app calls. Call-state callbacks do not expose a reliable phone number. Optional call-log permission may enrich a completed recording after the call; access can be restricted by Android, the default-dialer role, the installer, or distribution policy. Contacts lookup is separately optional.

## OS behavior

- Monitoring is started from the visible app and remains indicated by an ongoing notification with stop controls.
- Microphone capture requires runtime microphone permission. On newer Android versions, microphone foreground services have additional start restrictions; keep the app in the foreground when enabling monitoring.
- OvozDaftar does not start a microphone service at boot. After reboot it pauses monitoring and may show a reminder to reopen the app.
- Android 13+ notification permission is requested so the service status and stop action are visible.
- Android and OEM battery management may stop monitoring. The Settings screen links to generic battery guidance; menu names and behavior vary by device. No bypass, root, or Shizuku path is used.
- API 31+ uses `TelephonyCallback`; older supported versions use the legacy phone-state listener.

## Layout and locale adaptation

Compact layouts use bottom navigation; expanded layouts use a navigation rail at a 600 dp width breakpoint. UI strings use Android resource qualifiers and the per-app locale APIs. Missing translations fall back to the English resource. Icon rendering has a vector fallback for API 24–25 and adaptive icons on API 26+.

## What is not claimed

- Guaranteed two-way call recording, a device compatibility list, or carrier/VoIP support.
- Bypassing Android's protected audio capture or OEM restrictions.
- A recording indicator supplied by the other participant's phone.
- Legal advice. Users are responsible for obtaining consent and following applicable recording laws.

To report a reproducible device issue, include model, Android release/API, dialer (if relevant), selected strategy, and whether microphone fallback was enabled. **Never attach a recording, phone number, contact name, IMEI, or serial number to a public issue.**
