# Planned Features

## Feature List

| # | Change name | Priority | Schema Change | Effort | Area | SDD Artifacts | Implementation | Summary | Brief |
| - | ------------ | -------- | -------------- | ------ | ---- | -------------- | ---------------- | ------- | ----- |
| 1 | `tenant-current-reading` | P1 | Yes | 3 | Backend | ⬜ Pending | 🔶 In Progress | A tenant enters their own meter reading for the current billing month only, so their consumption and fee can be calculated without the admin typing it. | [brief](features/001-tenant-current-reading.md) |
| 2 | `tenant-history-download` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | A tenant downloads their own history of monthly bills (readings, consumption, fees, payment status) as a file, to check and keep their records. | [brief](features/002-tenant-history-download.md) |
| 3 | `tenant-payment-proof` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | A tenant marks a billing month as paid and uploads a screenshot, photo or PDF as proof, so the admin knows they paid and can check the proof. | [brief](features/003-tenant-payment-proof.md) |
| 4 | `billing-run-partitions` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | The monthly billing run is split into partitions, each locked per month so only one instance processes it, repaired and retried when it fails, so every bill gets its period and tenant rows exactly once. | [brief](features/004-billing-run-partitions.md) |
| 5 | `platform-admin-permissions` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | A platform admin can read every account, property and bill but change nothing, enforced with method-level permissions per role (ADR 0007). | [brief](features/005-platform-admin-permissions.md) |
| 6 | `user-password-regeneration` | P1 | No | 5 | Backend | ⬜ Pending | ⬜ Pending | A platform admin generates a new password for a locked-out user and shares it by copy, email or a WhatsApp link, without editing the account. | [brief](features/006-user-password-regeneration.md) |
| 7 | `bill-template-api` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | A property admin creates, lists and edits bill templates whose items each have a charge type and a fixed or variable fee, so invoices split as agreed. | [brief](features/007-bill-template-api.md) |
| 8 | `bill-invoice-upload` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | A property admin uploads the monthly invoice as a PDF or photo and enters or corrects total, consumption and unit prices before the split. | [brief](features/008-bill-invoice-upload.md) |
| 9 | `bill-invoice-ai-extraction` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | An uploaded invoice is read automatically and its total, consumption and unit prices are filled in with a confidence level, for the admin to check and edit. | [brief](features/009-bill-invoice-ai-extraction.md) |
| 10 | `tenant-deactivation` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | A property admin deactivates or removes a tenant from the open period (if not closed) or the next one; closed periods never change. | [brief](features/010-tenant-deactivation.md) |
| 11 | `tenant-history-view` | P1 | No | 2 | Backend | ⬜ Pending | ⬜ Pending | A tenant sees past billing periods with their consumption and the readings they declared, to compare months and check their charges. | [brief](features/011-tenant-history-view.md) |
| 12 | `contract-management` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | A property admin creates, lists, edits, renews and deletes the rental contracts between a property and its tenants, with the contract file, and deleted contracts stay visible as history. | [brief](features/012-contract-management.md) |
| 13 | `currency-support` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | Every amount carries its currency (ISO 4217, set per property), so the dashboard shows and totals money in the right currency and never adds soles to dollars. | [brief](features/013-currency-support.md) |
| 14 | `soft-delete-history` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | Every delete becomes a soft delete that records when and by whom, so deleted properties, bills, periods, tenants and contracts disappear from normal lists but stay readable as history. | [brief](features/014-soft-delete-history.md) |
| 15 | `billing-period-tenant-membership` | P1 | No | 3 | Backend | ⬜ Pending | ⬜ Pending | A property admin adds or removes a tenant from an open billing period, from the period screen or from the popup shown after adding or renewing a tenant, and the shared fees are recalculated. | [brief](features/015-billing-period-tenant-membership.md) |
| 16 | `meter-reading-evidence` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | Readings carry an optional meter photo; both the tenant and the property admin can enter, correct and see the reading and photo while the period is open, and the split is calculated only once every tenant has a reading. | [brief](features/016-meter-reading-evidence.md) |
| 17 | `file-storage` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | Decide between MongoDB GridFS and a bucket (S3-compatible or Google Cloud Storage), then build one shared file storage port that payment proofs, invoices, contracts and meter photos all use. | [brief](features/017-file-storage.md) |
| 18 | `opening-reading-correction` | P1 | Yes | 3 | Backend | ⬜ Pending | ⬜ Pending | Let the property admin set opening meter readings on a first contract and correct the previous reading of an open period, so earlier consumption is not billed. | [brief](features/018-opening-reading-correction.md) |
| 19 | `meter-reading-recognition` | P2 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | Read the meter value from the uploaded photo behind the METER_OCR feature flag, pre-filling an editable reading; verification and closed-period rules still apply. | [brief](features/019-meter-reading-recognition.md) |
| 20 | `feature-flags` | P1 | Yes | 5 | Backend | ⬜ Pending | ⬜ Pending | Let the platform admin turn features on or off per property (OCR, AI extraction, downloads, email, WhatsApp) and expose the active ones to the frontend through GET /me/capabilities. | [brief](features/020-feature-flags.md) |
| 21 | `property-management` | P1 | No | 3 | Backend | ⬜ Pending | ⬜ Pending | Let the property admin create, list and search, edit and deactivate their own properties, with soft delete. | [brief](features/021-property-management.md) |
| 22 | `tenant-registration` | P1 | No | 3 | Backend | ⬜ Pending | ⬜ Pending | Let the property admin register tenants on a property (an existing user or a new tenant user), then list and edit them. | [brief](features/022-tenant-registration.md) |
| 23 | `billing-period-admin-api` | P1 | No | 5 | Backend | ⬜ Pending | ⬜ Pending | Give the property admin the billing period screens: list of periods, period detail with readings, verification, fees and payments, a dashboard summary, and running the split. | [brief](features/023-billing-period-admin-api.md) |

