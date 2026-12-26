# Feature: tenant-self-service

Objective: tenants serve themselves: enter the current month's own reading, download their own history, and mark a month as paid with a proof file. Backlog features 1–3 (`docs/backlog/features-planned.md`). Branch: `feature/tenant-self-service` (to create; needs TENANT auth from `feature/login-auth`). Delivery: `ask-on-risk`. Test runner: `./gradlew test` (JUnit 5, Mockito, StepVerifier). Forecast: ~1500 authored changed lines.

## Specs

- **S1 — Reading for open periods only.** User: "users only can complete the data of their current consumption". Rewritten 2026-12-26 (L8): a tenant enters or corrects their own reading for any billing period that is not COMPLETED, even after the calendar month ended; COMPLETED periods cannot be edited by tenants nor admins (409). The reading also updates the previous reading of the next open period of the same bill when it came from this one (BUG-002). Acceptance: `docs/backlog/features/001-tenant-current-reading.md` AC1–AC7.
- **S2 — Own history download.** User: "can download their historical data. Consumption, payments and so on". A tenant downloads their own monthly bills (assumption: CSV). Acceptance: `docs/backlog/features/002-tenant-history-download.md` AC1–AC5.
- **S3 — Mark paid with proof.** User: "they can mark a billing month payed and can upload a screenshot, photo or pdf with this". Acceptance: `docs/backlog/features/003-tenant-payment-proof.md` AC1–AC5.
- **S4 — Own data only.** Every tenant endpoint resolves the tenant from the logged-in user (`CurrentUserPort` → `Tenant.userId`); another tenant's data is never read or changed (404).
- **S5 — Use-case model.** User correction: "this nos Register monthly reading per tenant a extend" → the reading is a tenant use case of its own, not an extend of "Open monthly billing period" (`draft_entities.drawio`).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T0 | S1–S4 | inline | 🔶 prerequisites: adapters for `tenants`, `monthly_bills`, `tenant_monthly_bills` ✅ done in `feature/persistence-adapters`; user→tenant lookup still to add | |
| T1 | S1, S4 | inline | ✅ backlog #1 `tenant-current-reading` + BUG-002, branch `feature/tenant-current-reading` (from `feature/tenant-payment-proof`, needs `TenantPort.findByUserId`) | |
| T1a | S1 | inline | ✅ domain: `PreviousReadingSource`, `InvalidReadingException` (400 with message), `followPreviousPeriodReading`, reading inconsistent check || 6b23a4d |
| T1b | S1 | inline | ✅ persistence + billing run: `previousReadingSource` stored (legacy → PREVIOUS_PERIOD); new periods set PREVIOUS_PERIOD or OPENING || 6b23a4d |
| T1c | S1, S4 | inline | ✅ use case: register reading (owner, period not COMPLETED → 409, propagate to next open period); shared owned-bill lookup with payments || 3b6fcdc |
| T1d | S1, S4 | inline | ✅ web: `PUT /api/v1/me/bills/{id}/reading`, errors, API tests; OpenAPI x-status || 7f5e834 |
| T1e | S1 | inline | ✅ docs: `docs/flows/tenant-reading.md`, billing-period.md (BUG-002), flows README || 7f5e834 |
| T2 | S2, S4 | inline | ⬜ backlog #2 `tenant-history-download` | |
| T3 | S3, S4 | inline | ✅ backlog #3 `tenant-payment-proof`, branch `feature/tenant-payment-proof` (from `main`) | 591caa9..e23b636 |
| T3a | S3 | inline | ✅ domain: payment state on `TenantBillMonthly` (`markAsPaid`), `PaymentProof` (JPEG/PNG/PDF by file bytes, ≤ 10 MB), domain exceptions | 591caa9 |
| T3b | S3, S4 | inline | ✅ ports + persistence: `TenantPort.findByUserId`, `FileStoragePort` + GridFS adapter, payment fields on `tenant_monthly_bills` | 74903a8 |
| T3c | S3, S4 | inline | ✅ use cases: register payment (optional proof), read proof (owning tenant or property admin) | 50b8942 |
| T3d | S3, S4 | inline | ✅ web: routes, multipart handler, security rules, error mapping, multipart limit; API tests | 90bec99, e23b636 |
| T3e | S3 | inline | ✅ docs: `docs/flows/tenant-payment.md`, flows README | 1601b85 |
| T4 | S5 | inline | ✅ use-case diagram updated (extend removed; 4 tenant use cases) | (uncommitted) |

