# Feature 2 — tenant-history-download

**As a** tenant of a property, **I want** to download my own history of monthly bills, **so that** I can check my consumption and payments and keep my records.

## Acceptance Criteria
- AC1: Given I have monthly bills, when I download my history, then I receive a CSV file with one row per month: billing month, bill name, last reading, current reading, consumption, final fee, payment status, paid date.
- AC2: Given I pass a month range (from, to), when I download, then only months inside the range are included.
- AC3: Given I have no monthly bills, when I download, then I receive a CSV with only the header row.
- AC4: Given other tenants' bills exist, when I download, then none of their data is included.
- AC5: Given from is after to, when I download, then it is rejected with 400.

## Technical notes
- `GET /api/v1/me/bills/history?from=YYYY-MM&to=YYYY-MM` (role TENANT), `text/csv`, `Content-Disposition: attachment; filename="history-<from>-<to>.csv"`.
- Query use case `DownloadTenantHistoryUseCase`; reads `TenantBillMonthly` + `BillMonthly` via ports; CSV writing in the web layer (a presentation concern), streamed as `Flux<DataBuffer>`.
- Ownership as in feature 1 (`CurrentUserPort` → `Tenant.userId`).

## Out of scope
PDF or Excel export; admin export of all tenants.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-history.md` with a CSV example
