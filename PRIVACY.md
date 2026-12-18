# Privacy summary

Halcyon does not include analytics, an account system or a Halcyon-operated backend in this foundation.

- **Provider settings:** base URL and model name are stored in app preferences. The API key is encrypted using an AES key stored in Android Keystore.
- **Messages:** the current conversation is kept in memory for the running app session. It is not persisted to a local database.
- **Screen:** capture starts only after the system consent flow. A frame is stored in process memory and sent to the configured model only with a user-submitted prompt while sharing is active. Stop sharing to clear the in-memory frame; stopping cannot recall content already sent to the provider.
- **Microphone:** tapping the mic invokes Android speech recognition after runtime permission. Speech recognition may use the device's selected recognition service; behavior can vary by device and system configuration.
- **Actions:** the user sees and approves each action. SMS and email open editable drafts; they are not sent by Halcyon.
- **Network:** prompts and any attached screen frame are transmitted to the endpoint configured by the user. Review that provider's retention and privacy terms.

This document describes the current code, not a guarantee about third-party provider processing or the device manufacturer's operating system.
