# Architecture

```text
┌──────────────────────────────────────────────────┐
│ Android app · Jetpack Compose                     │
│ Chat · voice entry · approvals · settings         │
└────────────────────────┬─────────────────────────┘
                         │
┌────────────────────────▼─────────────────────────┐
│ Agent coordinator / bounded loop                  │
│ Context assembly · Gemini API adapter · tool calls  │
└──────────────┬───────────────────────┬────────────┘
               │                       │
┌──────────────▼─────────────┐  ┌──────▼────────────────┐
│ Gemini API adapter         │  │ Device safety gate    │
│ generateContent · function calling       │  │ Validation · approval │
└────────────────────────────┘  └──────────┬────────────┘
                                           │ approved action only
                                ┌──────────▼────────────┐
                                │ Native action adapter │
                                │ Android intents only  │
                                └───────────────────────┘

User consent ──> MediaProjection FGS ──> in-memory frame store
User tap ──────> Android speech recognizer ──> transcript
```

## Module boundaries

### `agent-core`

Pure Kotlin data types, policy checks, tool contracts and bounded plan/act/observe loop. It has no Android imports. This makes risk policy and orchestration unit-testable on the JVM.

### `app`

Owns Android lifecycle, the Compose interface, encrypted provider credential, speech-recognition entry, MediaProjection, native intents and approval UI. It is the authoritative action executor.

## Agent turn lifecycle

1. Append the user's text to a short in-memory conversation window.
2. Attach the newest screen frame only when the user has explicitly started screen sharing and presses Send.
3. Request a model response with the allowed tool catalog.
4. Parse model tool arguments into typed actions.
5. Evaluate the typed action using the local SafetyGate.
6. Ask the user for approval. A decline is sent back as a tool result; the action is not attempted.
7. Execute only a validated and approved native intent.
8. Feed the actual tool result back to the model; stop after the bounded round/call budget.

## Failure behavior

- Invalid or unknown tools fail closed.
- Invalid URLs, malformed destinations and invalid event times are blocked.
- Missing provider credentials surface a setup message.
- Network/model errors are reported without claiming completion.
- Cancellation propagates through the coroutine turn and cancels the in-flight HTTP call.
- New turns are blocked until a cancelled turn has fully unwound; the in-memory transcript is capped at 80 UI messages and requests at 8,000 characters.
- The latest screen frame is held in process memory only and cleared when sharing stops.
