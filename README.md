# HALCYON

**An Android-native AI agent for the phone in your hand.**

Halcyon is not a desktop remote-control port. It is a phone-first assistant built around Android's native interaction, screen-sharing, app-intent, permission and lifecycle models.

> Understand the phone as a live environment. Keep the user in control of every consequential action.

## Current implementation (0.1.0 foundation)

- Native Kotlin + Jetpack Compose Android application.
- Separate, JVM-testable `agent-core` module.
- Direct Google Gemini Developer API adapter with native function calling and multimodal screen-frame support.
- Provider endpoint, model name and API key settings. The API key is encrypted with an AES-GCM key held by Android Keystore.
- Voice input through Android's speech-recognition service, only after the user taps the microphone and grants `RECORD_AUDIO`.
- A user-pinnable Quick Settings tile for one-tap access to Halcyon.
- User-initiated MediaProjection screen sharing with a foreground service and persistent system notification. The latest JPEG frame remains in memory and is attached only to a message the user submits.
- Bounded agent loop (four model rounds, five tool calls per round, 90-second turn timeout).
- Device-side safety gate that validates action arguments and requires explicit approval for every action.
- Native tools: open an installed app, open an HTTP(S) link, prepare an SMS draft, prepare an email draft, open a calendar-event draft, and share text.
- Messages are drafts only. Halcyon does not send SMS or email, silently save calendar events, or execute arbitrary taps.
- Unit tests for URL validation, user approval requirements and invalid calendar ranges.

## Android interaction model

Halcyon uses native Android APIs and intents. It intentionally does **not** register a general-purpose `AccessibilityService` to let an AI independently inspect and operate arbitrary apps. This avoids building the product around a Play-policy-prohibited general-purpose autonomous accessibility automation pattern. See `docs/ANDROID_PLATFORM.md`.

Screen awareness is opt-in per session via Android's MediaProjection consent flow. Android 14+ lets the user select an individual app window or the full display in the system chooser. The user can stop sharing from Halcyon's UI or Android's persistent system controls.

## Build

Requirements:

- Android Studio with Android SDK Platform 36 and Build Tools installed.
- JDK 21. The project uses AGP 9 built-in Kotlin support and the Kotlin Compose compiler plugin.
- Internet access on first Gradle sync to download the Gradle distribution and Maven dependencies.

```bash
./gradlew test
./gradlew :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Open the project directory in Android Studio, allow Gradle sync, then run the `app` configuration on an Android 8.0+ device or emulator. For screen sharing, use a device/emulator that supports MediaProjection. Speech recognition availability depends on the device's configured speech service.

## First run

1. Open [Google AI Studio API keys](https://aistudio.google.com/apikey) and create a Gemini API key.
2. Open Halcyon and go to **Settings**.
3. Paste your Google AI Studio API key and keep or change the Gemini model ID. The default is `gemini-4-hydrogen`.
4. Save the connection. The API key is encrypted at rest with Android Keystore.
5. Return to Halcyon and send a prompt or tap the microphone.
6. To ask about an app or page, tap **Share screen** and accept Android's system consent dialog. Choose an app window where available.
7. Halcyon sends the latest captured frame to Gemini only when you submit a prompt while screen sharing is active.
8. Review each proposed native action in the approval dialog. Declined actions are not retried by another tool path.

## Google Gemini API

Halcyon calls the Gemini Developer API directly using `generateContent`, Gemini-native `functionDeclarations` / `functionCall` / `functionResponse`, and `inlineData` for an explicitly shared screen frame. Requests authenticate with the `x-goog-api-key` header. Gemini function-call thought signatures are retained and returned unchanged across tool rounds. No API key is bundled in the repository.

The default model is `gemini-4-hydrogen`, selected for fast, cost-efficient agentic workflows. Change the model ID in Settings to another model available to your AI Studio project. Model access, quotas and pricing depend on Google's current account and project terms. See [docs/GEMINI_API.md](docs/GEMINI_API.md).

## Project map

```text
agent-core/       Platform-independent models, safety policy and bounded agent loop
app/              Android UI, provider client, native intents and MediaProjection service
docs/             Product decisions, platform constraints, security and privacy notes
```

## Status and limitations

This is the first runnable project foundation, not a finished consumer release. The execution pipeline supports a focused set of user-approved Android intents. It does not offer unrestricted cross-app control, background hotword detection, continuous audio streaming, persistent long-term memory, autonomous payment or account actions, or on-device model inference yet. See `ROADMAP.md`.

## Project notes

- Product and capability boundaries: `PRODUCT.md`
- Agent and Android module design: `ARCHITECTURE.md`
- Security model and release hardening: `SECURITY.md`
- Data handling: `PRIVACY.md`
- Android platform constraints: `docs/ANDROID_PLATFORM.md`
- Development stages: `ROADMAP.md`
- Verification checklist: `RELEASE_CHECKLIST.md`
- Version notes: `CHANGELOG.md`
- Publishing to a new GitHub remote: `PUSH_TO_GITHUB.md`

## License

MIT. See `LICENSE`.
