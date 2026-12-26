# Feature: persistence-adapters

Objective: replace the 5 stub persistence adapters (Bill, BillMonthly, TenantBillMonthly, Tenant, Property) with real reactive MongoDB adapters, with their indexes as Flamingock changes (ADR 0004 accepted). Branch: `feature/persistence-adapters` (from `feature/login-auth`, Flamingock spike cherry-picked as 158102f). Delivery: `ask-on-risk`. Test runner: `./gradlew test` (JUnit 5, Mockito, StepVerifier); real-Mongo checks in a scratch test against a local `mongo:7` container. Forecast: ~1300 authored changed lines.

## Specs

- **S1 — Real adapters.** User (2026-12-25): "we have to implement the other mechanisms please, instead of stubs :)". Every method of `BillPort`, `BillMonthlyPort`, `TenantBillMonthlyPort`, `TenantPort` and `PropertyPort` works against MongoDB; no `NotImplementedException` remains.
- **S2 — Round trip.** Every persisted field of the entities survives save and reload unchanged (ids, nested items, enums, `YearMonth`, dates, `BigDecimal` values and scale).
- **S3 — Indexes.** Indexes are Flamingock changes (user: "Flamingock (Recommended)"): unique `(billId, billingPeriod)` on monthly bills (required by `BillMonthlyPort`), unique `(billMonthlyId, tenantId)` on tenant monthly bills, plus lookup indexes for `propertyId`, `tenantId`, `userId`, `(adminId, active)`.
- **S4 — Errors.** A duplicate monthly bill or tenant monthly bill is reported as a domain exception, not a raw `DuplicateKeyException`.
- **S5 — Property search.** The search text is matched literally (regex-escaped), case-insensitively.
- Assumption: amounts are stored as Decimal128 (`spring.data.mongodb.representation.big-decimal: decimal128`), `YearMonth` as a `"yyyy-MM"` string (sortable for range queries).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T0 | S3 | inline | ✅ Flamingock spike on the branch; ADR 0004 accepted | 158102f |
| T1 | S2 | inline | ✅ domain: `reconstitute` for Tenant, Property, TenantBillMonthly (incl. `observation`); drop Spring import from `BillItem` | a1dab47 |
| T2 | S1, S2, S5 | inline | ✅ Property adapter + mapper (`PropertyEntity` → `PropertyDocument` record); Decimal128 setting | e0c43f9 |
| T3 | S1, S2 | inline | ✅ Bill adapter + document + mapper | 5f9fa70 |
| T4 | S1, S2, S4 | inline | ✅ BillMonthly adapter + document + mapper; `BillingPeriodAlreadyExistsException` | 0b5d666 |
| T5 | S1, S2, S4 | inline | ✅ Tenant and TenantBillMonthly adapters + documents + mappers; `TenantBillAlreadyExistsException`; `NotImplementedException` removed | 0786676 |
| T6 | S3 | inline | ✅ Flamingock change `_0003__CreateBillingIndexes` | 41d85bb |
| T7 | S1–S5 | inline | ✅ real-Mongo scratch check; flow docs updated | `docs(flows): document the MongoDB adapters…` |

Route evidence: no Writer trigger (units share the config and the migration package; each is ~100–200 lines); inline per logbook.

## Log

- **L1 (2026-12-25, user):** "add this to backlog and we have to implement the other mechanisms please, instead of stubs :)"
- **L2 (2026-12-25, user answers):** effort 5 and "Yes, add it as drafted" for backlog #4 `billing-run-partitions`; indexes "Flamingock (Recommended)"; branch "New branch on login-auth (Recommended)".
- **L3 (2026-12-25):** Explorer map: all 5 adapters are full stubs; Tenant, Property and TenantBillMonthly have no rebuild factory (TenantBillMonthly's constructor also drops `observation`); no BigDecimal setting (`unspecified` in Spring Boot 4.0.6); no indexes for the billing collections; `BillPort.deleteById/searchByPropertyId`, `BillMonthlyPort.findById/deleteById/search`, `TenantBillMonthlyPort.findById`, `TenantPort.findById` have no caller yet (implemented anyway, S1). Partitioned run (backlog #4) builds on this.
- **L4 (2026-12-25, user):** "this is the project, update here git@github.com:estiven1312/house-billing-be.git" → "yes :)" to push; the remote is SHA-256 → "convert to sha-256 please :)". History converted (fast-export/fast-import, 24 commits, trees and metadata identical), pushed 4 branches; SHA-1 backup `../house_bills_be-sha1-backup.git`, map `odd/sha1-to-sha256-commit-map.txt`. Spike commit a61f376 is now 158102f.
- **L5 (2026-12-25):** Decisions: collections `monthly_bills`, `tenant_monthly_bills`, `tenants` (plural, like `users`/`bills`); documents are records with nested item records; enums by name; `BillMonthlyPort.search` queries the month range in MongoDB and filters the statuses in the adapter (null = no restriction); `TenantPort` has no `save` (no use case creates tenants yet).
- **L6 (2026-12-25) — evidence:** `./gradlew check` exit 0, 92 tests (69 before + 23 new). Scratch `@SpringBootTest` against `mongo:7` (port 27018, removed afterwards): Flamingock ran 3 changes, every index present (both uniques); `feeAmount` stored as `Decimal128 2.50`; search `a.*b` matched only the literal name, `TOWER` matched case-insensitively; duplicate period → `BillingPeriodAlreadyExistsException`, re-save of the same id → update; duplicate tenant bill → `TenantBillAlreadyExistsException`; month range inclusive; `LocalDate` round trip. Native review: not run (`gentle-ai sync` pending the user's OK, `managed_assets_outdated`). Risk: none — the migration only adds indexes to collections no code wrote before (the adapters were stubs), so no stored data changes; no new dependency (Flamingock came with T0). No independent verifier.
- **L7:** Next: push `feature/persistence-adapters` (user decision); backlog #1 needs `TenantPort.findByUserId`.
