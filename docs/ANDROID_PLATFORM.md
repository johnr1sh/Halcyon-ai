# Android platform boundaries

## MediaProjection screen context

Halcyon calls `MediaProjectionManager.createScreenCaptureIntent()` only after the user taps Share screen. Android owns the consent UI. The returned token is consumed by a foreground service declared with the `mediaProjection` service type. The service shows a persistent notification, registers a projection stop callback, captures at a bounded rate, downsizes the frame, and holds the latest JPEG in process memory.

The frame is not uploaded merely because capture is active. It is attached to the configured model request only when the user submits a prompt. Stopping capture clears the in-memory frame. The user may also stop a projection using Android's system controls.

Android 14+ supports app-window sharing. The system chooser, not Halcyon, determines the selected capture scope.

## Voice input

The microphone is requested only when the user taps the mic. The current implementation uses Android `SpeechRecognizer` for a user-initiated utterance. It does not run a hidden hotword listener or continuously stream audio.

## Cross-app actions

The initial executor uses narrow native Android intents. It can launch an installed activity, open a URL, open a draft composer, open a calendar insert screen or invoke the system share sheet. It does not send communications or silently save events.

Halcyon deliberately does not include an AccessibilityService. Google Play policy says an app whose general-purpose AI autonomously plans and executes actions using AccessibilityService is prohibited unless the app is genuinely an accessibility tool whose primary purpose is assisting people with disabilities. Halcyon is not being represented as such a tool. Any future automation feature must be designed against Android APIs, Play policy and target distribution requirements before implementation.

## Android assistant role

A future native-assistant milestone can add a user-selectable `VoiceInteractionService` and `VoiceInteractionSession`. That requires a separately designed onboarding flow and platform validation; the first milestone currently opens as a normal Android app.
