# Feature 12 — contract-management

**As a** property admin, **I want** to manage the rental contracts of my property and its tenants (create, read, update, renew, delete), **so that** each tenant's dates and contract file are recorded and the history is never lost.

## Acceptance Criteria
- AC1: Given a tenant of my property, when I create a contract with a start date, an end date and an optional contract file, then it is stored linked to that property and tenant and returned.
- AC2: Given a start date after the end date, or a tenant who does not belong to the property, when I create or update a contract, then it is rejected with 400 and nothing changes.
- AC3: Given contracts of my property, when I list them, then I get the active ones by default, and with `includeDeleted=true` also the deleted ones marked as deleted.
- AC4: Given a contract, when I change its dates or replace its file, then the change is saved and the contract is returned updated.
- AC5: Given a contract, when I renew it with new dates, then a new contract is created whose parent is the previous one, and the previous one is kept unchanged.
- AC6: Given a contract, when I delete it, then it is soft-deleted (deletion date and who deleted it are recorded), it disappears from the default list, and it can still be read in the history.
- AC6b: Given a tenant who leaves early, when I end their contract with a last day (e.g. 31/12/2026), then the end date is changed, the contract stays in the default history as ended (not deleted), and no new billing period from the month after the last day includes the tenant.
- AC6c: Given a billing period whose month overlaps any day of a non-deleted contract, when it is created, then the tenant is included for the full month (e.g. a contract ending on 15/01 still includes the tenant in January); a soft-deleted contract never makes a tenant eligible (decision L7–L8).
- AC6d: Given an open (not COMPLETED) period that includes the tenant, when I end or delete their contract, then nobody is removed automatically: the response lists `openPeriodsWithTenant`, and removing them from that period is the manual action of feature 15 (decision L9; ending a contract never removes anyone by itself). COMPLETED periods never change.
- AC7: Given a contract of a property I do not administer, when I read, change or delete it, then it is rejected (404); a tenant can read only their own contracts.
- AC8: Given a contract with a stored file, when its tenant or the admin of its property downloads it, then the file is returned with its content type; anyone else is rejected (404). (frontend gap, user decision 2026-12-26: "Add all as described")

## Technical notes
- Reuse `domain/entity/Contract` (rename `teenantId` → `tenantId`); add `ContractPort`, `ContractDocument` (`contracts` collection), mapper and adapter as in `odd/tasks/persistence-adapters.md`; index `(propertyId, tenantId)` as a Flamingock change.
- `GET/POST /api/v1/properties/{propertyId}/contracts`, `GET/PUT/DELETE …/contracts/{contractId}`, `POST …/contracts/{contractId}/renewals`; `GET /api/v1/me/contracts` (TENANT).
- Contract file through the shared file storage port (ADR 0003, GridFS proposed).
- Ending is `POST …/contracts/{contractId}/end` with `{ "lastDay": "2026-12-31" }` (a `PUT` of dates also works); responses of create, renew, end and delete carry `openPeriodsWithoutTenant` / `openPeriodsWithTenant` for the frontend dialog. Two calls in the frontend: end/delete the contract, then (if chosen) the feature-15 remove.
- When a tenant's last contract ends (day after the last day) or is deleted, the tenant is deactivated as in feature 10 (user, 2026-12-26: "their account is deactivated only"): nothing is deleted, closed periods and history stay readable, and the open period keeps them unless removed manually (AC6d). Needs a daily job or a check at the billing run to apply end dates that pass. Open: whether "deactivated" also blocks the user's login (it would stop them downloading their history, features 2 and 11).
- Permissions: `@PreAuthorize` with `contract:manage` + property ownership (ADR 0007, feature 5); soft delete as defined in feature 14.

## Out of scope
Electronic signature; overlapping-contract rules (open question); rent payments.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/contract-management.md`
