# Reference study notes: Freefall

Reviewed the uploaded `freefall-main.zip` reference (version 0.3.0 source). The following high-level patterns informed Halcyon's design:

- The brain loop is independent from the desktop executor (`src/freefall/brain/loop.py`).
- Runtime settings bound task turns, elapsed time and output budget (`BrainConfig`).
- A dedicated safety gate evaluates command semantics and risk (`src/freefall/safety/gate.py`).
- The session layer owns turn state, cancellation, task history, consent and live-session teardown (`src/freefall/server/session.py`).
- The protocol treats dry-run/guide and client-side denial as first-class safety behavior (`protocol/README.md`).

Halcyon implements its own Kotlin types and Android-native action model. It does not copy Freefall source files. The reference archive is MIT-licensed; no Freefall code is included in this repository.
