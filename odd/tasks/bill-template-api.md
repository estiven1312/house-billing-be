# Feature: bill-template-api (backlog feature 7)

Objective: a property admin creates, lists, reads and edits bill templates of the properties they administer. Branch `feature/bill-template-api` from main 0d7d8f9. Delivery: `ask-on-risk`, merged through PRs as the user asked ("continue and merge through pr"). Tests: JUnit 5 + Mockito + WebTestClient, `./gradlew check`.

## Specs

- **S1 — Templates per administered property.** Brief `docs/backlog/features/007-bill-template-api.md` AC1, AC4, AC6 and AC7, quoted there. `POST|GET /api/v1/properties/{propertyId}/bills`, `GET|PUT /api/v1/properties/{propertyId}/bills/{billId}`, role ADMIN. A property the user does not administer answers 404, the same as a missing one.
- **S2 — Fee rule.** User: "add the rule that only a variable can admit 0 :) because it means that user haz to upload or compelte". AC2: FIXED needs a fee amount > 0, otherwise 400 and nothing saved. AC3: VARIABLE accepts 0 or no amount (stored as 0, meaning pending); a negative amount is 400.
- **S3 — Pending VARIABLE items block the split.** AC3b: "Given a billing period with a VARIABLE item still at 0, when the split is requested, then it is rejected naming the items still pending, and nothing is calculated." The domain split service enforces it; the split endpoint itself is feature 23.
- **S4 — Edits never change closed periods; the admin chooses for open ones.** Rewritten 2026-12-26 (L3). User: "the modification of the bill cannot change a past billitemmonthly only the pending to close :) and let the user decide if apply to a current bill period or no". Editing a template always changes periods opened afterwards. A COMPLETED period's items never change. The edit request says whether to apply it to the bill's periods that are not COMPLETED yet (`applyToOpenPeriods`, default false); when true, their items and each tenant's fee items are replaced from the template.
  - Assumption: "current bill period" means every period of that bill that is not COMPLETED (on the 1st the previous month can still be open).
  - Assumption: items sent with an `id` keep it; a VARIABLE amount already completed in an open period is kept when the item is still VARIABLE.
- **S5 — PER_TENANT.** Technical note: rename `ChargeType.PER_TEENANT` to `PER_TENANT` in the API. Assumption: the Java enum is renamed too, and stored documents with `PER_TEENANT` still read back (as `PER_TENANT`).
- **S6 — Docs.** `docs/flows/bill-template.md`, flows README, OpenAPI operations marked implemented.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S2, S5 | inline | ✅ domain: `InvalidBillException` (400 with message), fee rule, `Bill.update`, PER_TENANT with legacy read | 7ab2d8f |
| T2 | S3 | inline | ✅ split service: pending VARIABLE items → `PendingVariableItemsException` naming them | f5fb145 |
| T3 | S1, S4 | inline | ✅ use cases: create (404 for a property not administered), list, get, update; shared administered-property lookup || f7c0ac8 |
| T3b | S4 | inline | ✅ apply an edit to open periods: `BillMonthly.replaceItems` (COMPLETED → 409), tenant fee items, `BillMonthlyPort.findByBillId` || f7c0ac8 |
| T4 | S1, S6 | inline | ✅ web: router, handler, DTOs, ADMIN rule for `/api/v1/properties/**`, API tests, OpenAPI, flow doc || 224ff05 |

Risk: item 1 (stored `chargeType` value renamed; legacy read), item 2 (ownership guard on admin endpoints) → independent verifier at the end.

## Log

- **L1 (2026-12-26, user):** "start with the implementation, you decide which feature to start :) and update git first make a opeanpi defining this and saying to angular fe agent to impleemetn after that start implemeenting on your own" — then "continue and merge through pr :" and "yes cand continue :)". Chosen: feature 7 (P1, unblocked, no open questions; #2 needs features 11 and 20).
- **L2:** Exploration: `Bill`/`BillItem` validations throw `IllegalArgumentException` (generic 400 "Invalid request"); `BillItem.setFeeAmount` rejects 0 for every mode; `CreateBillUseCaseImpl` rejects a non-administered property with `IllegalArgumentException` (400, should be 404); `CalculatorTeenantBillService` has no caller yet; `BillMonthlyItem.createFromBillItem` copies VARIABLE as 0. Routes under `/api/v1/properties/**` are only `authenticated()` today.
- **L3 (2026-12-26, user):** "the modification of the bill cannot change a past billitemmonthly only the pending to close :) and let the user decide if apply to a current bill period or no" → S4 rewritten, T3b added. T1 (7ab2d8f) and T2 (f5fb145) done, check green.
- **L4 (2026-12-26):** T3/T3b (f7c0ac8) and T4 (224ff05) done; `./gradlew check` green (205 tests). Also removed the unused Lombok `@Setter`/`@Builder` on `Bill` (they skipped the rules). Next: independent verifier (Risk items 1 and 2).
- **L5 (2026-12-26):** Independent verifier: S1-S6 and AC1-AC7/AC3b PASS, no blockers, 205 tests. Fixed its observation 2 (the same item id twice saved duplicates and a later apply failed with 500): `Bill` now rejects it with 400 "Each item of a bill must have a different id". Left as documented: whitespace-only stored texts fail on read (needs hand-edited data); applying to open periods is not transactional. 206 tests green.
