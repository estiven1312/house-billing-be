# Feature 7 — bill-template-api

**As a** property admin, **I want** to create and edit a bill template with items of different charge types, **so that** each monthly invoice is split among tenants the way the property agreed.

## Acceptance Criteria
- AC1: Given a property I administer, when I create a template with name, type, description and items (label, charge type GENERAL / PER_CONSUME / PROPORTIONAL / PER_TENANT, fee mode FIXED / VARIABLE, fee amount), then it is saved and returned with ids for the template and each item.
- AC2: Given an item with fee mode FIXED and a fee amount of 0, no fee amount, or a negative one, when I save, then it is rejected with 400 and nothing is saved (a FIXED fee must be greater than 0).
- AC3: Given an item with fee mode VARIABLE, when I save it with a fee amount of 0 (or without one, stored as 0), then it is accepted; 0 means "pending": the amount must be uploaded or completed from each month's invoice (features 8 and 9). A negative amount is rejected with 400.
- AC3b: Given a billing period with a VARIABLE item still at 0, when the split is requested, then it is rejected naming the items still pending, and nothing is calculated.
- AC4: Given a template with no items, when I save, then it is rejected with 400.
- AC5: Given an existing template, when I edit its items, then the change applies to billing periods opened afterwards; already opened periods keep their items.
- AC6: Given a property I do not administer, when I create, read or edit its templates, then it is rejected (404).
- AC7: Given a property, when I list its templates, then I get each template with its items.

## Technical notes
- `POST /api/v1/properties/{propertyId}/bills`, `GET` same path, `GET|PUT /api/v1/properties/{propertyId}/bills/{billId}` (ADMIN).
- Change `BillItem.setFeeAmount`: FIXED requires > 0, VARIABLE accepts ≥ 0 (0 = pending); the split check lives with `CalculatorTeenantBillService`. Reuse `CreateBillUseCase` and the other `Bill` / `BillItem` validations; add `UpdateBillUseCase`, `ListBillsUseCase`; Mongo adapter for `Bill` (persistence-adapters).
- Rename `ChargeType.PER_TEENANT` → `PER_TENANT` in the API contract (enum value in JSON).

## Out of scope
Deleting templates; template versioning beyond AC5.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/bill-template.md`
