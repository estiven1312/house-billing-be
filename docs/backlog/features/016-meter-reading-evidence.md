# Feature 16 — meter-reading-evidence

**As a** property admin or tenant, **I want** each meter reading to have its photo and to be correctable by both of us while the period is open, **so that** the split is based on readings we both can check and the admin has verified.

## Acceptance Criteria
- AC1: Given an open period, when a tenant submits their reading with or without a meter photo (JPEG, PNG), then the reading and the photo are saved, with who entered it and when.
- AC2: Given an open period, when the property admin enters or corrects a tenant's reading or uploads its photo, then it is saved, recorded as entered by the admin, and the tenant sees the new reading and photo.
- AC3: Given the admin corrected a reading that is not verified yet, when the tenant submits a new one while the period is open, then it replaces it, and the previous values stay visible in the reading's history.
- AC3b: Given an open period, when the property admin verifies a tenant's reading, then it is marked verified with who and when, recorded in the history, and the tenant sees it as verified.
- AC3c: Given a verified reading, when the tenant tries to change the reading or its photo, then it is rejected with 409 and nothing changes (user: "when is verified, the teenant can't edit by the admin of building can still do it").
- AC3d: Given a verified reading and an open period, when the property admin changes it, then the change is saved, recorded in the history, and the reading stays verified.
- AC3e: Given an open period, when the tenant lists their readings, then they get one entry per metered bill (every PER_CONSUME or PROPORTIONAL bill, e.g. electricity and water), each with previous reading, current reading, photo and status (missing / sent, not verified / verified).
- AC4: Given a period where some tenants have no reading or a reading not verified by the admin, when the split is requested, then it is rejected naming those tenants (missing / not verified), and nothing is calculated (user, 2026-12-26: readings "must be verified").
- AC5: Given every tenant has a reading and the invoice data is in, when the split runs, then every amount is calculated from those readings and the period becomes COMPLETED.
- AC6: Given a COMPLETED period, when the tenant or the admin changes a reading or photo, then it is rejected (409).
- AC7: Given a reading of another tenant or of a property I do not administer, when I read or change it, then it is rejected (404).
- AC8: Given a reading with a meter photo, when the tenant who owns the reading or the admin of its property downloads the photo, then the file is returned; anyone else is rejected (404). (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- Verification is per reading, i.e. per `TenantBillMonthly` (one tenant, one bill, one period): add `readingVerifiedBy`, `readingVerifiedAt`. Decided 2026-12-26: an admin change keeps the reading verified; a tenant edit after verification → 409. The split requires every reading verified (AC4).
- `GET /api/v1/me/readings` (TENANT, open period, one item per metered bill); `POST /api/v1/billing-periods/{id}/tenants/{tenantId}/reading/verification` (ADMIN of the property).
- Extends feature 1: `TenantBillMonthly` gets `readingPhotoFileId`, `readingEnteredBy`, `readingEnteredAt`; reading changes kept as history (soft-delete rule, feature 14).
- `PUT /api/v1/billing-periods/{id}/tenants/{tenantId}/reading` (ADMIN of the property) and `PUT /api/v1/me/bills/{id}/reading` (TENANT), multipart `reading` + optional `photo`; photo through the shared file storage port (ADR 0003).
- Calculation stays in `CalculatorTeenantBillService` (already requires all tenant rows FULFILLED); the error lists missing tenants.

## Out of scope
Reading the number from the photo with AI (possible later behind the AI_EXTRACTION flag).

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-reading.md` covers admin corrections and photos
