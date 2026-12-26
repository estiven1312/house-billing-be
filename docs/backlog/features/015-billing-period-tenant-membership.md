# Feature 15 — billing-period-tenant-membership

**As a** property admin, **I want** to add a tenant to an open billing period or remove one from it, and be asked when I add or renew a tenant during an open period, **so that** the split matches who really lives there, without anything changing automatically.

## Acceptance Criteria
- AC1: Given an open period and a tenant of the property who is not in it, when I add the tenant, then their row is created with the opening reading taken from their last closing reading (or 0) and the shared fees of every tenant are recalculated.
- AC2: Given an open period and a tenant in it, even one who already sent a reading or registered a payment, when I remove the tenant manually, then their row is soft-deleted (still readable in history, reading and payment included) and the shared fees of the remaining tenants are recalculated.
- AC3: Given the recalculation, when it runs, then GENERAL items (split by the number of tenants), PROPORTIONAL items (share of the total consumption, which changes) and the spread of the invoice difference (split by the number of tenants) change for every tenant, while PER_CONSUME and PER_TEENANT amounts of the other tenants do not.
- AC4: Given a COMPLETED period, when I add or remove a tenant, then it is rejected (409) and nothing changes.
- AC5: Given a tenant already in the period, or a tenant of another property, when I add them, then it is rejected (409 / 404) and nothing changes.
- AC6: Given I create or renew a tenant's contract while the property has open periods the tenant is not in, when the response returns, then it lists those periods (`openPeriodsWithoutTenant`) so the front can ask whether to add the tenant; nothing is added unless I confirm.
- AC7: Given a period of a property I do not administer, when I add or remove a tenant, then it is rejected (404).

## Technical notes
- `POST` / `DELETE /api/v1/billing-periods/{billingPeriodId}/tenants/{tenantId}` (ADMIN of the property, `@PreAuthorize`, ADR 0007).
- One application function "add tenant row to open period", also used by the monthly run and the partial-creation repair (ADR 0005); unique `(billMonthlyId, tenantId)` already exists.
- Recalculation through `CalculatorTeenantBillService`; soft delete as in feature 14.
- Feature 10 (tenant deactivation) reuses the removal endpoint for "from the current period"; feature 12 (contracts) returns `openPeriodsWithoutTenant`.

## Out of scope
Changing closed periods; automatic adjustments in later periods (user: "i think no").

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/billing-period.md` documents add / remove and the recalculation
