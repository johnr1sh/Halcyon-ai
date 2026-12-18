# Release checklist

- [ ] Build and run on a physical Android 8.0+ device.
- [ ] Test MediaProjection start, app switching, rotation, system stop, notification stop and app stop.
- [ ] Test Android 14+ single-app sharing and Android 15/16 foreground-service behavior.
- [ ] Test microphone grant, denial, revocation and missing speech-recognition provider.
- [ ] Test provider timeout, network loss, malformed tool calls, cancellation and API errors.
- [ ] Verify that API keys never appear in logs, analytics, crash reports or saved state.
- [ ] Review exported components, manifest permissions, app backup behavior and Play Data safety disclosures.
- [ ] Run dependency, static-analysis and release-signing checks.
- [ ] Add provider streaming and richer Android-native integrations only after the safety review.
- [ ] Verify policy compliance and privacy notices for the intended distribution channel.
