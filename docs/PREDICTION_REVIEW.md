# Prediction review log

The optional review fields in a reading are a local-only journaling aid. They let a user record a specific expectation, a future review deadline, optional confidence, and a later outcome (`occurred`, `not_occurred`, or `unclear`). The original expectation is locked after recording, and the review action is available once the chosen deadline has passed. This is local storage, not encrypted storage; the app does not sync these fields to a server. The history database is excluded from Android cloud backup and device transfer.

## What it can and cannot establish

- It helps reduce retrospective rewriting by retaining the original text and its recorded timestamp.
- It records unclear and missed outcomes rather than silently excluding them.
- It is self-reported and has no independent outcome verification, blind assessment, control condition, or base-rate comparison. It is therefore **not a scientific validation of tarot prediction** and should not be marketed as a hit-rate calculator.
- Confidence can support later calibration analysis, but an individual user's log is not enough to establish general predictive validity.

## Future research protocol

Any public claim about predictive accuracy would need a separate prospective study: define measurable outcomes and time windows before readings; retain every forecast and miss; pre-register the analysis; use independent assessors blinded to the source of forecasts; compare results with suitable base-rate and control predictions; and report uncertainty and independent replication. Keep this research protocol separate from the app's reflective/self-help experience.

## Storage and migration

The fields are serialized into the existing reading JSON stored in the local SQLite history. Existing records that predate this feature remain readable because all new fields are optional and default to “no prediction recorded.” A stable reading ID is added by a non-destructive database migration and is used instead of timestamps to distinguish entries. No account, network sync, or remote AI call is used by this feature.
