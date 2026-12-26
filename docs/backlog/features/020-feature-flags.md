# Feature 20 — feature-flags

**As a** platform admin, **I want** to turn features on or off per property, **so that** costly or optional features (AI, OCR, sending) are enabled only where they are wanted.

## Acceptance Criteria
- AC1: Given a property, when I turn a flag on or off (`METER_OCR`, `PAYMENT_OCR`, `AI_EXTRACTION`, `DOWNLOADS`, `EMAIL_SENDING`, `WHATSAPP_SENDING`), then the change is saved with who changed it and when.
- AC2: Given a signed-in tenant or property admin, when they call `GET /api/v1/me/capabilities`, then they get the flags active for their property (or properties).
- AC3: Given a flag is off, when an endpoint of that feature is called, then it is rejected (404) and the feature is not run.
- AC4: Given a flag with no value for a property, when it is read, then its global default applies (all off by default).
- AC5: Given a user who is not a platform admin, when they change a flag, then it is rejected (403).
- AC6: Given a platform admin, when they read a property's flags, then they see whether `EMAIL_SENDING` and `WHATSAPP_SENDING` are on, so the frontend can offer sending a new password (feature 6) instead of only copying it. (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- ADR 0006 proposal F2: `FeatureFlagPort` in the application layer, MongoDB collection `feature_flags` (flag, propertyId or global, enabled, updatedBy, updatedAt), short in-memory cache.
- Used by features 3 (PAYMENT_OCR), 6 (EMAIL/WHATSAPP sending), 9 (AI_EXTRACTION), 2 (DOWNLOADS), 19 (METER_OCR).
- Platform admin role from feature 5.

## Out of scope
Per-user flags; percentage rollouts; a flag admin UI beyond the endpoints.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0006 accepted; `docs/flows/feature-flags.md`
