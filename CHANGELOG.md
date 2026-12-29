# Changelog

## 1.0.0-experimental

Initial prerelease for one [Redmi 13 editor profile](docs/compatibility.md).

- Extended the matched custom still foreground wait from 6,000 to 30,000 ms. Early completion still returns immediately.
- Added request correlation, owner and process isolation, editor integrity checks and minimal timing diagnostics.
- Preserved the editor's executor, request IDs, cancellation, result validation and clock placement rules.
- Verified three initial deliveries and two follow-up deliveries after reopening. One follow-up still obscured the clock. [Trial results](docs/testing.md)

Live cancellation, saving, reboot persistence and long-term use remain unverified. See the [proposed roadmap](docs/roadmap.md).
