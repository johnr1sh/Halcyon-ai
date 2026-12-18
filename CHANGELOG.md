# Changelog

## Unreleased — Google Gemini API

- Replaced the OpenAI-compatible adapter with the direct Google Gemini Developer API.
- Added Gemini-native function declarations, function-call/response mapping and inline screen-image parts.
- Preserved Gemini 3/4 function-call thought signatures unchanged through agent tool rounds.
- Made Google AI Studio API key setup the primary Settings flow and selected `gemini-4-hydrogen` as the default model.
- Updated provider privacy, security, architecture and first-run documentation.

## 0.1.0 — Android foundation

- Introduced the phone-native Kotlin and Jetpack Compose application.
- Added a platform-independent Kotlin agent core with a bounded tool loop.
- Added an on-device safety gate and explicit approval before every supported action.
- Added Gemini-native tool calling with cancellable network requests.
- Added Android Keystore-backed API-key encryption and credential removal.
- Added user-initiated voice transcription and opt-in MediaProjection screen context with runtime notification permission handling.
- Added a user-pinnable Quick Settings launch tile.
- Added native app, link, SMS draft, email draft, calendar draft and share-sheet actions.
- Added HTTPS provider endpoint validation, cancellable network requests, bounded in-memory conversation retention, JVM policy/orchestration tests, Android CI and project documentation.
