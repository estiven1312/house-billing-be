# Feature 1 — tenant-current-reading

**As a** tenant of a property, **I want** to enter my own meter reading for each billing period that is still open, **so that** my consumption and fee are calculated without the admin typing it.

## Acceptance Criteria
- AC1: Given an open billing month of my property's bill, when I submit my current reading, then it is saved as my `currentMonthMeasure`, my monthly bill becomes FULFILLED, and the response shows the reading and the consumption (current − last).
- AC2: Given a billing period that is open (not COMPLETED), when I submit a reading, then it is accepted even if the calendar month has ended (e.g. December's reading sent on January 3rd). A period counts as closed only once the split has run and it is COMPLETED (AC5).
- AC3: Given a reading lower than last month's reading or negative, when I submit it, then it is rejected with 400 and nothing changes.
- AC4: Given the monthly bill of another tenant, when I submit a reading for it, then it is rejected (404) and nothing changes.
- AC5: Given a billing month that is COMPLETED, when I submit or correct a reading, then it is rejected with 409 and nothing changes (closed periods cannot be edited by tenants nor admins).
- AC6: Given I already entered a reading this month and it is not COMPLETED, when I submit a new one, then it replaces the previous one.
- AC7: Given I submit or correct the current reading of period N-1, and period N for the same bill is open with a previous reading taken from N-1, when it is saved, then N's previous reading becomes this value; previous readings set by hand (feature 18) or from the contract are never overwritten (fixes BUG-002).

## Technical notes
- `PUT /api/v1/me/bills/{tenantBillMonthlyId}/reading` (role TENANT), body `{ "reading": 1234.5 }`; functional route + handler.
- Use case `RegisterCurrentReadingUseCase`; reuse `TenantBillMonthly.registerCurrentMonthMeasure` (≥ last month, non-negative). A reading is accepted for any period that is not COMPLETED; the period's status decides, not the calendar.
- Ownership: the logged-in user (`CurrentUserPort`) → `Tenant.userId` → `TenantBillMonthly.tenantId`.
- Persistence adapters exist (`odd/tasks/persistence-adapters.md`); the user→tenant lookup `TenantPort.findByUserId` already exists (feature 3).
- `TenantBillMonthly.previousReadingSource` (`PREVIOUS_PERIOD` / `OPENING` / `MANUAL`); the use case updates the next open period (BUG-002).

## Out of scope
Admin corrections, meter photos and verification (feature 16); opening readings and manual previous-reading corrections (feature 18); automatic meter recognition.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-reading.md`
