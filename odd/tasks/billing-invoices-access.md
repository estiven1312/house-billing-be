# Feature: billing-invoices-access

Objective: deliver the backlog areas the user asked for: soft delete (14), files and invoices (17, 8, 9), access (5, 20, 6) and billing (4, 13, 15, 23, plus 16 which the split needs). One branch per backlog feature, stacked on `feature/tenant-history-download`. Delivery: `ask-on-risk`; nothing is pushed without the user's word. Test runner: `./gradlew test`. Forecast: far above 400 authored lines, so one pull request per backlog feature.

## Specs

- **S1 — File storage.** User: "r2 from cloudflare. but it could change so clean architecture should fit in this." Files go to Cloudflare R2 behind `FileStoragePort`; changing the provider changes only an adapter and configuration. Acceptance: `docs/backlog/features/017-file-storage.md` AC1-AC6.
- **S2 — Invoices.** User: "start billing and invoices and access and soft delete :)". Acceptance: `008-bill-invoice-upload.md` AC1-AC6, `009-bill-invoice-ai-extraction.md` AC1-AC6.
- **S3 — Access.** Same request. Acceptance: `005-platform-admin-permissions.md` AC1-AC5, `020-feature-flags.md` AC1-AC6, `006-user-password-regeneration.md` AC1-AC10.
- **S4 — Soft delete.** Same request. Acceptance: `014-soft-delete-history.md` AC1-AC6.
- **S5 — Billing.** Same request. Acceptance: `004-billing-run-partitions.md`, `013-currency-support.md`, `015-billing-period-tenant-membership.md`, `023-billing-period-admin-api.md`. Feature 23 AC4 needs verified readings, so `016-meter-reading-evidence.md` comes before it (assumption: the user wants the dependency included).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S4 | inline | ✅ #14 soft delete of bill templates; hard-delete ports removed | 55be7b7 |
| T2 | S1 | inline | ✅ #17 ADR 0009 (R2), S3 adapter, GridFS kept for local development, file metadata | 61d88e4 |
| T3 | S3 | inline | ⬜ #5 permissions; needs ADR 0007 decided | |
| T4 | S3 | inline | ⬜ #20 feature flags; needs ADR 0006 decided | |
| T5 | S2 | inline | ⬜ #8 invoice upload and values | |
| T6 | S2 | inline | ⬜ #9 extraction; needs the extractor chosen (ADR 0003) and real invoices | |
| T7 | S5 | inline | ⬜ #13 currency; before new amount endpoints | |
| T8 | S5 | inline | ⬜ #4 billing run partitions (ADR 0005 defaults) | |
| T9 | S5 | inline | ⬜ #15 add or remove a tenant from an open period | |
| T10 | S5 | inline | ⬜ #16 reading evidence and verification | |
| T11 | S5 | inline | ⬜ #23 admin billing periods and split | |
| T12 | S3 | inline | ⬜ #6 password regeneration; after T3 and T4 | |

Route evidence: no Writer trigger; the features share entities, mappers and the API contract, so they run one after another.

## Log

- **L1 (2026-12-26, user):** "Invoices and files: shared file storage (17), invoice upload (8), AI extraction (9) r2 from cloudflare. but it could change so clean architecture should fit in this.  start billing and invoices and access and soft delete :)" (the first part quotes the backlog table the user answered).
- **L2 (2026-12-26):** Order: 14 first because 15 and 17 rely on soft delete. Scope of 14: properties already soft-delete; bill templates get it now; `BillMonthlyPort.deleteById` has no caller and is removed. Tenants (10), contracts (12) and tenant rows (15) get their delete with the feature that adds the operation. `UserPort.deleteById` stays: it only undoes an account whose registration failed, which was never used. `LoginAttemptSecurityAdapter.java` has an uncommitted edit that is not ours: left alone.
- **L3 (2026-12-26):** T1 done. RED: `compileTestJava` failed on the missing `DeleteBillUseCase`. GREEN: `./gradlew check` 329 tests, 0 failures. `DELETE /api/v1/properties/{propertyId}/bills/{billId}`, `includeDeleted` on the list, `deleted` in the response. Choices: open periods of a deleted template stay open; the closed-property 404 is unchanged. Risk: item 3 (`BillPort` and the shared boolean parameter parsing), verified together with T2.
- **L4 (2026-12-26, user):** pasted the list of the six draft ADRs and wrote "what happen here, let me know and decide now". Decisions written into ADRs 0002 (postponed), 0003 (extractor still the user's choice), 0005, 0006, 0007 and 0008; ADR 0009 created for R2. All stay Draft until the user accepts them after the adversarial review, so T3, T4, T5, T8 and T12 wait for that (feature 8 asks for ADR 0003 accepted). T2 does not wait: the user chose R2 and asked to start. T7 needs its own ADR (`Money` or a currency field).
- **L5 (2026-12-26):** T2 done. RED: 18 compile errors on the missing storage classes. GREEN: `./gradlew check` 346 tests, 0 failures. The S3 client runs over real HTTP against an in-process server (path-style URL, unchunked signed upload, 300 KB round trip, missing object, refused request). Not run: a real R2 bucket (no credentials). Replacing a payment proof now marks the old one deleted. New dependency `software.amazon.awssdk:s3:2.61.7`. Risk: items 3 (`FileStoragePort`, payment flow) and 5 (dependency, configuration); one independent verifier for T1 and T2.
- **L6 (2026-12-26):** independent verifier over T1 and T2 against MongoDB 7 and a local S3 server: feature 14 AC1-AC6 PASS for properties and templates; feature 17 AC2-AC6 PASS; risks 3 and 5 PASS; no code blocker. Feature 17 AC1 open until ADR 0009 is accepted. Applied: `FileStorageStartupTest`, `billing-period.md` and `tenant-payment.md` corrected. Not run: a real R2 bucket. Native review of the storage commit is due (high, item 5) and needs the user's consent.
