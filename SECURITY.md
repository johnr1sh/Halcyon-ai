# Security model

## Trust boundaries

- Model output is untrusted data. Tool names and arguments are parsed into typed actions and validated locally.
- A model cannot grant itself permission, override the local safety gate or approve a pending action.
- User approval is required for every action in v0.1.
- The Android intent target may be another installed application. Halcyon reports only that it launched the intent, not that the target completed a further workflow.
- Screen and speech context may contain sensitive content. Both inputs are opt-in and described in the UI.

## Current controls

- API key encrypted with AES/GCM; encryption key material is stored in Android Keystore.
- Gemini requests use the fixed HTTPS origin `generativelanguage.googleapis.com`; the app sends the API key only in the `x-goog-api-key` header, disables HTTP redirects and never puts the key in the URL.
- No key in source code, BuildConfig, logs or repository. Users supply their own Google AI Studio key, encrypted at rest with Android Keystore.
- Screen capture requires Android's MediaProjection consent and a foreground service notification.
- Screen frames remain in memory, are rate-limited, downscaled and cleared at capture stop.
- Chat history is in-memory for the current process session only.
- No broad AccessibilityService, root, device-admin, overlay or package-install permission.
- No direct SMS/email sending, silent calendar writes or payment APIs.
- Bounded agent turn and tool-call budget.

## Before a public release

- Add automated dependency and secret scanning.
- Add provider host allow-list / policy and explicit data-transfer preview.
- Add a privacy review for speech-recognition provider behavior on target devices.
- Add instrumentation tests for projection stop, Activity recreation, intent resolution and denial paths.
- Add fuzz tests for tool argument parsing and URI handling.
- Perform external mobile application security testing.