## Column legend

- **Priority**: `P0` (production-safety/security/data-loss gap) · `P1` (high-impact) · `P2` (scalability) · `P3` (operational convenience)
- **Schema Change**: `Yes` if the feature adds or alters a database migration, a schema definition or an access policy; `No` otherwise
- **Effort**: story points on the Fibonacci scale `1` / `2` / `3` / `5` / `8` / `13`; `8` or more is too large for one story: a candidate for splitting into several features
- **Area**: `Backend` · `Frontend` · `Full-stack` (touches both) · `Infra` (deployment/provisioning-only, no application code)
- **SDD Artifacts**: (only meaningful in projects that use OpenSpec; otherwise it stays `⬜ Pending`) `⬜ Pending` until `openspec-propose` has generated proposal/specs/tasks for the change; `✅ Created` once it has
- **Implementation**: `⬜ Pending` until work starts; `🔶 In Progress` once `feature-development` has selected the feature and set up its branch, until shipped; `✅ Implemented` once `features-archive` has moved the row to `features-implemented.md`
- **Summary**: a short hand-written one- or two-sentence summary of the brief (at most 250 characters, no pipes) for humans and for `features-next`'s display only — never spec input
- **Brief**: link to the feature's full brief, `features/NNN-<change-name>.md` (`NNN` = zero-padded feature number), a user story with acceptance criteria — the verbatim text `feature-development` hands to `openspec-propose`; the file never moves, and planned vs. implemented is decided only by which table holds the row

## Dependencies

### Hard implementation dependencies

**Feature 9 → Feature 8** (still pending)

`bill-invoice-ai-extraction` fills the values that `bill-invoice-upload` stores, on the file it uploads.

### Recommended implementation order

Priority tier first (P1 before P2 before P3), then hard dependencies, then feature number. Not a schedule — a reasoning aid for `features-next` and for whoever is picking up the next feature by hand. Re-derive this whenever priorities, dependencies, or the feature set change; don't let it silently drift. A plain bullet list — list position (not a printed number) is what encodes order, so inserting an entry never touches any other line.

- `tenant-current-reading` (#1) — P1; first, it builds the tenant and monthly-bill adapters the other two read.
- `tenant-history-download` (#2) — P1; reads the data feature 1 makes available.
- `tenant-payment-proof` (#3) — P1; adds file storage (shared with bill-extraction, ADR 0003).
- `billing-run-partitions` (#4) — P1; needs the real bill, monthly-bill and tenant adapters; independent of #1–#3.
- `platform-admin-permissions` (#5) — P1; unblocked; sets the role and permission checks the other admin endpoints rely on.
- `user-password-regeneration` (#6) — P1; needs the PLATFORM_ADMIN role from #5.
- `bill-template-api` (#7) — P1; unblocked; reuses `CreateBillUseCase`.
- `bill-invoice-upload` (#8) — P1; adds file storage (ADR 0003), shared with #3.
- `bill-invoice-ai-extraction` (#9) — P1; blocked on #8.
- `tenant-deactivation` (#10) — P1; independent; recalculates the open period with the tenant bill calculator.
- `tenant-history-view` (#11) — P1; small; same query as #2.
- `contract-management` (#12) — P1; unblocked; follows the soft-delete rule of #14.
- `currency-support` (#13) — P1; unblocked; touches stored amounts (data migration), best before more amount endpoints exist.
- `soft-delete-history` (#14) — P1; unblocked; changes the existing delete ports, shared by #10 and #12.
- `billing-period-tenant-membership` (#15) — P1; unblocked; its add/remove endpoints are reused by #10 and #12.
- `meter-reading-evidence` (#16) — P1; extends #1 (reading) and shares the file storage with #3 and #8.
- `file-storage` (#17) — P1; unblocked; best before #3, #8, #12 and #16, which store files through it.
- `opening-reading-correction` (#18) — P1; extends #12 (contract opening readings) and #16 (reading history).
- `feature-flags` (#20) — P1; needs #5 (platform admin role); unblocks #3 AC4f, #6 sending, #9 and #19.
- `property-management` (#21) — P1; unblocked; first admin screen, before #22 and #12.
- `tenant-registration` (#22) — P1; after #21; needed by #12, #15 and the tenant pages.
- `billing-period-admin-api` (#23) — P1; after #16 (verification) and #7; runs the split.
- `meter-reading-recognition` (#19) — P2; after #16 (meter photo), #17 (file storage) and the feature flags of ADR 0006.
