# Feature 14 — soft-delete-history

**As a** property admin, **I want** deleted records to be kept and marked as deleted instead of erased, **so that** I can always see the historical data behind past bills.

## Acceptance Criteria
- AC1: Given a property, bill template, billing period, tenant or contract, when it is deleted, then it is kept with its deletion date and the user who deleted it, and nothing is erased.
- AC2: Given deleted records, when lists and searches run normally, then deleted records are not returned.
- AC3: Given deleted records, when history is requested (`includeDeleted=true` or a history view), then they are returned and marked as deleted.
- AC4: Given a closed billing period that references a deleted bill or tenant, when it is read, then it still shows that bill or tenant.
- AC5: Given a deleted bill template, when the monthly run starts, then no new period is opened for it.
- AC6: Given the code, when any port deletes, then no hard delete remains (`BillPort.deleteById`, `BillMonthlyPort.deleteById` become soft deletes).

## Technical notes
- Fields `deletedAt` (Instant) and `deletedBy` (user id) on the documents; repositories filter `deletedAt: null` by default; partial indexes or unique indexes keep working with deleted documents (decide: a soft-deleted period still blocks a new one for the same month).
- Domain: `delete(by, at)` business method per entity, rejected if already deleted.
- Shared with feature 10 (tenant removal) and feature 12 (contracts).

## Out of scope
Restoring deleted records; purging old data.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] Flow docs list which queries include deleted records
