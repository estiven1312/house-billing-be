# Feature 18 — opening-reading-correction

**As a** property admin, **I want** to set a tenant's opening meter readings and correct the previous reading of an open period, **so that** consumption from before the platform existed, or a wrong previous reading, is not billed.

## Acceptance Criteria
- AC1: Given a tenant's first contract created with an opening reading for a metered bill (e.g. electricity 4,102 kWh), when that tenant's first billing period is created, then its previous reading (`lastMonthMeasure`) is the opening reading instead of 0.
- AC2: Given an open period, when I edit a tenant's previous reading, then it is saved and recorded in the reading history with who changed it and when (feature 16).
- AC3: Given a new previous reading that is negative or higher than the current reading already entered, when I save it, then it is rejected with 400 and nothing changes (confirmed by the user, 2026-12-26).
- AC4: Given a COMPLETED period, when I edit a previous reading, then it is rejected with 409; closed periods never change.
- AC5: Given I edit the previous reading of period N, when it is saved, then period N-1's current reading does not change.
- AC6: Given a tenant of a property I do not administer, when I edit their previous reading, then it is rejected (404).

## Technical notes
- New domain method on `TenantBillMonthly` to correct `lastMonthMeasure` (keeps `current >= last`).
- `PUT /api/v1/billing-periods/{id}/tenants/{tenantId}/previous-reading` (ADMIN of the property).
- Opening readings stored on `Contract` per metered bill (extends feature 12); `StartNewBillingPeriodUseCaseImpl.openingMeasure` uses them for a tenant's first period instead of ZERO.

## Out of scope
The previous-period copy bug (a new period copies the previous period's current reading at creation time, often 0); tracked as a separate bug.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/billing-period.md` describes opening readings and previous-reading corrections
