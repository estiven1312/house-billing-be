# Feature: bill-template-api (backlog feature 7)

Objective: a property admin creates, lists, reads and edits bill templates of the properties they administer. Branch `feature/bill-template-api` from main 0d7d8f9. Delivery: `ask-on-risk`, merged through PRs as the user asked ("continue and merge through pr"). Tests: JUnit 5 + Mockito + WebTestClient, `./gradlew check`.

## Specs

- **S1 — Templates per administered property.** Brief `docs/backlog/features/007-bill-template-api.md` AC1, AC4, AC6 and AC7, quoted there. `POST|GET /api/v1/properties/{propertyId}/bills`, `GET|PUT /api/v1/properties/{propertyId}/bills/{billId}`, role ADMIN. A property the user does not administer answers 404, the same as a missing one.
- **S2 — Fee rule.** User: "add the rule that only a variable can admit 0 :) because it means that user haz to upload or compelte". AC2: FIXED needs a fee amount > 0, otherwise 400 and nothing saved. AC3: VARIABLE accepts 0 or no amount (stored as 0, meaning pending); a negative amount is 400.
- **S3 — Pending VARIABLE items block the split.** AC3b: "Given a billing period with a VARIABLE item still at 0, when the split is requested, then it is rejected naming the items still pending, and nothing is calculated." The domain split service enforces it; the split endpoint itself is feature 23.
- **S4 — Edits apply to later periods.** AC5: editing a template changes periods opened afterwards; periods already opened keep their items (they copy items when opened).
- **S5 — PER_TENANT.** Technical note: rename `ChargeType.PER_TEENANT` to `PER_TENANT` in the API. Assumption: the Java enum is renamed too, and stored documents with `PER_TEENANT` still read back (as `PER_TENANT`).
- **S6 — Docs.** `docs/flows/bill-template.md`, flows README, OpenAPI operations marked implemented.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S2, S5 | inline | ⬜ domain: `InvalidBillException` (400 with message), fee rule, `Bill.update`, PER_TENANT with legacy read | |
| T2 | S3 | inline | ⬜ split service: pending VARIABLE items → `PendingVariableItemsException` naming them | |
| T3 | S1, S4 | inline | ⬜ use cases: create (404 for a property not administered), list, get, update; shared administered-property lookup | |
| T4 | S1, S6 | inline | ⬜ web: router, handler, DTOs, ADMIN rule for `/api/v1/properties/**`, API tests, OpenAPI, flow doc | |

Risk: item 1 (stored `chargeType` value renamed; legacy read), item 2 (ownership guard on admin endpoints) → independent verifier at the end.

## Log

- **L1 (2026-12-26, user):** "start with the implementation, you decide which feature to start :) and update git first make a opeanpi defining this and saying to angular fe agent to impleemetn after that start implemeenting on your own" — then "continue and merge through pr :" and "yes cand continue :)". Chosen: feature 7 (P1, unblocked, no open questions; #2 needs features 11 and 20).
- **L2:** Exploration: `Bill`/`BillItem` validations throw `IllegalArgumentException` (generic 400 "Invalid request"); `BillItem.setFeeAmount` rejects 0 for every mode; `CreateBillUseCaseImpl` rejects a non-administered property with `IllegalArgumentException` (400, should be 404); `CalculatorTeenantBillService` has no caller yet; `BillMonthlyItem.createFromBillItem` copies VARIABLE as 0. Routes under `/api/v1/properties/**` are only `authenticated()` today.