Route evidence: no Writer trigger (dependent units: T1–T3 need T0); inline per logbook.

## Log

- **L1 (2026-12-25, user):** "this nos Register monthly reading per tenant a extend, i mean users only can complete the data of their current consumption and can download their historical data. Consumption, payments and so on. Also, they can mark a billing month payed and can upload a screenshot, photo or pdf with this"
- **L2 (2026-12-25, user):** "this use case is registered ?" → not registered (only the diagram and Engram #16).
- **L3 (2026-12-25, user):** "add this and update odd" → backlog features 1–3 planned (3, 5, 5 points; P1; Schema Yes), Definition of Done written (`docs/backlog/definition-of-done.md`), this document created.
- **L4 (2026-12-25):** Domain today: `TenantBillMonthly.registerCurrentMonthMeasure` (≥ last month, non-negative → FULFILLED) unused; `paymentBillFileId` exists; no per-tenant paid state (`PaymentStatus` only on `BillMonthly`, `TenantBillStatus` = IN_PROGRESS / FULFILLED); `Tenant.userId` links users to tenants; no persistence documents for bills or tenants. Next: branch, then T0.
- **L5 (2026-12-26, user):** "shedlock use. feat 3 updte. start after update" → asked what to start: "#3 tenant-payment-proof". Brief #3 updated first: proof optional (AC1b), later upload (AC1c, no period-status restriction since tenants pay after the split), AC2 only for bad type or size.
- **L6 (2026-12-26):** Decisions for T3: storage behind `FileStoragePort` with a GridFS adapter (no new infrastructure; backlog #17 may replace the adapter); the old proof is kept (soft-delete rule), only the link moves; payment exposed as `paid` + `paidAt` + `proofFileId` (keeps the stored `PaymentStatus` names `NOT_PAYED`/`PAYED` out of the API); ownership checked in the use case (ADR 0007 not implemented yet); `/api/v1/me/**` → role TENANT by URL rule. Route evidence: inline (one behaviour, dependent steps; no Writer trigger). Risk: item 2 (new endpoints serving files under ownership checks) → independent verifier at the end.
- **L7 (2026-12-26):** T3 done. `./gradlew check`: 130 tests, 0 failures, then 133 after the verifier's regression tests. Real MongoDB scratch check: GridFS round trip (300 KB, non-ASCII name, metadata `_contentType`) and payment fields persisted. Independent verifier (Risk item 2): no blockers; AC1, AC1b, AC2, AC3, AC5 and S3/S4 PASS; AC1c/AC4 PARTIAL on test depth, fixed by use-case tests in e23b636; the over-11 MB multipart part was probed and pinned (400). Accepted limitations: orphan file if the save fails after the store; last write wins on concurrent marks. Found (pre-existing, not this branch): the Mongo clients log `credential=null` even with credentials in the URI, and `spring.mongodb.database` overrides the URI database. Native review: not run (gentle-ai `managed_assets_outdated`, `gentle-ai sync` awaits the user's OK).
- **L8 (2026-12-26, user):** "start with the implementation, you decide which feature to start :) and update git" + OpenAPI first → contract `docs/api/openapi.yaml` (dee79c3) sent to the frontend; chosen: backlog #1 with BUG-002 (only S2 bug, unblocked). S1 rewritten after the user's decision "closed = COMPLETED" (web-app-and-access-control L19). Route: inline (one behaviour, dependent steps). Risk: item 1 (persisted format: new `previousReadingSource` field, legacy rows default) and item 3 (shared owned-bill lookup reused by payments) → independent verifier at the end.
- **L9 (2026-12-26):** T1a–T1e done: 6b23a4d (domain + persistence + billing run), 3b6fcdc (use case, OwnedTenantBillFinder shared with payments), 7f5e834 (web, OpenAPI, flow docs). `./gradlew check` 160 tests, 0 failures. Not done in this feature: split blocking on INCONSISTENT (feature 23), verification/photo (16), manual previous reading (18). Next: independent verifier (Risk items 1 and 3).
- **L10 (2026-12-26):** independent verifier: S1, S4, AC1–AC7, BUG-002, docs/OpenAPI all PASS, no blockers; 8 probes passed (scratch removed). Follow-ups applied: MANUAL-source use case test, 401 in OpenAPI for updateMeBillsReading. `./gradlew check` green. T1 done on the branch; archive feature 1 / BUG-002 after merge.
