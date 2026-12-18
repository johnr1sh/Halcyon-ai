# Roadmap

## v0.1 — Android agent foundation

- [x] Kotlin/Compose phone-first client
- [x] Separate JVM agent core and device-side safety gate
- [x] OpenAI-compatible tool-calling adapter
- [x] Encrypted provider key storage
- [x] Opt-in MediaProjection capture
- [x] Tap-to-speak speech recognition
- [x] User-pinnable Quick Settings launch tile
- [x] Explicit approval for native actions
- [x] Tests for the core safety rules

## v0.2 — Reliable context

- [ ] Add crop/resize controls and app-only capture affordance where supported
- [ ] Add OCR and structured screen descriptions on-device
- [ ] Add image redaction controls and sensitive-content warning
- [ ] Add provider adapters and configurable model capability profiles
- [ ] Add incremental text streaming, cancellation UI and structured task timeline
- [ ] Add observable, verifiable app-launch and intent result reporting

## v0.3 — Android assistant experience

- [ ] Evaluate user-selectable VoiceInteractionService / VoiceInteractionSession integration
- [ ] Add Quick Settings tile and an optional foreground companion affordance
- [ ] Add local task templates with explicit review/edit controls
- [ ] Add on-device speech-to-text option and text-to-speech playback
- [ ] Add durable local history only behind explicit opt-in and retention controls

## v0.4 — Expanded integrations

- [ ] Add App Functions / supported app-specific integrations where available
- [ ] Add contacts/calendar integration with the least-privilege permission model
- [ ] Add deterministic user-authored routines with previews and per-run approval
- [ ] Add model/tool evaluation harness and replayable test fixtures

## Release readiness

- [ ] Device matrix tests: Pixel, Samsung, Xiaomi and AOSP emulator variants
- [ ] Android 14/15/16 screen-capture lifecycle tests
- [ ] Battery, memory and network profiling
- [ ] Accessibility, TalkBack and large-font pass
- [ ] Privacy policy and Play data-safety declaration based on actual provider behavior
- [ ] Signed release build and reproducible CI
