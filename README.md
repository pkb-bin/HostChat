# HostChat

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84.svg)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-4285F4.svg)](https://developer.android.com/jetpack/compose)

**Native Android client for your self-hosted [Open WebUI](https://github.com/open-webui/open-webui).**

HostChat talks to the Open WebUI API directly and draws its own interface with Jetpack Compose — no WebView, no embedded browser, no middleman server. You point it at your own instance; chats, models and files stay on your server.

---

<img width="240" alt="Screenshot_20261228-131842" src="https://github.com/user-attachments/assets/ab8ffff6-0a2b-49b5-963f-a30c074ff8e7" />


<img width="240" alt="Screenshot_20261228-132346" src="https://github.com/user-attachments/assets/3faf9590-8be9-4289-83ff-13de7fcf7470" />


<img width="240" alt="Screenshot_20261228-132405" src="https://github.com/user-attachments/assets/6bcc31cd-5706-4b3b-8db6-3795032c410b" />


## Features

### Connection and sign-in

- Connect to any self-hosted Open WebUI over HTTP or HTTPS — the address is set by the user, nothing is hardcoded.
- Multiple server/account profiles with one-tap switching.
- Three sign-in methods: password (`/api/v1/auths/signin`), API key or JWT (validated through `/api/v1/auths/`), and browser-based OIDC (`/oauth/oidc/login`) with a deep-link callback or a manually pasted token.
- Certificate pinning by SHA-256 fingerprint, so self-signed HTTPS servers work without disabling TLS checks.

### Chat

- Chat list, create, delete, model selection, send, stop generation, retry.
- Streaming responses (SSE) with per-message send/generation status and readable network error handling.
- Message branching: switch variants `< 1/N >`, regenerate into a new branch, edit a user message into a new branch, continue a response, delete a message.
- Temporary chat that is not stored in the server history, with an indicator in the top bar.

### Content

- Export the active branch to Markdown (`.md`) or plain text (`.txt`) through the system save dialog.
- Public chat links (Open WebUI share): create, copy, share via the system sheet, update, revoke.
- Receives content from the Android share sheet (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`): text and links as well as files and images open in a new chat, or are queued until you sign in.
- Attachments: local files and images, files that already exist on the Open WebUI server, upload states, retries.
- Voice input through Android `SpeechRecognizer`, inserting the recognized text into the composer.
- Text-to-speech playback of assistant replies.
- Model memory (Open WebUI Memories): browse, add and delete entries.
- Admin section for admin accounts: users, models, basic connection settings.

### Personalization and reliability

- Appearance: dark theme, font scale, line spacing, typeface, accent color (monochrome / dynamic color / presets / custom HEX), reset to defaults.
- Network diagnostics, local cache of chats and models for an offline start, tokens kept in `EncryptedSharedPreferences`.
- Explicit trust confirmation for self-signed HTTPS certificates, based on the certificate fingerprint.

## Install

1. Download `HostChat-<version>.apk` from [Releases](https://github.com/pkb-bin/HostChat/releases/latest).
2. Allow installation from unknown sources when Android asks.
3. Open HostChat, enter your server URL (for example `https://chat.example.com`) and sign in.

Requires **Android 7.0 (API 24) or newer**. The APK is about 1.9 MB and is signed, so updates install over the previous version.

Optional integrity check — compare the SHA-256 shown on the release page with:

```powershell
Get-FileHash .\HostChat-v1.1.0.apk -Algorithm SHA256
```

## Build from source

You need **JDK 17** and the **Android SDK** with `compileSdk 35`. The SDK location is taken from `local.properties` or the `ANDROID_HOME` environment variable.

```powershell
# Windows
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

```bash
# Linux / macOS
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

The debug APK lands in `app/build/outputs/apk/debug/`.

For a signed release, copy `keystore.properties.example` to `keystore.properties` and fill in `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Both the properties file and the `keystore/` directory are git-ignored; without them a release build is produced unsigned and cannot be installed.

## Tech stack

Kotlin · Jetpack Compose + Material 3 · OkHttp · Coroutines · AndroidX Security Crypto (`EncryptedSharedPreferences`)

## Privacy

- No analytics, no telemetry, no third-party services — the app only contacts the server you configure.
- Credentials and tokens are stored in `EncryptedSharedPreferences` (AES-256-GCM, key held by the Android Keystore).
- Prefer HTTPS. Plain HTTP is supported and requires explicit confirmation, but the traffic is not encrypted — use it only on a network you trust.

## Contributing

Issues and pull requests are welcome. For anything larger than a bug fix, please open an issue first so we can agree on the approach.

## License

MIT — see [LICENSE](LICENSE).

HostChat is an independent project and is not affiliated with the Open WebUI team.
