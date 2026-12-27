# 0003. Bill upload and data extraction

**Status:** Draft
**Date:** 2026-12-25
**Related:** `odd/tasks/bill-extraction.md` (S1–S7, T0), scope decision 2026-12-20 (extraction from invoice PDF/photo), ADR 0002 (broker, pending)

## Context

- User (2026-12-25): "Admin of a building upload an image or pdf, then if data extractor is available then the data is saved or is processing until we receive a response. The user has later the possibility to edit the values or something".
- User (2026-12-25): "this should be and endpoint where the user upload the id of billmonthly, the pdf and answer with a standard structure. :) I have considered https://docs.cloud.google.com/document-ai/ however it is my project so i can decide some other alternatives".
- Fields to extract: charge (amount), consumption, price per unit (S3). Target documents are Peruvian utility bills (water, electricity, gas): not commercial invoices, so "consumption" (kWh, m³) and the tariff per unit are not standard invoice fields.
- `BillMonthly` already has `chargeInBill`, `consumptionInBill`, `billFileId`; `BillStatus` (IN_PROGRESS / FULFILLED / COMPLETED) describes billing, not extraction.
- Constraints: MongoDB for all persistence; hexagonal (extraction and storage are application ports); WebFlux; Kafka currently out of scope (ADR 0002 may change it). Invoices contain personal data (holder name, address).

## Decisions to make

### 1. Extractor

