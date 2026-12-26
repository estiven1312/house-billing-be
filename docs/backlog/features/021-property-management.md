# Feature 21 — property-management

**As a** property admin, **I want** to create and manage my properties, **so that** I can set up bills, tenants and contracts for each of them.

## Acceptance Criteria
- AC1: Given I am a property admin, when I create a property with name, address, description and optional photo, then it is saved with me as its admin and returned with its id.
- AC2: Given my properties, when I list them with an optional search text and active filter, then I get only mine, matching the name case-insensitively.
- AC3: Given a property of mine, when I edit it or deactivate it, then the change is saved; deactivated properties open no new billing periods.
- AC4: Given a property of mine, when I delete it, then it is soft-deleted (feature 14) and its history stays readable.
- AC5: Given a missing name or address, when I create or edit, then it is rejected with 400.
- AC6: Given a property I do not administer, when I read, edit or delete it, then it is rejected (404).

## Technical notes
- `GET/POST /api/v1/properties`, `GET/PUT/DELETE /api/v1/properties/{propertyId}`, `POST …/{propertyId}/deactivation`; reuse `SearchPropertyUseCase` (`docs/flows/property-search.md`) and the existing property adapter.
- Photo through the shared file storage (feature 17).

## Out of scope
Transferring a property to another admin.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/property-management.md`; `docs/flows/property-search.md` updated
