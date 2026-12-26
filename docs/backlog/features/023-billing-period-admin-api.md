# Feature 23 — billing-period-admin-api

**As a** property admin, **I want** to see my billing periods and their detail and run the split, **so that** I can follow readings and payments and close each month.

## Acceptance Criteria
- AC1: Given a property of mine, when I list its billing periods, then I get each period with bill, month and status, newest first, with an optional status filter.
- AC2: Given a period, when I open its detail, then I get one row per tenant with previous and current reading, reading status (missing / sent / verified), fee items, final fee, paid amount and difference, and payment status (unpaid / paid, to verify / verified), plus the period's summary (paid / partially paid / unpaid tenants).
- AC3: Given my properties, when I open the dashboard summary, then I get the open periods, readings waiting for verification, payments waiting for verification and pending payments per property.
- AC3b: Given a period, when I open its reconciliation, then I get the invoice total, total due, total verified and the amount missing, with each tenant's balance (owes / credit).
- AC3c: Given a COMPLETED period with tenant balances, when I confirm carrying them over, then each balance is added as an adjustment to that tenant's bill of the same bill in the next period (debt adds, credit subtracts), recorded with who confirmed it and when; nothing is carried over without my confirmation, and the closed period itself does not change (user, 2026-12-26: "add option A").
- AC3d: Given a balance already carried over, when I confirm again, then it is not added twice.
- AC4: Given an open period where every reading is verified and every VARIABLE item has an amount, when I run the split, then fees are calculated and the period becomes COMPLETED.
- AC5: Given readings missing or not verified, or a VARIABLE item at 0, when I run the split, then it is rejected naming what is pending (features 16 AC4 and 7 AC3b), and nothing is calculated.
- AC6: Given a property I do not administer, when I list, read or split its periods, then it is rejected (404).
- AC7: Given the dashboard summary of a period, when it is read, then it carries the amounts (estimated, final, paid, verified, owed) with their currency (feature 13), not only counts. (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- `GET /api/v1/properties/{propertyId}/billing-periods`, `GET /api/v1/billing-periods/{id}`, `POST /api/v1/billing-periods/{id}/split`, `GET /api/v1/me/dashboard` (ADMIN).
- Carried balances need their own field on `TenantBillMonthly` (e.g. `carriedOverBalance` + source period id): `deficitsOrSurpluses` is overwritten at the split by the invoice-difference spread, so it cannot hold them. The next period's final fee includes the carried balance.
- `GET /api/v1/billing-periods/{id}/reconciliation`, `POST /api/v1/billing-periods/{id}/balance-carry-over`.
- Reuse `CalculatorTeenantBillService` for the split; adapters for periods and tenant bills exist.

## Out of scope
Exporting periods; charts.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/billing-period.md` covers the admin endpoints and the split