Facts on Google Document AI were checked on 2026-12-25 (sources: https://cloud.google.com/document-ai/pricing, https://docs.cloud.google.com/document-ai/docs/processors-list, /quotas, /regions, /file-types, /libraries). Other providers' facts below are **not verified yet**.

| Option | Fit for utility bills | Cost | Pros | Cons |
|---|---|---|---|---|
| **G1. Document AI Invoice Parser** | total amount yes; consumption only as `line_item/quantity`, unit price as `line_item/unit_price` — utility bills are not a documented target (verify on samples) | ~$0.01/page ($0.10 per 10 pages) | cheap; fixed schema; online up to 10 pages | may miss consumption and tariff on utility layouts |
| **G2. Document AI Custom Extractor** (generative) | you define the fields (charge, consumption, unit, price per unit); usable out of the box, can fine-tune with ~10 documents | $30 / 1,000 pages ($0.03/page) | fields match our model; online up to 15 pages; official Java client (`google-cloud-document-ai`); regions `us`/`eu` | GCP project, credentials and billing; vendor lock-in; personal data leaves the system (check Google's Data Processing Terms) |
| **G3. Document AI Utility parser** | built for utility bills | — | best fit on paper | "limited access customers" only (access request) |
| **L1. Multimodal LLM API** (reads the PDF/image, returns JSON for a given schema) | any layout, our own fields | per token (not verified) | least code; easy to change fields; same "custom fields" idea as G2 without GCP | results must be validated; personal data leaves; output less deterministic |
| **C1. Other cloud invoice APIs** (AWS Textract AnalyzeExpense, Azure Document Intelligence invoice model) | invoice-oriented like G1 (not verified) | not verified | mature | same doubts as G1 on utility fields; another cloud account |
| **O1. Local OCR (e.g. Tesseract) + rules per utility company** | only with rules per layout | free | data stays local | brittle; poor on photos; most code |

**L1 with OpenAI** (checked 2026-12-25; sources: developers.openai.com/api/docs/guides/file-inputs, /structured-outputs, /your-data, /libraries, learn.chatgpt.com/docs/pricing): the user asked "can we use codex model to this ? or codex api ?". Codex is the coding agent; the API model list has no Codex model, and a ChatGPT/Codex login is not a backend for an app (API-key usage is billed separately). The fit is the **Responses API** with an API key: PDF as `input_file` (< 50 MB, text + page images), images as `input_image`, Structured Outputs via `text.format` `json_schema` `strict: true`; docs recommend `gpt-6.3-astra` (or `gpt-6.2-sol` for lower cost). API data is not used for training by default; abuse-monitoring logs kept up to 30 days. Official Java SDK `com.openai:openai-java`. Numbers must still be validated (docs warn about small or rotated text).

All options sit behind `BillDataExtractorPort` and return the same normalized result, so the extractor can change without touching the endpoint (S8). A practical path: start with one adapter, keep a `ManualBillDataExtractor` (no-op → `MANUAL`) for when extraction is disabled.

### 2. Async processing

Document AI online processing is synchronous, so the endpoint can try a short wait first:

- **A0. Bounded wait, then background** (proposed): the endpoint calls the extractor with a timeout (e.g. 10 s). Answer in time → `200` with status `EXTRACTED` and the values. No answer in time → `202` with status `PROCESSING`; the call continues in the background and the result is saved when it arrives (S2). Extractor disabled → `201`/`200` with status `MANUAL`.

| Option | Pros | Cons |
|---|---|---|
| **A1. In-process**: upload saves file + state `PROCESSING`, returns `202`; extraction runs detached on a bounded scheduler; a recovery job re-runs `PROCESSING` older than N minutes after a restart | no new infrastructure; enough for one instance | work in flight is lost on restart until recovery picks it up; with several instances, recovery needs a claim (atomic `PROCESSING` → `RUNNING` update) |
| **A2. Broker/queue** (Kafka or RabbitMQ, same choice as ADR 0002) | durable; scales to separate extractor workers | new infrastructure; ties this feature to ADR 0002 |

### 3. File storage

| Option | Pros | Cons |
|---|---|---|
| **F1. MongoDB GridFS** | same database (S10 of login-auth: "all persistence layer is mongodb"); reactive driver support | large files grow the database and its backups |
| **F2. Object storage (S3-compatible)** | cheap, made for files | new dependency and service |

### 4. Extraction state model

- **M1.** A separate `ExtractionStatus` on `BillMonthly` (`NOT_REQUESTED`, `PROCESSING`, `EXTRACTED`, `FAILED`, `MANUAL`) plus `pricePerUnit`, keeping `BillStatus` for billing. The extracted values fill `chargeInBill`/`consumptionInBill` through `setConsumptionInBill` (→ `FULFILLED`).
- **M2.** A separate `BillExtraction` document (file id, status, raw extractor answer, extracted values, error), linked to the monthly bill; the bill only receives the final values. Keeps the extractor's raw answer for audits and re-tries without bloating the bill.

### 5. Standard response (S8)

```json
{
  "billMonthlyId": "…",
  "fileId": "…",
  "extraction": {
    "status": "PROCESSING | EXTRACTED | FAILED | MANUAL",
    "charge": 123.45,
    "consumption": 210.0,
    "consumptionUnit": "kWh",
    "pricePerUnit": 0.5879,
    "currency": "PEN",
    "updatedAt": "2026-12-25T10:00:00Z"
  }
}
```

Values are `null` until extracted or entered. Same body for the upload (`POST`), the read (`GET`) and the edit (`PATCH`). Errors are ProblemDetail.

## Proposal (pending user decision)

G2 (Document AI Custom Extractor) behind `BillDataExtractorPort` — or L1 if you prefer no GCP — with A0 (bounded wait, then background) on top of A1 (in-process with recovery), F1 (GridFS), M2 (separate `BillExtraction`) and the response in section 5. Rationale: the custom fields match utility bills, the online call usually answers within the wait, no new infrastructure besides the extractor, raw answers kept for review.

## Open questions

1. Which extractor (G1/G2/G3/L1/C1/O1)? Proposed: G2, validated on 3–5 real bills before deciding.
2. Async: A1 now and A2 when ADR 0002 decides a broker, or A2 directly?
3. Max file size (proposed 10 MB) and types (JPEG, PNG, PDF).
4. Should extracted values be applied to the bill automatically, or wait for the admin to confirm them (S4 edit as confirmation)?
5. Price per unit: store the rate printed on the invoice, or compute charge / consumption?

## Decision

Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

1. **Extractor: still open, the user's choice.** It needs a paid account and sends invoices with personal data (holder name, address) to a third party. Feature 8 ships without it (`MANUAL`). Whatever is chosen sits behind `BillDataExtractorPort` and is tried first on real invoices without personal data.
2. **Processing: A0 + A1.** Bounded wait, then background in the same process, with recovery of stuck extractions. No broker (ADR 0002 is postponed).
3. **File storage: superseded by [ADR 0009](0009-file-storage-draft.md)** (Cloudflare R2 behind `FileStoragePort`).
4. **State model: M2.** A separate `BillExtraction` document; the monthly bill only receives the values.
5. **Values are filled in automatically and stay editable** until the period is COMPLETED, with a confidence level when they were read.
6. **Price per unit** is the rate entered or printed on the invoice, never computed.
7. **Files:** PDF, JPEG or PNG, up to 10 MB.

## Consequences

- Feature 8 can be built now; feature 9 waits for the extractor choice.
- One more collection, `bill_extractions`, and one more port.
- Work in flight is lost on a restart until recovery picks it up.
