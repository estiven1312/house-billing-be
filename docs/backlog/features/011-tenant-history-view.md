# Feature 11 — tenant-history-view

**As a** tenant of a property, **I want** to see my past billing periods with my consumption and the readings I declared, **so that** I can compare months and check what I was charged.

## Acceptance Criteria
- AC1: Given I have closed billing periods, when I open my history, then I get one entry per period with each bill's last and current reading, consumption, final fee, payment status and paid date, newest first.
- AC2: Given a past period, when I open its detail, then I see the reading I declared, when I declared it, the meter photo if I attached one, and the invoice file of each bill.
- AC3: Given I have no past periods, when I open my history, then I get an empty list.
- AC4: Given other tenants' data, when I open my history, then none of it is included.
- AC5: Given more than 12 periods, when I open my history, then it is paginated.
- AC6: Given my history, when I read an entry, then it carries the unit of the reading (e.g. `kWh`, `m3`). (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- `GET /api/v1/me/bills/history?page=&size=` and `GET /api/v1/me/bills/history/{yearMonth}` (TENANT); JSON counterpart of feature 2's CSV, same query use case and ownership.

## Out of scope
Charts; download (feature 2).

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-history.md` updated
