# Feature 9 — bill-invoice-ai-extraction

**As a** property admin, **I want** the uploaded invoice to be read automatically so that total, consumption and unit prices are filled in for me to check, **so that** I don't type every value by hand.

## Acceptance Criteria
- AC1: Given an extractor is enabled, when I upload an invoice, then the bill's state is `PROCESSING` until the extractor answers.
- AC2: Given the extractor answers within the wait limit, when the upload returns, then it is 200 with status `EXTRACTED` and the values; otherwise it is 202 with `PROCESSING` and the values appear later when I read the state.
- AC3: Given values were extracted, when I read them, then each one has a confidence level, and low-confidence values are marked to check.
- AC4: Given extracted values, when I edit any of them, then my value is kept and marked as edited.
- AC5: Given the extractor fails or times out, when I read the state, then it is `FAILED`, the file is kept, and I can enter values by hand (feature 8).
- AC6: Given the application restarts while a bill is `PROCESSING`, when recovery runs, then the extraction is retried or marked `FAILED`.

## Technical notes
- `BillDataExtractorPort` with one adapter (choice in ADR 0003 §1: Document AI custom extractor or a multimodal LLM API), bounded wait then background (ADR 0003 §2, option A0/A1).
- Covers `odd/tasks/bill-extraction.md` S2, S3, S5.

## Out of scope
Several extractors at once; training a custom model.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0003 accepted for extractor and async processing
- [ ] Tested on at least 3 real invoices (water, electricity, gas) with personal data removed
