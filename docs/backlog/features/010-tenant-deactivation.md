# Feature 10 — tenant-deactivation

**As a** property admin, **I want** to deactivate or remove a tenant from my property, **so that** they stop sharing bills from the current open period or the next one, without changing closed periods.

## Acceptance Criteria
- AC1: Given an active tenant and an open (not closed) billing period, when I deactivate them from the current period, then they are removed from that period's split, the remaining tenants' fees are recalculated, and the tenant is inactive.
- AC2: Given an active tenant, when I deactivate them from the next period, then the current period is unchanged and they are not included in any period opened afterwards.
- AC3: Given a closed (COMPLETED) period, when I deactivate or remove a tenant, then that period's bills and amounts do not change (closed periods cannot be edited by tenants nor admins).
- AC4: Given a tenant, when I remove them from the property, then they are no longer listed as a tenant, but their bills in closed periods stay readable.
- AC5: Given an inactive tenant, when I reactivate them, then they are included from the next opened period.
- AC6: Given a tenant who already sent a reading or registered a payment in the open period, when I deactivate or remove them, then they become inactive for future periods but their row in the open period is kept unchanged (nothing is removed or recalculated automatically); only a manual removal from the period (feature 15) takes it out.
- AC7: Given a tenant of a property I do not administer, when I deactivate or remove them, then it is rejected (404).
- AC8: Given a tenant I deactivate or remove, when the change is saved, then the response lists the open billing periods the tenant belongs to, so the admin can decide on each one (nothing is changed automatically). (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- `POST /api/v1/properties/{propertyId}/tenants/{tenantId}/deactivate` body `{ "from": "CURRENT_PERIOD" | "NEXT_PERIOD", "moveOutDate": "YYYY-MM-DD" }`, `POST …/reactivate`, `DELETE …/tenants/{tenantId}` (soft delete) (ADMIN).
- Uses `Tenant.isActive` / `moveOutDate`; removing a tenant from the open period deletes their `TenantBillMonthly` rows and recomputes the others with the tenant bill calculator.
- **Constraint:** deactivating or removing a tenant only changes the ongoing billing period if it is not closed yet, and future periods; closed periods never change.

## Out of scope
Hard delete of tenant data; moving a tenant to another property.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-deactivation.md`
