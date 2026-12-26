# Feature: bill-extraction

Objective: a building admin uploads the utility invoice (image or PDF) of a monthly bill; when a data extractor is available its amount, consumption and price per unit are extracted asynchronously, and the admin can correct them. Branch: `feature/bill-extraction` (to create; needs ADMIN auth from `feature/login-auth`). Delivery: `ask-on-risk`. Test runner: `./gradlew test` (JUnit 5, Mockito, StepVerifier). Forecast: ~1200 authored changed lines.

## Specs

- **S1 — Upload endpoint.** User: "this should be and endpoint where the user upload the id of billmonthly, the pdf and answer with a standard structure. :)". One ADMIN endpoint receives the `BillMonthly` id and the file (multipart). PDF required; images (JPEG, PNG) kept from L2 "an image or pdf" (assumption). The file is stored and its id kept in `BillMonthly.billFileId`. Not allowed once the bill is `COMPLETED` (existing domain rule). The answer has one standard structure (S8).
- **S2 — Extraction when available.** User: "then if data extractor is available then the data is saved or is processing until we receive a response". After the upload, if an extractor is available, the bill's extraction state is processing until the extractor answers; then the extracted data is saved. The upload does not wait for the extractor (assumption: answers `202 Accepted` with the processing state).
- **S3 — Extracted data.** User (2026-12-25): "upload a bill and extract price, and price per unit"; earlier scope decision (2026-12-20): amount and consumption from "a PDF or photo of the utility invoice". Fields: charge (amount, `chargeInBill`), consumption (`consumptionInBill`), price per unit (new field). Saved values go through the existing `BillMonthly.setConsumptionInBill` rules (non-negative, not `COMPLETED`).
- **S4 — Edit later.** User: "The user has later the possibility to edit the values or something". An ADMIN can correct charge, consumption and price per unit after extraction, or enter them when no extractor was available. Assumption: allowed until the bill is `COMPLETED`; the edited values replace the extracted ones.
- **S5 — No extractor / extractor failure.** Assumption (from S2 "if data extractor is available"): without an extractor, or when it fails or times out, the file stays stored and the bill waits for manual entry (S4); the failure is visible in the extraction state, never lost.
- **S6 — Extraction state is readable.** Assumption: the admin can read the bill's extraction state (processing, extracted, failed, manual) and values, to know when the response arrived.
- **S8 — Standard response.** User: "answer with a standard structure". Assumption: the same JSON shape whatever the extractor and state — monthly bill id, file id, extraction status, and the values (charge, consumption, consumption unit, price per unit, currency) when present; errors as RFC 9457 ProblemDetail like the rest of the API. Exact shape in ADR 0003.
- **S7 — Architecture.** Hexagonal per `CLAUDE.md`: file storage and extraction are application ports with infrastructure adapters; functional routes + handlers; all persistence in MongoDB. Choices in `docs/decisions/0003-bill-data-extraction-draft.md` (pending).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T0 | S7 | inline | ⏳ ADR 0003 draft: extractor, async processing, file storage, state model — waiting for user decision | |
| T1 | S3, S6 | inline | ⬜ domain: price per unit + extraction state on the monthly bill (shape per ADR 0003) | |
| T2 | S1, S8 | inline | ⬜ upload endpoint + file storage port/adapter, `billFileId` set | |
| T3 | S2, S3, S5 | inline | ⬜ extractor port + async processing + result/failure handling + recovery of stuck processing | |
| T4 | S4, S6, S8 | inline | ⬜ read state endpoint + edit values endpoint | |
| T5 | all | inline | ⬜ `docs/flows/bill-upload.md` + `docs/flows/README.md` row | |

Route evidence: no Writer trigger (sequential, dependent units); inline per logbook.

## Log

- **L1 (2026-12-25, user):** "is there any feature related with upload a bill and extract price, and price per unit ?" → none implemented; planned in scope decision 2026-12-20 (Engram #2) and `README.md:91` (Pending).
- **L2 (2026-12-25, user):** "yeah, we have to use it when user upload a bill. the use case is. Admin of a building upload an image or pdf, then if data extractor is available then the data is saved or is processing until we receive a response. The user has later the possibility to edit the values or something :) create the odd"
- **L3 (2026-12-25):** Explored: `BillMonthly` has `chargeInBill`, `consumptionInBill`, `billFileId` (unset by any use case), `setConsumptionInBill` (→ `FULFILLED`, blocked when `COMPLETED`); `BillStatus` = IN_PROGRESS / FULFILLED / COMPLETED; no upload, storage or extractor code; `UpdateConsumptionInBillCommand` is an empty record. Next: decide ADR 0003, then branch and T1.
- **L4 (2026-12-25, user):** "this should be and endpoint where the user upload the id of billmonthly, the pdf and answer with a standard structure. :) I have considered https://docs.cloud.google.com/document-ai/ however it is my project so i can decide some other alternatives" → S1 rewritten, S8 added. Document AI checked (pricing, processors, limits, regions, Java client) and added to ADR 0003 with alternatives.
- **L5 (2026-12-25, user):** "can we use codex model to this ? or codex api ?" → checked OpenAI docs: no Codex model in the API; use the Responses API with an API key (PDF/image input + Structured Outputs). Added to ADR 0003 under L1.
- **L6 (2026-12-25):** Backlog feature 3 `tenant-payment-proof` (`odd/tasks/tenant-self-service.md`, T3) also stores uploaded files (payment proofs); T2 file storage port should be shared, not duplicated (ADR 0003, section 3).
